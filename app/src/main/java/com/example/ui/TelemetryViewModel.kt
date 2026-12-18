package com.example.ui

import android.app.Application
import android.location.Location
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.UserPreferencesRepository
import com.example.data.WeatherRepository
import com.example.location.LocationTelemetryCoordinator
import com.example.model.AltitudeUnit
import com.example.model.AppLanguage
import com.example.model.AppThemeStyle
import com.example.model.CitySearchResult
import com.example.model.CompassData
import com.example.model.CoordinateFormat
import com.example.model.EnvironmentSensorState
import com.example.model.SpeedDialRange
import com.example.model.SpeedUnit
import com.example.model.TelemetryData
import com.example.model.TelemetryFormatter
import com.example.model.TemperatureUnit
import com.example.model.ThemeMode
import com.example.model.TrackingState
import com.example.model.UserPreferences
import com.example.model.WeatherUiState
import com.example.sensor.CompassSensorManager
import com.example.sensor.EnvironmentSensorManager
import com.example.service.LocationTrackingService
import com.example.util.LocaleHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class TelemetryUiState(
    val telemetry: TelemetryData = TelemetryData(),
    val trackingState: TrackingState = TrackingState.IDLE,
    val preferences: UserPreferences = UserPreferences(),
    val hasLocationPermission: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class TelemetryViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val preferencesRepository = UserPreferencesRepository(appContext)
    private val compassSensorManager = CompassSensorManager(appContext)
    private val environmentSensorManager = EnvironmentSensorManager(appContext)
    private val weatherRepository = WeatherRepository()

    private val permissionGrantedFlow = MutableStateFlow(
        LocationTrackingService.hasLocationPermission(appContext)
    )
    private val micPermissionGrantedFlow = MutableStateFlow(
        environmentSensorManager.hasRecordAudioPermission()
    )
    private val isForegroundFlow = MutableStateFlow(false)

    private val _weatherState = MutableStateFlow(WeatherUiState())
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    private var weatherFetchJob: Job? = null
    private var citySearchJob: Job? = null
    private var lastFetchedGpsLat: Double? = null
    private var lastFetchedGpsLon: Double? = null

    val preferencesState: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserPreferences()
        )

    val trackingState: StateFlow<TrackingState> = LocationTelemetryCoordinator.trackingState

    val hasLocationPermissionState: StateFlow<Boolean> = permissionGrantedFlow.asStateFlow()

    val uiState: StateFlow<TelemetryUiState> = combine(
        LocationTelemetryCoordinator.telemetry,
        LocationTelemetryCoordinator.trackingState,
        preferencesState,
        permissionGrantedFlow
    ) { telemetry, trackingState, prefs, hasPermission ->
        TelemetryUiState(
            telemetry = telemetry,
            trackingState = trackingState,
            preferences = prefs,
            hasLocationPermission = hasPermission
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = TelemetryUiState(
            hasLocationPermission = LocationTrackingService.hasLocationPermission(appContext)
        )
    )

    val compassState: StateFlow<CompassData> = compassSensorManager.observeCompass()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CompassData()
        )

    val environmentState: StateFlow<EnvironmentSensorState> = combine(
        environmentSensorManager.observeBarometer(),
        environmentSensorManager.observeThermometer(),
        combine(micPermissionGrantedFlow, isForegroundFlow) { hasPerm, isFg -> hasPerm to isFg }
            .distinctUntilChanged()
            .flatMapLatest { (hasPerm, isFg) ->
                environmentSensorManager.observeDecibel(
                    hasPermission = hasPerm,
                    isForeground = isFg
                )
            },
        micPermissionGrantedFlow
    ) { barometer, thermometer, decibel, hasMicPerm ->
        EnvironmentSensorState(
            isMicHardwareSupported = decibel.isHardwareSupported,
            hasMicPermission = hasMicPerm,
            decibelDb = decibel.decibelDb,
            isBarometerSupported = barometer.isSupported,
            pressureHpa = barometer.pressureHpa,
            isThermometerSupported = thermometer.isSupported,
            ambientTempCelsius = thermometer.ambientTempCelsius
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = EnvironmentSensorState(
            isMicHardwareSupported = environmentSensorManager.isMicrophoneFeaturePresent(),
            hasMicPermission = environmentSensorManager.hasRecordAudioPermission()
        )
    )

    init {
        // Automatically prioritize current GPS location weather when coordinates arrive or shift significantly
        viewModelScope.launch {
            LocationTelemetryCoordinator.telemetry
                .map { it.latitude to it.longitude }
                .distinctUntilChanged()
                .collect { (lat, lon) ->
                    if (lat != null && lon != null && _weatherState.value.manualCity == null) {
                        val shouldFetch = shouldAutoFetchForGps(lat, lon)
                        if (shouldFetch) {
                            fetchWeatherForGps(lat, lon)
                        }
                    }
                }
        }

        // Keep LocationTelemetryCoordinator synchronized with chart recording switch
        viewModelScope.launch {
            preferencesRepository.preferencesFlow
                .map { it.isChartRecordingEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    LocationTelemetryCoordinator.setChartRecordingEnabled(enabled)
                }
        }
    }

    private fun shouldAutoFetchForGps(lat: Double, lon: Double): Boolean {
        val prevLat = lastFetchedGpsLat ?: return true
        val prevLon = lastFetchedGpsLon ?: return true
        if (_weatherState.value.report == null) return true
        val results = FloatArray(1)
        Location.distanceBetween(prevLat, prevLon, lat, lon, results)
        return results[0] >= 2000f
    }

    private fun fetchWeatherForGps(lat: Double, lon: Double) {
        lastFetchedGpsLat = lat
        lastFetchedGpsLon = lon
        weatherFetchJob?.cancel()
        weatherFetchJob = viewModelScope.launch {
            _weatherState.update { it.copy(isLoading = true, errorRes = null) }
            val locale = LocaleHelper.resolveLocale(uiState.value.preferences.appLanguage)
            val resolvedName = weatherRepository.resolvePlaceName(appContext, lat, lon, locale)
            val displayName = resolvedName ?: formatCoordFallback(lat, lon)
            _weatherState.update { it.copy(gpsPlaceName = displayName) }

            runCatching {
                weatherRepository.fetchWeatherReport(
                    latitude = lat,
                    longitude = lon,
                    locationName = displayName,
                    isCurrentGpsLocation = true
                )
            }.onSuccess { report ->
                _weatherState.update {
                    it.copy(
                        isLoading = false,
                        report = report,
                        errorRes = null
                    )
                }
            }.onFailure {
                _weatherState.update {
                    it.copy(
                        isLoading = false,
                        errorRes = R.string.weather_error_fetch
                    )
                }
            }
        }
    }

    private fun formatCoordFallback(lat: Double, lon: Double): String {
        val fmt = uiState.value.preferences.coordinateFormat
        return "${TelemetryFormatter.formatLatitude(lat, fmt)}, ${TelemetryFormatter.formatLongitude(lon, fmt)}"
    }

    fun refreshWeather() {
        val manual = _weatherState.value.manualCity
        if (manual != null) {
            fetchWeatherForManualCity(manual)
            return
        }
        val telemetry = LocationTelemetryCoordinator.telemetry.value
        val lat = telemetry.latitude
        val lon = telemetry.longitude
        if (lat != null && lon != null) {
            fetchWeatherForGps(lat, lon)
        }
    }

    fun updateWeatherSearchQuery(query: String) {
        _weatherState.update {
            it.copy(
                searchQuery = query,
                hasSearchedOnce = if (query.isBlank()) false else it.hasSearchedOnce,
                searchResults = if (query.isBlank()) emptyList() else it.searchResults
            )
        }
    }

    fun searchCities(query: String = _weatherState.value.searchQuery) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _weatherState.update {
                it.copy(searchResults = emptyList(), isSearchingCities = false, hasSearchedOnce = false)
            }
            return
        }
        citySearchJob?.cancel()
        citySearchJob = viewModelScope.launch {
            _weatherState.update { it.copy(isSearchingCities = true, hasSearchedOnce = true) }
            val locale = LocaleHelper.resolveLocale(uiState.value.preferences.appLanguage)
            runCatching {
                weatherRepository.searchCities(trimmed, locale.language)
            }.onSuccess { results ->
                _weatherState.update {
                    it.copy(
                        isSearchingCities = false,
                        searchResults = results
                    )
                }
            }.onFailure {
                _weatherState.update {
                    it.copy(
                        isSearchingCities = false,
                        searchResults = emptyList()
                    )
                }
            }
        }
    }

    fun selectManualCity(city: CitySearchResult) {
        // Transient one-time city selection: intentionally NOT saved to DataStore
        _weatherState.update {
            it.copy(
                manualCity = city,
                searchQuery = "",
                searchResults = emptyList(),
                hasSearchedOnce = false
            )
        }
        fetchWeatherForManualCity(city)
    }

    private fun fetchWeatherForManualCity(city: CitySearchResult) {
        weatherFetchJob?.cancel()
        weatherFetchJob = viewModelScope.launch {
            _weatherState.update { it.copy(isLoading = true, errorRes = null) }
            val displayName = listOfNotNull(
                city.name,
                city.displaySubtitle().takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            runCatching {
                weatherRepository.fetchWeatherReport(
                    latitude = city.latitude,
                    longitude = city.longitude,
                    locationName = displayName,
                    isCurrentGpsLocation = false
                )
            }.onSuccess { report ->
                _weatherState.update {
                    it.copy(
                        isLoading = false,
                        report = report,
                        errorRes = null
                    )
                }
            }.onFailure {
                _weatherState.update {
                    it.copy(
                        isLoading = false,
                        errorRes = R.string.weather_error_fetch
                    )
                }
            }
        }
    }

    fun clearManualCity() {
        _weatherState.update {
            it.copy(
                manualCity = null,
                searchQuery = "",
                searchResults = emptyList(),
                hasSearchedOnce = false,
                errorRes = null
            )
        }
        val telemetry = LocationTelemetryCoordinator.telemetry.value
        val lat = telemetry.latitude
        val lon = telemetry.longitude
        if (lat != null && lon != null) {
            fetchWeatherForGps(lat, lon)
        } else {
            _weatherState.update { it.copy(report = null) }
        }
    }

    fun setForecastDays(days: Int) {
        val clamped = days.coerceIn(15, 40)
        _weatherState.update { it.copy(selectedForecastDays = clamped) }
    }

    fun refreshPermissionStatus() {
        val granted = LocationTrackingService.hasLocationPermission(appContext)
        permissionGrantedFlow.value = granted
        if (granted) {
            LocationTelemetryCoordinator.onPermissionGranted(appContext)
        }
    }

    fun refreshMicPermissionStatus() {
        micPermissionGrantedFlow.value = environmentSensorManager.hasRecordAudioPermission()
    }

    fun onForegroundStarted() {
        isForegroundFlow.value = true
        val granted = LocationTrackingService.hasLocationPermission(appContext)
        permissionGrantedFlow.value = granted
        micPermissionGrantedFlow.value = environmentSensorManager.hasRecordAudioPermission()
        LocationTelemetryCoordinator.onForegroundStart(appContext, granted)
    }

    fun onForegroundStopped() {
        isForegroundFlow.value = false
        LocationTelemetryCoordinator.onForegroundStop()
    }

    fun setBackgroundServiceEnabled(enabled: Boolean) {
        val granted = LocationTrackingService.hasLocationPermission(appContext)
        permissionGrantedFlow.value = granted
        if (!granted) return

        if (enabled) {
            LocationTrackingService.start(appContext)
        } else {
            LocationTrackingService.stop(appContext)
        }
    }

    fun resetTripStats() {
        LocationTelemetryCoordinator.resetTripStats()
    }

    fun setSpeedUnit(unit: SpeedUnit) {
        viewModelScope.launch {
            preferencesRepository.setSpeedUnit(unit)
        }
    }

    fun cycleSpeedUnit() {
        val current = uiState.value.preferences.speedUnit
        val entries = SpeedUnit.entries
        val next = entries[(entries.indexOf(current) + 1) % entries.size]
        setSpeedUnit(next)
    }

    fun setSpeedDialRange(range: SpeedDialRange) {
        viewModelScope.launch {
            preferencesRepository.setSpeedDialRange(range)
        }
    }

    fun setChartRecordingEnabled(enabled: Boolean) {
        LocationTelemetryCoordinator.setChartRecordingEnabled(enabled)
        viewModelScope.launch {
            preferencesRepository.setChartRecordingEnabled(enabled)
        }
    }

    fun setAltitudeUnit(unit: AltitudeUnit) {
        viewModelScope.launch {
            preferencesRepository.setAltitudeUnit(unit)
        }
    }

    fun toggleAltitudeUnit() {
        val current = uiState.value.preferences.altitudeUnit
        val next = if (current == AltitudeUnit.METERS) AltitudeUnit.FEET else AltitudeUnit.METERS
        setAltitudeUnit(next)
    }

    fun setTemperatureUnit(unit: TemperatureUnit) {
        viewModelScope.launch {
            preferencesRepository.setTemperatureUnit(unit)
        }
    }

    fun toggleTemperatureUnit() {
        val current = uiState.value.preferences.temperatureUnit
        val next = if (current == TemperatureUnit.CELSIUS) {
            TemperatureUnit.FAHRENHEIT
        } else {
            TemperatureUnit.CELSIUS
        }
        setTemperatureUnit(next)
    }

    fun setCoordinateFormat(format: CoordinateFormat) {
        viewModelScope.launch {
            preferencesRepository.setCoordinateFormat(format)
        }
    }

    fun toggleCoordinateFormat() {
        val current = uiState.value.preferences.coordinateFormat
        val next = if (current == CoordinateFormat.DECIMAL_DEGREES) {
            CoordinateFormat.DMS
        } else {
            CoordinateFormat.DECIMAL_DEGREES
        }
        setCoordinateFormat(next)
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setThemeStyle(style: AppThemeStyle) {
        viewModelScope.launch {
            preferencesRepository.setThemeStyle(style)
        }
    }

    fun setAppLanguage(language: AppLanguage, onApplied: () -> Unit) {
        viewModelScope.launch {
            preferencesRepository.setAppLanguage(language)
            onApplied()
        }
    }

    fun setKeepScreenOn(keepOn: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setKeepScreenOn(keepOn)
        }
    }
}

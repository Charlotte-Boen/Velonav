package com.example.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import com.example.model.AltitudeSample
import com.example.model.SpeedSample
import com.example.model.TelemetryData
import com.example.model.TelemetryFormatter
import com.example.model.TrackingState
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.max
import kotlin.math.min

object LocationTelemetryCoordinator {
    private const val MAX_CHART_SAMPLES = 120
    private const val CHART_SAMPLE_INTERVAL_MS = 1500L
    private const val ELEVATION_GAIN_HYSTERESIS_METERS = 1.5

    private val _telemetry = MutableStateFlow(TelemetryData())
    val telemetry: StateFlow<TelemetryData> = _telemetry.asStateFlow()

    private val _trackingState = MutableStateFlow(TrackingState.IDLE)
    val trackingState: StateFlow<TrackingState> = _trackingState.asStateFlow()

    private var fusedClient: FusedLocationProviderClient? = null
    private var fusedCallback: LocationCallback? = null
    private var locationManager: LocationManager? = null
    private var legacyListener: LocationListener? = null

    private var isListening = false
    private var foregroundConsumers = 0
    private var backgroundServiceActive = false
    private var chartRecordingEnabled = true

    // Trip accumulators
    private var speedSumMps = 0.0
    private var speedCount = 0
    private var previousLocation: Location? = null
    private var lastElevationBaselineMeters: Double? = null
    private var lastAltitudeSampleTimeMs = 0L
    private var lastSpeedSampleTimeMs = 0L

    @Synchronized
    fun setChartRecordingEnabled(enabled: Boolean) {
        chartRecordingEnabled = enabled
    }

    @Synchronized
    fun onForegroundStart(context: Context, hasPermission: Boolean) {
        foregroundConsumers++
        if (hasPermission) {
            ensureListening(context.applicationContext)
            refreshTrackingState()
        }
    }

    @Synchronized
    fun onPermissionGranted(context: Context) {
        if (foregroundConsumers > 0 || backgroundServiceActive) {
            ensureListening(context.applicationContext)
            refreshTrackingState()
        }
    }

    @Synchronized
    fun onForegroundStop() {
        foregroundConsumers = max(0, foregroundConsumers - 1)
        if (foregroundConsumers == 0 && !backgroundServiceActive) {
            stopListening()
        }
        refreshTrackingState()
    }

    @Synchronized
    fun onBackgroundServiceStart(context: Context, hasPermission: Boolean) {
        backgroundServiceActive = true
        if (hasPermission) {
            ensureListening(context.applicationContext)
        }
        refreshTrackingState()
    }

    @Synchronized
    fun onBackgroundServiceStop() {
        backgroundServiceActive = false
        if (foregroundConsumers == 0) {
            stopListening()
        }
        refreshTrackingState()
    }

    @Synchronized
    fun resetTripStats() {
        speedSumMps = 0.0
        speedCount = 0
        val currentAlt = _telemetry.value.altitudeMeters
        lastElevationBaselineMeters = currentAlt
        lastAltitudeSampleTimeMs = 0L
        lastSpeedSampleTimeMs = 0L
        val now = System.currentTimeMillis()
        _telemetry.update { current ->
            val initialAltSamples = if (chartRecordingEnabled && currentAlt != null) {
                listOf(
                    AltitudeSample(
                        timestampMillis = now,
                        altitudeMeters = currentAlt,
                        speedMps = current.speedMps
                    )
                )
            } else {
                emptyList()
            }
            val initialSpeedSamples = if (chartRecordingEnabled && current.hasLocationFix) {
                listOf(
                    SpeedSample(
                        timestampMillis = now,
                        speedMps = current.speedMps
                    )
                )
            } else {
                emptyList()
            }
            current.copy(
                maxSpeedMps = current.speedMps,
                avgSpeedMps = current.speedMps,
                minAltitudeMeters = currentAlt,
                maxAltitudeMeters = currentAlt,
                elevationGainMeters = 0.0,
                altitudeHistory = initialAltSamples,
                speedHistory = initialSpeedSamples
            )
        }
    }

    private fun refreshTrackingState() {
        _trackingState.value = when {
            backgroundServiceActive -> TrackingState.BACKGROUND_SERVICE
            isListening && foregroundConsumers > 0 -> TrackingState.FOREGROUND_ONLY
            else -> TrackingState.IDLE
        }
    }

    @SuppressLint("MissingPermission")
    private fun ensureListening(appContext: Context) {
        if (isListening) return

        val playServicesAvailable = try {
            GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(appContext) == ConnectionResult.SUCCESS
        } catch (_: Throwable) {
            false
        }

        if (playServicesAvailable) {
            try {
                val client = LocationServices.getFusedLocationProviderClient(appContext)
                fusedClient = client

                client.lastLocation.addOnSuccessListener { lastLoc ->
                    lastLoc?.let { processLocation(it) }
                }

                val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L)
                    .setMinUpdateIntervalMillis(500L)
                    .setWaitForAccurateLocation(false)
                    .build()

                val callback = object : LocationCallback() {
                    override fun onLocationResult(result: LocationResult) {
                        for (loc in result.locations) {
                            processLocation(loc)
                        }
                    }
                }
                fusedCallback = callback
                client.requestLocationUpdates(request, callback, Looper.getMainLooper())
                isListening = true
                return
            } catch (_: Throwable) {
                // Fall back to LocationManager below
            }
        }

        startLegacyLocationManager(appContext)
    }

    @SuppressLint("MissingPermission")
    private fun startLegacyLocationManager(appContext: Context) {
        val manager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        locationManager = manager

        val listener = LocationListener { location ->
            processLocation(location)
        }
        legacyListener = listener

        val providers = buildList {
            if (manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
            if (isEmpty()) {
                add(LocationManager.GPS_PROVIDER)
            }
        }

        providers.forEach { provider ->
            try {
                manager.getLastKnownLocation(provider)?.let { processLocation(it) }
                manager.requestLocationUpdates(provider, 1000L, 0f, listener, Looper.getMainLooper())
                isListening = true
            } catch (_: Throwable) {
            }
        }
    }

    private fun stopListening() {
        fusedCallback?.let { callback ->
            fusedClient?.removeLocationUpdates(callback)
        }
        fusedCallback = null
        fusedClient = null

        legacyListener?.let { listener ->
            try {
                locationManager?.removeUpdates(listener)
            } catch (_: Throwable) {
            }
        }
        legacyListener = null
        locationManager = null
        isListening = false
    }

    @Synchronized
    private fun processLocation(location: Location) {
        val now = System.currentTimeMillis()
        val rawSpeedMps = computeSpeedMps(location)
        val accuracyMeters = if (location.hasAccuracy()) location.accuracy else null
        val isWeakSignal = TelemetryFormatter.shouldZeroSpeedForWeakSignal(
            rawSpeedMps = rawSpeedMps,
            accuracyMeters = accuracyMeters
        )
        val displayedSpeedMps = TelemetryFormatter.filterDisplayedSpeedMps(
            rawSpeedMps = rawSpeedMps,
            accuracyMeters = accuracyMeters
        )
        val altitude = if (location.hasAltitude()) location.altitude else null
        val verticalAccuracy = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            location.hasVerticalAccuracy()
        ) {
            location.verticalAccuracyMeters
        } else {
            null
        }

        speedSumMps += displayedSpeedMps
        speedCount++
        val avgSpeed = (speedSumMps / speedCount).toFloat()

        previousLocation = location
        val shouldRecordCharts = chartRecordingEnabled

        _telemetry.update { prev ->
            val newMaxSpeed = max(prev.maxSpeedMps, displayedSpeedMps)
            val newMinAlt = when {
                !shouldRecordCharts -> prev.minAltitudeMeters
                altitude == null -> prev.minAltitudeMeters
                prev.minAltitudeMeters == null -> altitude
                else -> min(prev.minAltitudeMeters, altitude)
            }
            val newMaxAlt = when {
                !shouldRecordCharts -> prev.maxAltitudeMeters
                altitude == null -> prev.maxAltitudeMeters
                prev.maxAltitudeMeters == null -> altitude
                else -> max(prev.maxAltitudeMeters, altitude)
            }

            var updatedGain = prev.elevationGainMeters
            if (shouldRecordCharts && altitude != null) {
                val baseline = lastElevationBaselineMeters
                if (baseline == null) {
                    lastElevationBaselineMeters = altitude
                } else {
                    val delta = altitude - baseline
                    if (delta >= ELEVATION_GAIN_HYSTERESIS_METERS) {
                        updatedGain += delta
                        lastElevationBaselineMeters = altitude
                    } else if (delta <= -ELEVATION_GAIN_HYSTERESIS_METERS) {
                        lastElevationBaselineMeters = altitude
                    }
                }
            }

            val updatedAltHistory = if (shouldRecordCharts && altitude != null &&
                (prev.altitudeHistory.isEmpty() || now - lastAltitudeSampleTimeMs >= CHART_SAMPLE_INTERVAL_MS)
            ) {
                lastAltitudeSampleTimeMs = now
                (prev.altitudeHistory + AltitudeSample(
                    timestampMillis = now,
                    altitudeMeters = altitude,
                    speedMps = displayedSpeedMps
                )).takeLast(MAX_CHART_SAMPLES)
            } else {
                prev.altitudeHistory
            }

            val updatedSpeedHistory = if (shouldRecordCharts &&
                (prev.speedHistory.isEmpty() || now - lastSpeedSampleTimeMs >= CHART_SAMPLE_INTERVAL_MS)
            ) {
                lastSpeedSampleTimeMs = now
                (prev.speedHistory + SpeedSample(
                    timestampMillis = now,
                    speedMps = displayedSpeedMps
                )).takeLast(MAX_CHART_SAMPLES)
            } else {
                prev.speedHistory
            }

            prev.copy(
                hasLocationFix = true,
                latitude = location.latitude,
                longitude = location.longitude,
                altitudeMeters = altitude ?: prev.altitudeMeters,
                rawSpeedMps = rawSpeedMps,
                speedMps = displayedSpeedMps,
                isWeakSignalSpeedZeroed = isWeakSignal,
                bearingDegrees = if (location.hasBearing()) location.bearing else prev.bearingDegrees,
                accuracyMeters = accuracyMeters ?: prev.accuracyMeters,
                verticalAccuracyMeters = verticalAccuracy ?: prev.verticalAccuracyMeters,
                maxSpeedMps = newMaxSpeed,
                avgSpeedMps = avgSpeed,
                minAltitudeMeters = newMinAlt,
                maxAltitudeMeters = newMaxAlt,
                elevationGainMeters = updatedGain,
                altitudeHistory = updatedAltHistory,
                speedHistory = updatedSpeedHistory,
                lastUpdatedMillis = now,
                providerName = location.provider
            )
        }
    }

    private fun computeSpeedMps(location: Location): Float {
        if (location.hasSpeed()) {
            val s = location.speed
            return if (s.isNaN() || s < 0f) 0f else s
        }
        val prev = previousLocation ?: return 0f
        val dtSeconds = (location.time - prev.time) / 1000.0
        if (dtSeconds in 0.4..10.0) {
            val distance = prev.distanceTo(location)
            if (distance > 0f) {
                return (distance / dtSeconds).toFloat()
            }
        }
        return 0f
    }
}

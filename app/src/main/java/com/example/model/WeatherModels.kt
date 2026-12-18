package com.example.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Dehaze
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import com.example.ui.theme.TelemetryAmber
import com.example.ui.theme.TelemetryBlue
import com.example.ui.theme.TelemetryCoral
import com.example.ui.theme.TelemetryCyan

@Immutable
data class CitySearchResult(
    val id: Long,
    val name: String,
    val country: String,
    val admin1: String?,
    val latitude: Double,
    val longitude: Double
) {
    fun displaySubtitle(): String = listOfNotNull(
        admin1?.takeIf { it.isNotBlank() && it != name },
        country.takeIf { it.isNotBlank() }
    ).joinToString(", ")
}

@Immutable
data class CurrentWeather(
    val temperatureC: Double,
    val apparentTemperatureC: Double,
    val humidityPercent: Int,
    val windSpeedMps: Double,
    val windDirectionDeg: Int,
    val pressureHpa: Double,
    val weatherCode: Int,
    val isDay: Boolean
)

@Immutable
data class HourlyWeatherPoint(
    val isoTime: String,
    val hourLabel: String,
    val temperatureC: Double,
    val weatherCode: Int,
    val precipitationProbability: Int,
    val windSpeedMps: Double,
    val isDay: Boolean
)

@Immutable
data class DailyWeatherPoint(
    val isoDate: String,
    val dayIndex: Int,
    val weatherCode: Int,
    val tempMinC: Double,
    val tempMaxC: Double,
    val precipitationProbMax: Int?,
    val precipitationSumMm: Double?,
    val uvIndexMax: Double?,
    val sunriseIso: String?,
    val sunsetIso: String?,
    val isExtendedOutlook: Boolean
)

@Immutable
data class WeatherReport(
    val locationName: String,
    val isCurrentGpsLocation: Boolean,
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val current: CurrentWeather,
    val hourly: List<HourlyWeatherPoint>,
    val daily: List<DailyWeatherPoint>,
    val fetchedAtMillis: Long
)

@Immutable
data class WeatherUiState(
    val isLoading: Boolean = false,
    val isSearchingCities: Boolean = false,
    val searchQuery: String = "",
    val searchResults: List<CitySearchResult> = emptyList(),
    val hasSearchedOnce: Boolean = false,
    // Transient only — never persisted to DataStore/SharedPreferences
    val manualCity: CitySearchResult? = null,
    val gpsPlaceName: String? = null,
    val report: WeatherReport? = null,
    @StringRes val errorRes: Int? = null,
    val selectedForecastDays: Int = 15
)

@Immutable
data class WeatherVisualInfo(
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val tint: Color
)

object WeatherCodeMapper {
    fun resolve(code: Int, isDay: Boolean = true): WeatherVisualInfo {
        return when (code) {
            0 -> WeatherVisualInfo(
                labelRes = R.string.wmo_clear,
                icon = if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                tint = if (isDay) TelemetryAmber else TelemetryBlue
            )
            1 -> WeatherVisualInfo(
                labelRes = R.string.wmo_mainly_clear,
                icon = if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                tint = if (isDay) TelemetryAmber else TelemetryBlue
            )
            2 -> WeatherVisualInfo(
                labelRes = R.string.wmo_partly_cloudy,
                icon = Icons.Rounded.WbCloudy,
                tint = TelemetryBlue
            )
            3 -> WeatherVisualInfo(
                labelRes = R.string.wmo_overcast,
                icon = Icons.Rounded.Cloud,
                tint = Color(0xFF8E9AAF)
            )
            45, 48 -> WeatherVisualInfo(
                labelRes = R.string.wmo_fog,
                icon = Icons.Rounded.Dehaze,
                tint = Color(0xFF94A3B8)
            )
            51, 53, 55 -> WeatherVisualInfo(
                labelRes = R.string.wmo_drizzle,
                icon = Icons.Rounded.Grain,
                tint = TelemetryCyan
            )
            56, 57 -> WeatherVisualInfo(
                labelRes = R.string.wmo_freezing_drizzle,
                icon = Icons.Rounded.Grain,
                tint = TelemetryCyan
            )
            61 -> WeatherVisualInfo(
                labelRes = R.string.wmo_rain_light,
                icon = Icons.Rounded.WaterDrop,
                tint = TelemetryBlue
            )
            63 -> WeatherVisualInfo(
                labelRes = R.string.wmo_rain_moderate,
                icon = Icons.Rounded.WaterDrop,
                tint = TelemetryBlue
            )
            65 -> WeatherVisualInfo(
                labelRes = R.string.wmo_rain_heavy,
                icon = Icons.Rounded.WaterDrop,
                tint = TelemetryBlue
            )
            66, 67 -> WeatherVisualInfo(
                labelRes = R.string.wmo_freezing_rain,
                icon = Icons.Rounded.WaterDrop,
                tint = TelemetryCyan
            )
            71 -> WeatherVisualInfo(
                labelRes = R.string.wmo_snow_light,
                icon = Icons.Rounded.AcUnit,
                tint = TelemetryCyan
            )
            73, 77 -> WeatherVisualInfo(
                labelRes = R.string.wmo_snow_moderate,
                icon = Icons.Rounded.AcUnit,
                tint = TelemetryCyan
            )
            75 -> WeatherVisualInfo(
                labelRes = R.string.wmo_snow_heavy,
                icon = Icons.Rounded.AcUnit,
                tint = TelemetryCyan
            )
            80, 81, 82 -> WeatherVisualInfo(
                labelRes = R.string.wmo_showers,
                icon = Icons.Rounded.WaterDrop,
                tint = TelemetryBlue
            )
            85, 86 -> WeatherVisualInfo(
                labelRes = R.string.wmo_snow_showers,
                icon = Icons.Rounded.AcUnit,
                tint = TelemetryCyan
            )
            95, 96, 99 -> WeatherVisualInfo(
                labelRes = R.string.wmo_thunderstorm,
                icon = Icons.Rounded.Thunderstorm,
                tint = TelemetryCoral
            )
            else -> WeatherVisualInfo(
                labelRes = R.string.wmo_unknown,
                icon = Icons.Rounded.WbCloudy,
                tint = TelemetryBlue
            )
        }
    }

    fun inferCodeFromPrecipitation(precipSumMm: Double?): Int {
        val mm = precipSumMm ?: return 2
        return when {
            mm < 0.2 -> 1
            mm < 1.5 -> 2
            mm < 6.0 -> 61
            mm < 15.0 -> 63
            else -> 65
        }
    }
}

package com.example.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

enum class SpeedUnit(
    @StringRes val symbolRes: Int,
    val baseMaxScale: Float,
    val majorStep: Int
) {
    KMH(R.string.unit_kmh, 160f, 20),
    MPH(R.string.unit_mph, 100f, 10),
    MS(R.string.unit_ms, 45f, 5),
    KNOTS(R.string.unit_knots, 90f, 10)
}

enum class SpeedDialRange(val maxKmh: Int) {
    RANGE_30(30),
    RANGE_160(160),
    RANGE_300(300),
    RANGE_1000(1000)
}

enum class AltitudeUnit(@StringRes val symbolRes: Int) {
    METERS(R.string.unit_meters),
    FEET(R.string.unit_feet)
}

enum class TemperatureUnit(@StringRes val symbolRes: Int) {
    CELSIUS(R.string.unit_celsius),
    FAHRENHEIT(R.string.unit_fahrenheit)
}

enum class CoordinateFormat(@StringRes val shortLabelRes: Int) {
    DECIMAL_DEGREES(R.string.coord_format_dd),
    DMS(R.string.coord_format_dms)
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AppThemeStyle {
    ONE_UI,
    MATERIAL_YOU
}

enum class AppLanguage(val tag: String, @StringRes val labelRes: Int) {
    SYSTEM("system", R.string.language_system),
    ZH("zh", R.string.language_zh),
    ZH_TW("zh-TW", R.string.language_zh_tw),
    EN("en", R.string.language_en),
    FR("fr", R.string.language_fr),
    DE("de", R.string.language_de),
    ES("es", R.string.language_es),
    AR("ar", R.string.language_ar),
    JA("ja", R.string.language_ja),
    KO("ko", R.string.language_ko),
    PT("pt", R.string.language_pt),
    IT("it", R.string.language_it)
}

enum class TrackingState {
    IDLE,
    FOREGROUND_ONLY,
    BACKGROUND_SERVICE
}

enum class CompassAccuracy {
    HIGH,
    MEDIUM,
    LOW,
    UNRELIABLE,
    UNAVAILABLE
}

@Immutable
data class AltitudeSample(
    val timestampMillis: Long,
    val altitudeMeters: Double,
    val speedMps: Float
)

@Immutable
data class SpeedSample(
    val timestampMillis: Long,
    val speedMps: Float
)

@Immutable
data class TelemetryData(
    val hasLocationFix: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitudeMeters: Double? = null,
    val rawSpeedMps: Float = 0f,
    val speedMps: Float = 0f,
    val isWeakSignalSpeedZeroed: Boolean = false,
    val bearingDegrees: Float? = null,
    val accuracyMeters: Float? = null,
    val verticalAccuracyMeters: Float? = null,
    val maxSpeedMps: Float = 0f,
    val avgSpeedMps: Float = 0f,
    val minAltitudeMeters: Double? = null,
    val maxAltitudeMeters: Double? = null,
    val elevationGainMeters: Double = 0.0,
    val altitudeHistory: List<AltitudeSample> = emptyList(),
    val speedHistory: List<SpeedSample> = emptyList(),
    val lastUpdatedMillis: Long? = null,
    val providerName: String? = null
)

@Immutable
data class CompassData(
    val azimuthDegrees: Float = 0f,
    val accuracy: CompassAccuracy = CompassAccuracy.HIGH,
    val isSensorAvailable: Boolean = true,
    val pitchDegrees: Float = 0f,
    val rollDegrees: Float = 0f
)

@Immutable
data class EnvironmentSensorState(
    val isMicHardwareSupported: Boolean = false,
    val hasMicPermission: Boolean = false,
    val decibelDb: Float? = null,
    val isBarometerSupported: Boolean = false,
    val pressureHpa: Float? = null,
    val isThermometerSupported: Boolean = false,
    val ambientTempCelsius: Float? = null
)

@Immutable
data class UserPreferences(
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
    val speedDialRange: SpeedDialRange = SpeedDialRange.RANGE_160,
    val altitudeUnit: AltitudeUnit = AltitudeUnit.METERS,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val coordinateFormat: CoordinateFormat = CoordinateFormat.DECIMAL_DEGREES,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themeStyle: AppThemeStyle = AppThemeStyle.ONE_UI,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val keepScreenOn: Boolean = false,
    val isChartRecordingEnabled: Boolean = true
)

object TelemetryFormatter {
    private const val MPS_TO_KMH = 3.6f
    private const val MPS_TO_MPH = 2.2369363f
    private const val MPS_TO_KNOTS = 1.9438445f
    private const val METERS_TO_FEET = 3.2808399
    const val MAX_SPEED_ACCURACY_METERS = 100f
    const val MIN_RAW_SPEED_MPS = 0.9f

    fun shouldZeroSpeedForWeakSignal(
        rawSpeedMps: Float,
        accuracyMeters: Float?
    ): Boolean {
        val safeRaw = if (rawSpeedMps < 0f || rawSpeedMps.isNaN()) 0f else rawSpeedMps
        val weakAccuracy = accuracyMeters != null && !accuracyMeters.isNaN() && accuracyMeters > MAX_SPEED_ACCURACY_METERS
        return weakAccuracy || safeRaw < MIN_RAW_SPEED_MPS
    }

    fun filterDisplayedSpeedMps(
        rawSpeedMps: Float,
        accuracyMeters: Float?
    ): Float {
        val safeRaw = if (rawSpeedMps < 0f || rawSpeedMps.isNaN()) 0f else rawSpeedMps
        return if (shouldZeroSpeedForWeakSignal(safeRaw, accuracyMeters)) 0f else safeRaw
    }

    fun convertSpeed(speedMps: Float, unit: SpeedUnit): Float {
        val safeSpeed = if (speedMps < 0f || speedMps.isNaN()) 0f else speedMps
        return when (unit) {
            SpeedUnit.KMH -> safeSpeed * MPS_TO_KMH
            SpeedUnit.MPH -> safeSpeed * MPS_TO_MPH
            SpeedUnit.MS -> safeSpeed
            SpeedUnit.KNOTS -> safeSpeed * MPS_TO_KNOTS
        }
    }

    fun convertedDialMaxScale(range: SpeedDialRange, unit: SpeedUnit): Int {
        if (unit == SpeedUnit.KMH) return range.maxKmh
        val rawMps = range.maxKmh / MPS_TO_KMH
        val rawInUnit = convertSpeed(rawMps, unit).toDouble()
        // Round to nearest multiple of 5 so the ones digit is always 0 or 5
        return ((rawInUnit / 5.0).roundToInt() * 5).coerceAtLeast(5)
    }

    fun dialMajorStep(maxScale: Int): Int {
        return when (maxScale) {
            10 -> 2
            15 -> 5
            20 -> 5
            30 -> 5
            45 -> 5
            85 -> 15
            100 -> 20
            160 -> 20
            185 -> 30
            280 -> 40
            300 -> 50
            540 -> 90
            620 -> 100
            1000 -> 200
            else -> {
                val rough = (maxScale / 6.0).roundToInt().coerceAtLeast(1)
                ((rough / 5.0).roundToInt() * 5).coerceAtLeast(5)
            }
        }
    }

    fun convertAltitude(altitudeMeters: Double, unit: AltitudeUnit): Double {
        return when (unit) {
            AltitudeUnit.METERS -> altitudeMeters
            AltitudeUnit.FEET -> altitudeMeters * METERS_TO_FEET
        }
    }

    fun formatSpeedValue(speedMps: Float, unit: SpeedUnit): String {
        val converted = convertSpeed(speedMps, unit)
        return if (converted >= 100f) {
            String.format(Locale.US, "%.0f", converted)
        } else {
            String.format(Locale.US, "%.1f", converted)
        }
    }

    fun formatAltitudeValue(altitudeMeters: Double, unit: AltitudeUnit): String {
        val converted = convertAltitude(altitudeMeters, unit)
        return String.format(Locale.US, "%.1f", converted)
    }

    fun convertTemperature(celsius: Double, unit: TemperatureUnit): Double {
        return when (unit) {
            TemperatureUnit.CELSIUS -> celsius
            TemperatureUnit.FAHRENHEIT -> celsius * 9.0 / 5.0 + 32.0
        }
    }

    fun formatTemperatureValue(celsius: Double, unit: TemperatureUnit): String {
        val converted = convertTemperature(celsius, unit)
        return "${converted.roundToInt()}°"
    }

    fun formatLatitude(latitude: Double, format: CoordinateFormat): String {
        val hemisphere = if (latitude >= 0.0) "N" else "S"
        return when (format) {
            CoordinateFormat.DECIMAL_DEGREES -> {
                String.format(Locale.US, "%.6f° %s", abs(latitude), hemisphere)
            }
            CoordinateFormat.DMS -> formatDms(abs(latitude), hemisphere)
        }
    }

    fun formatLongitude(longitude: Double, format: CoordinateFormat): String {
        val hemisphere = if (longitude >= 0.0) "E" else "W"
        return when (format) {
            CoordinateFormat.DECIMAL_DEGREES -> {
                String.format(Locale.US, "%.6f° %s", abs(longitude), hemisphere)
            }
            CoordinateFormat.DMS -> formatDms(abs(longitude), hemisphere)
        }
    }

    private fun formatDms(absDegrees: Double, hemisphere: String): String {
        val degrees = floor(absDegrees).toInt()
        val minutesFull = (absDegrees - degrees) * 60.0
        val minutes = floor(minutesFull).toInt()
        val seconds = (minutesFull - minutes) * 60.0
        return String.format(Locale.US, "%d° %02d' %04.1f\" %s", degrees, minutes, seconds, hemisphere)
    }

    fun dynamicMaxDialScale(currentConvertedSpeed: Float, unit: SpeedUnit): Float {
        val base = unit.baseMaxScale
        if (currentConvertedSpeed <= base) return base
        val step = unit.majorStep * 2f
        val multiples = kotlin.math.ceil((currentConvertedSpeed - base) / step)
        return base + multiples * step
    }

    @StringRes
    fun cardinalResId(azimuthDegrees: Float): Int {
        val normalized = ((azimuthDegrees % 360f) + 360f) % 360f
        return when (((normalized + 22.5f) / 45f).roundToInt().let { ((normalized + 22.5f) / 45f).toInt() % 8 }) {
            0 -> R.string.cardinal_n
            1 -> R.string.cardinal_ne
            2 -> R.string.cardinal_e
            3 -> R.string.cardinal_se
            4 -> R.string.cardinal_s
            5 -> R.string.cardinal_sw
            6 -> R.string.cardinal_w
            else -> R.string.cardinal_nw
        }
    }
}

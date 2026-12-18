package com.example

import com.example.data.WeatherRepository
import com.example.model.AltitudeUnit
import com.example.model.CoordinateFormat
import com.example.model.SpeedDialRange
import com.example.model.SpeedUnit
import com.example.model.TelemetryFormatter
import com.example.model.TemperatureUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `speed conversions match expected units`() {
        val mps = 10f
        assertEquals(36f, TelemetryFormatter.convertSpeed(mps, SpeedUnit.KMH), 0.01f)
        assertEquals(22.369f, TelemetryFormatter.convertSpeed(mps, SpeedUnit.MPH), 0.01f)
        assertEquals(10f, TelemetryFormatter.convertSpeed(mps, SpeedUnit.MS), 0.01f)
        assertEquals(19.438f, TelemetryFormatter.convertSpeed(mps, SpeedUnit.KNOTS), 0.01f)
    }

    @Test
    fun `altitude conversions match meters and feet`() {
        assertEquals(100.0, TelemetryFormatter.convertAltitude(100.0, AltitudeUnit.METERS), 0.001)
        assertEquals(328.084, TelemetryFormatter.convertAltitude(100.0, AltitudeUnit.FEET), 0.01)
    }

    @Test
    fun `temperature conversions match celsius and fahrenheit`() {
        assertEquals(0.0, TelemetryFormatter.convertTemperature(0.0, TemperatureUnit.CELSIUS), 0.001)
        assertEquals(32.0, TelemetryFormatter.convertTemperature(0.0, TemperatureUnit.FAHRENHEIT), 0.01)
        assertEquals(77.0, TelemetryFormatter.convertTemperature(25.0, TemperatureUnit.FAHRENHEIT), 0.01)
        assertEquals("77°", TelemetryFormatter.formatTemperatureValue(25.0, TemperatureUnit.FAHRENHEIT))
    }

    @Test
    fun `coordinate formatting supports DD and DMS`() {
        val latDd = TelemetryFormatter.formatLatitude(37.774929, CoordinateFormat.DECIMAL_DEGREES)
        assertEquals("37.774929° N", latDd)

        val lonDms = TelemetryFormatter.formatLongitude(-122.419416, CoordinateFormat.DMS)
        assertTrue(lonDms.startsWith("122° 25'"))
        assertTrue(lonDms.endsWith("W"))
    }

    @Test
    fun `cardinal direction maps accurately`() {
        assertEquals(R.string.cardinal_n, TelemetryFormatter.cardinalResId(0f))
        assertEquals(R.string.cardinal_n, TelemetryFormatter.cardinalResId(355f))
        assertEquals(R.string.cardinal_e, TelemetryFormatter.cardinalResId(90f))
        assertEquals(R.string.cardinal_sw, TelemetryFormatter.cardinalResId(225f))
    }

    @Test
    fun `weather repository parses 16 day forecast plus 40 day seasonal outlook`() {
        val repo = WeatherRepository()

        val forecastDates = (1..16).joinToString(",") { "\"2026-12-${String.format("%02d", it)}\"" }
        val forecastCodes = (1..16).joinToString(",") { "0" }
        val forecastMax = (1..16).joinToString(",") { "${20.0 + it * 0.1}" }
        val forecastMin = (1..16).joinToString(",") { "${10.0 + it * 0.1}" }

        val forecastJson = """
            {
              "timezone": "Asia/Shanghai",
              "current": {
                "time": "2026-12-01T10:00",
                "temperature_2m": 18.5,
                "apparent_temperature": 17.8,
                "relative_humidity_2m": 62,
                "wind_speed_10m": 3.4,
                "wind_direction_10m": 120,
                "surface_pressure": 1016.0,
                "weather_code": 1,
                "is_day": 1
              },
              "hourly": {
                "time": ["2026-12-01T10:00", "2026-12-01T11:00"],
                "temperature_2m": [18.5, 19.2],
                "weather_code": [1, 2],
                "precipitation_probability": [10, 20],
                "wind_speed_10m": [3.4, 3.8],
                "is_day": [1, 1]
              },
              "daily": {
                "time": [$forecastDates],
                "weather_code": [$forecastCodes],
                "temperature_2m_max": [$forecastMax],
                "temperature_2m_min": [$forecastMin]
              }
            }
        """.trimIndent()

        val seasonalDates = (1..40).joinToString(",") { i ->
            val month = if (i <= 31) 12 else 1
            val day = if (i <= 31) i else i - 31
            val year = if (i <= 31) 2026 else 2027
            "\"${String.format("%04d-%02d-%02d", year, month, day)}\""
        }
        val m1Max = (1..40).joinToString(",") { "18.0" }
        val m2Max = (1..40).joinToString(",") { "22.0" }
        val m1Min = (1..40).joinToString(",") { "9.0" }
        val m1Precip = (1..40).joinToString(",") { "0.5" }

        val seasonalJson = """
            {
              "daily": {
                "time": [$seasonalDates],
                "temperature_2m_max_member01": [$m1Max],
                "temperature_2m_max_member02": [$m2Max],
                "temperature_2m_min_member01": [$m1Min],
                "precipitation_sum_member01": [$m1Precip]
              }
            }
        """.trimIndent()

        val report = repo.parseWeatherReport(
            forecastRawJson = forecastJson,
            seasonalRawJson = seasonalJson,
            locationName = "Shanghai",
            isCurrentGpsLocation = true,
            latitude = 31.23,
            longitude = 121.47
        )

        assertEquals(40, report.daily.size)
        assertFalse(report.daily[0].isExtendedOutlook)
        assertFalse(report.daily[15].isExtendedOutlook)
        assertTrue(report.daily[16].isExtendedOutlook)
        assertEquals(20.0, report.daily[16].tempMaxC, 0.01)
        assertEquals(2, report.hourly.size)
    }

    @Test
    fun `geocoding parser extracts city search results`() {
        val repo = WeatherRepository()
        val json = """
            {
              "results": [
                {
                  "id": 1816670,
                  "name": "Beijing",
                  "latitude": 39.9075,
                  "longitude": 116.39723,
                  "country": "China",
                  "admin1": "Beijing"
                }
              ]
            }
        """.trimIndent()
        val cities = repo.parseGeocodingResults(json)
        assertEquals(1, cities.size)
        assertEquals("Beijing", cities[0].name)
        assertEquals("China", cities[0].country)
    }

    @Test
    fun `speed dial ranges convert to all units and round to 0 or 5`() {
        val expected = mapOf(
            SpeedUnit.KMH to listOf(30, 160, 300, 1000),
            SpeedUnit.MPH to listOf(20, 100, 185, 620),
            SpeedUnit.MS to listOf(10, 45, 85, 280),
            SpeedUnit.KNOTS to listOf(15, 85, 160, 540)
        )

        SpeedUnit.entries.forEach { unit ->
            val expectedForUnit = expected.getValue(unit)
            SpeedDialRange.entries.forEachIndexed { idx, range ->
                val maxScale = TelemetryFormatter.convertedDialMaxScale(range, unit)
                assertEquals(expectedForUnit[idx], maxScale)
                assertTrue("Max scale $maxScale should end in 0 or 5", maxScale % 5 == 0)
                assertTrue(TelemetryFormatter.dialMajorStep(maxScale) > 0)
            }
        }
    }

    @Test
    fun `speed is zeroed when accuracy exceeds 100m or raw speed is below 0_9 mps`() {
        assertTrue(TelemetryFormatter.shouldZeroSpeedForWeakSignal(rawSpeedMps = 5.0f, accuracyMeters = 100.1f))
        assertEquals(0f, TelemetryFormatter.filterDisplayedSpeedMps(rawSpeedMps = 5.0f, accuracyMeters = 120f), 0.001f)

        assertTrue(TelemetryFormatter.shouldZeroSpeedForWeakSignal(rawSpeedMps = 0.89f, accuracyMeters = 15.0f))
        assertEquals(0f, TelemetryFormatter.filterDisplayedSpeedMps(rawSpeedMps = 0.89f, accuracyMeters = 15.0f), 0.001f)

        assertFalse(TelemetryFormatter.shouldZeroSpeedForWeakSignal(rawSpeedMps = 0.9f, accuracyMeters = 100.0f))
        assertEquals(0.9f, TelemetryFormatter.filterDisplayedSpeedMps(rawSpeedMps = 0.9f, accuracyMeters = 100.0f), 0.001f)

        assertFalse(TelemetryFormatter.shouldZeroSpeedForWeakSignal(rawSpeedMps = 3.2f, accuracyMeters = null))
        assertEquals(3.2f, TelemetryFormatter.filterDisplayedSpeedMps(rawSpeedMps = 3.2f, accuracyMeters = null), 0.001f)
    }
}

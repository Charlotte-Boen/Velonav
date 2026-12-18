package com.example.data

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import com.example.model.CitySearchResult
import com.example.model.CurrentWeather
import com.example.model.DailyWeatherPoint
import com.example.model.HourlyWeatherPoint
import com.example.model.WeatherCodeMapper
import com.example.model.WeatherReport
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

class WeatherRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private val moshi = Moshi.Builder().build()
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    )

    suspend fun searchCities(query: String, languageTag: String): List<CitySearchResult> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@withContext emptyList()

            val apiLang = when (languageTag.lowercase(Locale.US)) {
                "zh", "fr", "de", "es", "ar", "ja", "ko", "pt", "it" -> languageTag.lowercase(Locale.US)
                else -> "en"
            }

            val url = "https://geocoding-api.open-meteo.com/v1/search".toHttpUrl().newBuilder()
                .addQueryParameter("name", trimmed)
                .addQueryParameter("count", "8")
                .addQueryParameter("language", apiLang)
                .addQueryParameter("format", "json")
                .build()

            val body = executeGet(url.toString())
            parseGeocodingResults(body)
        }

    suspend fun resolvePlaceName(
        context: Context,
        latitude: Double,
        longitude: Double,
        locale: Locale
    ): String? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        try {
            val geocoder = Geocoder(context.applicationContext, locale)
            val addresses: List<Address>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(latitude, longitude, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            if (cont.isActive) cont.resume(addresses)
                        }

                        override fun onError(errorMessage: String?) {
                            if (cont.isActive) cont.resume(null)
                        }
                    })
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(latitude, longitude, 1)
            }

            val first = addresses?.firstOrNull() ?: return@withContext null
            val primary = first.locality ?: first.subAdminArea ?: first.adminArea
            val secondary = first.adminArea?.takeIf { it != primary } ?: first.countryName
            listOfNotNull(
                primary?.takeIf { it.isNotBlank() },
                secondary?.takeIf { it.isNotBlank() }
            ).joinToString(", ").takeIf { it.isNotBlank() }
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun fetchWeatherReport(
        latitude: Double,
        longitude: Double,
        locationName: String,
        isCurrentGpsLocation: Boolean
    ): WeatherReport = withContext(Dispatchers.IO) {
        coroutineScope {
            val forecastDeferred = async {
                val url = "https://api.open-meteo.com/v1/forecast".toHttpUrl().newBuilder()
                    .addQueryParameter("latitude", String.format(Locale.US, "%.5f", latitude))
                    .addQueryParameter("longitude", String.format(Locale.US, "%.5f", longitude))
                    .addQueryParameter(
                        "current",
                        "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,surface_pressure,wind_speed_10m,wind_direction_10m"
                    )
                    .addQueryParameter(
                        "hourly",
                        "temperature_2m,weather_code,precipitation_probability,wind_speed_10m,is_day"
                    )
                    .addQueryParameter(
                        "daily",
                        "weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,uv_index_max,precipitation_probability_max,precipitation_sum"
                    )
                    .addQueryParameter("forecast_days", "16")
                    .addQueryParameter("wind_speed_unit", "ms")
                    .addQueryParameter("timezone", "auto")
                    .build()
                executeGet(url.toString())
            }

            val seasonalDeferred = async {
                runCatching {
                    val url = "https://seasonal-api.open-meteo.com/v1/seasonal".toHttpUrl().newBuilder()
                        .addQueryParameter("latitude", String.format(Locale.US, "%.5f", latitude))
                        .addQueryParameter("longitude", String.format(Locale.US, "%.5f", longitude))
                        .addQueryParameter(
                            "daily",
                            "temperature_2m_max,temperature_2m_min,precipitation_sum"
                        )
                        .addQueryParameter("forecast_days", "40")
                        .addQueryParameter("timezone", "auto")
                        .build()
                    executeGet(url.toString())
                }.getOrNull()
            }

            val forecastRaw = forecastDeferred.await()
            val seasonalRaw = seasonalDeferred.await()

            parseWeatherReport(
                forecastRawJson = forecastRaw,
                seasonalRawJson = seasonalRaw,
                locationName = locationName,
                isCurrentGpsLocation = isCurrentGpsLocation,
                latitude = latitude,
                longitude = longitude
            )
        }
    }

    private fun executeGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}: $bodyStr")
            }
            return bodyStr
        }
    }

    internal fun parseGeocodingResults(rawJson: String): List<CitySearchResult> {
        val root = mapAdapter.fromJson(rawJson) ?: return emptyList()
        val results = root["results"].asListOfMaps() ?: return emptyList()
        return results.mapIndexedNotNull { idx, item ->
            val name = item["name"].asString()?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
            val lat = item["latitude"].asDouble() ?: return@mapIndexedNotNull null
            val lon = item["longitude"].asDouble() ?: return@mapIndexedNotNull null
            CitySearchResult(
                id = item["id"].asLong() ?: idx.toLong(),
                name = name,
                country = item["country"].asString().orEmpty(),
                admin1 = item["admin1"].asString()?.takeIf { it.isNotBlank() },
                latitude = lat,
                longitude = lon
            )
        }
    }

    internal fun parseWeatherReport(
        forecastRawJson: String,
        seasonalRawJson: String?,
        locationName: String,
        isCurrentGpsLocation: Boolean,
        latitude: Double,
        longitude: Double
    ): WeatherReport {
        val forecastMap = mapAdapter.fromJson(forecastRawJson)
            ?: throw IOException("Empty forecast JSON")
        val seasonalMap = seasonalRawJson?.let { raw ->
            runCatching { mapAdapter.fromJson(raw) }.getOrNull()
        }

        val timezone = forecastMap["timezone"].asString() ?: "UTC"
        val currentMap = forecastMap["current"].asMap()
            ?: throw IOException("Missing current weather block")
        val currentTimeIso = currentMap["time"].asString().orEmpty()

        val current = CurrentWeather(
            temperatureC = currentMap["temperature_2m"].asDouble() ?: 0.0,
            apparentTemperatureC = currentMap["apparent_temperature"].asDouble() ?: 0.0,
            humidityPercent = currentMap["relative_humidity_2m"].asInt() ?: 0,
            windSpeedMps = currentMap["wind_speed_10m"].asDouble() ?: 0.0,
            windDirectionDeg = currentMap["wind_direction_10m"].asInt() ?: 0,
            pressureHpa = currentMap["surface_pressure"].asDouble() ?: 1013.0,
            weatherCode = currentMap["weather_code"].asInt() ?: 0,
            isDay = (currentMap["is_day"].asInt() ?: 1) == 1
        )

        val hourly = parseHourlyPoints(forecastMap["hourly"].asMap(), currentTimeIso)
        val primaryDaily = parsePrimaryDailyPoints(forecastMap["daily"].asMap())
        val combinedDaily = mergeExtendedSeasonalDays(primaryDaily, seasonalMap)

        return WeatherReport(
            locationName = locationName,
            isCurrentGpsLocation = isCurrentGpsLocation,
            latitude = latitude,
            longitude = longitude,
            timezone = timezone,
            current = current,
            hourly = hourly,
            daily = combinedDaily,
            fetchedAtMillis = System.currentTimeMillis()
        )
    }

    private fun parseHourlyPoints(
        hourlyMap: Map<String, Any?>?,
        currentTimeIso: String
    ): List<HourlyWeatherPoint> {
        if (hourlyMap == null) return emptyList()
        val times = hourlyMap["time"].asStringList() ?: return emptyList()
        val temps = hourlyMap["temperature_2m"].asDoubleList() ?: return emptyList()
        val codes = hourlyMap["weather_code"].asIntList()
        val precipProbs = hourlyMap["precipitation_probability"].asIntList()
        val windSpeeds = hourlyMap["wind_speed_10m"].asDoubleList()
        val isDays = hourlyMap["is_day"].asIntList()

        val currentHourPrefix = if (currentTimeIso.length >= 13) currentTimeIso.substring(0, 13) else ""
        var startIndex = 0
        if (currentHourPrefix.isNotEmpty()) {
            for (i in times.indices) {
                val t = times[i].orEmpty()
                if (t.length >= 13 && t.substring(0, 13) >= currentHourPrefix) {
                    startIndex = i
                    break
                }
            }
        }

        val endIndex = minOf(times.size, startIndex + 24)
        val result = ArrayList<HourlyWeatherPoint>(24)
        for (i in startIndex until endIndex) {
            val iso = times[i].orEmpty()
            val hourLabel = if (iso.length >= 16) iso.substring(11, 16) else iso
            val temp = temps.getOrNull(i) ?: continue
            result.add(
                HourlyWeatherPoint(
                    isoTime = iso,
                    hourLabel = hourLabel,
                    temperatureC = temp,
                    weatherCode = codes?.getOrNull(i) ?: 0,
                    precipitationProbability = precipProbs?.getOrNull(i) ?: 0,
                    windSpeedMps = windSpeeds?.getOrNull(i) ?: 0.0,
                    isDay = (isDays?.getOrNull(i) ?: 1) == 1
                )
            )
        }
        return result
    }

    private fun parsePrimaryDailyPoints(dailyMap: Map<String, Any?>?): List<DailyWeatherPoint> {
        if (dailyMap == null) return emptyList()
        val dates = dailyMap["time"].asStringList() ?: return emptyList()
        val codes = dailyMap["weather_code"].asIntList()
        val maxTemps = dailyMap["temperature_2m_max"].asDoubleList() ?: return emptyList()
        val minTemps = dailyMap["temperature_2m_min"].asDoubleList() ?: return emptyList()
        val sunrises = dailyMap["sunrise"].asStringList()
        val sunsets = dailyMap["sunset"].asStringList()
        val uvMaxes = dailyMap["uv_index_max"].asDoubleList()
        val precipProbs = dailyMap["precipitation_probability_max"].asIntList()
        val precipSums = dailyMap["precipitation_sum"].asDoubleList()

        val list = ArrayList<DailyWeatherPoint>(dates.size)
        for (i in dates.indices) {
            val tMax = maxTemps.getOrNull(i) ?: continue
            val tMin = minTemps.getOrNull(i) ?: continue
            list.add(
                DailyWeatherPoint(
                    isoDate = dates[i].orEmpty(),
                    dayIndex = i,
                    weatherCode = codes?.getOrNull(i) ?: 0,
                    tempMinC = tMin,
                    tempMaxC = tMax,
                    precipitationProbMax = precipProbs?.getOrNull(i)?.takeIf { it >= 0 },
                    precipitationSumMm = precipSums?.getOrNull(i),
                    uvIndexMax = uvMaxes?.getOrNull(i),
                    sunriseIso = sunrises?.getOrNull(i)?.takeIf { it.isNotBlank() },
                    sunsetIso = sunsets?.getOrNull(i)?.takeIf { it.isNotBlank() },
                    isExtendedOutlook = false
                )
            )
        }
        return list
    }

    private fun mergeExtendedSeasonalDays(
        primaryDays: List<DailyWeatherPoint>,
        seasonalMap: Map<String, Any?>?
    ): List<DailyWeatherPoint> {
        if (seasonalMap == null) return primaryDays
        val dailyMap = seasonalMap["daily"].asMap() ?: return primaryDays
        val dates = dailyMap["time"].asStringList() ?: return primaryDays

        val existingDates = primaryDays.mapTo(HashSet()) { it.isoDate }
        val merged = primaryDays.toMutableList()

        val maxMeans = extractDailySeriesOrMemberMean(dailyMap, "temperature_2m_max", dates.size)
        val minMeans = extractDailySeriesOrMemberMean(dailyMap, "temperature_2m_min", dates.size)
        val precipMeans = extractDailySeriesOrMemberMean(dailyMap, "precipitation_sum", dates.size)

        for (i in dates.indices) {
            if (merged.size >= 40) break
            val isoDate = dates[i].orEmpty()
            if (isoDate.isBlank() || isoDate in existingDates) continue

            val tMax = maxMeans?.getOrNull(i)?.takeIf { !it.isNaN() } ?: continue
            val tMin = minMeans?.getOrNull(i)?.takeIf { !it.isNaN() } ?: continue
            val precipMm = precipMeans?.getOrNull(i)?.takeIf { !it.isNaN() }

            merged.add(
                DailyWeatherPoint(
                    isoDate = isoDate,
                    dayIndex = merged.size,
                    weatherCode = WeatherCodeMapper.inferCodeFromPrecipitation(precipMm),
                    tempMinC = minOf(tMin, tMax),
                    tempMaxC = maxOf(tMin, tMax),
                    precipitationProbMax = null,
                    precipitationSumMm = precipMm,
                    uvIndexMax = null,
                    sunriseIso = null,
                    sunsetIso = null,
                    isExtendedOutlook = true
                )
            )
            existingDates.add(isoDate)
        }
        return merged.take(40)
    }

    private fun extractDailySeriesOrMemberMean(
        dailyMap: Map<String, Any?>,
        baseKey: String,
        length: Int
    ): List<Double>? {
        val direct = dailyMap[baseKey].asDoubleList()
        if (direct != null) {
            return List(length) { idx -> direct.getOrNull(idx) ?: Double.NaN }
        }

        val memberLists = dailyMap.entries
            .filter { it.key.startsWith("${baseKey}_member") }
            .mapNotNull { it.value.asDoubleList() }
        if (memberLists.isEmpty()) return null

        return List(length) { idx ->
            var sum = 0.0
            var count = 0
            for (list in memberLists) {
                val v = list.getOrNull(idx)
                if (v != null && !v.isNaN()) {
                    sum += v
                    count++
                }
            }
            if (count > 0) sum / count else Double.NaN
        }
    }
}

@Suppress("UNCHECKED_CAST")
private fun Any?.asMap(): Map<String, Any?>? = this as? Map<String, Any?>

@Suppress("UNCHECKED_CAST")
private fun Any?.asListOfMaps(): List<Map<String, Any?>>? =
    (this as? List<*>)?.mapNotNull { it as? Map<String, Any?> }

private fun Any?.asString(): String? = this as? String

private fun Any?.asDouble(): Double? = (this as? Number)?.toDouble()

private fun Any?.asInt(): Int? = (this as? Number)?.toInt()

private fun Any?.asLong(): Long? = (this as? Number)?.toLong()

private fun Any?.asStringList(): List<String?>? =
    (this as? List<*>)?.map { it as? String }

private fun Any?.asDoubleList(): List<Double?>? =
    (this as? List<*>)?.map { (it as? Number)?.toDouble() }

private fun Any?.asIntList(): List<Int?>? =
    (this as? List<*>)?.map { (it as? Number)?.toInt() }

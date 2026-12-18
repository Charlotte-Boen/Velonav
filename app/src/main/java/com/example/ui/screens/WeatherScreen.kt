package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CitySearchResult
import com.example.model.DailyWeatherPoint
import com.example.model.HourlyWeatherPoint
import com.example.model.SpeedUnit
import com.example.model.TelemetryFormatter
import com.example.model.TemperatureUnit
import com.example.model.WeatherCodeMapper
import com.example.model.WeatherReport
import com.example.model.WeatherUiState
import com.example.ui.TelemetryUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TelemetryAmber
import com.example.ui.theme.TelemetryBlue
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TelemetryEmerald
import com.example.ui.theme.oneUiCardBorder
import com.example.ui.theme.oneUiCardElevation
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun WeatherScreen(
    telemetryState: TelemetryUiState,
    weatherState: WeatherUiState,
    onSearchQueryChange: (String) -> Unit,
    onSearchCities: () -> Unit,
    onSelectManualCity: (CitySearchResult) -> Unit,
    onClearManualCity: () -> Unit,
    onRefreshWeather: () -> Unit,
    onSelectForecastDays: (Int) -> Unit,
    onToggleTemperatureUnit: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    val tempUnit = telemetryState.preferences.temperatureUnit
    val speedUnit = telemetryState.preferences.speedUnit

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        val isWide = maxWidth >= 680.dp

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Location Banner + One-Time City Search Card
            WeatherLocationSearchCard(
                telemetryState = telemetryState,
                weatherState = weatherState,
                searchExpanded = searchExpanded || (!telemetryState.hasLocationPermission && weatherState.manualCity == null),
                onToggleSearch = { searchExpanded = !searchExpanded },
                onSearchQueryChange = onSearchQueryChange,
                onSearchCities = onSearchCities,
                onSelectManualCity = { city ->
                    searchExpanded = false
                    onSelectManualCity(city)
                },
                onClearManualCity = onClearManualCity,
                onRefreshWeather = onRefreshWeather
            )

            // 2. Loading / Error / Empty Location States
            if (weatherState.isLoading && weatherState.report == null) {
                OneUiWeatherStatusCard(
                    isLoading = true,
                    message = stringResource(R.string.weather_loading),
                    onRetry = null
                )
            } else if (weatherState.errorRes != null && weatherState.report == null) {
                OneUiWeatherStatusCard(
                    isLoading = false,
                    message = stringResource(weatherState.errorRes),
                    onRetry = onRefreshWeather
                )
            } else if (weatherState.report == null && !telemetryState.hasLocationPermission && weatherState.manualCity == null) {
                WeatherNeedLocationCard(onRequestLocationPermission = onRequestLocationPermission)
            }

            // 3. Weather Content
            weatherState.report?.let { report ->
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            TodayWeatherHeroCard(
                                report = report,
                                tempUnit = tempUnit,
                                speedUnit = speedUnit,
                                onToggleTemperatureUnit = onToggleTemperatureUnit
                            )
                            HourlyWeatherTrendCard(
                                hourly = report.hourly,
                                tempUnit = tempUnit
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ExtendedDailyForecastCard(
                                daily = report.daily,
                                selectedDays = weatherState.selectedForecastDays,
                                tempUnit = tempUnit,
                                onSelectDays = onSelectForecastDays
                            )
                        }
                    }
                } else {
                    TodayWeatherHeroCard(
                        report = report,
                        tempUnit = tempUnit,
                        speedUnit = speedUnit,
                        onToggleTemperatureUnit = onToggleTemperatureUnit
                    )
                    HourlyWeatherTrendCard(
                        hourly = report.hourly,
                        tempUnit = tempUnit
                    )
                    ExtendedDailyForecastCard(
                        daily = report.daily,
                        selectedDays = weatherState.selectedForecastDays,
                        tempUnit = tempUnit,
                        onSelectDays = onSelectForecastDays
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun WeatherLocationSearchCard(
    telemetryState: TelemetryUiState,
    weatherState: WeatherUiState,
    searchExpanded: Boolean,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchCities: () -> Unit,
    onSelectManualCity: (CitySearchResult) -> Unit,
    onClearManualCity: () -> Unit,
    onRefreshWeather: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val isManualCity = weatherState.manualCity != null
    val activeTitle = when {
        weatherState.manualCity != null -> weatherState.manualCity.name
        weatherState.gpsPlaceName != null -> weatherState.gpsPlaceName
        weatherState.report != null -> weatherState.report.locationName
        telemetryState.hasLocationPermission -> stringResource(R.string.gps_searching)
        else -> stringResource(R.string.weather_current_location)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = oneUiCardBorder(),
        elevation = oneUiCardElevation(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isManualCity) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isManualCity) {
                                    Icons.Rounded.LocationOn
                                } else {
                                    Icons.Rounded.MyLocation
                                },
                                contentDescription = null,
                                tint = if (isManualCity) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = activeTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isManualCity) {
                                stringResource(R.string.weather_temporary_city_badge)
                            } else {
                                stringResource(R.string.weather_current_location)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isManualCity) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                TelemetryEmerald
                            }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isManualCity) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onClearManualCity)
                                .testTag("weather_back_to_gps_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.weather_back_to_gps),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onToggleSearch,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("weather_toggle_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.cd_search_city),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = onRefreshWeather,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("weather_refresh_button")
                    ) {
                        if (weatherState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh_weather),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = searchExpanded) {
                Column(modifier = Modifier.padding(top = 14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = weatherState.searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.weather_search_hint),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(50),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedBorderColor = Color.Transparent,
                                focusedBorderColor = MaterialTheme.colorScheme.primary
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    focusManager.clearFocus()
                                    onSearchCities()
                                }
                            ),
                            trailingIcon = {
                                if (weatherState.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Clear,
                                            contentDescription = stringResource(R.string.cd_clear_search)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("weather_city_search_input")
                        )

                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                onSearchCities()
                            },
                            shape = RoundedCornerShape(50),
                            enabled = weatherState.searchQuery.isNotBlank(),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("weather_city_search_submit")
                        ) {
                            Text(text = stringResource(R.string.weather_search_button))
                        }
                    }

                    if (weatherState.isSearchingCities) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.weather_searching_cities),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (weatherState.searchResults.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                weatherState.searchResults.forEachIndexed { index, city ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            thickness = 0.75.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                focusManager.clearFocus()
                                                onSelectManualCity(city)
                                            }
                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                            .testTag("city_search_result_$index"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = city.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            val sub = city.displaySubtitle()
                                            if (sub.isNotBlank()) {
                                                Text(
                                                    text = sub,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = String.format(
                                                Locale.US,
                                                "%.2f, %.2f",
                                                city.latitude,
                                                city.longitude
                                            ),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    } else if (weatherState.hasSearchedOnce) {
                        Text(
                            text = stringResource(R.string.weather_no_cities_found),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp, start = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayWeatherHeroCard(
    report: WeatherReport,
    tempUnit: TemperatureUnit,
    speedUnit: SpeedUnit,
    onToggleTemperatureUnit: () -> Unit
) {
    val current = report.current
    val todayDaily = report.daily.firstOrNull()
    val visual = WeatherCodeMapper.resolve(current.weatherCode, current.isDay)
    val unitSymbol = stringResource(tempUnit.symbolRes)
    val speedUnitSymbol = stringResource(speedUnit.symbolRes)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = oneUiCardBorder(),
        elevation = oneUiCardElevation(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.weather_today_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onToggleTemperatureUnit)
                        .testTag("weather_temp_unit_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = unitSymbol,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Main Hero Temp + Weather Icon & Condition
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = TelemetryFormatter.formatTemperatureValue(current.temperatureC, tempUnit),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 58.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(
                            R.string.weather_feels_like,
                            TelemetryFormatter.formatTemperatureValue(current.apparentTemperatureC, tempUnit)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (todayDaily != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(
                                R.string.weather_high_low,
                                TelemetryFormatter.formatTemperatureValue(todayDaily.tempMaxC, tempUnit),
                                TelemetryFormatter.formatTemperatureValue(todayDaily.tempMinC, tempUnit)
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = visual.tint.copy(alpha = 0.14f),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = visual.icon,
                                contentDescription = stringResource(visual.labelRes),
                                tint = visual.tint,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(visual.labelRes),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // One UI Grouped Today Details Grid
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        WeatherDetailCell(
                            icon = Icons.Rounded.WaterDrop,
                            label = stringResource(R.string.weather_humidity_label),
                            value = "${current.humidityPercent}%",
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(vertical = 10.dp),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        val convertedWind = TelemetryFormatter.formatSpeedValue(
                            current.windSpeedMps.toFloat(),
                            speedUnit
                        )
                        WeatherDetailCell(
                            icon = Icons.Rounded.Air,
                            label = stringResource(R.string.weather_wind_label),
                            value = "$convertedWind $speedUnitSymbol",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        val uvText = todayDaily?.uvIndexMax?.let {
                            String.format(Locale.US, "%.1f", it)
                        } ?: stringResource(R.string.no_fix_placeholder)
                        WeatherDetailCell(
                            icon = Icons.Rounded.WbSunny,
                            label = stringResource(R.string.weather_uv_label),
                            value = uvText,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(vertical = 10.dp),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        WeatherDetailCell(
                            icon = Icons.Rounded.Compress,
                            label = stringResource(R.string.weather_pressure_label),
                            value = "${current.pressureHpa.roundToInt()} hPa",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val sunriseStr = todayDaily?.sunriseIso?.let { extractTimeHHmm(it) }
                    val sunsetStr = todayDaily?.sunsetIso?.let { extractTimeHHmm(it) }
                    if (sunriseStr != null && sunsetStr != null) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.WbTwilight,
                                    contentDescription = null,
                                    tint = TelemetryAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.weather_sunrise_sunset),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "$sunriseStr / $sunsetStr",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherDetailCell(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun HourlyWeatherTrendCard(
    hourly: List<HourlyWeatherPoint>,
    tempUnit: TemperatureUnit
) {
    if (hourly.isEmpty()) return

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = TelemetryCyan
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val textMeasurer = rememberTextMeasurer()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = oneUiCardBorder(),
        elevation = oneUiCardElevation(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.weather_hourly_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.weather_hourly_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Smooth Hourly Temperature Curve + Rain Probability Bars (cached for 120Hz scroll)
            val temps = remember(hourly, tempUnit) {
                hourly.map { TelemetryFormatter.convertTemperature(it.temperatureC, tempUnit).toFloat() }
            }
            val (paddedMin, range) = remember(temps) {
                val minT = temps.minOrNull() ?: 0f
                val maxT = temps.maxOrNull() ?: 0f
                val span = max(maxT - minT, 4f)
                val pMin = minT - span * 0.25f
                val pMax = maxT + span * 0.30f
                pMin to (pMax - pMin).coerceAtLeast(1f)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .drawWithCache {
                        val leftPad = 14.dp.toPx()
                        val rightPad = 14.dp.toPx()
                        val topPad = 24.dp.toPx()
                        val bottomPad = 22.dp.toPx()
                        val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                        val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                        val pts = Array(temps.size) { idx ->
                            val xFrac = if (temps.size <= 1) 0.5f else idx.toFloat() / (temps.size - 1).toFloat()
                            val yFrac = ((temps[idx] - paddedMin) / range).coerceIn(0f, 1f)
                            Offset(
                                x = leftPad + chartW * xFrac,
                                y = topPad + chartH * (1f - yFrac)
                            )
                        }

                        val barColor = secondaryColor.copy(alpha = 0.22f)
                        val barHalfW = 3.dp.toPx()
                        val barW = 6.dp.toPx()
                        val barCorner = CornerRadius(3.dp.toPx(), 3.dp.toPx())

                        val strokePath = if (pts.size >= 2) {
                            Path().apply {
                                moveTo(pts[0].x, pts[0].y)
                                for (i in 1 until pts.size) {
                                    val prev = pts[i - 1]
                                    val curr = pts[i]
                                    val midX = (prev.x + curr.x) / 2f
                                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                                }
                            }
                        } else null

                        val fillPath = if (strokePath != null) {
                            Path().apply {
                                addPath(strokePath)
                                lineTo(pts.last().x, topPad + chartH)
                                lineTo(pts[0].x, topPad + chartH)
                                close()
                            }
                        } else null

                        val fillBrush = Brush.verticalGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.25f),
                                primaryColor.copy(alpha = 0.01f)
                            ),
                            startY = topPad,
                            endY = topPad + chartH
                        )
                        val lineStroke = Stroke(
                            width = 2.6.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )

                        val step = max(1, hourly.size / 6)
                        val tempStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = onSurfaceColor
                        )
                        val hourStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = labelColor
                        )
                        val labelOffsetPad = 4.dp.toPx()
                        val keyDotR = 3.5.dp.toPx()

                        val keyPoints = ArrayList<Triple<Offset, Pair<TextLayoutResult, Offset>, Pair<TextLayoutResult, Offset>>>()
                        for (idx in pts.indices) {
                            if (idx == 0 || idx == pts.lastIndex || idx % step == 0) {
                                val p = pts[idx]
                                val tempLayout = textMeasurer.measure(text = "${temps[idx].roundToInt()}°", style = tempStyle)
                                val tempTopLeft = Offset(
                                    (p.x - tempLayout.size.width / 2f).coerceIn(0f, size.width - tempLayout.size.width),
                                    (p.y - tempLayout.size.height - labelOffsetPad).coerceAtLeast(0f)
                                )
                                val hourLayout = textMeasurer.measure(text = hourly[idx].hourLabel, style = hourStyle)
                                val hourTopLeft = Offset(
                                    (p.x - hourLayout.size.width / 2f).coerceIn(0f, size.width - hourLayout.size.width),
                                    size.height - hourLayout.size.height
                                )
                                keyPoints.add(Triple(p, tempLayout to tempTopLeft, hourLayout to hourTopLeft))
                            }
                        }

                        onDrawBehind {
                            for (idx in hourly.indices) {
                                val prob = hourly[idx].precipitationProbability
                                if (prob > 5) {
                                    val barH = (prob / 100f) * (chartH * 0.35f)
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset(pts[idx].x - barHalfW, topPad + chartH - barH),
                                        size = Size(barW, barH),
                                        cornerRadius = barCorner
                                    )
                                }
                            }
                            if (strokePath != null && fillPath != null) {
                                drawPath(path = fillPath, brush = fillBrush)
                                drawPath(path = strokePath, color = primaryColor, style = lineStroke)
                            }
                            for (i in 0 until keyPoints.size) {
                                val (p, tempPair, hourPair) = keyPoints[i]
                                drawCircle(color = primaryColor, radius = keyDotR, center = p)
                                drawText(textLayoutResult = tempPair.first, topLeft = tempPair.second)
                                drawText(textLayoutResult = hourPair.first, topLeft = hourPair.second)
                            }
                        }
                    }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Horizontal Scrollable Hourly Breakdown Strip
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(hourly, key = { it.isoTime }) { item ->
                    val visual = WeatherCodeMapper.resolve(item.weatherCode, item.isDay)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = item.hourLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Icon(
                                imageVector = visual.icon,
                                contentDescription = stringResource(visual.labelRes),
                                tint = visual.tint,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (item.precipitationProbability > 0) "${item.precipitationProbability}%" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = TelemetryCyan,
                                modifier = Modifier.height(14.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = TelemetryFormatter.formatTemperatureValue(item.temperatureC, tempUnit),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExtendedDailyForecastCard(
    daily: List<DailyWeatherPoint>,
    selectedDays: Int,
    tempUnit: TemperatureUnit,
    onSelectDays: (Int) -> Unit
) {
    if (daily.isEmpty()) return

    val maxAvailable = daily.size.coerceIn(15, 40)
    val effectiveSelectedDays = selectedDays.coerceIn(15, maxAvailable)
    val visibleDays = daily.take(effectiveSelectedDays)

    val periodMinC = visibleDays.minOf { it.tempMinC }
    val periodMaxC = visibleDays.maxOf { it.tempMaxC }
    val todayLabel = stringResource(R.string.weather_today_day)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = oneUiCardBorder(),
        elevation = oneUiCardElevation(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.weather_daily_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.weather_days_range_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = stringResource(R.string.weather_days_count, visibleDays.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Day Range Pills (15 / 30 / 40) + Fine-tune Slider (15..40)
            val quickChoices = listOf(15, 30, 40).filter { it <= maxAvailable }.ifEmpty { listOf(maxAvailable) }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    quickChoices.forEach { days ->
                        val isSelected = effectiveSelectedDays == days
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                                )
                                .clickable { onSelectDays(days) }
                                .padding(vertical = 8.dp)
                                .testTag("weather_days_pill_$days"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.weather_days_count, days),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (maxAvailable > 15) {
                Slider(
                    value = effectiveSelectedDays.toFloat(),
                    onValueChange = { onSelectDays(it.roundToInt()) },
                    valueRange = 15f..maxAvailable.toFloat(),
                    steps = (maxAvailable - 15 - 1).coerceAtLeast(0),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .testTag("weather_days_slider")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Daily Forecast Rows
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    visibleDays.forEachIndexed { index, day ->
                        if (index > 0) {
                            if (day.isExtendedOutlook && !visibleDays[index - 1].isExtendedOutlook) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = stringResource(R.string.weather_extended_outlook_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            } else {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    thickness = 0.75.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }

                        DailyForecastRow(
                            day = day,
                            isToday = index == 0,
                            todayLabel = todayLabel,
                            periodMinC = periodMinC,
                            periodMaxC = periodMaxC,
                            tempUnit = tempUnit
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyForecastRow(
    day: DailyWeatherPoint,
    isToday: Boolean,
    todayLabel: String,
    periodMinC: Double,
    periodMaxC: Double,
    tempUnit: TemperatureUnit
) {
    val visual = WeatherCodeMapper.resolve(day.weatherCode, isDay = true)
    val dateLabel = remember(day.isoDate, isToday, todayLabel) {
        if (isToday) todayLabel else formatIsoDateShort(day.isoDate)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = dateLabel,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(78.dp),
            maxLines = 1
        )

        Row(
            modifier = Modifier.width(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = visual.icon,
                contentDescription = stringResource(visual.labelRes),
                tint = visual.tint,
                modifier = Modifier.size(20.dp)
            )
            val precipLabel = day.precipitationProbMax?.takeIf { it > 0 }?.let { "$it%" }
            if (precipLabel != null) {
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = precipLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TelemetryCyan,
                    maxLines = 1
                )
            }
        }

        Text(
            text = TelemetryFormatter.formatTemperatureValue(day.tempMinC, tempUnit),
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFontFamily
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(40.dp)
        )

        // One UI Temperature Range Bar (cached Brush for allocation-free 120Hz scrolling)
        val span = max(periodMaxC - periodMinC, 1.0)
        val startFrac = ((day.tempMinC - periodMinC) / span).toFloat().coerceIn(0f, 1f)
        val endFrac = ((day.tempMaxC - periodMinC) / span).toFloat().coerceIn(startFrac, 1f)
        val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .padding(horizontal = 6.dp)
                .drawWithCache {
                    val corner = CornerRadius(size.height / 2f, size.height / 2f)
                    val barLeft = size.width * startFrac
                    val barWidth = max(size.width * (endFrac - startFrac), size.height)
                        .coerceAtMost(size.width - barLeft)
                    val barBrush = Brush.horizontalGradient(
                        colors = listOf(TelemetryBlue, TelemetryCyan, TelemetryAmber)
                    )
                    onDrawBehind {
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = corner
                        )
                        drawRoundRect(
                            brush = barBrush,
                            topLeft = Offset(barLeft, 0f),
                            size = Size(barWidth, size.height),
                            cornerRadius = corner
                        )
                    }
                }
        )

        Text(
            text = TelemetryFormatter.formatTemperatureValue(day.tempMaxC, tempUnit),
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(40.dp)
        )
    }
}

@Composable
private fun OneUiWeatherStatusCard(
    isLoading: Boolean,
    message: String,
    onRetry: (() -> Unit)?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = oneUiCardBorder(),
        elevation = oneUiCardElevation(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.height(12.dp))
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (onRetry != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onRetry, shape = RoundedCornerShape(50)) {
                    Text(text = stringResource(R.string.weather_retry))
                }
            }
        }
    }
}

@Composable
private fun WeatherNeedLocationCard(
    onRequestLocationPermission: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = oneUiCardBorder(),
        elevation = oneUiCardElevation(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = stringResource(R.string.weather_need_location_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.weather_need_location_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onRequestLocationPermission,
                shape = RoundedCornerShape(50)
            ) {
                Text(text = stringResource(R.string.permission_grant_button))
            }
        }
    }
}

private fun extractTimeHHmm(isoDateTime: String): String? {
    val tIdx = isoDateTime.indexOf('T')
    if (tIdx < 0 || isoDateTime.length < tIdx + 6) return null
    return isoDateTime.substring(tIdx + 1, tIdx + 6)
}

private val isoDateParserThreadLocal = ThreadLocal<SimpleDateFormat>()
private val shortDateFormatterThreadLocal = ThreadLocal<Pair<Locale, SimpleDateFormat>>()

private fun formatIsoDateShort(isoDate: String): String {
    return try {
        val parser = isoDateParserThreadLocal.get()
            ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).also { isoDateParserThreadLocal.set(it) }
        val date = parser.parse(isoDate) ?: return isoDate
        val locale = Locale.getDefault()
        val cached = shortDateFormatterThreadLocal.get()
        val formatter = if (cached != null && cached.first == locale) {
            cached.second
        } else {
            SimpleDateFormat("MM/dd EEE", locale).also {
                shortDateFormatterThreadLocal.set(locale to it)
            }
        }
        formatter.format(date)
    } catch (_: Throwable) {
        isoDate
    }
}

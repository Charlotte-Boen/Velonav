package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationSearching
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AltitudeUnit
import com.example.model.AppLanguage
import com.example.model.AppThemeStyle
import com.example.model.CoordinateFormat
import com.example.model.SpeedDialRange
import com.example.model.SpeedUnit
import com.example.model.TelemetryFormatter
import com.example.model.TemperatureUnit
import com.example.model.ThemeMode
import com.example.model.UserPreferences
import com.example.ui.components.transportIcon
import com.example.ui.theme.LocalAppThemeStyle
import com.example.ui.theme.oneUiCardBorder
import com.example.ui.theme.oneUiCardElevation

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    isBackgroundServiceActive: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectThemeStyle: (AppThemeStyle) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectSpeedUnit: (SpeedUnit) -> Unit,
    onSelectSpeedDialRange: (SpeedDialRange) -> Unit,
    onSelectAltitudeUnit: (AltitudeUnit) -> Unit,
    onSelectTemperatureUnit: (TemperatureUnit) -> Unit,
    onSelectCoordinateFormat: (CoordinateFormat) -> Unit,
    onToggleBackgroundService: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = preferences
    val isBgActive = isBackgroundServiceActive

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Section 1: Appearance (Theme Mode & Theme Style)
            OneUiSettingsSection(
                icon = Icons.Rounded.Brightness6,
                title = stringResource(R.string.settings_appearance_section)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = stringResource(R.string.theme_mode_label),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        val themeOptions = listOf(
                            ThemeMode.SYSTEM to R.string.theme_system,
                            ThemeMode.LIGHT to R.string.theme_light,
                            ThemeMode.DARK to R.string.theme_dark
                        )
                        OneUiPillSelector(
                            options = themeOptions.map { (mode, res) ->
                                Triple(
                                    mode,
                                    stringResource(res),
                                    "theme_option_${mode.name.lowercase()}"
                                )
                            },
                            selected = prefs.themeMode,
                            onSelect = onSelectThemeMode
                        )
                    }

                    OneUiInsetDivider()

                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.theme_style_label),
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.secondary,
                                    MaterialTheme.colorScheme.tertiary
                                ).forEach { swatchColor ->
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        val styleOptions = listOf(
                            AppThemeStyle.ONE_UI to R.string.theme_style_one_ui,
                            AppThemeStyle.MATERIAL_YOU to R.string.theme_style_material_you
                        )
                        OneUiPillSelector(
                            options = styleOptions.map { (style, res) ->
                                Triple(
                                    style,
                                    stringResource(res),
                                    "theme_style_${style.name.lowercase()}"
                                )
                            },
                            selected = prefs.themeStyle,
                            onSelect = onSelectThemeStyle
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(
                                if (prefs.themeStyle == AppThemeStyle.MATERIAL_YOU) {
                                    R.string.theme_style_material_you_desc
                                } else {
                                    R.string.theme_style_one_ui_desc
                                }
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Section 2: Language (Expandable Dropdown Selector)
            OneUiSettingsSection(
                icon = Icons.Rounded.Language,
                title = stringResource(R.string.settings_language_section)
            ) {
                LanguageDropdownSelector(
                    selectedLanguage = prefs.appLanguage,
                    onSelectLanguage = onSelectLanguage
                )
            }

            // Section 3: Measurement Units (One UI Grouped List with Inset Hairline Dividers)
            OneUiSettingsSection(
                icon = Icons.Rounded.Straighten,
                title = stringResource(R.string.settings_units_section)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Speed Unit
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = stringResource(R.string.speed_unit_label),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SpeedUnit.entries.forEach { unit ->
                                OneUiOptionPill(
                                    label = stringResource(unit.symbolRes),
                                    selected = prefs.speedUnit == unit,
                                    onClick = { onSelectSpeedUnit(unit) },
                                    modifier = Modifier.testTag("speed_unit_${unit.name.lowercase()}")
                                )
                            }
                        }
                    }

                    OneUiInsetDivider()

                    // Speedometer Dial Range (automatically converted to active SpeedUnit, rounded to 0 or 5)
                    Column(modifier = Modifier.padding(18.dp)) {
                        val speedUnitSymbol = stringResource(prefs.speedUnit.symbolRes)
                        Text(
                            text = "${stringResource(R.string.speed_dial_range_label)} ($speedUnitSymbol)",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SpeedDialRange.entries.forEach { range ->
                                val convertedMax = TelemetryFormatter.convertedDialMaxScale(range, prefs.speedUnit)
                                OneUiOptionPill(
                                    label = "0–$convertedMax $speedUnitSymbol",
                                    selected = prefs.speedDialRange == range,
                                    onClick = { onSelectSpeedDialRange(range) },
                                    leadingIcon = range.transportIcon(),
                                    modifier = Modifier.testTag("settings_speed_range_${range.maxKmh}")
                                )
                            }
                        }
                    }

                    OneUiInsetDivider()

                    // Altitude Unit
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = stringResource(R.string.altitude_unit_label),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OneUiPillSelector(
                            options = AltitudeUnit.entries.map { unit ->
                                Triple(
                                    unit,
                                    stringResource(unit.symbolRes),
                                    "altitude_unit_${unit.name.lowercase()}"
                                )
                            },
                            selected = prefs.altitudeUnit,
                            onSelect = onSelectAltitudeUnit
                        )
                    }

                    OneUiInsetDivider()

                    // Temperature Unit
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = stringResource(R.string.weather_temp_unit_label),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OneUiPillSelector(
                            options = TemperatureUnit.entries.map { unit ->
                                Triple(
                                    unit,
                                    stringResource(unit.symbolRes),
                                    "temp_unit_${unit.name.lowercase()}"
                                )
                            },
                            selected = prefs.temperatureUnit,
                            onSelect = onSelectTemperatureUnit
                        )
                    }

                    OneUiInsetDivider()

                    // Coordinate Format
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = stringResource(R.string.coordinate_format_label),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val coordOptions = listOf(
                            CoordinateFormat.DECIMAL_DEGREES to R.string.coord_dd_full,
                            CoordinateFormat.DMS to R.string.coord_dms_full
                        )
                        OneUiPillSelector(
                            options = coordOptions.map { (fmt, res) ->
                                Triple(
                                    fmt,
                                    stringResource(res),
                                    "coord_format_${fmt.name.lowercase()}"
                                )
                            },
                            selected = prefs.coordinateFormat,
                            onSelect = onSelectCoordinateFormat
                        )
                    }
                }
            }

            // Section 4: Background Location Service & Display
            OneUiSettingsSection(
                icon = Icons.Rounded.LocationSearching,
                title = stringResource(R.string.settings_tracking_section)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OneUiToggleRow(
                        title = stringResource(R.string.bg_service_label),
                        description = stringResource(R.string.bg_service_description),
                        checked = isBgActive,
                        onCheckedChange = onToggleBackgroundService,
                        switchTag = "settings_bg_service_switch"
                    )
                    OneUiInsetDivider()
                    OneUiToggleRow(
                        title = stringResource(R.string.keep_screen_on_label),
                        description = stringResource(R.string.keep_screen_on_desc),
                        checked = prefs.keepScreenOn,
                        onCheckedChange = onToggleKeepScreenOn,
                        switchTag = "settings_keep_screen_on_switch"
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun OneUiSettingsSection(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // Signature One UI external section header above the 26dp rounded container
        Row(
            modifier = Modifier.padding(start = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
            content()
        }
    }
}

@Composable
private fun OneUiInsetDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 18.dp),
        thickness = 0.75.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
private fun <T> OneUiPillSelector(
    options: List<Triple<T, String, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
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
            options.forEach { (value, label, tag) ->
                val isSelected = value == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                        )
                        .clickable { onSelect(value) }
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .testTag(tag),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun OneUiOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            } else if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OneUiToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 14.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag(switchTag)
        )
    }
}

@Composable
private fun LanguageDropdownSelector(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var anchorWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val arrowRotationState: State<Float> = animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "language_dropdown_arrow"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .onSizeChanged { anchorWidthPx = it.width }
                .clip(RoundedCornerShape(18.dp))
                .clickable { expanded = !expanded }
                .testTag("language_dropdown_button"),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = selectedLanguage.shortBadge(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(selectedLanguage.labelRes),
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.settings_language_section),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = arrowRotationState.value }
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .then(
                    if (anchorWidthPx > 0) {
                        Modifier.width(with(density) { anchorWidthPx.toDp() })
                    } else {
                        Modifier.fillMaxWidth(0.85f)
                    }
                )
                .heightIn(max = 360.dp)
        ) {
            AppLanguage.entries.forEach { lang ->
                val isSelected = lang == selectedLanguage
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(lang.labelRes),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            }
                        ) {
                            Text(
                                text = lang.shortBadge(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        onSelectLanguage(lang)
                    },
                    modifier = Modifier
                        .background(
                            if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            } else {
                                Color.Transparent
                            }
                        )
                        .testTag("language_chip_${lang.tag}")
                )
            }
        }
    }
}

private fun AppLanguage.shortBadge(): String = when (this) {
    AppLanguage.SYSTEM -> "AUTO"
    AppLanguage.ZH -> "简体"
    AppLanguage.ZH_TW -> "繁體"
    AppLanguage.EN -> "EN"
    AppLanguage.FR -> "FR"
    AppLanguage.DE -> "DE"
    AppLanguage.ES -> "ES"
    AppLanguage.AR -> "AR"
    AppLanguage.JA -> "JA"
    AppLanguage.KO -> "KO"
    AppLanguage.PT -> "PT"
    AppLanguage.IT -> "IT"
}

package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EnvironmentSensorState
import com.example.model.TelemetryFormatter
import com.example.model.TemperatureUnit
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TelemetryAmber
import com.example.ui.theme.TelemetryCoral
import com.example.ui.theme.TelemetryEmerald
import com.example.ui.theme.oneUiCardBorder
import com.example.ui.theme.oneUiCardElevation
import java.util.Locale

@Composable
fun EnvironmentSensorsCard(
    envState: EnvironmentSensorState,
    temperatureUnit: TemperatureUnit,
    onRequestMicPermission: () -> Unit,
    onToggleTemperatureUnit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val notSupportedText = stringResource(R.string.sensor_not_supported)
    val readingText = stringResource(R.string.sensor_reading)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = oneUiCardBorder(),
        elevation = oneUiCardElevation(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Sensors,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.env_sensors_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 1. Decibel Meter
                    DecibelSensorRow(
                        envState = envState,
                        notSupportedText = notSupportedText,
                        readingText = readingText,
                        onRequestMicPermission = onRequestMicPermission
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    // 2. Barometer
                    val pressureValue = when {
                        !envState.isBarometerSupported -> notSupportedText
                        envState.pressureHpa == null -> readingText
                        else -> "${String.format(Locale.US, "%.1f", envState.pressureHpa)} ${stringResource(R.string.barometer_unit)}"
                    }
                    EnvironmentMetricRow(
                        icon = Icons.Rounded.Compress,
                        label = stringResource(R.string.barometer_label),
                        valueText = pressureValue,
                        isSupported = envState.isBarometerSupported,
                        hasValue = envState.pressureHpa != null,
                        modifier = Modifier.testTag("barometer_sensor_row")
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    // 3. Thermometer
                    val tempUnitStr = stringResource(temperatureUnit.symbolRes)
                    val tempValue = when {
                        !envState.isThermometerSupported -> notSupportedText
                        envState.ambientTempCelsius == null -> readingText
                        else -> {
                            val converted = TelemetryFormatter.convertTemperature(
                                envState.ambientTempCelsius.toDouble(),
                                temperatureUnit
                            )
                            "${String.format(Locale.US, "%.1f", converted)} $tempUnitStr"
                        }
                    }
                    EnvironmentMetricRow(
                        icon = Icons.Rounded.Thermostat,
                        label = stringResource(R.string.thermometer_label),
                        valueText = tempValue,
                        isSupported = envState.isThermometerSupported,
                        hasValue = envState.ambientTempCelsius != null,
                        onClick = if (envState.isThermometerSupported) onToggleTemperatureUnit else null,
                        modifier = Modifier.testTag("thermometer_sensor_row")
                    )
                }
            }
        }
    }
}

@Composable
private fun DecibelSensorRow(
    envState: EnvironmentSensorState,
    notSupportedText: String,
    readingText: String,
    onRequestMicPermission: () -> Unit
) {
    val db = envState.decibelDb
    val levelFractionState: State<Float> = animateFloatAsState(
        targetValue = if (db != null) ((db - 20f) / 90f).coerceIn(0.05f, 1f) else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "decibel_bar_anim"
    )
    val dbColor = when {
        db == null -> MaterialTheme.colorScheme.primary
        db < 55f -> TelemetryEmerald
        db < 75f -> MaterialTheme.colorScheme.primary
        db < 90f -> TelemetryAmber
        else -> TelemetryCoral
    }
    val levelTagRes = when {
        db == null -> null
        db < 50f -> R.string.decibel_level_quiet
        db < 72f -> R.string.decibel_level_normal
        db < 88f -> R.string.decibel_level_loud
        else -> R.string.decibel_level_very_loud
    }

    val clickableModifier = if (envState.isMicHardwareSupported && !envState.hasMicPermission) {
        Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onRequestMicPermission)
    } else {
        Modifier
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(clickableModifier)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag("decibel_sensor_row")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = if (envState.isMicHardwareSupported) dbColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.decibel_label),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (levelTagRes != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = dbColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = stringResource(levelTagRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = dbColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            when {
                !envState.isMicHardwareSupported -> {
                    Text(
                        text = notSupportedText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                !envState.hasMicPermission -> {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onRequestMicPermission)
                            .testTag("decibel_permission_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.decibel_grant_mic),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                db == null -> {
                    Text(
                        text = readingText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                else -> {
                    Text(
                        text = "${String.format(Locale.US, "%.1f", db)} ${stringResource(R.string.decibel_unit)}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = dbColor
                    )
                }
            }
        }

        if (envState.isMicHardwareSupported && envState.hasMicPermission && db != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = levelFractionState.value
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .clip(RoundedCornerShape(50))
                        .background(dbColor)
                )
            }
        }
    }
}

@Composable
private fun EnvironmentMetricRow(
    icon: ImageVector,
    label: String,
    valueText: String,
    isSupported: Boolean,
    hasValue: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSupported) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Text(
            text = valueText,
            style = if (isSupported && hasValue) {
                MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                )
            } else {
                MaterialTheme.typography.labelMedium
            },
            color = when {
                !isSupported -> MaterialTheme.colorScheme.onSurfaceVariant
                hasValue -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

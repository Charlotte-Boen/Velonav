package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.CompassAccuracy
import com.example.model.CompassData
import com.example.model.TelemetryFormatter
import com.example.ui.TelemetryUiState
import com.example.ui.components.CompassRose
import com.example.ui.components.SpiritLevelGauge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.TelemetryEmerald
import com.example.ui.theme.oneUiCardBorder
import com.example.ui.theme.oneUiCardElevation
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

private enum class CompassToolMode {
    COMPASS,
    SPIRIT_LEVEL
}

@Composable
fun CompassScreen(
    uiState: TelemetryUiState,
    compassState: StateFlow<CompassData>,
    modifier: Modifier = Modifier
) {
    var toolMode by rememberSaveable { mutableStateOf(CompassToolMode.COMPASS) }
    var pitchZeroOffset by rememberSaveable { mutableFloatStateOf(0f) }
    var rollZeroOffset by rememberSaveable { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        val isWide = maxWidth >= 680.dp

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Mode Switcher Bar: isolated from 120Hz sensor stream recompositions
            CompassModeToggleBar(
                selectedMode = toolMode,
                onSelectMode = { toolMode = it },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            AnimatedContent(
                targetState = toolMode,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                },
                label = "compass_level_switch"
            ) { activeMode ->
                when (activeMode) {
                    CompassToolMode.COMPASS -> {
                        CompassActiveContent(
                            bearingDegrees = uiState.telemetry.bearingDegrees,
                            compassState = compassState,
                            isWide = isWide
                        )
                    }

                    CompassToolMode.SPIRIT_LEVEL -> {
                        SpiritLevelActiveContent(
                            compassState = compassState,
                            pitchZeroOffset = pitchZeroOffset,
                            rollZeroOffset = rollZeroOffset,
                            isWide = isWide,
                            onCalibrateZero = { pitch, roll ->
                                pitchZeroOffset = pitch
                                rollZeroOffset = roll
                            },
                            onResetZero = {
                                pitchZeroOffset = 0f
                                rollZeroOffset = 0f
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CompassActiveContent(
    bearingDegrees: Float?,
    compassState: StateFlow<CompassData>,
    isWide: Boolean
) {
    val compass by compassState.collectAsStateWithLifecycle()
    val normalizedAzimuth = ((compass.azimuthDegrees % 360f) + 360f) % 360f
    val cardinal = stringResource(TelemetryFormatter.cardinalResId(normalizedAzimuth))

    val accuracyText = when (compass.accuracy) {
        CompassAccuracy.HIGH -> stringResource(R.string.compass_accuracy_high)
        CompassAccuracy.MEDIUM -> stringResource(R.string.compass_accuracy_medium)
        CompassAccuracy.LOW -> stringResource(R.string.compass_accuracy_low)
        CompassAccuracy.UNRELIABLE -> stringResource(R.string.compass_accuracy_unreliable)
        CompassAccuracy.UNAVAILABLE -> stringResource(R.string.compass_accuracy_unavailable)
    }

    val needsCalibration = compass.accuracy == CompassAccuracy.LOW ||
        compass.accuracy == CompassAccuracy.UNRELIABLE

    val gpsCourseText = bearingDegrees?.let { bearing ->
        val deg = ((bearing % 360f) + 360f) % 360f
        val courseCardinal = stringResource(TelemetryFormatter.cardinalResId(deg))
        "${deg.roundToInt()}° $courseCardinal"
    } ?: stringResource(R.string.no_fix_placeholder)

    if (isWide) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Card(
                modifier = Modifier.weight(1f),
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
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CompassRose(
                        azimuthDegrees = normalizedAzimuth,
                        gpsCourseDegrees = bearingDegrees,
                        pitchDegrees = compass.pitchDegrees,
                        rollDegrees = compass.rollDegrees,
                        modifier = Modifier.widthIn(max = 360.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CompassReadoutSection(
                    normalizedAzimuth = normalizedAzimuth,
                    cardinal = cardinal,
                    gpsCourseText = gpsCourseText,
                    accuracyText = accuracyText,
                    pitchDegrees = compass.pitchDegrees,
                    rollDegrees = compass.rollDegrees,
                    isSensorAvailable = compass.isSensorAvailable,
                    needsCalibration = needsCalibration,
                    includeHeadingTile = true
                )
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${normalizedAzimuth.roundToInt()}° $cardinal",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.compass_magnetic_heading),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    CompassRose(
                        azimuthDegrees = normalizedAzimuth,
                        gpsCourseDegrees = bearingDegrees,
                        pitchDegrees = compass.pitchDegrees,
                        rollDegrees = compass.rollDegrees,
                        modifier = Modifier.widthIn(max = 320.dp)
                    )
                }
            }

            CompassReadoutSection(
                normalizedAzimuth = normalizedAzimuth,
                cardinal = cardinal,
                gpsCourseText = gpsCourseText,
                accuracyText = accuracyText,
                pitchDegrees = compass.pitchDegrees,
                rollDegrees = compass.rollDegrees,
                isSensorAvailable = compass.isSensorAvailable,
                needsCalibration = needsCalibration,
                includeHeadingTile = false
            )
        }
    }
}

@Composable
private fun SpiritLevelActiveContent(
    compassState: StateFlow<CompassData>,
    pitchZeroOffset: Float,
    rollZeroOffset: Float,
    isWide: Boolean,
    onCalibrateZero: (Float, Float) -> Unit,
    onResetZero: () -> Unit
) {
    val compass by compassState.collectAsStateWithLifecycle()
    val effectivePitch = compass.pitchDegrees - pitchZeroOffset
    val effectiveRoll = compass.rollDegrees - rollZeroOffset
    val hasZeroOffset = pitchZeroOffset != 0f || rollZeroOffset != 0f

    SpiritLevelContent(
        pitchDegrees = effectivePitch,
        rollDegrees = effectiveRoll,
        isSensorAvailable = compass.isSensorAvailable,
        hasZeroOffset = hasZeroOffset,
        isWide = isWide,
        onCalibrateZero = { onCalibrateZero(compass.pitchDegrees, compass.rollDegrees) },
        onResetZero = onResetZero
    )
}

@Composable
private fun CompassModeToggleBar(
    selectedMode: CompassToolMode,
    onSelectMode: (CompassToolMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp),
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = oneUiCardBorder(),
        shadowElevation = if (LocalIsDarkTheme.current) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val modes = listOf(
                Triple(
                    CompassToolMode.COMPASS,
                    Icons.Rounded.Explore,
                    R.string.compass_mode_compass
                ),
                Triple(
                    CompassToolMode.SPIRIT_LEVEL,
                    Icons.Rounded.Adjust,
                    R.string.compass_mode_level
                )
            )
            modes.forEach { (mode, icon, labelRes) ->
                val isSelected = selectedMode == mode
                val pillBgState: State<Color> = animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = tween(180),
                    label = "compass_mode_pill_bg"
                )
                val tag = if (mode == CompassToolMode.COMPASS) {
                    "compass_mode_compass"
                } else {
                    "compass_mode_level"
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .drawBehind { drawRect(pillBgState.value) }
                        .clickable { onSelectMode(mode) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag(tag),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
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
private fun SpiritLevelContent(
    pitchDegrees: Float,
    rollDegrees: Float,
    isSensorAvailable: Boolean,
    hasZeroOffset: Boolean,
    isWide: Boolean,
    onCalibrateZero: () -> Unit,
    onResetZero: () -> Unit
) {
    val totalTilt = hypot(pitchDegrees, rollDegrees)
    val isFlat = totalTilt <= 1.0f

    if (isWide) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Card(
                modifier = Modifier.weight(1f),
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
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SpiritLevelHeaderRow(totalTilt = totalTilt, isFlat = isFlat)
                    Spacer(modifier = Modifier.height(14.dp))
                    SpiritLevelGauge(
                        pitchDegrees = pitchDegrees,
                        rollDegrees = rollDegrees,
                        modifier = Modifier.widthIn(max = 360.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SpiritLevelDetailsCard(
                    pitchDegrees = pitchDegrees,
                    rollDegrees = rollDegrees,
                    totalTilt = totalTilt,
                    isFlat = isFlat,
                    isSensorAvailable = isSensorAvailable,
                    hasZeroOffset = hasZeroOffset,
                    onCalibrateZero = onCalibrateZero,
                    onResetZero = onResetZero
                )
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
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
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SpiritLevelHeaderRow(totalTilt = totalTilt, isFlat = isFlat)
                    Spacer(modifier = Modifier.height(14.dp))
                    SpiritLevelGauge(
                        pitchDegrees = pitchDegrees,
                        rollDegrees = rollDegrees,
                        modifier = Modifier.widthIn(max = 320.dp)
                    )
                }
            }

            SpiritLevelDetailsCard(
                pitchDegrees = pitchDegrees,
                rollDegrees = rollDegrees,
                totalTilt = totalTilt,
                isFlat = isFlat,
                isSensorAvailable = isSensorAvailable,
                hasZeroOffset = hasZeroOffset,
                onCalibrateZero = onCalibrateZero,
                onResetZero = onResetZero
            )
        }
    }
}

@Composable
private fun SpiritLevelHeaderRow(
    totalTilt: Float,
    isFlat: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = stringResource(R.string.level_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = String.format(Locale.US, "%.1f°", totalTilt),
                style = MaterialTheme.typography.displayMedium,
                color = if (isFlat) TelemetryEmerald else MaterialTheme.colorScheme.primary
            )
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = if (isFlat) {
                TelemetryEmerald.copy(alpha = 0.16f)
            } else {
                MaterialTheme.colorScheme.primaryContainer
            }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isFlat) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = TelemetryEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                }
                Text(
                    text = stringResource(
                        if (isFlat) R.string.level_status_flat else R.string.level_status_tilted
                    ),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isFlat) {
                        TelemetryEmerald
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
            }
        }
    }
}

@Composable
private fun SpiritLevelDetailsCard(
    pitchDegrees: Float,
    rollDegrees: Float,
    totalTilt: Float,
    isFlat: Boolean,
    isSensorAvailable: Boolean,
    hasZeroOffset: Boolean,
    onCalibrateZero: () -> Unit,
    onResetZero: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = oneUiCardBorder(),
        elevation = oneUiCardElevation(),
        colors = CardDefaults.cardColors(
            containerColor = if (!isSensorAvailable) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                CompassStatCell(
                    icon = Icons.Rounded.Adjust,
                    label = stringResource(R.string.level_total_tilt_label),
                    value = String.format(Locale.US, "%.1f°", totalTilt),
                    valueColor = if (isFlat) TelemetryEmerald else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 12.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                CompassStatCell(
                    icon = Icons.Rounded.Tune,
                    label = stringResource(R.string.compass_tilt_label),
                    value = String.format(Locale.US, "%+.1f° / %+.1f°", pitchDegrees, rollDegrees),
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 18.dp),
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                if (!isSensorAvailable) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.level_sensor_unavailable_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                } else {
                    if (hasZeroOffset) {
                        Text(
                            text = stringResource(R.string.level_zero_active_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onCalibrateZero,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("level_zero_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.level_zero_button),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (hasZeroOffset) {
                            OutlinedButton(
                                onClick = onResetZero,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("level_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.level_reset_button),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompassReadoutSection(
    normalizedAzimuth: Float,
    cardinal: String,
    gpsCourseText: String,
    accuracyText: String,
    pitchDegrees: Float,
    rollDegrees: Float,
    isSensorAvailable: Boolean,
    needsCalibration: Boolean,
    includeHeadingTile: Boolean
) {
    if (includeHeadingTile) {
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
                Text(
                    text = stringResource(R.string.compass_magnetic_heading),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${normalizedAzimuth.roundToInt()}° $cardinal",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }

    // One UI Grouped Stats + Accuracy Card
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = oneUiCardBorder(),
        elevation = oneUiCardElevation(),
        colors = CardDefaults.cardColors(
            containerColor = if (needsCalibration || !isSensorAvailable) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                CompassStatCell(
                    icon = Icons.Rounded.Navigation,
                    label = stringResource(R.string.compass_gps_course),
                    value = gpsCourseText,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 12.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                CompassStatCell(
                    icon = Icons.Rounded.Explore,
                    label = stringResource(R.string.compass_tilt_label),
                    value = String.format(Locale.US, "%.0f° / %.0f°", pitchDegrees, rollDegrees),
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 18.dp),
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = if (needsCalibration || !isSensorAvailable) {
                        Icons.Rounded.Warning
                    } else {
                        Icons.Rounded.Info
                    },
                    contentDescription = null,
                    tint = if (needsCalibration || !isSensorAvailable) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "${stringResource(R.string.compass_accuracy_label)}: $accuracyText",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!isSensorAvailable) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.compass_sensor_unavailable_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    } else if (needsCalibration) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.compass_calibration_tip),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompassStatCell(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(modifier = modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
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
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = valueColor
        )
    }
}

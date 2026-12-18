package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AppThemeStyle
import com.example.model.CompassData
import com.example.model.EnvironmentSensorState
import com.example.model.SpeedDialRange
import com.example.model.TelemetryFormatter
import com.example.model.TrackingState
import com.example.ui.TelemetryUiState
import com.example.ui.components.AltitudeChartCard
import com.example.ui.components.CoordinatesCard
import com.example.ui.components.EnvironmentSensorsCard
import com.example.ui.components.SpeedChartCard
import com.example.ui.components.SpeedometerGauge
import com.example.ui.theme.LocalAppThemeStyle
import com.example.ui.theme.TelemetryAmber
import com.example.ui.theme.TelemetryEmerald
import com.example.ui.theme.oneUiCardBorder
import com.example.ui.theme.oneUiCardElevation
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

@Composable
fun DashboardScreen(
    uiState: TelemetryUiState,
    compassState: StateFlow<CompassData>,
    environmentState: StateFlow<EnvironmentSensorState>,
    permissionDeniedOnce: Boolean,
    onRequestLocationPermission: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onToggleBackgroundService: (Boolean) -> Unit,
    onToggleChartRecording: (Boolean) -> Unit,
    onCycleSpeedUnit: () -> Unit,
    onSelectSpeedDialRange: (SpeedDialRange) -> Unit,
    onToggleAltitudeUnit: () -> Unit,
    onToggleTemperatureUnit: () -> Unit,
    onToggleCoordinateFormat: () -> Unit,
    onCopyCoordinates: (String) -> Unit,
    onResetTrip: () -> Unit,
    onOpenCompass: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val isBgActive = uiState.trackingState == TrackingState.BACKGROUND_SERVICE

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
            if (isWide) {
                // Permission Prompt Card
                AnimatedVisibility(visible = !uiState.hasLocationPermission) {
                    PermissionRequestCard(
                        permissionDeniedOnce = permissionDeniedOnce,
                        onRequestLocationPermission = onRequestLocationPermission,
                        onOpenAppSettings = onOpenAppSettings
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SpeedometerCard(
                            uiState = uiState,
                            compassState = compassState,
                            onCycleSpeedUnit = onCycleSpeedUnit,
                            onSelectSpeedDialRange = onSelectSpeedDialRange,
                            onOpenCompass = onOpenCompass
                        )
                        // One UI Grouped Telemetry Status, Background Tracking & Chart Recording Card
                        OneUiStatusCard(
                            uiState = uiState,
                            isBgActive = isBgActive,
                            isChartRecordingEnabled = uiState.preferences.isChartRecordingEnabled,
                            onToggleBackgroundService = { enable ->
                                onToggleBackgroundService(enable)
                            },
                            onToggleChartRecording = onToggleChartRecording,
                            onResetTrip = onResetTrip
                        )
                        SpeedChartCard(
                            currentSpeedMps = uiState.telemetry.speedMps,
                            avgSpeedMps = uiState.telemetry.avgSpeedMps,
                            maxSpeedMps = uiState.telemetry.maxSpeedMps,
                            hasLocationFix = uiState.telemetry.hasLocationFix,
                            samples = uiState.telemetry.speedHistory,
                            speedUnit = uiState.preferences.speedUnit,
                            isChartRecordingEnabled = uiState.preferences.isChartRecordingEnabled,
                            onCycleSpeedUnit = onCycleSpeedUnit,
                            onToggleChartRecording = onToggleChartRecording
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CoordinatesCard(
                            telemetry = uiState.telemetry,
                            coordinateFormat = uiState.preferences.coordinateFormat,
                            altitudeUnit = uiState.preferences.altitudeUnit,
                            onToggleCoordinateFormat = onToggleCoordinateFormat,
                            onCopyCoordinates = onCopyCoordinates
                        )
                        EnvironmentSensorsSection(
                            environmentState = environmentState,
                            temperatureUnit = uiState.preferences.temperatureUnit,
                            onRequestMicPermission = onRequestMicPermission,
                            onToggleTemperatureUnit = onToggleTemperatureUnit
                        )
                        AltitudeChartCard(
                            currentAltitudeMeters = uiState.telemetry.altitudeMeters,
                            minAltitudeMeters = uiState.telemetry.minAltitudeMeters,
                            maxAltitudeMeters = uiState.telemetry.maxAltitudeMeters,
                            elevationGainMeters = uiState.telemetry.elevationGainMeters,
                            samples = uiState.telemetry.altitudeHistory,
                            altitudeUnit = uiState.preferences.altitudeUnit,
                            isChartRecordingEnabled = uiState.preferences.isChartRecordingEnabled,
                            onToggleAltitudeUnit = onToggleAltitudeUnit,
                            onToggleChartRecording = onToggleChartRecording
                        )
                    }
                }
            } else {
                SpeedometerCard(
                    uiState = uiState,
                    compassState = compassState,
                    onCycleSpeedUnit = onCycleSpeedUnit,
                    onSelectSpeedDialRange = onSelectSpeedDialRange,
                    onOpenCompass = onOpenCompass
                )
                // Permission Prompt Card
                AnimatedVisibility(visible = !uiState.hasLocationPermission) {
                    PermissionRequestCard(
                        permissionDeniedOnce = permissionDeniedOnce,
                        onRequestLocationPermission = onRequestLocationPermission,
                        onOpenAppSettings = onOpenAppSettings
                    )
                }
                // One UI Grouped Telemetry Status, Background Tracking & Chart Recording Card
                OneUiStatusCard(
                    uiState = uiState,
                    isBgActive = isBgActive,
                    isChartRecordingEnabled = uiState.preferences.isChartRecordingEnabled,
                    onToggleBackgroundService = { enable ->
                        onToggleBackgroundService(enable)
                    },
                    onToggleChartRecording = onToggleChartRecording,
                    onResetTrip = onResetTrip
                )
                CoordinatesCard(
                    telemetry = uiState.telemetry,
                    coordinateFormat = uiState.preferences.coordinateFormat,
                    altitudeUnit = uiState.preferences.altitudeUnit,
                    onToggleCoordinateFormat = onToggleCoordinateFormat,
                    onCopyCoordinates = onCopyCoordinates
                )
                EnvironmentSensorsSection(
                    environmentState = environmentState,
                    temperatureUnit = uiState.preferences.temperatureUnit,
                    onRequestMicPermission = onRequestMicPermission,
                    onToggleTemperatureUnit = onToggleTemperatureUnit
                )
                SpeedChartCard(
                    currentSpeedMps = uiState.telemetry.speedMps,
                    avgSpeedMps = uiState.telemetry.avgSpeedMps,
                    maxSpeedMps = uiState.telemetry.maxSpeedMps,
                    hasLocationFix = uiState.telemetry.hasLocationFix,
                    samples = uiState.telemetry.speedHistory,
                    speedUnit = uiState.preferences.speedUnit,
                    isChartRecordingEnabled = uiState.preferences.isChartRecordingEnabled,
                    onCycleSpeedUnit = onCycleSpeedUnit,
                    onToggleChartRecording = onToggleChartRecording
                )
                AltitudeChartCard(
                    currentAltitudeMeters = uiState.telemetry.altitudeMeters,
                    minAltitudeMeters = uiState.telemetry.minAltitudeMeters,
                    maxAltitudeMeters = uiState.telemetry.maxAltitudeMeters,
                    elevationGainMeters = uiState.telemetry.elevationGainMeters,
                    samples = uiState.telemetry.altitudeHistory,
                    altitudeUnit = uiState.preferences.altitudeUnit,
                    isChartRecordingEnabled = uiState.preferences.isChartRecordingEnabled,
                    onToggleAltitudeUnit = onToggleAltitudeUnit,
                    onToggleChartRecording = onToggleChartRecording
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun EnvironmentSensorsSection(
    environmentState: StateFlow<EnvironmentSensorState>,
    temperatureUnit: com.example.model.TemperatureUnit,
    onRequestMicPermission: () -> Unit,
    onToggleTemperatureUnit: () -> Unit
) {
    val envState by environmentState.collectAsStateWithLifecycle()
    EnvironmentSensorsCard(
        envState = envState,
        temperatureUnit = temperatureUnit,
        onRequestMicPermission = onRequestMicPermission,
        onToggleTemperatureUnit = onToggleTemperatureUnit
    )
}

@Composable
private fun SpeedometerCard(
    uiState: TelemetryUiState,
    compassState: StateFlow<CompassData>,
    onCycleSpeedUnit: () -> Unit,
    onSelectSpeedDialRange: (SpeedDialRange) -> Unit,
    onOpenCompass: () -> Unit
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
        Column(modifier = Modifier.padding(20.dp)) {
            SpeedometerGauge(
                speedMps = uiState.telemetry.speedMps,
                maxSpeedMps = uiState.telemetry.maxSpeedMps,
                avgSpeedMps = uiState.telemetry.avgSpeedMps,
                speedUnit = uiState.preferences.speedUnit,
                speedDialRange = uiState.preferences.speedDialRange,
                compassState = compassState,
                hasLocationFix = uiState.telemetry.hasLocationFix,
                isWeakSignalSpeedZeroed = uiState.telemetry.isWeakSignalSpeedZeroed,
                onCycleSpeedUnit = onCycleSpeedUnit,
                onSelectSpeedDialRange = onSelectSpeedDialRange,
                onOpenCompass = onOpenCompass
            )
        }
    }
}

@Composable
private fun OneUiStatusCard(
    uiState: TelemetryUiState,
    isBgActive: Boolean,
    isChartRecordingEnabled: Boolean,
    onToggleBackgroundService: (Boolean) -> Unit,
    onToggleChartRecording: (Boolean) -> Unit,
    onResetTrip: () -> Unit
) {
    val pulseAlphaState: State<Float>? = if (isBgActive) {
        val infiniteTransition = rememberInfiniteTransition(label = "bg_pulse")
        infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_alpha"
        )
    } else {
        null
    }

    val altUnit = uiState.preferences.altitudeUnit
    val accuracyText = uiState.telemetry.accuracyMeters?.let { accMeters ->
        val converted = TelemetryFormatter.convertAltitude(accMeters.toDouble(), altUnit)
        val unitLabel = stringResource(altUnit.symbolRes)
        stringResource(
            R.string.gps_accuracy_value,
            "${String.format(Locale.US, "%.0f", converted)} $unitLabel"
        )
    }

    val statusMsg = when {
        !uiState.hasLocationPermission -> stringResource(R.string.gps_paused)
        uiState.telemetry.hasLocationFix && accuracyText != null ->
            "${stringResource(R.string.gps_locked)} · $accuracyText"
        uiState.telemetry.hasLocationFix -> stringResource(R.string.gps_locked)
        else -> stringResource(R.string.gps_searching)
    }

    val isOneUi = LocalAppThemeStyle.current == AppThemeStyle.ONE_UI
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceLowColor = MaterialTheme.colorScheme.surfaceContainerLow
    val statusGradientBrush = remember(primaryColor, surfaceLowColor) {
        Brush.horizontalGradient(
            colors = listOf(
                TelemetryEmerald.copy(alpha = 0.08f),
                primaryColor.copy(alpha = 0.04f),
                surfaceLowColor
            )
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = oneUiCardBorder(),
        elevation = oneUiCardElevation(),
        colors = CardDefaults.cardColors(
            containerColor = surfaceLowColor
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Row: One UI 9 Now-Bar style Live GPS Signal Status + Reset Trip Action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isOneUi && uiState.telemetry.hasLocationFix) {
                            Modifier.background(statusGradientBrush)
                        } else {
                            Modifier
                        }
                    )
                    .padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (uiState.telemetry.hasLocationFix) {
                            TelemetryEmerald.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (uiState.telemetry.hasLocationFix) {
                                    Icons.Rounded.GpsFixed
                                } else {
                                    Icons.Rounded.GpsNotFixed
                                },
                                contentDescription = null,
                                tint = when {
                                    !uiState.hasLocationPermission -> MaterialTheme.colorScheme.onSurfaceVariant
                                    uiState.telemetry.hasLocationFix -> TelemetryEmerald
                                    else -> TelemetryAmber
                                },
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = statusMsg,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        if (uiState.hasLocationPermission && uiState.telemetry.hasLocationFix && uiState.telemetry.isWeakSignalSpeedZeroed) {
                            Text(
                                text = stringResource(R.string.weak_gps_signal_warning),
                                style = MaterialTheme.typography.labelSmall,
                                color = TelemetryAmber,
                                maxLines = 1
                            )
                        }
                        if (isBgActive) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .graphicsLayer { alpha = pulseAlphaState?.value ?: 1f }
                                        .background(TelemetryEmerald, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.bg_service_active),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TelemetryEmerald
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onResetTrip,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reset_trip_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_reset_trip),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 18.dp),
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // Middle Row: Background Location Service Toggle (One UI List Item Row)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleBackgroundService(!isBgActive) }
                    .padding(horizontal = 18.dp, vertical = 12.dp)
                    .testTag("bg_service_toggle_chip"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isBgActive) {
                            Icons.Rounded.NotificationsActive
                        } else {
                            Icons.Rounded.NotificationsOff
                        },
                        contentDescription = null,
                        tint = if (isBgActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.bg_service_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Switch(
                    checked = isBgActive,
                    onCheckedChange = { onToggleBackgroundService(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 18.dp),
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // Bottom Row: Speed & Altitude Chart Recording Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleChartRecording(!isChartRecordingEnabled) }
                    .padding(horizontal = 18.dp, vertical = 12.dp)
                    .testTag("chart_recording_row"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShowChart,
                        contentDescription = null,
                        tint = if (isChartRecordingEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.chart_recording_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Switch(
                    checked = isChartRecordingEnabled,
                    onCheckedChange = onToggleChartRecording,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("chart_recording_switch")
                )
            }
        }
    }
}

@Composable
private fun PermissionRequestCard(
    permissionDeniedOnce: Boolean,
    onRequestLocationPermission: () -> Unit,
    onOpenAppSettings: () -> Unit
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.permission_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (permissionDeniedOnce) {
                    stringResource(R.string.permission_denied_hint)
                } else {
                    stringResource(R.string.permission_description)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onRequestLocationPermission,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("grant_location_permission_button")
                ) {
                    Text(text = stringResource(R.string.permission_grant_button))
                }
                if (permissionDeniedOnce) {
                    OutlinedButton(
                        onClick = onOpenAppSettings,
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.open_settings))
                    }
                }
            }
        }
    }
}

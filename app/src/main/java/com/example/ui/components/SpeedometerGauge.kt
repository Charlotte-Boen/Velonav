package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DirectionsRailway
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.PedalBike
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AppThemeStyle
import com.example.model.CompassData
import com.example.model.SpeedDialRange
import com.example.model.SpeedUnit
import com.example.model.TelemetryFormatter
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppThemeStyle
import com.example.ui.theme.TelemetryAmber
import com.example.ui.theme.TelemetryCyan
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

fun SpeedDialRange.transportIcon(): ImageVector = when (this) {
    SpeedDialRange.RANGE_30 -> Icons.Rounded.PedalBike
    SpeedDialRange.RANGE_160 -> Icons.Rounded.DirectionsCar
    SpeedDialRange.RANGE_300 -> Icons.Rounded.DirectionsRailway
    SpeedDialRange.RANGE_1000 -> Icons.Rounded.Flight
}

private data class CachedMinorTick(
    val frac: Float,
    val start: Offset,
    val end: Offset
)

private data class CachedMajorTick(
    val frac: Float,
    val start: Offset,
    val end: Offset,
    val labelTopLeft: Offset,
    val reachedLayout: TextLayoutResult,
    val unreachedLayout: TextLayoutResult
)

@Composable
fun SpeedometerGauge(
    speedMps: Float,
    maxSpeedMps: Float,
    avgSpeedMps: Float,
    speedUnit: SpeedUnit,
    speedDialRange: SpeedDialRange,
    compassState: StateFlow<CompassData>,
    hasLocationFix: Boolean,
    isWeakSignalSpeedZeroed: Boolean = false,
    onCycleSpeedUnit: () -> Unit,
    onSelectSpeedDialRange: (SpeedDialRange) -> Unit,
    onOpenCompass: () -> Unit,
    modifier: Modifier = Modifier
) {
    val convertedSpeed = TelemetryFormatter.convertSpeed(speedMps, speedUnit)
    val maxScale = TelemetryFormatter.convertedDialMaxScale(speedDialRange, speedUnit)
    val fraction = (convertedSpeed / maxScale.toFloat()).coerceIn(0f, 1f)

    // Keep as State<Float> so 120Hz needle animation reads strictly in Draw phase (0 recompositions/frame)
    val animatedFractionState: State<Float> = animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 140f
        ),
        label = "speed_needle_anim"
    )

    val unitLabel = stringResource(speedUnit.symbolRes)
    val formattedSpeed = if (hasLocationFix) {
        TelemetryFormatter.formatSpeedValue(speedMps, speedUnit)
    } else {
        "0.0"
    }
    val cdText = stringResource(R.string.cd_speedometer, "$formattedSpeed $unitLabel")

    val isOneUi = LocalAppThemeStyle.current == AppThemeStyle.ONE_UI
    val colorPrimary = MaterialTheme.colorScheme.primary
    val colorSecondary = MaterialTheme.colorScheme.secondary
    val colorTrack = MaterialTheme.colorScheme.surfaceVariant
    val colorOnSurface = MaterialTheme.colorScheme.onSurface
    val colorOnSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val colorSurfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh

    val textMeasurer = rememberTextMeasurer()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = cdText },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .aspectRatio(1.06f),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val startAngle = 145f
                        val sweepAngle = 250f
                        val strokeWidth = size.minDimension * 0.064f
                        val diameter = size.minDimension - strokeWidth * 2.2f
                        val topLeft = Offset(
                            (size.width - diameter) / 2f,
                            (size.height - diameter) / 2f + size.minDimension * 0.04f
                        )
                        val arcSize = Size(diameter, diameter)
                        val center = Offset(
                            topLeft.x + diameter / 2f,
                            topLeft.y + diameter / 2f
                        )
                        val radius = diameter / 2f

                        val radialWashBrush = Brush.radialGradient(
                            colors = listOf(
                                colorPrimary.copy(alpha = if (isOneUi) 0.14f else 0.09f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = radius * 1.12f
                        )
                        val activeSweepBrush = Brush.sweepGradient(
                            0.0f to colorPrimary,
                            0.60f to colorPrimary,
                            0.85f to TelemetryCyan,
                            1.0f to colorSecondary,
                            center = center
                        )
                        val arcStroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        val outerHairlineStroke = Stroke(width = 1.dp.toPx())
                        val trackColor = colorTrack.copy(alpha = 0.85f)
                        val oneUiRingColor = colorPrimary.copy(alpha = 0.12f)
                        val minorReachedColor = colorPrimary.copy(alpha = 0.65f)
                        val minorUnreachedColor = colorOnSurfaceVariant.copy(alpha = 0.25f)
                        val majorUnreachedColor = colorOnSurfaceVariant.copy(alpha = 0.72f)
                        val minorStrokePx = 1.2.dp.toPx()
                        val majorStrokePx = 2.6.dp.toPx()

                        val tickOuterRadius = radius - strokeWidth * 0.88f
                        val labelRadius = radius - strokeWidth * 2.25f

                        val minorTickTotal = 28
                        val minorTicks = Array(minorTickTotal + 1) { m ->
                            val tickFrac = m.toFloat() / minorTickTotal.toFloat()
                            val angleRad = (startAngle + sweepAngle * tickFrac) * (PI / 180.0)
                            val cosA = cos(angleRad).toFloat()
                            val sinA = sin(angleRad).toFloat()
                            val innerR = tickOuterRadius - strokeWidth * 0.36f
                            CachedMinorTick(
                                frac = tickFrac,
                                start = Offset(center.x + innerR * cosA, center.y + innerR * sinA),
                                end = Offset(center.x + tickOuterRadius * cosA, center.y + tickOuterRadius * sinA)
                            )
                        }

                        val majorStep = TelemetryFormatter.dialMajorStep(maxScale)
                        val majorValues = buildList {
                            var v = 0
                            while (v < maxScale) {
                                if (maxScale - v >= majorStep * 0.55f || v == 0) {
                                    add(v)
                                }
                                v += majorStep
                            }
                            add(maxScale)
                        }
                        val labelFontSize = if (maxScale >= 1000) 10.sp else 11.sp
                        val reachedStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = labelFontSize,
                            color = colorOnSurface
                        )
                        val unreachedStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = labelFontSize,
                            color = colorOnSurfaceVariant.copy(alpha = 0.8f)
                        )
                        val majorTicks = Array(majorValues.size) { index ->
                            val valueInt = majorValues[index]
                            val tickFrac = valueInt.toFloat() / maxScale.toFloat()
                            val angleRad = (startAngle + sweepAngle * tickFrac) * (PI / 180.0)
                            val cosA = cos(angleRad).toFloat()
                            val sinA = sin(angleRad).toFloat()
                            val innerR = tickOuterRadius - strokeWidth * 0.76f
                            val valueStr = valueInt.toString()
                            val reachedLayout = textMeasurer.measure(text = valueStr, style = reachedStyle)
                            val unreachedLayout = textMeasurer.measure(text = valueStr, style = unreachedStyle)
                            CachedMajorTick(
                                frac = tickFrac,
                                start = Offset(center.x + innerR * cosA, center.y + innerR * sinA),
                                end = Offset(center.x + tickOuterRadius * cosA, center.y + tickOuterRadius * sinA),
                                labelTopLeft = Offset(
                                    center.x + labelRadius * cosA - reachedLayout.size.width / 2f,
                                    center.y + labelRadius * sinA - reachedLayout.size.height / 2f
                                ),
                                reachedLayout = reachedLayout,
                                unreachedLayout = unreachedLayout
                            )
                        }

                        val needleTipR = radius - strokeWidth * 1.15f
                        val needleTailR = radius * 0.14f
                        val halfBase = 4.dp.toPx()
                        val hubOuterR = 12.dp.toPx()
                        val hubInnerR = 5.5.dp.toPx()
                        val needlePath = Path()

                        onDrawBehind {
                            val animatedFraction = animatedFractionState.value
                            val activeSweep = sweepAngle * animatedFraction

                            // Ambient wash + crisp outer hairline ring
                            drawCircle(
                                brush = radialWashBrush,
                                radius = radius * 1.12f,
                                center = center
                            )
                            if (isOneUi) {
                                drawCircle(
                                    color = oneUiRingColor,
                                    radius = radius + strokeWidth * 0.72f,
                                    center = center,
                                    style = outerHairlineStroke
                                )
                            }

                            // Background gauge track
                            drawArc(
                                color = trackColor,
                                startAngle = startAngle,
                                sweepAngle = sweepAngle,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = arcStroke
                            )

                            // Active speed progress arc
                            if (activeSweep > 0.5f) {
                                drawArc(
                                    brush = activeSweepBrush,
                                    startAngle = startAngle,
                                    sweepAngle = activeSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = arcStroke
                                )
                            }

                            // Minor ticks (zero allocations)
                            for (i in minorTicks.indices) {
                                val tick = minorTicks[i]
                                val isReached = tick.frac <= animatedFraction + 0.005f
                                drawLine(
                                    color = if (isReached) minorReachedColor else minorUnreachedColor,
                                    start = tick.start,
                                    end = tick.end,
                                    strokeWidth = minorStrokePx,
                                    cap = StrokeCap.Round
                                )
                            }

                            // Major ticks & pre-measured numeric labels (zero allocations)
                            for (i in majorTicks.indices) {
                                val tick = majorTicks[i]
                                val isReached = tick.frac <= animatedFraction + 0.005f
                                drawLine(
                                    color = if (isReached) colorPrimary else majorUnreachedColor,
                                    start = tick.start,
                                    end = tick.end,
                                    strokeWidth = majorStrokePx,
                                    cap = StrokeCap.Round
                                )
                                drawText(
                                    textLayoutResult = if (isReached) tick.reachedLayout else tick.unreachedLayout,
                                    topLeft = tick.labelTopLeft
                                )
                            }

                            // Precision tapered needle (reusing cached Path via rewind())
                            val needleAngleRad = (startAngle + activeSweep) * (PI / 180.0)
                            val cosN = cos(needleAngleRad).toFloat()
                            val sinN = sin(needleAngleRad).toFloat()
                            val perpCos = -sinN
                            val perpSin = cosN

                            val tipX = center.x + needleTipR * cosN
                            val tipY = center.y + needleTipR * sinN
                            val tailX = center.x - needleTailR * cosN
                            val tailY = center.y - needleTailR * sinN

                            needlePath.rewind()
                            needlePath.moveTo(tipX, tipY)
                            needlePath.lineTo(tailX + halfBase * perpCos, tailY + halfBase * perpSin)
                            needlePath.lineTo(tailX - halfBase * perpCos, tailY - halfBase * perpSin)
                            needlePath.close()
                            drawPath(path = needlePath, color = colorPrimary)

                            // Center pivot hub
                            drawCircle(color = colorSurfaceHigh, radius = hubOuterR, center = center)
                            drawCircle(color = colorPrimary, radius = hubInnerR, center = center)
                        }
                    }
            )

            // Bottom center digital readout inside the open bottom of the 250° dial
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = formattedSpeed,
                    style = MaterialTheme.typography.displayLarge,
                    color = if (hasLocationFix) colorOnSurface else colorOnSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onCycleSpeedUnit)
                            .testTag("speed_unit_cycle_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = unitLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    MiniCompassChip(
                        compassState = compassState,
                        onOpenCompass = onOpenCompass
                    )
                }
            }
        }

        AnimatedVisibility(visible = hasLocationFix && isWeakSignalSpeedZeroed) {
            Column {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = TelemetryAmber.copy(alpha = 0.16f),
                    modifier = Modifier.testTag("weak_signal_warning_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = TelemetryAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.weak_gps_signal_warning),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = TelemetryAmber
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Selectable Dial Range Pill Selector (0-30, 0-160, 0-300, 0-1000 km/h auto-converted & rounded to 0 or 5)
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "${stringResource(R.string.speed_dial_range_label)} ($unitLabel)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SpeedDialRange.entries.forEach { rangeOption ->
                        val isSelected = rangeOption == speedDialRange
                        val convertedMax = TelemetryFormatter.convertedDialMaxScale(rangeOption, speedUnit)
                        val contentColor = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                                )
                                .clickable { onSelectSpeedDialRange(rangeOption) }
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                                .testTag("speed_range_${rangeOption.maxKmh}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = rangeOption.transportIcon(),
                                    contentDescription = null,
                                    tint = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "0–$convertedMax",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = contentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // One UI Grouped Max / Avg Speed Sub-Metrics Strip
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpeedSummaryCell(
                    label = stringResource(R.string.max_speed_label),
                    value = "${TelemetryFormatter.formatSpeedValue(maxSpeedMps, speedUnit)} $unitLabel",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 4.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                SpeedSummaryCell(
                    label = stringResource(R.string.avg_speed_label),
                    value = "${TelemetryFormatter.formatSpeedValue(avgSpeedMps, speedUnit)} $unitLabel",
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SpeedSummaryCell(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = accentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun MiniCompassChip(
    compassState: StateFlow<CompassData>,
    onOpenCompass: () -> Unit
) {
    // Only recompose when the displayed integer heading degree changes (avoids 120Hz text churn on Dashboard)
    val roundedHeadingFlow = remember(compassState) {
        compassState
            .map { data ->
                val norm = ((data.azimuthDegrees % 360f) + 360f) % 360f
                norm.roundToInt() % 360
            }
            .distinctUntilChanged()
    }
    val headingInt by roundedHeadingFlow.collectAsStateWithLifecycle(initialValue = 0)
    val cardinal = stringResource(TelemetryFormatter.cardinalResId(headingInt.toFloat()))
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onOpenCompass)
            .testTag("mini_compass_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Explore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "${headingInt}° $cardinal",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

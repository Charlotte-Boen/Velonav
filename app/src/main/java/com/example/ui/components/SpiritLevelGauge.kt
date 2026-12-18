package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TelemetryEmerald
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun SpiritLevelGauge(
    pitchDegrees: Float,
    rollDegrees: Float,
    modifier: Modifier = Modifier
) {
    val totalTilt = hypot(pitchDegrees, rollDegrees)
    val isFlat = totalTilt <= 1.0f

    // Keep as State<Float> so 120Hz bubble motion executes strictly in Draw phase
    val animPitchState: State<Float> = animateFloatAsState(
        targetValue = pitchDegrees.coerceIn(-45f, 45f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "level_pitch_anim"
    )
    val animRollState: State<Float> = animateFloatAsState(
        targetValue = rollDegrees.coerceIn(-45f, 45f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "level_roll_anim"
    )

    val colorPrimary = MaterialTheme.colorScheme.primary
    val activeAccentState: State<Color> = animateColorAsState(
        targetValue = if (isFlat) TelemetryEmerald else colorPrimary,
        animationSpec = tween(durationMillis = 200),
        label = "level_accent_anim"
    )
    val isFlatState = rememberUpdatedState(isFlat)
    val colorSurfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val colorOutline = MaterialTheme.colorScheme.outlineVariant
    val colorOnSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()

    val tiltSummary = String.format(Locale.US, "%.1f°", totalTilt)
    val cdLevel = stringResource(R.string.cd_spirit_level, tiltSummary)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = cdLevel },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 2D Bullseye Circular Spirit Level (zero per-frame allocations)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val outerR = size.minDimension * 0.44f
                        val bubbleRadius = outerR * 0.14f
                        val maxTravelR = outerR - bubbleRadius - 4.dp.toPx()
                        val targetRingR = bubbleRadius + 4.dp.toPx()

                        val rimStroke = Stroke(width = 2.dp.toPx())
                        val dashedRingStroke = Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                        )
                        val flatTargetStroke = Stroke(width = 2.2.dp.toPx())
                        val normalTargetStroke = Stroke(width = 1.5.dp.toPx())
                        val axisStrokePx = 1.2.dp.toPx()

                        val ringColor = colorOutline.copy(alpha = 0.7f)
                        val axisColor = colorOutline.copy(alpha = 0.65f)
                        val flatRimColor = TelemetryEmerald.copy(alpha = 0.7f)
                        val flatTargetFill = TelemetryEmerald.copy(alpha = 0.22f)
                        val bubbleShadowColor = Color.Black.copy(alpha = 0.14f)
                        val bubbleHighlightColor = Color.White.copy(alpha = 0.85f)

                        // Pre-cache static radial brushes for normal & flat states
                        val glowBrushNormal = Brush.radialGradient(
                            colors = listOf(colorPrimary.copy(alpha = 0.11f), Color.Transparent),
                            center = center,
                            radius = outerR * 1.16f
                        )
                        val glowBrushFlat = Brush.radialGradient(
                            colors = listOf(TelemetryEmerald.copy(alpha = 0.22f), Color.Transparent),
                            center = center,
                            radius = outerR * 1.16f
                        )
                        val dishBrushNormal = Brush.radialGradient(
                            colors = listOf(colorPrimary.copy(alpha = 0.08f), colorSurfaceHigh.copy(alpha = 0.92f)),
                            center = center,
                            radius = outerR
                        )
                        val dishBrushFlat = Brush.radialGradient(
                            colors = listOf(TelemetryEmerald.copy(alpha = 0.18f), colorSurfaceHigh.copy(alpha = 0.92f)),
                            center = center,
                            radius = outerR
                        )
                        // Pre-cached bubble brushes centered at `center`; drawn via translate(dx, dy)
                        val specularOffset = Offset(bubbleRadius * 0.28f, bubbleRadius * 0.28f)
                        val bubbleBrushNormal = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.90f),
                                colorPrimary.copy(alpha = 0.85f),
                                colorPrimary
                            ),
                            center = center - specularOffset,
                            radius = bubbleRadius * 1.35f
                        )
                        val bubbleBrushFlat = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.90f),
                                TelemetryEmerald.copy(alpha = 0.85f),
                                TelemetryEmerald
                            ),
                            center = center - specularOffset,
                            radius = bubbleRadius * 1.35f
                        )

                        val ringStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorOnSurfaceVariant.copy(alpha = 0.75f)
                        )
                        val r15 = maxTravelR * (15f / 45f)
                        val r30 = maxTravelR * (30f / 45f)
                        val label15 = textMeasurer.measure(text = "15°", style = ringStyle)
                        val label30 = textMeasurer.measure(text = "30°", style = ringStyle)
                        val label15Pos = Offset(
                            center.x - label15.size.width / 2f,
                            center.y - r15 - label15.size.height - 2.dp.toPx()
                        )
                        val label30Pos = Offset(
                            center.x - label30.size.width / 2f,
                            center.y - r30 - label30.size.height - 2.dp.toPx()
                        )

                        val axisInset = 6.dp.toPx()
                        val hStart = Offset(center.x - outerR + axisInset, center.y)
                        val hEnd = Offset(center.x + outerR - axisInset, center.y)
                        val vStart = Offset(center.x, center.y - outerR + axisInset)
                        val vEnd = Offset(center.x, center.y + outerR - axisInset)
                        val shadowCenter = center + Offset(0f, 2.dp.toPx())
                        val highlightCenter = center - Offset(bubbleRadius * 0.30f, bubbleRadius * 0.30f)

                        onDrawBehind {
                            val flat = isFlatState.value
                            val activeAccent = activeAccentState.value

                            // Ambient glow + liquid-filled glass dish
                            drawCircle(
                                brush = if (flat) glowBrushFlat else glowBrushNormal,
                                radius = outerR * 1.16f,
                                center = center
                            )
                            drawCircle(
                                brush = if (flat) dishBrushFlat else dishBrushNormal,
                                radius = outerR,
                                center = center
                            )
                            drawCircle(
                                color = if (flat) flatRimColor else colorOutline,
                                radius = outerR,
                                center = center,
                                style = rimStroke
                            )

                            // Concentric 15° & 30° angle rings + pre-measured labels
                            drawCircle(color = ringColor, radius = r15, center = center, style = dashedRingStroke)
                            drawText(textLayoutResult = label15, topLeft = label15Pos)
                            drawCircle(color = ringColor, radius = r30, center = center, style = dashedRingStroke)
                            drawText(textLayoutResult = label30, topLeft = label30Pos)

                            // Crosshair axis lines
                            drawLine(color = axisColor, start = hStart, end = hEnd, strokeWidth = axisStrokePx)
                            drawLine(color = axisColor, start = vStart, end = vEnd, strokeWidth = axisStrokePx)

                            // Center bullseye target ring
                            if (flat) {
                                drawCircle(color = flatTargetFill, radius = targetRingR, center = center)
                            }
                            drawCircle(
                                color = activeAccent.copy(alpha = if (flat) 0.95f else 0.55f),
                                radius = targetRingR,
                                center = center,
                                style = if (flat) flatTargetStroke else normalTargetStroke
                            )

                            // Floating 2D air bubble translated with zero allocations
                            var normX = -animRollState.value / 45f
                            var normY = animPitchState.value / 45f
                            val normMag = hypot(normX, normY)
                            if (normMag > 1f) {
                                normX /= normMag
                                normY /= normMag
                            }
                            val dx = normX * maxTravelR
                            val dy = normY * maxTravelR

                            translate(left = dx, top = dy) {
                                drawCircle(
                                    color = bubbleShadowColor,
                                    radius = bubbleRadius * 1.04f,
                                    center = shadowCenter
                                )
                                drawCircle(
                                    brush = if (flat) bubbleBrushFlat else bubbleBrushNormal,
                                    radius = bubbleRadius,
                                    center = center
                                )
                                drawCircle(
                                    color = bubbleHighlightColor,
                                    radius = bubbleRadius * 0.24f,
                                    center = highlightCenter
                                )
                            }
                        }
                    }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Linear Horizontal Roll Vial
        LinearLevelVialRow(
            label = stringResource(R.string.level_roll_label),
            angleDegrees = rollDegrees,
            animatedAngleState = animRollState,
            invertDirection = true
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Linear Pitch Vial
        LinearLevelVialRow(
            label = stringResource(R.string.level_pitch_label),
            angleDegrees = pitchDegrees,
            animatedAngleState = animPitchState,
            invertDirection = false
        )
    }
}

@Composable
private fun LinearLevelVialRow(
    label: String,
    angleDegrees: Float,
    animatedAngleState: State<Float>,
    invertDirection: Boolean
) {
    val isAxisFlat = abs(angleDegrees) <= 1.0f
    val colorPrimary = MaterialTheme.colorScheme.primary
    val accentState: State<Color> = animateColorAsState(
        targetValue = if (isAxisFlat) TelemetryEmerald else colorPrimary,
        animationSpec = tween(durationMillis = 180),
        label = "vial_accent"
    )
    val isAxisFlatState = rememberUpdatedState(isAxisFlat)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = String.format(Locale.US, "%+.1f°", angleDegrees),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (isAxisFlat) TelemetryEmerald else MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp),
            shape = RoundedCornerShape(50),
            color = trackColor
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val padX = 18.dp.toPx()
                        val usableHalfW = (size.width / 2f - padX).coerceAtLeast(1f)
                        val cy = size.height / 2f
                        val bubbleW = 34.dp.toPx()
                        val bubbleH = size.height - 8.dp.toPx()
                        val bubbleTopY = (size.height - bubbleH) / 2f
                        val maxTravelX = (usableHalfW - bubbleW / 2f).coerceAtLeast(0f)
                        val tubeCorner = CornerRadius(size.height / 2f, size.height / 2f)
                        val bubbleCorner = CornerRadius(bubbleH / 2f, bubbleH / 2f)
                        val bubbleSize = Size(bubbleW, bubbleH)
                        val centeredBubbleTopLeft = Offset(size.width / 2f - bubbleW / 2f, bubbleTopY)

                        val tickStartY = 5.dp.toPx()
                        val tickEndY = 10.dp.toPx()
                        val tickStrokePx = 1.2.dp.toPx()
                        val tickXs = floatArrayOf(
                            size.width / 2f + (-30f / 45f) * usableHalfW,
                            size.width / 2f + (-15f / 45f) * usableHalfW,
                            size.width / 2f + (15f / 45f) * usableHalfW,
                            size.width / 2f + (30f / 45f) * usableHalfW
                        )

                        val gateHalf = bubbleW / 2f + 2.dp.toPx()
                        val gateLeftX = size.width / 2f - gateHalf
                        val gateRightX = size.width / 2f + gateHalf
                        val gateTopY = 2.dp.toPx()
                        val gateBottomY = size.height - 2.dp.toPx()
                        val gateStrokePx = 2.dp.toPx()
                        val gateNormalColor = colorPrimary.copy(alpha = 0.65f)
                        val centerLineColor = outlineColor.copy(alpha = 0.55f)
                        val centerLineStart = Offset(size.width / 2f, cy - 4.dp.toPx())
                        val centerLineEnd = Offset(size.width / 2f, cy + 4.dp.toPx())
                        val centerLineStrokePx = 1.dp.toPx()

                        val bubbleBrushNormal = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.85f), colorPrimary),
                            startY = bubbleTopY,
                            endY = bubbleTopY + bubbleH
                        )
                        val bubbleBrushFlat = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.85f), TelemetryEmerald),
                            startY = bubbleTopY,
                            endY = bubbleTopY + bubbleH
                        )
                        val sign = if (invertDirection) -1f else 1f

                        onDrawBehind {
                            val flat = isAxisFlatState.value
                            val accent = accentState.value

                            drawRoundRect(
                                color = accent.copy(alpha = if (flat) 0.16f else 0.06f),
                                cornerRadius = tubeCorner
                            )

                            for (i in tickXs.indices) {
                                val tx = tickXs[i]
                                drawLine(
                                    color = outlineColor,
                                    start = Offset(tx, tickStartY),
                                    end = Offset(tx, tickEndY),
                                    strokeWidth = tickStrokePx,
                                    cap = StrokeCap.Round
                                )
                            }

                            val frac = (sign * animatedAngleState.value / 45f).coerceIn(-1f, 1f)
                            val dx = frac * maxTravelX
                            translate(left = dx, top = 0f) {
                                drawRoundRect(
                                    brush = if (flat) bubbleBrushFlat else bubbleBrushNormal,
                                    topLeft = centeredBubbleTopLeft,
                                    size = bubbleSize,
                                    cornerRadius = bubbleCorner
                                )
                            }

                            val gateColor = if (flat) TelemetryEmerald else gateNormalColor
                            drawLine(
                                color = gateColor,
                                start = Offset(gateLeftX, gateTopY),
                                end = Offset(gateLeftX, gateBottomY),
                                strokeWidth = gateStrokePx,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = gateColor,
                                start = Offset(gateRightX, gateTopY),
                                end = Offset(gateRightX, gateBottomY),
                                strokeWidth = gateStrokePx,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = centerLineColor,
                                start = centerLineStart,
                                end = centerLineEnd,
                                strokeWidth = centerLineStrokePx
                            )
                        }
                    }
            )
        }
    }
}

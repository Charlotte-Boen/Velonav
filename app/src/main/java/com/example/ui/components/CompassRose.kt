package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.TelemetryFormatter
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private data class CachedCompassTick(
    val start: Offset,
    val end: Offset,
    val color: Color,
    val widthPx: Float
)

private data class CachedCompassLabel(
    val layout: TextLayoutResult,
    val topLeft: Offset
)

@Composable
fun CompassRose(
    azimuthDegrees: Float,
    gpsCourseDegrees: Float?,
    pitchDegrees: Float,
    rollDegrees: Float,
    modifier: Modifier = Modifier
) {
    val normalizedAzimuth = ((azimuthDegrees % 360f) + 360f) % 360f

    // Continuous shortest-arc unwrapping so 359° <-> 0° rotates smoothly at 120fps without jumping
    val continuousTargetState = remember { mutableFloatStateOf(normalizedAzimuth) }
    val prevTarget = continuousTargetState.floatValue
    val prevMod = ((prevTarget % 360f) + 360f) % 360f
    var delta = normalizedAzimuth - prevMod
    if (delta > 180f) delta -= 360f
    if (delta < -180f) delta += 360f
    if (delta != 0f) {
        continuousTargetState.floatValue = prevTarget + delta
    }

    // Keep as State<Float> so 120Hz dial rotation happens purely on GPU via graphicsLayer
    val animatedAzimuthState: State<Float> = animateFloatAsState(
        targetValue = continuousTargetState.floatValue,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "compass_dial_120hz"
    )
    val pitchState = rememberUpdatedState(pitchDegrees)
    val rollState = rememberUpdatedState(rollDegrees)
    val courseState = rememberUpdatedState(gpsCourseDegrees)

    val cardinalN = stringResource(R.string.cardinal_n)
    val cardinalE = stringResource(R.string.cardinal_e)
    val cardinalS = stringResource(R.string.cardinal_s)
    val cardinalW = stringResource(R.string.cardinal_w)
    val cardinalNE = stringResource(R.string.cardinal_ne)
    val cardinalSE = stringResource(R.string.cardinal_se)
    val cardinalSW = stringResource(R.string.cardinal_sw)
    val cardinalNW = stringResource(R.string.cardinal_nw)

    val headingDesc = "${normalizedAzimuth.roundToInt()}° ${stringResource(TelemetryFormatter.cardinalResId(normalizedAzimuth))}"
    val cdCompass = stringResource(R.string.cd_compass, headingDesc)

    val colorPrimary = MaterialTheme.colorScheme.primary
    val colorSecondary = MaterialTheme.colorScheme.secondary
    val colorTertiary = MaterialTheme.colorScheme.tertiary
    val colorOnSurface = MaterialTheme.colorScheme.onSurface
    val colorOnSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val colorSurfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val colorOutline = MaterialTheme.colorScheme.outlineVariant

    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .semantics { contentDescription = cdCompass },
        contentAlignment = Alignment.Center
    ) {
        // Layer 1: Static outer glow, bezel, and fixed top lubber triangle (cached once)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerR = size.minDimension * 0.44f
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(colorPrimary.copy(alpha = 0.12f), Color.Transparent),
                        center = center,
                        radius = outerR * 1.15f
                    )
                    val dialBgColor = colorSurfaceHigh.copy(alpha = 0.8f)
                    val rimStroke = Stroke(width = 1.5.dp.toPx())
                    val lubberTopY = center.y - outerR - 14.dp.toPx()
                    val lubberPath = Path().apply {
                        moveTo(center.x, center.y - outerR + 3.dp.toPx())
                        lineTo(center.x - 7.dp.toPx(), lubberTopY)
                        lineTo(center.x + 7.dp.toPx(), lubberTopY)
                        close()
                    }
                    onDrawBehind {
                        drawCircle(brush = glowBrush, radius = outerR * 1.15f, center = center)
                        drawCircle(color = dialBgColor, radius = outerR, center = center)
                        drawCircle(color = colorOutline, radius = outerR, center = center, style = rimStroke)
                        drawPath(path = lubberPath, color = colorSecondary)
                    }
                }
        )

        // Layer 2: Pre-cached compass rose dial rotated solely via GPU RenderNode at 120Hz
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = -animatedAzimuthState.value
                }
                .drawWithCache {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerR = size.minDimension * 0.44f
                    val innerRingR = outerR * 0.72f
                    val levelRadius = outerR * 0.25f

                    val ticks = ArrayList<CachedCompassTick>(72)
                    val labels = ArrayList<CachedCompassLabel>(16)

                    val degreeStyle = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colorOnSurfaceVariant
                    )
                    val tickInset = 3.dp.toPx()
                    val degLabelR = outerR - 26.dp.toPx()

                    for (deg in 0 until 360 step 5) {
                        val rad = (deg - 90.0) * (PI / 180.0)
                        val cosA = cos(rad).toFloat()
                        val sinA = sin(rad).toFloat()
                        val isCardinal = deg % 90 == 0
                        val isMajor = deg % 30 == 0
                        val isMedium = deg % 15 == 0

                        val tickLen = when {
                            isCardinal -> 16.dp.toPx()
                            isMajor -> 12.dp.toPx()
                            isMedium -> 8.dp.toPx()
                            else -> 5.dp.toPx()
                        }
                        val tickColor = when {
                            deg == 0 -> colorTertiary
                            isCardinal -> colorPrimary
                            isMajor -> colorOnSurface
                            else -> colorOnSurfaceVariant.copy(alpha = 0.45f)
                        }
                        val tickWidth = when {
                            isCardinal -> 3.dp.toPx()
                            isMajor -> 2.dp.toPx()
                            else -> 1.2.dp.toPx()
                        }

                        ticks.add(
                            CachedCompassTick(
                                start = Offset(center.x + (outerR - tickLen) * cosA, center.y + (outerR - tickLen) * sinA),
                                end = Offset(center.x + (outerR - tickInset) * cosA, center.y + (outerR - tickInset) * sinA),
                                color = tickColor,
                                widthPx = tickWidth
                            )
                        )

                        if (isMajor && !isCardinal) {
                            val measured = textMeasurer.measure(text = deg.toString(), style = degreeStyle)
                            labels.add(
                                CachedCompassLabel(
                                    layout = measured,
                                    topLeft = Offset(
                                        center.x + degLabelR * cosA - measured.size.width / 2f,
                                        center.y + degLabelR * sinA - measured.size.height / 2f
                                    )
                                )
                            )
                        }
                    }

                    val cardinals = arrayOf(
                        Triple(0, cardinalN, true),
                        Triple(45, cardinalNE, false),
                        Triple(90, cardinalE, true),
                        Triple(135, cardinalSE, false),
                        Triple(180, cardinalS, true),
                        Triple(225, cardinalSW, false),
                        Triple(270, cardinalW, true),
                        Triple(315, cardinalNW, false)
                    )
                    for (entry in cardinals) {
                        val (deg, label, isPrimaryCardinal) = entry
                        val rad = (deg - 90.0) * (PI / 180.0)
                        val r = if (isPrimaryCardinal) innerRingR * 0.88f else innerRingR * 0.96f
                        val measured = textMeasurer.measure(
                            text = label,
                            style = TextStyle(
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = if (isPrimaryCardinal) 18.sp else 12.sp,
                                fontWeight = if (isPrimaryCardinal) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    deg == 0 -> colorTertiary
                                    isPrimaryCardinal -> colorPrimary
                                    else -> colorOnSurfaceVariant
                                }
                            )
                        )
                        labels.add(
                            CachedCompassLabel(
                                layout = measured,
                                topLeft = Offset(
                                    center.x + (r * cos(rad)).toFloat() - measured.size.width / 2f,
                                    center.y + (r * sin(rad)).toFloat() - measured.size.height / 2f
                                )
                            )
                        )
                    }

                    val northPath = Path().apply {
                        moveTo(center.x, center.y - levelRadius - 20.dp.toPx())
                        lineTo(center.x - 8.dp.toPx(), center.y - levelRadius - 4.dp.toPx())
                        lineTo(center.x + 8.dp.toPx(), center.y - levelRadius - 4.dp.toPx())
                        close()
                    }
                    val courseRadius = outerR - 6.dp.toPx()
                    val courseMarkerR = 5.dp.toPx()

                    onDrawBehind {
                        for (i in 0 until ticks.size) {
                            val t = ticks[i]
                            drawLine(
                                color = t.color,
                                start = t.start,
                                end = t.end,
                                strokeWidth = t.widthPx,
                                cap = StrokeCap.Round
                            )
                        }
                        for (i in 0 until labels.size) {
                            val l = labels[i]
                            drawText(l.layout, topLeft = l.topLeft)
                        }
                        drawPath(northPath, color = colorTertiary)

                        courseState.value?.let { course ->
                            val courseRad = (course - 90.0) * (PI / 180.0)
                            drawCircle(
                                color = colorSecondary,
                                radius = courseMarkerR,
                                center = Offset(
                                    center.x + (courseRadius * cos(courseRad)).toFloat(),
                                    center.y + (courseRadius * sin(courseRad)).toFloat()
                                )
                            )
                        }
                    }
                }
        )

        // Layer 3: Fixed center crosshair + live 120Hz tilt bubble (zero per-frame allocations)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerR = size.minDimension * 0.44f
                    val levelRadius = outerR * 0.25f
                    val maxBubbleOffset = levelRadius - 8.dp.toPx()
                    val ringStroke = Stroke(width = 1.dp.toPx())
                    val ringColor = colorOutline.copy(alpha = 0.6f)
                    val axisColor = colorOutline.copy(alpha = 0.45f)
                    val axisStrokePx = 1.dp.toPx()
                    val bubbleOuterColor = colorPrimary.copy(alpha = 0.35f)
                    val bubbleOuterR = 9.dp.toPx()
                    val bubbleInnerR = 4.dp.toPx()
                    val hStart = Offset(center.x - levelRadius, center.y)
                    val hEnd = Offset(center.x + levelRadius, center.y)
                    val vStart = Offset(center.x, center.y - levelRadius)
                    val vEnd = Offset(center.x, center.y + levelRadius)

                    onDrawBehind {
                        drawCircle(color = ringColor, radius = levelRadius, center = center, style = ringStroke)
                        drawLine(color = axisColor, start = hStart, end = hEnd, strokeWidth = axisStrokePx)
                        drawLine(color = axisColor, start = vStart, end = vEnd, strokeWidth = axisStrokePx)

                        var normBx = -rollState.value / 45f
                        var normBy = pitchState.value / 45f
                        val normMag = hypot(normBx, normBy)
                        if (normMag > 1f) {
                            normBx /= normMag
                            normBy /= normMag
                        }
                        val bubbleCenter = Offset(
                            center.x + normBx * maxBubbleOffset,
                            center.y + normBy * maxBubbleOffset
                        )
                        drawCircle(color = bubbleOuterColor, radius = bubbleOuterR, center = bubbleCenter)
                        drawCircle(color = colorPrimary, radius = bubbleInnerR, center = bubbleCenter)
                    }
                }
        )
    }
}

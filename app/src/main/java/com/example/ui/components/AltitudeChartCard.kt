package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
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
import com.example.model.AltitudeSample
import com.example.model.AltitudeUnit
import com.example.model.TelemetryFormatter
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TelemetryEmerald
import com.example.ui.theme.oneUiCardBorder
import com.example.ui.theme.oneUiCardElevation
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun AltitudeChartCard(
    currentAltitudeMeters: Double?,
    minAltitudeMeters: Double?,
    maxAltitudeMeters: Double?,
    elevationGainMeters: Double,
    samples: List<AltitudeSample>,
    altitudeUnit: AltitudeUnit,
    isChartRecordingEnabled: Boolean,
    onToggleAltitudeUnit: () -> Unit,
    onToggleChartRecording: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val unitStr = stringResource(altitudeUnit.symbolRes)
    var selectedIndex by remember(samples.size) { mutableStateOf<Int?>(null) }

    val displayedAltitude = selectedIndex?.let { idx ->
        samples.getOrNull(idx)?.altitudeMeters
    } ?: currentAltitudeMeters

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val textMeasurer = rememberTextMeasurer()
    val chartCd = stringResource(R.string.cd_altitude_chart)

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
            // One UI Card Header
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
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Terrain,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.altitude_chart_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (samples.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.altitude_samples_count, samples.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isChartRecordingEnabled) {
                                    TelemetryEmerald.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onToggleChartRecording(!isChartRecordingEnabled) }
                                    .testTag("altitude_chart_recording_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .background(
                                                if (isChartRecordingEnabled) TelemetryEmerald else labelColor,
                                                CircleShape
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(
                                            if (isChartRecordingEnabled) {
                                                R.string.chart_recording_active
                                            } else {
                                                R.string.chart_recording_paused
                                            }
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isChartRecordingEnabled) TelemetryEmerald else labelColor
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = displayedAltitude?.let {
                            "${TelemetryFormatter.formatAltitudeValue(it, altitudeUnit)} $unitStr"
                        } ?: stringResource(R.string.no_fix_placeholder),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (selectedIndex != null) secondaryColor else primaryColor
                    )

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onToggleAltitudeUnit)
                            .testTag("altitude_unit_toggle_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = unitStr,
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
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Chart Canvas or Empty / Paused State
            if (samples.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Landscape,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(
                                if (isChartRecordingEnabled) {
                                    R.string.altitude_empty_hint
                                } else {
                                    R.string.altitude_chart_paused_hint
                                }
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val values = remember(samples, altitudeUnit) {
                    samples.map { TelemetryFormatter.convertAltitude(it.altitudeMeters, altitudeUnit).toFloat() }
                }
                val (chartMin, chartMax, range) = remember(values, maxAltitudeMeters, altitudeUnit) {
                    val rawMin = values.minOrNull() ?: 0f
                    val rawMax = values.maxOrNull() ?: 0f
                    val recordedMaxConverted = maxAltitudeMeters?.let {
                        TelemetryFormatter.convertAltitude(it, altitudeUnit).toFloat()
                    } ?: rawMax
                    val cMax = max(recordedMaxConverted, rawMax)
                    val cMin = if (cMax > rawMin) {
                        rawMin - max((cMax - rawMin) * 0.14f, 1f)
                    } else {
                        cMax - 6f
                    }
                    Triple(cMin, cMax, (cMax - cMin).coerceAtLeast(1f))
                }
                val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f) }
                val latestSamples by rememberUpdatedState(samples)

                val selectedIndexState = rememberUpdatedState(selectedIndex)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                        .semantics { contentDescription = chartCd }
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val list = latestSamples
                                if (list.isEmpty()) return@detectTapGestures
                                val idx = ((offset.x / size.width.coerceAtLeast(1)) * (list.size - 1))
                                    .roundToInt()
                                    .coerceIn(0, list.lastIndex)
                                selectedIndex = if (selectedIndex == idx) null else idx
                            }
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragEnd = { selectedIndex = null },
                                onDragCancel = { selectedIndex = null },
                                onHorizontalDrag = { change, _ ->
                                    val list = latestSamples
                                    if (list.isEmpty()) return@detectHorizontalDragGestures
                                    val idx = ((change.position.x / size.width.coerceAtLeast(1)) * (list.size - 1))
                                        .roundToInt()
                                        .coerceIn(0, list.lastIndex)
                                    selectedIndex = idx
                                }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .drawWithCache {
                                val leftPad = 52.dp.toPx()
                                val rightPad = 10.dp.toPx()
                                val topPad = 16.dp.toPx()
                                val bottomPad = 12.dp.toPx()

                                val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                                val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                                val gridColor = outlineColor.copy(alpha = 0.7f)
                                val gridStrokePx = 1.dp.toPx()

                                val gridSteps = 2
                                val gridYs = FloatArray(gridSteps + 1)
                                val gridLayouts = Array<TextLayoutResult>(gridSteps + 1) { g ->
                                    val frac = g.toFloat() / gridSteps.toFloat()
                                    gridYs[g] = topPad + chartH * frac
                                    val altVal = chartMax - range * frac
                                    val labelTxt = if (g == 0) {
                                        String.format(Locale.US, "%.1f", altVal)
                                    } else {
                                        String.format(Locale.US, "%.0f", altVal)
                                    }
                                    textMeasurer.measure(
                                        text = labelTxt,
                                        style = TextStyle(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = if (g == 0) FontWeight.Bold else FontWeight.Normal,
                                            color = if (g == 0) primaryColor else labelColor
                                        )
                                    )
                                }
                                val labelPadEnd = 6.dp.toPx()

                                val pts = Array(values.size) { index ->
                                    val v = values[index]
                                    val xFrac = if (values.size == 1) 0.5f else index.toFloat() / (values.size - 1).toFloat()
                                    val yFrac = ((v - chartMin) / range).coerceIn(0f, 1f)
                                    Offset(
                                        x = leftPad + chartW * xFrac,
                                        y = topPad + chartH * (1f - yFrac)
                                    )
                                }

                                val strokePath = if (pts.size > 1) {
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
                                        primaryColor.copy(alpha = 0.28f),
                                        primaryColor.copy(alpha = 0.02f)
                                    ),
                                    startY = topPad,
                                    endY = topPad + chartH
                                )
                                val lineStroke = Stroke(
                                    width = 2.8.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                                val singleDotR = 5.dp.toPx()
                                val endGlowR = 7.dp.toPx()
                                val endDotR = 4.dp.toPx()
                                val endGlowColor = primaryColor.copy(alpha = 0.22f)
                                val scrubLineColor = secondaryColor.copy(alpha = 0.8f)
                                val scrubLineStrokePx = 1.5.dp.toPx()
                                val scrubOuterR = 6.5.dp.toPx()
                                val scrubInnerR = 4.5.dp.toPx()

                                onDrawBehind {
                                    for (g in 0..gridSteps) {
                                        val y = gridYs[g]
                                        drawLine(
                                            color = gridColor,
                                            start = Offset(leftPad, y),
                                            end = Offset(size.width - rightPad, y),
                                            strokeWidth = gridStrokePx,
                                            pathEffect = dashEffect
                                        )
                                        val measured = gridLayouts[g]
                                        drawText(
                                            textLayoutResult = measured,
                                            topLeft = Offset(
                                                (leftPad - measured.size.width - labelPadEnd).coerceAtLeast(0f),
                                                y - measured.size.height / 2f
                                            )
                                        )
                                    }

                                    if (pts.size == 1) {
                                        drawCircle(color = primaryColor, radius = singleDotR, center = pts[0])
                                    } else if (strokePath != null && fillPath != null) {
                                        drawPath(path = fillPath, brush = fillBrush)
                                        drawPath(path = strokePath, color = primaryColor, style = lineStroke)
                                        val lastPt = pts[pts.lastIndex]
                                        drawCircle(color = endGlowColor, radius = endGlowR, center = lastPt)
                                        drawCircle(color = primaryColor, radius = endDotR, center = lastPt)
                                    }

                                    selectedIndexState.value?.let { idx ->
                                        if (idx in pts.indices) {
                                            val selPt = pts[idx]
                                            drawLine(
                                                color = scrubLineColor,
                                                start = Offset(selPt.x, topPad),
                                                end = Offset(selPt.x, topPad + chartH),
                                                strokeWidth = scrubLineStrokePx
                                            )
                                            drawCircle(color = surfaceColor, radius = scrubOuterR, center = selPt)
                                            drawCircle(color = secondaryColor, radius = scrubInnerR, center = selPt)
                                        }
                                    }
                                }
                            }
                    )
                }

                Text(
                    text = stringResource(R.string.altitude_scrub_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // One UI Grouped Min / Max / Elevation Gain Strip with Vertical Dividers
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
                    AltitudeSummaryCell(
                        label = stringResource(R.string.altitude_min_label),
                        value = minAltitudeMeters?.let {
                            "${TelemetryFormatter.formatAltitudeValue(it, altitudeUnit)} $unitStr"
                        } ?: stringResource(R.string.no_fix_placeholder),
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = 4.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    AltitudeSummaryCell(
                        label = stringResource(R.string.altitude_max_label),
                        value = maxAltitudeMeters?.let {
                            "${TelemetryFormatter.formatAltitudeValue(it, altitudeUnit)} $unitStr"
                        } ?: stringResource(R.string.no_fix_placeholder),
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = 4.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    AltitudeSummaryCell(
                        label = stringResource(R.string.altitude_gain_label),
                        value = "+${TelemetryFormatter.formatAltitudeValue(elevationGainMeters, altitudeUnit)} $unitStr",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AltitudeSummaryCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

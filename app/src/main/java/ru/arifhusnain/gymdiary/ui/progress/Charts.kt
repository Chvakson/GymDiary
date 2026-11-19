package ru.arifhusnain.gymdiary.ui.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun BarChart(
    values: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    selectedIndex: Int? = null,
    onPointClick: ((Int) -> Unit)? = null,
) {
    val barColor = MaterialTheme.colorScheme.primary
    val selectedColor = MaterialTheme.colorScheme.tertiary
    val axisColor = MaterialTheme.colorScheme.outline
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val measurer = rememberTextMeasurer()
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    Box(
        modifier
            .fillMaxWidth()
            .height(180.dp)
            .padding(top = 8.dp)
            .onSizeChanged { boxSize = it }
            .pointerInput(values, boxSize, onPointClick) {
                if (onPointClick == null || values.isEmpty() || boxSize.width == 0) return@pointerInput
                detectTapGestures { tap ->
                    val w = boxSize.width.toFloat()
                    val left = 8.dp.toPx()
                    val gap = 8.dp.toPx()
                    val barW = ((w - left * 2 - gap * (values.size - 1)) / values.size)
                        .coerceAtLeast(8.dp.toPx())
                    val index = values.indices.minByOrNull { i ->
                        val x = left + i * (barW + gap) + barW / 2f
                        abs(tap.x - x)
                    } ?: return@detectTapGestures
                    val x = left + index * (barW + gap)
                    if (tap.x in (x - 4.dp.toPx())..(x + barW + 4.dp.toPx())) {
                        onPointClick(index)
                    }
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (values.isEmpty()) return@Canvas
            val max = values.max().coerceAtLeast(1f)
            val left = 8.dp.toPx()
            val bottomPad = 28.dp.toPx()
            val top = 8.dp.toPx()
            val chartH = size.height - bottomPad - top
            val gap = 8.dp.toPx()
            val barW = ((size.width - left * 2 - gap * (values.size - 1)) / values.size)
                .coerceAtLeast(8.dp.toPx())
            values.forEachIndexed { i, v ->
                val h = (v / max) * chartH
                val x = left + i * (barW + gap)
                val y = top + chartH - h
                drawRect(
                    color = if (i == selectedIndex) selectedColor else barColor,
                    topLeft = Offset(x, y),
                    size = Size(barW, h.coerceAtLeast(2.dp.toPx())),
                )
                val label = labels.getOrElse(i) { "" }
                val short = if (label.length > 10) label.take(9) + "…" else label
                val layout = measurer.measure(short, labelStyle)
                drawText(
                    layout,
                    topLeft = Offset(
                        x + (barW - layout.size.width) / 2f,
                        size.height - layout.size.height,
                    ),
                )
            }
            drawLine(
                color = axisColor,
                start = Offset(left, top + chartH),
                end = Offset(size.width - left, top + chartH),
                strokeWidth = 1.dp.toPx(),
            )
        }
    }
}

/** Line chart with optional real-time X axis from [epochDays] (workout dates). */
@Composable
fun LineChart(
    values: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    epochDays: List<Long> = emptyList(),
    lineColor: Color = MaterialTheme.colorScheme.primary,
    pointColor: Color = MaterialTheme.colorScheme.tertiary,
    selectedIndex: Int? = null,
    onPointClick: ((Int) -> Unit)? = null,
) {
    val axisColor = MaterialTheme.colorScheme.outline
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val measurer = rememberTextMeasurer()
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val days = remember(values, epochDays) {
        if (epochDays.size == values.size) epochDays else emptyList()
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(200.dp)
            .padding(top = 8.dp)
            .onSizeChanged { boxSize = it }
            .pointerInput(values, days, boxSize, onPointClick) {
                if (onPointClick == null || values.isEmpty() || boxSize.width == 0) return@pointerInput
                detectTapGestures { tap ->
                    val w = boxSize.width.toFloat()
                    val h = boxSize.height.toFloat()
                    val left = 36.dp.toPx()
                    val right = 8.dp.toPx()
                    val bottomPad = 28.dp.toPx()
                    val top = 12.dp.toPx()
                    val min = values.min()
                    val max = values.max().coerceAtLeast(min + 1f)
                    val chartW = w - left - right
                    val chartH = h - bottomPad - top
                    fun xAt(i: Int): Float = timedX(i, values.size, days, left, chartW)
                    fun yAt(v: Float): Float {
                        val t = (v - min) / (max - min)
                        return top + chartH * (1f - t)
                    }
                    val hit = 20.dp.toPx()
                    val index = values.indices.minByOrNull { i ->
                        hypot((tap.x - xAt(i)).toDouble(), (tap.y - yAt(values[i])).toDouble())
                    } ?: return@detectTapGestures
                    val dist = hypot(
                        (tap.x - xAt(index)).toDouble(),
                        (tap.y - yAt(values[index])).toDouble(),
                    )
                    if (dist <= hit) onPointClick(index)
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (values.isEmpty()) return@Canvas
            val left = 36.dp.toPx()
            val right = 8.dp.toPx()
            val bottomPad = 28.dp.toPx()
            val top = 12.dp.toPx()
            val min = values.min()
            val max = values.max().coerceAtLeast(min + 1f)
            val chartW = size.width - left - right
            val chartH = size.height - bottomPad - top
            fun xAt(i: Int): Float = timedX(i, values.size, days, left, chartW)
            fun yAt(v: Float): Float {
                val t = (v - min) / (max - min)
                return top + chartH * (1f - t)
            }
            drawLine(
                color = axisColor,
                start = Offset(left, top),
                end = Offset(left, top + chartH),
                strokeWidth = 1.dp.toPx(),
            )
            drawLine(
                color = axisColor,
                start = Offset(left, top + chartH),
                end = Offset(left + chartW, top + chartH),
                strokeWidth = 1.dp.toPx(),
            )
            val maxLayout = measurer.measure(max.toInt().toString(), labelStyle)
            val minLayout = measurer.measure(min.toInt().toString(), labelStyle)
            drawText(maxLayout, topLeft = Offset(0f, top - 4.dp.toPx()))
            drawText(minLayout, topLeft = Offset(0f, top + chartH - minLayout.size.height))
            if (values.size == 1) {
                drawCircle(
                    pointColor,
                    radius = if (selectedIndex == 0) 7.dp.toPx() else 5.dp.toPx(),
                    center = Offset(xAt(0), yAt(values[0])),
                )
            } else {
                val path = Path()
                values.forEachIndexed { i, v ->
                    val p = Offset(xAt(i), yAt(v))
                    if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                }
                drawPath(
                    path,
                    color = lineColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
                values.forEachIndexed { i, v ->
                    drawCircle(
                        pointColor,
                        radius = if (i == selectedIndex) 6.dp.toPx() else 4.dp.toPx(),
                        center = Offset(xAt(i), yAt(v)),
                    )
                }
            }
            val first = labels.firstOrNull().orEmpty()
            val last = labels.lastOrNull().orEmpty()
            val firstLayout = measurer.measure(first, labelStyle)
            val lastLayout = measurer.measure(last, labelStyle)
            drawText(firstLayout, topLeft = Offset(left, size.height - firstLayout.size.height))
            if (labels.size > 1 && first != last) {
                drawText(
                    lastLayout,
                    topLeft = Offset(
                        (size.width - right - lastLayout.size.width).coerceAtLeast(left),
                        size.height - lastLayout.size.height,
                    ),
                )
            }
        }
    }
}

/** Purple volume area behind Progress chart lines (~33% alpha). */
val ProgressVolumeFillPurple = Color(0xFF7C3AED).copy(alpha = 0.33f)

/**
 * One chart, two Y-axes: [primaryValues] (left, e.g. weight) and
 * [secondaryValues] (right, e.g. reps). Optional [volumeValues] drawn as a
 * purple filled area behind the lines (peaks → baseline). Same timed X as [LineChart].
 */
@Composable
fun DualLineChart(
    primaryValues: List<Float>,
    secondaryValues: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    epochDays: List<Long> = emptyList(),
    volumeValues: List<Float> = emptyList(),
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = Color(0xFF1E3A8A),
    primaryPointColor: Color = MaterialTheme.colorScheme.tertiary,
    secondaryPointColor: Color = Color(0xFF3B82F6),
    volumeFillColor: Color = ProgressVolumeFillPurple,
    selectedIndex: Int? = null,
    onPointClick: ((Int) -> Unit)? = null,
) {
    val axisColor = MaterialTheme.colorScheme.outline
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val primaryLabelStyle = MaterialTheme.typography.labelSmall.copy(color = primaryColor)
    val secondaryLabelStyle = MaterialTheme.typography.labelSmall.copy(color = secondaryColor)
    val measurer = rememberTextMeasurer()
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val count = minOf(primaryValues.size, secondaryValues.size)
    val days = remember(count, epochDays) {
        if (epochDays.size == count) epochDays else emptyList()
    }
    val volumes = remember(count, volumeValues) {
        if (volumeValues.size == count) volumeValues else emptyList()
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(220.dp)
            .padding(top = 8.dp)
            .onSizeChanged { boxSize = it }
            .pointerInput(primaryValues, secondaryValues, days, boxSize, onPointClick) {
                if (onPointClick == null || count == 0 || boxSize.width == 0) return@pointerInput
                detectTapGestures { tap ->
                    val w = boxSize.width.toFloat()
                    val h = boxSize.height.toFloat()
                    val left = 40.dp.toPx()
                    val right = 40.dp.toPx()
                    val bottomPad = 28.dp.toPx()
                    val top = 12.dp.toPx()
                    val chartW = w - left - right
                    fun xAt(i: Int): Float = timedX(i, count, days, left, chartW)
                    val hit = 22.dp.toPx()
                    val index = (0 until count).minByOrNull { i ->
                        abs(tap.x - xAt(i))
                    } ?: return@detectTapGestures
                    if (abs(tap.x - xAt(index)) <= hit && tap.y in top..(h - bottomPad)) {
                        onPointClick(index)
                    }
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (count == 0) return@Canvas
            val left = 40.dp.toPx()
            val right = 40.dp.toPx()
            val bottomPad = 28.dp.toPx()
            val top = 12.dp.toPx()
            val chartW = size.width - left - right
            val chartH = size.height - bottomPad - top
            val baselineY = top + chartH
            val pMin = primaryValues.take(count).min()
            val pMax = primaryValues.take(count).max().coerceAtLeast(pMin + 1f)
            val sMin = secondaryValues.take(count).min()
            val sMax = secondaryValues.take(count).max().coerceAtLeast(sMin + 1f)
            fun xAt(i: Int): Float = timedX(i, count, days, left, chartW)
            fun yPrimary(v: Float): Float {
                val t = (v - pMin) / (pMax - pMin)
                return top + chartH * (1f - t)
            }
            fun ySecondary(v: Float): Float {
                val t = (v - sMin) / (sMax - sMin)
                return top + chartH * (1f - t)
            }
            drawLine(
                color = axisColor,
                start = Offset(left, top),
                end = Offset(left, top + chartH),
                strokeWidth = 1.dp.toPx(),
            )
            drawLine(
                color = axisColor,
                start = Offset(left + chartW, top),
                end = Offset(left + chartW, top + chartH),
                strokeWidth = 1.dp.toPx(),
            )
            drawLine(
                color = axisColor,
                start = Offset(left, top + chartH),
                end = Offset(left + chartW, top + chartH),
                strokeWidth = 1.dp.toPx(),
            )
            // Volume area behind lines: peaks → baseline, ~33% purple.
            if (volumes.isNotEmpty()) {
                val vMax = volumes.max().coerceAtLeast(1f)
                fun yVolume(v: Float): Float {
                    val t = (v / vMax).coerceIn(0f, 1f)
                    return top + chartH * (1f - t)
                }
                if (count == 1) {
                    val x = xAt(0)
                    val y = yVolume(volumes[0])
                    val half = 10.dp.toPx()
                    drawRect(
                        color = volumeFillColor,
                        topLeft = Offset(x - half, y),
                        size = Size(half * 2f, (baselineY - y).coerceAtLeast(0f)),
                    )
                } else {
                    val area = Path()
                    for (i in 0 until count) {
                        val p = Offset(xAt(i), yVolume(volumes[i]))
                        if (i == 0) area.moveTo(p.x, p.y) else area.lineTo(p.x, p.y)
                    }
                    area.lineTo(xAt(count - 1), baselineY)
                    area.lineTo(xAt(0), baselineY)
                    area.close()
                    drawPath(area, color = volumeFillColor)
                }
            }
            val pMaxLayout = measurer.measure(pMax.toInt().toString(), primaryLabelStyle)
            val pMinLayout = measurer.measure(pMin.toInt().toString(), primaryLabelStyle)
            drawText(pMaxLayout, topLeft = Offset(0f, top - 4.dp.toPx()))
            drawText(pMinLayout, topLeft = Offset(0f, top + chartH - pMinLayout.size.height))
            val sMaxLayout = measurer.measure(sMax.toInt().toString(), secondaryLabelStyle)
            val sMinLayout = measurer.measure(sMin.toInt().toString(), secondaryLabelStyle)
            drawText(
                sMaxLayout,
                topLeft = Offset(size.width - sMaxLayout.size.width, top - 4.dp.toPx()),
            )
            drawText(
                sMinLayout,
                topLeft = Offset(
                    size.width - sMinLayout.size.width,
                    top + chartH - sMinLayout.size.height,
                ),
            )
            if (count == 1) {
                drawCircle(
                    primaryPointColor,
                    radius = if (selectedIndex == 0) 7.dp.toPx() else 5.dp.toPx(),
                    center = Offset(xAt(0), yPrimary(primaryValues[0])),
                )
                drawCircle(
                    secondaryPointColor,
                    radius = if (selectedIndex == 0) 6.dp.toPx() else 4.dp.toPx(),
                    center = Offset(xAt(0), ySecondary(secondaryValues[0])),
                )
            } else {
                val primaryPath = Path()
                val secondaryPath = Path()
                for (i in 0 until count) {
                    val px = Offset(xAt(i), yPrimary(primaryValues[i]))
                    val sx = Offset(xAt(i), ySecondary(secondaryValues[i]))
                    if (i == 0) {
                        primaryPath.moveTo(px.x, px.y)
                        secondaryPath.moveTo(sx.x, sx.y)
                    } else {
                        primaryPath.lineTo(px.x, px.y)
                        secondaryPath.lineTo(sx.x, sx.y)
                    }
                }
                drawPath(
                    primaryPath,
                    color = primaryColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
                drawPath(
                    secondaryPath,
                    color = secondaryColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
                for (i in 0 until count) {
                    drawCircle(
                        primaryPointColor,
                        radius = if (i == selectedIndex) 6.dp.toPx() else 4.dp.toPx(),
                        center = Offset(xAt(i), yPrimary(primaryValues[i])),
                    )
                    drawCircle(
                        secondaryPointColor,
                        radius = if (i == selectedIndex) 5.dp.toPx() else 3.5.dp.toPx(),
                        center = Offset(xAt(i), ySecondary(secondaryValues[i])),
                    )
                }
            }
            val first = labels.firstOrNull().orEmpty()
            val last = labels.lastOrNull().orEmpty()
            val firstLayout = measurer.measure(first, labelStyle)
            val lastLayout = measurer.measure(last, labelStyle)
            drawText(firstLayout, topLeft = Offset(left, size.height - firstLayout.size.height))
            if (labels.size > 1 && first != last) {
                drawText(
                    lastLayout,
                    topLeft = Offset(
                        (size.width - right - lastLayout.size.width).coerceAtLeast(left),
                        size.height - lastLayout.size.height,
                    ),
                )
            }
        }
    }
}

/** Map index → X using real epoch-day span when available; else even spacing. */
private fun timedX(
    index: Int,
    count: Int,
    epochDays: List<Long>,
    left: Float,
    chartW: Float,
): Float {
    if (count <= 1) return left + chartW / 2f
    if (epochDays.size != count) {
        return left + chartW * index / (count - 1)
    }
    val minDay = epochDays.minOrNull() ?: return left + chartW * index / (count - 1)
    val maxDay = epochDays.maxOrNull() ?: minDay
    if (maxDay == minDay) {
        return left + chartW * index / (count - 1)
    }
    val day = epochDays[index]
    return left + chartW * ((day - minDay).toFloat() / (maxDay - minDay).toFloat())
}

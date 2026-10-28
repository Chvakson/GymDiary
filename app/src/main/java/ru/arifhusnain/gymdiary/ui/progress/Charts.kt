package ru.arifhusnain.gymdiary.ui.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp

@Composable
fun BarChart(
    values: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
) {
    val barColor = MaterialTheme.colorScheme.primary
    val axisColor = MaterialTheme.colorScheme.outline
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val measurer = rememberTextMeasurer()
    Canvas(
        modifier
            .fillMaxWidth()
            .height(180.dp)
            .padding(top = 8.dp),
    ) {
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
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barW, h),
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

@Composable
fun LineChart(
    values: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val axisColor = MaterialTheme.colorScheme.outline
    val pointColor = MaterialTheme.colorScheme.tertiary
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val measurer = rememberTextMeasurer()
    Canvas(
        modifier
            .fillMaxWidth()
            .height(200.dp)
            .padding(top = 8.dp),
    ) {
        if (values.isEmpty()) return@Canvas
        val left = 36.dp.toPx()
        val right = 8.dp.toPx()
        val bottomPad = 28.dp.toPx()
        val top = 12.dp.toPx()
        val min = values.min()
        val max = values.max().coerceAtLeast(min + 1f)
        val chartW = size.width - left - right
        val chartH = size.height - bottomPad - top
        fun xAt(i: Int): Float {
            return if (values.size == 1) left + chartW / 2f
            else left + chartW * i / (values.size - 1)
        }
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
            drawCircle(pointColor, radius = 5.dp.toPx(), center = Offset(xAt(0), yAt(values[0])))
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
                drawCircle(pointColor, radius = 4.dp.toPx(), center = Offset(xAt(i), yAt(v)))
            }
        }
        val first = labels.firstOrNull().orEmpty()
        val last = labels.lastOrNull().orEmpty()
        val firstLayout = measurer.measure(first, labelStyle)
        val lastLayout = measurer.measure(last, labelStyle)
        drawText(firstLayout, topLeft = Offset(left, size.height - firstLayout.size.height))
        drawText(
            lastLayout,
            topLeft = Offset(
                (size.width - right - lastLayout.size.width).coerceAtLeast(left),
                size.height - lastLayout.size.height,
            ),
        )
    }
}

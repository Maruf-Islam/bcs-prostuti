package com.maruf.bcsprostuti.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maruf.bcsprostuti.core.Bn

/**
 * Smooth 0–100 line chart. `values` may contain nulls (missing days) which break the line.
 * `average` (optional) is drawn dashed on top, e.g. a 7-day moving average.
 */
@Composable
fun LineChart(
    values: List<Float?>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    average: List<Float?>? = null,
    height: Dp = 170.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    averageColor: Color = MaterialTheme.colorScheme.secondary,
    legend: Pair<String, String>? = null,
) {
    val grid = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val last = values.lastOrNull { it != null }
    Column(modifier.semantics { contentDescription = "Line chart, last value ${last?.toInt()?.let { Bn.num(it) } ?: "—"}%" }) {
        Row {
            Column(Modifier.height(height).width(30.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween) {
                listOf("100", "50", "0").forEach { Text(Bn.show(it), style = MaterialTheme.typography.labelSmall, color = labelColor) }
            }
            Canvas(
                Modifier
                    .weight(1f)
                    .height(height)
                    .padding(vertical = 6.dp),
            ) {
                val w = size.width
                val h = size.height
                for (g in listOf(0f, 0.5f, 1f)) {
                    drawLine(grid, Offset(0f, h * g), Offset(w, h * g), strokeWidth = 1.dp.toPx(),
                        pathEffect = if (g == 0.5f) PathEffect.dashPathEffect(floatArrayOf(6f, 6f)) else null)
                }
                fun x(i: Int, n: Int) = if (n <= 1) w / 2 else w * i / (n - 1)
                fun y(v: Float) = h - h * (v.coerceIn(0f, 100f) / 100f)

                fun smoothPath(series: List<Float?>): List<Path> {
                    val paths = mutableListOf<Path>()
                    var current: Path? = null
                    var prev: Offset? = null
                    series.forEachIndexed { i, v ->
                        if (v == null) { current = null; prev = null; return@forEachIndexed }
                        val p = Offset(x(i, series.size), y(v))
                        val pp = prev
                        if (current == null || pp == null) {
                            current = Path().apply { moveTo(p.x, p.y) }.also(paths::add)
                        } else {
                            val mid = (pp.x + p.x) / 2
                            current!!.cubicTo(mid, pp.y, mid, p.y, p.x, p.y)
                        }
                        prev = p
                    }
                    return paths
                }

                // soft fill under the main line
                val main = smoothPath(values)
                main.forEach { path ->
                    drawPath(path, color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                }
                values.forEachIndexed { i, v ->
                    if (v != null) drawCircle(color, radius = 2.8.dp.toPx(), center = Offset(x(i, values.size), y(v)))
                }
                if (values.count { it != null } >= 2) {
                    val pts = values.mapIndexedNotNull { i, v -> v?.let { Offset(x(i, values.size), y(it)) } }
                    val fill = Path().apply {
                        moveTo(pts.first().x, h)
                        pts.forEach { lineTo(it.x, it.y) }
                        lineTo(pts.last().x, h)
                        close()
                    }
                    drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.18f), Color.Transparent)))
                }
                average?.let { avg ->
                    smoothPath(avg).forEach { path ->
                        drawPath(path, averageColor, style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f))))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 30.dp)) {
            Text(labels.firstOrNull() ?: "", style = MaterialTheme.typography.labelSmall, color = labelColor)
            Spacer(Modifier.weight(1f))
            Text(labels.lastOrNull() ?: "", style = MaterialTheme.typography.labelSmall, color = labelColor)
        }
        legend?.let { (a, b) ->
            Row(Modifier.padding(start = 30.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(14.dp, 4.dp)) { drawLine(color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = 3.dp.toPx()) }
                Text(" $a   ", style = MaterialTheme.typography.labelSmall, color = labelColor)
                Canvas(Modifier.size(14.dp, 4.dp)) {
                    drawLine(averageColor, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f)))
                }
                Text(" $b", style = MaterialTheme.typography.labelSmall, color = labelColor)
            }
        }
    }
}

/** Trailing moving average over non-null values. */
fun movingAverage(values: List<Float?>, window: Int): List<Float?> = values.indices.map { i ->
    val slice = values.subList(maxOf(0, i - window + 1), i + 1).filterNotNull()
    if (values[i] == null || slice.isEmpty()) null else slice.average().toFloat()
}

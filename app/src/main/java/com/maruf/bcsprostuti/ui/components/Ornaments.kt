package com.maruf.bcsprostuti.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maruf.bcsprostuti.ui.theme.BcsTheme

/** Nakshi-kantha running stitch: a dashed rounded border drawn just inside the card edge. */
fun Modifier.stitchBorder(color: Color, corner: Dp = 18.dp, inset: Dp = 5.dp): Modifier = drawBehind {
    val i = inset.toPx()
    val r = (corner - inset).toPx().coerceAtLeast(2f)
    drawRoundRect(
        color = color,
        topLeft = Offset(i, i),
        size = Size(size.width - 2 * i, size.height - 2 * i),
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = 1.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx()))),
    )
}

/** Card with a stitched border; the ornament stays at the edge, content stays clean. */
@Composable
fun StitchCard(
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    stitch: Color = BcsTheme.colors.stitch,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = container,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .stitchBorder(stitch)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            content = content,
        )
    }
}

/** Small alpana: petals, a dotted ring and a centre bindu. Drawn in code so it scales cleanly. */
@Composable
fun Alpana(modifier: Modifier = Modifier, size: Dp = 56.dp, petals: Int = 8) {
    val c = BcsTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    Canvas(modifier.size(size)) { drawAlpana(c.ornament, c.ornamentAccent, primary, petals) }
}

fun DrawScope.drawAlpana(petalColor: Color, accent: Color, ring: Color, petals: Int = 8) {
    val cx = size.width / 2
    val cy = size.height / 2
    val r = minOf(cx, cy)
    val petal = Path().apply {
        moveTo(cx, cy - r * 0.18f)
        cubicTo(cx - r * 0.20f, cy - r * 0.40f, cx - r * 0.16f, cy - r * 0.62f, cx, cy - r * 0.80f)
        cubicTo(cx + r * 0.16f, cy - r * 0.62f, cx + r * 0.20f, cy - r * 0.40f, cx, cy - r * 0.18f)
        close()
    }
    val small = Path().apply {
        moveTo(cx, cy - r * 0.22f)
        cubicTo(cx - r * 0.09f, cy - r * 0.36f, cx - r * 0.07f, cy - r * 0.48f, cx, cy - r * 0.56f)
        cubicTo(cx + r * 0.07f, cy - r * 0.48f, cx + r * 0.09f, cy - r * 0.36f, cx, cy - r * 0.22f)
        close()
    }
    val step = 360f / petals
    for (i in 0 until petals) {
        rotate(i * step, Offset(cx, cy)) { drawPath(petal, petalColor) }
        rotate(i * step + step / 2, Offset(cx, cy)) { drawPath(small, accent) }
    }
    val dots = petals * 2
    for (i in 0 until dots) {
        val a = Math.toRadians((i * 360.0 / dots) - 90 + 360.0 / dots / 2)
        drawCircle(ring, radius = r * 0.045f, center = Offset(cx + (r * 0.92f * Math.cos(a)).toFloat(), cy + (r * 0.92f * Math.sin(a)).toFloat()))
    }
    drawCircle(accent, radius = r * 0.15f, center = Offset(cx, cy))
    drawCircle(petalColor, radius = r * 0.07f, center = Offset(cx, cy))
}

/** Thin line with a small lotus in the middle. */
@Composable
fun LotusDivider(modifier: Modifier = Modifier) {
    val c = BcsTheme.colors
    val line = MaterialTheme.colorScheme.outlineVariant
    Canvas(
        modifier
            .fillMaxWidth()
            .height(18.dp),
    ) {
        val cy = size.height / 2
        val cx = size.width / 2
        val gap = 22.dp.toPx()
        drawLine(line, Offset(0f, cy), Offset(cx - gap, cy), strokeWidth = 1.dp.toPx())
        drawLine(line, Offset(cx + gap, cy), Offset(size.width, cy), strokeWidth = 1.dp.toPx())
        val h = size.height * 0.45f
        val w = 7.dp.toPx()
        fun leaf(angle: Float, color: Color) = rotate(angle, Offset(cx, cy + h * 0.6f)) {
            drawPath(
                Path().apply {
                    moveTo(cx, cy + h * 0.6f)
                    cubicTo(cx - w, cy, cx - w * 0.5f, cy - h * 0.6f, cx, cy - h)
                    cubicTo(cx + w * 0.5f, cy - h * 0.6f, cx + w, cy, cx, cy + h * 0.6f)
                    close()
                },
                color,
            )
        }
        leaf(-38f, c.ornamentAccent)
        leaf(38f, c.ornamentAccent)
        leaf(0f, c.ornament)
    }
}

/** Empty-state: a larger alpana with a calm message. */
@Composable
fun EmptyState(title: String, body: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Alpana(size = 112.dp, petals = 12)
        Box(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Box(Modifier.height(8.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Header used at the top of each screen: alpana ornament + title + optional subtitle. */
@Composable
fun ScreenHeader(title: String, subtitle: String? = null, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Alpana(size = 34.dp)
        Column(
            Modifier
                .weight(1f)
                .padding(start = 12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        trailing()
    }
}

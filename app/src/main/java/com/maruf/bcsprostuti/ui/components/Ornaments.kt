package com.maruf.bcsprostuti.ui.components

import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

/** Poster card: solid ink border + a hard, zero-blur offset shadow ([shadow] null = flat). */
@Composable
fun PosterCard(
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border: Color = BcsTheme.colors.ink,
    shadow: Color? = BcsTheme.colors.shadow,
    offset: Dp = 3.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(modifier.fillMaxWidth().padding(end = if (shadow != null) offset else 0.dp, bottom = if (shadow != null) offset else 0.dp)) {
        Box(
            Modifier.matchParentSize().then(
                if (shadow != null) Modifier.hardShadow(shadow, offset, 10.dp) else Modifier,
            ),
        )
        Surface(shape = shape, color = container, border = BorderStroke(1.5.dp, border), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(contentPadding), content = content)
        }
    }
}

/** A zero-blur shadow: the same rounded rect, offset right/down, drawn behind. */
fun Modifier.hardShadow(color: Color, offset: Dp = 3.dp, corner: Dp = 10.dp): Modifier = drawBehind {
    val o = offset.toPx()
    drawRoundRect(color = color, topLeft = Offset(o, o), size = size, cornerRadius = CornerRadius(corner.toPx(), corner.toPx()))
}

/** Halftone dot canvas for screen backgrounds (very low contrast). */
fun Modifier.dotCanvas(color: Color, step: Dp = 14.dp, radius: Dp = 1.1.dp): Modifier = drawBehind {
    val st = step.toPx()
    val r = radius.toPx()
    var y = st / 2
    var row = 0
    while (y < size.height) {
        var x = if (row % 2 == 0) st / 2 else st
        while (x < size.width) { drawCircle(color, r, Offset(x, y)); x += st }
        y += st; row++
    }
}

/** Stamp pill: compact bold label with a thin ink border — counts, dates, streaks, tags. */
@Composable
fun Stamp(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    container: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    onClick: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(6.dp), color = container, border = BorderStroke(1.dp, color.copy(alpha = 0.85f)),
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
    ) {
        Text(
            text, color = color, maxLines = 1,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.2.sp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

/** Older name: every card is a [PosterCard] now. */
@Composable
fun StitchCard(
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    @Suppress("UNUSED_PARAMETER") stitch: Color = BcsTheme.colors.ink,
    content: @Composable ColumnScope.() -> Unit,
) = PosterCard(modifier, container = container, content = content)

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

/** Header at the top of each screen: bold display title + optional subtitle. */
@Composable
fun ScreenHeader(
    title: String, subtitle: String? = null, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = if (onBack != null) 4.dp else 20.dp, end = 12.dp, top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) androidx.compose.material3.IconButton(onClick = onBack) {
            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        trailing()
    }
}

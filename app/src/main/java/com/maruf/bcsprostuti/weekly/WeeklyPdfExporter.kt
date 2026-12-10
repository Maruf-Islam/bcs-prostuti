package com.maruf.bcsprostuti.weekly

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import com.maruf.bcsprostuti.R
import com.maruf.bcsprostuti.content.SubjectNames
import com.maruf.bcsprostuti.core.Bn
import java.io.OutputStream
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min

// ---------------------------------------------------------------------------------------------
// Page geometry (A4 in points). Tweak these to change the whole layout.
// ---------------------------------------------------------------------------------------------
private const val PAGE_WIDTH = 595
private const val PAGE_HEIGHT = 842
private const val MARGIN_X = 34f
private const val MARGIN_TOP = 36f
private const val MARGIN_BOTTOM = 46f
private const val COL_GAP = 14f
private const val ROW_GAP = 10f
private const val SHADOW = 3f
private const val CARD_PAD = 8f
private const val PART_GAP = 5f
private const val CHIP_H = 11.5f
private const val ICON_CROSS = 1
private const val ICON_CHECK = 2

/** Theme colours (taken from the Constitution study page). Change PAPER to WHITE for a print-friendly sheet. */
private object C {
    val INK = 0xFF14213D.toInt()
    val PAPER = 0xFFF7F4EC.toInt()
    val CARD = 0xFFFFFDF8.toInt()
    val BRASS = 0xFFB08D57.toInt()
    val GOLD = 0xFFC99738.toInt()
    val GOLD_SOFT = 0xFFF9EED7.toInt()
    val GREEN = 0xFF1E6B52.toInt()
    val GREEN_SOFT = 0xFFDFF0EA.toInt()
    val CRIMSON = 0xFFA3262A.toInt()
    val CRIMSON_SOFT = 0xFFFBE7E8.toInt()
    val BLUE_SOFT = 0xFFE3E7F0.toInt()
    val MUTED = 0xFF444D61.toInt()
    val BROWN = 0xFF8A6A35.toInt()
    val WHITE = 0xFFFFFFFF.toInt()
    val ACCENTS = listOf(INK, GREEN, CRIMSON, BROWN)
}

/**
 * Generates an A4 PDF of the week's memorizing items (typed inputs, or all memorizing items including Word Smart
 * vocabulary and idioms) grouped by subject and topic. Every item is drawn as its own boxed card (neobrutalist style:
 * thick ink outline, hard offset shadow, tinted label chips), two cards per row.
 */
object WeeklyPdfExporter {

    data class Section(
        val subjectTitle: String,
        val topics: List<TopicBlock>,
    )

    data class TopicBlock(
        val topicTitle: String,
        val items: List<ItemBlock>,
    )

    /**
     * One item. [primaryLine] / [secondaryLines] are the plain-text form (kept for tests); the other fields drive the
     * card layout. No day tag anywhere: the learned day is only used to order the items.
     */
    data class ItemBlock(
        val primaryLine: String,
        val secondaryLines: List<String>,
        val number: Int = 0,
        val kind: String = "",
        val term: String = "",
        val tag: String = "",
        val rows: List<Detail> = emptyList(),
        val answer: String = "",
        val note: String = "",
    )

    /** Pure formatter: turns grouped [MemoEntry]s into printable sections in a predictable order. */
    fun buildSections(groups: Map<String, Map<String, List<MemoEntry>>>): List<Section> =
        groups.entries.map { (subject, topics) ->
            val topicBlocks = topics.entries.map { (topic, rawItems) ->
                val items = rawItems.sortedWith(compareBy<MemoEntry> { it.day }.thenBy { it.term })
                val blocks = items.mapIndexed { idx, m ->
                    val n = idx + 1
                    if (m.rows.isNotEmpty()) {
                        val pos = m.tag.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
                        ItemBlock(
                            primaryLine = "$n. ${m.term}$pos",
                            secondaryLines = m.rows.map { r -> "${r.label}: ${r.text}" },
                            number = n, kind = m.kind, term = m.term, tag = m.tag, rows = m.rows,
                        )
                    } else {
                        val notePrefix = EntryKind.def(m.kind).notePrefix
                        val note = m.extra.takeIf { it.isNotBlank() }?.let { "$notePrefix$it" }
                        ItemBlock(
                            primaryLine = "$n. ${m.term} — ${m.answer}",
                            secondaryLines = listOfNotNull(note),
                            number = n, kind = m.kind, term = m.term, answer = m.answer, note = note.orEmpty(),
                        )
                    }
                }
                TopicBlock(topicTitle = "$topic (${Bn.num(items.size)})", items = blocks)
            }
            Section(subjectTitle = SubjectNames.en(subject), topics = topicBlocks)
        }

    fun defaultFileName(weekStart: Long, includeAll: Boolean): String {
        val date = LocalDate.ofEpochDay(weekStart)
        val kind = if (includeAll) "memorizing" else "inputs"
        return "BCS-$kind-$date.pdf"
    }

    fun write(
        context: Context,
        weekStart: Long,
        groups: Map<String, Map<String, List<MemoEntry>>>,
        includeAll: Boolean,
        out: OutputStream,
    ) {
        val regular = runCatching { ResourcesCompat.getFont(context, R.font.hind_siliguri_regular) }.getOrNull() ?: Typeface.DEFAULT
        val bold = runCatching { ResourcesCompat.getFont(context, R.font.hind_siliguri_bold) }.getOrNull() ?: Typeface.DEFAULT_BOLD
        val p = Paints(regular, bold)
        val pen = Pen(p)

        val contentW = PAGE_WIDTH - MARGIN_X * 2
        val colW = (contentW - COL_GAP) / 2f
        val limit = PAGE_HEIGHT - MARGIN_BOTTOM

        val sat = LocalDate.ofEpochDay(weekStart)
        val fri = sat.plusDays(6)
        val totalItems = groups.values.sumOf { t -> t.values.sumOf { it.size } }
        val scopeLabel = if (includeAll) "All memorizing items" else "My typed inputs"
        val headerSubtitle = "Week of ${Bn.date(sat)} – ${Bn.date(fri)}  ·  $scopeLabel  ·  ${Bn.num(totalItems)} items"

        val doc = PdfDocument()
        var pageNum = 0
        lateinit var page: PdfDocument.Page
        lateinit var canvas: Canvas
        var y = MARGIN_TOP

        fun startPage(first: Boolean) {
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            canvas = page.canvas
            canvas.drawColor(C.PAPER)
            if (first) {
                val bannerH = 84f
                p.fill.color = C.INK
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), bannerH, p.fill)
                p.fill.color = C.BRASS
                canvas.drawRect(0f, bannerH, PAGE_WIDTH.toFloat(), bannerH + 4f, p.fill)
                val t = pen.layout("BCS Weekly Memorizing Sheet", p.bannerTitle, contentW - 130f)
                pen.draw(canvas, t, MARGIN_X, 15f)
                val s = pen.layout(headerSubtitle, p.bannerSub, contentW - 130f)
                pen.draw(canvas, s, MARGIN_X, 15f + t.height + 4f)
                val bx = PAGE_WIDTH - MARGIN_X - 92f
                pen.box(canvas, bx, 16f, bx + 92f, 64f, C.GOLD_SOFT, shadow = SHADOW, shadowColor = C.GOLD)
                pen.centered(canvas, Bn.num(totalItems), p.stat, bx + 46f, 35f)
                pen.centered(canvas, "ITEMS", p.statLbl, bx + 46f, 54f)
                y = bannerH + 4f + 18f
            } else {
                val rh = pen.layout("BCS Weekly Memorizing Sheet · ${Bn.date(sat)}", p.running, contentW)
                pen.draw(canvas, rh, MARGIN_X, 20f)
                val ruleY = 20f + rh.height + 4f
                p.fill.color = C.BRASS
                canvas.drawRect(MARGIN_X, ruleY, PAGE_WIDTH - MARGIN_X, ruleY + 2f, p.fill)
                y = ruleY + 2f + 14f
            }
        }

        fun finishPage() {
            val fy = PAGE_HEIGHT - 26f
            p.fill.color = C.INK
            canvas.drawRect(MARGIN_X, fy - 11f, PAGE_WIDTH - MARGIN_X, fy - 10f, p.fill)
            val wl = pen.layout("Week of ${Bn.date(sat)}", p.footer, 220f)
            pen.draw(canvas, wl, MARGIN_X, fy - 5f)
            val ps = "Page $pageNum"
            val bw = p.badge.measureText(ps) + 14f
            val right = PAGE_WIDTH - MARGIN_X
            pen.box(canvas, right - bw, fy - 7f, right, fy + 9f, C.INK, strokeW = 1f, radius = 2f)
            pen.centered(canvas, ps, p.badge, right - bw / 2f, fy + 1f)
            doc.finishPage(page)
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > limit) {
                finishPage()
                startPage(first = false)
            }
        }

        val sections = buildSections(groups)
        startPage(first = true)
        if (sections.isEmpty()) {
            pen.box(canvas, MARGIN_X, y, MARGIN_X + contentW, y + 34f, C.CARD, shadow = SHADOW)
            pen.centered(canvas, "No items recorded for this week.", p.bodyBold, MARGIN_X + contentW / 2f, y + 17f)
        } else {
            sections.forEachIndexed { si, sec ->
                val accent = C.ACCENTS[si % C.ACCENTS.size]
                val titleL = pen.layout(sec.subjectTitle, p.section, contentW - 24f)
                val secH = titleL.height + 14f
                var sectionDrawn = false
                sec.topics.forEach topicLoop@{ topic ->
                    if (topic.items.isEmpty()) return@topicLoop
                    val cards = topic.items.map { Card(p, pen, partsFor(it, p, pen)) }
                    val rows = cards.chunked(2)
                    val tl = pen.layout(topic.topicTitle, p.topic, contentW - 24f)
                    val topicH = tl.height + 9f
                    val firstH = rows[0].maxOf { it.height(colW) }
                    val lead = if (sectionDrawn) 0f else secH + 14f
                    ensureSpace(lead + topicH + 8f + firstH + SHADOW)
                    if (!sectionDrawn) {
                        pen.box(canvas, MARGIN_X, y, MARGIN_X + contentW, y + secH, accent, shadow = SHADOW, strokeW = 1.6f)
                        pen.draw(canvas, titleL, MARGIN_X + 12f, y + 7f)
                        y += secH + 14f
                        sectionDrawn = true
                    }
                    val lineW = (0 until tl.lineCount).maxOf { tl.getLineWidth(it) }
                    val tw = min(contentW, lineW + 20f)
                    pen.box(canvas, MARGIN_X, y, MARGIN_X + tw, y + topicH, C.GOLD_SOFT, strokeW = 1.3f)
                    pen.draw(canvas, tl, MARGIN_X + 10f, y + 4.5f)
                    y += topicH + 8f

                    rows.forEachIndexed { ri, pair ->
                        val rowH = pair.maxOf { it.height(colW) }
                        if (ri > 0) ensureSpace(rowH + SHADOW)
                        pair.forEachIndexed { ci, card ->
                            card.draw(canvas, MARGIN_X + ci * (colW + COL_GAP), y, colW, rowH)
                        }
                        y += rowH + ROW_GAP
                    }
                    y += 6f
                }
                y += 6f
            }
        }
        finishPage()
        doc.writeTo(out)
        doc.close()
    }

    /** The parts (header + rows) one item's card is made of. */
    private fun partsFor(item: ItemBlock, p: Paints, pen: Pen): List<Part> {
        val parts = ArrayList<Part>()
        if (item.rows.isNotEmpty()) {
            // Word Smart words and idioms: header + one labelled row per fact
            parts += HeaderPart(p, pen, item.number, item.term, item.tag)
            item.rows.forEach { r ->
                parts += when (r.label) {
                    "বাংলা" -> RowPart(p, pen, r.label, r.text, labelFill = C.GOLD_SOFT, textFill = C.GOLD_SOFT, paint = p.bodyBold)
                    "Synonyms" -> RowPart(p, pen, r.label, r.text, labelFill = C.GREEN_SOFT, textFill = C.GREEN_SOFT, chips = true, paint = p.body)
                    "Antonyms" -> RowPart(p, pen, r.label, r.text, labelFill = C.CRIMSON_SOFT, textFill = C.CRIMSON_SOFT, chips = true, paint = p.body)
                    "Example", "Note" -> RowPart(p, pen, r.label, r.text, labelFill = C.WHITE, paint = p.example)
                    else -> RowPart(p, pen, r.label, r.text, labelFill = C.BLUE_SOFT, paint = p.body)
                }
            }
        } else if (item.kind == EntryKind.BN_SHUDDHI) {
            // wrong sentence (red, ✗) → correct sentence (green, ✓)
            parts += HeaderPart(p, pen, item.number, item.term, "", boxFill = C.CRIMSON_SOFT, icon = ICON_CROSS)
            parts += RowPart(p, pen, null, item.answer, textFill = C.GREEN_SOFT, paint = p.bodyBold, icon = ICON_CHECK)
            if (item.note.isNotBlank()) parts += RowPart(p, pen, null, item.note, paint = p.example)
        } else {
            // typed entries: term header, the answer in its own highlighted box (one chip per word for synonyms)
            parts += HeaderPart(p, pen, item.number, item.term, "")
            val chips = item.kind == EntryKind.BN_SYNONYM
            parts += RowPart(
                p, pen, null, item.answer, textFill = if (chips) C.GREEN_SOFT else C.GOLD_SOFT,
                chips = chips, paint = p.bodyBold,
            )
            if (item.note.isNotBlank()) parts += RowPart(p, pen, null, item.note, paint = p.example)
        }
        return parts
    }
}

// ---------------------------------------------------------------------------------------------
// Drawing helpers
// ---------------------------------------------------------------------------------------------

private class Paints(regular: Typeface, bold: Typeface) {
    private val italic: Typeface = Typeface.create(regular, Typeface.ITALIC)

    private fun tp(tf: Typeface, size: Float, color: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = tf; textSize = size; this.color = color
    }

    val bannerTitle = tp(bold, 21f, C.WHITE)
    val bannerSub = tp(regular, 9.5f, C.BLUE_SOFT)
    val stat = tp(bold, 20f, C.INK)
    val statLbl = tp(bold, 7.5f, C.MUTED)
    val running = tp(regular, 8f, C.MUTED)
    val footer = tp(regular, 8f, C.MUTED)
    val section = tp(bold, 13f, C.WHITE)
    val topic = tp(bold, 10.5f, C.INK)
    val badge = tp(bold, 8.5f, C.WHITE)
    val term = tp(bold, 11.5f, C.INK)
    val tag = tp(bold, 7.2f, C.INK)
    val label = tp(bold, 7.2f, C.INK)
    val body = tp(regular, 9.2f, C.INK)
    val bodyBold = tp(bold, 9.6f, C.INK)
    val example = tp(italic, 8.8f, C.MUTED)
    val chipText = tp(regular, 8.2f, C.INK)

    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; color = C.INK; strokeWidth = 1.4f; strokeJoin = Paint.Join.ROUND
    }
    val icon = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 1.8f; strokeCap = Paint.Cap.ROUND
    }
}

private class Pen(val p: Paints) {
    fun layout(text: CharSequence, paint: TextPaint, width: Float): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(20))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.1f)
            .setIncludePad(false)
            .build()

    fun draw(c: Canvas, l: StaticLayout, x: Float, y: Float) {
        c.save()
        c.translate(x, y)
        l.draw(c)
        c.restore()
    }

    /** A rounded box with an ink outline and an optional hard (no blur) offset shadow. */
    fun box(
        c: Canvas, l: Float, t: Float, r: Float, b: Float, fill: Int,
        shadow: Float = 0f, strokeW: Float = 1.4f, radius: Float = 3f, shadowColor: Int = C.INK,
    ) {
        if (shadow > 0f) {
            p.fill.color = shadowColor
            c.drawRoundRect(l + shadow, t + shadow, r + shadow, b + shadow, radius, radius, p.fill)
        }
        p.fill.color = fill
        c.drawRoundRect(l, t, r, b, radius, radius, p.fill)
        p.stroke.strokeWidth = strokeW
        c.drawRoundRect(l, t, r, b, radius, radius, p.stroke)
    }

    fun centered(c: Canvas, text: String, paint: TextPaint, cx: Float, cy: Float) {
        val fm = paint.fontMetrics
        c.drawText(text, cx - paint.measureText(text) / 2f, cy - (fm.ascent + fm.descent) / 2f, paint)
    }

    fun badge(c: Canvas, x: Float, y: Float, w: Float, h: Float, text: String) {
        p.fill.color = C.INK
        c.drawRoundRect(x, y, x + w, y + h, 2.5f, 2.5f, p.fill)
        centered(c, text, p.badge, x + w / 2f, y + h / 2f)
    }

    fun pill(c: Canvas, x: Float, y: Float, w: Float, h: Float, text: String, fill: Int) {
        box(c, x, y, x + w, y + h, fill, strokeW = 0.9f, radius = h / 2f)
        centered(c, text, p.tag, x + w / 2f, y + h / 2f)
    }

    fun labelChip(c: Canvas, x: Float, y: Float, w: Float, text: String, fill: Int) {
        box(c, x, y, x + w, y + CHIP_H, fill, strokeW = 0.9f, radius = 2.5f)
        val t = TextUtils.ellipsize(text, p.label, w - 4f, TextUtils.TruncateAt.END).toString()
        centered(c, t, p.label, x + w / 2f, y + CHIP_H / 2f)
    }

    fun chip(c: Canvas, x: Float, y: Float, w: Float, text: String, fill: Int) {
        box(c, x, y, x + w, y + CHIP_H, fill, strokeW = 0.9f, radius = 2.5f)
        val t = TextUtils.ellipsize(text, p.chipText, w - 6f, TextUtils.TruncateAt.END).toString()
        centered(c, t, p.chipText, x + w / 2f, y + CHIP_H / 2f)
    }

    /** ✗ / ✓ drawn as lines (no font glyph needed). */
    fun icon(c: Canvas, kind: Int, cx: Float, cy: Float) {
        val ip = p.icon
        if (kind == ICON_CROSS) {
            ip.color = C.CRIMSON
            c.drawLine(cx - 3f, cy - 3f, cx + 3f, cy + 3f, ip)
            c.drawLine(cx - 3f, cy + 3f, cx + 3f, cy - 3f, ip)
        } else if (kind == ICON_CHECK) {
            ip.color = C.GREEN
            c.drawLine(cx - 3.4f, cy + 0.2f, cx - 1f, cy + 2.8f, ip)
            c.drawLine(cx - 1f, cy + 2.8f, cx + 3.6f, cy - 2.8f, ip)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Card parts
// ---------------------------------------------------------------------------------------------

private abstract class Part {
    abstract fun height(w: Float): Float
    abstract fun draw(c: Canvas, x: Float, y: Float, w: Float)
}

/** Number badge + term (+ part-of-speech pill on the right). With [boxFill] the term sits in its own tinted box. */
private class HeaderPart(
    val p: Paints, val pen: Pen, number: Int, val term: String, val tag: String,
    val boxFill: Int? = null, val icon: Int = 0,
) : Part() {
    private val numStr = number.toString()
    private val badgeW = max(16f, p.badge.measureText(numStr) + 9f)
    private val pillW = if (tag.isBlank()) 0f else p.tag.measureText(tag) + 9f
    private val pad = 4f
    private val iconW = 11f
    private val paint = if (boxFill != null) p.bodyBold else p.term

    private fun termW(w: Float): Float {
        var tw = w - badgeW - 6f
        if (pillW > 0f) tw -= pillW + 5f
        if (boxFill != null) tw -= pad * 2 + (if (icon != 0) iconW + 3f else 0f)
        return tw
    }

    private fun lay(w: Float) = pen.layout(term, paint, termW(w))

    override fun height(w: Float): Float = max(16f, lay(w).height + (if (boxFill != null) pad * 2 else 1f))

    override fun draw(c: Canvas, x: Float, y: Float, w: Float) {
        pen.badge(c, x, y, badgeW, 16f, numStr)
        val tx = x + badgeW + 6f
        val l = lay(w)
        if (boxFill != null) {
            val right = x + w - (if (pillW > 0f) pillW + 5f else 0f)
            pen.box(c, tx, y, right, y + l.height + pad * 2, boxFill, strokeW = 1.1f, radius = 2.5f)
            var textX = tx + pad
            if (icon != 0) {
                pen.icon(c, icon, textX + iconW / 2f, y + pad + l.getLineBottom(0) / 2f)
                textX += iconW + 3f
            }
            pen.draw(c, l, textX, y + pad)
        } else {
            pen.draw(c, l, tx, y + 1f)
        }
        if (pillW > 0f) pen.pill(c, x + w - pillW, y + 2f, pillW, 11f, tag, C.GOLD_SOFT)
    }
}

private class Placed(val text: String, val x: Float, val y: Float, val w: Float)

/**
 * One row of a card: an optional label chip on the left, then plain text, text in a tinted box, or one little box per
 * word ([chips], for synonyms / antonyms).
 */
private class RowPart(
    val p: Paints, val pen: Pen, val label: String?, val text: String,
    val labelFill: Int = C.BLUE_SOFT,
    val textFill: Int? = null,
    chips: Boolean = false,
    val paint: TextPaint,
    val icon: Int = 0,
) : Part() {
    private val labelW = if (label == null) 0f else 42f
    private val gap = if (label == null) 0f else 5f
    private val padX = 4f
    private val padY = 2.5f
    private val iconW = 10f
    private val words: List<String> =
        if (chips) text.split(',', ';', '،', '؛').map { it.trim() }.filter { it.isNotEmpty() } else emptyList()
    private val useChips = words.isNotEmpty()

    private fun areaW(w: Float) = w - labelW - gap

    private fun textW(w: Float): Float =
        areaW(w) - (if (textFill != null) padX * 2 else 0f) - (if (icon != 0) iconW + 3f else 0f)

    private fun lay(w: Float) = pen.layout(text, paint, textW(w))

    private fun flow(w: Float): Pair<List<Placed>, Float> {
        val aw = areaW(w)
        val out = ArrayList<Placed>()
        var cx = 0f
        var cy = 0f
        for (word in words) {
            val cw = min(aw, p.chipText.measureText(word) + 8f)
            if (cx > 0f && cx + cw > aw) { cx = 0f; cy += CHIP_H + 3f }
            out += Placed(word, cx, cy, cw)
            cx += cw + 3f
        }
        return out to (if (out.isEmpty()) 0f else cy + CHIP_H)
    }

    override fun height(w: Float): Float {
        val body = if (useChips) flow(w).second else lay(w).height + (if (textFill != null) padY * 2 else 0f)
        return max(body, if (label != null) CHIP_H else 0f)
    }

    override fun draw(c: Canvas, x: Float, y: Float, w: Float) {
        if (label != null) pen.labelChip(c, x, y, labelW, label, labelFill)
        val ax = x + labelW + gap
        if (useChips) {
            flow(w).first.forEach { pl -> pen.chip(c, ax + pl.x, y + pl.y, pl.w, pl.text, textFill ?: C.BLUE_SOFT) }
            return
        }
        val l = lay(w)
        if (textFill != null) {
            pen.box(c, ax, y, x + w, y + l.height + padY * 2, textFill, strokeW = 1.1f, radius = 2.5f)
            var tx = ax + padX
            if (icon != 0) {
                pen.icon(c, icon, tx + iconW / 2f, y + padY + l.getLineBottom(0) / 2f)
                tx += iconW + 3f
            }
            pen.draw(c, l, tx, y + padY)
        } else {
            pen.draw(c, l, ax, y + 0.5f)
        }
    }
}

/** A boxed item: ink outline, hard shadow, parts stacked inside. */
private class Card(val p: Paints, val pen: Pen, val parts: List<Part>) {
    fun height(w: Float): Float {
        val iw = w - CARD_PAD * 2
        return CARD_PAD * 2 + parts.fold(0f) { a, pt -> a + pt.height(iw) } + PART_GAP * max(0, parts.size - 1)
    }

    fun draw(c: Canvas, x: Float, y: Float, w: Float, h: Float) {
        pen.box(c, x, y, x + w, y + h, C.CARD, shadow = SHADOW, strokeW = 1.5f, radius = 3f)
        val iw = w - CARD_PAD * 2
        var cy = y + CARD_PAD
        parts.forEach { pt ->
            pt.draw(c, x + CARD_PAD, cy, iw)
            cy += pt.height(iw) + PART_GAP
        }
    }
}
package com.maruf.bcsprostuti.weekly

/**
 * Bulk paste for typed entries (pure): one item per line, fields separated by `|` (preferred) or ` - ` / ` – ` / ` — ` /
 * a tab: `term | answer | note` — e.g. `Abide by | মেনে চলা | We must abide by the rules.` The third field is optional and
 * keeps any further separators (an example sentence may contain " - "). Leading numbering ("1.", "১)", "-") is dropped.
 */
object EntryParser {
    data class Line(val term: String, val answer: String, val note: String = "")
    data class Result(val items: List<Line>, val bad: List<String>)

    private val NUMBERING = Regex("^\\s*(?:[0-9০-৯]{1,3}\\s*[.)।:-]|[-•*])\\s+")
    private val SEPARATORS = listOf("|", "\t", " - ", " – ", " — ")

    fun parse(text: String): Result {
        val items = ArrayList<Line>()
        val bad = ArrayList<String>()
        for (raw in text.lines()) {
            val line = raw.replace(NUMBERING, "").trim()
            if (line.isEmpty()) continue
            val sep = SEPARATORS.firstOrNull { line.contains(it) }
            val parts = sep?.let { line.split(it) }?.map { it.trim() }
            if (parts == null || parts.size < 2 || parts[0].isEmpty() || parts[1].isEmpty()) { bad += raw.trim(); continue }
            items += Line(parts[0], parts[1], parts.drop(2).joinToString(if (sep == "|" || sep == "\t") " " else sep).trim())
        }
        return Result(items, bad)
    }
}

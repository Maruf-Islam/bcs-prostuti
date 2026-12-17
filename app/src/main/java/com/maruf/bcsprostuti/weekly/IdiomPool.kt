package com.maruf.bcsprostuti.weekly

/** Duplicate check for idioms typed by hand (pure): the same idiom spelled with other case, spacing, punctuation or a leading a/an/the. */
object IdiomPool {
    private val ARTICLE = Regex("^(a|an|the)\\s+")

    fun key(idiom: String): String = MemoQuiz.norm(idiom).replace(ARTICLE, "")

    data class Split(val fresh: List<EntryParser.Line>, val duplicates: List<EntryParser.Line>)

    /** [existing] = keys of the idioms already in the list; a repeat inside [lines] counts as a duplicate too. */
    fun split(existing: Set<String>, lines: List<EntryParser.Line>): Split {
        val seen = HashSet(existing)
        val fresh = ArrayList<EntryParser.Line>()
        val dups = ArrayList<EntryParser.Line>()
        for (l in lines) {
            val k = key(l.term)
            if (k.isEmpty()) continue
            if (seen.add(k)) fresh += l else dups += l
        }
        return Split(fresh, dups)
    }
}

/** The idiom list as the Add-idioms sheet needs it. */
data class IdiomPoolInfo(val keys: Set<String>, val total: Int, val memorized: Int)

data class IdiomAddResult(val added: Int, val skipped: List<String>)

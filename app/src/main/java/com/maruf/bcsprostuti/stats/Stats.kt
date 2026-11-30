package com.maruf.bcsprostuti.stats

data class DayRecord(
    val day: Long,
    val total: Int,
    val done: Int,
    val mandatoryTotal: Int,
    val mandatoryDone: Int,
) {
    /** "সম্পূর্ণ" = every mandatory task on that day's list was ticked (or, with none, every task). */
    val complete: Boolean
        get() = if (mandatoryTotal > 0) mandatoryDone >= mandatoryTotal else total > 0 && done >= total

    val percent: Int get() = if (total == 0) 0 else (done * 100) / total
}

object Stats {
    /**
     * "শেষ ৭ দিনের মধ্যে ৫ দিন": complete days in the window. Today only counts once it is complete,
     * so an in-progress day never shows as a miss.
     */
    fun consistency(records: Map<Long, DayRecord>, today: Long, firstDay: Long, window: Int = 7): Pair<Int, Int> {
        var complete = 0
        var counted = 0
        val from = maxOf(firstDay, today - window + 1)
        for (d in from..today) {
            val c = records[d]?.complete == true
            if (d == today && !c) continue
            counted++
            if (c) complete++
        }
        return complete to counted
    }

    /**
     * Streak with protection: one missed day does not reset it (it just isn't counted);
     * two missed days in a row do. Today counts only once it is complete.
     */
    fun streak(records: Map<Long, DayRecord>, today: Long, firstDay: Long): Int {
        var d = if (records[today]?.complete == true) today else today - 1
        var streak = 0
        var misses = 0
        while (d >= firstDay) {
            if (records[d]?.complete == true) {
                streak++
                misses = 0
            } else {
                misses++
                if (misses >= 2) break
            }
            d--
        }
        return streak
    }

    fun bestStreak(records: Map<Long, DayRecord>, firstDay: Long, lastDay: Long): Int {
        var best = 0
        var cur = 0
        var misses = 0
        for (d in firstDay..lastDay) {
            if (records[d]?.complete == true) {
                cur++
                misses = 0
            } else {
                misses++
                if (misses >= 2) cur = 0
            }
            best = maxOf(best, cur)
        }
        return best
    }

    /** True if each of the last [days] finished days left something unticked (load-balancing trigger). */
    fun keepsLeavingWork(records: Map<Long, DayRecord>, today: Long, days: Int): Boolean =
        (1..days).all { back -> records[today - back]?.let { it.total > 0 && it.done < it.total } == true }
}

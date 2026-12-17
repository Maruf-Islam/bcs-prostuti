package com.maruf.bcsprostuti.notify

import com.maruf.bcsprostuti.content.ConfigRepository
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.data.AppDatabase
import com.maruf.bcsprostuti.data.TaskEntity
import com.maruf.bcsprostuti.data.TaskStatus
import com.maruf.bcsprostuti.plan.PlanRepository
import com.maruf.bcsprostuti.settings.SettingsRepository

/**
 * Builds the text of every routine notification. "Smart nudges, not spam": afternoon and evening
 * only fire if something is still unticked, and the text names what is left.
 */
class Reminders(
    private val db: AppDatabase,
    private val plan: PlanRepository,
    private val configRepo: ConfigRepository,
    private val settings: SettingsRepository,
    private val notifier: Notifier,
) {
    private suspend fun todayList(): Pair<Long, List<TaskEntity>> {
        val today = plan.today()
        return today to db.tasks().parentsOnDay(today)
    }

    private fun names(tasks: List<TaskEntity>, max: Int = 4): String {
        val shown = tasks.take(max).joinToString(", ") { shortTitle(it) }
        return if (tasks.size > max) "$shown … and ${Bn.count(tasks.size - max)} more" else shown
    }

    /** "English Grammar: Tense" -> "Tense", "বাংলাদেশ: সংবিধান" stays readable. */
    private fun shortTitle(t: TaskEntity): String =
        Bn.show(if (t.title.startsWith("English Grammar: ")) t.title.removePrefix("English Grammar: ") else t.title)

    suspend fun morning() {
        val (today, list) = todayList()
        val open = list.filter { it.status == TaskStatus.OPEN }
        if (open.isEmpty()) return
        val overdue = open.count { it.mandatory && it.createdDay < today }
        val cfg = configRepo.config.value
        notifier.show(
            Notifier.ID_MORNING, Notifier.CH_ROUTINE,
            cfg.text("morningTitle", "total" to Bn.num(open.size), "overdue" to Bn.num(overdue)),
            cfg.text("morningBody", "total" to Bn.num(open.size), "overdue" to Bn.num(overdue)),
        )
    }

    suspend fun afternoon() {
        val (_, list) = todayList()
        val open = list.filter { it.status == TaskStatus.OPEN }.sortedByDescending { it.mandatory }
        if (open.isEmpty()) return
        val cfg = configRepo.config.value
        notifier.show(
            Notifier.ID_AFTERNOON, Notifier.CH_ROUTINE,
            cfg.text("afternoonTitle", "left" to Bn.num(open.size)),
            cfg.text("afternoonBody", "names" to names(open)),
        )
    }

    suspend fun evening() {
        val (_, list) = todayList()
        val open = list.filter { it.status == TaskStatus.OPEN }
        if (open.isEmpty()) return
        val mandatory = open.filter { it.mandatory }
        val cfg = configRepo.config.value
        if (mandatory.isNotEmpty()) {
            notifier.show(
                Notifier.ID_EVENING, Notifier.CH_ROUTINE,
                cfg.text("eveningTitle", "left" to Bn.num(mandatory.size)),
                cfg.text("eveningBody", "names" to names(mandatory)),
            )
        } else {
            notifier.show(
                Notifier.ID_EVENING, Notifier.CH_ROUTINE,
                cfg.text("eveningAllMandatoryDone", "left" to Bn.num(open.size)),
                names(open),
            )
        }
    }

    /** Persistent notification while anything is 3+ days old (red). Cancelled as soon as nothing is. */
    suspend fun refreshOverdue() {
        val k = settings.current()
        val today = plan.today()
        val red = db.tasks().openParents().filter { it.mandatory && today - it.createdDay >= k.overdueRedDays }
            .sortedBy { it.createdDay }
        if (red.isEmpty()) {
            notifier.cancel(Notifier.ID_OVERDUE)
            return
        }
        val cfg = configRepo.config.value
        notifier.show(
            Notifier.ID_OVERDUE, Notifier.CH_OVERDUE,
            cfg.text("overdueTitle", "count" to Bn.num(red.size), "days" to Bn.num(k.overdueRedDays)),
            cfg.text("overdueBody", "names" to names(red)),
            ongoing = true,
        )
    }
}

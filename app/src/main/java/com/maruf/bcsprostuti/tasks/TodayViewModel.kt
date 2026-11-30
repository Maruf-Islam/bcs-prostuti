package com.maruf.bcsprostuti.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maruf.bcsprostuti.AppContainer
import com.maruf.bcsprostuti.data.DayPlan
import com.maruf.bcsprostuti.data.TaskEntity
import com.maruf.bcsprostuti.data.TaskStatus
import com.maruf.bcsprostuti.plan.LoadSuggestion
import com.maruf.bcsprostuti.plan.PlanRepository
import com.maruf.bcsprostuti.settings.Knobs
import com.maruf.bcsprostuti.stats.DayRecord
import com.maruf.bcsprostuti.stats.Stats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate

data class TaskRow(
    val task: TaskEntity,
    val subsDone: Int,
    val subsTotal: Int,
    /** Days carried over (0 = created today). */
    val age: Int,
) {
    val done: Boolean get() = task.status == TaskStatus.DONE
}

data class CloseOutUi(val doneTitles: List<String>, val moving: List<TaskRow>)

data class TodayUi(
    val day: Long,
    val date: LocalDate,
    val pinned: List<TaskRow>,
    val overdue: List<TaskRow>,
    val mandatory: List<TaskRow>,
    val others: List<TaskRow>,
    val total: Int,
    val done: Int,
    val mandatoryTotal: Int,
    val mandatoryDone: Int,
    val examDaysLeft: Long?,
    val consistency: Pair<Int, Int>,
    val streak: Int,
    val overdueOpen: Int,
    val showCatchUpBanner: Boolean,
    val catchUpActive: Boolean,
    val loadSuggestion: LoadSuggestion?,
    val closeOut: CloseOutUi?,
    val redDays: Int,
    /** "Batch Precision · সপ্তাহ ৩ · Day ৫ — বাংলা ব্যাকরণ" while a routine is active. */
    val routineLabel: String? = null,
    /** A routine is chosen but Day 1 hasn't started: show "রুটিন শুরু করুন". */
    val routineWaiting: Boolean = false,
) {
    val complete: Boolean get() = if (mandatoryTotal > 0) mandatoryDone >= mandatoryTotal else total > 0 && done >= total
    val isEmpty: Boolean get() = total == 0
}

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(private val c: AppContainer) : ViewModel() {
    private val today = MutableStateFlow<Long?>(null)
    private val refresh = MutableStateFlow(0)
    private val clockTick = flow {
        while (true) {
            emit(c.clock.millis())
            delay(60_000)
        }
    }

    init {
        // Make sure the plan exists, and follow midnight while the screen stays open.
        viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                val t = c.plan.today()
                if (today.value != t) {
                    c.routineTick()
                    today.value = c.plan.today()
                }
                delay(30_000)
            }
        }
    }

    val ui: StateFlow<TodayUi?> = today.filterNotNull().flatMapLatest { day ->
        combine(
            c.db.tasks().observeDay(day),
            c.db.dayPlans().observeAll(),
            c.settings.knobs,
            clockTick,
            refresh,
        ) { tasks, plans, knobs, now, _ -> build(day, tasks, plans, knobs, now) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private suspend fun build(day: Long, all: List<TaskEntity>, plans: List<DayPlan>, k: Knobs, now: Long): TodayUi {
        val parents = all.filter { it.parentId == null }
        val subs = all.filter { it.parentId != null }.groupBy { it.parentId }
        fun row(t: TaskEntity): TaskRow {
            val kids = subs[t.id].orEmpty()
            val endDay = if (t.status == TaskStatus.DONE) (t.doneDay ?: day) else day
            return TaskRow(t, kids.count { it.status == TaskStatus.DONE }, kids.size, (endDay - t.createdDay).toInt().coerceAtLeast(0))
        }
        val rows = parents.map(::row)
        val openFirst = compareBy<TaskRow> { it.done }

        val pinned = rows.filter { it.task.pinnedDay == day && !it.done }
        val rest = rows - pinned.toSet()
        val overdue = rest.filter { it.task.createdDay < day }
            .sortedWith(openFirst.thenByDescending { it.age }.thenBy { it.task.sortOrder })
        val mandatory = rest.filter { it.task.createdDay >= day && it.task.mandatory }
            .sortedWith(openFirst.thenBy { it.task.sortOrder })
        val others = rest.filter { it.task.createdDay >= day && !it.task.mandatory }
            .sortedWith(openFirst.thenBy { it.task.sortOrder })

        val todayRecord = PlanRepository.recordOf(day, parents)
        val records = HashMap<Long, DayRecord>()
        plans.filter { it.finalized }.forEach { records[it.day] = DayRecord(it.day, it.total, it.done, it.mandatoryTotal, it.mandatoryDone) }
        records[day] = todayRecord
        val firstDay = plans.minOfOrNull { it.day } ?: day
        val plan = plans.firstOrNull { it.day == day }

        val open = rows.filter { !it.done }
        val overdueOpen = overdue.count { !it.done }
        val localNow = Instant.ofEpochMilli(now).atZone(k.zone()).toLocalTime()
        val closeOutTime = !localNow.isBefore(k.evening) || (rows.isNotEmpty() && open.isEmpty())
        val closeOut = if (rows.isNotEmpty() && closeOutTime && !c.plan.closeOutDoneFor(day)) {
            CloseOutUi(rows.filter { it.done }.map { com.maruf.bcsprostuti.core.Bn.show(it.task.title) }, open)
        } else null

        return TodayUi(
            day = day,
            date = LocalDate.ofEpochDay(day),
            pinned = pinned, overdue = overdue, mandatory = mandatory, others = others,
            total = todayRecord.total, done = todayRecord.done,
            mandatoryTotal = todayRecord.mandatoryTotal, mandatoryDone = todayRecord.mandatoryDone,
            examDaysLeft = k.exam()?.let { it.toEpochDay() - day },
            consistency = Stats.consistency(records, day, firstDay),
            streak = Stats.streak(records, day, firstDay),
            overdueOpen = overdueOpen,
            showCatchUpBanner = overdueOpen >= k.backlogThreshold && plan?.catchUp != true,
            catchUpActive = plan?.catchUp == true,
            loadSuggestion = c.plan.loadSuggestion(records, day),
            closeOut = closeOut,
            redDays = k.overdueRedDays,
            routineWaiting = c.plan.routineWaiting(),
            routineLabel = c.plan.routinePosition()?.let { (plan, idx) ->
                val (w, d) = plan.days[idx % plan.size]
                com.maruf.bcsprostuti.core.Bn.show((if (idx >= plan.size) "রাউন্ড ${com.maruf.bcsprostuti.core.Bn.num(idx / plan.size + 1)} · " else "") + "সপ্তাহ ${com.maruf.bcsprostuti.core.Bn.num(w.week)} · Day ${com.maruf.bcsprostuti.core.Bn.num(d.day)} — ${w.title}")
            },
        )
    }

    private fun act(block: suspend () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            block()
            refresh.value++
        }
    }

    fun toggle(taskId: Long, done: Boolean) = act {
        c.plan.setDone(taskId, done)
        c.afterTaskChange()
    }

    fun startCatchUp() = act { c.plan.startCatchUpToday() }
    fun startRoutine(inDays: Int) = act {
        c.plan.startRoutine(c.plan.today() + inDays)
        c.alarms.scheduleAll(c.settings.current(), c.clock.millis())
    }
    fun pinForTomorrow(taskId: Long?) = act { c.plan.pinForTomorrow(taskId) }
    fun acceptLoad(s: LoadSuggestion) = act { c.plan.applyLoadSuggestion(s) }
    fun dismissLoad() = act { c.plan.dismissLoadSuggestion() }
}

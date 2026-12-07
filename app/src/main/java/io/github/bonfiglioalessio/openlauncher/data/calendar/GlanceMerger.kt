package io.github.bonfiglioalessio.openlauncher.data.calendar

import androidx.compose.runtime.Immutable
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask
import io.github.bonfiglioalessio.openlauncher.util.ScheduleParser
import java.util.Calendar

private const val DAY_MS = 86_400_000L
private const val UPCOMING_GRACE_PAST_MS = 20 * 60_000L
private const val UPCOMING_LOOKAHEAD_MS = 12 * 3_600_000L
private const val DUE_NOW_BEFORE_MS = 15 * 60_000L

@Immutable
sealed interface UpcomingGlanceItem {
    val title: String
    val startMillis: Long
    val isDueNow: Boolean

    @Immutable
    data class Task(
        val task: TodoTask,
        override val isDueNow: Boolean,
    ) : UpcomingGlanceItem {
        override val title: String get() = task.text
        override val startMillis: Long get() = task.scheduledAt ?: 0L
    }

    @Immutable
    data class Event(
        val event: CalendarEvent,
        override val isDueNow: Boolean,
    ) : UpcomingGlanceItem {
        override val title: String get() = event.title
        override val startMillis: Long get() = event.startMillis
    }
}

@Immutable
sealed interface TimelineDayItem {
    val sortMillis: Long
    val allDay: Boolean

    @Immutable
    data class Task(val task: TodoTask) : TimelineDayItem {
        override val sortMillis: Long get() = task.scheduledAt ?: 0L
        override val allDay: Boolean get() = task.allDay
    }

    @Immutable
    data class Event(val event: CalendarEvent) : TimelineDayItem {
        override val sortMillis: Long get() = event.startMillis
        override val allDay: Boolean get() = event.allDay
    }
}

fun pickUpcomingGlanceItem(
    tasks: List<TodoTask>,
    events: List<CalendarEvent>,
    nowMillis: Long,
): UpcomingGlanceItem? {
    val candidates = ArrayList<UpcomingGlanceItem>()

    for (task in tasks) {
        val sched = task.scheduledAt ?: continue
        if (task.isDone || task.allDay) continue
        val diff = sched - nowMillis
        if (diff >= -UPCOMING_GRACE_PAST_MS &&
            (ScheduleParser.isSameDay(sched, nowMillis) || diff <= UPCOMING_LOOKAHEAD_MS)
        ) {
            val isDueNow = diff in -UPCOMING_GRACE_PAST_MS..DUE_NOW_BEFORE_MS
            candidates.add(UpcomingGlanceItem.Task(task = task, isDueNow = isDueNow))
        }
    }

    for (event in events) {
        if (event.allDay) continue
        val ongoing = event.startMillis <= nowMillis && event.endMillis > nowMillis
        val diff = event.startMillis - nowMillis
        val withinWindow = ongoing || (
            diff >= -UPCOMING_GRACE_PAST_MS &&
                (ScheduleParser.isSameDay(event.startMillis, nowMillis) || diff <= UPCOMING_LOOKAHEAD_MS)
            )
        if (withinWindow) {
            val isDueNow = ongoing || diff in -UPCOMING_GRACE_PAST_MS..DUE_NOW_BEFORE_MS
            candidates.add(UpcomingGlanceItem.Event(event = event, isDueNow = isDueNow))
        }
    }

    if (candidates.isEmpty()) return null

    // Prefer currently due/ongoing or soonest upcoming item.
    return candidates.minWithOrNull(
        compareByDescending<UpcomingGlanceItem> { item ->
            when (item) {
                is UpcomingGlanceItem.Event -> item.event.startMillis <= nowMillis && item.event.endMillis > nowMillis
                is UpcomingGlanceItem.Task -> false
            }
        }.thenBy { it.startMillis }
    )
}

fun buildDayTimelineItems(
    tasks: List<TodoTask>,
    events: List<CalendarEvent>,
    dayStartMillis: Long,
): List<TimelineDayItem> {
    val dayEndMillis = nextDayStartMillis(dayStartMillis)
    val result = ArrayList<TimelineDayItem>()

    for (event in events) {
        val intersects = if (event.endMillis > event.startMillis) {
            event.startMillis < dayEndMillis && event.endMillis > dayStartMillis
        } else {
            ScheduleParser.isSameDay(event.startMillis, dayStartMillis)
        }
        if (intersects) {
            result.add(TimelineDayItem.Event(event))
        }
    }

    for (task in tasks) {
        val sched = task.scheduledAt ?: continue
        if (ScheduleParser.isSameDay(sched, dayStartMillis)) {
            result.add(TimelineDayItem.Task(task))
        }
    }

    return result.sortedWith(
        compareByDescending<TimelineDayItem> { it.allDay }
            .thenBy { it.sortMillis }
    )
}

fun computeMarkedDaysInMonth(
    tasks: List<TodoTask>,
    events: List<CalendarEvent>,
    year: Int,
    monthZeroBased: Int,
): Set<Int> {
    val cal = Calendar.getInstance().apply {
        clear()
        set(year, monthZeroBased, 1, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val monthStart = cal.timeInMillis
    val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    cal.add(Calendar.MONTH, 1)
    val monthEnd = cal.timeInMillis

    val marked = HashSet<Int>()
    val iterCal = Calendar.getInstance()

    for (task in tasks) {
        val sched = task.scheduledAt ?: continue
        if (sched in monthStart until monthEnd) {
            iterCal.timeInMillis = sched
            marked.add(iterCal.get(Calendar.DAY_OF_MONTH))
        }
    }

    for (event in events) {
        val clippedStart = maxOf(event.startMillis, monthStart)
        val clippedEnd = minOf(maxOf(event.endMillis, event.startMillis + 1L), monthEnd)
        if (clippedStart >= clippedEnd) continue

        var cursor = ScheduleParser.startOfDayMillis(clippedStart)
        while (cursor < clippedEnd) {
            iterCal.timeInMillis = cursor
            if (iterCal.get(Calendar.YEAR) == year && iterCal.get(Calendar.MONTH) == monthZeroBased) {
                val day = iterCal.get(Calendar.DAY_OF_MONTH)
                if (day in 1..maxDay) marked.add(day)
            }
            cursor = nextDayStartMillis(cursor)
        }
    }

    return marked
}

private fun nextDayStartMillis(dayStartMillis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = dayStartMillis
        add(Calendar.DAY_OF_YEAR, 1)
    }
    return cal.timeInMillis
}

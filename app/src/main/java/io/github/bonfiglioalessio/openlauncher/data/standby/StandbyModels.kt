package io.github.bonfiglioalessio.openlauncher.data.standby

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.calendar.CalendarEvent
import io.github.bonfiglioalessio.openlauncher.data.calendar.TimelineDayItem
import io.github.bonfiglioalessio.openlauncher.data.calendar.buildDayTimelineItems
import io.github.bonfiglioalessio.openlauncher.data.calendar.filterCalendarEvents
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask
import io.github.bonfiglioalessio.openlauncher.util.ScheduleTime
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val STANDBY_EVENT_GRACE_PAST_MS = 15 * 60_000L

enum class StandbyNightMode(
    val id: String,
    @param:StringRes val labelRes: Int,
    @param:StringRes val subtitleRes: Int,
) {
    OFF(
        id = "off",
        labelRes = R.string.standby_night_mode_off,
        subtitleRes = R.string.standby_night_mode_off_desc,
    ),
    AUTO(
        id = "auto",
        labelRes = R.string.standby_night_mode_auto,
        subtitleRes = R.string.standby_night_mode_auto_desc,
    ),
    ALWAYS(
        id = "always",
        labelRes = R.string.standby_night_mode_always,
        subtitleRes = R.string.standby_night_mode_always_desc,
    ),
    ;

    companion object {
        fun fromId(id: String?): StandbyNightMode =
            entries.firstOrNull { it.id == id } ?: AUTO
    }
}

fun isStandbyNightActive(mode: StandbyNightMode, hourOfDay: Int): Boolean = when (mode) {
    StandbyNightMode.OFF -> false
    StandbyNightMode.ALWAYS -> true
    StandbyNightMode.AUTO -> hourOfDay >= 22 || hourOfDay < 7
}

@Immutable
data class StandbyBurnInOffset(
    val xDp: Float,
    val yDp: Float,
)

/**
 * Deterministic low-amplitude Lissajous drift keyed on the minute epoch so OLED pixels
 * shift gently across charging sessions without random jumps or background timers.
 */
fun computeStandbyBurnInOffset(
    minuteEpoch: Long,
    maxXDp: Float = 8f,
    maxYDp: Float = 6f,
): StandbyBurnInOffset {
    val safeMaxX = maxXDp.coerceAtLeast(0f)
    val safeMaxY = maxYDp.coerceAtLeast(0f)
    val rawX = (sin(minuteEpoch * 0.45) * safeMaxX).toFloat()
    val rawY = (cos(minuteEpoch * 0.31) * safeMaxY).toFloat()
    val quantizedX = ((rawX * 2f).roundToInt() / 2f).coerceIn(-safeMaxX, safeMaxX)
    val quantizedY = ((rawY * 2f).roundToInt() / 2f).coerceIn(-safeMaxY, safeMaxY)
    return StandbyBurnInOffset(xDp = quantizedX, yDp = quantizedY)
}

enum class StandbyTimelineDay {
    TODAY,
    TOMORROW,
}

/** Calendar events only: to-dos have their own list, see [buildStandbyTasks]. */
@Immutable
data class StandbyTimelineState(
    val day: StandbyTimelineDay,
    val events: List<CalendarEvent>,
)

/** What is left of today, or tomorrow's events once today is over. */
fun buildStandbyTimelineState(
    events: List<CalendarEvent>,
    hiddenCalendarIds: Set<Long>,
    nowMillis: Long,
): StandbyTimelineState {
    val visibleEvents = filterCalendarEvents(events, hiddenCalendarIds)
    fun eventsOn(dayStart: Long) = buildDayTimelineItems(emptyList(), visibleEvents, dayStart)
        .mapNotNull { (it as? TimelineDayItem.Event)?.event }

    val todayStart = ScheduleTime.startOfDayMillis(nowMillis)
    val today = eventsOn(todayStart).filter { event ->
        event.allDay ||
            event.endMillis > nowMillis ||
            (
                event.endMillis == event.startMillis &&
                    event.startMillis >= nowMillis - STANDBY_EVENT_GRACE_PAST_MS
                )
    }
    if (today.isNotEmpty()) {
        return StandbyTimelineState(StandbyTimelineDay.TODAY, today)
    }
    val tomorrow = eventsOn(ScheduleTime.startOfNextDayMillis(todayStart))
    return if (tomorrow.isNotEmpty()) {
        StandbyTimelineState(StandbyTimelineDay.TOMORROW, tomorrow)
    } else {
        StandbyTimelineState(StandbyTimelineDay.TODAY, emptyList())
    }
}

/**
 * Open to-dos due by tomorrow night, earliest (and overdue) first, then the undated ones, newest
 * first. Tasks in [keepDoneIds] stay listed after completion so a mistaken tap can be undone.
 */
fun buildStandbyTasks(
    tasks: List<TodoTask>,
    nowMillis: Long,
    keepDoneIds: Set<Long> = emptySet(),
): List<TodoTask> {
    val tomorrowEnd = ScheduleTime.startOfNextDayMillis(
        ScheduleTime.startOfNextDayMillis(ScheduleTime.startOfDayMillis(nowMillis)),
    )
    return tasks
        .filter { task ->
            (!task.isDone || task.id in keepDoneIds) &&
                (task.scheduledAt == null || task.scheduledAt < tomorrowEnd)
        }
        // observeAll() moves done tasks last; a stable order keeps the row under the finger.
        .sortedWith(compareBy<TodoTask> { it.scheduledAt ?: Long.MAX_VALUE }.thenByDescending { it.createdAt })
}

@Immutable
data class StandbyRowSplit(
    val events: Int,
    val tasks: Int,
)

/** Shares [capacity] rows between the two lists; space one list does not need goes to the other. */
fun splitStandbyRows(eventCount: Int, taskCount: Int, capacity: Int): StandbyRowSplit {
    val rows = capacity.coerceAtLeast(2)
    val events = minOf(eventCount, maxOf((rows + 1) / 2, rows - taskCount))
    return StandbyRowSplit(events = events, tasks = minOf(taskCount, rows - events))
}

/** First event to show when only [count] fit: scrolls past all-day events to reach the next one. */
fun firstStandbyEventIndex(events: List<CalendarEvent>, count: Int, nowMillis: Long): Int {
    val next = events.indexOfFirst { !it.allDay && it.startMillis > nowMillis }
    return (next - count + 1).coerceAtLeast(0)
}

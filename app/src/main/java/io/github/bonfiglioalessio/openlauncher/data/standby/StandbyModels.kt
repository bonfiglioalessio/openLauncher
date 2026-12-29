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

@Immutable
data class StandbyTimelineState(
    val day: StandbyTimelineDay,
    val items: List<TimelineDayItem>,
    val nextItemIndex: Int,
)

/** Tasks in [keepDoneIds] stay listed after completion so a mistaken tap can be undone. */
fun buildStandbyTimelineState(
    tasks: List<TodoTask>,
    events: List<CalendarEvent>,
    hiddenCalendarIds: Set<Long>,
    nowMillis: Long,
    maxItems: Int = 20,
    keepDoneIds: Set<Long> = emptySet(),
): StandbyTimelineState {
    if (maxItems <= 0) {
        return StandbyTimelineState(StandbyTimelineDay.TODAY, emptyList(), -1)
    }

    val visibleEvents = filterCalendarEvents(events, hiddenCalendarIds)
    val todayStart = ScheduleTime.startOfDayMillis(nowMillis)
    val todayItems = buildDayTimelineItems(tasks, visibleEvents, todayStart).filter { item ->
        when (item) {
            is TimelineDayItem.Event -> {
                item.event.allDay ||
                    item.event.endMillis > nowMillis ||
                    (
                        item.event.endMillis == item.event.startMillis &&
                            item.event.startMillis >= nowMillis - STANDBY_EVENT_GRACE_PAST_MS
                        )
            }
            is TimelineDayItem.Task -> !item.task.isDone || item.task.id in keepDoneIds
        }
    }

    if (todayItems.isNotEmpty()) {
        val limited = todayItems.take(maxItems)
        val nextIndex = limited.indexOfFirst { item ->
            !item.allDay && when (item) {
                is TimelineDayItem.Event -> item.event.endMillis > nowMillis
                is TimelineDayItem.Task -> !item.task.isDone &&
                    (item.task.scheduledAt ?: 0L) >= nowMillis - STANDBY_EVENT_GRACE_PAST_MS
            }
        }
        return StandbyTimelineState(
            day = StandbyTimelineDay.TODAY,
            items = limited,
            nextItemIndex = nextIndex,
        )
    }

    val tomorrowStart = ScheduleTime.startOfNextDayMillis(todayStart)
    val tomorrowItems = buildDayTimelineItems(tasks, visibleEvents, tomorrowStart).filter { item ->
        when (item) {
            is TimelineDayItem.Event -> true
            is TimelineDayItem.Task -> !item.task.isDone || item.task.id in keepDoneIds
        }
    }.take(maxItems)

    if (tomorrowItems.isNotEmpty()) {
        val nextIndex = tomorrowItems.indexOfFirst { !it.allDay }
        return StandbyTimelineState(
            day = StandbyTimelineDay.TOMORROW,
            items = tomorrowItems,
            nextItemIndex = nextIndex,
        )
    }

    return StandbyTimelineState(StandbyTimelineDay.TODAY, emptyList(), -1)
}

/** To-dos the Timeline has no slot for: those without a date and the ones overdue from past days. */
fun buildStandbyOpenTasks(
    tasks: List<TodoTask>,
    nowMillis: Long,
    maxItems: Int = 20,
    keepDoneIds: Set<Long> = emptySet(),
): List<TodoTask> {
    val todayStart = ScheduleTime.startOfDayMillis(nowMillis)
    return tasks
        .filter { task ->
            (!task.isDone || task.id in keepDoneIds) &&
                (task.scheduledAt == null || task.scheduledAt < todayStart)
        }
        // observeAll() moves done tasks last; a stable order keeps the row under the finger.
        .sortedWith(compareBy<TodoTask> { it.scheduledAt ?: Long.MAX_VALUE }.thenByDescending { it.createdAt })
        .take(maxItems)
}

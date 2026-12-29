package io.github.bonfiglioalessio.openlauncher.data.standby

import io.github.bonfiglioalessio.openlauncher.data.calendar.CalendarEvent
import io.github.bonfiglioalessio.openlauncher.data.calendar.TimelineDayItem
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask
import io.github.bonfiglioalessio.openlauncher.util.ScheduleTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import kotlin.math.abs

class StandbyModelsTest {

    private fun timeOf(dayOffset: Int, hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.DECEMBER, 29 + dayOffset, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    @Test
    fun `StandbyNightMode fromId parses valid ids and falls back to AUTO`() {
        assertEquals(StandbyNightMode.OFF, StandbyNightMode.fromId("off"))
        assertEquals(StandbyNightMode.AUTO, StandbyNightMode.fromId("auto"))
        assertEquals(StandbyNightMode.ALWAYS, StandbyNightMode.fromId("always"))
        assertEquals(StandbyNightMode.AUTO, StandbyNightMode.fromId("unknown"))
        assertEquals(StandbyNightMode.AUTO, StandbyNightMode.fromId(null))
    }

    @Test
    fun `isStandbyNightActive respects OFF, ALWAYS, and AUTO hour boundaries`() {
        listOf(0, 6, 7, 12, 21, 22, 23).forEach { hour ->
            assertFalse(isStandbyNightActive(StandbyNightMode.OFF, hour))
            assertTrue(isStandbyNightActive(StandbyNightMode.ALWAYS, hour))
        }

        assertTrue(isStandbyNightActive(StandbyNightMode.AUTO, 0))
        assertTrue(isStandbyNightActive(StandbyNightMode.AUTO, 6))
        assertFalse(isStandbyNightActive(StandbyNightMode.AUTO, 7))
        assertFalse(isStandbyNightActive(StandbyNightMode.AUTO, 12))
        assertFalse(isStandbyNightActive(StandbyNightMode.AUTO, 21))
        assertTrue(isStandbyNightActive(StandbyNightMode.AUTO, 22))
        assertTrue(isStandbyNightActive(StandbyNightMode.AUTO, 23))
    }

    @Test
    fun `computeStandbyBurnInOffset stays within bounds and shifts across minutes`() {
        val seen = HashSet<StandbyBurnInOffset>()
        for (minute in 0L until 120L) {
            val offset = computeStandbyBurnInOffset(minute, maxXDp = 8f, maxYDp = 6f)
            assertTrue("x out of bounds: ${offset.xDp}", abs(offset.xDp) <= 8f)
            assertTrue("y out of bounds: ${offset.yDp}", abs(offset.yDp) <= 6f)
            seen.add(offset)
        }
        assertTrue("expected burn-in offset to move across minutes", seen.size > 10)
    }

    @Test
    fun `buildStandbyTimelineState filters past events, done tasks, and hidden calendars`() {
        val now = timeOf(0, 14, 0)
        val events = listOf(
            CalendarEvent(
                instanceId = 1,
                eventId = 1,
                title = "Morning standup",
                startMillis = timeOf(0, 9, 0),
                endMillis = timeOf(0, 9, 30),
                allDay = false,
                calendarId = 10L,
            ),
            CalendarEvent(
                instanceId = 2,
                eventId = 2,
                title = "Hidden event",
                startMillis = timeOf(0, 15, 0),
                endMillis = timeOf(0, 16, 0),
                allDay = false,
                calendarId = 99L,
            ),
            CalendarEvent(
                instanceId = 3,
                eventId = 3,
                title = "Design review",
                startMillis = timeOf(0, 16, 0),
                endMillis = timeOf(0, 17, 0),
                allDay = false,
                calendarId = 10L,
            ),
            CalendarEvent(
                instanceId = 4,
                eventId = 4,
                title = "Company holiday",
                startMillis = ScheduleTime.startOfDayMillis(now),
                endMillis = ScheduleTime.startOfNextDayMillis(now),
                allDay = true,
                calendarId = 10L,
            ),
        )
        val tasks = listOf(
            TodoTask(id = 1, text = "Done task", isDone = true, scheduledAt = timeOf(0, 15, 30)),
            TodoTask(id = 2, text = "Send notes", isDone = false, scheduledAt = timeOf(0, 15, 0)),
        )

        val state = buildStandbyTimelineState(
            tasks = tasks,
            events = events,
            hiddenCalendarIds = setOf(99L),
            nowMillis = now,
        )

        assertEquals(StandbyTimelineDay.TODAY, state.day)
        assertEquals(3, state.items.size)
        assertTrue(state.items[0] is TimelineDayItem.Event)
        assertEquals("Company holiday", (state.items[0] as TimelineDayItem.Event).event.title)
        assertEquals("Send notes", (state.items[1] as TimelineDayItem.Task).task.text)
        assertEquals("Design review", (state.items[2] as TimelineDayItem.Event).event.title)
        assertEquals(1, state.nextItemIndex)
    }

    @Test
    fun `buildStandbyTimelineState falls back to tomorrow when today is finished`() {
        val now = timeOf(0, 20, 0)
        val events = listOf(
            CalendarEvent(
                instanceId = 1,
                eventId = 1,
                title = "Earlier lunch",
                startMillis = timeOf(0, 12, 0),
                endMillis = timeOf(0, 13, 0),
                allDay = false,
            ),
            CalendarEvent(
                instanceId = 2,
                eventId = 2,
                title = "All day tomorrow",
                startMillis = ScheduleTime.startOfDayMillis(timeOf(1, 0, 0)),
                endMillis = ScheduleTime.startOfDayMillis(timeOf(2, 0, 0)),
                allDay = true,
            ),
            CalendarEvent(
                instanceId = 3,
                eventId = 3,
                title = "Dentist",
                startMillis = timeOf(1, 10, 0),
                endMillis = timeOf(1, 11, 0),
                allDay = false,
            ),
        )
        val tasks = listOf(
            TodoTask(id = 1, text = "Finished task", isDone = true, scheduledAt = timeOf(0, 21, 0)),
            TodoTask(id = 2, text = "Tomorrow task", isDone = false, scheduledAt = timeOf(1, 8, 30)),
        )

        val state = buildStandbyTimelineState(
            tasks = tasks,
            events = events,
            hiddenCalendarIds = emptySet(),
            nowMillis = now,
        )

        assertEquals(StandbyTimelineDay.TOMORROW, state.day)
        assertEquals(3, state.items.size)
        assertEquals("All day tomorrow", (state.items[0] as TimelineDayItem.Event).event.title)
        assertEquals("Tomorrow task", (state.items[1] as TimelineDayItem.Task).task.text)
        assertEquals("Dentist", (state.items[2] as TimelineDayItem.Event).event.title)
        assertEquals(1, state.nextItemIndex)
    }

    @Test
    fun `buildStandbyTimelineState returns empty today and respects maxItems`() {
        val now = timeOf(0, 10, 0)
        val emptyState = buildStandbyTimelineState(
            tasks = emptyList(),
            events = emptyList(),
            hiddenCalendarIds = emptySet(),
            nowMillis = now,
        )
        assertEquals(StandbyTimelineDay.TODAY, emptyState.day)
        assertTrue(emptyState.items.isEmpty())
        assertEquals(-1, emptyState.nextItemIndex)

        val manyTasks = (1..25).map { idx ->
            TodoTask(id = idx.toLong(), text = "Task $idx", isDone = false, scheduledAt = timeOf(0, 11, idx))
        }
        val capped = buildStandbyTimelineState(
            tasks = manyTasks,
            events = emptyList(),
            hiddenCalendarIds = emptySet(),
            nowMillis = now,
            maxItems = 5,
        )
        assertEquals(5, capped.items.size)
    }

    @Test
    fun `buildStandbyTimelineState keeps a just completed task without highlighting it`() {
        val now = timeOf(0, 10, 0)
        val tasks = listOf(
            TodoTask(id = 1, text = "Just done", isDone = true, scheduledAt = timeOf(0, 11, 0)),
            TodoTask(id = 2, text = "Next", isDone = false, scheduledAt = timeOf(0, 12, 0)),
            TodoTask(id = 3, text = "Done earlier", isDone = true, scheduledAt = timeOf(0, 13, 0)),
        )

        val state = buildStandbyTimelineState(
            tasks = tasks,
            events = emptyList(),
            hiddenCalendarIds = emptySet(),
            nowMillis = now,
            keepDoneIds = setOf(1L),
        )

        assertEquals(listOf(1L, 2L), state.items.map { (it as TimelineDayItem.Task).task.id })
        assertEquals(1, state.nextItemIndex)
    }

    @Test
    fun `buildStandbyOpenTasks lists overdue then undated tasks the Timeline does not show`() {
        val now = timeOf(0, 10, 0)
        val tasks = listOf(
            TodoTask(id = 1, text = "Undated old", createdAt = 1L),
            TodoTask(id = 2, text = "Undated new", createdAt = 2L),
            TodoTask(id = 3, text = "Today", scheduledAt = timeOf(0, 9, 0)),
            TodoTask(id = 4, text = "Next week", scheduledAt = timeOf(7, 9, 0)),
            TodoTask(id = 5, text = "Overdue", scheduledAt = timeOf(-1, 9, 0)),
            TodoTask(id = 6, text = "Done", isDone = true, createdAt = 3L),
            TodoTask(id = 7, text = "Just done", isDone = true, createdAt = 0L),
        )

        val open = buildStandbyOpenTasks(tasks, nowMillis = now, keepDoneIds = setOf(7L))

        assertEquals(listOf(5L, 2L, 1L, 7L), open.map { it.id })
        assertEquals(listOf(5L), buildStandbyOpenTasks(tasks, nowMillis = now, maxItems = 1).map { it.id })
    }
}

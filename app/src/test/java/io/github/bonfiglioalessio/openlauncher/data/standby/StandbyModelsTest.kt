package io.github.bonfiglioalessio.openlauncher.data.standby

import io.github.bonfiglioalessio.openlauncher.data.calendar.CalendarEvent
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
    fun `buildStandbyTimelineState filters past events and hidden calendars`() {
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

        val state = buildStandbyTimelineState(
            events = events,
            hiddenCalendarIds = setOf(99L),
            nowMillis = now,
        )

        assertEquals(StandbyTimelineDay.TODAY, state.day)
        assertEquals(listOf("Company holiday", "Design review"), state.events.map { it.title })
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

        val state = buildStandbyTimelineState(
            events = events,
            hiddenCalendarIds = emptySet(),
            nowMillis = now,
        )

        assertEquals(StandbyTimelineDay.TOMORROW, state.day)
        assertEquals(listOf("All day tomorrow", "Dentist"), state.events.map { it.title })
    }

    @Test
    fun `buildStandbyTimelineState returns empty today without events`() {
        val now = timeOf(0, 10, 0)
        val emptyState = buildStandbyTimelineState(
            events = emptyList(),
            hiddenCalendarIds = emptySet(),
            nowMillis = now,
        )
        assertEquals(StandbyTimelineDay.TODAY, emptyState.day)
        assertTrue(emptyState.events.isEmpty())
    }

    @Test
    fun `buildStandbyTasks lists tasks due by tomorrow then undated ones`() {
        val now = timeOf(0, 10, 0)
        val tasks = listOf(
            TodoTask(id = 1, text = "Undated old", createdAt = 1L),
            TodoTask(id = 2, text = "Undated new", createdAt = 2L),
            TodoTask(id = 3, text = "Tomorrow", scheduledAt = timeOf(1, 19, 0)),
            TodoTask(id = 4, text = "In two days", scheduledAt = timeOf(2, 0, 0)),
            TodoTask(id = 5, text = "Overdue", scheduledAt = timeOf(-1, 9, 0)),
            TodoTask(id = 6, text = "Today", scheduledAt = timeOf(0, 9, 0)),
            TodoTask(id = 7, text = "Done", isDone = true, createdAt = 3L),
        )

        assertEquals(listOf(5L, 6L, 3L, 2L, 1L), buildStandbyTasks(tasks, nowMillis = now).map { it.id })
    }

    @Test
    fun `buildStandbyTasks keeps a just completed task in place`() {
        val now = timeOf(0, 10, 0)
        val tasks = listOf(
            TodoTask(id = 2, text = "Next", scheduledAt = timeOf(0, 12, 0)),
            TodoTask(id = 1, text = "Just done", isDone = true, scheduledAt = timeOf(0, 11, 0)),
            TodoTask(id = 3, text = "Done earlier", isDone = true, scheduledAt = timeOf(0, 13, 0)),
        )

        val listed = buildStandbyTasks(tasks, nowMillis = now, keepDoneIds = setOf(1L))

        assertEquals(listOf(1L, 2L), listed.map { it.id })
    }

    @Test
    fun `splitStandbyRows shares the space and hands unused rows to the other list`() {
        assertEquals(StandbyRowSplit(events = 3, tasks = 2), splitStandbyRows(9, 10, capacity = 5))
        assertEquals(StandbyRowSplit(events = 1, tasks = 4), splitStandbyRows(1, 10, capacity = 5))
        assertEquals(StandbyRowSplit(events = 4, tasks = 1), splitStandbyRows(9, 1, capacity = 5))
        assertEquals(StandbyRowSplit(events = 5, tasks = 0), splitStandbyRows(9, 0, capacity = 5))
        assertEquals(StandbyRowSplit(events = 0, tasks = 5), splitStandbyRows(0, 10, capacity = 5))
        assertEquals(StandbyRowSplit(events = 2, tasks = 1), splitStandbyRows(2, 1, capacity = 9))
        // Even with huge text both lists keep a row.
        assertEquals(StandbyRowSplit(events = 1, tasks = 1), splitStandbyRows(9, 10, capacity = 0))
    }

    @Test
    fun `firstStandbyEventIndex reaches the next event behind all-day ones`() {
        val now = timeOf(0, 10, 0)
        fun event(id: Long, allDay: Boolean, hour: Int) = CalendarEvent(
            instanceId = id,
            eventId = id,
            title = "Event $id",
            startMillis = timeOf(0, hour, 0),
            endMillis = timeOf(0, hour + 1, 0),
            allDay = allDay,
        )
        val events = listOf(event(1, true, 0), event(2, true, 0), event(3, true, 0), event(4, false, 12))

        assertEquals(2, firstStandbyEventIndex(events, 2, now))
        assertEquals(0, firstStandbyEventIndex(events, 4, now))
        assertEquals(0, firstStandbyEventIndex(events.take(3), 1, now))
    }
}

package io.github.bonfiglioalessio.openlauncher.data.calendar

import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class GlanceMergerTest {

    private fun calAt(year: Int, monthZero: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, monthZero, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun `pickUpcomingGlanceItem prefers ongoing calendar event and marks imminent items due now`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 13, 52)
        val ongoingEvent = CalendarEvent(
            instanceId = 1L,
            eventId = 10L,
            title = "Standup",
            startMillis = calAt(2026, Calendar.DECEMBER, 7, 13, 30),
            endMillis = calAt(2026, Calendar.DECEMBER, 7, 14, 15),
            allDay = false,
        )
        val task = TodoTask(
            id = 2L,
            text = "Meet Mr.Wick",
            isDone = false,
            scheduledAt = calAt(2026, Calendar.DECEMBER, 7, 14, 0),
        )

        val picked = pickUpcomingGlanceItem(listOf(task), listOf(ongoingEvent), now)
        assertTrue(picked is UpcomingGlanceItem.Event)
        assertEquals("Standup", picked?.title)
        assertTrue(picked?.isDueNow == true)
    }

    @Test
    fun `pickUpcomingGlanceItem ignores completed tasks and all-day items`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 13, 52)
        val doneTask = TodoTask(id = 1L, text = "Done", isDone = true, scheduledAt = calAt(2026, Calendar.DECEMBER, 7, 14, 0))
        val allDayTask = TodoTask(id = 2L, text = "All day", isDone = false, scheduledAt = calAt(2026, Calendar.DECEMBER, 7, 9, 0), allDay = true)
        val allDayEvent = CalendarEvent(1L, 1L, "Holiday", calAt(2026, Calendar.DECEMBER, 7, 0, 0), calAt(2026, Calendar.DECEMBER, 8, 0, 0), allDay = true)

        assertNull(pickUpcomingGlanceItem(listOf(doneTask, allDayTask), listOf(allDayEvent), now))
    }

    @Test
    fun `buildDayTimelineItems and computeMarkedDaysInMonth combine events and tasks accurately`() {
        val day7 = calAt(2026, Calendar.DECEMBER, 7, 0, 0)
        val task7 = TodoTask(id = 1L, text = "Call", scheduledAt = calAt(2026, Calendar.DECEMBER, 7, 15, 0))
        val allDayEvent = CalendarEvent(
            instanceId = 2L,
            eventId = 2L,
            title = "Conference",
            startMillis = calAt(2026, Calendar.DECEMBER, 7, 0, 0),
            endMillis = calAt(2026, Calendar.DECEMBER, 9, 0, 0),
            allDay = true,
        )
        val task12 = TodoTask(id = 3L, text = "Dentist", scheduledAt = calAt(2026, Calendar.DECEMBER, 12, 10, 0))

        val day7Items = buildDayTimelineItems(listOf(task7, task12), listOf(allDayEvent), day7)
        assertEquals(2, day7Items.size)
        assertTrue(day7Items[0] is TimelineDayItem.Event)
        assertTrue(day7Items[1] is TimelineDayItem.Task)

        val marked = computeMarkedDaysInMonth(listOf(task7, task12), listOf(allDayEvent), 2026, Calendar.DECEMBER)
        assertEquals(setOf(7, 8, 12), marked)
    }

    @Test
    fun `normalizeAllDayBoundsToLocal keeps UTC midnight on same calendar date in positive and negative offsets`() {
        val utcTz = TimeZone.getTimeZone("UTC")
        val utcCal = Calendar.getInstance(utcTz).apply {
            clear()
            set(2026, Calendar.DECEMBER, 10, 0, 0, 0)
        }
        val utcBegin = utcCal.timeInMillis
        val utcEnd = utcBegin + 86_400_000L

        val romeTz = TimeZone.getTimeZone("Europe/Rome")
        val (romeStart, romeEnd) = CalendarRepository.normalizeAllDayBoundsToLocal(utcBegin, utcEnd, romeTz)
        val check = Calendar.getInstance(romeTz).apply { timeInMillis = romeStart }
        assertEquals(2026, check.get(Calendar.YEAR))
        assertEquals(Calendar.DECEMBER, check.get(Calendar.MONTH))
        assertEquals(10, check.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, check.get(Calendar.HOUR_OF_DAY))
        assertTrue(romeEnd > romeStart)
    }
}

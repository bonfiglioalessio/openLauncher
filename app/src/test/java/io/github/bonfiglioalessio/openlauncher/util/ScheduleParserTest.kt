package io.github.bonfiglioalessio.openlauncher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class ScheduleParserTest {

    private fun calAt(year: Int, monthZero: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, monthZero, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun `parses English and Italian relative durations`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 10, 0)

        val en = ScheduleParser.parse("Standup in 30m", now)
        assertEquals("Standup", en.cleanText)
        assertFalse(en.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 7, 10, 30), en.scheduledAtMillis)

        val it = ScheduleParser.parse("Controllare forno tra 1 ora e 15 minuti", now)
        assertEquals("Controllare forno", it.cleanText)
        assertFalse(it.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 7, 11, 15), it.scheduledAtMillis)
    }

    @Test
    fun `parses English and Italian explicit times and today tomorrow dopodomani`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 9, 0)

        val meet = ScheduleParser.parse("Meet Mr.Wick at 2pm", now)
        assertEquals("Meet Mr.Wick", meet.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 7, 14, 0), meet.scheduledAtMillis)

        val itTime = ScheduleParser.parse("Palestra domani alle 18:30", now)
        assertEquals("Palestra", itTime.cleanText)
        assertFalse(itTime.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 8, 18, 30), itTime.scheduledAtMillis)

        val allDay = ScheduleParser.parse("Spesa dopodomani", now)
        assertEquals("Spesa", allDay.cleanText)
        assertTrue(allDay.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 9, 9, 0), allDay.scheduledAtMillis)
    }

    @Test
    fun `parses weekdays, dates, noon and midnight in both languages`() {
        // 2026-12-07 is a Monday
        val now = calAt(2026, Calendar.DECEMBER, 7, 9, 0)

        val fri = ScheduleParser.parse("Doctor on Fri 4pm", now)
        assertEquals("Doctor", fri.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 11, 16, 0), fri.scheduledAtMillis)

        val itDay = ScheduleParser.parse("Dentista venerdì alle 9", now)
        assertEquals("Dentista", itDay.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 11, 9, 0), itDay.scheduledAtMillis)

        val itMonth = ScheduleParser.parse("Cena 15 dicembre alle 20:30", now)
        assertEquals("Cena", itMonth.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 15, 20, 30), itMonth.scheduledAtMillis)

        val mezzogiorno = ScheduleParser.parse("Pranzo a mezzogiorno", now)
        assertEquals("Pranzo", mezzogiorno.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 7, 12, 0), mezzogiorno.scheduledAtMillis)
    }

    @Test
    fun `leaves unscheduled text untouched and avoids false bare numbers`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 9, 0)

        val plain = ScheduleParser.parse("Buy milk and eggs", now)
        assertEquals("Buy milk and eggs", plain.cleanText)
        assertNull(plain.scheduledAtMillis)

        val weight = ScheduleParser.parse("Buy 2 kg apples", now)
        assertNull(weight.scheduledAtMillis)
    }

    @Test
    fun `formats countdown and short badge in EN and IT`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 13, 52)
        val at1400 = calAt(2026, Calendar.DECEMBER, 7, 14, 0)
        val tmrwAllDay = calAt(2026, Calendar.DECEMBER, 8, 9, 0)

        assertEquals("in 8m", ScheduleParser.formatCountdown(at1400, now, isItalian = false))
        assertEquals("tra 8m", ScheduleParser.formatCountdown(at1400, now, isItalian = true))
        assertEquals("NOW", ScheduleParser.formatCountdown(now, now, isItalian = false))
        assertEquals("ORA", ScheduleParser.formatCountdown(now, now, isItalian = true))

        assertEquals("14:00", ScheduleParser.formatShortBadge(at1400, allDay = false, use24h = true, nowMillis = now, isItalian = false, locale = Locale.US))
        assertEquals("Tmrw", ScheduleParser.formatShortBadge(tmrwAllDay, allDay = true, use24h = true, nowMillis = now, isItalian = false, locale = Locale.US))
        assertEquals("Dom", ScheduleParser.formatShortBadge(tmrwAllDay, allDay = true, use24h = true, nowMillis = now, isItalian = true, locale = Locale.ITALY))
        assertNotNull(ScheduleParser.startOfDayMillis(now))
    }

    @Test
    fun `utcDateMillis and localDayStart round-trip without timezone day shift`() {
        val romeTz = TimeZone.getTimeZone("Europe/Rome")
        val nyTz = TimeZone.getTimeZone("America/New_York")

        val localRome = Calendar.getInstance(romeTz).apply {
            clear()
            set(2026, Calendar.DECEMBER, 15, 14, 30, 0)
        }.timeInMillis
        val utcRome = ScheduleParser.localDayStartToUtcDateMillis(localRome, romeTz)
        val backRome = ScheduleParser.utcDateMillisToLocalDayStart(utcRome, romeTz)
        val checkRome = Calendar.getInstance(romeTz).apply { timeInMillis = backRome }
        assertEquals(2026, checkRome.get(Calendar.YEAR))
        assertEquals(Calendar.DECEMBER, checkRome.get(Calendar.MONTH))
        assertEquals(15, checkRome.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, checkRome.get(Calendar.HOUR_OF_DAY))

        val backNy = ScheduleParser.utcDateMillisToLocalDayStart(utcRome, nyTz)
        val checkNy = Calendar.getInstance(nyTz).apply { timeInMillis = backNy }
        assertEquals(15, checkNy.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, checkNy.get(Calendar.HOUR_OF_DAY))
    }
}

package io.github.bonfiglioalessio.openlauncher.util

import android.content.Context
import io.github.bonfiglioalessio.openlauncher.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Calendar

/**
 * Reads the shipped `schedule_*` arrays instead of hand-written fixtures, so a
 * typo in `strings.xml` fails the suite.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScheduleResourcesTest {

    private fun context(qualifiers: String): Context {
        RuntimeEnvironment.setQualifiers(qualifiers)
        return RuntimeEnvironment.getApplication()
    }

    private fun vocabulary(qualifiers: String): ScheduleVocabulary =
        ScheduleVocabulary.fromResources(context(qualifiers))

    private fun calAt(year: Int, monthZero: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, monthZero, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun `reads the shipped arrays and merges the English fallback`() {
        val spanish = vocabulary("es")
        assertEquals("es", spanish.locale.language)
        assertTrue(spanish.dayTomorrow.contains("mañana"))
        assertFalse(spanish.timePrefixes.contains("a"))
        assertTrue(spanish.specialTimePrefixes.contains("a"))
        assertTrue(spanish.monthAliases.contains("setiembre:9"))
        assertTrue(spanish.relativePrefixes.contains("en"))
        assertTrue(spanish.relativePrefixes.contains("in"))
        assertTrue(spanish.timePrefixes.contains("at"))

        val italian = vocabulary("it")
        assertEquals("it", italian.locale.language)
        assertTrue(italian.dayTomorrow.contains("domani"))
        assertFalse(italian.timePrefixes.contains("a"))
        assertTrue(italian.specialTimePrefixes.contains("a"))
        assertTrue(italian.monthAliases.contains("sett:9"))
        assertTrue(italian.timePrefixes.contains("at"))

        val english = vocabulary("en")
        assertEquals("en", english.locale.language)
        assertTrue(english.weekdayAliases.contains("tues:3"))
        assertTrue(english.monthAliases.contains("sept:9"))
        assertTrue(english.specialTimePrefixes.isEmpty())
    }

    @Test
    fun `marks translated languages in resources`() {
        assertEquals("false", context("en").getString(R.string.language_supported))
        assertEquals("true", context("es").getString(R.string.language_supported))
        assertEquals("true", context("it").getString(R.string.language_supported))
    }

    @Test
    fun `parses the review cases with the shipped arrays`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 10, 0)

        val english = vocabulary("en")
        val ordinal = ScheduleParser.parse("Dinner Dec 15th", now, vocabulary = english)
        assertEquals("Dinner", ordinal.cleanText)
        assertTrue(ordinal.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 15, 9, 0), ordinal.scheduledAtMillis)

        val alias = ScheduleParser.parse("Call mom tues 6pm", now, vocabulary = english)
        assertEquals("Call mom", alias.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 8, 18, 0), alias.scheduledAtMillis)

        val italian = vocabulary("it")
        val sett = ScheduleParser.parse("Cena 15 sett", now, vocabulary = italian)
        assertEquals("Cena", sett.cleanText)
        assertTrue(sett.allDay)
        assertEquals(calAt(2027, Calendar.SEPTEMBER, 15, 9, 0), sett.scheduledAtMillis)

        val count = ScheduleParser.parse("Invitare a 20 persone", now, vocabulary = italian)
        assertEquals("Invitare a 20 persone", count.cleanText)
        assertNull(count.scheduledAtMillis)

        val spanish = vocabulary("es")
        val sea = ScheduleParser.parse("Ir al mar el sábado", now, vocabulary = spanish)
        assertEquals("Ir al mar", sea.cleanText)
        assertTrue(sea.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 12, 9, 0), sea.scheduledAtMillis)

        val morning = ScheduleParser.parse(
            "Reunión mañana por la mañana",
            now,
            vocabulary = spanish,
        )
        assertEquals("Reunión", morning.cleanText)
        assertTrue(morning.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 8, 9, 0), morning.scheduledAtMillis)
    }
}

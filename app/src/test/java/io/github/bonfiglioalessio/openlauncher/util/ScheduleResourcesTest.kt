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
    fun `reads the shipped arrays and merges every shipped language`() {
        val spanish = vocabulary("es")
        assertEquals("es", spanish.locale.language)
        assertTrue(spanish.dayTomorrow.contains("mañana"))
        assertFalse(spanish.timePrefixes.contains("a"))
        assertTrue(spanish.specialTimePrefixes.contains("a"))
        assertTrue(spanish.monthAliases.contains("setiembre:9"))
        assertTrue(spanish.relativePrefixes.contains("en"))
        assertTrue(spanish.relativePrefixes.contains("in"))
        assertTrue(spanish.timePrefixes.contains("at"))
        assertTrue(spanish.dayTomorrow.contains("domani"))

        val italian = vocabulary("it")
        assertEquals("it", italian.locale.language)
        assertTrue(italian.dayTomorrow.contains("domani"))
        assertFalse(italian.timePrefixes.contains("a"))
        assertTrue(italian.specialTimePrefixes.contains("a"))
        assertTrue(italian.monthAliases.contains("sett:9"))
        assertTrue(italian.timePrefixes.contains("at"))
        assertTrue(italian.dayTomorrow.contains("mañana"))

        val english = vocabulary("en")
        assertEquals("en", english.locale.language)
        assertTrue(english.weekdayAliases.contains("tues:3"))
        assertTrue(english.monthAliases.contains("sept:9"))
        // Mixed input: English keeps the Italian and Spanish words it
        // understood before the refactor.
        assertTrue(english.dayTomorrow.contains("domani"))
        assertTrue(english.dayTomorrow.contains("mañana"))
        assertTrue(english.specialTimePrefixes.contains("a"))
    }

    @Test
    fun `marks translated languages in resources`() {
        assertFalse(context("en").resources.getBoolean(R.bool.language_supported))
        assertTrue(context("es").resources.getBoolean(R.bool.language_supported))
        assertTrue(context("it").resources.getBoolean(R.bool.language_supported))
    }

    @Test
    fun `parses the review cases with the shipped arrays`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 10, 0)

        val english = vocabulary("en")
        val ordinal = ScheduleParser.parse("Dinner Dec 15th", now, vocabulary = english)
        assertEquals("Dinner", ordinal.cleanText)
        assertTrue(ordinal.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 15, 9, 0), ordinal.scheduledAtMillis)

        val dayFirst = ScheduleParser.parse("Dinner 15th Dec", now, vocabulary = english)
        assertEquals("Dinner", dayFirst.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 15, 9, 0), dayFirst.scheduledAtMillis)

        val connector = ScheduleParser.parse(
            "Dinner on 15th of December",
            now,
            vocabulary = english,
        )
        assertEquals("Dinner", connector.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 15, 9, 0), connector.scheduledAtMillis)

        val alias = ScheduleParser.parse("Call mom tues 6pm", now, vocabulary = english)
        assertEquals("Call mom", alias.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 8, 18, 0), alias.scheduledAtMillis)

        val shortAlias = ScheduleParser.parse("Call mom tue 6pm", now, vocabulary = english)
        assertEquals("Call mom", shortAlias.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 8, 18, 0), shortAlias.scheduledAtMillis)

        // Review case: app in English still understands Italian input.
        val mixedInEnglish = ScheduleParser.parse(
            "Palestra domani alle 18:30",
            now,
            vocabulary = english,
        )
        assertEquals("Palestra", mixedInEnglish.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 8, 18, 30), mixedInEnglish.scheduledAtMillis)

        val italian = vocabulary("it")
        val sett = ScheduleParser.parse("Cena 15 sett", now, vocabulary = italian)
        assertEquals("Cena", sett.cleanText)
        assertTrue(sett.allDay)
        assertEquals(calAt(2027, Calendar.SEPTEMBER, 15, 9, 0), sett.scheduledAtMillis)

        // Review case: app in Italian still understands English input.
        val mixedInItalian = ScheduleParser.parse(
            "Palestra tomorrow at 18:30",
            now,
            vocabulary = italian,
        )
        assertEquals("Palestra", mixedInItalian.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 8, 18, 30), mixedInItalian.scheduledAtMillis)

        for (input in listOf(
            "Invitare a 20 persone",
            "Comprare biglietti a 18 euro",
        )) {
            val parsed = ScheduleParser.parse(input, now, vocabulary = italian)
            assertEquals(input, parsed.cleanText)
            assertNull(parsed.scheduledAtMillis)
        }

        val spanish = vocabulary("es")
        val spanishPrice = ScheduleParser.parse(
            "Comprar 2 entradas a 20 euros",
            now,
            vocabulary = spanish,
        )
        assertEquals("Comprar 2 entradas a 20 euros", spanishPrice.cleanText)
        assertNull(spanishPrice.scheduledAtMillis)

        val sea = ScheduleParser.parse("Ir al mar el sábado", now, vocabulary = spanish)
        assertEquals("Ir al mar", sea.cleanText)
        assertTrue(sea.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 12, 9, 0), sea.scheduledAtMillis)

        val seaAtNight = ScheduleParser.parse("Ir al mar a las 20", now, vocabulary = spanish)
        assertEquals("Ir al mar", seaAtNight.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 7, 20, 0), seaAtNight.scheduledAtMillis)

        val calmSea = ScheduleParser.parse("El mar está tranquilo", now, vocabulary = spanish)
        assertEquals("El mar está tranquilo", calmSea.cleanText)
        assertNull(calmSea.scheduledAtMillis)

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

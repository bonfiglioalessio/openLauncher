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

    private val enLabels = ScheduleLabels(
        today = "Today",
        tomorrow = "Tmrw",
        yesterday = "Yest",
        now = "NOW",
        agoFormat = "%1\$s ago",
        inFormat = "in %1\$s",
    )
    private val itLabels = ScheduleLabels(
        today = "Oggi",
        tomorrow = "Dom",
        yesterday = "Ieri",
        now = "ORA",
        agoFormat = "%1\$s fa",
        inFormat = "tra %1\$s",
    )
    private val esLabels = ScheduleLabels(
        today = "Hoy",
        tomorrow = "Mañ",
        yesterday = "Ayer",
        now = "AHORA",
        agoFormat = "hace %1\$s",
        inFormat = "en %1\$s",
    )

    private val enVocabulary = ScheduleVocabulary(
        relativePrefixes = listOf("in"),
        hourUnits = listOf("h", "hr", "hrs", "hour", "hours"),
        minuteUnits = listOf("m", "min", "mins", "minute", "minutes"),
        unitConnectors = listOf("and"),
        periodAm = listOf("morning"),
        periodAfternoon = listOf("afternoon"),
        periodPm = listOf("tonight", "evening", "night"),
        periodPrefixes = listOf("in the", "this", "at", "on"),
        dayAfterTomorrow = listOf("day after tomorrow"),
        dayTomorrow = listOf("tomorrow", "tmrw", "tmr"),
        dayToday = listOf("today", "tonight"),
        datePrefixes = listOf("on", "by", "for"),
        dateConnectors = listOf("of"),
        weekNext = listOf("next"),
        weekThis = listOf("this"),
        timePrefixes = listOf("at", "by", "before", "around", "from", "till", "until", "after"),
        amMarkers = listOf("am", "a.m."),
        pmMarkers = listOf("pm", "p.m."),
        noonWords = listOf("noon", "midday"),
        midnightWords = listOf("midnight"),
        ordinalSuffixes = listOf("st", "nd", "rd", "th"),
        weekdayAliases = listOf("tue:3", "tues:3", "thur:5", "thurs:5"),
        monthAliases = listOf("sept:9"),
        locale = Locale.ENGLISH,
    )

    private val esVocabulary = ScheduleVocabulary(
        relativePrefixes = listOf("en", "dentro de"),
        hourUnits = listOf("h", "hora", "horas"),
        minuteUnits = listOf("m", "min", "minuto", "minutos"),
        unitConnectors = listOf("y"),
        periodAm = listOf("mañana", "madrugada"),
        periodAfternoon = listOf("tarde"),
        periodPm = listOf("noche"),
        periodPrefixes = listOf("por la", "esta", "de la", "en la", "a la"),
        dayAfterTomorrow = listOf("pasado mañana"),
        dayTomorrow = listOf("mañana"),
        dayToday = listOf("hoy", "esta noche"),
        datePrefixes = listOf("el", "para"),
        dateConnectors = listOf("de"),
        weekNext = listOf("próximo", "próxima", "proximo", "proxima", "que viene"),
        weekThis = listOf("este", "esta"),
        timePrefixes = listOf(
            "a las", "a la", "al", "sobre las", "antes de las",
            "después de las", "despues de las", "desde las", "hasta las",
        ),
        specialTimePrefixes = listOf("a"),
        amMarkers = listOf("am", "a.m."),
        pmMarkers = listOf("pm", "p.m."),
        noonWords = listOf("mediodía", "mediodia"),
        midnightWords = listOf("medianoche"),
        ordinalSuffixes = listOf("º", "ª"),
        monthAliases = listOf("sept:9", "setiembre:9"),
        locale = Locale.forLanguageTag("es"),
    )

    private val itVocabulary = ScheduleVocabulary(
        relativePrefixes = listOf("tra", "fra"),
        hourUnits = listOf("h", "ora", "ore"),
        minuteUnits = listOf("m", "min", "minuto", "minuti"),
        unitConnectors = listOf("e"),
        periodAm = listOf("mattina"),
        periodAfternoon = listOf("pomeriggio"),
        periodPm = listOf("stasera", "sera", "notte"),
        periodPrefixes = listOf("di", "questa", "nel", "in", "della", "del"),
        dayAfterTomorrow = listOf("dopodomani"),
        dayTomorrow = listOf("domani"),
        dayToday = listOf("oggi", "stasera"),
        datePrefixes = listOf("il", "per"),
        dateConnectors = emptyList(),
        weekNext = listOf("prossimo", "prossima", "prossimi", "prossime"),
        weekThis = listOf("questo", "questa"),
        timePrefixes = listOf(
            "alle", "verso", "entro", "per le", "dalle", "fino alle",
            "dopo le", "prima delle",
        ),
        specialTimePrefixes = listOf("a"),
        amMarkers = listOf("am", "a.m."),
        pmMarkers = listOf("pm", "p.m."),
        noonWords = listOf("mezzogiorno"),
        midnightWords = listOf("mezzanotte"),
        ordinalSuffixes = listOf("º", "ª"),
        monthAliases = listOf("sett:9"),
        locale = Locale.ITALIAN,
    )

    @Test
    fun `parses English and Italian relative durations`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 10, 0)

        val en = ScheduleParser.parse("Standup in 30m", now, vocabulary = enVocabulary)
        assertEquals("Standup", en.cleanText)
        assertFalse(en.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 7, 10, 30), en.scheduledAtMillis)

        val it = ScheduleParser.parse(
            "Controllare forno tra 1 ora e 15 minuti",
            now,
            vocabulary = itVocabulary,
        )
        assertEquals("Controllare forno", it.cleanText)
        assertFalse(it.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 7, 11, 15), it.scheduledAtMillis)
    }

    @Test
    fun `parses Spanish relative durations`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 10, 0)

        val en30 = ScheduleParser.parse("Reunión en 30m", now, vocabulary = esVocabulary)
        assertEquals("Reunión", en30.cleanText)
        assertFalse(en30.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 7, 10, 30), en30.scheduledAtMillis)

        val dentro = ScheduleParser.parse("Llamar dentro de 2 horas", now, vocabulary = esVocabulary)
        assertEquals("Llamar", dentro.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 7, 12, 0), dentro.scheduledAtMillis)
    }

    @Test
    fun `parses Spanish explicit times and today tomorrow pasado manana`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 9, 0)

        val time = ScheduleParser.parse("Gimnasio mañana a las 18:30", now, vocabulary = esVocabulary)
        assertEquals("Gimnasio", time.cleanText)
        assertFalse(time.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 8, 18, 30), time.scheduledAtMillis)

        val allDay = ScheduleParser.parse("Compra pasado mañana", now, vocabulary = esVocabulary)
        assertEquals("Compra", allDay.cleanText)
        assertTrue(allDay.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 9, 9, 0), allDay.scheduledAtMillis)

        val today = ScheduleParser.parse("Pagar factura hoy a las 20", now, vocabulary = esVocabulary)
        assertEquals("Pagar factura", today.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 7, 20, 0), today.scheduledAtMillis)
    }

    @Test
    fun `parses Spanish weekdays, dates and midday`() {
        // 2026-12-07 is a Monday
        val now = calAt(2026, Calendar.DECEMBER, 7, 9, 0)

        val day = ScheduleParser.parse("Dentista el viernes a las 9", now, vocabulary = esVocabulary)
        assertEquals("Dentista", day.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 11, 9, 0), day.scheduledAtMillis)

        val month = ScheduleParser.parse(
            "Cena 15 de diciembre a las 20:30",
            now,
            vocabulary = esVocabulary,
        )
        assertEquals("Cena", month.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 15, 20, 30), month.scheduledAtMillis)

        val midnight = ScheduleParser.parse("Cierre a medianoche", now, vocabulary = esVocabulary)
        assertEquals("Cierre", midnight.cleanText)
        // Today's 00:00 already passed: the parser moves to the next midnight.
        assertEquals(calAt(2026, Calendar.DECEMBER, 8, 0, 0), midnight.scheduledAtMillis)
    }

    @Test
    fun `parses English and Italian explicit times and today tomorrow dopodomani`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 9, 0)

        val meet = ScheduleParser.parse("Meet Mr.Wick at 2pm", now, vocabulary = enVocabulary)
        assertEquals("Meet Mr.Wick", meet.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 7, 14, 0), meet.scheduledAtMillis)

        val itTime = ScheduleParser.parse("Palestra domani alle 18:30", now, vocabulary = itVocabulary)
        assertEquals("Palestra", itTime.cleanText)
        assertFalse(itTime.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 8, 18, 30), itTime.scheduledAtMillis)

        val allDay = ScheduleParser.parse("Spesa dopodomani", now, vocabulary = itVocabulary)
        assertEquals("Spesa", allDay.cleanText)
        assertTrue(allDay.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 9, 9, 0), allDay.scheduledAtMillis)
    }

    @Test
    fun `parses weekdays, dates, noon and midnight in both languages`() {
        // 2026-12-07 is a Monday
        val now = calAt(2026, Calendar.DECEMBER, 7, 9, 0)

        val fri = ScheduleParser.parse("Doctor on Fri 4pm", now, vocabulary = enVocabulary)
        assertEquals("Doctor", fri.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 11, 16, 0), fri.scheduledAtMillis)

        val itDay = ScheduleParser.parse("Dentista venerdì alle 9", now, vocabulary = itVocabulary)
        assertEquals("Dentista", itDay.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 11, 9, 0), itDay.scheduledAtMillis)

        val itMonth = ScheduleParser.parse(
            "Cena 15 dicembre alle 20:30",
            now,
            vocabulary = itVocabulary,
        )
        assertEquals("Cena", itMonth.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 15, 20, 30), itMonth.scheduledAtMillis)

        val mezzogiorno = ScheduleParser.parse(
            "Pranzo a mezzogiorno",
            now,
            vocabulary = itVocabulary,
        )
        assertEquals("Pranzo", mezzogiorno.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 7, 12, 0), mezzogiorno.scheduledAtMillis)
    }

    @Test
    fun `parses English ordinal dates and removes the suffix`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 9, 0)

        val monthFirst = ScheduleParser.parse("Dinner Dec 15th", now, vocabulary = enVocabulary)
        assertEquals("Dinner", monthFirst.cleanText)
        assertTrue(monthFirst.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 15, 9, 0), monthFirst.scheduledAtMillis)

        val dayFirst = ScheduleParser.parse("Dinner 15th Dec", now, vocabulary = enVocabulary)
        assertEquals("Dinner", dayFirst.cleanText)
        assertTrue(dayFirst.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 15, 9, 0), dayFirst.scheduledAtMillis)

        val connector = ScheduleParser.parse(
            "Dinner on 15th of December",
            now,
            vocabulary = enVocabulary,
        )
        assertEquals("Dinner", connector.cleanText)
        assertTrue(connector.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 15, 9, 0), connector.scheduledAtMillis)
    }

    @Test
    fun `parses Spanish ordinal dates`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 9, 0)

        val ordinal = ScheduleParser.parse(
            "Cena 15º de diciembre a las 20:30",
            now,
            vocabulary = esVocabulary,
        )
        assertEquals("Cena", ordinal.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 15, 20, 30), ordinal.scheduledAtMillis)
    }

    @Test
    fun `parses weekday and month aliases`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 10, 0)

        val tues = ScheduleParser.parse("Call mom tues 6pm", now, vocabulary = enVocabulary)
        assertEquals("Call mom", tues.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 8, 18, 0), tues.scheduledAtMillis)

        for (alias in listOf("thur", "thurs")) {
            val doctor = ScheduleParser.parse("Doctor $alias 4pm", now, vocabulary = enVocabulary)
            assertEquals("Doctor", doctor.cleanText)
            assertEquals(calAt(2026, Calendar.DECEMBER, 10, 16, 0), doctor.scheduledAtMillis)
        }

        for (alias in listOf("sept", "setiembre")) {
            val dinner = ScheduleParser.parse("Cena 15 $alias", now, vocabulary = esVocabulary)
            assertEquals("Cena", dinner.cleanText)
            assertTrue(dinner.allDay)
            assertEquals(calAt(2027, Calendar.SEPTEMBER, 15, 9, 0), dinner.scheduledAtMillis)
        }

        val italian = ScheduleParser.parse("Cena 15 sett", now, vocabulary = itVocabulary)
        assertEquals("Cena", italian.cleanText)
        assertTrue(italian.allDay)
        assertEquals(calAt(2027, Calendar.SEPTEMBER, 15, 9, 0), italian.scheduledAtMillis)
    }

    @Test
    fun `parses mixed-language input with English fallback`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 10, 0)

        val itWithEnglish = itVocabulary.withFallback(enVocabulary)
        val tomorrow = ScheduleParser.parse(
            "Palestra tomorrow at 18:30",
            now,
            vocabulary = itWithEnglish,
        )
        assertEquals("Palestra", tomorrow.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 8, 18, 30), tomorrow.scheduledAtMillis)

        val enWithItalian = enVocabulary.withFallback(itVocabulary)
        val domani = ScheduleParser.parse(
            "Palestra domani alle 18:30",
            now,
            vocabulary = enWithItalian,
        )
        assertEquals("Palestra", domani.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 8, 18, 30), domani.scheduledAtMillis)

        val esWithBoth = esVocabulary.withFallback(enVocabulary).withFallback(itVocabulary)

        val italian = ScheduleParser.parse("Cena domani alle 20:00", now, vocabulary = esWithBoth)
        assertEquals("Cena", italian.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 8, 20, 0), italian.scheduledAtMillis)

        val english = ScheduleParser.parse("Cena tomorrow at 20:00", now, vocabulary = esWithBoth)
        assertEquals("Cena", english.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 8, 20, 0), english.scheduledAtMillis)
    }

    @Test
    fun `only accepts bare a before noon and midnight`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 10, 0)

        val lunch = ScheduleParser.parse("Pranzo a mezzogiorno", now, vocabulary = itVocabulary)
        assertEquals("Pranzo", lunch.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 7, 12, 0), lunch.scheduledAtMillis)

        val midnight = ScheduleParser.parse("Cierre a medianoche", now, vocabulary = esVocabulary)
        assertEquals("Cierre", midnight.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 8, 0, 0), midnight.scheduledAtMillis)

        val italianCount = ScheduleParser.parse(
            "Invitare a 20 persone",
            now,
            vocabulary = itVocabulary,
        )
        assertEquals("Invitare a 20 persone", italianCount.cleanText)
        assertNull(italianCount.scheduledAtMillis)

        val italianPrice = ScheduleParser.parse(
            "Comprare biglietti a 18 euro",
            now,
            vocabulary = itVocabulary,
        )
        assertEquals("Comprare biglietti a 18 euro", italianPrice.cleanText)
        assertNull(italianPrice.scheduledAtMillis)

        val spanishPrice = ScheduleParser.parse(
            "Comprar 2 entradas a 20 euros",
            now,
            vocabulary = esVocabulary,
        )
        assertEquals("Comprar 2 entradas a 20 euros", spanishPrice.cleanText)
        assertNull(spanishPrice.scheduledAtMillis)
    }

    @Test
    fun `prefers full weekdays over short common words`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 10, 0)

        val sea = ScheduleParser.parse("Ir al mar el sábado", now, vocabulary = esVocabulary)
        assertEquals("Ir al mar", sea.cleanText)
        assertTrue(sea.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 12, 9, 0), sea.scheduledAtMillis)

        val shortOnly = ScheduleParser.parse("Ir al mar", now, vocabulary = esVocabulary)
        assertEquals("Ir al mar", shortOnly.cleanText)
        assertNull(shortOnly.scheduledAtMillis)

        val friday = ScheduleParser.parse("Dentista el vie a las 9", now, vocabulary = esVocabulary)
        assertEquals("Dentista", friday.cleanText)
        assertFalse(friday.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 11, 9, 0), friday.scheduledAtMillis)

        // A bare time does not make an ambiguous CLDR short form a weekday.
        val seaAtNight = ScheduleParser.parse("Ir al mar a las 20", now, vocabulary = esVocabulary)
        assertEquals("Ir al mar", seaAtNight.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 7, 20, 0), seaAtNight.scheduledAtMillis)

        // A date prefix does.
        val prefixed = ScheduleParser.parse("Llamar el mar a las 20", now, vocabulary = esVocabulary)
        assertEquals("Llamar", prefixed.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 8, 20, 0), prefixed.scheduledAtMillis)

        // A date prefix alone is not enough when the short form is also a
        // month name ("mar" = March), so the noun stays untouched.
        val calmSea = ScheduleParser.parse("El mar está tranquilo", now, vocabulary = esVocabulary)
        assertEquals("El mar está tranquilo", calmSea.cleanText)
        assertNull(calmSea.scheduledAtMillis)

        // An unambiguous short form still works all-day with a prefix.
        val fridayAllDay = ScheduleParser.parse("Dentista el vie", now, vocabulary = esVocabulary)
        assertEquals("Dentista", fridayAllDay.cleanText)
        assertTrue(fridayAllDay.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 11, 9, 0), fridayAllDay.scheduledAtMillis)

        // Manual aliases are safe with a bare time.
        val alias = ScheduleParser.parse("Call mom tue 6pm", now, vocabulary = enVocabulary)
        assertEquals("Call mom", alias.cleanText)
        assertEquals(calAt(2026, Calendar.DECEMBER, 8, 18, 0), alias.scheduledAtMillis)
    }

    @Test
    fun `strips the ambiguous morning phrase from clean text`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 10, 0)

        val meeting = ScheduleParser.parse(
            "Reunión mañana por la mañana",
            now,
            vocabulary = esVocabulary,
        )
        assertEquals("Reunión", meeting.cleanText)
        assertTrue(meeting.allDay)
        assertEquals(calAt(2026, Calendar.DECEMBER, 8, 9, 0), meeting.scheduledAtMillis)

        val noDate = ScheduleParser.parse("Reunión por la mañana", now, vocabulary = esVocabulary)
        assertEquals("Reunión por la mañana", noDate.cleanText)
        assertNull(noDate.scheduledAtMillis)
    }

    @Test
    fun `leaves unscheduled text untouched and avoids false bare numbers`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 9, 0)

        val plain = ScheduleParser.parse("Buy milk and eggs", now, vocabulary = enVocabulary)
        assertEquals("Buy milk and eggs", plain.cleanText)
        assertNull(plain.scheduledAtMillis)

        val weight = ScheduleParser.parse("Buy 2 kg apples", now, vocabulary = enVocabulary)
        assertNull(weight.scheduledAtMillis)

        val ordinal = ScheduleParser.parse("Buy 15th apples", now, vocabulary = enVocabulary)
        assertEquals("Buy 15th apples", ordinal.cleanText)
        assertNull(ordinal.scheduledAtMillis)
    }

    @Test
    fun `formats countdown and short badge in EN, IT and ES`() {
        val now = calAt(2026, Calendar.DECEMBER, 7, 13, 52)
        val at1400 = calAt(2026, Calendar.DECEMBER, 7, 14, 0)
        val tmrwAllDay = calAt(2026, Calendar.DECEMBER, 8, 9, 0)

        assertEquals("in 8m", ScheduleParser.formatCountdown(at1400, now, enLabels))
        assertEquals("tra 8m", ScheduleParser.formatCountdown(at1400, now, itLabels))
        assertEquals("en 8m", ScheduleParser.formatCountdown(at1400, now, esLabels))
        assertEquals("NOW", ScheduleParser.formatCountdown(now, now, enLabels))
        assertEquals("ORA", ScheduleParser.formatCountdown(now, now, itLabels))
        assertEquals("AHORA", ScheduleParser.formatCountdown(now, now, esLabels))
        assertEquals("hace 20m", ScheduleParser.formatCountdown(now - 20 * 60_000L, now, esLabels))

        assertEquals(
            "14:00",
            ScheduleParser.formatShortBadge(
                at1400,
                allDay = false,
                use24h = true,
                nowMillis = now,
                labels = enLabels,
                locale = Locale.US,
            ),
        )
        assertEquals(
            "Tmrw",
            ScheduleParser.formatShortBadge(
                tmrwAllDay,
                allDay = true,
                use24h = true,
                nowMillis = now,
                labels = enLabels,
                locale = Locale.US,
            ),
        )
        assertEquals(
            "Dom",
            ScheduleParser.formatShortBadge(
                tmrwAllDay,
                allDay = true,
                use24h = true,
                nowMillis = now,
                labels = itLabels,
                locale = Locale.ITALY,
            ),
        )
        assertEquals(
            "Mañ",
            ScheduleParser.formatShortBadge(
                tmrwAllDay,
                allDay = true,
                use24h = true,
                nowMillis = now,
                labels = esLabels,
                locale = Locale.forLanguageTag("es"),
            ),
        )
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

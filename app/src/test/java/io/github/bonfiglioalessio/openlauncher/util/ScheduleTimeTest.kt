package io.github.bonfiglioalessio.openlauncher.util

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class ScheduleTimeTest {

    private val originalTimeZone = TimeZone.getDefault()

    private val labels = ScheduleLabels(
        badgeToday = "Today",
        badgeTomorrow = "Tmrw",
        badgeYesterday = "Yest",
        now = "NOW",
        inFormat = "in %1\$s",
        agoFormat = "%1\$s ago",
        hoursFormat = "%1\$dh",
        minutesFormat = "%1\$dm",
        durationFormat = "%1\$s %2\$s",
    )

    @Before
    fun setUp() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalTimeZone)
    }

    @Test
    fun `countdown keeps now during the first fifteen minutes after the start`() {
        assertEquals("NOW", countdown(target = now, now = now))
        assertEquals("NOW", countdown(target = now + 30_000L, now = now))
        assertEquals("NOW", countdown(target = now - 14 * MINUTE, now = now))
        assertEquals("NOW", countdown(target = now - 15 * MINUTE, now = now))
        assertEquals("15m ago", countdown(target = now - 15 * MINUTE - 1_000L, now = now))
        assertEquals("16m ago", countdown(target = now - 16 * MINUTE, now = now))
    }

    @Test
    fun `countdown shows minutes under an hour`() {
        assertEquals("in 1m", countdown(target = now + 60_000L, now = now))
        assertEquals("in 59m", countdown(target = now + 59 * MINUTE + 59_000L, now = now))
        assertEquals("59m ago", countdown(target = now - 59 * MINUTE - 59_000L, now = now))
    }

    @Test
    fun `countdown keeps compact hours and minutes`() {
        assertEquals("in 1h", countdown(target = now + 60 * MINUTE, now = now))
        assertEquals("in 1h 59m", countdown(target = now + 119 * MINUTE, now = now))
        assertEquals("1h 59m ago", countdown(target = now - 119 * MINUTE, now = now))
        assertEquals("2h ago", countdown(target = now - 120 * MINUTE, now = now))
    }

    @Test
    fun `countdown keeps long ranges compact instead of spelling days`() {
        assertEquals("in 23h 59m", countdown(target = now + 23 * 60 * MINUTE + 59 * MINUTE, now = now))
        assertEquals("48h ago", countdown(target = now - 48 * 60 * MINUTE, now = now))
    }

    @Test
    fun `badge uses compact relative day labels`() {
        val todayAt = at(2026, Calendar.DECEMBER, 11, 9, 0)
        val fixedNow = at(2026, Calendar.DECEMBER, 11, 8, 0)

        assertEquals("09:00", badge(todayAt, fixedNow))
        assertEquals("Today", badge(todayAt, fixedNow, allDay = true))
        assertEquals(
            "Tmrw 09:00",
            badge(at(2026, Calendar.DECEMBER, 12, 9, 0), fixedNow),
        )
        assertEquals(
            "Yest 09:00",
            badge(at(2026, Calendar.DECEMBER, 10, 9, 0), fixedNow),
        )
        assertEquals(
            "Sun 09:00",
            badge(at(2026, Calendar.DECEMBER, 13, 9, 0), fixedNow),
        )
        assertEquals(
            "20 Dec 09:00",
            badge(at(2026, Calendar.DECEMBER, 20, 9, 0), fixedNow),
        )
        assertEquals(
            "5 Jan 27 09:00",
            badge(at(2027, Calendar.JANUARY, 5, 9, 0), fixedNow),
        )
    }

    @Test
    fun `badge uses twelve hour clock when requested`() {
        val fixedNow = at(2026, Calendar.DECEMBER, 11, 8, 0)
        assertEquals("9:00 AM", badge(at(2026, Calendar.DECEMBER, 11, 9, 0), fixedNow, use24h = false))
    }

    @Test
    fun `badge keeps tomorrow across a spring forward day`() {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Rome"))
        try {
            val now = atLocal(2026, Calendar.MARCH, 28, 8, 0)
            val tomorrowStart = ScheduleTime.startOfNextDayMillis(
                ScheduleTime.startOfDayMillis(now),
            )
            assertEquals(
                atLocal(2026, Calendar.MARCH, 29, 0, 0),
                tomorrowStart,
            )
            assertEquals(
                "Tmrw 09:00",
                badge(atLocal(2026, Calendar.MARCH, 29, 9, 0), now),
            )
        } finally {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        }
    }

    @Test
    fun `badge keeps tomorrow across a fall back day`() {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Rome"))
        try {
            val now = atLocal(2026, Calendar.OCTOBER, 24, 8, 0)
            val tomorrowStart = ScheduleTime.startOfNextDayMillis(
                ScheduleTime.startOfDayMillis(now),
            )
            assertEquals(atLocal(2026, Calendar.OCTOBER, 25, 0, 0), tomorrowStart)
            assertEquals(
                "Tmrw 09:00",
                badge(atLocal(2026, Calendar.OCTOBER, 25, 9, 0), now),
            )
        } finally {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        }
    }

    @Test
    fun `utcDateMillis and localDayStart round-trip without timezone day shift`() {
        val romeTz = TimeZone.getTimeZone("Europe/Rome")
        val nyTz = TimeZone.getTimeZone("America/New_York")

        val localRome = Calendar.getInstance(romeTz).apply {
            clear()
            set(2026, Calendar.DECEMBER, 15, 14, 30, 0)
        }.timeInMillis
        val utcRome = ScheduleTime.localDayStartToUtcDateMillis(localRome, romeTz)
        val backRome = ScheduleTime.utcDateMillisToLocalDayStart(utcRome, romeTz)
        val checkRome = Calendar.getInstance(romeTz).apply { timeInMillis = backRome }
        assertEquals(2026, checkRome.get(Calendar.YEAR))
        assertEquals(Calendar.DECEMBER, checkRome.get(Calendar.MONTH))
        assertEquals(15, checkRome.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, checkRome.get(Calendar.HOUR_OF_DAY))

        val backNy = ScheduleTime.utcDateMillisToLocalDayStart(utcRome, nyTz)
        val checkNy = Calendar.getInstance(nyTz).apply { timeInMillis = backNy }
        assertEquals(15, checkNy.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, checkNy.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun `all-day event end stays one full UTC day after the start in every timezone`() {
        for (zone in listOf("Europe/Rome", "America/New_York", "Asia/Tokyo")) {
            val tz = TimeZone.getTimeZone(zone)
            TimeZone.setDefault(tz)
            val localDay = Calendar.getInstance(tz).apply {
                clear()
                set(2026, Calendar.DECEMBER, 12)
            }.timeInMillis
            val start = ScheduleTime.localDayStartToUtcDateMillis(localDay, tz)
            val end = ScheduleTime.utcAllDayEndMillis(start)
            assertEquals(zone, 86_400_000L, end - start)
            val endUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = end }
            assertEquals(zone, 13, endUtc.get(Calendar.DAY_OF_MONTH))
            assertEquals(zone, 0, endUtc.get(Calendar.HOUR_OF_DAY))
        }
    }

    private fun countdown(target: Long, now: Long): String =
        ScheduleTime.formatCountdown(
            targetMillis = target,
            labels = labels,
            nowMillis = now,
            locale = Locale.ENGLISH,
        )

    private fun badge(
        timeMillis: Long,
        nowMillis: Long,
        allDay: Boolean = false,
        use24h: Boolean = true,
    ): String = ScheduleTime.formatShortBadge(
        timeMillis = timeMillis,
        allDay = allDay,
        use24h = use24h,
        labels = labels,
        nowMillis = nowMillis,
        locale = Locale.ENGLISH,
    )

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month, day, hour, minute, 0)
        }.timeInMillis

    private fun atLocal(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, month, day, hour, minute, 0)
        }.timeInMillis

    private companion object {
        const val MINUTE = 60_000L
        val now: Long = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2026, Calendar.DECEMBER, 11, 8, 0, 0)
        }.timeInMillis
    }
}

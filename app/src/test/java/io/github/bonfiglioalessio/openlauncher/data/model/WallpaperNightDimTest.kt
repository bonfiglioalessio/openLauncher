package io.github.bonfiglioalessio.openlauncher.data.model

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperNightDimTest {

    @Test
    fun `clamp helpers enforce valid bounds`() {
        assertEquals(MIN_WALLPAPER_DIM_PERCENT, clampWallpaperDimPercent(-10))
        assertEquals(35, clampWallpaperDimPercent(35))
        assertEquals(MAX_WALLPAPER_DIM_PERCENT, clampWallpaperDimPercent(95))

        assertEquals(MIN_WALLPAPER_NIGHT_DIM_PERCENT, clampWallpaperNightDimPercent(0))
        assertEquals(45, clampWallpaperNightDimPercent(45))
        assertEquals(MAX_WALLPAPER_DIM_PERCENT, clampWallpaperNightDimPercent(100))

        assertEquals(MIN_TIME_OF_DAY_MINUTES, clampTimeOfDayMinutes(-5))
        assertEquals(1260, clampTimeOfDayMinutes(1260))
        assertEquals(MAX_TIME_OF_DAY_MINUTES, clampTimeOfDayMinutes(2000))
    }

    @Test
    fun `overnight window includes evening and early morning and excludes end minute`() {
        val start = 21 * 60
        val end = 7 * 60

        assertFalse(isMinuteInNightWindow(20 * 60 + 59, start, end))
        assertTrue(isMinuteInNightWindow(21 * 60, start, end))
        assertTrue(isMinuteInNightWindow(23 * 60 + 59, start, end))
        assertTrue(isMinuteInNightWindow(0, start, end))
        assertTrue(isMinuteInNightWindow(6 * 60 + 59, start, end))
        assertFalse(isMinuteInNightWindow(7 * 60, start, end))
    }

    @Test
    fun `same day window checks inclusive start and exclusive end`() {
        val start = 1 * 60
        val end = 6 * 60

        assertFalse(isMinuteInNightWindow(0 * 60 + 59, start, end))
        assertTrue(isMinuteInNightWindow(1 * 60, start, end))
        assertTrue(isMinuteInNightWindow(5 * 60 + 59, start, end))
        assertFalse(isMinuteInNightWindow(6 * 60, start, end))
    }

    @Test
    fun `equal start and end represents empty window`() {
        val mark = 21 * 60
        assertFalse(isMinuteInNightWindow(0, mark, mark))
        assertFalse(isMinuteInNightWindow(mark, mark, mark))
        assertFalse(isMinuteInNightWindow(23 * 60 + 59, mark, mark))
    }

    @Test
    fun `effectiveWallpaperDimPercent applies max of base and night dim inside window only`() {
        val start = 21 * 60
        val end = 7 * 60

        // Disabled keeps base dim even at midnight.
        assertEquals(
            15,
            effectiveWallpaperDimPercent(
                baseDimPercent = 15,
                nightDimEnabled = false,
                nightDimPercent = 50,
                startMinutes = start,
                endMinutes = end,
                nowMinutes = 0,
            ),
        )

        // Inside window with night > base uses night dim.
        assertEquals(
            50,
            effectiveWallpaperDimPercent(
                baseDimPercent = 15,
                nightDimEnabled = true,
                nightDimPercent = 50,
                startMinutes = start,
                endMinutes = end,
                nowMinutes = 22 * 60,
            ),
        )

        // Inside window with base > night keeps base dim (never brightens).
        assertEquals(
            60,
            effectiveWallpaperDimPercent(
                baseDimPercent = 60,
                nightDimEnabled = true,
                nightDimPercent = 30,
                startMinutes = start,
                endMinutes = end,
                nowMinutes = 22 * 60,
            ),
        )

        // Outside window returns base dim.
        assertEquals(
            15,
            effectiveWallpaperDimPercent(
                baseDimPercent = 15,
                nightDimEnabled = true,
                nightDimPercent = 50,
                startMinutes = start,
                endMinutes = end,
                nowMinutes = 12 * 60,
            ),
        )
    }

    @Test
    fun `localMinutesOfDay respects provided time zone`() {
        val utc = TimeZone.getTimeZone("UTC")
        val plusTwo = TimeZone.getTimeZone("GMT+02:00")
        val instant = Calendar.getInstance(utc).apply {
            set(2026, Calendar.DECEMBER, 29, 20, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        assertEquals(20 * 60 + 30, localMinutesOfDay(instant, utc))
        assertEquals(22 * 60 + 30, localMinutesOfDay(instant, plusTwo))
    }

    @Test
    fun `formatTimeOfDayMinutes formats 24h and 12h clock styles`() {
        assertEquals("21:00", formatTimeOfDayMinutes(21 * 60, use24h = true, locale = Locale.ITALY))
        assertEquals("07:00", formatTimeOfDayMinutes(7 * 60, use24h = true, locale = Locale.ITALY))
        assertEquals("9:00 PM", formatTimeOfDayMinutes(21 * 60, use24h = false, locale = Locale.US))
        assertEquals("7:00 AM", formatTimeOfDayMinutes(7 * 60, use24h = false, locale = Locale.US))
    }
}

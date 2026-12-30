package io.github.bonfiglioalessio.openlauncher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class NextAlarmHelperTest {

    private fun timeOf(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            clear()
            set(year, month, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `resolveNextAlarmWithinWindow checks bounds around now and 24 hours`() {
        val now = timeOf(2026, Calendar.DECEMBER, 30, 23, 0)
        assertNull(resolveNextAlarmWithinWindow(null, now))
        assertNull(resolveNextAlarmWithinWindow(now - 60_000L, now))
        assertNull(resolveNextAlarmWithinWindow(now, now))

        val oneMsLater = now + 1L
        assertEquals(oneMsLater, resolveNextAlarmWithinWindow(oneMsLater, now))

        val overnight = timeOf(2026, Calendar.DECEMBER, 31, 7, 0)
        assertEquals(overnight, resolveNextAlarmWithinWindow(overnight, now))

        val exactBoundary = now + NEXT_ALARM_WINDOW_MS
        assertEquals(exactBoundary, resolveNextAlarmWithinWindow(exactBoundary, now))
        assertNull(resolveNextAlarmWithinWindow(exactBoundary + 1L, now))
    }

    @Test
    fun `formatNextAlarmTime respects 24h and 12h formats`() {
        val alarm = timeOf(2026, Calendar.DECEMBER, 31, 7, 30)
        assertEquals("07:30", formatNextAlarmTime(alarm, use24h = true, locale = Locale.US))
        assertEquals("7:30 AM", formatNextAlarmTime(alarm, use24h = false, locale = Locale.US))
    }
}

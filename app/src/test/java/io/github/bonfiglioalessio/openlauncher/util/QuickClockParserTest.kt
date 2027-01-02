package io.github.bonfiglioalessio.openlauncher.util

import android.content.Intent
import android.provider.AlarmClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QuickClockParserTest {

    @Test
    fun `parses timers with compact and spaced units and labels`() {
        assertEquals(QuickClockAction.Timer(300), QuickClockParser.parse("5m"))
        assertEquals(QuickClockAction.Timer(90), QuickClockParser.parse("90s"))
        assertEquals(QuickClockAction.Timer(5400), QuickClockParser.parse("1h30m"))
        assertEquals(QuickClockAction.Timer(5445), QuickClockParser.parse("1h 30m 45s"))
        assertEquals(QuickClockAction.Timer(3600), QuickClockParser.parse("1hr"))
        assertEquals(QuickClockAction.Timer(120), QuickClockParser.parse("2 mins"))
        assertEquals(QuickClockAction.Timer(15), QuickClockParser.parse("15 secs"))
        assertEquals(
            QuickClockAction.Timer(600, label = "pasta"),
            QuickClockParser.parse("  10m pasta  "),
        )
        assertEquals(
            QuickClockAction.Timer(300, label = "2 eggs"),
            QuickClockParser.parse("5m 2 eggs"),
        )
    }

    @Test
    fun `parses 24h and 12h alarms with optional labels`() {
        assertEquals(QuickClockAction.Alarm(7, 30), QuickClockParser.parse("7:30"))
        assertEquals(QuickClockAction.Alarm(7, 30), QuickClockParser.parse("07:30"))
        assertEquals(QuickClockAction.Alarm(14, 0), QuickClockParser.parse("14:00"))
        assertEquals(
            QuickClockAction.Alarm(7, 30, label = "palestra"),
            QuickClockParser.parse("7:30 palestra"),
        )
        assertEquals(QuickClockAction.Alarm(0, 15), QuickClockParser.parse("12:15am"))
        assertEquals(QuickClockAction.Alarm(12, 0), QuickClockParser.parse("12:00pm"))
        assertEquals(
            QuickClockAction.Alarm(20, 15, label = "gym"),
            QuickClockParser.parse("8:15 pm gym"),
        )
        assertEquals(QuickClockAction.Alarm(7, 0), QuickClockParser.parse("7am"))
        assertEquals(
            QuickClockAction.Alarm(21, 0, label = "coffee"),
            QuickClockParser.parse("9pm coffee"),
        )
    }

    @Test
    fun `rejects invalid durations times and normal search queries`() {
        val rejected = listOf(
            "",
            "   ",
            "0m",
            "0s",
            "25h",
            "100ms",
            "5g",
            "1password",
            "1h30",
            "5mfoo",
            "30s 1h",
            "5m 5m",
            "24:00",
            "12:60",
            "0:00am",
            "13:00pm",
            "13am",
            "42",
            "5+5",
            "camera",
        )
        for (input in rejected) {
            assertNull("Expected null for '$input'", QuickClockParser.parse(input))
        }
    }

    @Test
    fun `formats durations and alarm times cleanly`() {
        assertEquals("5m", QuickClockParser.formatDuration(300))
        assertEquals("1m 30s", QuickClockParser.formatDuration(90))
        assertEquals("1h 30m", QuickClockParser.formatDuration(5400))
        assertEquals("45s", QuickClockParser.formatDuration(45))

        assertEquals("07:30", QuickClockParser.formatAlarmTime(7, 30, is24Hour = true))
        assertEquals("7:30 AM", QuickClockParser.formatAlarmTime(7, 30, is24Hour = false))
        assertEquals("12:05 AM", QuickClockParser.formatAlarmTime(0, 5, is24Hour = false))
        assertEquals("12:30 PM", QuickClockParser.formatAlarmTime(12, 30, is24Hour = false))
        assertEquals("8:15 PM", QuickClockParser.formatAlarmTime(20, 15, is24Hour = false))
    }

    @Test
    fun `intent builders set AlarmClock extras with SKIP_UI true`() {
        val timer = buildSetTimerIntent(totalSeconds = 300, message = "pasta")
        assertEquals(AlarmClock.ACTION_SET_TIMER, timer.action)
        assertEquals(300, timer.getIntExtra(AlarmClock.EXTRA_LENGTH, -1))
        assertTrue(timer.getBooleanExtra(AlarmClock.EXTRA_SKIP_UI, false))
        assertEquals("pasta", timer.getStringExtra(AlarmClock.EXTRA_MESSAGE))
        assertTrue(timer.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)

        val alarm = buildSetAlarmIntent(hour = 7, minute = 30, message = "palestra")
        assertEquals(AlarmClock.ACTION_SET_ALARM, alarm.action)
        assertEquals(7, alarm.getIntExtra(AlarmClock.EXTRA_HOUR, -1))
        assertEquals(30, alarm.getIntExtra(AlarmClock.EXTRA_MINUTES, -1))
        assertTrue(alarm.getBooleanExtra(AlarmClock.EXTRA_SKIP_UI, false))
        assertEquals("palestra", alarm.getStringExtra(AlarmClock.EXTRA_MESSAGE))
        assertTrue(alarm.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    }

    @Test
    fun `intent builders target the preferred clock package while keeping extras`() {
        val timer = buildSetTimerIntent(
            totalSeconds = 300,
            message = "pasta",
            preferredPackage = "com.google.android.deskclock",
        )
        assertEquals(AlarmClock.ACTION_SET_TIMER, timer.action)
        assertEquals("com.google.android.deskclock", timer.`package`)
        assertEquals(300, timer.getIntExtra(AlarmClock.EXTRA_LENGTH, -1))
        assertEquals("pasta", timer.getStringExtra(AlarmClock.EXTRA_MESSAGE))
        assertTrue(timer.getBooleanExtra(AlarmClock.EXTRA_SKIP_UI, false))

        val alarm = buildSetAlarmIntent(
            hour = 8,
            minute = 15,
            message = "work",
            preferredPackage = "org.fossify.clock",
        )
        assertEquals(AlarmClock.ACTION_SET_ALARM, alarm.action)
        assertEquals("org.fossify.clock", alarm.`package`)
        assertEquals(8, alarm.getIntExtra(AlarmClock.EXTRA_HOUR, -1))
        assertEquals(15, alarm.getIntExtra(AlarmClock.EXTRA_MINUTES, -1))
        assertEquals("work", alarm.getStringExtra(AlarmClock.EXTRA_MESSAGE))
        assertTrue(alarm.getBooleanExtra(AlarmClock.EXTRA_SKIP_UI, false))

        assertNull(buildSetTimerIntent(totalSeconds = 60).`package`)
        assertNull(buildSetAlarmIntent(hour = 8, minute = 15).`package`)
    }

    @Test
    fun `parses localized timer and alarm keywords and units`() {
        val italian = QuickClockVocabulary.fromCsv(
            timerKeywordsCsv = "timer,conto alla rovescia",
            alarmKeywordsCsv = "sveglia,alarm",
            hoursCsv = "h,hr,hrs,ora,ore",
            minutesCsv = "m,min,mins,minuto,minuti",
            secondsCsv = "s,sec,secs,secondo,secondi",
        )

        assertEquals(QuickClockAction.Timer(300), QuickClockParser.parse("timer 5", italian))
        assertEquals(QuickClockAction.Timer(300), QuickClockParser.parse("timer 5m", italian))
        assertEquals(QuickClockAction.Timer(300), QuickClockParser.parse("timer 5 minuti", italian))
        assertEquals(
            QuickClockAction.Timer(600, label = "pasta"),
            QuickClockParser.parse("timer 10 pasta", italian),
        )
        assertEquals(
            QuickClockAction.Timer(5400, label = "forno"),
            QuickClockParser.parse("timer 1 ora 30 minuti forno", italian),
        )
        assertEquals(QuickClockAction.Timer(300), QuickClockParser.parse("5 minuti", italian))
        assertEquals(QuickClockAction.Timer(180), QuickClockParser.parse("conto alla rovescia 3", italian))

        assertEquals(QuickClockAction.Alarm(7, 30), QuickClockParser.parse("sveglia 7:30", italian))
        assertEquals(QuickClockAction.Alarm(7, 30), QuickClockParser.parse("sveglia 7.30", italian))
        assertEquals(
            QuickClockAction.Alarm(7, 30, label = "palestra"),
            QuickClockParser.parse("sveglia 7.30 palestra", italian),
        )
        assertEquals(QuickClockAction.Alarm(7, 0), QuickClockParser.parse("sveglia 7", italian))
        assertEquals(
            QuickClockAction.Alarm(14, 0, label = "riunione"),
            QuickClockParser.parse("sveglia 14 riunione", italian),
        )
        assertEquals(QuickClockAction.Alarm(20, 0), QuickClockParser.parse("alarm 8pm", italian))

        val rejected = listOf(
            "timer",
            "sveglia",
            "timer 0",
            "timer 2000",
            "timer 5mfoo",
            "sveglia 25",
            "7.30",
            "7",
        )
        for (input in rejected) {
            assertNull("Expected null for '$input'", QuickClockParser.parse(input, italian))
        }
    }
}

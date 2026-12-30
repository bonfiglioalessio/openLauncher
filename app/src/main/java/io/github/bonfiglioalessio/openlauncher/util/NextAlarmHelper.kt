package io.github.bonfiglioalessio.openlauncher.util

import android.app.AlarmManager
import android.content.Context
import java.util.Locale

const val NEXT_ALARM_WINDOW_MS: Long = 24L * 60L * 60L * 1000L

/**
 * Reads the next scheduled alarm clock trigger time from [AlarmManager] without extra permissions.
 */
fun readNextAlarmTriggerTimeMs(context: Context): Long? {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
    return runCatching { alarmManager.nextAlarmClock?.triggerTime?.takeIf { it > 0L } }.getOrNull()
}

/**
 * Returns [triggerTimeMs] when it falls strictly after [nowMillis] and within [windowMs], else null.
 */
fun resolveNextAlarmWithinWindow(
    triggerTimeMs: Long?,
    nowMillis: Long,
    windowMs: Long = NEXT_ALARM_WINDOW_MS,
): Long? = triggerTimeMs?.takeIf { it > nowMillis && (it - nowMillis) <= windowMs }

fun formatNextAlarmTime(
    triggerTimeMs: Long,
    use24h: Boolean,
    locale: Locale = Locale.getDefault(),
): String = ScheduleTime.formatTimeOnly(triggerTimeMs, use24h = use24h, locale = locale)

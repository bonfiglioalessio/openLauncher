package io.github.bonfiglioalessio.openlauncher.data.model

import io.github.bonfiglioalessio.openlauncher.util.ScheduleTime
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

const val MIN_WALLPAPER_DIM_PERCENT = 0
const val MAX_WALLPAPER_DIM_PERCENT = 70
const val MIN_WALLPAPER_NIGHT_DIM_PERCENT = 5
const val DEFAULT_WALLPAPER_NIGHT_DIM_PERCENT = 40

const val MIN_TIME_OF_DAY_MINUTES = 0
const val MAX_TIME_OF_DAY_MINUTES = 23 * 60 + 59
const val DEFAULT_WALLPAPER_NIGHT_DIM_START_MINUTES = 21 * 60
const val DEFAULT_WALLPAPER_NIGHT_DIM_END_MINUTES = 7 * 60

fun clampWallpaperDimPercent(percent: Int): Int =
    percent.coerceIn(MIN_WALLPAPER_DIM_PERCENT, MAX_WALLPAPER_DIM_PERCENT)

fun clampWallpaperNightDimPercent(percent: Int): Int =
    percent.coerceIn(MIN_WALLPAPER_NIGHT_DIM_PERCENT, MAX_WALLPAPER_DIM_PERCENT)

fun clampTimeOfDayMinutes(minutes: Int): Int =
    minutes.coerceIn(MIN_TIME_OF_DAY_MINUTES, MAX_TIME_OF_DAY_MINUTES)

fun localMinutesOfDay(
    timeMillis: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
): Int {
    val cal = Calendar.getInstance(timeZone).apply { timeInMillis = timeMillis }
    return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}

/**
 * Returns true when [nowMinutes] falls inside the `[startMinutes, endMinutes)` window.
 * Overnight windows (e.g. 21:00 to 07:00) have `start > end`. Equal start and end means empty.
 */
fun isMinuteInNightWindow(
    nowMinutes: Int,
    startMinutes: Int,
    endMinutes: Int,
): Boolean {
    val now = clampTimeOfDayMinutes(nowMinutes)
    val start = clampTimeOfDayMinutes(startMinutes)
    val end = clampTimeOfDayMinutes(endMinutes)
    return when {
        start == end -> false
        start > end -> now >= start || now < end
        else -> now >= start && now < end
    }
}

/**
 * Computes the active wallpaper dim percentage. Night dim never reduces the base dim set by the user.
 */
fun effectiveWallpaperDimPercent(
    baseDimPercent: Int,
    nightDimEnabled: Boolean,
    nightDimPercent: Int,
    startMinutes: Int,
    endMinutes: Int,
    nowMinutes: Int,
): Int {
    val base = clampWallpaperDimPercent(baseDimPercent)
    if (!nightDimEnabled) return base
    return if (isMinuteInNightWindow(nowMinutes, startMinutes, endMinutes)) {
        maxOf(base, clampWallpaperNightDimPercent(nightDimPercent))
    } else {
        base
    }
}

fun formatTimeOfDayMinutes(
    minutesOfDay: Int,
    use24h: Boolean,
    locale: Locale = Locale.getDefault(),
): String {
    val clamped = clampTimeOfDayMinutes(minutesOfDay)
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, clamped / 60)
        set(Calendar.MINUTE, clamped % 60)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return ScheduleTime.formatTimeOnly(cal.timeInMillis, use24h = use24h, locale = locale)
}

package io.github.bonfiglioalessio.openlauncher.util

import android.icu.text.RelativeDateTimeFormatter
import android.icu.text.RelativeDateTimeFormatter.AbsoluteUnit
import android.icu.text.RelativeDateTimeFormatter.Direction
import android.icu.text.RelativeDateTimeFormatter.RelativeUnit
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

/**
 * Date and time helpers shared by the timeline, the glance widget and the
 * editor. Scheduling itself is explicit: the user picks a date and a time, so
 * there is no text parsing here.
 */
object ScheduleTime {

    fun startOfDayMillis(timeMillis: Long): Long = startOfDayCal(timeMillis).timeInMillis

    fun utcDateMillisToLocalDayStart(
        utcDateMillis: Long,
        localTimeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcDateMillis
        }
        return Calendar.getInstance(localTimeZone).apply {
            clear()
            set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0,
            )
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun localDayStartToUtcDateMillis(
        localMillis: Long,
        localTimeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
        val localCal = Calendar.getInstance(localTimeZone).apply {
            timeInMillis = localMillis
        }
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0,
            )
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun isSameDay(aMillis: Long, bMillis: Long): Boolean {
        val ca = Calendar.getInstance().apply { timeInMillis = aMillis }
        val cb = Calendar.getInstance().apply { timeInMillis = bMillis }
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
            ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
    }

    fun formatTimeOnly(
        timeMillis: Long,
        use24h: Boolean,
        locale: Locale = Locale.getDefault(),
    ): String {
        val pattern = if (use24h) "HH:mm" else "h:mm a"
        return SimpleDateFormat(pattern, locale).format(Date(timeMillis))
    }

    fun formatShortBadge(
        timeMillis: Long,
        allDay: Boolean,
        use24h: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
        locale: Locale = Locale.getDefault(),
    ): String {
        val todayStart = startOfDayMillis(nowMillis)
        val targetStart = startOfDayMillis(timeMillis)
        val dayDiff = ((targetStart - todayStart) / 86_400_000L).toInt()
        val timePart = formatTimeOnly(timeMillis, use24h, locale)

        val nowCal = Calendar.getInstance().apply { this.timeInMillis = nowMillis }
        val targetCal = Calendar.getInstance().apply { this.timeInMillis = timeMillis }
        val sameYear = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR)
        val dayLabel = when {
            dayDiff == 0 -> relativeDay(Direction.THIS, locale)
            dayDiff == 1 -> relativeDay(Direction.NEXT, locale)
            dayDiff == -1 -> relativeDay(Direction.LAST, locale)
            dayDiff in 2..6 -> SimpleDateFormat("EEE", locale).format(Date(timeMillis))
            sameYear -> SimpleDateFormat("d MMM", locale).format(Date(timeMillis))
            else -> SimpleDateFormat("d MMM yy", locale).format(Date(timeMillis))
        }

        return when {
            allDay -> dayLabel
            dayDiff == 0 -> timePart
            else -> "$dayLabel $timePart"
        }
    }

    fun formatCountdown(
        targetMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        locale: Locale = Locale.getDefault(),
    ): String {
        val formatter = RelativeDateTimeFormatter.getInstance(locale)
        val diffSeconds = (targetMillis - nowMillis) / 1_000L
        if (abs(diffSeconds) < 60) {
            return formatter.format(Direction.PLAIN, AbsoluteUnit.NOW)
        }
        val direction = if (diffSeconds < 0) Direction.LAST else Direction.NEXT
        val seconds = abs(diffSeconds)
        return when {
            seconds < 3_600 -> formatter.format(
                (seconds / 60).toDouble(),
                direction,
                RelativeUnit.MINUTES,
            )
            seconds < 86_400 -> formatter.format(
                (seconds / 3_600).toDouble(),
                direction,
                RelativeUnit.HOURS,
            )
            else -> formatter.format(
                (seconds / 86_400).toDouble(),
                direction,
                RelativeUnit.DAYS,
            )
        }
    }

    private fun relativeDay(direction: Direction, locale: Locale): String =
        RelativeDateTimeFormatter.getInstance(locale)
            .format(direction, AbsoluteUnit.DAY)
            .replaceFirstChar { it.titlecase(locale) }

    private fun startOfDayCal(timeMillis: Long): Calendar = Calendar.getInstance().apply {
        this.timeInMillis = timeMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
}

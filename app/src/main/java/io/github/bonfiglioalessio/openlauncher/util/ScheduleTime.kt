package io.github.bonfiglioalessio.openlauncher.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Date and time helpers shared by the timeline, the glance widget and the
 * editor. Scheduling itself is explicit: the user picks a date and a time, so
 * there is no text parsing here.
 */
object ScheduleTime {

    private const val MINUTE_MS = 60_000L
    private const val DAY_MS = 86_400_000L

    fun startOfDayMillis(timeMillis: Long): Long = startOfDayCal(timeMillis).timeInMillis

    /**
     * Start of the next local day. Calendar arithmetic keeps the day boundary
     * right across DST changes, unlike adding 86_400_000 ms to the day start.
     */
    fun startOfNextDayMillis(timeMillis: Long): Long = Calendar.getInstance().apply {
        this.timeInMillis = timeMillis
        add(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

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

    /**
     * End of an all-day event that starts at [utcDateMillis] (UTC midnight, as
     * Calendar expects for all-day events). UTC days are always 24 hours, so
     * the local-calendar math of [startOfNextDayMillis] must not be used here:
     * in UTC+1 it would end the event after 23 hours, in UTC-5 after 5.
     */
    fun utcAllDayEndMillis(utcDateMillis: Long): Long = utcDateMillis + DAY_MS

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
        labels: ScheduleLabels,
        nowMillis: Long = System.currentTimeMillis(),
        locale: Locale = Locale.getDefault(),
    ): String {
        val todayStart = startOfDayMillis(nowMillis)
        val targetStart = startOfDayMillis(timeMillis)
        val dayDiff = daysBetweenDayStarts(todayStart, targetStart)
        val timePart = formatTimeOnly(timeMillis, use24h, locale)

        val nowCal = Calendar.getInstance().apply { this.timeInMillis = nowMillis }
        val targetCal = Calendar.getInstance().apply { this.timeInMillis = timeMillis }
        val sameYear = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR)
        val dayLabel = when {
            dayDiff == 0 -> if (allDay) labels.badgeToday else ""
            dayDiff == 1 -> labels.badgeTomorrow
            dayDiff == -1 -> labels.badgeYesterday
            dayDiff in 2..6 -> SimpleDateFormat("EEE", locale).format(Date(timeMillis))
            sameYear -> SimpleDateFormat("d MMM", locale).format(Date(timeMillis))
            else -> SimpleDateFormat("d MMM yy", locale).format(Date(timeMillis))
        }

        return when {
            allDay -> dayLabel.ifEmpty { labels.badgeToday }
            dayLabel.isEmpty() -> timePart
            else -> "$dayLabel $timePart"
        }
    }

    fun formatCountdown(
        targetMillis: Long,
        labels: ScheduleLabels,
        nowMillis: Long = System.currentTimeMillis(),
        locale: Locale = Locale.getDefault(),
    ): String {
        val diffMillis = targetMillis - nowMillis
        val absMinutes = Math.abs(diffMillis) / MINUTE_MS
        return when {
            diffMillis >= 0 && diffMillis < MINUTE_MS -> labels.now
            diffMillis < 0 && diffMillis >= -15 * MINUTE_MS -> labels.now
            absMinutes < 60 ->
                String.format(
                    locale,
                    if (diffMillis < 0) labels.agoFormat else labels.inFormat,
                    String.format(locale, labels.minutesFormat, absMinutes),
                )
            diffMillis < 0 ->
                String.format(locale, labels.agoFormat, compactDuration(absMinutes.toInt(), labels, locale))
            else ->
                String.format(locale, labels.inFormat, compactDuration(absMinutes.toInt(), labels, locale))
        }
    }

    private fun compactDuration(
        totalMinutes: Int,
        labels: ScheduleLabels,
        locale: Locale,
    ): String {
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        val hoursText = String.format(locale, labels.hoursFormat, hours)
        if (minutes == 0) return hoursText
        val minutesText = String.format(locale, labels.minutesFormat, minutes)
        return String.format(locale, labels.durationFormat, hoursText, minutesText)
    }

    /**
     * Whole days between two local day starts. Both dates are compared as UTC
     * dates, so a 23 or 25 hour DST day still counts as one day.
     */
    private fun daysBetweenDayStarts(fromMillis: Long, toMillis: Long): Int {
        val from = Calendar.getInstance().apply { timeInMillis = fromMillis }
        val to = Calendar.getInstance().apply { timeInMillis = toMillis }
        return ((utcDateOf(to) - utcDateOf(from)) / 86_400_000L).toInt()
    }

    private fun utcDateOf(local: Calendar): Long =
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                local.get(Calendar.YEAR),
                local.get(Calendar.MONTH),
                local.get(Calendar.DAY_OF_MONTH),
            )
        }.timeInMillis

    private fun startOfDayCal(timeMillis: Long): Calendar = Calendar.getInstance().apply {
        this.timeInMillis = timeMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
}

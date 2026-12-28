package io.github.bonfiglioalessio.openlauncher.util

import java.util.Locale

sealed interface QuickClockAction {
    val label: String?

    data class Timer(
        val totalSeconds: Int,
        override val label: String? = null,
    ) : QuickClockAction

    data class Alarm(
        val hour: Int,
        val minute: Int,
        override val label: String? = null,
    ) : QuickClockAction
}

/**
 * Language-neutral parser for quick timers and alarms typed in Search.
 *
 * Supported formats:
 * - Timers: descending unit segments (`h`/`hr`/`hrs`, `m`/`min`/`mins`, `s`/`sec`/`secs`),
 *   optionally separated by spaces and followed by a label (e.g. `5m`, `90s`, `1h30m`, `10m pasta`).
 * - Alarms: explicit `H:MM` (24h or 12h with `am`/`pm`) or compact `Ham`/`Hpm`,
 *   optionally followed by a label (e.g. `7:30`, `14:00`, `7:30 palestra`, `8:15 pm gym`, `7am`).
 */
object QuickClockParser {
    private const val MAX_LENGTH = 120
    private const val MAX_TIMER_SECONDS = 86_400

    private val COLON_ALARM_REGEX = Regex(
        pattern = "^(\\d{1,2}):(\\d{2})(?:\\s*(am|pm))?(?:\\s+(.+))?$",
        option = RegexOption.IGNORE_CASE,
    )
    private val COMPACT_ALARM_REGEX = Regex(
        pattern = "^(\\d{1,2})\\s*(am|pm)(?:\\s+(.+))?$",
        option = RegexOption.IGNORE_CASE,
    )

    fun parse(input: String): QuickClockAction? {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_LENGTH) return null
        parseAlarm(trimmed)?.let { return it }
        return parseTimer(trimmed)
    }

    fun formatDuration(totalSeconds: Int): String {
        val clamped = totalSeconds.coerceAtLeast(0)
        val hours = clamped / 3600
        val minutes = (clamped % 3600) / 60
        val seconds = clamped % 60
        return buildList {
            if (hours > 0) add("${hours}h")
            if (minutes > 0) add("${minutes}m")
            if (seconds > 0 || isEmpty()) add("${seconds}s")
        }.joinToString(" ")
    }

    fun formatAlarmTime(hour: Int, minute: Int, is24Hour: Boolean): String {
        return if (is24Hour) {
            String.format(Locale.US, "%02d:%02d", hour, minute)
        } else {
            val suffix = if (hour < 12) "AM" else "PM"
            val hour12 = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            String.format(Locale.US, "%d:%02d %s", hour12, minute, suffix)
        }
    }

    private fun parseAlarm(text: String): QuickClockAction.Alarm? {
        COLON_ALARM_REGEX.matchEntire(text)?.let { match ->
            val rawHour = match.groupValues[1].toIntOrNull() ?: return null
            val minute = match.groupValues[2].toIntOrNull() ?: return null
            if (minute !in 0..59) return null
            val meridiem = match.groupValues[3].lowercase(Locale.ROOT)
            val hour = convertHour(rawHour, meridiem) ?: return null
            val label = match.groupValues[4].trim().takeIf { it.isNotEmpty() }
            return QuickClockAction.Alarm(hour = hour, minute = minute, label = label)
        }

        COMPACT_ALARM_REGEX.matchEntire(text)?.let { match ->
            val rawHour = match.groupValues[1].toIntOrNull() ?: return null
            val meridiem = match.groupValues[2].lowercase(Locale.ROOT)
            val hour = convertHour(rawHour, meridiem) ?: return null
            val label = match.groupValues[3].trim().takeIf { it.isNotEmpty() }
            return QuickClockAction.Alarm(hour = hour, minute = 0, label = label)
        }

        return null
    }

    private fun convertHour(rawHour: Int, meridiem: String): Int? = when (meridiem) {
        "" -> rawHour.takeIf { it in 0..23 }
        "am" -> when (rawHour) {
            12 -> 0
            in 1..11 -> rawHour
            else -> null
        }
        "pm" -> when (rawHour) {
            12 -> 12
            in 1..11 -> rawHour + 12
            else -> null
        }
        else -> null
    }

    private fun parseTimer(text: String): QuickClockAction.Timer? {
        var pos = 0
        var lastUnitOrder = -1
        var totalSeconds = 0L
        var sawSegment = false
        var label: String? = null

        while (pos < text.length) {
            val numStart = pos
            while (pos < text.length && text[pos].isDigit()) pos++
            if (pos == numStart) return null
            val value = text.substring(numStart, pos).toLongOrNull() ?: return null

            while (pos < text.length && text[pos].isWhitespace()) pos++
            val unitStart = pos
            while (pos < text.length && text[pos].isLetter()) pos++
            if (pos == unitStart) return null
            val unit = text.substring(unitStart, pos).lowercase(Locale.ROOT)

            val (unitOrder, multiplier) = when (unit) {
                "h", "hr", "hrs" -> 0 to 3600L
                "m", "min", "mins" -> 1 to 60L
                "s", "sec", "secs" -> 2 to 1L
                else -> return null
            }
            if (unitOrder <= lastUnitOrder) return null
            lastUnitOrder = unitOrder
            sawSegment = true

            if (value > MAX_TIMER_SECONDS / multiplier) return null
            totalSeconds += value * multiplier
            if (totalSeconds > MAX_TIMER_SECONDS) return null

            if (pos == text.length) break

            if (text[pos].isWhitespace()) {
                val spaceStart = pos
                while (pos < text.length && text[pos].isWhitespace()) pos++
                if (pos == text.length) break
                if (!text[pos].isDigit()) {
                    label = text.substring(pos).trim().takeIf { it.isNotEmpty() }
                    pos = text.length
                    break
                }
                // Next token starts with a digit; only continue parsing segments if it matches a unit segment.
                if (!looksLikeTimerSegment(text, pos)) {
                    label = text.substring(spaceStart).trim().takeIf { it.isNotEmpty() }
                    pos = text.length
                    break
                }
            } else if (!text[pos].isDigit()) {
                return null
            }
        }

        if (!sawSegment || totalSeconds !in 1..MAX_TIMER_SECONDS) return null
        return QuickClockAction.Timer(totalSeconds = totalSeconds.toInt(), label = label)
    }

    private fun looksLikeTimerSegment(text: String, start: Int): Boolean {
        var i = start
        while (i < text.length && text[i].isDigit()) i++
        if (i == start || i >= text.length) return false
        while (i < text.length && text[i].isWhitespace()) i++
        if (i >= text.length || !text[i].isLetter()) return false
        val unitStart = i
        while (i < text.length && text[i].isLetter()) i++
        val unit = text.substring(unitStart, i).lowercase(Locale.ROOT)
        return unit in TIMER_UNITS && (i == text.length || text[i].isWhitespace() || text[i].isDigit())
    }

    private val TIMER_UNITS = setOf("h", "hr", "hrs", "m", "min", "mins", "s", "sec", "secs")
}

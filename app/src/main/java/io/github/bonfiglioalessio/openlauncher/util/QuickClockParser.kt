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
 * Localized keywords and duration units loaded from string resources so [QuickClockParser]
 * stays language-neutral with zero hardcoded word lists.
 */
data class QuickClockVocabulary(
    val timerKeywords: List<String>,
    val alarmKeywords: List<String>,
    val hourUnits: Set<String>,
    val minuteUnits: Set<String>,
    val secondUnits: Set<String>,
) {
    internal val allUnits: Set<String> = hourUnits + minuteUnits + secondUnits
    internal val sortedTimerKeywords: List<String> = timerKeywords.sortedByDescending { it.length }
    internal val sortedAlarmKeywords: List<String> = alarmKeywords.sortedByDescending { it.length }

    companion object {
        val DEFAULT = QuickClockVocabulary(
            timerKeywords = listOf("timer"),
            alarmKeywords = listOf("alarm"),
            hourUnits = setOf("h", "hr", "hrs"),
            minuteUnits = setOf("m", "min", "mins"),
            secondUnits = setOf("s", "sec", "secs"),
        )

        fun fromCsv(
            timerKeywordsCsv: String,
            alarmKeywordsCsv: String,
            hoursCsv: String,
            minutesCsv: String,
            secondsCsv: String,
        ): QuickClockVocabulary {
            fun parseList(csv: String): List<String> =
                csv.split(',').map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }.distinct()
            return QuickClockVocabulary(
                timerKeywords = parseList(timerKeywordsCsv),
                alarmKeywords = parseList(alarmKeywordsCsv),
                hourUnits = parseList(hoursCsv).toSet(),
                minuteUnits = parseList(minutesCsv).toSet(),
                secondUnits = parseList(secondsCsv).toSet(),
            )
        }
    }
}

/**
 * Language-neutral parser for quick timers and alarms typed in Search.
 *
 * Supported formats:
 * - Timers: descending unit segments using [QuickClockVocabulary], optionally separated by spaces
 *   and followed by a label (e.g. `5m`, `90s`, `1h30m`, `2 mins`, `10m pasta`). With a leading
 *   timer keyword (e.g. `timer 5`, `timer 10 pasta`), a bare integer defaults to minutes.
 * - Alarms: explicit `H:MM` (24h or 12h with `am`/`pm`) or compact `Ham`/`Hpm`, optionally followed
 *   by a label (e.g. `7:30`, `14:00`, `7:30 palestra`, `8:15 pm gym`, `7am`). With a leading alarm
 *   keyword (e.g. `sveglia 7.30`, `sveglia 7`, `alarm 8pm`), `.` separator and bare hours are also
 *   accepted.
 */
object QuickClockParser {
    private const val MAX_LENGTH = 120
    private const val MAX_TIMER_SECONDS = 86_400
    private const val MAX_TIMER_MINUTES = MAX_TIMER_SECONDS / 60

    private val COLON_ALARM_REGEX = Regex(
        pattern = "^(\\d{1,2}):(\\d{2})(?:\\s*(am|pm))?(?:\\s+(.+))?$",
        option = RegexOption.IGNORE_CASE,
    )
    private val COLON_OR_DOT_ALARM_REGEX = Regex(
        pattern = "^(\\d{1,2})[:.](\\d{2})(?:\\s*(am|pm))?(?:\\s+(.+))?$",
        option = RegexOption.IGNORE_CASE,
    )
    private val COMPACT_ALARM_REGEX = Regex(
        pattern = "^(\\d{1,2})\\s*(am|pm)(?:\\s+(.+))?$",
        option = RegexOption.IGNORE_CASE,
    )
    private val BARE_HOUR_ALARM_REGEX = Regex(
        pattern = "^(\\d{1,2})(?:\\s+(.+))?$",
        option = RegexOption.IGNORE_CASE,
    )
    private val BARE_MINUTES_TIMER_REGEX = Regex(
        pattern = "^(\\d+)(?:\\s+(.+))?$",
    )

    fun parse(
        input: String,
        vocabulary: QuickClockVocabulary = QuickClockVocabulary.DEFAULT,
    ): QuickClockAction? {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_LENGTH) return null

        stripLeadingKeyword(trimmed, vocabulary.sortedTimerKeywords)?.let { rest ->
            if (rest.isEmpty()) return null
            parseTimer(rest, vocabulary)?.let { return it }
            return parseBareMinutesTimer(rest)
        }

        stripLeadingKeyword(trimmed, vocabulary.sortedAlarmKeywords)?.let { rest ->
            if (rest.isEmpty()) return null
            return parseAlarm(rest, allowDotSeparator = true, allowBareHour = true)
        }

        parseAlarm(trimmed, allowDotSeparator = false, allowBareHour = false)?.let { return it }
        return parseTimer(trimmed, vocabulary)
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

    private fun stripLeadingKeyword(text: String, sortedKeywords: List<String>): String? {
        val lowered = text.lowercase(Locale.ROOT)
        for (keyword in sortedKeywords) {
            if (lowered.startsWith(keyword) &&
                text.length > keyword.length &&
                text[keyword.length].isWhitespace()
            ) {
                return text.substring(keyword.length).trim()
            }
        }
        return null
    }

    private fun parseBareMinutesTimer(text: String): QuickClockAction.Timer? {
        val match = BARE_MINUTES_TIMER_REGEX.matchEntire(text) ?: return null
        val minutes = match.groupValues[1].toLongOrNull() ?: return null
        if (minutes !in 1..MAX_TIMER_MINUTES) return null
        val label = match.groupValues[2].trim().takeIf { it.isNotEmpty() }
        return QuickClockAction.Timer(totalSeconds = (minutes * 60).toInt(), label = label)
    }

    private fun parseAlarm(
        text: String,
        allowDotSeparator: Boolean,
        allowBareHour: Boolean,
    ): QuickClockAction.Alarm? {
        val sepRegex = if (allowDotSeparator) COLON_OR_DOT_ALARM_REGEX else COLON_ALARM_REGEX
        sepRegex.matchEntire(text)?.let { match ->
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

        if (allowBareHour) {
            BARE_HOUR_ALARM_REGEX.matchEntire(text)?.let { match ->
                val rawHour = match.groupValues[1].toIntOrNull() ?: return null
                val hour = rawHour.takeIf { it in 0..23 } ?: return null
                val label = match.groupValues[2].trim().takeIf { it.isNotEmpty() }
                return QuickClockAction.Alarm(hour = hour, minute = 0, label = label)
            }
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

    private fun parseTimer(
        text: String,
        vocabulary: QuickClockVocabulary,
    ): QuickClockAction.Timer? {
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
                in vocabulary.hourUnits -> 0 to 3600L
                in vocabulary.minuteUnits -> 1 to 60L
                in vocabulary.secondUnits -> 2 to 1L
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
                if (!looksLikeTimerSegment(text, pos, vocabulary)) {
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

    private fun looksLikeTimerSegment(
        text: String,
        start: Int,
        vocabulary: QuickClockVocabulary,
    ): Boolean {
        var i = start
        while (i < text.length && text[i].isDigit()) i++
        if (i == start || i >= text.length) return false
        while (i < text.length && text[i].isWhitespace()) i++
        if (i >= text.length || !text[i].isLetter()) return false
        val unitStart = i
        while (i < text.length && text[i].isLetter()) i++
        val unit = text.substring(unitStart, i).lowercase(Locale.ROOT)
        return unit in vocabulary.allUnits && (i == text.length || text[i].isWhitespace() || text[i].isDigit())
    }
}

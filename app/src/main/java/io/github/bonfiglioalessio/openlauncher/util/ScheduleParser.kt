package io.github.bonfiglioalessio.openlauncher.util

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import io.github.bonfiglioalessio.openlauncher.R
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.Month
import java.time.format.TextStyle
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

data class ParsedSchedule(
    val cleanText: String,
    val scheduledAtMillis: Long?,
    val allDay: Boolean = false,
)

data class ScheduleLabels(
    val today: String,
    val tomorrow: String,
    val yesterday: String,
    val now: String,
    val agoFormat: String,
    val inFormat: String,
) {
    fun ago(value: String): String = String.format(agoFormat, value)
    fun inTime(value: String): String = String.format(inFormat, value)
}

data class ScheduleVocabulary(
    val relativePrefixes: List<String> = emptyList(),
    val hourUnits: List<String> = emptyList(),
    val minuteUnits: List<String> = emptyList(),
    val unitConnectors: List<String> = emptyList(),
    val periodAm: List<String> = emptyList(),
    val periodAfternoon: List<String> = emptyList(),
    val periodPm: List<String> = emptyList(),
    val periodPrefixes: List<String> = emptyList(),
    val dayAfterTomorrow: List<String> = emptyList(),
    val dayTomorrow: List<String> = emptyList(),
    val dayToday: List<String> = emptyList(),
    val datePrefixes: List<String> = emptyList(),
    val dateConnectors: List<String> = emptyList(),
    val weekNext: List<String> = emptyList(),
    val weekThis: List<String> = emptyList(),
    val timePrefixes: List<String> = emptyList(),
    val specialTimePrefixes: List<String> = emptyList(),
    val amMarkers: List<String> = emptyList(),
    val pmMarkers: List<String> = emptyList(),
    val noonWords: List<String> = emptyList(),
    val midnightWords: List<String> = emptyList(),
    val ordinalSuffixes: List<String> = emptyList(),
    val weekdayAliases: List<String> = emptyList(),
    val monthAliases: List<String> = emptyList(),
    val locale: Locale = Locale.getDefault(),
    val locales: List<Locale> = listOf(locale, Locale.ENGLISH).distinct(),
) {
    companion object {
        fun fromResources(context: Context): ScheduleVocabulary {
            val active = read(context.resources)
            val activeLanguage = active.locale.language
            // English and every translated language stay understood, so mixed
            // input keeps working after switching the app language. English
            // comes first because it is the documented fallback.
            val fallbackTags = AppLocale.availableTags(context)
                .filter { Locale.forLanguageTag(it).language != activeLanguage }
                .sortedBy {
                    if (Locale.forLanguageTag(it).language == Locale.ENGLISH.language) 0 else 1
                }
            return fallbackTags.fold(active) { vocabulary, tag ->
                vocabulary.withFallback(read(resourcesFor(context, Locale.forLanguageTag(tag))))
            }
        }

        private fun read(resources: Resources): ScheduleVocabulary {
            fun array(id: Int): List<String> = resources.getStringArray(id).toList()
            return ScheduleVocabulary(
                relativePrefixes = array(R.array.schedule_relative_prefixes),
                hourUnits = array(R.array.schedule_hour_units),
                minuteUnits = array(R.array.schedule_minute_units),
                unitConnectors = array(R.array.schedule_unit_connectors),
                periodAm = array(R.array.schedule_period_am),
                periodAfternoon = array(R.array.schedule_period_afternoon),
                periodPm = array(R.array.schedule_period_pm),
                periodPrefixes = array(R.array.schedule_period_prefixes),
                dayAfterTomorrow = array(R.array.schedule_day_after_tomorrow),
                dayTomorrow = array(R.array.schedule_day_tomorrow),
                dayToday = array(R.array.schedule_day_today),
                datePrefixes = array(R.array.schedule_date_prefixes),
                dateConnectors = array(R.array.schedule_date_connectors),
                weekNext = array(R.array.schedule_week_next),
                weekThis = array(R.array.schedule_week_this),
                timePrefixes = array(R.array.schedule_time_prefixes),
                specialTimePrefixes = array(R.array.schedule_special_time_prefixes),
                amMarkers = array(R.array.schedule_am_markers),
                pmMarkers = array(R.array.schedule_pm_markers),
                noonWords = array(R.array.schedule_noon_words),
                midnightWords = array(R.array.schedule_midnight_words),
                ordinalSuffixes = array(R.array.schedule_ordinal_suffixes),
                weekdayAliases = array(R.array.schedule_weekday_aliases),
                monthAliases = array(R.array.schedule_month_aliases),
                locale = resources.configuration.locales[0],
            )
        }

        private fun resourcesFor(context: Context, locale: Locale): Resources {
            val configuration = Configuration(context.resources.configuration).apply {
                setLocale(locale)
            }
            return context.createConfigurationContext(configuration).resources
        }
    }
}

/**
 * Merges [fallback] after this vocabulary. The active language keeps priority
 * because its entries come first, and every shipped language stays usable in
 * mixed input.
 */
fun ScheduleVocabulary.withFallback(fallback: ScheduleVocabulary): ScheduleVocabulary = copy(
    relativePrefixes = relativePrefixes + fallback.relativePrefixes,
    hourUnits = hourUnits + fallback.hourUnits,
    minuteUnits = minuteUnits + fallback.minuteUnits,
    unitConnectors = unitConnectors + fallback.unitConnectors,
    periodAm = periodAm + fallback.periodAm,
    periodAfternoon = periodAfternoon + fallback.periodAfternoon,
    periodPm = periodPm + fallback.periodPm,
    periodPrefixes = periodPrefixes + fallback.periodPrefixes,
    dayAfterTomorrow = dayAfterTomorrow + fallback.dayAfterTomorrow,
    dayTomorrow = dayTomorrow + fallback.dayTomorrow,
    dayToday = dayToday + fallback.dayToday,
    datePrefixes = datePrefixes + fallback.datePrefixes,
    dateConnectors = dateConnectors + fallback.dateConnectors,
    weekNext = weekNext + fallback.weekNext,
    weekThis = weekThis + fallback.weekThis,
    timePrefixes = timePrefixes + fallback.timePrefixes,
    specialTimePrefixes = specialTimePrefixes + fallback.specialTimePrefixes,
    amMarkers = amMarkers + fallback.amMarkers,
    pmMarkers = pmMarkers + fallback.pmMarkers,
    noonWords = noonWords + fallback.noonWords,
    midnightWords = midnightWords + fallback.midnightWords,
    ordinalSuffixes = ordinalSuffixes + fallback.ordinalSuffixes,
    weekdayAliases = weekdayAliases + fallback.weekdayAliases,
    monthAliases = monthAliases + fallback.monthAliases,
    locales = (locales + fallback.locales).distinct(),
)

/** Strips accents and case: "Miércoles" and "miercoles" compare equal. */
private fun fold(value: String): String {
    val decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
    val out = StringBuilder(decomposed.length)
    for (ch in decomposed) {
        if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) out.append(ch)
    }
    return out.toString()
}

private fun foldKey(value: String): String =
    fold(value).trim().removeSuffix(".").lowercase(Locale.ROOT)

private fun DayOfWeek.toCalendarDay(): Int = when (this) {
    DayOfWeek.MONDAY -> Calendar.MONDAY
    DayOfWeek.TUESDAY -> Calendar.TUESDAY
    DayOfWeek.WEDNESDAY -> Calendar.WEDNESDAY
    DayOfWeek.THURSDAY -> Calendar.THURSDAY
    DayOfWeek.FRIDAY -> Calendar.FRIDAY
    DayOfWeek.SATURDAY -> Calendar.SATURDAY
    DayOfWeek.SUNDAY -> Calendar.SUNDAY
}

/** Regex alternation with longer entries first. */
private fun alternation(values: Collection<String>): String {
    val keys = values.asSequence()
        .map(::foldKey)
        .filter { it.isNotEmpty() }
        .distinct()
        .sortedByDescending { it.length }
        .toList()
    if (keys.isEmpty()) return "(?!)"
    return keys.joinToString("|") { Regex.escape(it) }
}

/**
 * Parses an "alias:value" resource entry and drops malformed ones.
 * [valueRange] keeps constants valid for the target map.
 */
private fun parseAlias(raw: String, valueRange: IntRange): Pair<String, Int>? {
    val separator = raw.lastIndexOf(':')
    if (separator <= 0) return null
    val key = foldKey(raw.substring(0, separator))
    val value = raw.substring(separator + 1).trim().toIntOrNull() ?: return null
    if (key.isEmpty() || value !in valueRange) return null
    return key to value
}

object ScheduleParser {

    // Compiling a language's regexes is cheap, but the parser runs on every
    // search keystroke, so they are cached per vocabulary.
    private val compiledCache = ConcurrentHashMap<ScheduleVocabulary, CompiledPatterns>()

    private fun patternsFor(vocabulary: ScheduleVocabulary): CompiledPatterns =
        compiledCache.computeIfAbsent(vocabulary) { CompiledPatterns(it) }

    private class CompiledPatterns(vocabulary: ScheduleVocabulary) {
        private val monthAlt: String
        private val weekdayFullAlt: String
        private val weekdayShortAlt: String
        private val datePrefix: String
        private val dateConnector: String
        private val nextThisAlt: String
        private val timePrefix: String
        private val optionalTimePrefix: String
        private val markerAlt: String
        private val unitAlt: String
        private val periodWordAlt: String

        val months: Map<String, Int>
        val weekdayFull: Map<String, Int>
        val weekdayShort: Map<String, Int>
        // Short forms that are also month names ("mar" = Tuesday and March)
        // need a time on top of a date prefix to count as a weekday.
        val ambiguousShortWeekdayKeys: Set<String>
        // Manual aliases such as "tues" are safe with a bare time. A CLDR
        // three-letter form such as Spanish "mar" is not: it needs a prefix.
        val weekdayAliasKeys: Set<String> =
            vocabulary.weekdayAliases.mapNotNull { parseAlias(it, 1..7)?.first }.toSet()
        val weekNext: Set<String> = vocabulary.weekNext.map(::foldKey).toSet()
        val amMarkers: Set<String> = vocabulary.amMarkers.map(::foldKey).toSet()
        val pmMarkers: Set<String> = vocabulary.pmMarkers.map(::foldKey).toSet()
        val noonWords: Set<String> = vocabulary.noonWords.map(::foldKey).toSet()
        val midnightWords: Set<String> = vocabulary.midnightWords.map(::foldKey).toSet()

        val relativeRe: Regex
        val periodPmRe: Regex
        val periodAfternoonRe: Regex
        val periodAmRe: Regex
        val periodPrefixedRe: Regex
        val ambiguousPeriodMaskRe: Regex
        val dayAfterTomorrowRe: Regex
        val tomorrowRe: Regex
        val todayRe: Regex
        val weekdayFullRe: Regex
        val weekdayShortRe: Regex
        val monthDayRe: Regex
        val dayMonthRe: Regex
        val slashDateRe: Regex
        val time12hRe: Regex
        val timeColonRe: Regex
        val timeSpecialRe: Regex
        val timeBareRe: Regex

        init {
            val parseLocales = vocabulary.locales.distinct()
            months = buildMap {
                for (locale in parseLocales) {
                    for (month in Month.entries) {
                        val value = month.value - 1
                        put(foldKey(month.getDisplayName(TextStyle.FULL, locale)), value)
                        put(foldKey(month.getDisplayName(TextStyle.SHORT, locale)), value)
                        put(foldKey(month.getDisplayName(TextStyle.FULL_STANDALONE, locale)), value)
                        put(foldKey(month.getDisplayName(TextStyle.SHORT_STANDALONE, locale)), value)
                    }
                }
                // Manual aliases override CLDR short forms.
                for (alias in vocabulary.monthAliases) {
                    parseAlias(alias, 1..12)?.let { (key, month) -> put(key, month - 1) }
                }
            }
            weekdayFull = buildMap {
                for (locale in parseLocales) {
                    for (day in DayOfWeek.entries) {
                        val value = day.toCalendarDay()
                        put(foldKey(day.getDisplayName(TextStyle.FULL, locale)), value)
                        put(foldKey(day.getDisplayName(TextStyle.FULL_STANDALONE, locale)), value)
                    }
                }
            }
            weekdayShort = buildMap {
                for (locale in parseLocales) {
                    for (day in DayOfWeek.entries) {
                        val value = day.toCalendarDay()
                        put(foldKey(day.getDisplayName(TextStyle.SHORT, locale)), value)
                        put(foldKey(day.getDisplayName(TextStyle.SHORT_STANDALONE, locale)), value)
                    }
                }
                // Manual aliases override CLDR short forms.
                for (alias in vocabulary.weekdayAliases) {
                    parseAlias(alias, 1..7)?.let { (key, day) -> put(key, day) }
                }
            }
            ambiguousShortWeekdayKeys = weekdayShort.keys intersect months.keys

            monthAlt = alternation(months.keys)
            weekdayFullAlt = alternation(weekdayFull.keys)
            weekdayShortAlt = alternation(weekdayShort.keys)
            datePrefix = "(?:(?:${alternation(vocabulary.datePrefixes)})\\s+)?"
            dateConnector = "(?:\\s+${alternation(vocabulary.dateConnectors)})?"
            nextThisAlt = alternation(vocabulary.weekNext + vocabulary.weekThis)
            timePrefix = "(?:\\b(?:${alternation(vocabulary.timePrefixes)})\\s+|@\\s*)"
            optionalTimePrefix = "(?:$timePrefix)?"
            val optionalSpecialTimePrefix = "(?:(?:\\b(?:" +
                "${alternation(vocabulary.timePrefixes + vocabulary.specialTimePrefixes)})" +
                "\\s+|@\\s*))?"
            markerAlt = alternation(vocabulary.amMarkers + vocabulary.pmMarkers)
            unitAlt = alternation(vocabulary.hourUnits + vocabulary.minuteUnits)
            periodWordAlt = alternation(
                vocabulary.periodAm + vocabulary.periodAfternoon + vocabulary.periodPm,
            )

            val allPeriods = vocabulary.periodAm + vocabulary.periodAfternoon + vocabulary.periodPm
            val dayWordKeys = (vocabulary.dayAfterTomorrow + vocabulary.dayTomorrow + vocabulary.dayToday)
                .map(::foldKey)
                .toSet()
            val ambiguousPeriods = allPeriods.filter { foldKey(it) in dayWordKeys }
            val ambiguousAlt = alternation(ambiguousPeriods)

            relativeRe = Regex(
                "\\b(?:${alternation(vocabulary.relativePrefixes)})\\s+" +
                    "(?:(\\d{1,2})\\s*(?:${alternation(vocabulary.hourUnits)})\\b" +
                    "(?:\\s*(?:${alternation(vocabulary.unitConnectors)})?\\s*)?)?" +
                    "(?:(\\d{1,3})\\s*(?:${alternation(vocabulary.minuteUnits)})\\b)?",
                RegexOption.IGNORE_CASE,
            )
            periodPmRe = Regex("\\b(?:${alternation(vocabulary.periodPm)})\\b", RegexOption.IGNORE_CASE)
            periodAfternoonRe = Regex(
                "\\b(?:${alternation(vocabulary.periodAfternoon)})\\b",
                RegexOption.IGNORE_CASE,
            )
            periodAmRe = Regex("\\b(?:${alternation(vocabulary.periodAm)})\\b", RegexOption.IGNORE_CASE)
            periodPrefixedRe = Regex(
                "\\b(?:${alternation(vocabulary.periodPrefixes)})\\s+(?:$periodWordAlt)\\b",
                RegexOption.IGNORE_CASE,
            )
            ambiguousPeriodMaskRe = Regex(
                "\\b(?:${alternation(vocabulary.periodPrefixes)})\\s+(?:$ambiguousAlt)\\b",
                RegexOption.IGNORE_CASE,
            )

            dayAfterTomorrowRe = Regex(
                "\\b${datePrefix}(${alternation(vocabulary.dayAfterTomorrow)})\\b",
                RegexOption.IGNORE_CASE,
            )
            tomorrowRe = Regex(
                "\\b${datePrefix}(${alternation(vocabulary.dayTomorrow)})\\b",
                RegexOption.IGNORE_CASE,
            )
            todayRe = Regex(
                "\\b${datePrefix}(${alternation(vocabulary.dayToday)})\\b",
                RegexOption.IGNORE_CASE,
            )
            fun weekdayPattern(alternatives: String): Regex = Regex(
                "(?<![\\p{L}\\p{N}])" +
                    "(?:(?<prefix>${alternation(vocabulary.datePrefixes)})\\s+)?" +
                    "(?:(?<modifier>$nextThisAlt)\\s+)?" +
                    "(?<weekday>$alternatives)" +
                    "(?:\\s+(?<suffix>$nextThisAlt))?(?![\\p{L}\\p{N}])",
                RegexOption.IGNORE_CASE,
            )
            weekdayFullRe = weekdayPattern(weekdayFullAlt)
            weekdayShortRe = weekdayPattern(weekdayShortAlt)
            val ordinal = alternation(vocabulary.ordinalSuffixes)
            val ordinalSuffix = if (ordinal == "(?!)") "" else "(?:$ordinal)?"

            monthDayRe = Regex(
                "\\b${datePrefix}($monthAlt)\\s+(\\d{1,2})$ordinalSuffix(?![\\p{L}\\p{N}])",
                RegexOption.IGNORE_CASE,
            )
            dayMonthRe = Regex(
                "\\b${datePrefix}(\\d{1,2})$ordinalSuffix(?![\\p{L}\\p{N}])$dateConnector\\s+($monthAlt)(?![\\p{L}\\p{N}])",
                RegexOption.IGNORE_CASE,
            )
            slashDateRe = Regex(
                "\\b${datePrefix}(\\d{1,2})/(\\d{1,2})\\b",
                RegexOption.IGNORE_CASE,
            )

            time12hRe = Regex(
                "$optionalTimePrefix(\\d{1,2})(?:[:.](\\d{2}))?\\s*($markerAlt)(?![\\p{L}])",
                RegexOption.IGNORE_CASE,
            )
            timeColonRe = Regex(
                "$optionalTimePrefix([01]?\\d|2[0-3]):([0-5]\\d)\\b",
                RegexOption.IGNORE_CASE,
            )
            timeSpecialRe = Regex(
                "$optionalSpecialTimePrefix(${alternation(vocabulary.noonWords + vocabulary.midnightWords)})\\b",
                RegexOption.IGNORE_CASE,
            )
            timeBareRe = Regex(
                "$timePrefix(\\d{1,2})(?![0-9])" +
                    "(?!\\s*(?:[:.]\\d|%|/|rs\\b|inr\\b|usd\\b|km\\b|m\\b|kg\\b|g\\b|gb\\b|mb\\b|" +
                    "$unitAlt\\b|day\\b|week\\b|month\\b|year\\b|x\\d))",
                RegexOption.IGNORE_CASE,
            )
        }

        fun hasExplicitTime(text: String): Boolean =
            time12hRe.containsMatchIn(text) ||
                timeColonRe.containsMatchIn(text) ||
                timeSpecialRe.containsMatchIn(text) ||
                timeBareRe.containsMatchIn(text)
    }

    fun parse(
        raw: String,
        nowMillis: Long = System.currentTimeMillis(),
        allowRollToTomorrow: Boolean = true,
        vocabulary: ScheduleVocabulary,
    ): ParsedSchedule {
        val text = raw.trim()
        if (text.isEmpty()) return ParsedSchedule("", null, false)

        val p = patternsFor(vocabulary)
        // Matching runs on accent-free text ("miercoles" == "miércoles").
        // Folding preserves length on precomposed text, so the matched ranges
        // can trim the original string.
        val folded = fold(text)
        val scanText = if (folded.length == text.length) folded else text

        val spans = mutableListOf<IntRange>()

        // 1. Relative time ("in 30m", "tra 1 ora", "in 1h 15m")
        for (m in p.relativeRe.findAll(scanText)) {
            val hStr = m.groupValues[1]
            val mStr = m.groupValues[2]
            if (hStr.isNotEmpty() || mStr.isNotEmpty()) {
                val totalMins = (hStr.toIntOrNull() ?: 0) * 60 + (mStr.toIntOrNull() ?: 0)
                if (totalMins in 1..(7 * 1440)) {
                    val cal = Calendar.getInstance().apply {
                        timeInMillis = nowMillis + totalMins * 60_000L
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val cleaned = stripSpans(text, listOf(m.range))
                    return ParsedSchedule(cleaned, cal.timeInMillis, false)
                }
            }
        }

        // 2. Period hint
        val periodHint = when {
            p.periodPmRe.containsMatchIn(scanText) -> "pm"
            p.periodAfternoonRe.containsMatchIn(scanText) -> "afternoon"
            p.periodAmRe.containsMatchIn(scanText) -> "am"
            else -> null
        }

        // In languages where "mañana"/"morgen" mean both tomorrow and morning,
        // a prepositional phrase ("por la mañana") must not count as the next
        // day. Only that ambiguous case is masked.
        val maskedPeriodSpans = mutableListOf<IntRange>()
        val dateText = p.ambiguousPeriodMaskRe.replace(scanText) { match ->
            maskedPeriodSpans.add(match.range)
            " ".repeat(match.value.length)
        }

        // 3. Explicit date
        var explicitDateCal: Calendar? = null
        var explicitToday = false

        p.dayAfterTomorrowRe.find(dateText)?.let { m ->
            explicitDateCal = startOfDayCal(nowMillis).apply { add(Calendar.DAY_OF_YEAR, 2) }
            spans.add(m.range)
        }

        if (explicitDateCal == null) {
            p.tomorrowRe.find(dateText)?.let { m ->
                explicitDateCal = startOfDayCal(nowMillis).apply { add(Calendar.DAY_OF_YEAR, 1) }
                spans.add(m.range)
            }
        }

        if (explicitDateCal == null) {
            p.todayRe.find(dateText)?.let { m ->
                explicitDateCal = startOfDayCal(nowMillis)
                explicitToday = true
                spans.add(m.range)
            }
        }

        if (explicitDateCal == null) {
            val mMd = p.monthDayRe.find(dateText)
            val mDm = p.dayMonthRe.find(dateText)
            val mSlash = p.slashDateRe.find(dateText)
            if (mMd != null) {
                val month = p.months[foldKey(mMd.groupValues[1])]
                val day = mMd.groupValues[2].toIntOrNull()
                if (month != null && day != null) {
                    safeFutureDate(nowMillis, month, day)?.let {
                        explicitDateCal = it
                        spans.add(mMd.range)
                    }
                }
            } else if (mDm != null) {
                val day = mDm.groupValues[1].toIntOrNull()
                val month = p.months[foldKey(mDm.groupValues[2])]
                if (month != null && day != null) {
                    safeFutureDate(nowMillis, month, day)?.let {
                        explicitDateCal = it
                        spans.add(mDm.range)
                    }
                }
            } else if (mSlash != null) {
                val day = mSlash.groupValues[1].toIntOrNull()
                val monthNum = mSlash.groupValues[2].toIntOrNull()
                if (day != null && monthNum != null && monthNum in 1..12) {
                    safeFutureDate(nowMillis, monthNum - 1, day)?.let {
                        explicitDateCal = it
                        spans.add(mSlash.range)
                    }
                }
            }
        }

        if (explicitDateCal == null) {
            val fullMatch = p.weekdayFullRe.find(dateText)
            // A short name such as Spanish "mar" is also a common word. When a
            // full weekday name exists it wins. A CLDR short form needs a date
            // prefix or modifier. Only a manual alias such as "tues" may rely
            // on a bare explicit time, because it is not a common word.
            val shortMatch = if (fullMatch != null) null else p.weekdayShortRe.find(dateText)
            val match = fullMatch ?: shortMatch
            val weekdayKey = foldKey(match?.groups?.get("weekday")?.value.orEmpty())
            val hasPrefix = match?.groups?.get("prefix") != null
            val hasModifier = match?.groups?.get("modifier") != null ||
                match?.groups?.get("suffix") != null
            val hasTime = p.hasExplicitTime(dateText)
            val isAlias = weekdayKey in p.weekdayAliasKeys
            val isAmbiguous = weekdayKey in p.ambiguousShortWeekdayKeys
            val shortAccepted = when {
                fullMatch != null -> true
                // "mar" is both Tuesday and March, so it needs a time and a
                // weekday cue. "El mar está tranquilo" must stay a sentence.
                isAmbiguous -> hasTime && (hasPrefix || hasModifier || isAlias)
                else -> hasModifier || hasPrefix || (isAlias && hasTime)
            }
            if (match != null && shortAccepted) {
                val modPrefix = foldKey(match.groups["modifier"]?.value.orEmpty())
                val modSuffix = foldKey(match.groups["suffix"]?.value.orEmpty())
                val isNext = modPrefix in p.weekNext || modSuffix in p.weekNext
                val targetDow = p.weekdayFull[weekdayKey] ?: p.weekdayShort[weekdayKey]
                if (targetDow != null) {
                    val base = startOfDayCal(nowMillis)
                    val curDow = base.get(Calendar.DAY_OF_WEEK)
                    var diff = (targetDow - curDow + 7) % 7
                    if (isNext) {
                        diff = if (diff == 0) 7 else if (diff <= 3) diff + 7 else diff
                    }
                    base.add(Calendar.DAY_OF_YEAR, diff)
                    explicitDateCal = base
                    spans.add(match.range)
                }
            }
        }

        // 4. Explicit time
        var hour: Int? = null
        var minute = 0

        // A. 12-hour with am/pm ("by 10am", "6:30 pm")
        p.time12hRe.find(dateText)?.let { m ->
            val h = m.groupValues[1].toIntOrNull()
            val mi = if (m.groupValues[2].isNotEmpty()) m.groupValues[2].toIntOrNull() else 0
            val ap = foldKey(m.groupValues[3])
            if (h != null && mi != null && h in 1..12 && mi in 0..59) {
                val isAm = ap in p.amMarkers
                hour = if (isAm) (if (h == 12) 0 else h) else (if (h == 12) 12 else h + 12)
                minute = mi
                spans.add(m.range)
            }
        }

        // B. Colon time without am/pm ("14:30", "alle 09:15")
        if (hour == null) {
            p.timeColonRe.find(dateText)?.let { m ->
                val rawH = m.groupValues[1]
                val h = rawH.toIntOrNull()
                val mi = m.groupValues[2].toIntOrNull()
                if (h != null && mi != null && h in 0..23 && mi in 0..59) {
                    hour = if (h >= 13 || h == 0 || rawH.startsWith("0")) {
                        h
                    } else {
                        inferAmPmHour(h, mi, periodHint, explicitDateCal, nowMillis)
                    }
                    minute = mi
                    spans.add(m.range)
                }
            }
        }

        // C. Special words ("noon", "mezzogiorno", "midnight")
        if (hour == null) {
            p.timeSpecialRe.find(dateText)?.let { m ->
                val word = foldKey(m.groupValues[1])
                hour = if (word in p.midnightWords) 0 else 12
                minute = 0
                spans.add(m.range)
            }
        }

        // D. Preposition + bare hour ("by 10", "at 6", "alle 9", "alle 21")
        if (hour == null) {
            p.timeBareRe.find(dateText)?.let { m ->
                val h = m.groupValues[1].toIntOrNull()
                if (h != null && h in 13..23) {
                    hour = h
                    minute = 0
                    spans.add(m.range)
                } else if (h != null && h == 0) {
                    hour = 0
                    minute = 0
                    spans.add(m.range)
                } else if (h != null && h in 1..12) {
                    hour = inferAmPmHour(h, 0, periodHint, explicitDateCal, nowMillis)
                    minute = 0
                    spans.add(m.range)
                }
                Unit
            }
        }

        if (hour == null && explicitDateCal == null) {
            return ParsedSchedule(text, null, false)
        }

        if (hour != null) {
            p.periodPrefixedRe.findAll(scanText).forEach { spans.add(it.range) }
        }

        val resolvedExplicitDate = explicitDateCal
        if (hour == null && resolvedExplicitDate != null) {
            spans.addAll(maskedPeriodSpans)
            val allDayCal = (resolvedExplicitDate.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return ParsedSchedule(stripSpans(text, spans), allDayCal.timeInMillis, true)
        }

        val target = ((explicitDateCal ?: startOfDayCal(nowMillis)).clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour!!)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (allowRollToTomorrow && explicitDateCal == null && !explicitToday && target.timeInMillis <= nowMillis - 60_000L) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }

        return ParsedSchedule(stripSpans(text, spans), target.timeInMillis, false)
    }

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

    fun formatTimeOnly(timeMillis: Long, use24h: Boolean, locale: Locale = Locale.getDefault()): String {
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
        val dayDiff = ((targetStart - todayStart) / 86_400_000L).toInt()
        val timePart = formatTimeOnly(timeMillis, use24h, locale)

        val nowCal = Calendar.getInstance().apply { this.timeInMillis = nowMillis }
        val targetCal = Calendar.getInstance().apply { this.timeInMillis = timeMillis }
        val sameYear = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR)
        val todayStr = labels.today
        val dayLabel = when {
            dayDiff == 0 -> if (allDay) todayStr else ""
            dayDiff == 1 -> labels.tomorrow
            dayDiff == -1 -> labels.yesterday
            dayDiff in 2..6 -> SimpleDateFormat("EEE", locale).format(Date(timeMillis))
            sameYear -> SimpleDateFormat("d MMM", locale).format(Date(timeMillis))
            else -> SimpleDateFormat("d MMM yy", locale).format(Date(timeMillis))
        }

        return when {
            allDay -> dayLabel.ifEmpty { todayStr }
            dayLabel.isEmpty() -> timePart
            else -> "$dayLabel $timePart"
        }
    }

    fun formatCountdown(
        targetMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        labels: ScheduleLabels,
    ): String {
        val diffMin = ((targetMillis - nowMillis) / 60_000L).toInt()
        return when {
            diffMin in -15..0 -> labels.now
            diffMin < -15 -> {
                val ago = -diffMin
                val dur = if (ago >= 60) "${ago / 60}h ${ago % 60}m" else "${ago}m"
                labels.ago(dur)
            }
            diffMin < 60 -> labels.inTime("${diffMin}m")
            else -> {
                val h = diffMin / 60
                val m = diffMin % 60
                val dur = if (m > 0) "${h}h ${m}m" else "${h}h"
                labels.inTime(dur)
            }
        }
    }

    private fun startOfDayCal(timeMillis: Long): Calendar = Calendar.getInstance().apply {
        this.timeInMillis = timeMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private fun inferAmPmHour(
        h: Int,
        mi: Int,
        periodHint: String?,
        explicitDateCal: Calendar?,
        nowMillis: Long,
    ): Int {
        if (periodHint == "am") return if (h == 12) 0 else h
        if (periodHint == "pm") return if (h == 12) 12 else h + 12
        if (periodHint == "afternoon") return if (h == 12) 12 else if (h <= 6) h + 12 else h

        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val isToday = explicitDateCal == null || isSameDay(explicitDateCal.timeInMillis, nowMillis)
        val amH = if (h == 12) 0 else h
        val pmH = if (h == 12) 12 else h + 12

        if (isToday) {
            val amCal = startOfDayCal(nowMillis).apply {
                set(Calendar.HOUR_OF_DAY, amH)
                set(Calendar.MINUTE, mi)
            }
            val pmCal = startOfDayCal(nowMillis).apply {
                set(Calendar.HOUR_OF_DAY, pmH)
                set(Calendar.MINUTE, mi)
            }
            if (h in 1..6) {
                return if (nowCal.get(Calendar.HOUR_OF_DAY) < 6 && amCal.timeInMillis > nowMillis) amH else pmH
            }
            if (amCal.timeInMillis > nowMillis) return amH
            if (pmCal.timeInMillis > nowMillis) return pmH
            return amH
        }
        return if (h in 1..6) pmH else h
    }

    private fun safeFutureDate(nowMillis: Long, month: Int, day: Int): Calendar? {
        val todayStart = startOfDayCal(nowMillis)
        val baseYear = todayStart.get(Calendar.YEAR)
        for (year in baseYear..(baseYear + 1)) {
            val cal = Calendar.getInstance().apply {
                isLenient = false
                clear()
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, day)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val valid = runCatching {
                cal.timeInMillis
                true
            }.getOrDefault(false)
            if (valid && cal.timeInMillis >= todayStart.timeInMillis) {
                return cal
            }
        }
        return null
    }

    private fun stripSpans(text: String, rawSpans: List<IntRange>): String {
        if (rawSpans.isEmpty()) return text
        val sorted = rawSpans.sortedBy { it.first }
        val merged = mutableListOf<IntRange>()
        for (r in sorted) {
            if (merged.isNotEmpty() && r.first <= merged.last().last + 1) {
                val prev = merged.removeAt(merged.lastIndex)
                merged.add(prev.first..maxOf(prev.last, r.last))
            } else {
                merged.add(r)
            }
        }
        val sb = StringBuilder()
        var cur = 0
        for (r in merged) {
            if (r.first > cur) sb.append(text.substring(cur, r.first))
            sb.append(' ')
            cur = (r.last + 1).coerceAtMost(text.length)
        }
        if (cur < text.length) sb.append(text.substring(cur))

        var cleaned = sb.toString()
            .replace(Regex("""\s+"""), " ")
            .trim(' ', ',', '.', '-', '@')
        cleaned = cleaned
            .replace(Regex("""\s+(?:at|by|on|for|before|around|alle|verso|entro|per|il)$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""^(?:at|by|on|for|before|around|alle|verso|entro|per|il)\s+""", RegexOption.IGNORE_CASE), "")
            .trim(' ', ',', '.', '-', '@')

        if (cleaned.length < 2) return text
        if (cleaned[0].isLowerCase()) {
            cleaned = cleaned[0].uppercaseChar() + cleaned.substring(1)
        }
        return cleaned
    }
}

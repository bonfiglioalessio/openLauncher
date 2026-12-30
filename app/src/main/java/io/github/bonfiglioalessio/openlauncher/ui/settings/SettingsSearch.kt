package io.github.bonfiglioalessio.openlauncher.ui.settings

import io.github.bonfiglioalessio.openlauncher.data.model.normalizeAppLabel
import io.github.bonfiglioalessio.openlauncher.data.model.scoreAppSearchMatch

/** The texts a [setting] is found by. [path] tells where it is, like "Home › Favorites". */
internal data class SettingSearchEntry(
    val setting: Setting,
    val title: String,
    val description: String,
    val keywords: List<String>,
    val path: String,
)

/** Everything Settings search can find on this device, in catalog order. [text] reads a string resource. */
internal fun settingSearchIndex(
    environment: SettingsEnvironment,
    text: (Int) -> String,
): List<SettingSearchEntry> = Setting.entries
    .filter { it.isSearchable && it.isAvailable(environment) }
    .map { setting ->
        SettingSearchEntry(
            setting = setting,
            title = text(setting.titleRes),
            description = setting.descriptionRes?.let(text).orEmpty(),
            keywords = setting.keywordsRes?.let(text).orEmpty()
                .split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() },
            path = settingPath(setting).joinToString(" › ", transform = text),
        )
    }

/**
 * Titles of the pages that lead to [setting], of its section unless it repeats the page's, and of
 * the switch that reveals it: "Starts" alone would not say what starts.
 */
internal fun settingPath(setting: Setting): List<Int> {
    val pages = generateSequence(setting.page) { it.parent }
        .filter { it != SettingsPage.HUB }
        .map { it.titleRes }
        .toList()
        .asReversed()
    return (pages + listOfNotNull(setting.section?.titleRes, setting.parent?.titleRes)).distinct()
}

/**
 * The entries of [index] where every word of [query] is found, best match first. A word counts
 * most in the title, then in the keywords, the description and the path.
 */
internal fun searchSettings(index: List<SettingSearchEntry>, query: String): List<SettingSearchEntry> {
    val words = query.trim().split(WHITESPACE).filter { word -> word.any(Char::isLetterOrDigit) }
    if (words.isEmpty()) return emptyList()
    return index
        .map { entry -> entry to scoreSetting(entry, query, words) }
        .filter { (_, score) -> score > 0 }
        .sortedByDescending { (_, score) -> score }
        .map { (entry, _) -> entry }
}

private fun scoreSetting(entry: SettingSearchEntry, query: String, words: List<String>): Int {
    var total = 0
    for (word in words) {
        val score = scoreWord(entry, word)
        if (score == 0) return 0
        total += score
    }
    val titleBonus = when {
        normalizeAppLabel(entry.title) == normalizeAppLabel(query) -> 2 * TITLE_START_SCORE
        matchScore(entry.title, query) == TITLE_START_SCORE -> TITLE_START_SCORE
        else -> 0
    }
    return total / words.size + titleBonus
}

private fun scoreWord(entry: SettingSearchEntry, word: String): Int {
    val inTitle = matchScore(entry.title, word)
    return when {
        inTitle >= CONTAINS_SCORE -> inTitle
        entry.keywords.any { matchScore(it, word) >= WORD_START_SCORE } -> 35
        matchScore(entry.description, word) >= WORD_START_SCORE -> 20
        matchScore(entry.path, word) >= WORD_START_SCORE -> 10
        else -> 0
    }
}

private fun matchScore(text: String, query: String): Int =
    scoreAppSearchMatch(
        appLabel = text,
        normalizedLabel = normalizeAppLabel(text),
        rawQuery = query,
        normalizedQuery = normalizeAppLabel(query),
    )

private val WHITESPACE = Regex("\\s+")

// Scores of scoreAppSearchMatch: the text starts with the query, one of its words does, or the
// query is somewhere inside. Looser matches (letters in order) would find almost any sentence.
private const val TITLE_START_SCORE = 100
private const val WORD_START_SCORE = 80
private const val CONTAINS_SCORE = 40

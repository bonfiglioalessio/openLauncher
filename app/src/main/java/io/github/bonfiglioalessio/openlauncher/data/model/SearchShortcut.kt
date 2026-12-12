package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable

/**
 * An app shortcut offered in Search results. Metadata only: the icon is loaded by
 * `ShortcutIconCache` when the row is shown. [app] is the installed app that owns it.
 */
@Immutable
data class SearchShortcut(
    val shortcutId: String,
    val label: String,
    /** The app's longer label for the shortcut, also matched; null when it equals [label]. */
    val longLabel: String? = null,
    val app: AppInfo,
    val normalizedLabel: String = normalizeAppLabel(label),
    val normalizedLongLabel: String? = longLabel?.let(::normalizeAppLabel),
) {
    val packageName: String get() = app.packageName

    /** Unique across profiles, like [HomeShortcut.shortcutKey]. */
    val key: String get() = homeShortcutKey(app.packageName, app.userSerialNumber.toString(), shortcutId)
}

/** Most shortcut rows shown under the app results. */
const val MAX_SEARCH_SHORTCUTS = 8

/**
 * Shortcuts of [shortcuts] matching [query], best first, at most [limit].
 *
 * Uses the app scorer on the short and long label. Short queries only keep word-start and
 * initials matches: one or two letters found anywhere inside a label would list most shortcuts.
 */
fun matchSearchShortcuts(
    query: String,
    shortcuts: List<SearchShortcut>,
    limit: Int = MAX_SEARCH_SHORTCUTS,
): List<SearchShortcut> {
    val trimmed = query.trim()
    if (trimmed.isEmpty() || shortcuts.isEmpty()) return emptyList()
    val normalized = normalizeAppLabel(trimmed)
    val minScore = if (normalized.length < 3) 60 else 40
    return shortcuts
        .mapNotNull { shortcut ->
            val score = maxOf(
                scoreAppSearchMatch(shortcut.label, shortcut.normalizedLabel, trimmed, normalized),
                if (shortcut.longLabel == null || shortcut.normalizedLongLabel == null) {
                    0
                } else {
                    scoreAppSearchMatch(shortcut.longLabel, shortcut.normalizedLongLabel, trimmed, normalized)
                },
            )
            if (score >= minScore) score to shortcut else null
        }
        .sortedWith(
            compareByDescending<Pair<Int, SearchShortcut>> { it.first }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.second.label }
                .thenBy { it.second.app }
        )
        .take(limit)
        .map { it.second }
}

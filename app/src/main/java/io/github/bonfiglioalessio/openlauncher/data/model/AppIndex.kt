package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable

sealed interface RailEntry {
    data object Favorites : RailEntry
    data class Letter(val char: Char) : RailEntry
    data object Launcher : RailEntry
}

sealed interface AlphabetListRow {
    data class Header(val char: Char) : AlphabetListRow
    data class App(val app: AppInfo) : AlphabetListRow
    data object LauncherFooter : AlphabetListRow
}

@Immutable
data class AppIndex(
    val sections: List<Char> = emptyList(),
    val railEntries: List<RailEntry> = listOf(RailEntry.Favorites, RailEntry.Launcher),
    val appsBySection: Map<Char, List<AppInfo>> = emptyMap(),
    val flatRows: List<AlphabetListRow> = listOf(AlphabetListRow.LauncherFooter),
    val sectionRowIndices: Map<Char, Int> = emptyMap(),
    val launcherFooterRowIndex: Int = 0,
    val recentInstalls: List<AppInfo> = emptyList(),
)

/**
 * Pre-computes all lookup tables and flat LazyColumn rows off the main thread so
 * alphabetical scrubbing and browsing require zero per-frame allocations or sorting.
 */
fun buildAppIndex(apps: List<AppInfo>, maxRecent: Int = 15): AppIndex {
    if (apps.isEmpty()) return AppIndex()

    val grouped = apps.groupBy { it.sectionChar }
    val orderedSections = grouped.keys.sortedWith(
        compareBy<Char> { if (it == '#') 0 else 1 }.thenBy { it }
    )

    val appsBySection = LinkedHashMap<Char, List<AppInfo>>(orderedSections.size)
    val flatRows = ArrayList<AlphabetListRow>(apps.size + orderedSections.size + 1)
    val sectionRowIndices = LinkedHashMap<Char, Int>(orderedSections.size)

    for (section in orderedSections) {
        val sectionApps = grouped.getValue(section).sorted()
        appsBySection[section] = sectionApps
        sectionRowIndices[section] = flatRows.size
        flatRows.add(AlphabetListRow.Header(section))
        for (app in sectionApps) {
            flatRows.add(AlphabetListRow.App(app))
        }
    }

    val launcherFooterIndex = flatRows.size
    flatRows.add(AlphabetListRow.LauncherFooter)

    val railEntries = ArrayList<RailEntry>(orderedSections.size + 2).apply {
        add(RailEntry.Favorites)
        for (section in orderedSections) {
            add(RailEntry.Letter(section))
        }
        add(RailEntry.Launcher)
    }

    val userApps = apps.filter { !it.isSystemApp }
    val recentSource = userApps.ifEmpty { apps }
    val recentInstalls = recentSource
        .sortedByDescending { it.firstInstallTime }
        .take(maxRecent)

    return AppIndex(
        sections = orderedSections,
        railEntries = railEntries,
        appsBySection = appsBySection,
        flatRows = flatRows,
        sectionRowIndices = sectionRowIndices,
        launcherFooterRowIndex = launcherFooterIndex,
        recentInstalls = recentInstalls,
    )
}

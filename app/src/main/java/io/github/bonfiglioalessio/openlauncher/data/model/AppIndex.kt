package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable

sealed interface RailEntry {
    data object Favorites : RailEntry
    data class Letter(val char: Char) : RailEntry
    data object Work : RailEntry
    data object Launcher : RailEntry
}

sealed interface AlphabetListRow {
    data class Header(val char: Char) : AlphabetListRow
    data class App(val app: AppInfo) : AlphabetListRow
    data object WorkHeader : AlphabetListRow
    data class WorkApp(val app: AppInfo) : AlphabetListRow
    data object LauncherFooter : AlphabetListRow
}

@Immutable
data class AppIndex(
    val sections: List<Char> = emptyList(),
    val railEntries: List<RailEntry> = listOf(RailEntry.Favorites, RailEntry.Launcher),
    val appsBySection: Map<Char, List<AppInfo>> = emptyMap(),
    val workApps: List<AppInfo> = emptyList(),
    val workHeaderRowIndex: Int? = null,
    val flatRows: List<AlphabetListRow> = listOf(AlphabetListRow.LauncherFooter),
    val sectionRowIndices: Map<Char, Int> = emptyMap(),
    val launcherFooterRowIndex: Int = 0,
    val recentInstalls: List<AppInfo> = emptyList(),
)

/**
 * Pre-computes all lookup tables and flat LazyColumn rows off the main thread so
 * alphabetical scrubbing and browsing require zero per-frame allocations or sorting.
 * Work Profile apps are isolated into a dedicated Work section at the bottom of the drawer.
 */
fun buildAppIndex(apps: List<AppInfo>, maxRecent: Int = 15): AppIndex {
    val activeApps = apps.filterNot { it.isProfilePaused }
    if (activeApps.isEmpty()) return AppIndex()

    val (workRaw, personalApps) = activeApps.partition { it.isWorkProfile }
    val grouped = personalApps.groupBy { it.sectionChar }
    val orderedSections = grouped.keys.sortedWith(
        compareBy<Char> { if (it == '#') 0 else 1 }.thenBy { it }
    )

    val sortedWorkApps = if (workRaw.isNotEmpty()) workRaw.sorted() else emptyList()
    val workRowCount = if (sortedWorkApps.isNotEmpty()) sortedWorkApps.size + 1 else 0

    val appsBySection = LinkedHashMap<Char, List<AppInfo>>(orderedSections.size)
    val flatRows = ArrayList<AlphabetListRow>(personalApps.size + orderedSections.size + workRowCount + 1)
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

    val workHeaderRowIndex = if (sortedWorkApps.isNotEmpty()) {
        val index = flatRows.size
        flatRows.add(AlphabetListRow.WorkHeader)
        for (app in sortedWorkApps) {
            flatRows.add(AlphabetListRow.WorkApp(app))
        }
        index
    } else {
        null
    }

    val launcherFooterIndex = flatRows.size
    flatRows.add(AlphabetListRow.LauncherFooter)

    val railEntries = ArrayList<RailEntry>(
        orderedSections.size + (if (sortedWorkApps.isNotEmpty()) 3 else 2)
    ).apply {
        add(RailEntry.Favorites)
        for (section in orderedSections) {
            add(RailEntry.Letter(section))
        }
        if (sortedWorkApps.isNotEmpty()) {
            add(RailEntry.Work)
        }
        add(RailEntry.Launcher)
    }

    val userApps = activeApps.filter { !it.isSystemApp }
    val recentSource = userApps.ifEmpty { activeApps }
    val recentInstalls = recentSource
        .sortedByDescending { it.firstInstallTime }
        .take(maxRecent)

    return AppIndex(
        sections = orderedSections,
        railEntries = railEntries,
        appsBySection = appsBySection,
        workApps = sortedWorkApps,
        workHeaderRowIndex = workHeaderRowIndex,
        flatRows = flatRows,
        sectionRowIndices = sectionRowIndices,
        launcherFooterRowIndex = launcherFooterIndex,
        recentInstalls = recentInstalls,
    )
}

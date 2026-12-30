package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable

sealed interface RailEntry {
    data object Favorites : RailEntry
    data class Letter(val char: Char) : RailEntry
    /** Only present when drawer folders are collected in their own section. */
    data object Folders : RailEntry
    data object Work : RailEntry
    data object Private : RailEntry
    data object Launcher : RailEntry
}

sealed interface AlphabetListRow {
    data class Header(val char: Char) : AlphabetListRow
    data class App(val app: AppInfo) : AlphabetListRow
    /** A pinned shortcut placed in the app list. */
    data class Shortcut(val entry: HomeEntry.Shortcut, val sectionChar: Char) : AlphabetListRow
    /** A folder placed in the drawer. [sectionChar] is null inside the Folders section. */
    data class Folder(val folder: HomeEntry.Folder, val sectionChar: Char?) : AlphabetListRow
    /** Title row of the dedicated Folders section (drawer folders collected together). */
    data object FoldersHeader : AlphabetListRow
    data object WorkHeader : AlphabetListRow
    data class WorkApp(val app: AppInfo) : AlphabetListRow
    /** A pinned Work Profile shortcut placed in the app list. */
    data class WorkShortcut(val entry: HomeEntry.Shortcut) : AlphabetListRow
    data class PrivateHeader(
        val isLocked: Boolean,
        val requiresDefaultHome: Boolean = false,
    ) : AlphabetListRow
    data class PrivateApp(val app: AppInfo) : AlphabetListRow
    /** "Lock" action closing the unlocked Private section. */
    data object PrivateLockAction : AlphabetListRow
    data object LauncherFooter : AlphabetListRow
}

@Immutable
data class AppIndex(
    val sections: List<Char> = emptyList(),
    val railEntries: List<RailEntry> = listOf(RailEntry.Favorites, RailEntry.Launcher),
    val appsBySection: Map<Char, List<AppInfo>> = emptyMap(),
    val workApps: List<AppInfo> = emptyList(),
    val workHeaderRowIndex: Int? = null,
    val privateApps: List<AppInfo> = emptyList(),
    val privateHeaderRowIndex: Int? = null,
    val foldersHeaderRowIndex: Int? = null,
    /** True when drawer folders are collected in a dedicated Folders section instead of the A–Z list. */
    val foldersHaveOwnSection: Boolean = false,
    val flatRows: List<AlphabetListRow> = listOf(AlphabetListRow.LauncherFooter),
    val sectionRowIndices: Map<Char, Int> = emptyMap(),
    val launcherFooterRowIndex: Int = 0,
    val recentInstalls: List<AppInfo> = emptyList(),
)

/**
 * Pre-computes all lookup tables and flat LazyColumn rows off the main thread so
 * alphabetical scrubbing and browsing require zero per-frame allocations or sorting.
 * Work Profile apps are isolated into a dedicated Work section at the bottom of the drawer,
 * followed by the Private Space section (header only while locked, omitted entirely when the
 * system hides the Private Space entry point while locked). Private Space apps never appear in
 * the A–Z sections or in recent installs. Apps whose [AppInfo.appKey] is in [hiddenAppKeys] are
 * left out of every drawer row and of recent installs (search filters them separately); Private Space
 * apps cannot be hidden since that preference is persisted.
 *
 * [folders] are the folders placed in the drawer. With [DrawerFoldersMode.SORTED] each folder is
 * listed in its own A–Z section, ordered with the apps by the folder's name. With
 * [DrawerFoldersMode.SECTION] they are collected in a Folders section between the letters and the
 * Work profile, reachable from its own rail entry.
 */
const val RECENT_INSTALLS_WINDOW_MS: Long = 30L * 24L * 60L * 60L * 1000L

fun recentInstallsCutoffMs(
    nowMs: Long,
    clearedAtMs: Long = 0L,
    windowMs: Long = RECENT_INSTALLS_WINDOW_MS,
): Long = maxOf(clearedAtMs.coerceAtLeast(0L), (nowMs - windowMs).coerceAtLeast(0L))

fun buildAppIndex(
    apps: List<AppInfo>,
    privateSpace: PrivateSpaceState = PrivateSpaceState.Absent,
    hiddenAppKeys: Set<String> = emptySet(),
    maxRecent: Int = 15,
    folders: List<HomeEntry.Folder> = emptyList(),
    drawerFoldersMode: DrawerFoldersMode = DrawerFoldersMode.SORTED,
    drawerShortcuts: List<HomeEntry.Shortcut> = emptyList(),
    recentInstallsMinTimeMs: Long = 0L,
): AppIndex {
    val activeApps = apps.filterNot {
        it.isProfilePaused || (!it.isPrivateSpace && it.appKey in hiddenAppKeys)
    }
    val activeDrawerShortcuts = drawerShortcuts.filterNot {
        it.app.isPrivateSpace || it.app.isProfilePaused
    }
    val showPrivateSection = privateSpace.showsSection
    if (activeApps.isEmpty() && !showPrivateSection && folders.isEmpty() && activeDrawerShortcuts.isEmpty()) {
        return AppIndex()
    }

    val (privateRaw, nonPrivateApps) = activeApps.partition { it.isPrivateSpace }
    val (workRaw, personalApps) = nonPrivateApps.partition { it.isWorkProfile }
    val (workShortcutsRaw, personalShortcuts) = activeDrawerShortcuts.partition { it.app.isWorkProfile }
    val grouped = personalApps.groupBy { it.sectionChar }
    val shortcutsInSections = personalShortcuts.groupBy { computeSectionChar(it.label) }

    val foldersInSections = if (drawerFoldersMode == DrawerFoldersMode.SORTED) {
        folders.groupBy { computeSectionChar(it.name) }
    } else {
        emptyMap()
    }
    val orderedSections = (grouped.keys + foldersInSections.keys + shortcutsInSections.keys).toSortedSet(
        compareBy<Char> { if (it == '#') 0 else 1 }.thenBy { it }
    ).toList()

    val sortedWorkApps = if (workRaw.isNotEmpty()) workRaw.sorted() else emptyList()
    val sortedWorkShortcuts = if (workShortcutsRaw.isNotEmpty()) {
        workShortcutsRaw.sortedWith(compareBy({ it.label.lowercase() }, { it.stableKey }))
    } else {
        emptyList()
    }
    val hasWorkSection = sortedWorkApps.isNotEmpty() || sortedWorkShortcuts.isNotEmpty()
    val workRowCount = if (hasWorkSection) sortedWorkApps.size + sortedWorkShortcuts.size + 1 else 0
    val sortedPrivateApps = if (
        showPrivateSection &&
        !privateSpace.requiresDefaultHome &&
        !privateSpace.isLocked &&
        privateRaw.isNotEmpty()
    ) {
        privateRaw.sorted()
    } else {
        emptyList()
    }
    val privateRowCount = when {
        !showPrivateSection -> 0
        privateSpace.requiresDefaultHome || privateSpace.isLocked -> 1
        else -> sortedPrivateApps.size + 2
    }
    val foldersSectionCount = if (drawerFoldersMode == DrawerFoldersMode.SECTION && folders.isNotEmpty()) {
        folders.size + 1
    } else {
        0
    }

    val appsBySection = LinkedHashMap<Char, List<AppInfo>>(orderedSections.size)
    val flatRows = ArrayList<AlphabetListRow>(
        personalApps.size + orderedSections.size + workRowCount + privateRowCount + foldersSectionCount + 1,
    )
    val sectionRowIndices = LinkedHashMap<Char, Int>(orderedSections.size)

    for (section in orderedSections) {
        val sectionApps = grouped[section].orEmpty().sorted()
        if (sectionApps.isNotEmpty()) appsBySection[section] = sectionApps
        sectionRowIndices[section] = flatRows.size
        flatRows.add(AlphabetListRow.Header(section))
        val sectionFolders = foldersInSections[section].orEmpty()
        val sectionShortcuts = shortcutsInSections[section].orEmpty()
        if (sectionFolders.isEmpty() && sectionShortcuts.isEmpty()) {
            for (app in sectionApps) {
                flatRows.add(AlphabetListRow.App(app))
            }
        } else {
            val merged = ArrayList<DrawerSectionItem>(
                sectionApps.size + sectionFolders.size + sectionShortcuts.size,
            )
            for (app in sectionApps) {
                merged.add(DrawerSectionItem(app.appLabel.lowercase(), 0, AlphabetListRow.App(app)))
            }
            for (shortcut in sectionShortcuts) {
                merged.add(
                    DrawerSectionItem(
                        shortcut.label.lowercase(),
                        1,
                        AlphabetListRow.Shortcut(shortcut, section),
                    )
                )
            }
            for (folder in sectionFolders) {
                merged.add(
                    DrawerSectionItem(folder.name.lowercase(), 2, AlphabetListRow.Folder(folder, section))
                )
            }
            merged.sortWith(compareBy<DrawerSectionItem> { it.label }.thenBy { it.rank })
            for (item in merged) {
                flatRows.add(item.row)
            }
        }
    }

    val foldersHeaderRowIndex = if (foldersSectionCount > 0) {
        val index = flatRows.size
        flatRows.add(AlphabetListRow.FoldersHeader)
        folders.sortedWith(compareBy({ it.name.lowercase() }, { it.id })).forEach { folder ->
            flatRows.add(AlphabetListRow.Folder(folder, sectionChar = null))
        }
        index
    } else {
        null
    }

    val workHeaderRowIndex = if (hasWorkSection) {
        val index = flatRows.size
        flatRows.add(AlphabetListRow.WorkHeader)
        if (sortedWorkShortcuts.isEmpty()) {
            for (app in sortedWorkApps) {
                flatRows.add(AlphabetListRow.WorkApp(app))
            }
        } else {
            val mergedWork = ArrayList<DrawerSectionItem>(sortedWorkApps.size + sortedWorkShortcuts.size)
            for (app in sortedWorkApps) {
                mergedWork.add(DrawerSectionItem(app.appLabel.lowercase(), 0, AlphabetListRow.WorkApp(app)))
            }
            for (shortcut in sortedWorkShortcuts) {
                mergedWork.add(DrawerSectionItem(shortcut.label.lowercase(), 1, AlphabetListRow.WorkShortcut(shortcut)))
            }
            mergedWork.sortWith(compareBy<DrawerSectionItem> { it.label }.thenBy { it.rank })
            for (item in mergedWork) {
                flatRows.add(item.row)
            }
        }
        index
    } else {
        null
    }

    val privateHeaderRowIndex = if (showPrivateSection) {
        val index = flatRows.size
        flatRows.add(
            AlphabetListRow.PrivateHeader(
                isLocked = privateSpace.isLocked,
                requiresDefaultHome = privateSpace.requiresDefaultHome,
            )
        )
        if (!privateSpace.requiresDefaultHome) {
            for (app in sortedPrivateApps) {
                flatRows.add(AlphabetListRow.PrivateApp(app))
            }
            if (!privateSpace.isLocked) {
                flatRows.add(AlphabetListRow.PrivateLockAction)
            }
        }
        index
    } else {
        null
    }

    val launcherFooterIndex = flatRows.size
    flatRows.add(AlphabetListRow.LauncherFooter)

    val railEntries = ArrayList<RailEntry>(
        orderedSections.size + 5
    ).apply {
        add(RailEntry.Favorites)
        for (section in orderedSections) {
            add(RailEntry.Letter(section))
        }
        if (foldersHeaderRowIndex != null) {
            add(RailEntry.Folders)
        }
        if (hasWorkSection) {
            add(RailEntry.Work)
        }
        if (showPrivateSection) {
            add(RailEntry.Private)
        }
        add(RailEntry.Launcher)
    }

    val userApps = nonPrivateApps.filter { !it.isSystemApp }
    val recentSource = userApps.ifEmpty { nonPrivateApps }
    val recentInstalls = recentSource
        .filter { it.firstInstallTime > recentInstallsMinTimeMs }
        .sortedByDescending { it.firstInstallTime }
        .take(maxRecent)

    return AppIndex(
        sections = orderedSections,
        railEntries = railEntries,
        appsBySection = appsBySection,
        workApps = sortedWorkApps,
        workHeaderRowIndex = workHeaderRowIndex,
        privateApps = sortedPrivateApps,
        privateHeaderRowIndex = privateHeaderRowIndex,
        foldersHeaderRowIndex = foldersHeaderRowIndex,
        foldersHaveOwnSection = drawerFoldersMode == DrawerFoldersMode.SECTION,
        flatRows = flatRows,
        sectionRowIndices = sectionRowIndices,
        launcherFooterRowIndex = launcherFooterIndex,
        recentInstalls = recentInstalls,
    )
}

private class DrawerSectionItem(
    val label: String,
    val rank: Int,
    val row: AlphabetListRow,
)

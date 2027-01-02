package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.compose.runtime.Immutable
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.FolderShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.ShortcutPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.normalizeFolderName
import java.text.Collator

@Immutable
sealed interface HomeEditEntry {
    val stableKey: String

    @Immutable
    data class App(val favorite: FavoriteApp) : HomeEditEntry {
        override val stableKey: String
            get() = "app:${favorite.packageName}|${favorite.userHandleString.ifBlank { "0" }}"
    }

    @Immutable
    data class Folder(
        val id: Long,
        val name: String,
        val placement: String = FolderPlacement.HOME.id,
        val customIcon: String? = null,
    ) : HomeEditEntry {
        override val stableKey: String get() = "folder:$id"

        val resolvedPlacement: FolderPlacement get() = FolderPlacement.fromId(placement)
    }

    @Immutable
    data class Shortcut(val shortcut: HomeShortcut) : HomeEditEntry {
        override val stableKey: String get() = "shortcut:${shortcut.shortcutKey}"
    }
}

/** Tie-break for entries stored at the same position: apps, then shortcuts, then folders. */
internal fun HomeEditEntry.typeOrder(): Int = when (this) {
    is HomeEditEntry.App -> 0
    is HomeEditEntry.Shortcut -> 1
    is HomeEditEntry.Folder -> 2
}

@Immutable
data class HomeEditDraft(
    val entries: List<HomeEditEntry>,
    val folderApps: Map<Long, List<FolderApp>>,
    val nextTempFolderId: Long = -1L,
    val ungroupedFolderIds: Set<Long> = emptySet(),
    /**
     * Folder shortcut memberships known to this draft, keyed by folder id. Null means the caller
     * did not load memberships (legacy drafts), so saving leaves stored memberships untouched.
     */
    val folderShortcuts: Map<Long, List<FolderShortcut>>? = null,
    /** Stored shortcut rows, including ones hidden inside a Home folder, so a removal can restore them. */
    val knownShortcuts: List<HomeShortcut> = emptyList(),
) {
    fun moveEntry(from: Int, to: Int): HomeEditDraft {
        if (from !in entries.indices || to !in entries.indices || from == to) return this
        val mutable = entries.toMutableList()
        mutable.add(to, mutable.removeAt(from))
        return copy(entries = mutable)
    }

    fun sortedAlphabetically(
        labelFor: (HomeEditEntry) -> String,
        collator: Collator = Collator.getInstance().apply { strength = Collator.PRIMARY },
    ): HomeEditDraft {
        if (entries.size <= 1) return this
        val sorted = entries.sortedWith { a, b ->
            val cmp = collator.compare(labelFor(a).trim(), labelFor(b).trim())
            if (cmp != 0) cmp else a.stableKey.compareTo(b.stableKey)
        }
        return if (sorted == entries) this else copy(entries = sorted)
    }

    fun removeEntry(index: Int): HomeEditDraft {
        if (index !in entries.indices) return this
        val mutableEntries = entries.toMutableList()
        val removed = mutableEntries.removeAt(index)
        val removedFolder = removed is HomeEditEntry.Folder
        return copy(
            entries = mutableEntries,
            folderApps = if (removedFolder) folderApps - removed.id else folderApps,
            folderShortcuts = if (removedFolder && folderShortcuts != null) {
                folderShortcuts - removed.id
            } else {
                folderShortcuts
            },
        )
    }

    /** Drops [fromIndex] onto [targetFolderIndex] when it is a folder; apps and shortcuts are both accepted. */
    fun mergeAppIntoFolder(fromIndex: Int, targetFolderIndex: Int): HomeEditDraft {
        if (fromIndex !in entries.indices || targetFolderIndex !in entries.indices || fromIndex == targetFolderIndex) {
            return this
        }
        val dropped = entries[fromIndex]
        val targetFolder = entries[targetFolderIndex] as? HomeEditEntry.Folder ?: return this
        return when (dropped) {
            is HomeEditEntry.App -> {
                val existingApps = folderApps[targetFolder.id].orEmpty()
                val fav = dropped.favorite
                val favKey = "${fav.packageName}|${fav.userHandleString.ifBlank { "0" }}"
                val updatedList = if (existingApps.any { it.appKey == favKey }) {
                    existingApps
                } else {
                    existingApps + FolderApp(
                        folderId = targetFolder.id,
                        position = existingApps.size,
                        packageName = fav.packageName,
                        activityClassName = fav.activityClassName,
                        displayName = fav.displayName,
                        userHandleString = fav.userHandleString.ifBlank { "0" },
                    )
                }
                val normalizedList = updatedList.mapIndexed { idx, item ->
                    item.copy(folderId = targetFolder.id, position = idx)
                }
                val mutableEntries = entries.toMutableList()
                mutableEntries.removeAt(fromIndex)
                copy(
                    entries = mutableEntries,
                    folderApps = folderApps + (targetFolder.id to normalizedList),
                )
            }
            is HomeEditEntry.Shortcut -> {
                val shortcut = dropped.shortcut
                val existing = folderShortcuts?.get(targetFolder.id).orEmpty().sortedBy { it.position }
                val updatedList = if (existing.any { it.shortcutKey == shortcut.shortcutKey }) {
                    existing
                } else {
                    existing + FolderShortcut(
                        folderId = targetFolder.id,
                        position = existing.size,
                        packageName = shortcut.packageName,
                        shortcutId = shortcut.shortcutId,
                        userHandleString = shortcut.userSerial,
                    )
                }
                val normalizedList = updatedList.mapIndexed { idx, item ->
                    item.copy(folderId = targetFolder.id, position = idx)
                }
                val mutableEntries = entries.toMutableList()
                mutableEntries.removeAt(fromIndex)
                copy(
                    entries = mutableEntries,
                    folderShortcuts = folderShortcuts.orEmpty() + (targetFolder.id to normalizedList),
                )
            }
            is HomeEditEntry.Folder -> this
        }
    }

    /** Shortcut memberships for [folderId] in their stored order. */
    fun shortcutsForFolder(folderId: Long): List<FolderShortcut> =
        folderShortcuts?.get(folderId).orEmpty().sortedBy { it.position }

    fun createDraftFolder(
        name: String,
        apps: List<FolderApp>,
        fallbackName: String,
        privateKeys: Set<String> = emptySet(),
        placement: FolderPlacement = FolderPlacement.HOME,
        customIcon: String? = null,
        shortcuts: List<FolderShortcut> = emptyList(),
    ): HomeEditDraft {
        val tempId = nextTempFolderId
        val normalizedName = normalizeFolderName(name, fallbackName)
        val cleanApps = sanitizeFolderApps(tempId, apps, privateKeys)
        val cleanShortcuts = sanitizeFolderShortcuts(tempId, shortcuts, privateKeys)
        val addedAppKeys = cleanApps.mapTo(HashSet()) { it.appKey }
        val addedShortcutKeys = cleanShortcuts.mapTo(HashSet()) { it.shortcutKey }
        val filteredEntries = entries.filterNot { entry ->
            when (entry) {
                is HomeEditEntry.App -> entry.topLevelAppKey in addedAppKeys
                is HomeEditEntry.Shortcut ->
                    placement.isOnHome && entry.shortcut.shortcutKey in addedShortcutKeys
                is HomeEditEntry.Folder -> false
            }
        }
        return copy(
            entries = filteredEntries + HomeEditEntry.Folder(
                id = tempId,
                name = normalizedName,
                placement = placement.id,
                customIcon = customIcon,
            ),
            folderApps = folderApps + (tempId to cleanApps),
            nextTempFolderId = tempId - 1L,
            folderShortcuts = if (shortcuts.isEmpty() && folderShortcuts == null) {
                null
            } else {
                folderShortcuts.orEmpty() + (tempId to cleanShortcuts)
            },
        )
    }

    /**
     * Applies one folder edit. Folder metadata, plain apps and shortcut memberships all land in
     * this single draft update; [shortcuts] null keeps the memberships already in the draft.
     * A shortcut that leaves its last Home folder is appended as a top-level Home row.
     */
    fun updateDraftFolder(
        folderId: Long,
        name: String,
        apps: List<FolderApp>,
        fallbackName: String,
        privateKeys: Set<String> = emptySet(),
        placement: FolderPlacement? = null,
        customIcon: String? = null,
        shortcuts: List<FolderShortcut>? = null,
    ): HomeEditDraft {
        val existingFolder = entries
            .filterIsInstance<HomeEditEntry.Folder>()
            .firstOrNull { it.id == folderId } ?: return this
        val normalizedName = normalizeFolderName(name, fallbackName)
        val cleanApps = sanitizeFolderApps(folderId, apps, privateKeys)
        val effectivePlacement = placement ?: existingFolder.resolvedPlacement
        val hasFolderShortcuts = shortcuts != null || (folderShortcuts?.containsKey(folderId) == true)
        val cleanShortcuts = when {
            shortcuts != null -> sanitizeFolderShortcuts(folderId, shortcuts, privateKeys)
            hasFolderShortcuts -> folderShortcuts?.get(folderId).orEmpty()
                .sortedBy { it.position }
                .mapIndexed { idx, item -> item.copy(folderId = folderId, position = idx) }
            else -> null
        }
        val addedAppKeys = cleanApps.mapTo(HashSet()) { it.appKey }
        val addedShortcutKeys = if (effectivePlacement.isOnHome) {
            cleanShortcuts.orEmpty().mapTo(HashSet()) { it.shortcutKey }
        } else {
            emptySet()
        }
        val homeFolderIdsBefore = entries
            .filterIsInstance<HomeEditEntry.Folder>()
            .filter { it.resolvedPlacement.isOnHome }
            .mapTo(HashSet()) { it.id }
        val updatedEntries = entries.mapNotNull { entry ->
            when (entry) {
                is HomeEditEntry.Folder -> if (entry.id == folderId) {
                    entry.copy(
                        name = normalizedName,
                        placement = effectivePlacement.id,
                        customIcon = customIcon,
                    )
                } else {
                    entry
                }
                is HomeEditEntry.App -> if (entry.topLevelAppKey in addedAppKeys) null else entry
                is HomeEditEntry.Shortcut -> when {
                    entry.shortcut.shortcutKey !in addedShortcutKeys -> entry
                    // A drawer-only folder does not consume its top-level Home copy.
                    effectivePlacement.isOnHome -> null
                    else -> entry
                }
            }
        }
        val updatedFolderShortcuts = if (cleanShortcuts != null) {
            folderShortcuts.orEmpty() + (folderId to cleanShortcuts)
        } else {
            folderShortcuts
        }
        val homeFolderIdsAfter = updatedEntries
            .filterIsInstance<HomeEditEntry.Folder>()
            .filter { it.resolvedPlacement.isOnHome }
            .mapTo(HashSet()) { it.id }
        val newHomeKeys = HashSet<String>()
        updatedFolderShortcuts?.forEach { (id, items) ->
            if (id !in homeFolderIdsAfter) return@forEach
            for (item in items) newHomeKeys.add(item.shortcutKey)
        }
        val presentKeys = updatedEntries.mapNotNullTo(HashSet()) { entry ->
            (entry as? HomeEditEntry.Shortcut)?.shortcut?.shortcutKey
        }
        val catalog = LinkedHashMap<String, HomeShortcut>()
        for (row in knownShortcuts) catalog[row.shortcutKey] = row
        for (entry in entries) {
            if (entry is HomeEditEntry.Shortcut) catalog[entry.shortcut.shortcutKey] = entry.shortcut
        }
        val restored = ArrayList<HomeEditEntry>()
        val seenReturned = HashSet<String>()
        val previousMemberships = folderShortcuts
            ?.asSequence()
            ?.filter { (id, _) -> id in homeFolderIdsBefore }
            ?.flatMap { (_, items) -> items.asSequence().sortedBy { it.position } }
            ?: emptySequence()
        for (membership in previousMemberships) {
            val key = membership.shortcutKey
            if (key in newHomeKeys || key in presentKeys || !seenReturned.add(key)) continue
            val row = catalog[key] ?: continue
            restored.add(
                HomeEditEntry.Shortcut(
                    row.copy(
                        placement = ShortcutPlacement.of(onHome = true, inDrawer = row.isInDrawer).id,
                    )
                )
            )
        }
        return copy(
            entries = if (restored.isEmpty()) updatedEntries else updatedEntries + restored,
            folderApps = folderApps + (folderId to cleanApps),
            folderShortcuts = updatedFolderShortcuts,
        )
    }

    fun ungroupDraftFolder(folderId: Long): HomeEditDraft {
        val folderIndex = entries.indexOfFirst { it is HomeEditEntry.Folder && it.id == folderId }
        if (folderIndex < 0) return this
        val contained = folderApps[folderId].orEmpty().sortedBy { it.position }
        val containedShortcuts = shortcutsForFolder(folderId)
        val shortcutCatalog = knownShortcuts.associateBy { it.shortcutKey }
        val existingTopKeys = entries.mapNotNullTo(HashSet()) { entry ->
            when (entry) {
                is HomeEditEntry.App -> entry.topLevelAppKey
                is HomeEditEntry.Shortcut -> entry.shortcut.shortcutKey
                is HomeEditEntry.Folder -> null
            }
        }

        val expandedEntries = ArrayList<HomeEditEntry>(contained.size + containedShortcuts.size)
        for (item in contained) {
            val key = item.appKey
            if (!existingTopKeys.add(key)) continue
            expandedEntries.add(
                HomeEditEntry.App(
                    FavoriteApp(
                        position = 0,
                        packageName = item.packageName,
                        activityClassName = item.activityClassName,
                        displayName = item.displayName,
                        userHandleString = item.userHandleString.ifBlank { "0" },
                    )
                )
            )
        }
        for (membership in containedShortcuts) {
            if (!existingTopKeys.add(membership.shortcutKey)) continue
            val stored = shortcutCatalog[membership.shortcutKey]
            val row = (stored ?: HomeShortcut(
                position = 0,
                packageName = membership.packageName,
                shortcutId = membership.shortcutId,
                label = "",
                userHandleString = membership.userSerial,
            )).copy(
                position = 0,
                placement = ShortcutPlacement.of(onHome = true, inDrawer = stored?.isInDrawer == true).id,
            )
            expandedEntries.add(HomeEditEntry.Shortcut(row))
        }

        val mutableEntries = ArrayList<HomeEditEntry>(entries.size - 1 + expandedEntries.size)
        entries.forEachIndexed { idx, entry ->
            if (idx == folderIndex) {
                mutableEntries.addAll(expandedEntries)
            } else {
                mutableEntries.add(entry)
            }
        }
        return copy(
            entries = mutableEntries,
            folderApps = folderApps - folderId,
            folderShortcuts = folderShortcuts?.minus(folderId),
            ungroupedFolderIds = if (folderId > 0L) ungroupedFolderIds + folderId else ungroupedFolderIds,
        )
    }

    fun applySelectedApps(
        selectedApps: List<AppInfo>,
        privateKeys: Set<String> = emptySet(),
    ): HomeEditDraft {
        val cleanApps = selectedApps.filterNot { app ->
            app.isPrivateSpace || app.appKey in privateKeys
        }
        val selectedKeys = cleanApps.mapTo(HashSet()) { it.appKey }
        val kept = entries.filter { entry ->
            when (entry) {
                is HomeEditEntry.App -> entry.topLevelAppKey in selectedKeys
                is HomeEditEntry.Folder,
                is HomeEditEntry.Shortcut,
                -> true
            }
        }
        val existingTopKeys = kept.mapNotNullTo(HashSet()) { entry ->
            (entry as? HomeEditEntry.App)?.topLevelAppKey
        }
        val added = cleanApps.mapNotNull { app ->
            if (!existingTopKeys.add(app.appKey)) return@mapNotNull null
            HomeEditEntry.App(
                FavoriteApp(
                    position = 0,
                    packageName = app.packageName,
                    activityClassName = app.activityClassName,
                    displayName = app.appLabel,
                    userHandleString = app.userSerialNumber.toString(),
                ),
            )
        }
        return if (added.isEmpty() && kept == entries) this else copy(entries = kept + added)
    }

    companion object {
        fun fromStored(
            favorites: List<FavoriteApp>,
            folders: List<HomeFolder>,
            folderAppsByFolderId: Map<Long, List<FolderApp>>,
            shortcuts: List<HomeShortcut> = emptyList(),
            folderShortcutsByFolderId: Map<Long, List<FolderShortcut>>? = null,
        ): HomeEditDraft {
            val uniqueShortcuts = shortcuts.distinctBy { it.shortcutKey }
            val normalizedFolderShortcuts = folderShortcutsByFolderId?.let { grouped ->
                val folderIds = folders.mapTo(HashSet()) { it.id }
                val result = LinkedHashMap<Long, List<FolderShortcut>>()
                for (folderId in folderIds) {
                    result[folderId] = grouped[folderId].orEmpty()
                        .sortedBy { it.position }
                        .distinctBy { it.shortcutKey }
                        .map { item -> item.copy(folderId = folderId, userHandleString = item.userSerial) }
                }
                result
            }
            // A shortcut that already lives in a Home folder shows only inside that folder, not twice.
            val homeFolderIds = folders.filter { it.isOnHome }.mapTo(HashSet()) { it.id }
            val hiddenByHomeFolder = normalizedFolderShortcuts
                ?.asSequence()
                ?.filter { (folderId, _) -> folderId in homeFolderIds }
                ?.flatMap { it.value.asSequence() }
                ?.mapTo(HashSet()) { it.shortcutKey }
                .orEmpty()

            val indexed = ArrayList<Pair<Int, HomeEditEntry>>(
                favorites.size + folders.size + uniqueShortcuts.size
            )
            favorites.forEach { fav ->
                indexed.add(fav.position to HomeEditEntry.App(fav))
            }
            folders.forEach { folder ->
                indexed.add(
                    folder.position to HomeEditEntry.Folder(
                        id = folder.id,
                        name = folder.name,
                        placement = folder.resolvedPlacement.id,
                        customIcon = folder.customIcon,
                    )
                )
            }
            uniqueShortcuts.forEach { shortcut ->
                if (!shortcut.isOnHome || shortcut.shortcutKey in hiddenByHomeFolder) return@forEach
                indexed.add(shortcut.position to HomeEditEntry.Shortcut(shortcut))
            }
            indexed.sortWith(
                compareBy<Pair<Int, HomeEditEntry>> { it.first }
                    .thenBy { it.second.typeOrder() }
                    .thenBy { it.second.stableKey }
            )
            return HomeEditDraft(
                entries = indexed.map { it.second },
                folderApps = folderAppsByFolderId,
                folderShortcuts = normalizedFolderShortcuts,
                knownShortcuts = uniqueShortcuts,
            )
        }

        fun fromStored(
            favorites: List<FavoriteApp>,
            folders: List<HomeFolder>,
            folderApps: List<FolderApp>,
            shortcuts: List<HomeShortcut> = emptyList(),
            folderShortcutsByFolderId: Map<Long, List<FolderShortcut>>? = null,
        ): HomeEditDraft = fromStored(
            favorites = favorites,
            folders = folders,
            folderAppsByFolderId = folderApps
                .sortedBy { it.position }
                .groupBy { it.folderId },
            shortcuts = shortcuts,
            folderShortcutsByFolderId = folderShortcutsByFolderId,
        )
    }
}


/** Replaces the order of the entries identified by [orderedKeys] in-place, leaving all other entries in their slots. */
internal fun HomeEditDraft.reorderedByHomeKeys(orderedKeys: List<String>): HomeEditDraft {
    if (orderedKeys.isEmpty()) return this
    val byKey = entries.associateBy { it.stableKey }
    val ordered = orderedKeys.mapNotNull { byKey[it] }
    if (ordered.isEmpty()) return this
    val orderedSet = ordered.mapTo(HashSet()) { it.stableKey }
    val result = ArrayList<HomeEditEntry>(entries.size)
    var next = 0
    for (entry in entries) {
        if (entry.stableKey in orderedSet) {
            if (next < ordered.size) result.add(ordered[next++])
        } else {
            result.add(entry)
        }
    }
    while (next < ordered.size) result.add(ordered[next++])
    return if (result == entries) this else copy(entries = result)
}

private val HomeEditEntry.App.topLevelAppKey: String
    get() = "${favorite.packageName}|${favorite.userHandleString.ifBlank { "0" }}"

private fun sanitizeFolderShortcuts(
    folderId: Long,
    shortcuts: List<FolderShortcut>,
    privateKeys: Set<String>,
): List<FolderShortcut> {
    val seen = HashSet<String>(shortcuts.size)
    val result = ArrayList<FolderShortcut>(shortcuts.size)
    for (item in shortcuts) {
        val serial = item.userSerial
        if (item.shortcutId.isBlank()) continue
        if (item.shortcutKey !in seen && "${item.packageName}|$serial" !in privateKeys) {
            seen.add(item.shortcutKey)
            result.add(
                FolderShortcut(
                    folderId = folderId,
                    position = result.size,
                    packageName = item.packageName,
                    shortcutId = item.shortcutId,
                    userHandleString = serial,
                )
            )
        }
    }
    return result
}

private fun sanitizeFolderApps(
    folderId: Long,
    apps: List<FolderApp>,
    privateKeys: Set<String>,
): List<FolderApp> {
    val seen = HashSet<String>(apps.size)
    val result = ArrayList<FolderApp>(apps.size)
    for (item in apps) {
        val normalizedUser = item.userHandleString.ifBlank { "0" }
        val key = "${item.packageName}|$normalizedUser"
        if (key in privateKeys || !seen.add(key)) continue
        result.add(
            item.copy(
                folderId = folderId,
                position = result.size,
                userHandleString = normalizedUser,
            )
        )
    }
    return result
}

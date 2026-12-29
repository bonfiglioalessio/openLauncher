package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.compose.runtime.Immutable
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut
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
        val updatedFolderApps = if (removed is HomeEditEntry.Folder) {
            folderApps - removed.id
        } else {
            folderApps
        }
        return copy(entries = mutableEntries, folderApps = updatedFolderApps)
    }

    fun mergeAppIntoFolder(fromIndex: Int, targetFolderIndex: Int): HomeEditDraft {
        if (fromIndex !in entries.indices || targetFolderIndex !in entries.indices || fromIndex == targetFolderIndex) {
            return this
        }
        val appEntry = entries[fromIndex] as? HomeEditEntry.App ?: return this
        val targetFolder = entries[targetFolderIndex] as? HomeEditEntry.Folder ?: return this

        val existingApps = folderApps[targetFolder.id].orEmpty()
        val fav = appEntry.favorite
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
        return copy(
            entries = mutableEntries,
            folderApps = folderApps + (targetFolder.id to normalizedList),
        )
    }

    fun createDraftFolder(
        name: String,
        apps: List<FolderApp>,
        fallbackName: String,
        privateKeys: Set<String> = emptySet(),
        placement: FolderPlacement = FolderPlacement.HOME,
        customIcon: String? = null,
    ): HomeEditDraft {
        val tempId = nextTempFolderId
        val normalizedName = normalizeFolderName(name, fallbackName)
        val cleanApps = sanitizeFolderApps(tempId, apps, privateKeys)
        val addedKeys = cleanApps.mapTo(HashSet()) { it.appKey }
        val filteredEntries = entries.filterNot { entry ->
            entry is HomeEditEntry.App && entry.topLevelAppKey in addedKeys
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
        )
    }

    fun updateDraftFolder(
        folderId: Long,
        name: String,
        apps: List<FolderApp>,
        fallbackName: String,
        privateKeys: Set<String> = emptySet(),
        placement: FolderPlacement? = null,
        customIcon: String? = null,
    ): HomeEditDraft {
        if (entries.none { it is HomeEditEntry.Folder && it.id == folderId }) return this
        val normalizedName = normalizeFolderName(name, fallbackName)
        val cleanApps = sanitizeFolderApps(folderId, apps, privateKeys)
        val addedKeys = cleanApps.mapTo(HashSet()) { it.appKey }
        val updatedEntries = entries.mapNotNull { entry ->
            when (entry) {
                is HomeEditEntry.Folder -> if (entry.id == folderId) {
                    entry.copy(
                        name = normalizedName,
                        placement = placement?.id ?: entry.placement,
                        customIcon = customIcon,
                    )
                } else {
                    entry
                }
                is HomeEditEntry.App -> if (entry.topLevelAppKey in addedKeys) null else entry
                is HomeEditEntry.Shortcut -> entry
            }
        }
        return copy(
            entries = updatedEntries,
            folderApps = folderApps + (folderId to cleanApps),
        )
    }

    fun ungroupDraftFolder(folderId: Long): HomeEditDraft {
        val folderIndex = entries.indexOfFirst { it is HomeEditEntry.Folder && it.id == folderId }
        if (folderIndex < 0) return this
        val contained = folderApps[folderId].orEmpty().sortedBy { it.position }
        val existingTopKeys = entries.mapNotNullTo(HashSet()) { entry ->
            (entry as? HomeEditEntry.App)?.topLevelAppKey
        }

        val expandedEntries = ArrayList<HomeEditEntry>(contained.size)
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
        ): HomeEditDraft {
            val indexed = ArrayList<Pair<Int, HomeEditEntry>>(favorites.size + folders.size + shortcuts.size)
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
            shortcuts.forEach { shortcut ->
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
            )
        }

        fun fromStored(
            favorites: List<FavoriteApp>,
            folders: List<HomeFolder>,
            folderApps: List<FolderApp>,
            shortcuts: List<HomeShortcut> = emptyList(),
        ): HomeEditDraft = fromStored(
            favorites = favorites,
            folders = folders,
            folderAppsByFolderId = folderApps
                .sortedBy { it.position }
                .groupBy { it.folderId },
            shortcuts = shortcuts,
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

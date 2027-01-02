package io.github.bonfiglioalessio.openlauncher.data.repository

import androidx.room.withTransaction
import io.github.bonfiglioalessio.openlauncher.data.db.FavoriteDao
import io.github.bonfiglioalessio.openlauncher.data.db.FolderDao
import io.github.bonfiglioalessio.openlauncher.data.db.OpenLauncherDatabase
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.FolderShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_CUSTOM_APP_LABEL_LENGTH
import io.github.bonfiglioalessio.openlauncher.data.model.ShortcutPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.StoredHomeWidget
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.model.normalizeFolderName
import io.github.bonfiglioalessio.openlauncher.data.backup.RestoredFolder
import io.github.bonfiglioalessio.openlauncher.ui.home.HomeEditDraft
import io.github.bonfiglioalessio.openlauncher.ui.home.HomeEditEntry
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

data class FolderWidgetUpdateResult(
    val applied: Boolean,
    val previousWidgetId: Int?,
)

@Singleton
class HomeFolderRepository @Inject constructor(
    private val database: OpenLauncherDatabase,
    private val favoriteDao: FavoriteDao,
    private val folderDao: FolderDao,
) {
    private val shortcutDao get() = database.homeShortcutDao()

    fun observeHomeShortcuts(): Flow<List<HomeShortcut>> = shortcutDao.observeAll()

    fun observeAllFolderShortcuts(): Flow<List<FolderShortcut>> = folderDao.observeAllFolderShortcuts()

    /** Next free Home position: favorites, folders and shortcuts share one ordering. */
    private suspend fun nextHomePosition(): Int = maxOf(
        favoriteDao.maxFavoritePosition() ?: -1,
        folderDao.maxFolderPosition() ?: -1,
        shortcutDao.maxPosition() ?: -1,
    ) + 1

    /**
     * Stores [shortcut] or widens its placement (e.g. Home + Drawer = Both).
     * Returns false when it is already stored with at least the requested placement.
     */
    suspend fun addHomeShortcut(shortcut: HomeShortcut): Boolean =
        database.withTransaction {
            val key = shortcut.shortcutKey
            val existing = shortcutDao.getAllOnce().firstOrNull { it.shortcutKey == key }
            if (existing == null) {
                shortcutDao.upsert(
                    shortcut.copy(position = nextHomePosition(), userHandleString = shortcut.userSerial)
                )
                return@withTransaction true
            }
            val newOnHome = existing.isOnHome || shortcut.isOnHome
            val newInDrawer = existing.isInDrawer || shortcut.isInDrawer
            val mergedPlacement = ShortcutPlacement.of(onHome = newOnHome, inDrawer = newInDrawer)
            if (mergedPlacement == existing.resolvedPlacement) {
                return@withTransaction false
            }
            val serial = existing.userSerial
            shortcutDao.updatePlacement(existing.packageName, existing.shortcutId, serial, mergedPlacement.id)
            if (!existing.isOnHome && newOnHome) {
                shortcutDao.updatePosition(existing.packageName, existing.shortcutId, serial, nextHomePosition())
            }
            true
        }

    suspend fun removeHomeShortcut(packageName: String, shortcutId: String, userSerial: String) {
        val serial = userSerial.ifBlank { "0" }
        database.withTransaction {
            folderDao.deleteShortcutsByKey(packageName, shortcutId, serial)
            shortcutDao.delete(packageName, shortcutId, serial)
        }
    }

    suspend fun setShortcutPlacement(
        shortcut: HomeShortcut,
        onHome: Boolean,
        inDrawer: Boolean,
    ) {
        val serial = shortcut.userSerial
        database.withTransaction {
            val existing = shortcutDao.getAllOnce().firstOrNull { it.shortcutKey == shortcut.shortcutKey }
                ?: return@withTransaction
            if (!onHome && !inDrawer) {
                val stillInFolder = folderDao.getAllFolderShortcutsOnce()
                    .any { it.shortcutKey == existing.shortcutKey }
                if (!stillInFolder) {
                    shortcutDao.delete(existing.packageName, existing.shortcutId, serial)
                    return@withTransaction
                }
            }
            val target = ShortcutPlacement.of(onHome = onHome, inDrawer = inDrawer)
            shortcutDao.updatePlacement(existing.packageName, existing.shortcutId, serial, target.id)
            if (!existing.isOnHome && onHome) {
                shortcutDao.updatePosition(existing.packageName, existing.shortcutId, serial, nextHomePosition())
            }
        }
    }

    suspend fun deleteShortcutCompletely(shortcut: HomeShortcut) {
        val serial = shortcut.userSerial
        database.withTransaction {
            folderDao.deleteShortcutsByKey(shortcut.packageName, shortcut.shortcutId, serial)
            shortcutDao.delete(shortcut.packageName, shortcut.shortcutId, serial)
        }
    }

    suspend fun renameShortcut(shortcut: HomeShortcut, newLabel: String) {
        val cleaned = newLabel.trim().take(MAX_CUSTOM_APP_LABEL_LENGTH).trim().ifEmpty { null }
        shortcutDao.updateCustomLabel(shortcut.packageName, shortcut.shortcutId, shortcut.userSerial, cleaned)
    }

    suspend fun setShortcutCustomIcon(shortcut: HomeShortcut, customIcon: String?) {
        shortcutDao.updateCustomIcon(shortcut.packageName, shortcut.shortcutId, shortcut.userSerial, customIcon)
    }

    suspend fun createFolderWithShortcut(
        name: String,
        shortcut: HomeShortcut,
        fallbackName: String,
        placement: FolderPlacement = FolderPlacement.HOME,
        customIcon: String? = null,
    ): Long = database.withTransaction {
        val nextPos = nextHomePosition()
        val folderId = folderDao.insertFolder(
            HomeFolder(
                name = normalizeFolderName(name, fallbackName),
                position = nextPos,
                placement = placement.id,
                customIcon = customIcon,
            )
        )
        folderDao.upsertFolderShortcuts(
            listOf(
                FolderShortcut(
                    folderId = folderId,
                    position = 0,
                    packageName = shortcut.packageName,
                    shortcutId = shortcut.shortcutId,
                    userHandleString = shortcut.userSerial,
                )
            )
        )
        if (placement.isOnHome && shortcut.isOnHome) {
            val nextPlacement = ShortcutPlacement.of(onHome = false, inDrawer = shortcut.isInDrawer)
            shortcutDao.updatePlacement(
                shortcut.packageName,
                shortcut.shortcutId,
                shortcut.userSerial,
                nextPlacement.id,
            )
        }
        folderId
    }

    suspend fun toggleShortcutInFolder(shortcut: HomeShortcut, folderId: Long): Boolean =
        database.withTransaction {
            val folder = folderDao.getFolderById(folderId) ?: return@withTransaction false
            val existing = folderDao.getShortcutsForFolder(folderId)
            val serial = shortcut.userSerial
            if (existing.any { it.shortcutKey == shortcut.shortcutKey }) {
                folderDao.deleteShortcutFromFolder(folderId, shortcut.packageName, shortcut.shortcutId, serial)
                compactFolderShortcutsInTx(folderId)
                pruneOrphanedFolderOnlyShortcutsInTx()
                false
            } else {
                val nextPos = (existing.maxOfOrNull { it.position } ?: -1) + 1
                folderDao.upsertFolderShortcuts(
                    listOf(
                        FolderShortcut(
                            folderId = folderId,
                            position = nextPos,
                            packageName = shortcut.packageName,
                            shortcutId = shortcut.shortcutId,
                            userHandleString = serial,
                        )
                    )
                )
                if (folder.isOnHome && shortcut.isOnHome) {
                    val nextPlacement = ShortcutPlacement.of(onHome = false, inDrawer = shortcut.isInDrawer)
                    shortcutDao.updatePlacement(
                        shortcut.packageName,
                        shortcut.shortcutId,
                        serial,
                        nextPlacement.id,
                    )
                }
                true
            }
        }

    suspend fun setFolderShortcuts(folderId: Long, shortcuts: List<FolderShortcut>) =
        database.withTransaction {
            val folder = folderDao.getFolderById(folderId) ?: return@withTransaction
            val storedByKey = shortcutDao.getAllOnce().associateBy { it.shortcutKey }
            val seen = HashSet<String>(shortcuts.size)
            val normalized = ArrayList<FolderShortcut>(shortcuts.size)
            for (item in shortcuts) {
                val stored = storedByKey[item.shortcutKey] ?: continue
                if (!seen.add(stored.shortcutKey)) continue
                normalized.add(
                    FolderShortcut(
                        folderId = folderId,
                        position = normalized.size,
                        packageName = stored.packageName,
                        shortcutId = stored.shortcutId,
                        userHandleString = stored.userSerial,
                    )
                )
            }
            folderDao.deleteAllShortcutsInFolder(folderId)
            if (normalized.isNotEmpty()) {
                folderDao.upsertFolderShortcuts(normalized)
                if (folder.isOnHome) {
                    for (fs in normalized) {
                        val stored = storedByKey[fs.shortcutKey] ?: continue
                        if (stored.isOnHome) {
                            val nextPlacement = ShortcutPlacement.of(onHome = false, inDrawer = stored.isInDrawer)
                            shortcutDao.updatePlacement(
                                stored.packageName,
                                stored.shortcutId,
                                stored.userSerial,
                                nextPlacement.id,
                            )
                        }
                    }
                }
            }
            pruneOrphanedFolderOnlyShortcutsInTx()
        }

    suspend fun toggleTopLevelFavorite(app: AppInfo) {
        if (app.isPrivateSpace) return
        val userStr = app.userSerialNumber.toString()
        val targetKey = app.appKey
        database.withTransaction {
            val current = favoriteDao.getAllFavoritesOnce()
            val exists = current.any {
                "${it.packageName}|${it.userHandleString.ifBlank { "0" }}" == targetKey
            }
            if (exists) {
                favoriteDao.deleteByPackageAndUser(app.packageName, userStr)
            } else {
                val nextPos = nextHomePosition()
                favoriteDao.insertOrReplace(
                    FavoriteApp(
                        position = nextPos,
                        packageName = app.packageName,
                        activityClassName = app.activityClassName,
                        displayName = app.appLabel,
                        userHandleString = userStr,
                    )
                )
            }
        }
    }

    suspend fun createFolder(
        name: String,
        initialApps: List<AppInfo>,
        fallbackName: String,
        placement: FolderPlacement = FolderPlacement.HOME,
        customIcon: String? = null,
    ): Long {
        val validApps = initialApps
            .asSequence()
            .filterNot { it.isPrivateSpace }
            .distinctBy { it.appKey }
            .toList()
        return database.withTransaction {
            val nextPos = nextHomePosition()
            val folderId = folderDao.insertFolder(
                HomeFolder(
                    name = normalizeFolderName(name, fallbackName),
                    position = nextPos,
                    placement = placement.id,
                    customIcon = customIcon,
                )
            )
            if (validApps.isNotEmpty()) {
                val folderAppRows = validApps.mapIndexed { idx, app ->
                    FolderApp(
                        folderId = folderId,
                        position = idx,
                        packageName = app.packageName,
                        activityClassName = app.activityClassName,
                        displayName = app.appLabel,
                        userHandleString = app.userSerialNumber.toString(),
                    )
                }
                folderDao.upsertFolderApps(folderAppRows)
                if (placement.isOnHome) {
                    validApps.forEach { app ->
                        favoriteDao.deleteByPackageAndUser(app.packageName, app.userSerialNumber.toString())
                    }
                }
            }
            folderId
        }
    }

    suspend fun moveAppToFolder(app: AppInfo, folderId: Long) {
        if (app.isPrivateSpace) return
        val userStr = app.userSerialNumber.toString()
        database.withTransaction {
            val folder = folderDao.getFolderById(folderId) ?: return@withTransaction
            val existing = folderDao.getAppsForFolder(folderId)
            if (existing.none { it.appKey == app.appKey }) {
                val nextPos = (existing.maxOfOrNull { it.position } ?: -1) + 1
                folderDao.upsertFolderApps(
                    listOf(
                        FolderApp(
                            folderId = folderId,
                            position = nextPos,
                            packageName = app.packageName,
                            activityClassName = app.activityClassName,
                            displayName = app.appLabel,
                            userHandleString = userStr,
                        )
                    )
                )
            }
            if (folder.isOnHome) {
                favoriteDao.deleteByPackageAndUser(app.packageName, userStr)
            }
        }
    }

    suspend fun toggleAppInFolder(app: AppInfo, folderId: Long): Boolean {
        if (app.isPrivateSpace) return false
        val userStr = app.userSerialNumber.toString()
        return database.withTransaction {
            val folder = folderDao.getFolderById(folderId) ?: return@withTransaction false
            val existing = folderDao.getAppsForFolder(folderId)
            if (existing.any { it.appKey == app.appKey }) {
                folderDao.deleteAppFromFolder(folderId, app.packageName, userStr)
                compactFolderAppsInTx(folderId)
                false
            } else {
                val nextPos = (existing.maxOfOrNull { it.position } ?: -1) + 1
                folderDao.upsertFolderApps(
                    listOf(
                        FolderApp(
                            folderId = folderId,
                            position = nextPos,
                            packageName = app.packageName,
                            activityClassName = app.activityClassName,
                            displayName = app.appLabel,
                            userHandleString = userStr,
                        )
                    )
                )
                if (folder.isOnHome) {
                    favoriteDao.deleteByPackageAndUser(app.packageName, userStr)
                }
                true
            }
        }
    }

    suspend fun removeAppFromFolder(folderId: Long, packageName: String, userSerialNumber: Long) {
        val userStr = userSerialNumber.toString()
        database.withTransaction {
            folderDao.deleteAppFromFolder(folderId, packageName, userStr)
            compactFolderAppsInTx(folderId)
        }
    }

    suspend fun updateFolder(
        folderId: Long,
        name: String,
        apps: List<FolderApp>,
        fallbackName: String,
        privateKeys: Set<String> = emptySet(),
        placement: FolderPlacement? = null,
        customIcon: String? = null,
    ) {
        database.withTransaction {
            val existing = folderDao.getFolderById(folderId) ?: return@withTransaction
            val effectivePlacement = placement ?: existing.resolvedPlacement
            folderDao.updateFolderName(folderId, normalizeFolderName(name, fallbackName))
            if (placement != null) folderDao.updateFolderPlacement(folderId, placement.id)
            folderDao.updateFolderCustomIcon(folderId, customIcon)

            val seenKeys = HashSet<String>(apps.size)
            val normalized = ArrayList<FolderApp>(apps.size)
            for (item in apps) {
                val userStr = item.userHandleString.ifBlank { "0" }
                val key = "${item.packageName}|$userStr"
                if (key in privateKeys || !seenKeys.add(key)) continue
                normalized.add(
                    item.copy(
                        folderId = folderId,
                        position = normalized.size,
                        userHandleString = userStr,
                    )
                )
            }

            folderDao.deleteAllAppsInFolder(folderId)
            if (normalized.isNotEmpty()) {
                folderDao.upsertFolderApps(normalized)
                if (effectivePlacement.isOnHome) {
                    normalized.forEach { app ->
                        favoriteDao.deleteByPackageAndUser(app.packageName, app.userHandleString)
                    }
                }
            }
        }
    }

    suspend fun setFolderWidget(
        folderId: Long,
        widget: StoredHomeWidget,
    ): FolderWidgetUpdateResult = database.withTransaction {
        val folder = folderDao.getFolderById(folderId)
            ?: return@withTransaction FolderWidgetUpdateResult(applied = false, previousWidgetId = null)
        val previousId = folder.widgetId?.takeIf { it > 0 && it != widget.appWidgetId }
        val heightId = folder.resolvedWidgetHeight.id
        folderDao.updateFolderWidget(
            folderId = folderId,
            widgetId = widget.appWidgetId,
            packageName = widget.packageName,
            userSerial = widget.userSerialNumber,
            widgetHeight = heightId,
        )
        FolderWidgetUpdateResult(applied = true, previousWidgetId = previousId)
    }

    suspend fun clearFolderWidget(folderId: Long): Int? = database.withTransaction {
        val folder = folderDao.getFolderById(folderId) ?: return@withTransaction null
        val previousId = folder.widgetId?.takeIf { it > 0 }
        folderDao.updateFolderWidget(
            folderId = folderId,
            widgetId = null,
            packageName = null,
            userSerial = null,
            widgetHeight = null,
        )
        previousId
    }

    suspend fun setFolderWidgetHeight(folderId: Long, height: WidgetCarouselHeight) {
        folderDao.updateFolderWidgetHeight(folderId, height.id)
    }

    suspend fun deleteFolder(folderId: Long): Int? = database.withTransaction {
        val removedWidgetId = folderDao.getFolderById(folderId)?.widgetId?.takeIf { it > 0 }
        folderDao.deleteAllAppsInFolder(folderId)
        folderDao.deleteAllShortcutsInFolder(folderId)
        folderDao.deleteFolder(folderId)
        pruneOrphanedFolderOnlyShortcutsInTx()
        removedWidgetId
    }

    suspend fun ungroupFolder(folderId: Long, privateKeys: Set<String> = emptySet()): Int? =
        database.withTransaction {
            val allFavs = favoriteDao.getAllFavoritesOnce()
            val allFolders = folderDao.getAllFoldersOnce()
            val target = allFolders.firstOrNull { it.id == folderId } ?: return@withTransaction null
            val removedWidgetId = target.widgetId?.takeIf { it > 0 }
            val contained = folderDao.getAppsForFolder(folderId)
            val containedShortcuts = folderDao.getShortcutsForFolder(folderId)
            val containedShortcutKeys = containedShortcuts.mapTo(HashSet()) { it.shortcutKey }

            val remainingFolders = allFolders.filter { it.id != folderId }
            val existingTopKeys = allFavs.mapTo(HashSet()) {
                "${it.packageName}|${it.userHandleString.ifBlank { "0" }}"
            }

            val expandedFavs = ArrayList<FavoriteApp>(contained.size)
            for (item in contained) {
                val userStr = item.userHandleString.ifBlank { "0" }
                val key = "${item.packageName}|$userStr"
                if (key in privateKeys || !existingTopKeys.add(key)) continue
                expandedFavs.add(
                    FavoriteApp(
                        position = 0,
                        packageName = item.packageName,
                        activityClassName = item.activityClassName,
                        displayName = item.displayName,
                        userHandleString = userStr,
                    )
                )
            }

            val allShortcuts = shortcutDao.getAllOnce()
            val promotedOrder = containedShortcuts
                .sortedBy { it.position }
                .mapNotNull { fs ->
                    allShortcuts.firstOrNull { it.shortcutKey == fs.shortcutKey && it.appKey !in privateKeys }
                }
                .map { existing ->
                    existing.copy(
                        placement = ShortcutPlacement.of(onHome = true, inDrawer = existing.isInDrawer).id,
                    )
                }
            val topShortcuts = allShortcuts.filter { it.isOnHome && it.shortcutKey !in containedShortcutKeys }
            val nonHomeShortcuts = allShortcuts.filter { !it.isOnHome && it.shortcutKey !in containedShortcutKeys }

            val mixed = ArrayList<Pair<Int, Any>>(allFavs.size + allFolders.size + topShortcuts.size + 1)
            allFavs.forEach { mixed.add(it.position to it) }
            remainingFolders.forEach { mixed.add(it.position to it) }
            topShortcuts.forEach { mixed.add(it.position to it) }
            mixed.add(target.position to (expandedFavs + promotedOrder))
            mixed.sortBy { it.first }

            val finalFavs = ArrayList<FavoriteApp>(allFavs.size + expandedFavs.size)
            val finalFolders = ArrayList<Pair<Long, Int>>(remainingFolders.size)
            val finalShortcuts = ArrayList<HomeShortcut>(allShortcuts.size)
            var nextPos = 0
            for ((_, item) in mixed) {
                when (item) {
                    is FavoriteApp -> {
                        finalFavs.add(item.copy(position = nextPos))
                        nextPos += 1
                    }
                    is HomeFolder -> {
                        finalFolders.add(item.id to nextPos)
                        nextPos += 1
                    }
                    is HomeShortcut -> {
                        finalShortcuts.add(item.copy(position = nextPos))
                        nextPos += 1
                    }
                    is List<*> -> {
                        item.forEach { expanded ->
                            when (expanded) {
                                is FavoriteApp -> {
                                    finalFavs.add(expanded.copy(position = nextPos))
                                    nextPos += 1
                                }
                                is HomeShortcut -> {
                                    finalShortcuts.add(expanded.copy(position = nextPos))
                                    nextPos += 1
                                }
                            }
                        }
                    }
                }
            }
            finalShortcuts.addAll(nonHomeShortcuts)

            folderDao.deleteAllAppsInFolder(folderId)
            folderDao.deleteAllShortcutsInFolder(folderId)
            folderDao.deleteFolder(folderId)
            favoriteDao.deleteAll()
            if (finalFavs.isNotEmpty()) {
                favoriteDao.insertAll(finalFavs)
            }
            for ((id, pos) in finalFolders) {
                folderDao.updateFolderPosition(id, pos)
            }
            shortcutDao.deleteAll()
            if (finalShortcuts.isNotEmpty()) {
                shortcutDao.insertAll(finalShortcuts)
            }
            removedWidgetId
        }

    suspend fun saveHomeLayout(
        draft: HomeEditDraft,
        folderFallbackName: String,
        privateKeys: Set<String> = emptySet(),
    ): List<Int> = database.withTransaction {
        // Drawer-only folders never appear in the Home layout draft, so they must survive a save.
        val allExistingFolders = folderDao.getAllFoldersOnce()
        val existingHomeFolders = allExistingFolders.filter { it.isOnHome }
        val existingFolderIds = existingHomeFolders.mapTo(HashSet()) { it.id }
        val keptFolderIds = draft.entries
            .filterIsInstance<HomeEditEntry.Folder>()
            .mapNotNullTo(HashSet()) { if (it.id > 0L) it.id else null }

        val removedIds = existingFolderIds - keptFolderIds
        val removedWidgetIds = existingHomeFolders
            .filter { it.id in removedIds }
            .mapNotNull { it.widgetId?.takeIf { id -> id > 0 } }

        val existingShortcuts = shortcutDao.getAllOnce()
        for (removedId in removedIds) {
            folderDao.deleteAllAppsInFolder(removedId)
            folderDao.deleteAllShortcutsInFolder(removedId)
            folderDao.deleteFolder(removedId)
        }
        val foldersBeforeWrite = folderDao.getAllFoldersOnce().associateBy { it.id }
        val oldHomeFolderShortcutKeys = folderDao.getAllFolderShortcutsOnce()
            .mapNotNullTo(HashSet()) { membership ->
                if (foldersBeforeWrite[membership.folderId]?.isOnHome == true) {
                    membership.shortcutKey
                } else {
                    null
                }
            }

            val newFavorites = ArrayList<FavoriteApp>(draft.entries.size)
            val seenFavKeys = HashSet<String>(draft.entries.size)
            val newShortcuts = ArrayList<HomeShortcut>()
            val seenShortcutKeys = HashSet<String>()

            draft.entries.forEachIndexed { index, entry ->
                when (entry) {
                    is HomeEditEntry.App -> {
                        val userStr = entry.favorite.userHandleString.ifBlank { "0" }
                        val key = "${entry.favorite.packageName}|$userStr"
                        if (key !in privateKeys && seenFavKeys.add(key)) {
                            newFavorites.add(
                                entry.favorite.copy(
                                    position = index,
                                    userHandleString = userStr,
                                )
                            )
                        }
                    }
                    is HomeEditEntry.Folder -> {
                        val cleanName = normalizeFolderName(entry.name, folderFallbackName)
                        val placement = entry.resolvedPlacement
                        val persistedId = if (entry.id <= 0L) {
                            folderDao.insertFolder(
                                HomeFolder(
                                    name = cleanName,
                                    position = index,
                                    placement = placement.id,
                                    customIcon = entry.customIcon,
                                )
                            )
                        } else {
                            folderDao.updateFolderName(entry.id, cleanName)
                            folderDao.updateFolderPosition(entry.id, index)
                            folderDao.updateFolderPlacement(entry.id, placement.id)
                            folderDao.updateFolderCustomIcon(entry.id, entry.customIcon)
                            entry.id
                        }
                        val rawApps = draft.folderApps[entry.id].orEmpty()
                        val seenInFolder = HashSet<String>(rawApps.size)
                        val normalizedApps = ArrayList<FolderApp>(rawApps.size)
                        for (appItem in rawApps) {
                            val userStr = appItem.userHandleString.ifBlank { "0" }
                            val key = "${appItem.packageName}|$userStr"
                            if (key in privateKeys || !seenInFolder.add(key)) continue
                            normalizedApps.add(
                                appItem.copy(
                                    folderId = persistedId,
                                    position = normalizedApps.size,
                                    userHandleString = userStr,
                                )
                            )
                        }
                        folderDao.deleteAllAppsInFolder(persistedId)
                        if (normalizedApps.isNotEmpty()) {
                            folderDao.upsertFolderApps(normalizedApps)
                        }
                        // Null keeps memberships of drafts built without them (legacy callers).
                        val rawFolderShortcuts = draft.folderShortcuts?.get(entry.id)
                        if (rawFolderShortcuts != null) {
                            val seenShortcuts = HashSet<String>(rawFolderShortcuts.size)
                            val normalizedShortcuts = ArrayList<FolderShortcut>(rawFolderShortcuts.size)
                            for (fs in rawFolderShortcuts.sortedBy { it.position }) {
                                val serial = fs.userSerial
                                if (fs.shortcutId.isBlank() || "${fs.packageName}|$serial" in privateKeys) continue
                                if (!seenShortcuts.add(fs.shortcutKey)) continue
                                normalizedShortcuts.add(
                                    fs.copy(
                                        folderId = persistedId,
                                        position = normalizedShortcuts.size,
                                        userHandleString = serial,
                                    )
                                )
                            }
                            folderDao.deleteAllShortcutsInFolder(persistedId)
                            if (normalizedShortcuts.isNotEmpty()) {
                                folderDao.upsertFolderShortcuts(normalizedShortcuts)
                            }
                        }
                    }
                    is HomeEditEntry.Shortcut -> {
                        val shortcut = entry.shortcut
                        if (shortcut.appKey !in privateKeys && seenShortcutKeys.add(shortcut.shortcutKey)) {
                            newShortcuts.add(
                                shortcut.copy(
                                    position = index,
                                    userHandleString = shortcut.userSerial,
                                    placement = ShortcutPlacement.of(
                                        onHome = true,
                                        inDrawer = shortcut.isInDrawer,
                                    ).id,
                                )
                            )
                        }
                    }
                }
            }

            // Read membership after the writes above. A pre-write snapshot misses a shortcut
            // that was just dropped into a folder, and deleteAll() would unpin it.
            val foldersAfterWrite = folderDao.getAllFoldersOnce().associateBy { it.id }
            val membershipsAfterWrite = folderDao.getAllFolderShortcutsOnce()
            val homeFolderShortcutKeys = HashSet<String>()
            val anyFolderShortcutKeys = HashSet<String>(membershipsAfterWrite.size)
            for (membership in membershipsAfterWrite) {
                anyFolderShortcutKeys.add(membership.shortcutKey)
                if (foldersAfterWrite[membership.folderId]?.isOnHome == true) {
                    homeFolderShortcutKeys.add(membership.shortcutKey)
                }
            }
            var restoredPosition = draft.entries.size
            for (existing in existingShortcuts) {
                if (existing.appKey in privateKeys) continue
                if (existing.shortcutKey in seenShortcutKeys) continue
                val inHomeFolder = existing.shortcutKey in homeFolderShortcutKeys
                val leftHomeFolder = existing.shortcutKey in oldHomeFolderShortcutKeys && !inHomeFolder
                val kept = when {
                    inHomeFolder -> existing.copy(
                        placement = ShortcutPlacement.of(
                            onHome = false,
                            inDrawer = existing.isInDrawer,
                        ).id,
                        userHandleString = existing.userSerial,
                    )
                    leftHomeFolder -> {
                        val restored = existing.copy(
                            position = restoredPosition,
                            placement = ShortcutPlacement.of(
                                onHome = true,
                                inDrawer = existing.isInDrawer,
                            ).id,
                            userHandleString = existing.userSerial,
                        )
                        restoredPosition += 1
                        restored
                    }
                    existing.isInDrawer -> existing.copy(
                        placement = ShortcutPlacement.DRAWER.id,
                        userHandleString = existing.userSerial,
                    )
                    existing.shortcutKey in anyFolderShortcutKeys -> existing.copy(
                        placement = ShortcutPlacement.FOLDER_ONLY.id,
                        userHandleString = existing.userSerial,
                    )
                    else -> null
                }
                if (kept != null) newShortcuts.add(kept)
            }

            favoriteDao.deleteAll()
            if (newFavorites.isNotEmpty()) {
                favoriteDao.insertAll(newFavorites)
            }
            shortcutDao.deleteAll()
            if (newShortcuts.isNotEmpty()) {
                shortcutDao.insertAll(newShortcuts)
            }
            removedWidgetIds
        }

    /** Replaces the whole Home (favorites and folders) with a restored backup, in one transaction. */
    suspend fun replaceHomeLayout(
        favorites: List<FavoriteApp>,
        folders: List<RestoredFolder>,
    ): List<Int> = database.withTransaction {
        val removedWidgetIds = folderDao.getAllFoldersOnce()
            .mapNotNull { it.widgetId?.takeIf { id -> id > 0 } }
        folderDao.deleteAllFolderApps()
        folderDao.deleteAllFolderShortcuts()
        folderDao.deleteAllFolders()
            favoriteDao.deleteAll()
            if (favorites.isNotEmpty()) favoriteDao.insertAll(favorites)
            for (folder in folders) {
                val folderId = folderDao.insertFolder(
                    HomeFolder(
                        name = folder.name,
                        position = folder.position,
                        placement = folder.placement,
                        customIcon = folder.customIcon,
                    )
                )
                if (folder.apps.isNotEmpty()) {
                    folderDao.upsertFolderApps(folder.apps.map { it.copy(folderId = folderId) })
                }
            }
            // Backups do not carry shortcuts: keep the current ones, after the restored items.
            // Promote folder-only shortcuts to Home so none are orphaned by replaced folders.
            val shortcuts = shortcutDao.getAllOnce()
            if (shortcuts.isNotEmpty()) {
                val firstFree = maxOf(
                    favorites.maxOfOrNull { it.position } ?: -1,
                    folders.maxOfOrNull { it.position } ?: -1,
                ) + 1
                shortcutDao.deleteAll()
                shortcutDao.insertAll(
                    shortcuts.mapIndexed { idx, shortcut ->
                        val promotedPlacement = if (shortcut.resolvedPlacement == ShortcutPlacement.FOLDER_ONLY) {
                            ShortcutPlacement.HOME.id
                        } else {
                            shortcut.placement
                        }
                        shortcut.copy(position = firstFree + idx, placement = promotedPlacement)
                    }
                )
            }
            removedWidgetIds
        }

    suspend fun pruneRemovedApp(
        packageName: String,
        userSerialNumber: Long,
        isProfilePaused: Boolean,
    ) {
        if (isProfilePaused) return
        val userStr = userSerialNumber.toString()
        database.withTransaction {
            folderDao.deleteAppsByPackageAndUser(packageName, userStr)
            folderDao.deleteShortcutsByPackageAndUser(packageName, userStr)
            favoriteDao.deleteByPackageAndUser(packageName, userStr)
            shortcutDao.deleteByPackageAndUser(packageName, userStr)
        }
    }

    private suspend fun compactFolderAppsInTx(folderId: Long) {
        val remaining = folderDao.getAppsForFolder(folderId)
            .sortedBy { it.position }
            .mapIndexed { idx, app -> app.copy(position = idx) }
        folderDao.deleteAllAppsInFolder(folderId)
        if (remaining.isNotEmpty()) {
            folderDao.upsertFolderApps(remaining)
        }
    }

    private suspend fun compactFolderShortcutsInTx(folderId: Long) {
        val remaining = folderDao.getShortcutsForFolder(folderId)
            .sortedBy { it.position }
            .mapIndexed { idx, shortcut -> shortcut.copy(position = idx) }
        folderDao.deleteAllShortcutsInFolder(folderId)
        if (remaining.isNotEmpty()) {
            folderDao.upsertFolderShortcuts(remaining)
        }
    }

    private suspend fun pruneOrphanedFolderOnlyShortcutsInTx() {
        val referenced = folderDao.getAllFolderShortcutsOnce()
            .mapTo(HashSet()) { it.shortcutKey }
        for (shortcut in shortcutDao.getAllOnce()) {
            if (shortcut.resolvedPlacement == ShortcutPlacement.FOLDER_ONLY && shortcut.shortcutKey !in referenced) {
                shortcutDao.delete(shortcut.packageName, shortcut.shortcutId, shortcut.userSerial)
            }
        }
    }
}

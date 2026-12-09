package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.bonfiglioalessio.openlauncher.data.notification.AppNotificationPreview

const val MAX_FOLDER_NAME_LENGTH = 24

@Immutable
@Entity(tableName = "home_folders")
data class HomeFolder(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val position: Int,
)

@Immutable
@Entity(
    tableName = "folder_apps",
    primaryKeys = ["folderId", "packageName", "userHandleString"],
    indices = [Index(value = ["folderId"])],
)
data class FolderApp(
    val folderId: Long,
    val position: Int,
    val packageName: String,
    val activityClassName: String? = null,
    val displayName: String,
    val userHandleString: String = "0",
) {
    val appKey: String get() = "$packageName|${userHandleString.ifBlank { "0" }}"
}

@Immutable
sealed interface HomeEntry {
    val position: Int
    val stableKey: String

    @Immutable
    data class App(
        override val position: Int,
        val appInfo: AppInfo,
    ) : HomeEntry {
        override val stableKey: String get() = "app:${appInfo.appKey}"
    }

    @Immutable
    data class Folder(
        val id: Long,
        val name: String,
        override val position: Int,
        val apps: List<AppInfo>,
        val totalStoredCount: Int,
    ) : HomeEntry {
        override val stableKey: String get() = "folder:$id"
    }
}

fun normalizeFolderName(raw: String, fallback: String): String =
    raw.trim()
        .take(MAX_FOLDER_NAME_LENGTH)
        .trim()
        .ifEmpty { fallback.take(MAX_FOLDER_NAME_LENGTH).ifEmpty { "Folder" } }

private fun resolveAppForPersistedKey(
    packageName: String,
    userHandleString: String,
    appsByKey: Map<String, AppInfo>,
    personalByPackage: Map<String, AppInfo>,
): AppInfo? {
    val normalizedSerial = userHandleString.ifBlank { "0" }
    val key = "$packageName|$normalizedSerial"
    return appsByKey[key]
        ?: if (normalizedSerial == "0") personalByPackage[packageName] else null
}

fun buildHomeEntries(
    favorites: List<FavoriteApp>,
    folders: List<HomeFolder>,
    folderApps: List<FolderApp>,
    allApps: List<AppInfo>,
): List<HomeEntry> {
    val appsByKey = HashMap<String, AppInfo>(allApps.size)
    val personalByPackage = HashMap<String, AppInfo>(allApps.size)
    for (app in allApps) {
        if (app.isPrivateSpace || app.isProfilePaused) continue
        appsByKey[app.appKey] = app
        if (app.userSerialNumber == 0L) {
            personalByPackage.putIfAbsent(app.packageName, app)
        }
    }

    val seenFavKeys = HashSet<String>(favorites.size)
    val topLevelApps = ArrayList<HomeEntry>(favorites.size)
    for (fav in favorites) {
        val resolved = resolveAppForPersistedKey(
            packageName = fav.packageName,
            userHandleString = fav.userHandleString,
            appsByKey = appsByKey,
            personalByPackage = personalByPackage,
        ) ?: continue
        if (!seenFavKeys.add(resolved.appKey)) continue
        topLevelApps.add(HomeEntry.App(position = fav.position, appInfo = resolved))
    }

    val groupedFolderApps = folderApps
        .sortedBy { it.position }
        .groupBy { it.folderId }

    val folderEntries = folders.map { folder ->
        val rawFolderApps = groupedFolderApps[folder.id].orEmpty()
        val seenInFolder = HashSet<String>(rawFolderApps.size)
        val resolvedInFolder = ArrayList<AppInfo>(rawFolderApps.size)
        for (entry in rawFolderApps) {
            val resolved = resolveAppForPersistedKey(
                packageName = entry.packageName,
                userHandleString = entry.userHandleString,
                appsByKey = appsByKey,
                personalByPackage = personalByPackage,
            ) ?: continue
            if (seenInFolder.add(resolved.appKey)) {
                resolvedInFolder.add(resolved)
            }
        }
        HomeEntry.Folder(
            id = folder.id,
            name = folder.name,
            position = folder.position,
            apps = resolvedInFolder,
            totalStoredCount = rawFolderApps.size,
        )
    }

    return (topLevelApps + folderEntries).sortedWith(
        compareBy<HomeEntry> { it.position }
            .thenBy { if (it is HomeEntry.App) 0 else 1 }
            .thenBy { it.stableKey }
    )
}

fun aggregateFolderNotifications(
    folderApps: List<AppInfo>,
    previews: Map<String, AppNotificationPreview>,
    showPreviews: Boolean,
): Int {
    if (!showPreviews || folderApps.isEmpty() || previews.isEmpty()) return 0
    var total = 0
    for (app in folderApps) {
        total += previews[app.appKey]?.count ?: 0
    }
    return total
}

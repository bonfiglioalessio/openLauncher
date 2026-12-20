package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.bonfiglioalessio.openlauncher.data.notification.AppNotificationPreview

const val MAX_FOLDER_NAME_LENGTH = 24

/** Where a folder is shown: on Home, in the app drawer, or both. */
enum class FolderPlacement(val id: String) {
    HOME("home"),
    DRAWER("drawer"),
    BOTH("both");

    val isOnHome: Boolean get() = this != DRAWER
    val isInDrawer: Boolean get() = this != HOME

    companion object {
        fun fromId(id: String?): FolderPlacement =
            entries.firstOrNull { it.id == id?.trim() } ?: HOME
    }
}

/** How folders placed in the drawer are listed. */
enum class DrawerFoldersMode(val id: String) {
    /** Each folder sits in the A–Z list under its own name, between the apps. */
    SORTED("sorted"),

    /** Folders are collected in their own section above the Work profile. */
    SECTION("section");

    companion object {
        fun fromId(id: String?): DrawerFoldersMode =
            entries.firstOrNull { it.id == id?.trim() } ?: SORTED
    }
}

/** How folder icons are drawn: on the rounded card or as a bare icon with no backdrop or border. */
enum class FolderIconStyle(val id: String) {
    CARD("card"),
    BARE("bare");

    companion object {
        fun fromId(id: String?): FolderIconStyle =
            entries.firstOrNull { it.id == id?.trim() } ?: CARD
    }
}

/** How a folder opens when tapped: bottom sheet or centered popup window. */
enum class FolderOpenStyle(val id: String) {
    BOTTOM_SHEET("bottom_sheet"),
    POPUP("popup");

    companion object {
        fun fromId(id: String?): FolderOpenStyle =
            entries.firstOrNull { it.id == id?.trim() } ?: BOTTOM_SHEET
    }
}

@Immutable
@Entity(tableName = "home_folders")
data class HomeFolder(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val position: Int,
    val placement: String = FolderPlacement.HOME.id,
    /** Optional [AppIconOverride] id for the folder icon; null shows the app preview. */
    val customIcon: String? = null,
    val widgetId: Int? = null,
    val widgetPackageName: String? = null,
    val widgetUserSerial: Long? = null,
    val widgetHeight: String? = null,
) {
    val resolvedPlacement: FolderPlacement get() = FolderPlacement.fromId(placement)

    val isOnHome: Boolean get() = resolvedPlacement.isOnHome

    val isInDrawer: Boolean get() = resolvedPlacement.isInDrawer

    val storedWidget: StoredHomeWidget?
        get() {
            val id = widgetId ?: return null
            val pkg = widgetPackageName?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val serial = widgetUserSerial ?: return null
            if (id <= 0 || serial < 0L) return null
            return StoredHomeWidget(
                appWidgetId = id,
                packageName = pkg,
                userSerialNumber = serial,
            )
        }

    val resolvedWidgetHeight: WidgetCarouselHeight
        get() = WidgetCarouselHeight.fromId(widgetHeight)
}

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
        val customIcon: String? = null,
        val widget: StoredHomeWidget? = null,
        val widgetHeight: WidgetCarouselHeight = WidgetCarouselHeight.MEDIUM,
    ) : HomeEntry {
        override val stableKey: String get() = "folder:$id"
    }

    /** An app shortcut on Home; [app] is the installed app that owns it. */
    @Immutable
    data class Shortcut(
        override val position: Int,
        val shortcut: HomeShortcut,
        val app: AppInfo,
        val label: String,
        val isEnabled: Boolean = true,
        val disabledMessage: String? = null,
    ) : HomeEntry {
        override val stableKey: String get() = "shortcut:${shortcut.shortcutKey}"
    }
}

private fun HomeEntry.typeOrder(): Int = when (this) {
    is HomeEntry.App -> 0
    is HomeEntry.Shortcut -> 1
    is HomeEntry.Folder -> 2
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

/**
 * Resolves every given folder and its stored apps against the installed apps, keeping stored
 * order. Paused/absent/Private Space apps are skipped. Shared by Home and the app drawer.
 */
fun buildFolderEntries(
    folders: List<HomeFolder>,
    folderApps: List<FolderApp>,
    allApps: List<AppInfo>,
): List<HomeEntry.Folder> {
    val appsByKey = HashMap<String, AppInfo>(allApps.size)
    val personalByPackage = HashMap<String, AppInfo>(allApps.size)
    for (app in allApps) {
        if (app.isPrivateSpace || app.isProfilePaused) continue
        appsByKey[app.appKey] = app
        if (app.userSerialNumber == 0L) {
            personalByPackage.putIfAbsent(app.packageName, app)
        }
    }

    val groupedFolderApps = folderApps
        .sortedBy { it.position }
        .groupBy { it.folderId }

    return folders.map { folder ->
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
            customIcon = folder.customIcon,
            widget = folder.storedWidget,
            widgetHeight = folder.resolvedWidgetHeight,
        )
    }
}

fun buildHomeEntries(
    favorites: List<FavoriteApp>,
    folders: List<HomeFolder>,
    folderApps: List<FolderApp>,
    allApps: List<AppInfo>,
    shortcuts: List<HomeShortcut> = emptyList(),
    /** Shortcuts the system still knows, by [HomeShortcut.shortcutKey]; null when it cannot be asked. */
    liveShortcuts: Map<String, LiveShortcut>? = null,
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

    val folderEntries = buildFolderEntries(
        folders = folders.filter { it.isOnHome },
        folderApps = folderApps,
        allApps = allApps,
    )

    val seenShortcutKeys = HashSet<String>(shortcuts.size)
    val shortcutEntries = ArrayList<HomeEntry>(shortcuts.size)
    for (shortcut in shortcuts) {
        // The owning app must be installed and usable (not paused, not Private Space).
        val app = resolveAppForPersistedKey(
            packageName = shortcut.packageName,
            userHandleString = shortcut.userHandleString,
            appsByKey = appsByKey,
            personalByPackage = personalByPackage,
        ) ?: continue
        val key = shortcut.shortcutKey
        if (!seenShortcutKeys.add(key)) continue
        val live = if (liveShortcuts != null) liveShortcuts[key] ?: continue else null
        shortcutEntries.add(
            HomeEntry.Shortcut(
                position = shortcut.position,
                shortcut = shortcut,
                app = app,
                label = live?.label?.takeIf { it.isNotBlank() } ?: shortcut.label,
                isEnabled = live?.isEnabled ?: true,
                disabledMessage = live?.disabledMessage,
            )
        )
    }

    return (topLevelApps + shortcutEntries + folderEntries).sortedWith(
        compareBy<HomeEntry> { it.position }
            .thenBy { it.typeOrder() }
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

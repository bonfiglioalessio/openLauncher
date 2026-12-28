package io.github.bonfiglioalessio.openlauncher.data.repository

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.LiveShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.SearchShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.ShortcutPlacement
import io.github.bonfiglioalessio.openlauncher.util.AppLogger
import io.github.bonfiglioalessio.openlauncher.util.ShortcutIconCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** Outcome of a request to put a shortcut on Home. */
enum class PinShortcutResult { ADDED, REMOVED, ALREADY_ON_HOME, PRIVATE_SPACE, FAILED }

/**
 * App shortcuts placed on Home.
 *
 * The rows live in Room (`home_shortcuts`, through [HomeFolderRepository]); this class talks to
 * [LauncherApps]: it reads the live label and state, launches shortcuts, accepts pin requests,
 * and keeps the system's pinned set equal to the stored rows, so removing a shortcut from Home
 * also unpins it. All of it needs OpenLauncher to be the default launcher
 * ([LauncherApps.hasShortcutHostPermission]); without it the stored rows stay untouched.
 */
@Singleton
class HomeShortcutRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val homeFolderRepository: HomeFolderRepository,
    private val appRepository: AppRepository,
) {
    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pinSyncMutex = Mutex()

    private val _changes = MutableStateFlow(0)

    /** Ticks whenever an app updates its shortcuts or a package changes. */
    val changes: StateFlow<Int> = _changes.asStateFlow()

    val shortcuts: Flow<List<HomeShortcut>> = homeFolderRepository.observeHomeShortcuts()

    private val callback = object : LauncherApps.Callback() {
        override fun onShortcutsChanged(packageName: String, shortcuts: MutableList<ShortcutInfo>, user: UserHandle) {
            ShortcutIconCache.evictPackage(packageName)
            _changes.update { it + 1 }
        }

        override fun onPackageRemoved(packageName: String, user: UserHandle) = packageChanged(packageName)
        override fun onPackageAdded(packageName: String, user: UserHandle) = packageChanged(packageName)
        override fun onPackageChanged(packageName: String, user: UserHandle) = packageChanged(packageName)
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
            packageNames.forEach(::packageChanged)
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
            packageNames.forEach(::packageChanged)
    }

    init {
        runCatching { launcherApps.registerCallback(callback, Handler(Looper.getMainLooper())) }
        // Removing a row (Home editor, uninstall, restore...) also unpins the shortcut. Only row
        // changes trigger it: a shortcut an app asked to pin exists only while pinned, so syncing on
        // the system's own change callback could unpin it before its row is written.
        scope.launch {
            shortcuts.distinctUntilChanged().collectLatest { rows ->
                pinSyncMutex.withLock { syncPinnedShortcuts(rows) }
            }
        }
    }

    private fun packageChanged(packageName: String) {
        ShortcutIconCache.evictPackage(packageName)
        _changes.update { it + 1 }
    }

    fun hasHostPermission(): Boolean =
        runCatching { launcherApps.hasShortcutHostPermission() }.getOrDefault(false)

    private fun userForSerial(serial: String): UserHandle? =
        serial.toLongOrNull()?.let { runCatching { userManager.getUserForSerialNumber(it) }.getOrNull() }

    /**
     * Live label and state of each stored shortcut, by [HomeShortcut.shortcutKey]. Shortcuts the
     * owning app has deleted are missing. Returns null when the system cannot be asked.
     */
    suspend fun liveShortcuts(rows: List<HomeShortcut>): Map<String, LiveShortcut>? = withContext(Dispatchers.IO) {
        if (rows.isEmpty()) return@withContext emptyMap()
        if (!hasHostPermission()) return@withContext null
        val result = HashMap<String, LiveShortcut>(rows.size)
        for ((group, groupRows) in rows.groupBy { it.packageName to it.userSerial }) {
            val (packageName, serial) = group
            val user = userForSerial(serial)
            val infos = if (user == null) {
                null
            } else {
                runCatching {
                    launcherApps.getShortcuts(
                        LauncherApps.ShortcutQuery()
                            .setPackage(packageName)
                            .setShortcutIds(groupRows.map { it.shortcutId })
                            .setQueryFlags(ALL_SHORTCUT_FLAGS),
                        user,
                    ).orEmpty()
                }.getOrNull()
            }
            if (infos == null) {
                // Locked or unknown profile: keep showing what was stored.
                groupRows.forEach { result[it.shortcutKey] = LiveShortcut(label = it.label) }
                continue
            }
            val infosById = infos.associateBy { it.id }
            for (row in groupRows) {
                val info = infosById[row.shortcutId] ?: continue
                result[row.shortcutKey] = LiveShortcut(
                    label = info.displayLabel() ?: row.label,
                    isEnabled = info.isEnabled,
                    disabledMessage = info.disabledMessage?.toString()?.takeIf { it.isNotBlank() },
                )
            }
        }
        result
    }

    /**
     * Every enabled shortcut of [apps] that Search can offer: the ones apps publish (manifest and
     * dynamic) plus the ones on Home. One query per profile; Private Space and apps missing from
     * [apps] (hidden, uninstalled) are left out. Empty when OpenLauncher is not the default launcher.
     */
    suspend fun searchableShortcuts(apps: List<AppInfo>): List<SearchShortcut> = withContext(Dispatchers.IO) {
        if (apps.isEmpty() || !hasHostPermission()) return@withContext emptyList()
        val appsByKey = HashMap<String, AppInfo>(apps.size)
        for (app in apps) {
            if (!app.isPrivateSpace) appsByKey.putIfAbsent(app.appKey, app)
        }
        val privateSerials = appRepository.privateProfileSerials()
        val profiles = runCatching { launcherApps.profiles }.getOrDefault(emptyList())
        val result = ArrayList<SearchShortcut>()
        val seen = HashSet<String>()
        val seenLabels = HashSet<Pair<String, String>>()
        for (profile in profiles) {
            val serial = runCatching { userManager.getSerialNumberForUser(profile) }.getOrDefault(-1L)
            if (serial < 0L || serial in privateSerials) continue
            // A paused or locked profile throws or returns nothing: skip it.
            val infos = runCatching {
                launcherApps.getShortcuts(LauncherApps.ShortcutQuery().setQueryFlags(ALL_SHORTCUT_FLAGS), profile)
                    .orEmpty()
            }.getOrNull() ?: continue
            val orderedInfos = infos.sortedWith(
                compareBy<ShortcutInfo> { !it.isPinned }
                    .thenBy { !it.isDynamic }
                    .thenBy { it.rank },
            )
            for (info in orderedInfos) {
                if (!info.isEnabled) continue
                val app = appsByKey["${info.`package`}|$serial"] ?: continue
                val label = info.displayLabel() ?: continue
                val shortcut = SearchShortcut(
                    shortcutId = info.id,
                    label = label,
                    longLabel = info.longLabel?.toString()?.trim()?.takeIf { it.isNotEmpty() && it != label },
                    app = app,
                )
                if (!seenLabels.add(app.appKey to shortcut.normalizedLabel)) continue
                if (seen.add(shortcut.key)) result.add(shortcut)
            }
        }
        result
    }

    /** Starts a shortcut found in Search; false when the system refused. */
    fun launch(shortcut: SearchShortcut): Boolean =
        runCatching {
            launcherApps.startShortcut(shortcut.packageName, shortcut.shortcutId, null, null, shortcut.app.userHandle)
        }.onFailure { AppLogger.e(TAG, "startShortcut failed: ${shortcut.packageName}", it) }
            .isSuccess

    /** Puts a shortcut listed in the long-press menu on Home, or takes it off Home when it is there. */
    suspend fun toggleOnHome(app: AppInfo, info: ShortcutInfo): PinShortcutResult {
        if (app.isPrivateSpace) return PinShortcutResult.PRIVATE_SPACE
        val serial = app.userSerialNumber.toString()
        val added = homeFolderRepository.addHomeShortcut(
            HomeShortcut(
                position = 0,
                packageName = info.`package`,
                shortcutId = info.id,
                label = info.displayLabel().orEmpty(),
                userHandleString = serial,
                placement = ShortcutPlacement.HOME.id,
            )
        )
        if (!added) {
            homeFolderRepository.setShortcutPlacement(
                shortcut = HomeShortcut(
                    position = 0,
                    packageName = info.`package`,
                    shortcutId = info.id,
                    label = info.displayLabel().orEmpty(),
                    userHandleString = serial,
                ),
                onHome = false,
                inDrawer = false,
            )
            return PinShortcutResult.REMOVED
        }
        return PinShortcutResult.ADDED
    }

    suspend fun remove(shortcut: HomeShortcut) {
        homeFolderRepository.deleteShortcutCompletely(shortcut)
    }

    /**
     * Accepts a pin request from an app (`ShortcutManager.requestPinShortcut`) or from a shortcut
     * creation screen, and stores the shortcut at [placement]. The caller asked the user first.
     */
    suspend fun acceptPinRequest(
        request: LauncherApps.PinItemRequest,
        placement: ShortcutPlacement = ShortcutPlacement.HOME,
    ): PinShortcutResult = withContext(Dispatchers.IO) {
        if (request.requestType != LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT || !request.isValid) {
            return@withContext PinShortcutResult.FAILED
        }
        val info = request.shortcutInfo ?: return@withContext PinShortcutResult.FAILED
        val serial = runCatching { userManager.getSerialNumberForUser(info.userHandle) }.getOrDefault(-1L)
        if (serial < 0L) return@withContext PinShortcutResult.FAILED
        // Private Space data is never persisted.
        if (serial in appRepository.privateProfileSerials()) return@withContext PinShortcutResult.PRIVATE_SPACE
        pinSyncMutex.withLock {
            // Store the row before accepting, so a pinned-set sync never sees the new pin without it.
            val added = homeFolderRepository.addHomeShortcut(
                HomeShortcut(
                    position = 0,
                    packageName = info.`package`,
                    shortcutId = info.id,
                    label = info.displayLabel().orEmpty(),
                    userHandleString = serial.toString(),
                    placement = placement.id,
                )
            )
            if (!added) return@withLock PinShortcutResult.ALREADY_ON_HOME
            val accepted = runCatching { request.accept() }
                .onFailure { AppLogger.e(TAG, "accept pin request failed: ${info.`package`}", it) }
                .getOrDefault(false)
            if (!accepted) {
                homeFolderRepository.removeHomeShortcut(info.`package`, info.id, serial.toString())
                return@withLock PinShortcutResult.FAILED
            }
            PinShortcutResult.ADDED
        }
    }

    fun launch(shortcut: HomeShortcut, user: UserHandle): Boolean =
        runCatching {
            launcherApps.startShortcut(shortcut.packageName, shortcut.shortcutId, null, null, user)
        }.onFailure { AppLogger.e(TAG, "startShortcut failed: ${shortcut.packageName}", it) }
            .isSuccess

    /**
     * Makes the shortcuts this launcher has pinned match [rows]: pins stored ones and unpins the
     * ones no longer on Home. Profiles that are locked or paused are left as they are.
     */
    private fun syncPinnedShortcuts(rows: List<HomeShortcut>) {
        if (!hasHostPermission()) return
        val desiredByUser = rows.groupBy { it.userSerial }
        val privateSerials = appRepository.privateProfileSerials()
        val profiles = runCatching { launcherApps.profiles }.getOrDefault(emptyList())
        for (profile in profiles) {
            val serial = runCatching { userManager.getSerialNumberForUser(profile) }.getOrDefault(-1L)
            if (serial < 0L || serial in privateSerials) continue
            val pinned = runCatching {
                launcherApps.getShortcuts(
                    LauncherApps.ShortcutQuery().setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED),
                    profile,
                ).orEmpty()
            }.getOrNull() ?: continue
            val pinnedByPackage = pinned.groupBy({ it.`package` }, { it.id }).mapValues { it.value.toSet() }
            val desiredByPackage = desiredByUser[serial.toString()].orEmpty()
                .groupBy({ it.packageName }, { it.shortcutId })
                .mapValues { it.value.toSet() }
            for (packageName in pinnedByPackage.keys + desiredByPackage.keys) {
                val desired = desiredByPackage[packageName].orEmpty()
                if (desired == pinnedByPackage[packageName].orEmpty()) continue
                runCatching { launcherApps.pinShortcuts(packageName, desired.toList(), profile) }
                    .onFailure { AppLogger.e(TAG, "pinShortcuts failed: $packageName", it) }
            }
        }
    }

    private companion object {
        const val TAG = "HomeShortcuts"
        const val ALL_SHORTCUT_FLAGS = LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED or
            LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
            LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
    }
}

internal fun ShortcutInfo.displayLabel(): String? =
    (shortLabel ?: longLabel)?.toString()?.trim()?.takeIf { it.isNotEmpty() }

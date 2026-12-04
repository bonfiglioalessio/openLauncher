package io.github.bonfiglioalessio.openlauncher.data.repository

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import android.os.SystemClock
import android.os.UserHandle
import android.os.UserManager
import androidx.core.content.ContextCompat
import io.github.bonfiglioalessio.openlauncher.data.db.FavoriteDao
import io.github.bonfiglioalessio.openlauncher.data.db.SearchHistoryDao
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.util.AppIconCache
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Determines whether a [UserHandle] belongs to an Android Work Profile (managed profile).
 * On Android 15+ (API 35+), uses `LauncherUserInfo.userType` so Private Space and Clone profiles
 * stay distinct from Work Profiles; on API 26–34 any secondary profile is treated as Work.
 */
internal fun resolveIsWorkProfile(
    isPrimaryProfile: Boolean,
    userType: String?,
): Boolean {
    if (isPrimaryProfile) return false
    return when (userType) {
        null -> true
        "android.os.usertype.profile.MANAGED" -> true
        else -> false
    }
}

/**
 * Keeps primary and Work Profile apps loaded even while the Work Profile is paused
 * (so fuzzy search can still surface them dimmed), while hiding other paused secondary
 * profiles (such as a locked Private Space).
 */
internal fun shouldIncludeProfile(
    isPrimaryProfile: Boolean,
    isWorkProfile: Boolean,
    isQuietModeEnabled: Boolean,
): Boolean = isPrimaryProfile || isWorkProfile || !isQuietModeEnabled

@Singleton
class AppRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val favoriteDao: FavoriteDao,
    private val searchHistoryDao: SearchHistoryDao,
) {
    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val callbackThread = HandlerThread("AppRepositoryCallbacks").also { it.start() }
    private val callbackHandler = Handler(callbackThread.looper)
    private val listLock = Any()

    @Volatile
    private var isCallbackRegistered = false

    @Volatile
    private var lastRefreshElapsedMs: Long = 0L

    private val _appList = MutableStateFlow<List<AppInfo>>(emptyList())
    val appList: StateFlow<List<AppInfo>> = _appList.asStateFlow()

    private fun isProfileQuiet(profile: UserHandle): Boolean {
        if (profile == Process.myUserHandle()) return false
        return runCatching { userManager.isQuietModeEnabled(profile) }.getOrDefault(false)
    }

    private fun isWorkProfile(profile: UserHandle): Boolean {
        if (profile == Process.myUserHandle()) return false
        val userType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            runCatching { launcherApps.getLauncherUserInfo(profile)?.userType }.getOrNull()
        } else {
            null
        }
        return resolveIsWorkProfile(isPrimaryProfile = false, userType = userType)
    }

    private fun toAppInfo(
        activity: LauncherActivityInfo,
        profile: UserHandle,
        serial: Long,
        workProfile: Boolean,
        profilePaused: Boolean,
    ): AppInfo {
        val label = activity.label.toString()
        val isSystem = (activity.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        return AppInfo(
            appLabel = label,
            packageName = activity.applicationInfo.packageName,
            activityClassName = activity.componentName.className,
            userHandle = profile,
            userSerialNumber = serial,
            firstInstallTime = activity.firstInstallTime,
            isSystemApp = isSystem,
            isWorkProfile = workProfile,
            isProfilePaused = profilePaused,
        )
    }

    private fun removePackageData(packageName: String, serial: Long) {
        if (serial < 0L) return
        repositoryScope.launch {
            val serialStr = serial.toString()
            favoriteDao.deleteByPackageAndUser(packageName, serialStr)
            searchHistoryDao.deleteByPackageAndUser(packageName, serialStr)
        }
    }

    private fun removePackageFromMemory(packageName: String, serial: Long) {
        synchronized(listLock) {
            _appList.update { current ->
                current.filter { it.packageName != packageName || it.userSerialNumber != serial }
            }
        }
    }

    private fun upsertPackage(packageName: String, profile: UserHandle, removeIfEmpty: Boolean) {
        val serial = serialForUser(profile)
        if (serial < 0L) return
        val isPrimary = profile == Process.myUserHandle()
        val workProfile = isWorkProfile(profile)
        val isQuiet = isProfileQuiet(profile)
        if (!shouldIncludeProfile(isPrimary, workProfile, isQuiet)) {
            removePackageFromMemory(packageName, serial)
            return
        }
        val profilePaused = workProfile && isQuiet
        val newEntries = launcherApps.getActivityList(packageName, profile)
            .map { toAppInfo(it, profile, serial, workProfile, profilePaused) }
            .distinctBy { it.appKey }

        if (newEntries.isEmpty() && !removeIfEmpty) return
        synchronized(listLock) {
            _appList.update { current ->
                val without = current.filter {
                    it.packageName != packageName || it.userSerialNumber != serial
                }
                if (newEntries.isEmpty()) without else (without + newEntries).sorted()
            }
        }
    }

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            packageName ?: return
            val profile = user ?: Process.myUserHandle()
            val serial = serialForUser(profile)
            AppIconCache.evict(packageName, if (serial >= 0L) serial else null)
            removePackageFromMemory(packageName, serial)
            removePackageData(packageName, serial)
        }

        override fun onPackageAdded(packageName: String?, user: UserHandle?) {
            packageName ?: return
            val profile = user ?: Process.myUserHandle()
            upsertPackage(packageName, profile, removeIfEmpty = false)
        }

        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            packageName ?: return
            val profile = user ?: Process.myUserHandle()
            val serial = serialForUser(profile)
            AppIconCache.evict(packageName, if (serial >= 0L) serial else null)
            upsertPackage(packageName, profile, removeIfEmpty = true)
        }

        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            val profile = user ?: Process.myUserHandle()
            val serial = serialForUser(profile)
            packageNames?.forEach {
                AppIconCache.evict(it, if (serial >= 0L) serial else null)
                upsertPackage(it, profile, removeIfEmpty = true)
            }
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            val profile = user ?: Process.myUserHandle()
            val serial = serialForUser(profile)
            if (isWorkProfile(profile) && isProfileQuiet(profile)) {
                val pkgSet = packageNames?.toSet().orEmpty()
                if (pkgSet.isNotEmpty() && serial >= 0L) {
                    synchronized(listLock) {
                        _appList.update { current ->
                            current.map { app ->
                                if (app.userSerialNumber == serial && app.packageName in pkgSet) {
                                    app.copy(isProfilePaused = true)
                                } else {
                                    app
                                }
                            }
                        }
                    }
                }
                return
            }
            packageNames?.forEach { pkg ->
                AppIconCache.evict(pkg, if (serial >= 0L) serial else null)
                removePackageFromMemory(pkg, serial)
            }
        }
    }

    private val profileReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            repositoryScope.launch {
                refreshApps()
            }
        }
    }

    fun registerCallback() {
        synchronized(listLock) {
            if (isCallbackRegistered) return
            isCallbackRegistered = true
        }
        launcherApps.registerCallback(callback, callbackHandler)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_MANAGED_PROFILE_ADDED)
            addAction(Intent.ACTION_MANAGED_PROFILE_REMOVED)
            addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
            addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
            addAction(Intent.ACTION_MANAGED_PROFILE_UNLOCKED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                addAction(Intent.ACTION_PROFILE_ADDED)
                addAction(Intent.ACTION_PROFILE_REMOVED)
                addAction(Intent.ACTION_PROFILE_AVAILABLE)
                addAction(Intent.ACTION_PROFILE_UNAVAILABLE)
                addAction(Intent.ACTION_PROFILE_ACCESSIBLE)
                addAction(Intent.ACTION_PROFILE_INACCESSIBLE)
            }
        }
        ContextCompat.registerReceiver(
            context,
            profileReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    fun unregisterCallback() {
        synchronized(listLock) {
            if (!isCallbackRegistered) return
            isCallbackRegistered = false
        }
        launcherApps.unregisterCallback(callback)
        runCatching { context.unregisterReceiver(profileReceiver) }
    }

    fun refreshApps() {
        val apps = mutableListOf<AppInfo>()
        for (profile in userManager.userProfiles) {
            val isPrimary = profile == Process.myUserHandle()
            val workProfile = isWorkProfile(profile)
            val isQuiet = isProfileQuiet(profile)
            if (!shouldIncludeProfile(isPrimary, workProfile, isQuiet)) continue
            val serial = serialForUser(profile)
            if (serial < 0L) continue
            val profilePaused = workProfile && isQuiet
            val activities = launcherApps.getActivityList(null, profile)
            for (activity in activities) {
                apps.add(toAppInfo(activity, profile, serial, workProfile, profilePaused))
            }
        }
        val sorted = apps.distinctBy { it.appKey }.sorted()
        synchronized(listLock) {
            _appList.value = sorted
            lastRefreshElapsedMs = SystemClock.elapsedRealtime()
        }
    }

    fun refreshAppsIfStale(minIntervalMs: Long = 15_000L): Boolean {
        val now = SystemClock.elapsedRealtime()
        val isStale = _appList.value.isEmpty() ||
            lastRefreshElapsedMs == 0L ||
            (now - lastRefreshElapsedMs) >= minIntervalMs
        if (!isStale) return false
        refreshApps()
        return true
    }

    suspend fun getAppList(): List<AppInfo> = withContext(Dispatchers.IO) {
        refreshApps()
        _appList.value
    }

    fun userHandleForSerial(serial: Long): UserHandle =
        userManager.getUserForSerialNumber(serial) ?: Process.myUserHandle()

    fun serialForUser(userHandle: UserHandle): Long =
        userManager.getSerialNumberForUser(userHandle)
}

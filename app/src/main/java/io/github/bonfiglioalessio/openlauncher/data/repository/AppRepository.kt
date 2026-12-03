package io.github.bonfiglioalessio.openlauncher.data.repository

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import android.os.SystemClock
import android.os.UserHandle
import android.os.UserManager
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
    private var lastRefreshElapsedMs: Long = 0L

    private val _appList = MutableStateFlow<List<AppInfo>>(emptyList())
    val appList: StateFlow<List<AppInfo>> = _appList.asStateFlow()

    private fun toAppInfo(activity: LauncherActivityInfo, profile: UserHandle, serial: Long): AppInfo {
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
        val newEntries = launcherApps.getActivityList(packageName, profile)
            .map { toAppInfo(it, profile, serial) }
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
            packageNames?.forEach { pkg ->
                AppIconCache.evict(pkg, if (serial >= 0L) serial else null)
                removePackageFromMemory(pkg, serial)
            }
        }
    }

    fun registerCallback() {
        launcherApps.registerCallback(callback, callbackHandler)
    }

    fun unregisterCallback() {
        launcherApps.unregisterCallback(callback)
    }

    fun refreshApps() {
        val apps = mutableListOf<AppInfo>()
        for (profile in userManager.userProfiles) {
            val serial = serialForUser(profile)
            if (serial < 0L) continue
            val activities = launcherApps.getActivityList(null, profile)
            for (activity in activities) {
                apps.add(toAppInfo(activity, profile, serial))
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

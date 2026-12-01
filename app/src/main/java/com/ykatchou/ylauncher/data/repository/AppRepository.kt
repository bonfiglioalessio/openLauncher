package com.ykatchou.ylauncher.data.repository

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import com.ykatchou.ylauncher.data.db.FavoriteDao
import com.ykatchou.ylauncher.data.db.SearchHistoryDao
import com.ykatchou.ylauncher.data.model.AppInfo
import com.ykatchou.ylauncher.util.AppIconCache
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
        repositoryScope.launch {
            val serialStr = serial.toString()
            favoriteDao.deleteByPackageAndUser(packageName, serialStr)
            searchHistoryDao.deleteByPackageAndUser(packageName, serialStr)
        }
    }

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            packageName ?: return
            val profile = user ?: Process.myUserHandle()
            val serial = serialForUser(profile)
            AppIconCache.evict(packageName, serial)
            _appList.value = _appList.value.filter {
                it.packageName != packageName || it.userSerialNumber != serial
            }
            removePackageData(packageName, serial)
        }

        override fun onPackageAdded(packageName: String?, user: UserHandle?) {
            packageName ?: return
            val profile = user ?: Process.myUserHandle()
            val serial = serialForUser(profile)
            val newEntries = launcherApps.getActivityList(packageName, profile)
                .map { toAppInfo(it, profile, serial) }
                .distinctBy { it.appKey }
            if (newEntries.isNotEmpty()) {
                val without = _appList.value.filter {
                    it.packageName != packageName || it.userSerialNumber != serial
                }
                _appList.value = (without + newEntries).sorted()
            }
        }

        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            packageName ?: return
            val profile = user ?: Process.myUserHandle()
            AppIconCache.evict(packageName, serialForUser(profile))
            onPackageAdded(packageName, profile)
        }

        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            val profile = user ?: Process.myUserHandle()
            val serial = serialForUser(profile)
            packageNames?.forEach {
                AppIconCache.evict(it, serial)
                onPackageAdded(it, profile)
            }
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            val profile = user ?: Process.myUserHandle()
            val serial = serialForUser(profile)
            packageNames?.forEach { pkg ->
                AppIconCache.evict(pkg, serial)
                _appList.value = _appList.value.filter {
                    it.packageName != pkg || it.userSerialNumber != serial
                }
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
            val activities = launcherApps.getActivityList(null, profile)
            for (activity in activities) {
                apps.add(toAppInfo(activity, profile, serial))
            }
        }
        _appList.value = apps
            .distinctBy { it.appKey }
            .sorted()
    }

    suspend fun getAppList(): List<AppInfo> = withContext(Dispatchers.IO) {
        refreshApps()
        _appList.value
    }

    fun userHandleForSerial(serial: Long): UserHandle =
        userManager.getUserForSerialNumber(serial) ?: Process.myUserHandle()

    fun serialForUser(userHandle: UserHandle): Long =
        userManager.getSerialNumberForUser(userHandle).let { if (it < 0L) 0L else it }
}

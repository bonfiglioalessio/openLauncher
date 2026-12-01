package com.ykatchou.ylauncher.util

import android.content.ComponentCallbacks2
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.UserHandle
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.ykatchou.ylauncher.data.model.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield

/**
 * Process-wide byte-bounded LRU cache for rasterized app icon bitmaps (capped at 3 MB).
 * Keyed by "packageName|userSerialNumber|sizePx" so Personal and Work/Private profiles never collide.
 */
object AppIconCache {
    private const val MAX_SIZE_KB = 3072 // 3 MB

    private val cache = object : LruCache<String, ImageBitmap>(MAX_SIZE_KB) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return maxOf(1, (value.width * value.height * 4) / 1024)
        }
    }

    private fun key(packageName: String, userSerialNumber: Long, sizePx: Int): String =
        "$packageName|$userSerialNumber|$sizePx"

    fun getIfCached(packageName: String, userSerialNumber: Long, sizePx: Int): ImageBitmap? =
        cache[key(packageName, userSerialNumber, sizePx)]

    suspend fun loadIcon(
        launcherApps: LauncherApps,
        packageName: String,
        activityClassName: String?,
        userHandle: UserHandle,
        userSerialNumber: Long,
        sizePx: Int,
        densityDpi: Int,
    ): ImageBitmap? {
        val cacheKey = key(packageName, userSerialNumber, sizePx)
        cache[cacheKey]?.let { return it }

        val bitmap = withContext(Dispatchers.IO) {
            try {
                val activities = launcherApps.getActivityList(packageName, userHandle)
                val target = activities.firstOrNull {
                    activityClassName == null || it.componentName.className == activityClassName
                } ?: activities.firstOrNull() ?: return@withContext null
                target.getBadgedIcon(densityDpi)
                    .toBitmap(width = sizePx, height = sizePx)
                    .asImageBitmap()
            } catch (_: Exception) {
                null
            }
        } ?: return null

        cache.put(cacheKey, bitmap)
        return bitmap
    }

    suspend fun prewarmAll(
        launcherApps: LauncherApps,
        apps: List<AppInfo>,
        sizePx: Int,
        densityDpi: Int,
    ) = withContext(Dispatchers.IO) {
        if (apps.isEmpty() || sizePx <= 0) return@withContext
        val uncachedByUser = apps
            .filter { getIfCached(it.packageName, it.userSerialNumber, sizePx) == null }
            .groupBy { it.userHandle }

        for ((userHandle, userApps) in uncachedByUser) {
            if (cache.size() >= MAX_SIZE_KB - 64) break
            val activities = try {
                launcherApps.getActivityList(null, userHandle)
            } catch (_: Exception) {
                continue
            }
            val exactMap = HashMap<Pair<String, String>, LauncherActivityInfo>(activities.size)
            val pkgFallbackMap = HashMap<String, LauncherActivityInfo>(activities.size)
            for (activity in activities) {
                val pkg = activity.componentName.packageName
                exactMap[pkg to activity.componentName.className] = activity
                pkgFallbackMap.putIfAbsent(pkg, activity)
            }

            for (app in userApps) {
                if (cache.size() >= MAX_SIZE_KB - 64) break
                val cacheKey = key(app.packageName, app.userSerialNumber, sizePx)
                if (cache[cacheKey] != null) continue
                val target = app.activityClassName?.let { exactMap[app.packageName to it] }
                    ?: pkgFallbackMap[app.packageName]
                    ?: continue
                try {
                    val bitmap = target.getBadgedIcon(densityDpi)
                        .toBitmap(width = sizePx, height = sizePx)
                        .asImageBitmap()
                    cache.put(cacheKey, bitmap)
                } catch (_: Exception) {
                    // Skip broken icon
                }
                yield()
            }
        }
    }

    internal fun putForTest(
        packageName: String,
        userSerialNumber: Long,
        sizePx: Int,
        bitmap: ImageBitmap,
    ) {
        cache.put(key(packageName, userSerialNumber, sizePx), bitmap)
    }

    fun evict(packageName: String, userSerialNumber: Long? = null) {
        val prefix = if (userSerialNumber != null) {
            "$packageName|$userSerialNumber|"
        } else {
            "$packageName|"
        }
        cache.snapshot().keys
            .filter { it.startsWith(prefix) }
            .forEach { cache.remove(it) }
    }

    @Suppress("DEPRECATION")
    fun trimMemory(level: Int) {
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE -> cache.evictAll()
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> cache.trimToSize(0)
            else -> cache.trimToSize(MAX_SIZE_KB / 2)
        }
    }

    fun clear() {
        cache.evictAll()
    }

    fun sizeKb(): Int = cache.size()
}

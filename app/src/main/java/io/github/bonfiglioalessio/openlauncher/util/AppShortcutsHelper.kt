package io.github.bonfiglioalessio.openlauncher.util

import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.UserHandle
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class AppShortcutItem(
    val id: String,
    val label: String,
    val shortcutInfo: ShortcutInfo,
    val icon: ImageBitmap?,
)

suspend fun loadAppShortcuts(
    context: Context,
    app: AppInfo,
    iconSizePx: Int,
    densityDpi: Int,
    maxCount: Int = 4,
): List<AppShortcutItem> = withContext(Dispatchers.IO) {
    val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        ?: return@withContext emptyList()
    val hasPermission = runCatching { launcherApps.hasShortcutHostPermission() }.getOrDefault(false)
    if (!hasPermission) return@withContext emptyList()

    val query = LauncherApps.ShortcutQuery()
        .setPackage(app.packageName)
        .setQueryFlags(
            LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
        )

    val rawShortcuts = runCatching {
        launcherApps.getShortcuts(query, app.userHandle).orEmpty()
    }.getOrDefault(emptyList())

    rawShortcuts
        .asSequence()
        .filter { it.isEnabled }
        .mapNotNull { info ->
            val label = (info.shortLabel ?: info.longLabel)?.toString()?.trim().orEmpty()
            if (label.isEmpty()) return@mapNotNull null
            info to label
        }
        .sortedBy { it.first.rank }
        .take(maxCount)
        .map { (info, label) ->
            val icon = runCatching {
                launcherApps.getShortcutIconDrawable(info, densityDpi)
                    ?.toBitmap(width = iconSizePx, height = iconSizePx)
                    ?.asImageBitmap()
            }.getOrNull()
            AppShortcutItem(
                id = info.id,
                label = label,
                shortcutInfo = info,
                icon = icon,
            )
        }
        .toList()
}

fun launchAppShortcut(context: Context, shortcutInfo: ShortcutInfo): Boolean {
    val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        ?: return false
    return runCatching {
        launcherApps.startShortcut(shortcutInfo, null, null)
    }.isSuccess
}

/** A screen an app offers to create a shortcut (`ACTION_CREATE_SHORTCUT`), e.g. a macro picker. */
@Immutable
data class ShortcutConfigItem(
    val label: String,
    val activityInfo: LauncherActivityInfo,
)

/** Shortcut creation screens of [app]; empty unless OpenLauncher is the default launcher. */
suspend fun loadShortcutConfigActivities(
    context: Context,
    app: AppInfo,
): List<ShortcutConfigItem> = withContext(Dispatchers.IO) {
    if (app.isPrivateSpace) return@withContext emptyList()
    val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        ?: return@withContext emptyList()
    if (!runCatching { launcherApps.hasShortcutHostPermission() }.getOrDefault(false)) {
        return@withContext emptyList()
    }
    runCatching { launcherApps.getShortcutConfigActivityList(app.packageName, app.userHandle) }
        .getOrDefault(emptyList())
        .mapNotNull { info ->
            val label = info.label?.toString()?.trim().orEmpty()
            if (label.isEmpty()) null else ShortcutConfigItem(label = label, activityInfo = info)
        }
        .distinctBy { it.activityInfo.componentName }
}

/**
 * Small LRU of Home shortcut icons, rasterized at the requested size. Entries of a package are
 * dropped when it updates its shortcuts, so a renamed or re-iconed shortcut is reloaded.
 */
object ShortcutIconCache {
    private const val MAX_ENTRIES = 48
    private val cache = LruCache<String, ImageBitmap>(MAX_ENTRIES)

    internal fun cacheKey(
        packageName: String,
        userSerial: Long,
        shortcutId: String,
        sizePx: Int,
        outlineMode: Boolean = false,
    ): String = "$packageName|$userSerial|$shortcutId|$sizePx|${if (outlineMode) "outline" else "raw"}"

    fun getIfCached(
        packageName: String,
        userSerial: Long,
        shortcutId: String,
        sizePx: Int,
        outlineMode: Boolean = false,
    ): ImageBitmap? = cache.get(cacheKey(packageName, userSerial, shortcutId, sizePx, outlineMode))

    suspend fun load(
        context: Context,
        packageName: String,
        shortcutId: String,
        userHandle: UserHandle,
        userSerial: Long,
        sizePx: Int,
        outlineMode: Boolean = false,
    ): ImageBitmap? {
        val key = cacheKey(packageName, userSerial, shortcutId, sizePx, outlineMode)
        cache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
                ?: return@withContext null
            val bitmap = runCatching {
                val info = launcherApps.getShortcuts(
                    LauncherApps.ShortcutQuery()
                        .setPackage(packageName)
                        .setShortcutIds(listOf(shortcutId))
                        .setQueryFlags(
                            LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED or
                                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                                LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
                        ),
                    userHandle,
                )?.firstOrNull() ?: return@runCatching null
                val drawable = launcherApps.getShortcutIconDrawable(
                    info,
                    context.resources.displayMetrics.densityDpi,
                ) ?: return@runCatching null
                if (outlineMode) {
                    synthesizeOutlineBitmap(drawable, sizePx).asImageBitmap()
                } else {
                    drawable.toBitmap(width = sizePx, height = sizePx).asImageBitmap()
                }
            }.getOrNull()
            if (bitmap != null) cache.put(key, bitmap)
            bitmap
        }
    }

    fun evictPackage(packageName: String) {
        val prefix = "$packageName|"
        cache.snapshot().keys.filter { it.startsWith(prefix) }.forEach { cache.remove(it) }
    }

    fun clear() = cache.evictAll()
}

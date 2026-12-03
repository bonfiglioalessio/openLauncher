package io.github.bonfiglioalessio.openlauncher.util

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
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

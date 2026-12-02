package io.github.bonfiglioalessio.openlauncher.data.notification

import android.app.Notification
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class AppNotificationPreview(
    val appKey: String,
    val summary: String,
    val count: Int,
)

data class RawNotificationInfo(
    val packageName: String,
    val userSerialNumber: Long,
    val title: String?,
    val text: String?,
    val flags: Int,
    val category: String?,
    val postTime: Long,
)

private val WHITESPACE_REGEX = Regex("\\s+")
private const val MAX_SUMMARY_CHARS = 80

private fun String.collapseSingleLine(): String =
    WHITESPACE_REGEX.replace(trim(), " ")

private fun isIgnoredNotification(info: RawNotificationInfo, selfPackageName: String): Boolean {
    if (info.packageName.isBlank() || info.packageName == selfPackageName) return true
    if ((info.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return true
    if ((info.flags and Notification.FLAG_ONGOING_EVENT) != 0) return true
    if ((info.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0) return true
    return info.category == Notification.CATEGORY_TRANSPORT ||
        info.category == Notification.CATEGORY_SERVICE ||
        info.category == Notification.CATEGORY_SYSTEM ||
        info.category == Notification.CATEGORY_PROGRESS
}

fun buildNotificationPreviews(
    notifications: List<RawNotificationInfo>,
    selfPackageName: String,
): Map<String, AppNotificationPreview> {
    if (notifications.isEmpty()) return emptyMap()

    val grouped = LinkedHashMap<String, MutableList<RawNotificationInfo>>()
    for (item in notifications) {
        if (isIgnoredNotification(item, selfPackageName)) continue
        val appKey = "${item.packageName}|${item.userSerialNumber}"
        grouped.getOrPut(appKey) { ArrayList(2) }.add(item)
    }
    if (grouped.isEmpty()) return emptyMap()

    val result = LinkedHashMap<String, AppNotificationPreview>(grouped.size)
    for ((appKey, entries) in grouped) {
        val count = entries.size
        val latest = entries.maxBy { it.postTime }
        val cleanTitle = latest.title.orEmpty().collapseSingleLine()
        val cleanText = latest.text.orEmpty().collapseSingleLine()

        val rawContent = when {
            cleanTitle.isNotEmpty() && cleanText.isNotEmpty() && cleanText != cleanTitle ->
                "$cleanTitle: $cleanText"
            cleanText.isNotEmpty() -> cleanText
            cleanTitle.isNotEmpty() -> cleanTitle
            else -> ""
        }

        val summary = if (rawContent.isEmpty()) {
            if (count > 1) "$count notifiche" else "Nuova notifica"
        } else {
            val clipped = if (rawContent.length > MAX_SUMMARY_CHARS) {
                rawContent.take(MAX_SUMMARY_CHARS - 1).trimEnd() + "…"
            } else {
                rawContent
            }
            if (count > 1) "$clipped · +${count - 1}" else clipped
        }

        result[appKey] = AppNotificationPreview(
            appKey = appKey,
            summary = summary,
            count = count,
        )
    }
    return result
}

fun formatNotificationBadge(count: Int): String? = when {
    count <= 0 -> null
    count > 99 -> "99+"
    else -> count.toString()
}

/**
 * Ephemeral in-memory holder for active notification previews under Home favorites.
 * Stores zero data to disk and holds zero Bitmaps or PendingIntents.
 */
object NotificationPreviewStore {
    private val _previews = MutableStateFlow<Map<String, AppNotificationPreview>>(emptyMap())
    val previews: StateFlow<Map<String, AppNotificationPreview>> = _previews.asStateFlow()

    @Volatile
    var isEnabled: Boolean = false
        private set

    @Volatile
    var isHomeActive: Boolean = false
        private set

    val shouldSyncLive: Boolean
        get() = isEnabled && isHomeActive

    @Volatile
    private var refreshHook: (() -> Unit)? = null

    fun setEnabled(enabled: Boolean) {
        isEnabled = enabled
        if (!enabled) {
            _previews.value = emptyMap()
        } else if (isHomeActive) {
            refreshHook?.invoke()
        }
    }

    fun setHomeActive(active: Boolean) {
        isHomeActive = active
        if (active && isEnabled) {
            refreshHook?.invoke()
        }
    }

    fun registerRefreshHook(hook: (() -> Unit)?) {
        refreshHook = hook
    }

    fun update(previews: Map<String, AppNotificationPreview>) {
        if (isEnabled) {
            _previews.value = previews
        }
    }

    fun clear() {
        _previews.value = emptyMap()
    }
}

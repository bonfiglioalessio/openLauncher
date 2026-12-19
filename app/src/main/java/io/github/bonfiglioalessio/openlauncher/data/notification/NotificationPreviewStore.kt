package io.github.bonfiglioalessio.openlauncher.data.notification

import android.app.Notification
import android.content.Context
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

@Immutable
data class HubNotificationItem(
    val key: String,
    val packageName: String,
    val userSerialNumber: Long,
    val appLabel: String,
    val title: String,
    val text: String,
    val postTime: Long,
) {
    val appKey: String get() = "$packageName|$userSerialNumber"
}

data class RawNotificationInfo(
    val packageName: String,
    val userSerialNumber: Long,
    val title: String?,
    val text: String?,
    val flags: Int,
    val category: String?,
    val postTime: Long,
    val key: String = "",
    val appLabel: String = "",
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
    emptyMessage: (Int) -> String,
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
            emptyMessage(count)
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

fun buildHubNotifications(
    notifications: List<RawNotificationInfo>,
    selfPackageName: String,
): List<HubNotificationItem> {
    if (notifications.isEmpty()) return emptyList()
    val items = ArrayList<HubNotificationItem>(notifications.size)
    for (item in notifications) {
        if (isIgnoredNotification(item, selfPackageName)) continue
        val cleanTitle = item.title.orEmpty().collapseSingleLine()
        val cleanText = item.text.orEmpty().collapseSingleLine()
        if (cleanTitle.isEmpty() && cleanText.isEmpty()) continue
        val resolvedKey = item.key.ifBlank { "${item.packageName}|${item.userSerialNumber}|${item.postTime}" }
        val resolvedLabel = item.appLabel.trim().ifEmpty { item.packageName }
        items.add(
            HubNotificationItem(
                key = resolvedKey,
                packageName = item.packageName,
                userSerialNumber = item.userSerialNumber,
                appLabel = resolvedLabel,
                title = cleanTitle,
                text = cleanText,
                postTime = item.postTime,
            )
        )
    }
    items.sortByDescending { it.postTime }
    return items
}

/**
 * Groups readable notifications by `appKey` (`package|userSerial`), keeping each app's newest
 * first, for the inline lists under app rows. Apps without readable text are left out, so their
 * rows collapse instead of opening an empty list.
 */
fun groupNotificationsByApp(
    items: List<HubNotificationItem>,
): Map<String, List<HubNotificationItem>> {
    if (items.isEmpty()) return emptyMap()
    val grouped = LinkedHashMap<String, MutableList<HubNotificationItem>>()
    for (item in items) {
        grouped.getOrPut(item.appKey) { ArrayList(2) }.add(item)
    }
    return grouped.mapValues { (_, entries) -> entries.sortedByDescending { it.postTime } }
}

/**
 * Ephemeral in-memory holder for active notification previews under Home favorites,
 * the in-RAM Notification Hub and the inline lists under app rows. Stores zero data to disk
 * and holds zero Bitmaps or PendingIntents (a live `contentIntent` is read from the connected
 * listener only when a notification is tapped).
 */
object NotificationPreviewStore {
    private val _previews = MutableStateFlow<Map<String, AppNotificationPreview>>(emptyMap())
    val previews: StateFlow<Map<String, AppNotificationPreview>> = _previews.asStateFlow()

    private val _hubItems = MutableStateFlow<List<HubNotificationItem>>(emptyList())
    val hubItems: StateFlow<List<HubNotificationItem>> = _hubItems.asStateFlow()

    @Volatile
    var isEnabled: Boolean = false
        private set

    @Volatile
    var isHubEnabled: Boolean = false
        private set

    /** True while at least one surface (favorites, folders, A–Z list) expands notifications inline. */
    @Volatile
    var isInlineEnabled: Boolean = false
        private set

    @Volatile
    var isHomeActive: Boolean = false
        private set

    /** Whether notification titles and texts are needed: only for the Hub or inline lists. */
    val needsDetails: Boolean
        get() = isHubEnabled || isInlineEnabled

    val shouldSyncLive: Boolean
        get() = (isEnabled || needsDetails) && isHomeActive

    @Volatile
    private var refreshHook: (() -> Unit)? = null

    @Volatile
    private var dismissHook: ((String) -> Unit)? = null

    @Volatile
    private var openHook: ((Context, String) -> Boolean)? = null

    fun setEnabled(enabled: Boolean) {
        isEnabled = enabled
        if (!enabled) {
            _previews.value = emptyMap()
        } else if (isHomeActive) {
            refreshHook?.invoke()
        }
    }

    fun setHubEnabled(enabled: Boolean) {
        isHubEnabled = enabled
        onDetailsDemandChanged()
    }

    fun setInlineEnabled(enabled: Boolean) {
        isInlineEnabled = enabled
        onDetailsDemandChanged()
    }

    private fun onDetailsDemandChanged() {
        if (!needsDetails) {
            _hubItems.value = emptyList()
        } else if (isHomeActive) {
            refreshHook?.invoke()
        }
    }

    fun setHomeActive(active: Boolean) {
        isHomeActive = active
        if (active && (isEnabled || needsDetails)) {
            refreshHook?.invoke()
        }
    }

    fun registerRefreshHook(hook: (() -> Unit)?) {
        refreshHook = hook
    }

    fun registerDismissHook(hook: ((String) -> Unit)?) {
        dismissHook = hook
    }

    fun registerOpenHook(hook: ((Context, String) -> Boolean)?) {
        openHook = hook
    }

    fun openNotification(context: Context, key: String): Boolean {
        if (key.isBlank()) return false
        return openHook?.invoke(context, key) ?: false
    }

    fun update(previews: Map<String, AppNotificationPreview>) {
        if (isEnabled) {
            _previews.value = previews
        }
    }

    fun updateHub(items: List<HubNotificationItem>) {
        if (needsDetails) {
            _hubItems.value = items
        }
    }

    fun dismissNotification(key: String) {
        if (key.isBlank()) return
        _hubItems.value = _hubItems.value.filterNot { it.key == key }
        dismissHook?.invoke(key)
    }

    fun dismissAll(keys: List<String>) {
        if (keys.isEmpty()) return
        val keySet = keys.toSet()
        _hubItems.value = _hubItems.value.filterNot { it.key in keySet }
        val hook = dismissHook ?: return
        keys.forEach { hook(it) }
    }

    fun clear() {
        _previews.value = emptyMap()
        _hubItems.value = emptyList()
    }
}

package io.github.bonfiglioalessio.openlauncher.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.UserManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationPreviewStore
import io.github.bonfiglioalessio.openlauncher.data.notification.RawNotificationInfo
import io.github.bonfiglioalessio.openlauncher.data.notification.buildNotificationPreviews

/**
 * Minimal NotificationListenerService required by MediaSessionManager and ephemeral
 * Home notification count badges. Reads zero message content, stores zero data to disk,
 * and holds zero Bitmaps/PendingIntents.
 */
class MediaNotificationListener : NotificationListenerService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val syncRunnable = Runnable { syncActiveNotifications() }

    private fun scheduleSync(immediate: Boolean = false) {
        mainHandler.removeCallbacks(syncRunnable)
        if (!NotificationPreviewStore.shouldSyncLive) return
        if (immediate) {
            mainHandler.post(syncRunnable)
        } else {
            mainHandler.postDelayed(syncRunnable, SYNC_DEBOUNCE_MS)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationPreviewStore.registerRefreshHook { scheduleSync(immediate = true) }
        if (NotificationPreviewStore.shouldSyncLive) {
            scheduleSync(immediate = true)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (NotificationPreviewStore.shouldSyncLive && sbn?.packageName != packageName) {
            scheduleSync(immediate = false)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (NotificationPreviewStore.shouldSyncLive && sbn?.packageName != packageName) {
            scheduleSync(immediate = false)
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        mainHandler.removeCallbacks(syncRunnable)
        NotificationPreviewStore.registerRefreshHook(null)
        NotificationPreviewStore.clear()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(syncRunnable)
        super.onDestroy()
    }

    private fun syncActiveNotifications() {
        if (!NotificationPreviewStore.isEnabled) {
            NotificationPreviewStore.clear()
            return
        }
        if (!NotificationPreviewStore.isHomeActive) return
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (powerManager != null && !powerManager.isInteractive) return
        val active = runCatching { activeNotifications }.getOrNull().orEmpty()
        val userManager = getSystemService(Context.USER_SERVICE) as? UserManager
        val rawList = active.map { sbn ->
            val notif = sbn.notification
            val serial = userManager?.getSerialNumberForUser(sbn.user)?.takeIf { it >= 0L } ?: 0L
            RawNotificationInfo(
                packageName = sbn.packageName,
                userSerialNumber = serial,
                title = null,
                text = null,
                flags = notif.flags,
                category = notif.category,
                postTime = sbn.postTime,
            )
        }
        NotificationPreviewStore.update(buildNotificationPreviews(rawList, packageName))
    }

    companion object {
        private const val SYNC_DEBOUNCE_MS = 150L

        fun componentName(context: Context): ComponentName =
            ComponentName(context, MediaNotificationListener::class.java)

        fun isEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ) ?: return false
            val component = componentName(context)
            val full = component.flattenToString()
            val short = component.flattenToShortString()
            return enabled.split(':').any { it == full || it == short }
        }

        fun openSettings(context: Context) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
}

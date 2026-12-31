package io.github.bonfiglioalessio.openlauncher.service

import android.app.Notification
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.PowerManager
import android.os.UserManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationPreviewStore
import io.github.bonfiglioalessio.openlauncher.data.notification.RawNotificationAction
import io.github.bonfiglioalessio.openlauncher.data.notification.RawNotificationInfo
import io.github.bonfiglioalessio.openlauncher.data.notification.buildHubNotifications
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.notification.buildNotificationPreviews
import io.github.bonfiglioalessio.openlauncher.util.AppLocale
import io.github.bonfiglioalessio.openlauncher.util.sendPendingIntent
import java.util.concurrent.ConcurrentHashMap

/**
 * Minimal NotificationListenerService required by MediaSessionManager, ephemeral Home
 * notification count badges, the in-RAM Notification Hub and the inline lists under app rows. Stores zero data to disk,
 * and holds zero Bitmaps/PendingIntents.
 */
class MediaNotificationListener : NotificationListenerService() {

    private val syncThread = HandlerThread("MediaNotificationSync").apply { start() }
    private val syncHandler = Handler(syncThread.looper)
    private val syncRunnable = Runnable { syncActiveNotifications() }
    private val appLabelCache = ConcurrentHashMap<String, String>()

    private data class LocalizedResourcesCache(val tag: String, val resources: Resources)

    @Volatile
    private var localizedResourcesCache: LocalizedResourcesCache? = null

    /**
     * The service context is not wrapped with the saved language, so resolve
     * the resources once per language instead of on every notification.
     */
    private fun localizedResources(): Resources {
        val tag = AppLocale.selectedTag(this)
        val cached = localizedResourcesCache
        if (cached != null && tag == cached.tag) return cached.resources
        val resources = AppLocale.wrap(this).resources
        localizedResourcesCache = LocalizedResourcesCache(tag, resources)
        return resources
    }

    private fun scheduleSync(immediate: Boolean = false) {
        syncHandler.removeCallbacks(syncRunnable)
        if (!NotificationPreviewStore.shouldSyncLive) return
        if (immediate) {
            syncHandler.post(syncRunnable)
        } else {
            syncHandler.postDelayed(syncRunnable, SYNC_DEBOUNCE_MS)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        mediaSmallIconLoader = ::loadActiveMediaSmallIcon
        NotificationPreviewStore.registerRefreshHook { scheduleSync(immediate = true) }
        NotificationPreviewStore.registerDismissHook { key ->
            runCatching { cancelNotification(key) }
        }
        NotificationPreviewStore.registerOpenHook { context, key ->
            openNotification(context, key)
        }
        NotificationPreviewStore.registerActionHook { context, key, actionIndex ->
            invokeNotificationAction(context, key, actionIndex)
        }
        NotificationPreviewStore.registerReplyHook { context, key, actionIndex, replyText, fromChoice ->
            sendNotificationReply(context, key, actionIndex, replyText, fromChoice)
        }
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
        mediaSmallIconLoader = null
        syncHandler.removeCallbacks(syncRunnable)
        appLabelCache.clear()
        localizedResourcesCache = null
        NotificationPreviewStore.registerRefreshHook(null)
        NotificationPreviewStore.registerDismissHook(null)
        NotificationPreviewStore.registerOpenHook(null)
        NotificationPreviewStore.registerActionHook(null)
        NotificationPreviewStore.registerReplyHook(null)
        NotificationPreviewStore.clear()
    }

    override fun onDestroy() {
        mediaSmallIconLoader = null
        syncHandler.removeCallbacks(syncRunnable)
        appLabelCache.clear()
        localizedResourcesCache = null
        NotificationPreviewStore.registerRefreshHook(null)
        NotificationPreviewStore.registerDismissHook(null)
        NotificationPreviewStore.registerOpenHook(null)
        NotificationPreviewStore.registerActionHook(null)
        NotificationPreviewStore.registerReplyHook(null)
        syncThread.quitSafely()
        super.onDestroy()
    }

    private fun openNotification(context: Context, key: String): Boolean {
        val notifications = runCatching { activeNotifications }.getOrNull()?.toList().orEmpty()
        val notification = notifications.firstOrNull { it.key == key }?.notification ?: return false
        if (!context.sendPendingIntent(notification.contentIntent)) return false
        if (shouldCancelAfterOpen(notification)) {
            runCatching { cancelNotification(key) }
        }
        return true
    }

    private fun invokeNotificationAction(context: Context, key: String, actionIndex: Int): Boolean {
        val notifications = runCatching { activeNotifications }.getOrNull()?.toList().orEmpty()
        val action = notifications.firstOrNull { it.key == key }
            ?.notification
            ?.actions
            ?.getOrNull(actionIndex)
            ?: return false
        return context.sendPendingIntent(action.actionIntent)
    }

    private fun sendNotificationReply(
        context: Context,
        key: String,
        actionIndex: Int,
        replyText: String,
        fromChoice: Boolean,
    ): Boolean {
        val notifications = runCatching { activeNotifications }.getOrNull()?.toList().orEmpty()
        val action = notifications.firstOrNull { it.key == key }
            ?.notification
            ?.actions
            ?.getOrNull(actionIndex)
            ?: return false
        val remoteInput = findReplyRemoteInput(action.remoteInputs) ?: return false
        val fillInIntent = buildReplyFillInIntent(remoteInput, replyText, fromChoice)
        return context.sendPendingIntent(action.actionIntent, fillInIntent)
    }

    private fun loadActiveMediaSmallIcon(targetContext: Context, pkg: String): Drawable? {
        val active = runCatching { activeNotifications }.getOrNull().orEmpty()
        val matching = active.filter { it.packageName == pkg }
        if (matching.isEmpty()) return null
        val preferred = matching.firstOrNull { sbn ->
            val notif = sbn.notification
            notif.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true ||
                notif.category == Notification.CATEGORY_TRANSPORT
        } ?: matching.first()
        return runCatching { preferred.notification.smallIcon?.loadDrawable(targetContext) }.getOrNull()
    }

    private fun resolveAppLabel(pkg: String): String {
        appLabelCache[pkg]?.let { return it }
        val resolved = runCatching {
            val ai = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(ai).toString()
        }.getOrElse { pkg }
        appLabelCache[pkg] = resolved
        return resolved
    }

    private fun syncActiveNotifications() {
        val badgesEnabled = NotificationPreviewStore.isEnabled
        // Titles and texts are read only for the Hub or the inline lists under app rows.
        val detailsEnabled = NotificationPreviewStore.needsDetails
        if (!badgesEnabled && !detailsEnabled) {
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
            val extras = if (detailsEnabled) notif.extras else null
            val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            val text = (extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras?.getCharSequence(Notification.EXTRA_TEXT))?.toString()
            RawNotificationInfo(
                packageName = sbn.packageName,
                userSerialNumber = serial,
                title = title,
                text = text,
                flags = notif.flags,
                category = notif.category,
                postTime = sbn.postTime,
                key = sbn.key.orEmpty(),
                appLabel = if (detailsEnabled) resolveAppLabel(sbn.packageName) else "",
                actions = if (detailsEnabled) extractRawNotificationActions(notif) else emptyList(),
            )
        }
        if (badgesEnabled) {
            val resources = localizedResources()
            NotificationPreviewStore.update(
                buildNotificationPreviews(
                    notifications = rawList,
                    selfPackageName = packageName,
                    emptyMessage = { count ->
                        resources.getQuantityString(
                            R.plurals.notification_preview_count,
                            count,
                            count,
                        )
                    },
                ),
            )
        } else {
            NotificationPreviewStore.update(emptyMap())
        }
        if (detailsEnabled) {
            NotificationPreviewStore.updateHub(buildHubNotifications(rawList, packageName))
        } else {
            NotificationPreviewStore.updateHub(emptyList())
        }
    }

    companion object {
        private const val SYNC_DEBOUNCE_MS = 150L

        @Volatile
        private var mediaSmallIconLoader: ((Context, String) -> Drawable?)? = null

        /**
         * Loads the monochrome small icon from the active media notification for [packageName] on demand.
         * Retains zero notifications or bitmaps; returns null when disconnected or absent.
         */
        internal fun loadMediaSmallIcon(context: Context, packageName: String): Drawable? =
            if (packageName.isBlank()) null else mediaSmallIconLoader?.invoke(context, packageName)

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

/**
 * Whether opening [notification] should also dismiss it, mirroring a SystemUI tap:
 * only notifications the app marked auto-cancel and left clearable.
 */
internal fun shouldCancelAfterOpen(notification: Notification): Boolean {
    val flags = notification.flags
    if ((flags and Notification.FLAG_AUTO_CANCEL) == 0) return false
    if ((flags and Notification.FLAG_NO_CLEAR) != 0) return false
    if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) return false
    if ((flags and Notification.FLAG_FOREGROUND_SERVICE) != 0) return false
    return true
}

internal fun findReplyRemoteInput(remoteInputs: Array<RemoteInput>?): RemoteInput? {
    if (remoteInputs.isNullOrEmpty()) return null
    val valid = remoteInputs.filter { !it.resultKey.isNullOrBlank() }
    return valid.firstOrNull { it.allowFreeFormInput }
        ?: valid.firstOrNull { !it.choices.isNullOrEmpty() }
}

internal fun extractRawNotificationActions(notification: Notification): List<RawNotificationAction> {
    val actions = notification.actions ?: return emptyList()
    return actions.mapIndexed { index, action ->
        val replyInput = findReplyRemoteInput(action.remoteInputs)
        RawNotificationAction(
            index = index,
            title = action.title?.toString(),
            hasIntent = action.actionIntent != null,
            supportsFreeFormReply = replyInput?.allowFreeFormInput == true,
            replyLabel = replyInput?.label?.toString(),
            choices = replyInput?.choices?.mapNotNull { it?.toString() }.orEmpty(),
        )
    }
}

internal fun buildReplyFillInIntent(
    remoteInput: RemoteInput,
    replyText: String,
    fromChoice: Boolean,
): Intent {
    val fillIn = Intent().addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
    val results = Bundle().apply {
        putCharSequence(remoteInput.resultKey, replyText)
    }
    RemoteInput.addResultsToIntent(arrayOf(remoteInput), fillIn, results)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        RemoteInput.setResultsSource(
            fillIn,
            if (fromChoice) RemoteInput.SOURCE_CHOICE else RemoteInput.SOURCE_FREE_FORM_INPUT,
        )
    }
    return fillIn
}

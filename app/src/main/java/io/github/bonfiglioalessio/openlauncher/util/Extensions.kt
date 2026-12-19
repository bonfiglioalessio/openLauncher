package io.github.bonfiglioalessio.openlauncher.util

import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.pm.LauncherApps
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import android.provider.CalendarContract
import android.provider.Settings
import android.widget.Toast
import io.github.bonfiglioalessio.openlauncher.R
import java.lang.reflect.Method

fun Context.openDialerApp() {
    try {
        val intent = Intent(Intent.ACTION_DIAL)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    } catch (e: Exception) {
        showToast(AppLocale.localizedString(this, R.string.toast_no_dialer))
    }
}

fun Context.openCameraApp() {
    try {
        val intent = Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    } catch (e: Exception) {
        showToast(AppLocale.localizedString(this, R.string.toast_no_camera))
    }
}

fun Context.expandNotificationDrawer() {
    try {
        val statusBarService = getSystemService("statusbar")
        val statusBarManager = Class.forName("android.app.StatusBarManager")
        val expand: Method = statusBarManager.getMethod("expandNotificationsPanel")
        expand.invoke(statusBarService)
    } catch (e: Exception) {
        // Silently fail
    }
}

fun Context.openSearch(
    query: String? = null,
    engine: WebSearchEngine = WebSearchEngine.DUCKDUCKGO,
) {
    try {
        val url = engine.buildSearchUrl(query.orEmpty())
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    } catch (e: Exception) {
        showToast(AppLocale.localizedString(this, R.string.toast_no_browser))
    }
}

fun Context.openAppInfo(
    packageName: String,
    activityClassName: String? = null,
    userHandle: UserHandle = Process.myUserHandle(),
) {
    try {
        if (activityClassName != null) {
            val launcherApps = getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            if (launcherApps != null) {
                launcherApps.startAppDetailsActivity(
                    ComponentName(packageName, activityClassName),
                    userHandle,
                    null,
                    null,
                )
                return
            }
        }
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    } catch (e: Exception) {
        showToast(AppLocale.localizedString(this, R.string.toast_cannot_open_app_info))
    }
}

fun Context.uninstallApp(
    packageName: String,
    userHandle: UserHandle = Process.myUserHandle(),
) {
    try {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
            putExtra(Intent.EXTRA_USER, userHandle)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    } catch (e: Exception) {
        showToast(AppLocale.localizedString(this, R.string.toast_cannot_uninstall))
    }
}

fun Context.showToast(message: String) {
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}

fun Context.openDefaultLauncherSettings() {
    try {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    } catch (e: Exception) {
        showToast(AppLocale.localizedString(this, R.string.toast_cannot_open_launcher_settings))
    }
}

/**
 * Launch options for starting another app's PendingIntent or IntentSender from the foreground
 * launcher. API 34+ blocks the start without this opt-in while `PendingIntent.send()` still
 * returns normally.
 */
@SuppressLint("NewApi")
internal fun pendingIntentStartOptions(sdkInt: Int = Build.VERSION.SDK_INT): Bundle? {
    if (sdkInt < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return null
    val options = ActivityOptions.makeBasic()
    if (sdkInt >= Build.VERSION_CODES.BAKLAVA) {
        options.setPendingIntentBackgroundActivityStartMode(
            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_IF_VISIBLE,
        )
    } else {
        @Suppress("DEPRECATION")
        options.setPendingIntentBackgroundActivityStartMode(
            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
        )
    }
    return options.toBundle()
}

/**
 * Sends [pendingIntent] (e.g. a notification's `contentIntent` or a media session's
 * `sessionActivity`) from [this] context with [pendingIntentStartOptions], which API 34+ requires
 * for another app's PendingIntent. Returns false when there is no PendingIntent or when `send`
 * throws, so callers can fall back to launching the app directly.
 */
internal fun Context.sendPendingIntent(pendingIntent: PendingIntent?): Boolean {
    if (pendingIntent == null) return false
    return try {
        pendingIntent.send(
            this,
            0,
            null,
            null,
            null,
            null,
            pendingIntentStartOptions(),
        )
        true
    } catch (_: Exception) {
        false
    }
}

/**
 * Starts a system-provided [IntentSender] (e.g. `LauncherApps.getPrivateSpaceSettingsIntent()`)
 * from the foreground launcher, opting in to the sender's activity-start privileges on API 34+.
 */
fun Context.startSystemIntentSender(sender: IntentSender?): Boolean {
    if (sender == null) return false
    return try {
        startIntentSender(sender, null, 0, 0, 0, pendingIntentStartOptions())
        true
    } catch (_: Exception) {
        false
    }
}

private const val GOOGLE_SEARCH_PACKAGE = "com.google.android.googlequicksearchbox"
private const val GEMINI_APP_PACKAGE = "com.google.android.apps.bard"

private fun Context.tryStartActivity(intent: Intent?): Boolean {
    if (intent == null) return false
    return try {
        startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}

fun Context.openGeminiText() {
    val bardLaunch = packageManager.getLaunchIntentForPackage(GEMINI_APP_PACKAGE)
        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (tryStartActivity(bardLaunch)) return

    val targetedAssist = Intent(Intent.ACTION_ASSIST)
        .setPackage(GOOGLE_SEARCH_PACKAGE)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (tryStartActivity(targetedAssist)) return

    val genericAssist = Intent(Intent.ACTION_ASSIST)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (tryStartActivity(genericAssist)) return

    showToast(AppLocale.localizedString(this, R.string.toast_gemini_not_found))
}

fun Context.openGeminiVoice() {
    val voiceAssist = Intent("android.intent.action.VOICE_ASSIST")
        .setPackage(GOOGLE_SEARCH_PACKAGE)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (tryStartActivity(voiceAssist)) return

    val voiceCommand = Intent(Intent.ACTION_VOICE_COMMAND)
        .setPackage(GOOGLE_SEARCH_PACKAGE)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (tryStartActivity(voiceCommand)) return

    openGeminiText()
}

fun Context.openGeminiApp() {
    val bardLaunch = packageManager.getLaunchIntentForPackage(GEMINI_APP_PACKAGE)
        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (tryStartActivity(bardLaunch)) return

    openGeminiText()
}

fun Context.openCalendarEvent(
    eventId: Long,
    startMillis: Long,
    endMillis: Long,
) {
    val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (!tryStartActivity(intent)) {
        val fallbackUri = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
        val fallback = Intent(Intent.ACTION_VIEW, fallbackUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        tryStartActivity(fallback)
    }
}

fun Context.insertCalendarEvent(
    startMillis: Long,
    endMillis: Long = startMillis + 3_600_000L,
    allDay: Boolean = false,
    title: String? = null,
) {
    val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI).apply {
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
        if (allDay) {
            putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
        }
        if (!title.isNullOrBlank()) {
            putExtra(CalendarContract.Events.TITLE, title.trim())
        }
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (!tryStartActivity(intent)) {
        showToast(AppLocale.localizedString(this, R.string.toast_no_calendar_app))
    }
}

fun Context.toggleTorch(enable: Boolean): Boolean? {
    return runCatching {
        val camManager = getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return null
        val cameraId = camManager.cameraIdList.firstOrNull { id ->
            val chars = camManager.getCameraCharacteristics(id)
            val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            val lensFacing = chars.get(CameraCharacteristics.LENS_FACING)
            hasFlash && lensFacing == CameraCharacteristics.LENS_FACING_BACK
        } ?: camManager.cameraIdList.firstOrNull { id ->
            camManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return null
        camManager.setTorchMode(cameraId, enable)
        enable
    }.getOrNull()
}

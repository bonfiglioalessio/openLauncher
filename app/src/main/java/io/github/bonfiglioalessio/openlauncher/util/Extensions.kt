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
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.widget.Toast
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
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

fun Context.openUrl(url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    } catch (_: Exception) {
        showToast(AppLocale.localizedString(this, R.string.toast_no_browser))
    }
}

fun Context.openAssistantSearch(
    query: String,
    engine: AssistantSearchEngine = AssistantSearchEngine.GEMINI,
) {
    val trimmed = query.trim()
    val sharePkg = engine.sharePackage
    if (!sharePkg.isNullOrBlank() && trimmed.isNotEmpty()) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, trimmed)
            setPackage(sharePkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (shareIntent.resolveActivity(packageManager) != null && tryStartActivity(shareIntent)) {
            return
        }
    }
    try {
        val url = engine.buildSearchUrl(trimmed)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    } catch (_: Exception) {
        showToast(AppLocale.localizedString(this, R.string.toast_no_browser))
    }
}

fun Context.openQuickWebSearch(engine: WebSearchEngine = WebSearchEngine.DUCKDUCKGO) {
    if (engine == WebSearchEngine.GOOGLE) {
        val webSearch = Intent(Intent.ACTION_WEB_SEARCH)
            .setPackage(GOOGLE_SEARCH_PACKAGE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (webSearch.resolveActivity(packageManager) != null && tryStartActivity(webSearch)) return

        val globalSearch = Intent("android.search.action.GLOBAL_SEARCH")
            .setPackage(GOOGLE_SEARCH_PACKAGE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (globalSearch.resolveActivity(packageManager) != null && tryStartActivity(globalSearch)) return
    }

    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(engine.homeUrl))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    } catch (_: Exception) {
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

/** AOSP settings pages without a public constant; OEM ROMs such as MIUI may not have them. */
private const val ACTION_LOCK_SCREEN_SETTINGS = "android.settings.LOCK_SCREEN_SETTINGS"
private const val ACTION_NOTIFICATION_SETTINGS = "android.settings.NOTIFICATION_SETTINGS"

internal fun buildWallpaperChooserIntent(title: String): Intent =
    Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

/**
 * Opens the system chooser of wallpaper apps (wallpaper picker, live wallpapers, Photos…). The
 * chosen app sets the wallpaper itself, so this needs neither SET_WALLPAPER nor storage access.
 */
fun Context.openWallpaperPicker() {
    val pick = Intent(Intent.ACTION_SET_WALLPAPER)
    // A chooser with no targets still opens, empty, so check first.
    val hasPicker = packageManager.queryIntentActivities(pick, PackageManager.MATCH_DEFAULT_ONLY).isNotEmpty()
    if (hasPicker) {
        val title = AppLocale.localizedString(this, R.string.settings_wallpaper)
        if (tryStartActivity(buildWallpaperChooserIntent(title))) return
    }
    openSettingsPage(Settings.ACTION_DISPLAY_SETTINGS)
}

fun Context.openLockScreenSettings() = openSettingsPage(ACTION_LOCK_SCREEN_SETTINGS)

fun Context.openNotificationSettings() = openSettingsPage(ACTION_NOTIFICATION_SETTINGS)

fun Context.openDreamSettings() {
    for (candidate in listOf(Settings.ACTION_DREAM_SETTINGS, Settings.ACTION_DISPLAY_SETTINGS, Settings.ACTION_SETTINGS)) {
        if (tryStartActivity(Intent(candidate).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) return
    }
    showToast(AppLocale.localizedString(this, R.string.toast_cannot_open_system_settings))
}

fun Context.openBatterySettings() {
    val intent = Intent(Intent.ACTION_POWER_USAGE_SUMMARY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (!tryStartActivity(intent)) {
        openSettingsPage(Settings.ACTION_SETTINGS)
    }
}

fun Context.openStorageSettings() {
    val intent = Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (!tryStartActivity(intent)) {
        openSettingsPage(Settings.ACTION_SETTINGS)
    }
}

internal val KNOWN_WEATHER_PACKAGES: List<String> = listOf(
    "org.breezyweather",
    "org.breezyweather.debug",
    "wangdaye.com.geometricweather",
    "com.google.android.apps.weather",
    "com.sec.android.daemonapp",
    "com.miui.weather2",
)

private const val CATEGORY_APP_WEATHER = "android.intent.category.APP_WEATHER"

internal fun resolveDefaultWeatherPackage(
    installedPackages: Collection<String>,
    categoryPackage: String?,
): String? {
    for (pkg in KNOWN_WEATHER_PACKAGES) {
        if (pkg in installedPackages) return pkg
    }
    return categoryPackage?.takeIf { it.isNotBlank() }
}

/** Returns true if [preferredPackageName], a known weather provider, or a weather category handler can be launched. */
fun Context.canOpenWeatherApp(preferredPackageName: String? = null): Boolean {
    if (!preferredPackageName.isNullOrBlank() &&
        packageManager.getLaunchIntentForPackage(preferredPackageName) != null
    ) {
        return true
    }
    if (KNOWN_WEATHER_PACKAGES.any { packageManager.getLaunchIntentForPackage(it) != null }) {
        return true
    }
    val selector = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, CATEGORY_APP_WEATHER)
    return selector.resolveActivity(packageManager) != null
}

/**
 * Opens the preferred weather app, an installed known weather provider (Breezy Weather first),
 * or the system weather category handler. Returns false if no weather app is available.
 */
fun Context.openWeatherApp(preferredPackageName: String? = null): Boolean {
    if (!preferredPackageName.isNullOrBlank()) {
        val explicit = packageManager.getLaunchIntentForPackage(preferredPackageName)
        if (explicit != null && tryStartActivity(explicit.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
            return true
        }
    }
    for (pkg in KNOWN_WEATHER_PACKAGES) {
        val launch = packageManager.getLaunchIntentForPackage(pkg) ?: continue
        if (tryStartActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
            return true
        }
    }
    val selector = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, CATEGORY_APP_WEATHER)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return tryStartActivity(selector)
}

/** Opens the settings page for [action], or the main Settings screen where the ROM lacks it. */
private fun Context.openSettingsPage(action: String) {
    for (candidate in listOf(action, Settings.ACTION_SETTINGS)) {
        if (tryStartActivity(Intent(candidate).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) return
    }
    showToast(AppLocale.localizedString(this, R.string.toast_cannot_open_system_settings))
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
 * Sends [pendingIntent] (e.g. a notification's `contentIntent`, action intent or a media
 * session's `sessionActivity`) from [this] context with [pendingIntentStartOptions], which
 * API 34+ requires for another app's PendingIntent. Returns false when there is no PendingIntent
 * or when `send` throws, so callers can fall back cleanly.
 */
internal fun Context.sendPendingIntent(
    pendingIntent: PendingIntent?,
    fillInIntent: Intent? = null,
): Boolean {
    if (pendingIntent == null) return false
    return try {
        pendingIntent.send(
            this,
            0,
            fillInIntent,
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

private val KNOWN_CLOCK_PACKAGES = listOf(
    "com.google.android.deskclock",
    "com.sec.android.app.clockpackage",
    "com.android.deskclock",
    "com.oneplus.deskclock",
    "com.coloros.alarmclock",
    "com.miui.deskclock",
    "com.huawei.deskclock",
    "com.asus.deskclock",
    "com.htc.android.worldclock",
    "com.sonyericsson.organizer",
    "org.fossify.clock",
)

/**
 * Opens the user's Clock app via its main launcher activity so tapping the Home clock does not
 * require `com.android.alarm.permission.SET_ALARM` (which OEMs enforce on `ACTION_SHOW_ALARMS`).
 */
fun Context.openClockApp(): Boolean {
    fun launchPackageMain(pkg: String?): Boolean {
        if (pkg.isNullOrBlank() || pkg == "android") return false
        val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return tryStartActivity(launchIntent)
    }

    val alarmActions = listOf(AlarmClock.ACTION_SHOW_ALARMS, AlarmClock.ACTION_SET_ALARM)
    for (action in alarmActions) {
        val intent = Intent(action)
        val defaultPkg = packageManager
            .resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo
            ?.packageName
        if (launchPackageMain(defaultPkg)) return true

        val candidates = packageManager
            .queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            .mapNotNull { it.activityInfo?.packageName }
            .distinct()
        for (pkg in candidates) {
            if (launchPackageMain(pkg)) return true
        }
    }

    for (pkg in KNOWN_CLOCK_PACKAGES) {
        if (launchPackageMain(pkg)) return true
    }

    val fallback = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return fallback.resolveActivity(packageManager) != null && tryStartActivity(fallback)
}

/**
 * Opens the clock app chosen in Settings, launching it through [AppLauncher] for another profile
 * (PackageManager cannot start a Work profile activity) or its picked activity for the current
 * profile. Falls back to the automatic [openClockApp] when no app is selected, when the selection
 * is gone, or when it cannot be started.
 */
fun Context.openClockApp(selectedApp: AppInfo?): Boolean {
    if (selectedApp == null) return openClockApp()
    val launched = if (selectedApp.userSerialNumber != 0L) {
        AppLauncher.launch(
            context = this,
            packageName = selectedApp.packageName,
            activityClassName = selectedApp.activityClassName,
            userHandle = selectedApp.userHandle,
        )
    } else {
        // Keep the launcher intent's package guard, but launch the exact activity the user picked.
        val intent = packageManager.getLaunchIntentForPackage(selectedApp.packageName)
            ?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                selectedApp.activityClassName
                    ?.takeIf { it.isNotBlank() }
                    ?.let { component = ComponentName(selectedApp.packageName, it) }
            }
        tryStartActivity(intent)
    }
    return if (launched) true else openClockApp()
}

/**
 * The chosen clock app's package when it belongs to the current (personal) profile, so quick
 * alarm/timer intents can target it. A Work profile clock app cannot be addressed by them.
 */
internal fun preferredPersonalClockPackage(
    clockAppKey: String?,
    resolveApp: (String) -> AppInfo?,
): String? = clockAppKey
    ?.let(resolveApp)
    ?.takeIf { it.userSerialNumber == 0L }
    ?.packageName

internal fun buildSetTimerIntent(
    totalSeconds: Int,
    message: String? = null,
    skipUi: Boolean = true,
    preferredPackage: String? = null,
): Intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
    putExtra(AlarmClock.EXTRA_LENGTH, totalSeconds)
    putExtra(AlarmClock.EXTRA_SKIP_UI, skipUi)
    if (!message.isNullOrBlank()) {
        putExtra(AlarmClock.EXTRA_MESSAGE, message.trim())
    }
    if (!preferredPackage.isNullOrBlank()) setPackage(preferredPackage)
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

internal fun buildSetAlarmIntent(
    hour: Int,
    minute: Int,
    message: String? = null,
    skipUi: Boolean = true,
    preferredPackage: String? = null,
): Intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
    putExtra(AlarmClock.EXTRA_HOUR, hour)
    putExtra(AlarmClock.EXTRA_MINUTES, minute)
    putExtra(AlarmClock.EXTRA_SKIP_UI, skipUi)
    if (!message.isNullOrBlank()) {
        putExtra(AlarmClock.EXTRA_MESSAGE, message.trim())
    }
    if (!preferredPackage.isNullOrBlank()) setPackage(preferredPackage)
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

fun Context.startQuickTimer(
    totalSeconds: Int,
    message: String? = null,
    preferredPackage: String? = null,
): Boolean {
    if (!preferredPackage.isNullOrBlank()) {
        val targeted = buildSetTimerIntent(
            totalSeconds = totalSeconds,
            message = message,
            skipUi = true,
            preferredPackage = preferredPackage,
        )
        if (tryStartActivity(targeted)) return true
    }
    val intent = buildSetTimerIntent(totalSeconds = totalSeconds, message = message, skipUi = true)
    if (tryStartActivity(intent)) return true
    showToast(AppLocale.localizedString(this, R.string.toast_clock_app_not_found))
    return false
}

fun Context.setQuickAlarm(
    hour: Int,
    minute: Int,
    message: String? = null,
    preferredPackage: String? = null,
): Boolean {
    if (!preferredPackage.isNullOrBlank()) {
        val targeted = buildSetAlarmIntent(
            hour = hour,
            minute = minute,
            message = message,
            skipUi = true,
            preferredPackage = preferredPackage,
        )
        if (tryStartActivity(targeted)) return true
    }
    val intent = buildSetAlarmIntent(hour = hour, minute = minute, message = message, skipUi = true)
    if (tryStartActivity(intent)) return true
    showToast(AppLocale.localizedString(this, R.string.toast_clock_app_not_found))
    return false
}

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

fun Context.openVoiceAssistantPackage(packageName: String): Boolean {
    if (packageName.isBlank()) return false
    val voiceAssist = Intent("android.intent.action.VOICE_ASSIST")
        .setPackage(packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (tryStartActivity(voiceAssist)) return true

    val voiceCommand = Intent(Intent.ACTION_VOICE_COMMAND)
        .setPackage(packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return tryStartActivity(voiceCommand)
}

internal fun buildCalendarEventIntents(
    eventId: Long,
    startMillis: Long,
    endMillis: Long,
    preferredPackage: String? = null,
): List<Intent> {
    val eventUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
    val timeUri = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
    val timedUri = ContentUris.appendId(timeUri.buildUpon(), startMillis).build()

    fun viewEventIntent(pkg: String?): Intent = Intent(Intent.ACTION_VIEW, eventUri).apply {
        if (!pkg.isNullOrBlank()) setPackage(pkg)
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun viewTimeIntent(uri: Uri, pkg: String?): Intent = Intent(Intent.ACTION_VIEW, uri).apply {
        if (!pkg.isNullOrBlank()) setPackage(pkg)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    return buildList {
        if (!preferredPackage.isNullOrBlank()) {
            add(viewEventIntent(preferredPackage))
            add(viewTimeIntent(timedUri, preferredPackage))
        }
        add(viewEventIntent(null))
        add(viewTimeIntent(timeUri, null))
    }
}

fun Context.openCalendarEvent(
    eventId: Long,
    startMillis: Long,
    endMillis: Long,
    preferredPackage: String? = null,
) {
    val intents = buildCalendarEventIntents(eventId, startMillis, endMillis, preferredPackage)
    if (!preferredPackage.isNullOrBlank()) {
        for (intent in intents.take(2)) {
            if (tryStartActivity(intent)) return
        }
        val launch = packageManager.getLaunchIntentForPackage(preferredPackage)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (tryStartActivity(launch)) return
    }
    val untargeted = if (!preferredPackage.isNullOrBlank()) intents.drop(2) else intents
    for (intent in untargeted) {
        if (tryStartActivity(intent)) return
    }
}

fun Context.insertCalendarEvent(
    startMillis: Long,
    endMillis: Long = startMillis + 3_600_000L,
    allDay: Boolean = false,
    title: String? = null,
    preferredPackage: String? = null,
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
    if (!preferredPackage.isNullOrBlank()) {
        val targeted = Intent(intent).setPackage(preferredPackage)
        if (tryStartActivity(targeted)) return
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

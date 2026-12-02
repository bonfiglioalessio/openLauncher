package com.ykatchou.ylauncher.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Process
import android.os.UserHandle
import android.provider.Settings
import android.widget.Toast
import java.lang.reflect.Method

fun Context.openDialerApp() {
    try {
        val intent = Intent(Intent.ACTION_DIAL)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    } catch (e: Exception) {
        showToast("No dialer app found")
    }
}

fun Context.openCameraApp() {
    try {
        val intent = Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    } catch (e: Exception) {
        showToast("No camera app found")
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

fun Context.openSearch(query: String? = null) {
    try {
        val encoded = Uri.encode(query?.trim() ?: "")
        val url = "https://duckduckgo.com/?q=$encoded"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    } catch (e: Exception) {
        showToast("No browser found")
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
        showToast("Cannot open app info")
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
        showToast("Cannot uninstall app")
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
        showToast("Cannot open launcher settings")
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
    val targetedAssist = Intent(Intent.ACTION_ASSIST)
        .setPackage(GOOGLE_SEARCH_PACKAGE)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (tryStartActivity(targetedAssist)) return

    val bardLaunch = packageManager.getLaunchIntentForPackage(GEMINI_APP_PACKAGE)
        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (tryStartActivity(bardLaunch)) return

    val genericAssist = Intent(Intent.ACTION_ASSIST)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (tryStartActivity(genericAssist)) return

    showToast("Gemini non trovato")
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

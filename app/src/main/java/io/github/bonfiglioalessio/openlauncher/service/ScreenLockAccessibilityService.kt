package io.github.bonfiglioalessio.openlauncher.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent

/**
 * Minimal AccessibilityService used exclusively to trigger GLOBAL_ACTION_LOCK_SCREEN
 * when the user double-taps empty wallpaper space on Home.
 * Reads zero screen content (`canRetrieveWindowContent="false"`) and ignores all events.
 */
class ScreenLockAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeInstance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        if (activeInstance === this) {
            activeInstance = null
        }
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var activeInstance: ScreenLockAccessibilityService? = null

        fun componentName(context: Context): ComponentName =
            ComponentName(context, ScreenLockAccessibilityService::class.java)

        fun isServiceListed(
            enabledSetting: String?,
            fullName: String,
            shortName: String,
        ): Boolean {
            if (enabledSetting.isNullOrBlank()) return false
            return enabledSetting.split(':').any { it == fullName || it == shortName }
        }

        fun isEnabled(context: Context): Boolean {
            if (activeInstance != null) return true
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            )
            val component = componentName(context)
            return isServiceListed(
                enabledSetting = enabled,
                fullName = component.flattenToString(),
                shortName = component.flattenToShortString(),
            )
        }

        fun lockScreen(): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
            val service = activeInstance ?: return false
            return service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        }

        fun openSettings(context: Context) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
}

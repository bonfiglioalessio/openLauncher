package io.github.bonfiglioalessio.openlauncher

import android.app.Application
import android.content.Context
import io.github.bonfiglioalessio.openlauncher.util.AppIconCache
import io.github.bonfiglioalessio.openlauncher.util.AppLocale
import io.github.bonfiglioalessio.openlauncher.util.CrashHandler
import io.github.bonfiglioalessio.openlauncher.util.ShortcutIconCache
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class OpenLauncherApp : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocale.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        Thread.setDefaultUncaughtExceptionHandler(
            CrashHandler(this, Thread.getDefaultUncaughtExceptionHandler())
        )
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        AppIconCache.trimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) ShortcutIconCache.clear()
    }
}

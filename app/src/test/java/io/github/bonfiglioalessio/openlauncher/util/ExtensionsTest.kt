package io.github.bonfiglioalessio.openlauncher.util

import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageInfo
import android.content.pm.ResolveInfo
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.provider.AlarmClock
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class ExtensionsTest {

    @Test
    @Config(sdk = [35])
    fun `pendingIntentStartOptions returns null below API 34 and bundles the start mode on API 34+`() {
        assertNull(pendingIntentStartOptions(sdkInt = Build.VERSION_CODES.TIRAMISU))
        assertTrue(pendingIntentStartOptions(sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE) != null)
        assertTrue(pendingIntentStartOptions(sdkInt = Build.VERSION_CODES.BAKLAVA) != null)
    }

    @Test
    fun `sendPendingIntent sends active PendingIntents and returns false for null or canceled ones`() {
        val app = RuntimeEnvironment.getApplication()
        assertFalse(app.sendPendingIntent(null))

        val pendingIntent = PendingIntent.getActivity(
            app,
            0,
            Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://example.com/item")),
            PendingIntent.FLAG_IMMUTABLE,
        )
        assertTrue(app.sendPendingIntent(pendingIntent))

        pendingIntent.cancel()
        assertFalse(app.sendPendingIntent(pendingIntent))
    }

    @Test
    fun `uninstallApp attaches EXTRA_USER for target UserHandle`() {
        val app = RuntimeEnvironment.getApplication()
        val userHandle: UserHandle = Process.myUserHandle()

        app.uninstallApp("com.example.workapp", userHandle)

        val startedIntent = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_DELETE, startedIntent.action)
        assertEquals("package:com.example.workapp", startedIntent.dataString)
        @Suppress("DEPRECATION")
        assertEquals(userHandle, startedIntent.getParcelableExtra<UserHandle>(Intent.EXTRA_USER))
    }

    @Test
    fun `WebSearchEngine buildSearchUrl encodes query cleanly for all engines`() {
        assertEquals("https://duckduckgo.com/?q=hello%20world", WebSearchEngine.DUCKDUCKGO.buildSearchUrl(" hello world "))
        assertEquals("https://www.google.com/search?q=c%2B%2B", WebSearchEngine.GOOGLE.buildSearchUrl("c++"))
        assertEquals("https://www.startpage.com/sp/search?query=pixel", WebSearchEngine.STARTPAGE.buildSearchUrl("pixel"))
        assertEquals("https://search.brave.com/search?q=kotlin", WebSearchEngine.BRAVE.buildSearchUrl("kotlin"))
        assertEquals("https://kagi.com/search?q=launcher", WebSearchEngine.KAGI.buildSearchUrl("launcher"))
    }

    @Test
    fun `openSearch starts ACTION_VIEW with selected engine URI`() {
        val app = RuntimeEnvironment.getApplication()

        app.openSearch("open launcher", WebSearchEngine.GOOGLE)

        val startedIntent = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, startedIntent.action)
        assertEquals("https://www.google.com/search?q=open%20launcher", startedIntent.dataString)
    }

    @Test
    fun `openGeminiText prefers Gemini app over Google Search assist when installed`() {
        val app = RuntimeEnvironment.getApplication()
        val shadowPm = Shadows.shadowOf(app.packageManager)

        val geminiPkg = PackageInfo().apply { packageName = "com.google.android.apps.bard" }
        shadowPm.installPackage(geminiPkg)
        val geminiIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setPackage("com.google.android.apps.bard")
        }
        val geminiResolve = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "com.google.android.apps.bard"
                name = "com.google.android.apps.bard.shellapp.BardEntryPointActivity"
            }
        }
        shadowPm.addResolveInfoForIntent(geminiIntent, geminiResolve)

        app.openGeminiText()

        val started = Shadows.shadowOf(app).nextStartedActivity
        assertEquals("com.google.android.apps.bard", started.component?.packageName)
    }

    @Test
    fun `openQuickWebSearch opens engine home URL and prefers Google ACTION_WEB_SEARCH when available`() {
        val app = RuntimeEnvironment.getApplication()
        app.openQuickWebSearch(WebSearchEngine.DUCKDUCKGO)
        val ddgIntent = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, ddgIntent.action)
        assertEquals("https://duckduckgo.com/", ddgIntent.dataString)

        // Without Google Search installed, GOOGLE falls back to https://www.google.com/
        app.openQuickWebSearch(WebSearchEngine.GOOGLE)
        val googleFallback = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, googleFallback.action)
        assertEquals("https://www.google.com/", googleFallback.dataString)

        // With Google Search ACTION_WEB_SEARCH registered, it targets com.google.android.googlequicksearchbox
        val shadowPm = Shadows.shadowOf(app.packageManager)
        val webSearchIntent = Intent(Intent.ACTION_WEB_SEARCH)
            .setPackage("com.google.android.googlequicksearchbox")
        shadowPm.addResolveInfoForIntent(
            webSearchIntent,
            ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    packageName = "com.google.android.googlequicksearchbox"
                    name = "com.google.android.googlequicksearchbox.SearchActivity"
                }
            },
        )
        app.openQuickWebSearch(WebSearchEngine.GOOGLE)
        val googleNative = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_WEB_SEARCH, googleNative.action)
        assertEquals("com.google.android.googlequicksearchbox", googleNative.`package`)
    }

    @Test
    fun `openClockApp launches main activity of ACTION_SHOW_ALARMS handler`() {
        val app = RuntimeEnvironment.getApplication()
        val shadowPm = Shadows.shadowOf(app.packageManager)

        val clockPkg = "com.example.clock"
        shadowPm.installPackage(PackageInfo().apply { packageName = clockPkg })
        shadowPm.addResolveInfoForIntent(
            Intent(AlarmClock.ACTION_SHOW_ALARMS),
            ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    packageName = clockPkg
                    name = "$clockPkg.AlarmsActivity"
                }
            },
        )
        shadowPm.addResolveInfoForIntent(
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setPackage(clockPkg)
            },
            ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    packageName = clockPkg
                    name = "$clockPkg.MainClockActivity"
                }
            },
        )

        assertTrue(app.openClockApp())

        val started = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_MAIN, started.action)
        assertEquals(clockPkg, started.component?.packageName)
        assertEquals("$clockPkg.MainClockActivity", started.component?.className)
    }

    @Test
    fun `openClockApp skips android resolver and launches queryIntentActivities candidate`() {
        val app = RuntimeEnvironment.getApplication()
        val shadowPm = Shadows.shadowOf(app.packageManager)

        val clockPkg = "com.example.altclock"
        shadowPm.installPackage(PackageInfo().apply { packageName = clockPkg })
        val showAlarms = Intent(AlarmClock.ACTION_SHOW_ALARMS)
        shadowPm.addResolveInfoForIntent(
            showAlarms,
            ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    packageName = "android"
                    name = "com.android.internal.app.ResolverActivity"
                }
            },
        )
        shadowPm.addResolveInfoForIntent(
            showAlarms,
            ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    packageName = clockPkg
                    name = "$clockPkg.AlarmHandler"
                }
            },
        )
        shadowPm.addResolveInfoForIntent(
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setPackage(clockPkg)
            },
            ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    packageName = clockPkg
                    name = "$clockPkg.LauncherActivity"
                }
            },
        )

        assertTrue(app.openClockApp())

        val started = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_MAIN, started.action)
        assertEquals(clockPkg, started.component?.packageName)
    }

    @Test
    fun `openClockApp falls back to known clock package when alarm intents do not resolve`() {
        val app = RuntimeEnvironment.getApplication()
        val shadowPm = Shadows.shadowOf(app.packageManager)

        val googleClock = "com.google.android.deskclock"
        shadowPm.installPackage(PackageInfo().apply { packageName = googleClock })
        shadowPm.addResolveInfoForIntent(
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setPackage(googleClock)
            },
            ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    packageName = googleClock
                    name = "com.android.deskclock.DeskClock"
                }
            },
        )

        assertTrue(app.openClockApp())

        val started = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_MAIN, started.action)
        assertEquals(googleClock, started.component?.packageName)
    }

    @Test
    fun `openClockApp falls back to ACTION_SHOW_ALARMS when no launchable clock package exists`() {
        val app = RuntimeEnvironment.getApplication()
        val shadowPm = Shadows.shadowOf(app.packageManager)

        // With nothing resolving ACTION_SHOW_ALARMS, Android cannot start it and returns false.
        assertFalse(app.openClockApp())

        // Install a handler for ACTION_SHOW_ALARMS without a launcher entry to hit the last-resort intent.
        val clockPkg = "com.example.hiddenclock"
        shadowPm.installPackage(PackageInfo().apply { packageName = clockPkg })
        shadowPm.addResolveInfoForIntent(
            Intent(AlarmClock.ACTION_SHOW_ALARMS),
            ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    packageName = clockPkg
                    name = "$clockPkg.AlarmsOnlyActivity"
                }
            },
        )

        assertTrue(app.openClockApp())

        val started = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(AlarmClock.ACTION_SHOW_ALARMS, started.action)
    }

    @Test
    fun `openClockApp with selected app launches that app instead of the default alarm handler`() {
        val app = RuntimeEnvironment.getApplication()
        val shadowPm = Shadows.shadowOf(app.packageManager)

        val selectedPkg = "com.example.chosenclock"
        val oemPkg = "com.example.oemclock"
        for (pkg in listOf(selectedPkg, oemPkg)) {
            shadowPm.installPackage(PackageInfo().apply { packageName = pkg })
            shadowPm.addResolveInfoForIntent(
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    setPackage(pkg)
                },
                ResolveInfo().apply {
                    activityInfo = ActivityInfo().apply {
                        packageName = pkg
                        name = "$pkg.MainActivity"
                    }
                },
            )
        }
        shadowPm.addResolveInfoForIntent(
            Intent(AlarmClock.ACTION_SHOW_ALARMS),
            ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    packageName = oemPkg
                    name = "$oemPkg.AlarmsActivity"
                }
            },
        )
        val selected = AppInfo(
            appLabel = "Chosen clock",
            packageName = selectedPkg,
            activityClassName = "$selectedPkg.SecondaryActivity",
            userHandle = Process.myUserHandle(),
        )

        assertTrue(app.openClockApp(selected))

        val started = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_MAIN, started.action)
        assertEquals(selectedPkg, started.component?.packageName)
        assertEquals("$selectedPkg.SecondaryActivity", started.component?.className)
    }

    @Test
    fun `openClockApp launches a Work profile clock through LauncherApps`() {
        val app = RuntimeEnvironment.getApplication()
        val launcherApps = mockk<LauncherApps>(relaxed = true)
        val userHandle = Process.myUserHandle()
        val context = object : ContextWrapper(app) {
            override fun getSystemService(name: String): Any? =
                if (name == Context.LAUNCHER_APPS_SERVICE) launcherApps else super.getSystemService(name)
        }
        val activityClass = "com.example.workclock.MainActivity"
        val selected = AppInfo(
            appLabel = "Work clock",
            packageName = "com.example.workclock",
            activityClassName = activityClass,
            userHandle = userHandle,
            userSerialNumber = 10L,
        )

        assertTrue(context.openClockApp(selected))

        verify(exactly = 1) {
            launcherApps.startMainActivity(
                ComponentName(selected.packageName, activityClass),
                userHandle,
                null,
                null,
            )
        }
        assertNull(Shadows.shadowOf(app).nextStartedActivity)
    }

    @Test
    fun `preferredPersonalClockPackage accepts personal apps and ignores work or missing`() {
        fun app(pkg: String, serial: Long) = AppInfo(
            appLabel = pkg,
            packageName = pkg,
            activityClassName = "$pkg.MainActivity",
            userHandle = Process.myUserHandle(),
            userSerialNumber = serial,
        )
        val apps = mapOf(
            "com.personal.clock|0" to app("com.personal.clock", 0L),
            "com.work.clock|10" to app("com.work.clock", 10L),
        )
        val resolve: (String) -> AppInfo? = apps::get

        assertEquals("com.personal.clock", preferredPersonalClockPackage("com.personal.clock|0", resolve))
        assertNull(preferredPersonalClockPackage("com.work.clock|10", resolve))
        assertNull(preferredPersonalClockPackage("com.missing.clock|0", resolve))
        assertNull(preferredPersonalClockPackage(null, resolve))
    }

    @Test
    fun `openClockApp with missing selected app falls back to the automatic clock choice`() {
        val app = RuntimeEnvironment.getApplication()
        val shadowPm = Shadows.shadowOf(app.packageManager)

        val oemPkg = "com.example.oemclock"
        shadowPm.installPackage(PackageInfo().apply { packageName = oemPkg })
        shadowPm.addResolveInfoForIntent(
            Intent(AlarmClock.ACTION_SHOW_ALARMS),
            ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    packageName = oemPkg
                    name = "$oemPkg.AlarmsActivity"
                }
            },
        )
        shadowPm.addResolveInfoForIntent(
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setPackage(oemPkg)
            },
            ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    packageName = oemPkg
                    name = "$oemPkg.MainActivity"
                }
            },
        )
        val missing = AppInfo(
            appLabel = "Gone clock",
            packageName = "com.example.goneclock",
            activityClassName = "com.example.goneclock.MainActivity",
            userHandle = Process.myUserHandle(),
        )

        assertTrue(app.openClockApp(missing))

        val started = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_MAIN, started.action)
        assertEquals(oemPkg, started.component?.packageName)
    }

    @Test
    fun `startQuickTimer and setQuickAlarm target preferred package then fall back untargeted`() {
        val app = RuntimeEnvironment.getApplication()
        val shadowPm = Shadows.shadowOf(app.packageManager)

        val clockPkg = "com.example.deskclock"
        shadowPm.installPackage(PackageInfo().apply { packageName = clockPkg })
        shadowPm.addResolveInfoForIntent(
            Intent(AlarmClock.ACTION_SET_TIMER).setPackage(clockPkg),
            ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    packageName = clockPkg
                    name = "$clockPkg.TimerActivity"
                }
            },
        )
        shadowPm.addResolveInfoForIntent(
            Intent(AlarmClock.ACTION_SET_ALARM).setPackage(clockPkg),
            ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    packageName = clockPkg
                    name = "$clockPkg.AlarmActivity"
                }
            },
        )

        assertTrue(app.startQuickTimer(totalSeconds = 60, message = "tea", preferredPackage = clockPkg))
        val timer = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(AlarmClock.ACTION_SET_TIMER, timer.action)
        assertEquals(clockPkg, timer.`package`)
        assertEquals(60, timer.getIntExtra(AlarmClock.EXTRA_LENGTH, -1))
        assertEquals("tea", timer.getStringExtra(AlarmClock.EXTRA_MESSAGE))

        assertTrue(app.setQuickAlarm(hour = 7, minute = 30, message = "gym", preferredPackage = clockPkg))
        val alarm = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(AlarmClock.ACTION_SET_ALARM, alarm.action)
        assertEquals(clockPkg, alarm.`package`)
        assertEquals(7, alarm.getIntExtra(AlarmClock.EXTRA_HOUR, -1))
        assertEquals(30, alarm.getIntExtra(AlarmClock.EXTRA_MINUTES, -1))

        // A preferred package that cannot be started falls back to the untargeted intent.
        val failingTarget = "com.example.missingclock"
        val context = object : ContextWrapper(app) {
            override fun startActivity(intent: Intent) {
                if (intent.`package` == failingTarget) throw ActivityNotFoundException()
                super.startActivity(intent)
            }
        }

        assertTrue(context.startQuickTimer(totalSeconds = 30, preferredPackage = failingTarget))
        val fallbackTimer = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(AlarmClock.ACTION_SET_TIMER, fallbackTimer.action)
        assertNull(fallbackTimer.`package`)

        assertTrue(context.setQuickAlarm(hour = 8, minute = 0, preferredPackage = failingTarget))
        val fallbackAlarm = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(AlarmClock.ACTION_SET_ALARM, fallbackAlarm.action)
        assertNull(fallbackAlarm.`package`)
    }

    @Test
    fun `openClockApp with failing selected app launch falls back to the automatic clock choice`() {
        val app = RuntimeEnvironment.getApplication()
        val shadowPm = Shadows.shadowOf(app.packageManager)

        val selectedPkg = "com.example.brokenclock"
        val oemPkg = "com.example.oemclock"
        for (pkg in listOf(selectedPkg, oemPkg)) {
            shadowPm.installPackage(PackageInfo().apply { packageName = pkg })
            shadowPm.addResolveInfoForIntent(
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    setPackage(pkg)
                },
                ResolveInfo().apply {
                    activityInfo = ActivityInfo().apply {
                        packageName = pkg
                        name = "$pkg.MainActivity"
                    }
                },
            )
        }
        shadowPm.addResolveInfoForIntent(
            Intent(AlarmClock.ACTION_SHOW_ALARMS),
            ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    packageName = oemPkg
                    name = "$oemPkg.AlarmsActivity"
                }
            },
        )
        val context = object : ContextWrapper(app) {
            override fun startActivity(intent: Intent) {
                if (intent.component?.packageName == selectedPkg ||
                    intent.`package` == selectedPkg
                ) {
                    throw ActivityNotFoundException()
                }
                super.startActivity(intent)
            }
        }
        val selected = AppInfo(
            appLabel = "Broken clock",
            packageName = selectedPkg,
            activityClassName = "$selectedPkg.MainActivity",
            userHandle = Process.myUserHandle(),
        )

        assertTrue(context.openClockApp(selected))

        val started = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_MAIN, started.action)
        assertEquals(oemPkg, started.component?.packageName)
    }

    @Test
    fun `resolveDefaultWeatherPackage prefers Breezy Weather, then system category fallback`() {
        assertEquals(
            "org.breezyweather",
            resolveDefaultWeatherPackage(
                installedPackages = listOf("com.google.android.apps.weather", "org.breezyweather"),
                categoryPackage = "com.example.weather",
            ),
        )
        assertEquals(
            "com.example.weather",
            resolveDefaultWeatherPackage(
                installedPackages = emptyList(),
                categoryPackage = "com.example.weather",
            ),
        )
        assertEquals(
            null,
            resolveDefaultWeatherPackage(
                installedPackages = emptyList(),
                categoryPackage = " ",
            ),
        )
    }
}

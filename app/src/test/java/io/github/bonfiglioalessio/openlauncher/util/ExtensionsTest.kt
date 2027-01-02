package io.github.bonfiglioalessio.openlauncher.util

import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageInfo
import android.content.pm.ResolveInfo
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.provider.AlarmClock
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
    fun `WebSearchEngine custom template builds encoded URL and falls back safely`() {
        val customUrl = "https://search.example.com/search?q=%s"

        assertEquals(WebSearchEngine.CUSTOM, WebSearchEngine.fromId(WebSearchEngine.CUSTOM.id))
        assertEquals(
            "https://search.example.com/search?q=a%26b%3Dc%20d",
            WebSearchEngine.CUSTOM.buildSearchUrl(" a&b=c d ", customUrl),
        )
        assertEquals(
            "https://search.example.com/search?q=a%26b%3Dc%20d",
            WebSearchEngine.CUSTOM.buildSearchUrl(" a&b=c d ", "https://search.example.com/search?q={query}"),
        )
        assertEquals(
            "https://search.example.com/find/?lang=en",
            WebSearchEngine.CUSTOM.buildHomeUrl("https://search.example.com/find/%s?lang=en"),
        )
        assertEquals(
            "https://search.example.com:8443/search?q=",
            WebSearchEngine.CUSTOM.buildHomeUrl("https://search.example.com:8443/search?q={searchTerms}"),
        )
        assertEquals(
            "https://search.example.com/search?q=x&pct=100%25",
            WebSearchEngine.CUSTOM.buildSearchUrl("x", "https://search.example.com/search?q=%s&pct=100%25"),
        )
        assertEquals(
            "https://search.example.com/search?q=x&pct=100%",
            WebSearchEngine.CUSTOM.buildSearchUrl("x", "https://search.example.com/search?q=%s&pct=100%"),
        )
        assertEquals(
            "https://duckduckgo.com/?q=fallback",
            WebSearchEngine.CUSTOM.buildSearchUrl("fallback", null),
        )
        assertEquals(
            "https://duckduckgo.com/?q=fallback",
            WebSearchEngine.CUSTOM.buildSearchUrl("fallback", "javascript:alert(%s)"),
        )
        assertEquals(
            "https://duckduckgo.com/?q=fallback",
            WebSearchEngine.CUSTOM.buildSearchUrl("fallback", "https://example.com/search?q="),
        )
        assertEquals(
            "https://duckduckgo.com/",
            WebSearchEngine.CUSTOM.buildHomeUrl("https://example.com/search?q="),
        )
        assertEquals(
            "https://duckduckgo.com/",
            WebSearchEngine.CUSTOM.buildHomeUrl("javascript:alert(%s)"),
        )
    }

    @Test
    fun `custom search URL validation canonicalizes placeholders and rejects invalid templates`() {
        assertEquals(
            "https://search.example.com/search?q=%s",
            normalizeCustomWebSearchUrl("https://search.example.com/search?q=%s"),
        )
        assertEquals(
            "https://search.example.com/search?q=%s",
            normalizeCustomWebSearchUrl("  https://search.example.com/search?q=%s  "),
        )
        assertEquals(
            "https://search.example.com/search?q=%s",
            normalizeCustomWebSearchUrl("\n\t https://search.example.com/search?q={query}\r\n"),
        )
        assertNull(validateCustomWebSearchUrl(" https://search.example.com/search?q=%s"))
        assertNull(validateCustomWebSearchUrl("https://search.example.com/search?q=%s\n"))
        assertEquals(
            "https://search.example.com/search?q=%s",
            normalizeCustomWebSearchUrl("https://search.example.com/search?q={searchTerms}"),
        )
        assertEquals(
            "https://search.example.com/search?q=%s",
            normalizeCustomWebSearchUrl("https://search.example.com/search?q={query}"),
        )
        assertEquals(
            "https://search.example.com/find/%s?lang=en",
            normalizeCustomWebSearchUrl("https://search.example.com/find/%s?lang=en"),
        )
        assertEquals(CustomWebSearchUrlError.BLANK, validateCustomWebSearchUrl("   "))
        assertEquals(CustomWebSearchUrlError.BLANK, validateCustomWebSearchUrl(null))
        assertEquals(CustomWebSearchUrlError.MISSING_PLACEHOLDER, validateCustomWebSearchUrl("https://example.com/search?q=x"))
        assertEquals(
            CustomWebSearchUrlError.MULTIPLE_PLACEHOLDERS,
            validateCustomWebSearchUrl("https://example.com/search?q=%s&fallback=%s"),
        )
        assertEquals(
            CustomWebSearchUrlError.MULTIPLE_PLACEHOLDERS,
            validateCustomWebSearchUrl("https://example.com/search?q={query}&fallback={query}"),
        )
        assertEquals(
            CustomWebSearchUrlError.MIXED_PLACEHOLDERS,
            validateCustomWebSearchUrl("https://example.com/search?q=%s&fallback={query}"),
        )
        assertEquals(
            CustomWebSearchUrlError.MIXED_PLACEHOLDERS,
            validateCustomWebSearchUrl("https://example.com/search?q={searchTerms}&fallback={query}"),
        )
        assertEquals(CustomWebSearchUrlError.INVALID_SCHEME, validateCustomWebSearchUrl("javascript:alert(%s)"))
        assertEquals(CustomWebSearchUrlError.INVALID_SCHEME, validateCustomWebSearchUrl("ftp://example.com/?q=%s"))
        assertEquals(CustomWebSearchUrlError.MALFORMED, validateCustomWebSearchUrl("https:///search?q=%s"))
        assertEquals(CustomWebSearchUrlError.MALFORMED, validateCustomWebSearchUrl("https://?q=%s"))
        assertEquals(CustomWebSearchUrlError.MALFORMED, validateCustomWebSearchUrl("https://example.com/search?q=%s extra"))
        assertEquals(CustomWebSearchUrlError.MALFORMED, validateCustomWebSearchUrl("https://example.com/search?q=%s\nx"))
        assertEquals(CustomWebSearchUrlError.MALFORMED, validateCustomWebSearchUrl("https://example.com/search?q=%s\u0001"))
        assertEquals(CustomWebSearchUrlError.MALFORMED, validateCustomWebSearchUrl("https://example.com:bad/?q=%s"))
        assertEquals(CustomWebSearchUrlError.MALFORMED, validateCustomWebSearchUrl("https://example.com:70000/?q=%s"))
        assertEquals(CustomWebSearchUrlError.MALFORMED, validateCustomWebSearchUrl("https://[::1/?q=%s"))

        val base = "https://example.com/?q=%s&x="
        val exactLength = base + "a".repeat(CUSTOM_WEB_SEARCH_URL_MAX_LENGTH - base.length)
        assertEquals(CUSTOM_WEB_SEARCH_URL_MAX_LENGTH, exactLength.length)
        assertNull(validateCustomWebSearchUrl(exactLength))
        assertEquals(
            CustomWebSearchUrlError.TOO_LONG,
            validateCustomWebSearchUrl(exactLength + "a"),
        )
        assertNull(normalizeCustomWebSearchUrl("ftp://example.com/?q=%s"))
    }

    @Test
    fun `custom search display name uses host, port and path instead of the raw template`() {
        assertEquals(
            "search.example.com/search",
            customWebSearchDisplayName("https://search.example.com/search?q=%s"),
        )
        assertEquals(
            "search.example.com:8443/search",
            customWebSearchDisplayName("https://search.example.com:8443/search?q={query}"),
        )
        assertEquals(
            "search.example.com",
            customWebSearchDisplayName("https://search.example.com:443/?q=%s"),
        )
        assertNull(customWebSearchDisplayName(null))
        assertNull(customWebSearchDisplayName("https://search.example.com/search?q="))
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
    fun `openSearch opens custom engine URL with encoded query and falls back when invalid`() {
        val app = RuntimeEnvironment.getApplication()
        val template = "https://search.example.com/search?q=%s"

        app.openSearch("a&b c", WebSearchEngine.CUSTOM, template)

        val startedIntent = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, startedIntent.action)
        assertEquals("https://search.example.com/search?q=a%26b%20c", startedIntent.dataString)

        app.openSearch("fallback", WebSearchEngine.CUSTOM, "https://example.com/search?q=")
        val fallbackIntent = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, fallbackIntent.action)
        assertEquals("https://duckduckgo.com/?q=fallback", fallbackIntent.dataString)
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

        app.openQuickWebSearch(WebSearchEngine.CUSTOM, "https://example.com:8443/find?q=%s&lang=en")
        val customHome = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, customHome.action)
        assertEquals("https://example.com:8443/find?q=&lang=en", customHome.dataString)

        app.openQuickWebSearch(WebSearchEngine.CUSTOM, "not a url")
        val invalidCustomFallback = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, invalidCustomFallback.action)
        assertEquals("https://duckduckgo.com/", invalidCustomFallback.dataString)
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

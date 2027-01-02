package io.github.bonfiglioalessio.openlauncher.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_QUICK_BUTTON_SWIPE_UP
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_QUICK_BUTTON_TAP
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_QUICK_CHIPS
import io.github.bonfiglioalessio.openlauncher.data.model.FolderIconStyle
import io.github.bonfiglioalessio.openlauncher.data.model.FolderOpenStyle
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_HOME_WIDGETS
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_WALLPAPER_BLUR_LEVEL
import io.github.bonfiglioalessio.openlauncher.data.model.WallpaperBlurMode
import io.github.bonfiglioalessio.openlauncher.data.model.HomeSwipeDirection
import io.github.bonfiglioalessio.openlauncher.data.model.QuickButtonAction
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChip
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipAction
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsAlignment
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsDisplayMode
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsShape
import io.github.bonfiglioalessio.openlauncher.data.model.StoredHomeWidget
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationBadgeStyle
import io.github.bonfiglioalessio.openlauncher.data.standby.StandbyNightMode
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.SystemInfoMetric
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherTempUnit
import io.github.bonfiglioalessio.openlauncher.util.AppFontPreset
import io.github.bonfiglioalessio.openlauncher.util.BottomBarMode
import io.github.bonfiglioalessio.openlauncher.util.ClockFontPreset
import io.github.bonfiglioalessio.openlauncher.util.ClockFontWeight
import io.github.bonfiglioalessio.openlauncher.util.ClockStyle
import io.github.bonfiglioalessio.openlauncher.util.FavoritesDisplayMode
import io.github.bonfiglioalessio.openlauncher.util.FavoritesSpacing
import io.github.bonfiglioalessio.openlauncher.util.MediaWidgetHeight
import io.github.bonfiglioalessio.openlauncher.util.MediaWidgetStyle
import io.github.bonfiglioalessio.openlauncher.util.ThemeMode
import io.github.bonfiglioalessio.openlauncher.util.WebSearchEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class PrefsRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createRepo(scope: CoroutineScope): PrefsRepository {
        val file = tempFolder.newFile("test_prefs_${System.nanoTime()}.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        return PrefsRepository(dataStore)
    }

    @Test
    fun `notificationBadgeStyle persists dot and falls back to COUNT on unknown stored value`() =
        runTest(UnconfinedTestDispatcher()) {
            val file = tempFolder.newFile("test_badge_style_${System.nanoTime()}.preferences_pb")
            val dataStore = androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { file },
            )
            val repo = PrefsRepository(dataStore)

            assertEquals(NotificationBadgeStyle.COUNT, repo.homePrefs.first().resolvedNotificationBadgeStyle)

            repo.setNotificationBadgeStyle(NotificationBadgeStyle.DOT)
            assertEquals(NotificationBadgeStyle.DOT.id, repo.homePrefs.first().notificationBadgeStyle)
            assertEquals(NotificationBadgeStyle.DOT, repo.homePrefs.first().resolvedNotificationBadgeStyle)

            dataStore.edit { it[PrefsRepository.NOTIFICATION_BADGE_STYLE] = "bogus_style" }
            assertEquals(NotificationBadgeStyle.COUNT.id, repo.homePrefs.first().notificationBadgeStyle)
            assertEquals(NotificationBadgeStyle.COUNT, repo.homePrefs.first().resolvedNotificationBadgeStyle)
        }

    @Test
    fun `homePrefs defaults to immersive right-handed 100 percent text scale`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)
            val prefs = repo.homePrefs.first()

            assertTrue(prefs.hideStatusBar)
            assertTrue(prefs.hideNavBar)
            assertFalse(prefs.leftHandMode)
            // Single-edge alphabet is the default so no extra left-edge touch strip is added.
            assertFalse(prefs.alphabetOnBothSides)
            assertTrue(prefs.alphabetRightSideOnly)
            assertEquals(32, prefs.alphabetEdgeSizeDp)
            assertEquals(1f, prefs.textSizeScale, 0.001f)
            assertTrue(prefs.showMediaWidget)
            assertNull(prefs.iconPackPackage)
            assertEquals(ClockFontPreset.JOSEFIN_SANS.id, prefs.clockFontPreset)
            assertEquals(ClockFontWeight.BOLD.id, prefs.clockFontWeight)
            assertNull(prefs.clockFontCustomName)
            assertEquals(AppFontPreset.DEFAULT.id, prefs.appFontPreset)
            assertNull(prefs.appFontCustomName)
            assertTrue(prefs.showNotificationPreviews)
            assertEquals(NotificationBadgeStyle.COUNT.id, prefs.notificationBadgeStyle)
            assertEquals(NotificationBadgeStyle.COUNT, prefs.resolvedNotificationBadgeStyle)
            assertEquals(0, prefs.wallpaperDimPercent)
            assertEquals(ClockStyle.OUTLINE.id, prefs.clockStyle)
            assertFalse(prefs.showGeminiBar)
            assertFalse(prefs.doubleTapToLock)
            assertFalse(prefs.showAlphabetOnHome)
            assertEquals(50, prefs.alphabetRailPositionPercent)
            assertEquals(BottomBarMode.NONE.id, prefs.bottomBarMode)
            assertTrue(prefs.searchWeb)
            assertEquals(WebSearchEngine.DUCKDUCKGO.id, prefs.webSearchEngine)
            assertNull(prefs.customWebSearchUrl)
            assertNull(prefs.swipeUpAction)
            assertNull(prefs.swipeDownAction)
            assertNull(prefs.swipeRightAction)
            assertNull(prefs.swipeLeftAction)
            assertTrue(prefs.showHomeWidgets)
            assertFalse(prefs.showQuickChips)
            assertEquals(DEFAULT_QUICK_CHIPS, prefs.quickChips)
            assertFalse(prefs.showWeather)
            assertEquals(WeatherTempUnit.AUTO, prefs.resolvedWeatherTempUnit)
            assertNull(prefs.weatherAppKey)
            assertEquals(QuickChipsPlacement.BOTTOM, prefs.resolvedQuickChipsPlacement)
            assertEquals(QuickChipsShape.ROUNDED, prefs.resolvedQuickChipsShape)
            assertEquals(QuickChipsAlignment.START, prefs.resolvedQuickChipsAlignment)
            assertEquals(QuickChipsDisplayMode.DEFAULT, prefs.resolvedQuickChipsDisplayMode)
            assertFalse(prefs.showQuickButton)
            assertEquals(DEFAULT_QUICK_BUTTON_TAP, prefs.resolvedQuickButtonTap)
            assertEquals(DEFAULT_QUICK_BUTTON_SWIPE_UP, prefs.resolvedQuickButtonSwipeUp)
            assertTrue(prefs.mutedHubPackages.isEmpty())
            assertTrue(prefs.showFavoriteLabels)
            assertTrue(prefs.showFavoriteIcons)
            assertEquals(FavoritesDisplayMode.DEFAULT.id, prefs.favoritesDisplayMode)
            assertEquals(FavoritesDisplayMode.DEFAULT.id, prefs.drawerDisplayMode)
            assertTrue(prefs.showDrawerIcons)
            assertTrue(prefs.showDrawerLabels)
            assertEquals(FavoritesDisplayMode.DEFAULT.id, prefs.searchDisplayMode)
            assertTrue(prefs.showSearchIcons)
            assertTrue(prefs.showSearchLabels)
            assertEquals(FavoritesSpacing.DEFAULT.id, prefs.favoritesSpacing)
            assertEquals(FavoritesSpacing.DEFAULT, prefs.resolvedFavoritesSpacing)
            assertEquals(FolderIconStyle.CARD.id, prefs.folderIconStyle)
            assertEquals(FolderIconStyle.CARD, prefs.resolvedFolderIconStyle)
            assertTrue(prefs.showClock)
            assertEquals(50, prefs.clockPositionPercent)
            assertTrue(prefs.homeWidgets.isEmpty())
            assertEquals(WidgetCarouselHeight.MEDIUM.id, prefs.widgetCarouselHeight)
        }

    @Test
    fun `setters persist updated values in homePrefs`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)

            repo.setHideStatusBar(false)
            repo.setHideNavBar(false)
            repo.setLeftHandMode(true)
            repo.setAlphabetOnBothSides(true)
            repo.setTextSizeScale(120)
            repo.setShowMediaWidget(false)
            repo.setIconPackPackage("com.whicons.iconpack")
            repo.setClockFont(ClockFontPreset.CUSTOM.id, "CustomClock.ttf")
            repo.setAppFont(AppFontPreset.CUSTOM.id, "CustomApp.ttf")
            repo.setShowNotificationPreviews(false)
            repo.setWallpaperDimPercent(40)
            repo.setClockStyle(ClockStyle.STACKED.id)
            repo.setShowGeminiBar(true)
            repo.setDoubleTapToLock(true)
            repo.setShowAlphabetOnHome(true)
            repo.setAlphabetRailPositionPercent(75)
            repo.setSearchWeb(false)
            repo.setWebSearchEngine(WebSearchEngine.KAGI.id)
            repo.setShowFavoriteLabels(false)
            repo.setShowClock(false)
            repo.setClockPositionPercent(25)

            val prefsAfterGemini = repo.homePrefs.first()
            assertFalse(prefsAfterGemini.hideStatusBar)
            assertFalse(prefsAfterGemini.hideNavBar)
            assertTrue(prefsAfterGemini.leftHandMode)
            assertTrue(prefsAfterGemini.alphabetOnBothSides)
            assertEquals(1.2f, prefsAfterGemini.textSizeScale, 0.001f)
            assertFalse(prefsAfterGemini.showMediaWidget)
            assertEquals("com.whicons.iconpack", prefsAfterGemini.iconPackPackage)
            assertEquals(ClockFontPreset.CUSTOM.id, prefsAfterGemini.clockFontPreset)
            assertEquals("CustomClock.ttf", prefsAfterGemini.clockFontCustomName)
            assertEquals(AppFontPreset.CUSTOM.id, prefsAfterGemini.appFontPreset)
            assertEquals("CustomApp.ttf", prefsAfterGemini.appFontCustomName)
            assertEquals(AppFontPreset.CUSTOM, repo.appFontPreset.first())

            repo.setAppFont(AppFontPreset.MONO.id)
            val prefsAfterMono = repo.homePrefs.first()
            assertEquals(AppFontPreset.MONO.id, prefsAfterMono.appFontPreset)
            assertEquals("CustomApp.ttf", prefsAfterMono.appFontCustomName)
            assertEquals(AppFontPreset.MONO, repo.appFontPreset.first())
            assertFalse(prefsAfterGemini.showNotificationPreviews)
            assertEquals(40, prefsAfterGemini.wallpaperDimPercent)
            assertEquals(ClockStyle.STACKED.id, prefsAfterGemini.clockStyle)
            assertTrue(prefsAfterGemini.showGeminiBar)
            assertEquals(BottomBarMode.GEMINI.id, prefsAfterGemini.bottomBarMode)
            assertTrue(prefsAfterGemini.doubleTapToLock)
            assertTrue(prefsAfterGemini.showAlphabetOnHome)
            assertEquals(75, prefsAfterGemini.alphabetRailPositionPercent)
            assertFalse(prefsAfterGemini.searchWeb)
            assertEquals(WebSearchEngine.KAGI.id, prefsAfterGemini.webSearchEngine)
            assertFalse(prefsAfterGemini.showFavoriteLabels)
            assertFalse(prefsAfterGemini.showClock)
            assertEquals(25, prefsAfterGemini.clockPositionPercent)

            repo.setAlphabetRailPositionPercent(-10)
            assertEquals(0, repo.homePrefs.first().alphabetRailPositionPercent)
            repo.setAlphabetRailPositionPercent(150)
            assertEquals(100, repo.homePrefs.first().alphabetRailPositionPercent)

            repo.setClockPositionPercent(-10)
            assertEquals(0, repo.homePrefs.first().clockPositionPercent)
            repo.setClockPositionPercent(150)
            assertEquals(100, repo.homePrefs.first().clockPositionPercent)

            repo.setBottomBarMode(BottomBarMode.SEARCH.id)
            val prefsAfterSearchBar = repo.homePrefs.first()
            assertEquals(BottomBarMode.SEARCH.id, prefsAfterSearchBar.bottomBarMode)
            assertFalse(prefsAfterSearchBar.showGeminiBar)

            repo.setWallpaperDimPercent(95)
            assertEquals(70, repo.homePrefs.first().wallpaperDimPercent)

            repo.setIconPackPackage(null)
            assertNull(repo.homePrefs.first().iconPackPackage)

            repo.setHomeSwipeAction(HomeSwipeDirection.RIGHT, QuickButtonAction.LaunchApp("com.android.settings|0"))
            repo.setHomeSwipeAction(HomeSwipeDirection.LEFT, QuickButtonAction.AllApps)
            repo.setHomeSwipeAction(HomeSwipeDirection.UP, QuickButtonAction.None)
            repo.setHomeSwipeAction(HomeSwipeDirection.DOWN, QuickButtonAction.Search)
            val prefsAfterSwipe = repo.homePrefs.first()
            assertEquals("app:com.android.settings|0", prefsAfterSwipe.swipeRightAction)
            assertEquals("all_apps", prefsAfterSwipe.swipeLeftAction)
            assertEquals("none", prefsAfterSwipe.swipeUpAction)
            assertEquals("search", prefsAfterSwipe.swipeDownAction)

            HomeSwipeDirection.entries.forEach { repo.setHomeSwipeAction(it, null) }
            val prefsAfterReset = repo.homePrefs.first()
            assertNull(prefsAfterReset.swipeUpAction)
            assertNull(prefsAfterReset.swipeDownAction)
            assertNull(prefsAfterReset.swipeRightAction)
            assertNull(prefsAfterReset.swipeLeftAction)
        }

    @Test
    fun `custom web search engine canonicalizes placeholders and keeps template across engine switches`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)
            val customUrl = "https://search.example.com/search?q=%s"

            repo.setCustomWebSearchEngine("https://search.example.com/find?q={searchTerms}")
            val searchTermsPrefs = repo.homePrefs.first()
            assertEquals(WebSearchEngine.CUSTOM.id, searchTermsPrefs.webSearchEngine)
            assertEquals("https://search.example.com/find?q=%s", searchTermsPrefs.customWebSearchUrl)

            repo.setCustomWebSearchEngine("https://search.example.com/query?q={query}")
            val queryPrefs = repo.homePrefs.first()
            assertEquals(WebSearchEngine.CUSTOM.id, queryPrefs.webSearchEngine)
            assertEquals("https://search.example.com/query?q=%s", queryPrefs.customWebSearchUrl)

            repo.setCustomWebSearchEngine(customUrl)
            val customPrefs = repo.homePrefs.first()
            assertEquals(WebSearchEngine.CUSTOM.id, customPrefs.webSearchEngine)
            assertEquals(customUrl, customPrefs.customWebSearchUrl)

            repo.setWebSearchEngine(WebSearchEngine.KAGI.id)
            val kagiPrefs = repo.homePrefs.first()
            assertEquals(WebSearchEngine.KAGI.id, kagiPrefs.webSearchEngine)
            assertEquals(customUrl, kagiPrefs.customWebSearchUrl)

            repo.setWebSearchEngine(WebSearchEngine.CUSTOM.id)
            assertEquals(WebSearchEngine.CUSTOM.id, repo.homePrefs.first().webSearchEngine)

            repo.setCustomWebSearchEngine("javascript:alert(%s)")
            val afterInvalid = repo.homePrefs.first()
            assertEquals(WebSearchEngine.CUSTOM.id, afterInvalid.webSearchEngine)
            assertEquals(customUrl, afterInvalid.customWebSearchUrl)

            repo.setWebSearchEngine(WebSearchEngine.KAGI.id)
            assertEquals(WebSearchEngine.KAGI.id, repo.homePrefs.first().webSearchEngine)

            repo.setCustomWebSearchEngine("\n  https://search.example.com/padded?q={query}  \r\n")
            val afterWhitespace = repo.homePrefs.first()
            assertEquals(WebSearchEngine.CUSTOM.id, afterWhitespace.webSearchEngine)
            assertEquals("https://search.example.com/padded?q=%s", afterWhitespace.customWebSearchUrl)
        }

    @Test
    fun `custom engine without valid stored URL falls back to DuckDuckGo without overwriting template`() =
        runTest(UnconfinedTestDispatcher()) {
            val freshRepo = createRepo(backgroundScope)
            freshRepo.setWebSearchEngine(WebSearchEngine.CUSTOM.id)
            val freshPrefs = freshRepo.homePrefs.first()
            assertEquals(WebSearchEngine.DUCKDUCKGO.id, freshPrefs.webSearchEngine)
            assertNull(freshPrefs.customWebSearchUrl)

            val file = tempFolder.newFile("invalid_custom_${System.nanoTime()}.preferences_pb")
            val dataStore = PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { file },
            )
            dataStore.edit { prefs ->
                prefs[PrefsRepository.WEB_SEARCH_ENGINE] = WebSearchEngine.CUSTOM.id
                prefs[PrefsRepository.CUSTOM_WEB_SEARCH_URL] = "not a url"
            }
            val loaded = PrefsRepository(dataStore).homePrefs.first()
            assertEquals(WebSearchEngine.DUCKDUCKGO.id, loaded.webSearchEngine)
            assertNull(loaded.customWebSearchUrl)

            val stored = dataStore.data.first()
            assertEquals(WebSearchEngine.CUSTOM.id, stored[PrefsRepository.WEB_SEARCH_ENGINE])
            assertEquals("not a url", stored[PrefsRepository.CUSTOM_WEB_SEARCH_URL])
        }

    @Test
    fun `legacy showGeminiBar true maps to gemini bottomBarMode when bottomBarMode unset`() =
        runTest(UnconfinedTestDispatcher()) {
            val file = tempFolder.newFile("legacy_prefs_${System.nanoTime()}.preferences_pb")
            val dataStore = PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { file },
            )
            dataStore.edit { prefs ->
                prefs[PrefsRepository.SHOW_GEMINI_BAR] = true
            }
            val repo = PrefsRepository(dataStore)
            val loaded = repo.homePrefs.first()

            assertEquals(BottomBarMode.GEMINI.id, loaded.bottomBarMode)
            assertTrue(loaded.showGeminiBar)
        }

    @Test
    fun `setAppHidden adds and removes app keys per profile`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)
            assertTrue(repo.hiddenAppKeys.first().isEmpty())

            repo.setAppHidden("com.spotify|0", true)
            repo.setAppHidden("com.spotify|10", true)
            repo.setAppHidden("", true)
            assertEquals(setOf("com.spotify|0", "com.spotify|10"), repo.hiddenAppKeys.first())

            repo.setAppHidden("com.spotify|0", false)
            assertEquals(setOf("com.spotify|10"), repo.hiddenAppKeys.first())

            repo.setAppHidden("com.spotify|10", false)
            assertTrue(repo.hiddenAppKeys.first().isEmpty())
        }

    @Test
    fun `widgets, quick chips, and muted hub packages persist cleanly`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)

            repo.setShowHomeWidgets(false)
            repo.setShowQuickChips(true)
            val customChips = listOf(
                QuickChip.Action(QuickChipAction.TIMELINE),
                QuickChip.App("com.whatsapp|0"),
            )
            repo.setQuickChips(customChips)
            repo.setHubPackageMuted("com.noisy", true)

            val loaded = repo.homePrefs.first()
            assertFalse(loaded.showHomeWidgets)
            assertTrue(loaded.showQuickChips)
            assertEquals(customChips, loaded.quickChips)
            assertEquals(setOf("com.noisy"), loaded.mutedHubPackages)

            repo.setHubPackageMuted("com.noisy", false)
            assertTrue(repo.homePrefs.first().mutedHubPackages.isEmpty())
        }

    @Test
    fun `home widgets and carousel height persist, deduplicate, and respect cap`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)

            val w1 = StoredHomeWidget(101, "com.weather", 0L)
            val w2 = StoredHomeWidget(102, "com.calendar", 10L)
            repo.addHomeWidget(w1)
            repo.addHomeWidget(w1) // duplicate ignored
            repo.addHomeWidget(w2)
            repo.setWidgetCarouselHeight(WidgetCarouselHeight.LARGE.id)

            var loaded = repo.homePrefs.first()
            assertEquals(listOf(w1, w2), loaded.homeWidgets)
            assertEquals(WidgetCarouselHeight.LARGE.id, loaded.widgetCarouselHeight)

            repo.setWidgetCarouselHeight("bogus")
            assertEquals(WidgetCarouselHeight.MEDIUM.id, repo.homePrefs.first().widgetCarouselHeight)

            repo.removeHomeWidget(101)
            assertEquals(listOf(w2), repo.homePrefs.first().homeWidgets)

            val overflow = (1..(MAX_HOME_WIDGETS + 3)).map { StoredHomeWidget(it, "pkg.$it", 0L) }
            repo.setHomeWidgets(overflow)
            loaded = repo.homePrefs.first()
            assertEquals(MAX_HOME_WIDGETS, loaded.homeWidgets.size)
            assertEquals(1, loaded.homeWidgets.first().appWidgetId)
            assertEquals(MAX_HOME_WIDGETS, loaded.homeWidgets.last().appWidgetId)
        }

    @Test
    fun `widgetMonochromeTheme defaults true and persists toggles`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)
            assertTrue(repo.homePrefs.first().widgetMonochromeTheme)

            repo.setWidgetMonochromeTheme(false)
            assertFalse(repo.homePrefs.first().widgetMonochromeTheme)

            repo.setWidgetMonochromeTheme(true)
            assertTrue(repo.homePrefs.first().widgetMonochromeTheme)
        }

    @Test
    fun `Home and drawer icon sizes are independent and clamped`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)
            val defaults = repo.homePrefs.first()
            assertEquals(32, defaults.homeIconSizeDp)
            assertEquals(32, defaults.drawerIconSizeDp)

            repo.setHomeIconSizeDp(44)
            val homeOnly = repo.homePrefs.first()
            assertEquals(44, homeOnly.homeIconSizeDp)
            assertEquals(32, homeOnly.drawerIconSizeDp)

            repo.setDrawerIconSizeDp(2)
            val both = repo.homePrefs.first()
            assertEquals(44, both.homeIconSizeDp)
            assertEquals(24, both.drawerIconSizeDp)
        }

    @Test
    fun `Home and drawer follow the app text size until separate sizes are on`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)
            repo.setTextSizeScale(120)

            val following = repo.homePrefs.first()
            assertFalse(following.separateTextSizes)
            assertEquals(1.2f, following.homeTextScale, 0.001f)
            assertEquals(1.2f, following.drawerTextScale, 0.001f)
            assertEquals(20, following.homeTextSizeSp)

            repo.setSeparateTextSizes(true)
            repo.setTextSizeScale(90)
            val separate = repo.homePrefs.first()
            assertTrue(separate.separateTextSizes)
            // Sizes saved when separate sizes were turned on, so the later app change leaves them.
            assertEquals(20, separate.homeTextSizeSp)
            assertEquals(20, separate.drawerTextSizeSp)
            assertEquals(0.9f, separate.textSizeScale, 0.001f)

            repo.setHomeTextSizeSp(28)
            repo.setDrawerTextSizeSp(99)
            val custom = repo.homePrefs.first()
            assertEquals(28, custom.homeTextSizeSp)
            assertEquals(32, custom.drawerTextSizeSp)
            assertEquals(28f / 17f, custom.homeTextScale, 0.001f)
            assertEquals(32f / 17f, custom.drawerTextScale, 0.001f)

            repo.setSeparateTextSizes(false)
            val backToShared = repo.homePrefs.first()
            assertEquals(0.9f, backToShared.homeTextScale, 0.001f)
            assertEquals(0.9f, backToShared.drawerTextScale, 0.001f)
        }

    @Test
    fun `app text size accepts up to 150 percent`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)
            repo.setTextSizeScale(150)
            assertEquals(1.5f, repo.homePrefs.first().textSizeScale, 0.001f)
            repo.setTextSizeScale(400)
            assertEquals(1.5f, repo.textSizeScale.first(), 0.001f)
        }

    @Test
    fun `inline notification surfaces are off by default and switch independently`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)
            val defaults = repo.homePrefs.first()
            assertFalse(defaults.inlineNotificationsFavorites)
            assertFalse(defaults.inlineNotificationsFolders)
            assertFalse(defaults.inlineNotificationsAppList)
            assertFalse(defaults.anyInlineNotifications)

            repo.setInlineNotificationsFolders(true)
            val foldersOnly = repo.homePrefs.first()
            assertFalse(foldersOnly.inlineNotificationsFavorites)
            assertTrue(foldersOnly.inlineNotificationsFolders)
            assertFalse(foldersOnly.inlineNotificationsAppList)
            assertTrue(foldersOnly.anyInlineNotifications)

            repo.setInlineNotificationsFavorites(true)
            repo.setInlineNotificationsAppList(true)
            repo.setInlineNotificationsFolders(false)
            val other = repo.homePrefs.first()
            assertTrue(other.inlineNotificationsFavorites)
            assertFalse(other.inlineNotificationsFolders)
            assertTrue(other.inlineNotificationsAppList)
        }

    @Test
    fun `favoritesDisplayMode switches across default, icons only, and names only`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)

            repo.setFavoritesDisplayMode(FavoritesDisplayMode.NAMES_ONLY)
            val namesOnly = repo.homePrefs.first()
            assertEquals(FavoritesDisplayMode.NAMES_ONLY, namesOnly.resolvedFavoritesDisplayMode)
            assertFalse(namesOnly.showFavoriteIcons)
            assertTrue(namesOnly.showFavoriteLabels)

            repo.setFavoritesDisplayMode(FavoritesDisplayMode.ICONS_ONLY)
            val iconsOnly = repo.homePrefs.first()
            assertEquals(FavoritesDisplayMode.ICONS_ONLY, iconsOnly.resolvedFavoritesDisplayMode)
            assertTrue(iconsOnly.showFavoriteIcons)
            assertFalse(iconsOnly.showFavoriteLabels)

            repo.setFavoritesDisplayMode(FavoritesDisplayMode.DEFAULT)
            val defaultMode = repo.homePrefs.first()
            assertEquals(FavoritesDisplayMode.DEFAULT, defaultMode.resolvedFavoritesDisplayMode)
            assertTrue(defaultMode.showFavoriteIcons)
            assertTrue(defaultMode.showFavoriteLabels)

            assertEquals(FavoritesDisplayMode.DEFAULT, FavoritesDisplayMode.fromId(null))
            assertEquals(FavoritesDisplayMode.DEFAULT, FavoritesDisplayMode.fromId("unknown"))
            assertEquals(FavoritesDisplayMode.NAMES_ONLY, FavoritesDisplayMode.fromId("names_only"))
        }

    @Test
    fun `drawerDisplayMode and searchDisplayMode switch independently from favoritesDisplayMode`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)

            repo.setDrawerDisplayMode(FavoritesDisplayMode.NAMES_ONLY)
            val afterDrawer = repo.homePrefs.first()
            assertEquals(FavoritesDisplayMode.NAMES_ONLY, afterDrawer.resolvedDrawerDisplayMode)
            assertFalse(afterDrawer.showDrawerIcons)
            assertTrue(afterDrawer.showDrawerLabels)
            assertEquals(FavoritesDisplayMode.DEFAULT, afterDrawer.resolvedFavoritesDisplayMode)
            assertEquals(FavoritesDisplayMode.DEFAULT, afterDrawer.resolvedSearchDisplayMode)

            repo.setSearchDisplayMode(FavoritesDisplayMode.ICONS_ONLY)
            val afterSearch = repo.homePrefs.first()
            assertEquals(FavoritesDisplayMode.ICONS_ONLY, afterSearch.resolvedSearchDisplayMode)
            assertTrue(afterSearch.showSearchIcons)
            assertFalse(afterSearch.showSearchLabels)
            assertEquals(FavoritesDisplayMode.NAMES_ONLY, afterSearch.resolvedDrawerDisplayMode)
            assertEquals(FavoritesDisplayMode.DEFAULT, afterSearch.resolvedFavoritesDisplayMode)

            repo.setDrawerDisplayMode(FavoritesDisplayMode.ICONS_ONLY)
            repo.setSearchDisplayMode(FavoritesDisplayMode.NAMES_ONLY)
            val swapped = repo.homePrefs.first()
            assertEquals(FavoritesDisplayMode.ICONS_ONLY, swapped.resolvedDrawerDisplayMode)
            assertTrue(swapped.showDrawerIcons)
            assertFalse(swapped.showDrawerLabels)
            assertEquals(FavoritesDisplayMode.NAMES_ONLY, swapped.resolvedSearchDisplayMode)
            assertFalse(swapped.showSearchIcons)
            assertTrue(swapped.showSearchLabels)
            assertEquals(FavoritesDisplayMode.DEFAULT, swapped.resolvedFavoritesDisplayMode)

            repo.setDrawerDisplayMode(FavoritesDisplayMode.DEFAULT)
            repo.setSearchDisplayMode(FavoritesDisplayMode.DEFAULT)
            val reset = repo.homePrefs.first()
            assertEquals(FavoritesDisplayMode.DEFAULT, reset.resolvedDrawerDisplayMode)
            assertEquals(FavoritesDisplayMode.DEFAULT, reset.resolvedSearchDisplayMode)
        }

    @Test
    fun `favoritesSpacing switches across compact, relaxed, and default`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)

            repo.setFavoritesSpacing(FavoritesSpacing.COMPACT)
            val compact = repo.homePrefs.first()
            assertEquals(FavoritesSpacing.COMPACT.id, compact.favoritesSpacing)
            assertEquals(FavoritesSpacing.COMPACT, compact.resolvedFavoritesSpacing)

            repo.setFavoritesSpacing(FavoritesSpacing.RELAXED)
            val relaxed = repo.homePrefs.first()
            assertEquals(FavoritesSpacing.RELAXED.id, relaxed.favoritesSpacing)
            assertEquals(FavoritesSpacing.RELAXED, relaxed.resolvedFavoritesSpacing)

            repo.setFavoritesSpacing(FavoritesSpacing.DEFAULT)
            val defaultSpacing = repo.homePrefs.first()
            assertEquals(FavoritesSpacing.DEFAULT.id, defaultSpacing.favoritesSpacing)
            assertEquals(FavoritesSpacing.DEFAULT, defaultSpacing.resolvedFavoritesSpacing)

            assertEquals(FavoritesSpacing.DEFAULT, FavoritesSpacing.fromId(null))
            assertEquals(FavoritesSpacing.DEFAULT, FavoritesSpacing.fromId("unknown"))
            assertEquals(FavoritesSpacing.COMPACT, FavoritesSpacing.fromId("compact"))
            assertEquals(FavoritesSpacing.RELAXED, FavoritesSpacing.fromId("relaxed"))
        }

    @Test
    fun `weather preferences persist toggle, unit, and preferred app`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)

            repo.setShowWeather(true)
            repo.setWeatherTempUnit(WeatherTempUnit.FAHRENHEIT)
            repo.setWeatherAppKey("org.breezyweather|0")

            val prefs = repo.homePrefs.first()
            assertTrue(prefs.showWeather)
            assertEquals(WeatherTempUnit.FAHRENHEIT, prefs.resolvedWeatherTempUnit)
            assertEquals("org.breezyweather|0", prefs.weatherAppKey)

            repo.setWeatherAppKey("invalid_no_pipe")
            assertNull(repo.homePrefs.first().weatherAppKey)
        }

    @Test
    fun `setQuickChipsStyle persists placement, shape, alignment, and displayMode`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)

            repo.setQuickChipsStyle(
                placement = QuickChipsPlacement.TOP,
                shape = QuickChipsShape.PILL,
                alignment = QuickChipsAlignment.CENTER,
                displayMode = QuickChipsDisplayMode.ICONS_ONLY,
            )
            val updated = repo.homePrefs.first()
            assertEquals(QuickChipsPlacement.TOP, updated.resolvedQuickChipsPlacement)
            assertEquals(QuickChipsShape.PILL, updated.resolvedQuickChipsShape)
            assertEquals(QuickChipsAlignment.CENTER, updated.resolvedQuickChipsAlignment)
            assertEquals(QuickChipsDisplayMode.ICONS_ONLY, updated.resolvedQuickChipsDisplayMode)

            repo.setQuickChipsStyle(
                placement = QuickChipsPlacement.ABOVE_FAVORITES,
                shape = QuickChipsShape.SQUARE,
                alignment = QuickChipsAlignment.START,
                displayMode = QuickChipsDisplayMode.TEXT_ONLY,
            )
            val second = repo.homePrefs.first()
            assertEquals(QuickChipsPlacement.ABOVE_FAVORITES, second.resolvedQuickChipsPlacement)
            assertEquals(QuickChipsShape.SQUARE, second.resolvedQuickChipsShape)
            assertEquals(QuickChipsAlignment.START, second.resolvedQuickChipsAlignment)
            assertEquals(QuickChipsDisplayMode.TEXT_ONLY, second.resolvedQuickChipsDisplayMode)

            repo.setQuickChipsStyle(
                placement = QuickChipsPlacement.BELOW_CLOCK,
                shape = QuickChipsShape.ROUNDED,
                alignment = QuickChipsAlignment.CENTER,
                displayMode = QuickChipsDisplayMode.DEFAULT,
            )
            val third = repo.homePrefs.first()
            assertEquals(QuickChipsPlacement.BELOW_CLOCK, third.resolvedQuickChipsPlacement)
            assertEquals(QuickChipsShape.ROUNDED, third.resolvedQuickChipsShape)
            assertEquals(QuickChipsAlignment.CENTER, third.resolvedQuickChipsAlignment)
            assertEquals(QuickChipsDisplayMode.DEFAULT, third.resolvedQuickChipsDisplayMode)
        }

    @Test
    fun `legacy showFavoriteLabels false migrates to ICONS_ONLY when favoritesDisplayMode unset`() =
        runTest(UnconfinedTestDispatcher()) {
            val file = tempFolder.newFile("legacy_fav_${System.nanoTime()}.preferences_pb")
            val dataStore = PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { file },
            )
            dataStore.edit { it[PrefsRepository.SHOW_FAVORITE_LABELS] = false }
            val repo = PrefsRepository(dataStore)

            val prefs = repo.homePrefs.first()
            assertEquals(FavoritesDisplayMode.ICONS_ONLY, prefs.resolvedFavoritesDisplayMode)
            assertTrue(prefs.showFavoriteIcons)
            assertFalse(prefs.showFavoriteLabels)
        }
    @Test
    fun `folderIconStyle round-trips and falls back to card for unknown values`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)
            repo.setFolderIconStyle(FolderIconStyle.BARE)
            assertEquals(FolderIconStyle.BARE, repo.homePrefs.first().resolvedFolderIconStyle)
            repo.setFolderIconStyle(FolderIconStyle.CARD)
            assertEquals(FolderIconStyle.CARD.id, repo.homePrefs.first().folderIconStyle)
            assertEquals(FolderIconStyle.CARD, FolderIconStyle.fromId("bogus"))
        }

    @Test
    fun `mediaWidgetStyle defaults to default and round-trips expanded`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)
            assertEquals(MediaWidgetStyle.DEFAULT, repo.homePrefs.first().resolvedMediaWidgetStyle)
            repo.setMediaWidgetStyle(MediaWidgetStyle.EXPANDED)
            assertEquals(MediaWidgetStyle.EXPANDED, repo.homePrefs.first().resolvedMediaWidgetStyle)
            assertEquals(MediaWidgetStyle.EXPANDED.id, repo.homePrefs.first().mediaWidgetStyle)
            repo.setMediaWidgetStyle(MediaWidgetStyle.DEFAULT)
            assertEquals(MediaWidgetStyle.DEFAULT.id, repo.homePrefs.first().mediaWidgetStyle)
            assertEquals(MediaWidgetStyle.DEFAULT, MediaWidgetStyle.fromId(null))
            assertEquals(MediaWidgetStyle.DEFAULT, MediaWidgetStyle.fromId("bogus"))
            assertEquals(MediaWidgetStyle.EXPANDED, MediaWidgetStyle.fromId("expanded"))
        }

    @Test
    fun `mediaWidgetHeight defaults to medium and round-trips compact and large`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)
            assertEquals(MediaWidgetHeight.MEDIUM, repo.homePrefs.first().resolvedMediaWidgetHeight)
            repo.setMediaWidgetHeight(MediaWidgetHeight.COMPACT)
            assertEquals(MediaWidgetHeight.COMPACT, repo.homePrefs.first().resolvedMediaWidgetHeight)
            assertEquals(MediaWidgetHeight.COMPACT.id, repo.homePrefs.first().mediaWidgetHeight)
            repo.setMediaWidgetHeight(MediaWidgetHeight.LARGE)
            assertEquals(MediaWidgetHeight.LARGE, repo.homePrefs.first().resolvedMediaWidgetHeight)
            assertEquals(MediaWidgetHeight.MEDIUM, MediaWidgetHeight.fromId(null))
            assertEquals(MediaWidgetHeight.MEDIUM, MediaWidgetHeight.fromId("bogus"))
            assertEquals(MediaWidgetHeight.COMPACT, MediaWidgetHeight.fromId("compact"))
        }

    @Test
    fun `folderOpenStyle round-trips and falls back to bottom_sheet for unknown values`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)
            assertEquals(FolderOpenStyle.BOTTOM_SHEET, repo.homePrefs.first().resolvedFolderOpenStyle)
            repo.setFolderOpenStyle(FolderOpenStyle.POPUP)
            assertEquals(FolderOpenStyle.POPUP, repo.homePrefs.first().resolvedFolderOpenStyle)
            assertEquals(FolderOpenStyle.POPUP.id, repo.homePrefs.first().folderOpenStyle)
            repo.setFolderOpenStyle(FolderOpenStyle.FULL_PAGE)
            assertEquals(FolderOpenStyle.FULL_PAGE, repo.homePrefs.first().resolvedFolderOpenStyle)
            assertEquals(FolderOpenStyle.FULL_PAGE.id, repo.homePrefs.first().folderOpenStyle)
            assertEquals(FolderOpenStyle.BOTTOM_SHEET, FolderOpenStyle.fromId("bogus"))
        }

    @Test
    fun `quickButton preferences persist toggle and tap and swipe-up actions`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)

            repo.setShowQuickButton(true)
            repo.setQuickButtonTapAction(QuickButtonAction.LaunchApp("com.example.camera|0"))
            repo.setQuickButtonSwipeUpAction(QuickButtonAction.LockScreen)
            repo.setQuickButtonLongPressAction(QuickButtonAction.ExpandNotifications)

            val updated = repo.homePrefs.first()
            assertTrue(updated.showQuickButton)
            assertEquals(QuickButtonAction.LaunchApp("com.example.camera|0"), updated.resolvedQuickButtonTap)
            assertEquals(QuickButtonAction.LockScreen, updated.resolvedQuickButtonSwipeUp)
            assertEquals(QuickButtonAction.ExpandNotifications, updated.resolvedQuickButtonLongPress)
        }

    @Test
    fun `assistantAppKey and calendarAppKey persist and clear back to null`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)

            assertNull(repo.homePrefs.first().assistantAppKey)
            assertNull(repo.homePrefs.first().calendarAppKey)

            repo.setAssistantAppKey("com.example.assistant|0")
            repo.setCalendarAppKey("org.fossify.calendar|10")
            val updated = repo.homePrefs.first()
            assertEquals("com.example.assistant|0", updated.assistantAppKey)
            assertEquals("org.fossify.calendar|10", updated.calendarAppKey)

            repo.setAssistantAppKey(null)
            repo.setCalendarAppKey("   ")
            val cleared = repo.homePrefs.first()
            assertNull(cleared.assistantAppKey)
            assertNull(cleared.calendarAppKey)
        }

    @Test
    fun `searchAssistant and assistantSearchEngine persist and fall back to Gemini`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)

            assertTrue(repo.homePrefs.first().searchAssistant)
            assertEquals("gemini", repo.homePrefs.first().assistantSearchEngine)

            repo.setSearchAssistant(false)
            repo.setAssistantSearchEngine("perplexity")
            val updated = repo.homePrefs.first()
            assertFalse(updated.searchAssistant)
            assertEquals("perplexity", updated.assistantSearchEngine)

            repo.setAssistantSearchEngine("unknown_provider")
            assertEquals("gemini", repo.homePrefs.first().assistantSearchEngine)
        }

    @Test
    fun `clockFontWeight persists updates and migrates legacy josefin_light preference`() =
        runTest(UnconfinedTestDispatcher()) {
            val file = tempFolder.newFile("legacy_clock_weight_${System.nanoTime()}.preferences_pb")
            val dataStore = PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { file },
            )
            dataStore.edit { it[PrefsRepository.CLOCK_FONT_PRESET] = ClockFontPreset.LEGACY_JOSEFIN_LIGHT_ID }
            val repo = PrefsRepository(dataStore)

            val migrated = repo.homePrefs.first()
            assertEquals(ClockFontPreset.JOSEFIN_SANS.id, migrated.clockFontPreset)
            assertEquals(ClockFontWeight.LIGHT.id, migrated.clockFontWeight)

            repo.setClockFontWeight(ClockFontWeight.REGULAR.id)
            assertEquals(ClockFontWeight.REGULAR.id, repo.homePrefs.first().clockFontWeight)

            repo.setClockFontWeight(ClockFontWeight.BOLD.id)
            assertEquals(ClockFontWeight.BOLD.id, repo.homePrefs.first().clockFontWeight)
        }

    @Test
    fun `hiddenCalendarIds defaults empty, persists toggles and bulk updates, and ignores malformed values`() =
        runTest(UnconfinedTestDispatcher()) {
            val file = tempFolder.newFile("hidden_calendars_${System.nanoTime()}.preferences_pb")
            val dataStore = PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { file },
            )
            dataStore.edit { it[PrefsRepository.HIDDEN_CALENDAR_IDS] = setOf("7", "not-a-number") }
            val repo = PrefsRepository(dataStore)

            assertEquals(setOf(7L), repo.homePrefs.first().hiddenCalendarIds)

            repo.setCalendarHidden(12L, hidden = true)
            assertEquals(setOf(7L, 12L), repo.homePrefs.first().hiddenCalendarIds)

            repo.setCalendarHidden(7L, hidden = false)
            assertEquals(setOf(12L), repo.homePrefs.first().hiddenCalendarIds)

            repo.setCalendarHidden(12L, hidden = false)
            assertTrue(repo.homePrefs.first().hiddenCalendarIds.isEmpty())

            repo.setHiddenCalendarIds(setOf(3L, 5L))
            assertEquals(setOf(3L, 5L), repo.homePrefs.first().hiddenCalendarIds)

            repo.setCalendarHidden(3L, hidden = false)
            repo.setCalendarHidden(5L, hidden = false)
            assertTrue(repo.homePrefs.first().hiddenCalendarIds.isEmpty())
            assertNull(repo.snapshot()[PrefsRepository.HIDDEN_CALENDAR_IDS])

            repo.setHiddenCalendarIds(setOf(3L, 5L))
            repo.setHiddenCalendarIds(emptySet())
            assertTrue(repo.homePrefs.first().hiddenCalendarIds.isEmpty())
            assertNull(repo.snapshot()[PrefsRepository.HIDDEN_CALENDAR_IDS])
        }

    @Test
    fun `rootUiPrefs emits defaults and combined updates`() =
        runTest(UnconfinedTestDispatcher()) {
            val file = tempFolder.newFile("root_ui_prefs_${System.nanoTime()}.preferences_pb")
            val dataStore = PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { file },
            )
            val repo = PrefsRepository(dataStore)

            assertEquals(RootUiPrefs(), repo.rootUiPrefs.first())

            repo.setTextSizeScale(120)
            repo.setAppFont(AppFontPreset.MONO.id)
            repo.setThemeMode(ThemeMode.LIGHT)
            repo.setDynamicColor(true)
            repo.setGlassControls(true)
            repo.setWallpaperDimPercent(35)
            repo.setWallpaperBlurMode(WallpaperBlurMode.ALWAYS)
            repo.setWallpaperBlurLevel(99)
            repo.setHomeWidgets(
                listOf(
                    StoredHomeWidget(appWidgetId = 10, packageName = "com.example.w1", userSerialNumber = 0L),
                    StoredHomeWidget(appWidgetId = 11, packageName = "com.example.w2", userSerialNumber = 0L),
                ),
            )

            assertEquals(
                RootUiPrefs(
                    fontScale = 1.2f,
                    appFontPreset = AppFontPreset.MONO,
                    themeMode = ThemeMode.LIGHT,
                    dynamicColor = true,
                    glassControls = true,
                    wallpaperDimPercent = 35,
                    wallpaperBlurMode = WallpaperBlurMode.ALWAYS,
                    wallpaperBlurLevel = MAX_WALLPAPER_BLUR_LEVEL,
                    homeWidgetCount = 2,
                ),
                repo.rootUiPrefs.first(),
            )
            assertEquals(WallpaperBlurMode.ALWAYS, repo.homePrefs.first().resolvedWallpaperBlurMode)
            assertEquals(MAX_WALLPAPER_BLUR_LEVEL, repo.homePrefs.first().wallpaperBlurLevel)
            assertTrue(repo.homePrefs.first().dynamicColor)
            assertTrue(repo.dynamicColor.first())
        }

    @Test
    fun `alphabet edge prefs persist and clamp edge size`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)

            repo.setAlphabetRightSideOnly(false)
            assertFalse(repo.homePrefs.first().alphabetRightSideOnly)
            repo.setAlphabetRightSideOnly(true)
            assertTrue(repo.homePrefs.first().alphabetRightSideOnly)

            repo.setAlphabetEdgeSizeDp(4)
            assertEquals(16, repo.homePrefs.first().alphabetEdgeSizeDp)
            repo.setAlphabetEdgeSizeDp(200)
            assertEquals(64, repo.homePrefs.first().alphabetEdgeSizeDp)
            repo.setAlphabetEdgeSizeDp(40)
            assertEquals(40, repo.homePrefs.first().alphabetEdgeSizeDp)
        }

    @Test
    fun `recentInstallsClearedAtMs defaults to zero, persists positive values, and clears on non-positive`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)

            assertEquals(0L, repo.homePrefs.first().recentInstallsClearedAtMs)

            repo.setRecentInstallsClearedAtMs(1_700_000_000_000L)
            assertEquals(1_700_000_000_000L, repo.homePrefs.first().recentInstallsClearedAtMs)

            repo.setRecentInstallsClearedAtMs(0L)
            assertEquals(0L, repo.homePrefs.first().recentInstallsClearedAtMs)
            assertNull(repo.snapshot()[PrefsRepository.RECENT_INSTALLS_CLEARED_AT_MS])

            repo.setRecentInstallsClearedAtMs(42L)
            assertEquals(42L, repo.homePrefs.first().recentInstallsClearedAtMs)

            repo.setRecentInstallsClearedAtMs(-100L)
            assertEquals(0L, repo.homePrefs.first().recentInstallsClearedAtMs)
            assertNull(repo.snapshot()[PrefsRepository.RECENT_INSTALLS_CLEARED_AT_MS])
        }

    @Test
    fun `mindful delay prefs default, clamp duration, validate keys, and clear when empty`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)

            val defaults = repo.homePrefs.first()
            assertFalse(defaults.mindfulDelayEnabled)
            assertEquals(3, defaults.mindfulDelaySeconds)
            assertTrue(defaults.mindfulDelayAppKeys.isEmpty())

            repo.setMindfulDelayEnabled(true)
            assertTrue(repo.homePrefs.first().mindfulDelayEnabled)

            repo.setMindfulDelaySeconds(1)
            assertEquals(2, repo.homePrefs.first().mindfulDelaySeconds)
            repo.setMindfulDelaySeconds(45)
            assertEquals(15, repo.homePrefs.first().mindfulDelaySeconds)
            repo.setMindfulDelaySeconds(5)
            assertEquals(5, repo.homePrefs.first().mindfulDelaySeconds)

            repo.setAppMindfulDelay("com.social.app|0", true)
            repo.setAppMindfulDelay("com.social.app|10", true)
            repo.setAppMindfulDelay("", true)
            repo.setAppMindfulDelay("malformed", true)
            repo.setAppMindfulDelay("|0", true)
            repo.setAppMindfulDelay("com.bad|", true)
            assertEquals(setOf("com.social.app|0", "com.social.app|10"), repo.homePrefs.first().mindfulDelayAppKeys)

            repo.setAppMindfulDelay("com.social.app|0", false)
            assertEquals(setOf("com.social.app|10"), repo.homePrefs.first().mindfulDelayAppKeys)

            repo.setAppMindfulDelay("com.social.app|10", false)
            assertTrue(repo.homePrefs.first().mindfulDelayAppKeys.isEmpty())
            assertNull(repo.snapshot()[PrefsRepository.MINDFUL_DELAY_APP_KEYS])

            repo.setMindfulDelayAppKeys(setOf("com.video.app|0"))
            assertEquals(setOf("com.video.app|0"), repo.homePrefs.first().mindfulDelayAppKeys)
            repo.setMindfulDelayAppKeys(emptySet())
            assertNull(repo.snapshot()[PrefsRepository.MINDFUL_DELAY_APP_KEYS])
        }

    @Test
    fun `wallpaper night dim prefs emit defaults, persist, and clamp bounds`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)

            val defaults = repo.homePrefs.first()
            assertFalse(defaults.wallpaperNightDimEnabled)
            assertEquals(40, defaults.wallpaperNightDimPercent)
            assertEquals(21 * 60, defaults.wallpaperNightDimStartMinutes)
            assertEquals(7 * 60, defaults.wallpaperNightDimEndMinutes)

            val rootDefaults = repo.rootUiPrefs.first()
            assertFalse(rootDefaults.wallpaperNightDimEnabled)
            assertEquals(40, rootDefaults.wallpaperNightDimPercent)
            assertEquals(21 * 60, rootDefaults.wallpaperNightDimStartMinutes)
            assertEquals(7 * 60, rootDefaults.wallpaperNightDimEndMinutes)

            repo.setWallpaperNightDimEnabled(true)
            repo.setWallpaperNightDimPercent(2)
            assertEquals(5, repo.homePrefs.first().wallpaperNightDimPercent)
            repo.setWallpaperNightDimPercent(99)
            assertEquals(70, repo.homePrefs.first().wallpaperNightDimPercent)
            repo.setWallpaperNightDimPercent(55)

            repo.setWallpaperNightDimStartMinutes(-15)
            assertEquals(0, repo.homePrefs.first().wallpaperNightDimStartMinutes)
            repo.setWallpaperNightDimStartMinutes(22 * 60 + 15)

            repo.setWallpaperNightDimEndMinutes(2000)
            assertEquals(23 * 60 + 59, repo.homePrefs.first().wallpaperNightDimEndMinutes)
            repo.setWallpaperNightDimEndMinutes(6 * 60 + 30)

            val updatedHome = repo.homePrefs.first()
            assertTrue(updatedHome.wallpaperNightDimEnabled)
            assertEquals(55, updatedHome.wallpaperNightDimPercent)
            assertEquals(22 * 60 + 15, updatedHome.wallpaperNightDimStartMinutes)
            assertEquals(6 * 60 + 30, updatedHome.wallpaperNightDimEndMinutes)

            val updatedRoot = repo.rootUiPrefs.first()
            assertTrue(updatedRoot.wallpaperNightDimEnabled)
            assertEquals(55, updatedRoot.wallpaperNightDimPercent)
            assertEquals(22 * 60 + 15, updatedRoot.wallpaperNightDimStartMinutes)
            assertEquals(6 * 60 + 30, updatedRoot.wallpaperNightDimEndMinutes)
        }

    @Test
    fun `rotation and two-column layout default on for large screens and can be turned off`() =
        runTest(UnconfinedTestDispatcher()) {
            val file = tempFolder.newFile("test_prefs_${System.nanoTime()}.preferences_pb")
            val dataStore = PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { file },
            )
            val repo = PrefsRepository(dataStore)
            val defaults = repo.homePrefs.first()
            assertNull(defaults.allowHomeRotation)
            assertNull(defaults.twoColumnLayout)

            repo.setAllowHomeRotation(false)
            repo.setTwoColumnLayout(false)
            val changed = repo.homePrefs.first()
            assertEquals(false, changed.allowHomeRotation)
            assertEquals(false, changed.twoColumnLayout)
        }

    @Test
    fun `unset wide defaults stay unset while explicit choices persist and root exposes rotation`() =
        runTest(UnconfinedTestDispatcher()) {
            val file = tempFolder.newFile("test_prefs_${System.nanoTime()}.preferences_pb")
            val dataStore = PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { file },
            )
            val repo = PrefsRepository(dataStore)

            val defaults = repo.homePrefs.first()
            assertNull(defaults.allowHomeRotation)
            assertNull(defaults.twoColumnLayout)
            assertNull(repo.rootUiPrefs.first().allowHomeRotation)

            repo.setTwoColumnLayout(false)
            assertEquals(false, repo.homePrefs.first().twoColumnLayout)
            repo.setAllowHomeRotation(true)
            assertEquals(true, repo.rootUiPrefs.first().allowHomeRotation)
        }

    @Test
    fun `home side padding offset defaults to zero and clamps to its range`() =
        runTest(UnconfinedTestDispatcher()) {
            val file = tempFolder.newFile("test_prefs_${System.nanoTime()}.preferences_pb")
            val dataStore = PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { file },
            )
            val repo = PrefsRepository(dataStore)

            assertEquals(0, repo.homePrefs.first().homeSidePaddingOffsetDp)

            repo.setHomeSidePaddingOffset(24)
            assertEquals(24, repo.homePrefs.first().homeSidePaddingOffsetDp)

            repo.setHomeSidePaddingOffset(500)
            assertEquals(
                PrefsRepository.HOME_SIDE_PADDING_OFFSET_MAX_DP,
                repo.homePrefs.first().homeSidePaddingOffsetDp,
            )

            repo.setHomeSidePaddingOffset(-500)
            assertEquals(
                PrefsRepository.HOME_SIDE_PADDING_OFFSET_MIN_DP,
                repo.homePrefs.first().homeSidePaddingOffsetDp,
            )
        }

    @Test
    fun `standby preferences emit defaults, persist changes, and fall back on invalid night mode`() =
        runTest(UnconfinedTestDispatcher()) {
            val file = tempFolder.newFile("standby_prefs_${System.nanoTime()}.preferences_pb")
            val dataStore = PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { file },
            )
            val repo = PrefsRepository(dataStore)

            val defaults = repo.homePrefs.first()
            assertTrue(defaults.showDate)
            assertTrue(defaults.showNextAlarm)
            assertTrue(defaults.standbyShowDate)
            assertTrue(defaults.standbyShowNextAlarm)
            assertEquals(SystemInfoMetric.entries.toList(), defaults.standbySystemMetrics)
            assertTrue(defaults.standbyShowTimeline)
            assertTrue(defaults.standbyShowMedia)
            assertEquals(StandbyNightMode.AUTO, defaults.resolvedStandbyNightMode)
            assertFalse(defaults.standbyHideTimelineWhenLocked)

            repo.setShowDate(false)
            repo.setShowNextAlarm(false)
            repo.setStandbyShowDate(false)
            repo.setStandbyShowNextAlarm(false)
            repo.setStandbySystemMetrics(listOf(SystemInfoMetric.UPTIME, SystemInfoMetric.BATTERY))
            repo.setStandbyShowTimeline(false)
            repo.setStandbyShowMedia(false)
            repo.setStandbyNightMode(StandbyNightMode.ALWAYS)
            repo.setStandbyHideTimelineWhenLocked(true)

            val updated = repo.homePrefs.first()
            assertFalse(updated.showDate)
            assertFalse(updated.showNextAlarm)
            assertFalse(updated.standbyShowDate)
            assertFalse(updated.standbyShowNextAlarm)
            assertEquals(
                listOf(SystemInfoMetric.BATTERY, SystemInfoMetric.UPTIME),
                updated.standbySystemMetrics,
            )
            assertEquals(SystemInfoMetric.entries.toList(), updated.headerSystemMetrics)
            repo.setStandbySystemMetrics(emptyList())
            assertTrue(repo.homePrefs.first().standbySystemMetrics.isEmpty())
            assertFalse(updated.standbyShowTimeline)
            assertFalse(updated.standbyShowMedia)
            assertEquals(StandbyNightMode.ALWAYS, updated.resolvedStandbyNightMode)
            assertTrue(updated.standbyHideTimelineWhenLocked)

            dataStore.edit { it[PrefsRepository.STANDBY_NIGHT_MODE] = "invalid_mode" }
            assertEquals(StandbyNightMode.AUTO.id, repo.homePrefs.first().standbyNightMode)
            assertEquals(StandbyNightMode.AUTO, repo.homePrefs.first().resolvedStandbyNightMode)
        }
}

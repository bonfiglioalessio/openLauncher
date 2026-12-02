package io.github.bonfiglioalessio.openlauncher.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.bonfiglioalessio.openlauncher.util.ClockFontPreset
import io.github.bonfiglioalessio.openlauncher.util.ClockStyle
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
    fun `homePrefs defaults to immersive right-handed 100 percent text scale`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)
            val prefs = repo.homePrefs.first()

            assertTrue(prefs.hideStatusBar)
            assertTrue(prefs.hideNavBar)
            assertFalse(prefs.leftHandMode)
            assertEquals(1f, prefs.textSizeScale, 0.001f)
            assertTrue(prefs.showMediaWidget)
            assertNull(prefs.iconPackPackage)
            assertEquals(ClockFontPreset.JOSEFIN_BOLD.id, prefs.clockFontPreset)
            assertNull(prefs.clockFontCustomName)
            assertTrue(prefs.showNotificationPreviews)
            assertEquals(0, prefs.wallpaperDimPercent)
            assertEquals(ClockStyle.OUTLINE.id, prefs.clockStyle)
            assertFalse(prefs.showGeminiBar)
            assertFalse(prefs.doubleTapToLock)
        }

    @Test
    fun `setters persist updated values in homePrefs`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)

            repo.setHideStatusBar(false)
            repo.setHideNavBar(false)
            repo.setLeftHandMode(true)
            repo.setTextSizeScale(120)
            repo.setShowMediaWidget(false)
            repo.setIconPackPackage("com.whicons.iconpack")
            repo.setClockFont(ClockFontPreset.CUSTOM.id, "CustomClock.ttf")
            repo.setShowNotificationPreviews(false)
            repo.setWallpaperDimPercent(40)
            repo.setClockStyle(ClockStyle.STACKED.id)
            repo.setShowGeminiBar(true)
            repo.setDoubleTapToLock(true)

            val prefs = repo.homePrefs.first()
            assertFalse(prefs.hideStatusBar)
            assertFalse(prefs.hideNavBar)
            assertTrue(prefs.leftHandMode)
            assertEquals(1.2f, prefs.textSizeScale, 0.001f)
            assertFalse(prefs.showMediaWidget)
            assertEquals("com.whicons.iconpack", prefs.iconPackPackage)
            assertEquals(ClockFontPreset.CUSTOM.id, prefs.clockFontPreset)
            assertEquals("CustomClock.ttf", prefs.clockFontCustomName)
            assertFalse(prefs.showNotificationPreviews)
            assertEquals(40, prefs.wallpaperDimPercent)
            assertEquals(ClockStyle.STACKED.id, prefs.clockStyle)
            assertTrue(prefs.showGeminiBar)
            assertTrue(prefs.doubleTapToLock)

            repo.setWallpaperDimPercent(95)
            assertEquals(70, repo.homePrefs.first().wallpaperDimPercent)

            repo.setIconPackPackage(null)
            assertNull(repo.homePrefs.first().iconPackPackage)
        }
}

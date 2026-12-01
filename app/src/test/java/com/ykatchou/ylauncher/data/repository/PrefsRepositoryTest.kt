package com.ykatchou.ylauncher.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

            val prefs = repo.homePrefs.first()
            assertFalse(prefs.hideStatusBar)
            assertFalse(prefs.hideNavBar)
            assertTrue(prefs.leftHandMode)
            assertEquals(1.2f, prefs.textSizeScale, 0.001f)
            assertFalse(prefs.showMediaWidget)
        }
}

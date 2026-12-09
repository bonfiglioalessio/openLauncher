package io.github.bonfiglioalessio.openlauncher.ui.home

import android.os.Process
import io.github.bonfiglioalessio.openlauncher.data.db.FavoriteDao
import io.github.bonfiglioalessio.openlauncher.data.db.FolderDao
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.PrivateSpaceState
import io.github.bonfiglioalessio.openlauncher.data.repository.AppRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.HomeFolderRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.util.MainDispatcherRule
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class HomeViewModelFolderTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val userHandle = Process.myUserHandle()
    private val appListFlow = MutableStateFlow<List<AppInfo>>(emptyList())
    private val favoritesFlow = MutableStateFlow<List<FavoriteApp>>(emptyList())
    private val foldersFlow = MutableStateFlow<List<HomeFolder>>(emptyList())
    private val folderAppsFlow = MutableStateFlow<List<FolderApp>>(emptyList())

    private lateinit var folderRepository: HomeFolderRepository
    private lateinit var viewModel: HomeViewModel

    private fun app(label: String, pkg: String, serial: Long = 0L) = AppInfo(
        appLabel = label,
        packageName = pkg,
        activityClassName = "$pkg.Main",
        userHandle = userHandle,
        userSerialNumber = serial,
        isWorkProfile = serial > 0L,
    )

    @Before
    fun setUp() {
        appListFlow.value = listOf(
            app("WhatsApp", "com.whatsapp"),
            app("Telegram", "org.telegram"),
            app("Spotify", "com.spotify"),
        )
        val appRepository = mockk<AppRepository>(relaxed = true) {
            every { appList } returns appListFlow
            every { privateSpaceState } returns MutableStateFlow(PrivateSpaceState.Absent)
        }
        val favoriteDao = mockk<FavoriteDao>(relaxed = true) {
            every { getAllFavorites() } returns favoritesFlow
        }
        val folderDao = mockk<FolderDao>(relaxed = true) {
            every { observeAllFolders() } returns foldersFlow
            every { observeAllFolderApps() } returns folderAppsFlow
        }
        folderRepository = mockk(relaxed = true)
        val prefsRepository = mockk<PrefsRepository>(relaxed = true) {
            every { homePrefs } returns MutableStateFlow(HomePrefs())
            every { hiddenAppKeys } returns MutableStateFlow(emptySet())
        }

        viewModel = HomeViewModel(
            appRepository = appRepository,
            favoriteDao = favoriteDao,
            searchHistoryDao = mockk(relaxed = true) { every { observeAll() } returns MutableStateFlow(emptyList()) },
            todoTaskDao = mockk(relaxed = true) { every { observeAll() } returns MutableStateFlow(emptyList()) },
            calendarRepository = mockk(relaxed = true) {
                every { events } returns MutableStateFlow(emptyList())
                every { hasPermission } returns MutableStateFlow(false)
            },
            prefsRepository = prefsRepository,
            mediaPlaybackMonitor = mockk(relaxed = true) { every { playbackState } returns MutableStateFlow(null) },
            ioDispatcher = mainDispatcherRule.testDispatcher,
            defaultDispatcher = mainDispatcherRule.testDispatcher,
            folderRepository = folderRepository,
            folderDao = folderDao,
        )
    }

    @Test
    fun `homeEntries and folderIdsByAppKey react to favorites folders and folderApps`() = runTest {
        favoritesFlow.value = listOf(FavoriteApp(position = 0, packageName = "com.spotify", displayName = "Spotify", userHandleString = "0"))
        foldersFlow.value = listOf(HomeFolder(id = 7L, name = "Social", position = 1))
        folderAppsFlow.value = listOf(
            FolderApp(folderId = 7L, position = 0, packageName = "com.whatsapp", displayName = "WhatsApp", userHandleString = "0"),
            FolderApp(folderId = 7L, position = 1, packageName = "org.telegram", displayName = "Telegram", userHandleString = "0"),
        )

        val entries = viewModel.homeEntries.value
        assertEquals(2, entries.size)
        assertEquals("app:com.spotify|0", (entries[0] as HomeEntry.App).stableKey)
        val folder = entries[1] as HomeEntry.Folder
        assertEquals("folder:7", folder.stableKey)
        assertEquals(listOf("com.whatsapp|0", "org.telegram|0"), folder.apps.map { it.appKey })

        assertEquals(setOf(7L), viewModel.folderIdsByAppKey.value["com.whatsapp|0"])
        assertEquals(emptySet<Long>(), viewModel.folderIdsByAppKey.value["com.spotify|0"].orEmpty())
    }

    @Test
    fun `folder mutations delegate cleanly to HomeFolderRepository`() = runTest {
        val wa = app("WhatsApp", "com.whatsapp")
        viewModel.toggleFavorite(wa)
        viewModel.createFolder("Social", listOf(wa), "Folder")
        viewModel.toggleAppInFolder(wa, 7L)
        viewModel.removeAppFromFolder(7L, wa)
        viewModel.deleteFolder(7L)
        viewModel.ungroupFolder(7L)

        coVerify(exactly = 1) { folderRepository.toggleTopLevelFavorite(wa) }
        coVerify(exactly = 1) { folderRepository.createFolder("Social", listOf(wa), "Folder") }
        coVerify(exactly = 1) { folderRepository.toggleAppInFolder(wa, 7L) }
        coVerify(exactly = 1) { folderRepository.removeAppFromFolder(7L, "com.whatsapp", 0L) }
        coVerify(exactly = 1) { folderRepository.deleteFolder(7L) }
        coVerify(exactly = 1) { folderRepository.ungroupFolder(7L) }
    }
}

package io.github.bonfiglioalessio.openlauncher.ui.home

import io.github.bonfiglioalessio.openlauncher.data.calendar.CalendarRepository
import io.github.bonfiglioalessio.openlauncher.data.db.FavoriteDao
import io.github.bonfiglioalessio.openlauncher.data.db.SearchHistoryDao
import io.github.bonfiglioalessio.openlauncher.data.db.TodoTaskDao
import io.github.bonfiglioalessio.openlauncher.data.files.FileSearchRepository
import io.github.bonfiglioalessio.openlauncher.data.media.MediaPlaybackMonitor
import io.github.bonfiglioalessio.openlauncher.data.media.MediaPlaybackState
import io.github.bonfiglioalessio.openlauncher.data.model.PrivateSpaceState
import io.github.bonfiglioalessio.openlauncher.data.model.SearchFile
import io.github.bonfiglioalessio.openlauncher.data.repository.AppRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelFileSearchTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `scans SAF folders once per Search open, filters in memory, and clears on close`() = runTest {
        val folderUri = "content://com.android.externalstorage.documents/tree/primary%3ADocuments"
        val homePrefsFlow = MutableStateFlow(HomePrefs())
        val indexed = listOf(
            SearchFile(uri = "content://doc/1", name = "Budget 2026.pdf", folderLabel = "Documents"),
            SearchFile(uri = "content://doc/2", name = "Notes.md", folderLabel = "Documents"),
        )
        val fileSearchRepository = mockk<FileSearchRepository>(relaxed = true) {
            coEvery { searchableFiles(setOf(folderUri)) } returns indexed
        }

        val viewModel = HomeViewModel(
            appRepository = mockk<AppRepository>(relaxed = true) {
                every { appList } returns MutableStateFlow(emptyList())
                every { privateSpaceState } returns MutableStateFlow(PrivateSpaceState.Absent)
            },
            favoriteDao = mockk<FavoriteDao>(relaxed = true) {
                every { getAllFavorites() } returns MutableStateFlow(emptyList())
            },
            searchHistoryDao = mockk<SearchHistoryDao>(relaxed = true) {
                every { observeAll() } returns MutableStateFlow(emptyList())
            },
            todoTaskDao = mockk<TodoTaskDao>(relaxed = true) {
                every { observeAll() } returns MutableStateFlow(emptyList())
            },
            calendarRepository = mockk<CalendarRepository>(relaxed = true) {
                every { events } returns MutableStateFlow(emptyList())
                every { calendars } returns MutableStateFlow(emptyList())
                every { hasPermission } returns MutableStateFlow(false)
            },
            prefsRepository = mockk<PrefsRepository>(relaxed = true) {
                every { homePrefs } returns homePrefsFlow
                every { hiddenAppKeys } returns MutableStateFlow(emptySet())
                every { customAppLabels } returns MutableStateFlow(emptyMap())
                every { customAppIcons } returns MutableStateFlow(emptyMap())
            },
            mediaPlaybackMonitor = mockk<MediaPlaybackMonitor>(relaxed = true) {
                every { playbackState } returns MutableStateFlow<MediaPlaybackState?>(null)
            },
            ioDispatcher = mainDispatcherRule.testDispatcher,
            defaultDispatcher = mainDispatcherRule.testDispatcher,
            fileSearchRepository = fileSearchRepository,
        )

        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.filteredFiles.collect {}
        }

        // Home screen with no folders configured: never scans.
        advanceUntilIdle()
        coVerify(exactly = 0) { fileSearchRepository.searchableFiles(any()) }

        // Search opened with no folders configured: still never scans.
        viewModel.openSearch()
        advanceUntilIdle()
        coVerify(exactly = 0) { fileSearchRepository.searchableFiles(any()) }
        viewModel.closeSearch()
        advanceUntilIdle()

        // Folders configured on Home: waits until Search opens.
        homePrefsFlow.value = HomePrefs(searchFileFolders = setOf(folderUri))
        advanceUntilIdle()
        coVerify(exactly = 0) { fileSearchRepository.searchableFiles(any()) }

        // Opening Search scans once; typing filters in memory without rescanning.
        viewModel.openSearch()
        advanceUntilIdle()
        coVerify(exactly = 1) { fileSearchRepository.searchableFiles(setOf(folderUri)) }

        viewModel.updateSearchQuery("bud")
        advanceUntilIdle()
        assertEquals(listOf("Budget 2026.pdf"), viewModel.filteredFiles.value.map { it.name })

        viewModel.updateSearchQuery("notes")
        advanceUntilIdle()
        assertEquals(listOf("Notes.md"), viewModel.filteredFiles.value.map { it.name })
        coVerify(exactly = 1) { fileSearchRepository.searchableFiles(any()) }

        // Closing Search clears matches.
        viewModel.closeSearch()
        advanceUntilIdle()
        assertTrue(viewModel.filteredFiles.value.isEmpty())

        collector.cancel()
    }
}

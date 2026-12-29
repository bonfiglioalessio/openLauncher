package io.github.bonfiglioalessio.openlauncher.ui.home

import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.os.Process
import io.github.bonfiglioalessio.openlauncher.data.calendar.CalendarEvent
import io.github.bonfiglioalessio.openlauncher.data.calendar.CalendarRepository
import io.github.bonfiglioalessio.openlauncher.data.db.FavoriteDao
import io.github.bonfiglioalessio.openlauncher.data.db.FolderDao
import io.github.bonfiglioalessio.openlauncher.data.db.SearchHistoryDao
import io.github.bonfiglioalessio.openlauncher.data.db.TodoTaskDao
import io.github.bonfiglioalessio.openlauncher.data.media.MediaPlaybackMonitor
import io.github.bonfiglioalessio.openlauncher.data.media.MediaPlaybackState
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.PrivateSpaceState
import io.github.bonfiglioalessio.openlauncher.data.model.SearchHistoryEntry
import io.github.bonfiglioalessio.openlauncher.data.model.StoredHomeWidget
import io.github.bonfiglioalessio.openlauncher.data.model.StoredOverlayWidget
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetOverlayHeight
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.repository.AppRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.HomeFolderRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.data.widget.HomeWidgetHostManager
import io.github.bonfiglioalessio.openlauncher.data.widget.PendingWidgetOp
import io.github.bonfiglioalessio.openlauncher.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class HomeViewModelWidgetTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val userHandle = Process.myUserHandle()
    private lateinit var homePrefsFlow: MutableStateFlow<HomePrefs>
    private lateinit var appListFlow: MutableStateFlow<List<AppInfo>>
    private lateinit var foldersFlow: MutableStateFlow<List<HomeFolder>>
    private lateinit var appRepository: AppRepository
    private lateinit var prefsRepository: PrefsRepository
    private lateinit var widgetHostManager: HomeWidgetHostManager
    private lateinit var folderDao: FolderDao
    private lateinit var folderRepository: HomeFolderRepository
    private lateinit var viewModel: HomeViewModel

    private fun providerInfo(pkg: String): AppWidgetProviderInfo =
        AppWidgetProviderInfo().apply {
            provider = ComponentName(pkg, "$pkg.WidgetProvider")
        }

    @Before
    fun setUp() {
        homePrefsFlow = MutableStateFlow(HomePrefs())
        appListFlow = MutableStateFlow(emptyList())
        foldersFlow = MutableStateFlow(emptyList())
        appRepository = mockk(relaxed = true) {
            every { appList } returns appListFlow
            every { privateSpaceState } returns MutableStateFlow(PrivateSpaceState.Absent)
            every { pausedProfileSerials() } returns emptySet()
            every { privateProfileSerials() } returns emptySet()
        }
        prefsRepository = mockk(relaxed = true) {
            every { homePrefs } returns homePrefsFlow
            every { hiddenAppKeys } returns MutableStateFlow(emptySet())
            coEvery { setHomeWidgets(any()) } answers {
                homePrefsFlow.value = homePrefsFlow.value.copy(homeWidgets = firstArg())
            }
            coEvery { removeHomeWidget(any()) } answers {
                val id = firstArg<Int>()
                homePrefsFlow.value = homePrefsFlow.value.copy(
                    homeWidgets = homePrefsFlow.value.homeWidgets.filterNot { it.appWidgetId == id }
                )
            }
        }
        widgetHostManager = mockk(relaxed = true) {
            every { pendingOp } returns null
            every { hasPersistingOps() } returns false
            every { getAppWidgetInfo(any()) } returns null
            every { isReconfigurable(any()) } returns false
        }

        val favoriteDao = mockk<FavoriteDao>(relaxed = true) {
            every { getAllFavorites() } returns MutableStateFlow(emptyList<FavoriteApp>())
        }
        val searchHistoryDao = mockk<SearchHistoryDao>(relaxed = true) {
            every { observeAll() } returns MutableStateFlow(emptyList<SearchHistoryEntry>())
        }
        val todoTaskDao = mockk<TodoTaskDao>(relaxed = true) {
            every { observeAll() } returns MutableStateFlow(emptyList<TodoTask>())
        }
        val calendarRepository = mockk<CalendarRepository>(relaxed = true) {
            every { events } returns MutableStateFlow(emptyList<CalendarEvent>())
            every { calendars } returns MutableStateFlow(emptyList())
            every { hasPermission } returns MutableStateFlow(false)
        }
        val mediaPlaybackMonitor = mockk<MediaPlaybackMonitor>(relaxed = true) {
            every { playbackState } returns MutableStateFlow<MediaPlaybackState?>(null)
        }
        folderDao = mockk(relaxed = true) {
            every { observeAllFolders() } returns foldersFlow
            every { observeAllFolderApps() } returns MutableStateFlow(emptyList<FolderApp>())
            coEvery { getAllFoldersOnce() } answers { foldersFlow.value }
        }
        folderRepository = mockk(relaxed = true) {
            coEvery { clearFolderWidget(any()) } answers {
                val id = firstArg<Long>()
                val existing = foldersFlow.value.firstOrNull { it.id == id }?.widgetId
                foldersFlow.value = foldersFlow.value.map { folder ->
                    if (folder.id == id) {
                        folder.copy(widgetId = null, widgetPackageName = null, widgetUserSerial = null, widgetHeight = null)
                    } else {
                        folder
                    }
                }
                existing?.takeIf { it > 0 }
            }
            coEvery { deleteFolder(any()) } answers {
                val id = firstArg<Long>()
                val existing = foldersFlow.value.firstOrNull { it.id == id }?.widgetId
                foldersFlow.value = foldersFlow.value.filterNot { it.id == id }
                existing?.takeIf { it > 0 }
            }
        }

        viewModel = HomeViewModel(
            appRepository = appRepository,
            favoriteDao = favoriteDao,
            searchHistoryDao = searchHistoryDao,
            todoTaskDao = todoTaskDao,
            calendarRepository = calendarRepository,
            prefsRepository = prefsRepository,
            mediaPlaybackMonitor = mediaPlaybackMonitor,
            ioDispatcher = mainDispatcherRule.testDispatcher,
            defaultDispatcher = mainDispatcherRule.testDispatcher,
            widgetHostManager = widgetHostManager,
            folderRepository = folderRepository,
            folderDao = folderDao,
        )
    }

    @Test
    fun `reconcileHomeWidgets preserves paused work profile widgets while excluding them from resolved list`() =
        runTest {
            val personal = StoredHomeWidget(11, "com.clock", 0L)
            val workPaused = StoredHomeWidget(12, "com.work.cal", 10L)
            homePrefsFlow.value = HomePrefs(homeWidgets = listOf(personal, workPaused))
            every { appRepository.pausedProfileSerials() } returns setOf(10L)
            every { widgetHostManager.getAppWidgetInfo(11) } returns providerInfo("com.clock")
            every { widgetHostManager.getAppWidgetInfo(12) } returns null

            viewModel.reconcileHomeWidgets()

            // Stored widgets must preserve the paused work profile widget
            assertEquals(listOf(personal, workPaused), homePrefsFlow.value.homeWidgets)
            assertEquals(listOf(11), viewModel.resolvedHomeWidgets.value.map { it.stored.appWidgetId })
            verify(exactly = 0) { widgetHostManager.deleteAppWidgetId(12) }
        }

    @Test
    fun `reconcileHomeWidgets prunes unbound personal widgets and deletes host ids`() =
        runTest {
            val valid = StoredHomeWidget(21, "com.weather", 0L)
            val uninstalled = StoredHomeWidget(22, "com.gone", 0L)
            homePrefsFlow.value = HomePrefs(homeWidgets = listOf(valid, uninstalled))
            every { widgetHostManager.getAppWidgetInfo(21) } returns providerInfo("com.weather")
            every { widgetHostManager.getAppWidgetInfo(22) } returns null

            viewModel.reconcileHomeWidgets()

            assertEquals(listOf(valid), homePrefsFlow.value.homeWidgets)
            verify(exactly = 1) { widgetHostManager.deleteAppWidgetId(22) }
            verify(exactly = 1) { widgetHostManager.deleteOrphanedHostIds(setOf(21)) }
        }

    @Test
    fun `reconcileHomeWidgets skips orphan deletion while pendingOp is active`() =
        runTest {
            val pendingInfo = providerInfo("com.pending")
            every { widgetHostManager.pendingOp } returns PendingWidgetOp.AddBind(33, pendingInfo, 0L)
            homePrefsFlow.value = HomePrefs(homeWidgets = emptyList())

            viewModel.reconcileHomeWidgets()

            verify(exactly = 0) { widgetHostManager.deleteOrphanedHostIds(any()) }
            verify(exactly = 0) { widgetHostManager.deleteAppWidgetId(33) }
        }

    @Test
    fun `removeHomeWidget deletes host id and removes from prefs`() =
        runTest {
            val w1 = StoredHomeWidget(41, "com.one", 0L)
            val w2 = StoredHomeWidget(42, "com.two", 0L)
            homePrefsFlow.value = HomePrefs(homeWidgets = listOf(w1, w2))

            viewModel.removeHomeWidget(41)

            verify(exactly = 1) { widgetHostManager.deleteAppWidgetId(41) }
            assertEquals(listOf(w2), homePrefsFlow.value.homeWidgets)
            assertTrue(viewModel.resolvedHomeWidgets.value.isEmpty())
        }

    @Test
    fun `reorderHomeWidgets and setWidgetCarouselHeight persist updates`() =
        runTest {
            val w1 = StoredHomeWidget(51, "com.one", 0L)
            val w2 = StoredHomeWidget(52, "com.two", 0L)
            homePrefsFlow.value = HomePrefs(homeWidgets = listOf(w1, w2))

            viewModel.reorderHomeWidgets(listOf(w2, w1))
            viewModel.setWidgetCarouselHeight(WidgetCarouselHeight.LARGE.id)

            coVerify { prefsRepository.setHomeWidgets(listOf(w2, w1)) }
            coVerify { prefsRepository.setWidgetCarouselHeight(WidgetCarouselHeight.LARGE.id) }
        }

    @Test
    fun `reconcileHomeWidgets awaits DataStore emission instead of pruning against empty initial state`() =
        runTest {
            val delayedPrefs = MutableSharedFlow<HomePrefs>(replay = 1)
            val localPrefsRepo = mockk<PrefsRepository>(relaxed = true) {
                every { homePrefs } returns delayedPrefs
                every { hiddenAppKeys } returns MutableStateFlow(emptySet())
            }
            val valid = StoredHomeWidget(61, "com.clock", 0L)
            every { widgetHostManager.getAppWidgetInfo(61) } returns providerInfo("com.clock")

            val coldVm = HomeViewModel(
                appRepository = appRepository,
                favoriteDao = mockk(relaxed = true) { every { getAllFavorites() } returns MutableStateFlow(emptyList()) },
                searchHistoryDao = mockk(relaxed = true) { every { observeAll() } returns MutableStateFlow(emptyList()) },
                todoTaskDao = mockk(relaxed = true) { every { observeAll() } returns MutableStateFlow(emptyList()) },
                calendarRepository = mockk(relaxed = true) {
                    every { events } returns MutableStateFlow(emptyList())
                    every { hasPermission } returns MutableStateFlow(false)
                },
                prefsRepository = localPrefsRepo,
                mediaPlaybackMonitor = mockk(relaxed = true) {
                    every { playbackState } returns MutableStateFlow(null)
                },
                ioDispatcher = mainDispatcherRule.testDispatcher,
                defaultDispatcher = mainDispatcherRule.testDispatcher,
                widgetHostManager = widgetHostManager,
            )

            // Emit real DataStore prefs after reconcileHomeWidgets starts (simulating cold-start race)
            coldVm.reconcileHomeWidgets()
            delayedPrefs.emit(HomePrefs(homeWidgets = listOf(valid)))

            verify(exactly = 0) { widgetHostManager.deleteAppWidgetId(61) }
            verify(exactly = 1) { widgetHostManager.deleteOrphanedHostIds(setOf(61)) }
        }

    @Test
    fun `reconcileHomeWidgets skips orphan pruning while widget persistence is in flight`() =
        runTest {
            every { widgetHostManager.hasPersistingOps() } returns true
            homePrefsFlow.value = HomePrefs(homeWidgets = emptyList())

            viewModel.reconcileHomeWidgets()

            verify(exactly = 0) { widgetHostManager.deleteOrphanedHostIds(any()) }
        }

    @Test
    fun `resolvedHomeWidgets ignores unrelated HomePrefs changes`() =
        runTest {
            val widget = StoredHomeWidget(71, "com.clock", 0L)
            every { widgetHostManager.getAppWidgetInfo(71) } returns providerInfo("com.clock")
            homePrefsFlow.value = HomePrefs(homeWidgets = listOf(widget), wallpaperDimPercent = 0)
            assertEquals(listOf(71), viewModel.resolvedHomeWidgets.value.map { it.stored.appWidgetId })

            homePrefsFlow.value = HomePrefs(homeWidgets = listOf(widget), wallpaperDimPercent = 40)

            verify(exactly = 1) { widgetHostManager.getAppWidgetInfo(71) }
        }

    @Test
    fun `reconcileHomeWidgets preserves valid and paused folder widgets while pruning unbound ones`() =
        runTest {
            val validFolder = HomeFolder(
                id = 1L,
                name = "Weather",
                position = 0,
                widgetId = 81,
                widgetPackageName = "com.weather",
                widgetUserSerial = 0L,
            )
            val pausedFolder = HomeFolder(
                id = 2L,
                name = "Work",
                position = 1,
                widgetId = 82,
                widgetPackageName = "com.work.cal",
                widgetUserSerial = 10L,
            )
            val goneFolder = HomeFolder(
                id = 3L,
                name = "Gone",
                position = 2,
                widgetId = 83,
                widgetPackageName = "com.gone",
                widgetUserSerial = 0L,
            )
            every { appRepository.pausedProfileSerials() } returns setOf(10L)
            every { widgetHostManager.getAppWidgetInfo(81) } returns providerInfo("com.weather")
            every { widgetHostManager.getAppWidgetInfo(82) } returns null
            every { widgetHostManager.getAppWidgetInfo(83) } returns null
            foldersFlow.value = listOf(validFolder, pausedFolder, goneFolder)

            // Valid folder widget resolves while paused work folder widget stays hidden.
            assertEquals(setOf(1L), viewModel.resolvedFolderWidgets.value.keys)

            viewModel.reconcileHomeWidgets()

            coVerify(exactly = 1) { folderRepository.clearFolderWidget(3L) }
            coVerify(exactly = 0) { folderRepository.clearFolderWidget(2L) }
            verify(exactly = 1) { widgetHostManager.deleteAppWidgetId(83) }
            verify(exactly = 0) { widgetHostManager.deleteAppWidgetId(82) }
            verify(exactly = 1) { widgetHostManager.deleteOrphanedHostIds(setOf(81, 82)) }
        }

    @Test
    fun `removeFolderWidget and deleteFolder delete folder widget host ids`() =
        runTest {
            foldersFlow.value = listOf(
                HomeFolder(
                    id = 10L,
                    name = "A",
                    position = 0,
                    widgetId = 91,
                    widgetPackageName = "com.a",
                    widgetUserSerial = 0L,
                ),
                HomeFolder(
                    id = 11L,
                    name = "B",
                    position = 1,
                    widgetId = 92,
                    widgetPackageName = "com.b",
                    widgetUserSerial = 0L,
                ),
            )

            viewModel.removeFolderWidget(10L)
            viewModel.deleteFolder(11L)

            verify(exactly = 1) { widgetHostManager.deleteAppWidgetId(91) }
            verify(exactly = 1) { widgetHostManager.deleteAppWidgetId(92) }
        }

    @Test
    fun `reconcileHomeWidgets runs empty cleanup once and resumes when a widget is added`() =
        runTest {
            homePrefsFlow.value = HomePrefs(homeWidgets = emptyList())
            foldersFlow.value = emptyList()

            viewModel.reconcileHomeWidgets()
            viewModel.reconcileHomeWidgets()

            verify(exactly = 1) { widgetHostManager.deleteOrphanedHostIds(emptySet()) }
            verify(exactly = 0) { appRepository.pausedProfileSerials() }
            verify(exactly = 0) { appRepository.privateProfileSerials() }

            val widget = StoredHomeWidget(appWidgetId = 99, packageName = "com.example.clock", userSerialNumber = 0L)
            every { widgetHostManager.getAppWidgetInfo(99) } returns providerInfo("com.example.clock")
            homePrefsFlow.value = HomePrefs(homeWidgets = listOf(widget))

            viewModel.reconcileHomeWidgets()

            verify(atLeast = 1) { appRepository.pausedProfileSerials() }
            verify(atLeast = 1) { appRepository.privateProfileSerials() }
            verify(exactly = 1) { widgetHostManager.deleteOrphanedHostIds(setOf(99)) }
        }

    @Test
    fun `reconcileHomeWidgets preserves valid and paused overlay widgets and prunes unbound ones`() =
        runTest {
            val valid = StoredOverlayWidget(201, "com.example.cal", 0L, WidgetOverlayHeight.LARGE)
            val pausedWork = StoredOverlayWidget(202, "com.work.notes", 10L, WidgetOverlayHeight.MEDIUM)
            val unbound = StoredOverlayWidget(203, "com.example.gone", 0L, WidgetOverlayHeight.COMPACT)
            homePrefsFlow.value = HomePrefs(overlayWidgets = listOf(valid, pausedWork, unbound))
            foldersFlow.value = emptyList()
            every { appRepository.pausedProfileSerials() } returns setOf(10L)
            every { widgetHostManager.getAppWidgetInfo(201) } returns providerInfo("com.example.cal")
            every { widgetHostManager.getAppWidgetInfo(203) } returns null

            viewModel.reconcileHomeWidgets()

            coVerify(exactly = 1) { prefsRepository.setOverlayWidgets(listOf(valid, pausedWork)) }
            verify(exactly = 1) { widgetHostManager.deleteAppWidgetId(203) }
            verify(exactly = 1) { widgetHostManager.deleteOrphanedHostIds(setOf(201, 202)) }
        }

    @Test
    fun `overlay widget actions open mode and delegate reorder, height, and remove`() =
        runTest {
            val w1 = StoredOverlayWidget(301, "com.example.a", 0L, WidgetOverlayHeight.MEDIUM)
            val w2 = StoredOverlayWidget(302, "com.example.b", 0L, WidgetOverlayHeight.LARGE)

            viewModel.openWidgets()
            assertEquals(HomeUiMode.Widgets, viewModel.uiMode.value)

            viewModel.reorderOverlayWidgets(listOf(w2, w1))
            viewModel.setOverlayWidgetHeight(301, WidgetOverlayHeight.EXTRA_LARGE)
            viewModel.removeOverlayWidget(302)

            coVerify(exactly = 1) { prefsRepository.setOverlayWidgets(listOf(w2, w1)) }
            coVerify(exactly = 1) { prefsRepository.setOverlayWidgetHeight(301, WidgetOverlayHeight.EXTRA_LARGE) }
            verify(exactly = 1) { widgetHostManager.deleteAppWidgetId(302) }
            coVerify(exactly = 1) { prefsRepository.removeOverlayWidget(302) }
        }
}

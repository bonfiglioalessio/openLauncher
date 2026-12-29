package io.github.bonfiglioalessio.openlauncher.ui.home

import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.IntentSender
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.bonfiglioalessio.openlauncher.data.calendar.CalendarEvent
import io.github.bonfiglioalessio.openlauncher.data.calendar.CalendarRepository
import io.github.bonfiglioalessio.openlauncher.data.calendar.DeviceCalendar
import io.github.bonfiglioalessio.openlauncher.data.calendar.filterCalendarEvents
import io.github.bonfiglioalessio.openlauncher.data.db.FavoriteDao
import io.github.bonfiglioalessio.openlauncher.data.db.FolderDao
import io.github.bonfiglioalessio.openlauncher.data.db.SearchHistoryDao
import io.github.bonfiglioalessio.openlauncher.data.db.TodoTaskDao
import io.github.bonfiglioalessio.openlauncher.data.media.MediaPlaybackMonitor
import io.github.bonfiglioalessio.openlauncher.data.media.MediaPlaybackState
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.SystemInfoMetric
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherSnapshot
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherTempUnit
import io.github.bonfiglioalessio.openlauncher.data.model.AppIndex
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.FolderShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.LiveShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.homeShortcutKey
import io.github.bonfiglioalessio.openlauncher.data.model.PrivateSpaceState
import io.github.bonfiglioalessio.openlauncher.data.model.QuickButtonAction
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChip
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsAlignment
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsDisplayMode
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsShape
import io.github.bonfiglioalessio.openlauncher.data.model.RailEntry
import io.github.bonfiglioalessio.openlauncher.data.contacts.ContactsRepository
import io.github.bonfiglioalessio.openlauncher.data.files.FileSearchRepository
import io.github.bonfiglioalessio.openlauncher.data.model.SearchContact
import io.github.bonfiglioalessio.openlauncher.data.model.SearchFile
import io.github.bonfiglioalessio.openlauncher.data.model.SearchShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.matchSearchContacts
import io.github.bonfiglioalessio.openlauncher.data.model.matchSearchFiles
import io.github.bonfiglioalessio.openlauncher.data.model.matchSearchShortcuts
import io.github.bonfiglioalessio.openlauncher.data.model.StoredHomeWidget
import io.github.bonfiglioalessio.openlauncher.data.model.StoredOverlayWidget
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetOverlayHeight
import io.github.bonfiglioalessio.openlauncher.data.model.buildAppIndex
import io.github.bonfiglioalessio.openlauncher.data.model.recentInstallsCutoffMs
import io.github.bonfiglioalessio.openlauncher.data.model.buildFolderEntries
import io.github.bonfiglioalessio.openlauncher.data.model.buildHomeEntries
import io.github.bonfiglioalessio.openlauncher.data.model.normalizeAppLabel
import io.github.bonfiglioalessio.openlauncher.data.model.reconcileStoredWidgets
import io.github.bonfiglioalessio.openlauncher.data.model.resolveShortcutEntries
import io.github.bonfiglioalessio.openlauncher.data.model.scoreAppSearchMatch
import io.github.bonfiglioalessio.openlauncher.data.notification.AppNotificationPreview
import io.github.bonfiglioalessio.openlauncher.data.notification.HubNotificationItem
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationPreviewStore
import io.github.bonfiglioalessio.openlauncher.data.notification.groupNotificationsByApp
import io.github.bonfiglioalessio.openlauncher.data.repository.AppRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.HomeFolderRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.data.repository.HomeShortcutRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.PinShortcutResult
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.data.model.applyCustomAppIcons
import io.github.bonfiglioalessio.openlauncher.data.model.applyCustomAppLabels
import io.github.bonfiglioalessio.openlauncher.util.AppIconOverride
import io.github.bonfiglioalessio.openlauncher.data.model.sanitizeCustomAppLabel
import io.github.bonfiglioalessio.openlauncher.data.widget.HomeWidgetHostManager
import io.github.bonfiglioalessio.openlauncher.data.widget.WidgetProviderItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

sealed interface HomeUiMode {
    data object Home : HomeUiMode
    data class AlphabetScrubbing(val entry: RailEntry) : HomeUiMode
    data class AlphabetBrowse(
        val targetSection: Char? = null,
        val scrollToFoldersSection: Boolean = false,
        val scrollToWorkSection: Boolean = false,
        val scrollToPrivateSection: Boolean = false,
        val scrollToLauncherFooter: Boolean = false,
    ) : HomeUiMode
    data object RecentInstalls : HomeUiMode
    data object Search : HomeUiMode
    data object Timeline : HomeUiMode
    data object NotificationHub : HomeUiMode
    data object Widgets : HomeUiMode
}

@Immutable
sealed interface ResolvedQuickChip {
    val chip: QuickChip

    @Immutable
    data class Action(override val chip: QuickChip.Action) : ResolvedQuickChip

    @Immutable
    data class App(override val chip: QuickChip.App, val app: AppInfo) : ResolvedQuickChip
}

@Immutable
data class SearchSuggestion(
    val app: AppInfo,
    val isLastResult: Boolean,
)

@Immutable
data class ResolvedHomeWidget(
    val stored: StoredHomeWidget,
    val info: AppWidgetProviderInfo,
    val isReconfigurable: Boolean,
)

@Immutable
data class ResolvedOverlayWidget(
    val stored: StoredOverlayWidget,
    val info: AppWidgetProviderInfo,
    val isReconfigurable: Boolean,
)

@HiltViewModel
class HomeViewModel internal constructor(
    private val appRepository: AppRepository,
    private val favoriteDao: FavoriteDao,
    private val searchHistoryDao: SearchHistoryDao,
    private val todoTaskDao: TodoTaskDao,
    private val calendarRepository: CalendarRepository,
    private val prefsRepository: PrefsRepository,
    private val mediaPlaybackMonitor: MediaPlaybackMonitor,
    private val ioDispatcher: CoroutineDispatcher,
    defaultDispatcher: CoroutineDispatcher,
    val widgetHostManager: HomeWidgetHostManager? = null,
    private val folderRepository: HomeFolderRepository? = null,
    private val folderDao: FolderDao? = null,
    private val shortcutRepository: HomeShortcutRepository? = null,
    private val contactsRepository: ContactsRepository? = null,
    private val fileSearchRepository: FileSearchRepository? = null,
    private val nowMs: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    @Inject
    constructor(
        appRepository: AppRepository,
        favoriteDao: FavoriteDao,
        searchHistoryDao: SearchHistoryDao,
        todoTaskDao: TodoTaskDao,
        calendarRepository: CalendarRepository,
        prefsRepository: PrefsRepository,
        mediaPlaybackMonitor: MediaPlaybackMonitor,
        widgetHostManager: HomeWidgetHostManager,
        folderRepository: HomeFolderRepository,
        folderDao: FolderDao,
        shortcutRepository: HomeShortcutRepository,
        contactsRepository: ContactsRepository,
        fileSearchRepository: FileSearchRepository,
    ) : this(
        appRepository = appRepository,
        favoriteDao = favoriteDao,
        searchHistoryDao = searchHistoryDao,
        todoTaskDao = todoTaskDao,
        calendarRepository = calendarRepository,
        prefsRepository = prefsRepository,
        mediaPlaybackMonitor = mediaPlaybackMonitor,
        ioDispatcher = Dispatchers.IO,
        defaultDispatcher = Dispatchers.Default,
        widgetHostManager = widgetHostManager,
        folderRepository = folderRepository,
        folderDao = folderDao,
        shortcutRepository = shortcutRepository,
        contactsRepository = contactsRepository,
        fileSearchRepository = fileSearchRepository,
    )

    private val _uiMode = MutableStateFlow<HomeUiMode>(HomeUiMode.Home)
    val uiMode: StateFlow<HomeUiMode> = _uiMode.asStateFlow()

    val privateSpaceState: StateFlow<PrivateSpaceState> = appRepository.privateSpaceState

    @Volatile
    private var pendingOpenPrivateSpaceOnUnlock: Boolean = false

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    /**
     * App keys hidden by the user (Private Space apps are never included): out of the drawer and
     * search suggestions, and searchable only by their exact full name.
     */
    val hiddenAppKeys: StateFlow<Set<String>> = prefsRepository.hiddenAppKeys
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    /** Names the user gave apps (`appKey -> label`). */
    val customAppLabels: StateFlow<Map<String, String>> = prefsRepository.customAppLabels
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Icons the user picked (`appKey -> AppIconOverride.id`). */
    val customAppIcons: StateFlow<Map<String, String>> = prefsRepository.customAppIcons
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /**
     * Installed apps under the names and icons the user picked. Everything shown on Home (A–Z,
     * favorites, folders, search, quick chips) reads this instead of [AppRepository.appList].
     */
    private val labeledApps: StateFlow<List<AppInfo>> = combine(
        appRepository.appList,
        customAppLabels,
        customAppIcons,
    ) { apps, labels, icons -> applyCustomAppIcons(applyCustomAppLabels(apps, labels), icons) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Synchronous view of [labeledApps], always in step with the repository. */
    private fun currentApps(): List<AppInfo> = applyCustomAppIcons(
        applyCustomAppLabels(appRepository.appList.value, customAppLabels.value),
        customAppIcons.value,
    )

    val favorites: StateFlow<List<FavoriteApp>> = favoriteDao.getAllFavorites()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val resolvedFavorites: StateFlow<List<AppInfo>> = combine(
        favorites,
        labeledApps,
    ) { favs, apps ->
        if (favs.isEmpty() || apps.isEmpty()) return@combine emptyList()
        val appsByKey = apps.associateBy { it.appKey }
        favs.mapNotNull { fav ->
            val favKey = normalizedFavoriteKey(fav)
            appsByKey[favKey]
                ?: if (fav.userHandleString.isBlank() || fav.userHandleString == "0") {
                    apps.firstOrNull { it.packageName == fav.packageName && it.userSerialNumber == 0L }
                } else {
                    null
                }
        }.filterNot { it.isProfilePaused || it.isPrivateSpace }
            .distinctBy { it.appKey }
    }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favoriteKeys: StateFlow<Set<String>> = favorites
        .map { list -> list.map { normalizedFavoriteKey(it) }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val folders: StateFlow<List<HomeFolder>> = (folderDao?.observeAllFolders() ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val allFolderApps: StateFlow<List<FolderApp>> = (folderDao?.observeAllFolderApps() ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val folderAppsByFolderId: StateFlow<Map<Long, List<FolderApp>>> = allFolderApps
        .map { rows -> rows.sortedBy { it.position }.groupBy { it.folderId } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val folderIdsByAppKey: StateFlow<Map<String, Set<Long>>> = allFolderApps
        .map { rows ->
            val map = HashMap<String, MutableSet<Long>>()
            for (row in rows) {
                map.getOrPut(row.appKey) { HashSet() }.add(row.folderId)
            }
            map
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** All pinned shortcuts stored in `home_shortcuts` (Home, folder, and app list). */
    val homeShortcuts: StateFlow<List<HomeShortcut>> = (shortcutRepository?.shortcuts ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val homeShortcutKeys: StateFlow<Set<String>> = homeShortcuts
        .map { rows -> rows.mapTo(HashSet()) { it.shortcutKey } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val folderShortcuts: StateFlow<List<FolderShortcut>> = (folderRepository?.observeAllFolderShortcuts() ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val folderIdsByShortcutKey: StateFlow<Map<String, Set<Long>>> = folderShortcuts
        .map { rows ->
            val map = HashMap<String, MutableSet<Long>>()
            for (row in rows) {
                map.getOrPut(row.shortcutKey) { HashSet() }.add(row.folderId)
            }
            map
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Live label/state of the stored shortcuts; null until read, or when the system cannot be asked. */
    private val liveShortcuts: StateFlow<Map<String, LiveShortcut>?> = combine(
        homeShortcuts,
        shortcutRepository?.changes ?: flowOf(0),
    ) { rows, _ -> shortcutRepository?.liveShortcuts(rows) }
        .flowOn(ioDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val allResolvedShortcuts: StateFlow<List<HomeEntry.Shortcut>> = combine(
        homeShortcuts,
        labeledApps,
        liveShortcuts,
    ) { rows, apps, live ->
        if (rows.isEmpty() || apps.isEmpty()) emptyList()
        else resolveShortcutEntries(rows, apps, live)
    }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Every folder resolved against the installed apps and pinned shortcuts, for both Home and the drawer. */
    val resolvedFolders: StateFlow<List<HomeEntry.Folder>> = combine(
        folders,
        allFolderApps,
        labeledApps,
        folderShortcuts,
        combine(homeShortcuts, liveShortcuts) { rows, live -> rows to live },
    ) { folderList, fApps, apps, fShortcuts, (shortcutRows, live) ->
        if (folderList.isEmpty()) emptyList()
        else buildFolderEntries(folderList, fApps, apps, fShortcuts, shortcutRows, live)
    }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Drawer folders and how they are listed: sorted into A–Z or gathered in a Folders section. */
    private val drawerFoldersConfig = combine(
        folders.map { list ->
            if (list.isEmpty()) emptySet()
            else list.filter { it.isInDrawer }.mapTo(HashSet()) { it.id }
        }.distinctUntilChanged(),
        prefsRepository.homePrefs.map { it.resolvedDrawerFoldersMode }.distinctUntilChanged(),
    ) { drawerIds, mode -> drawerIds to mode }

    private val recentInstallsNowMs = MutableStateFlow(nowMs())

    private val recentInstallsMinTimeMs: Flow<Long> = combine(
        prefsRepository.homePrefs.map { it.recentInstallsClearedAtMs }.distinctUntilChanged(),
        recentInstallsNowMs,
    ) { clearedAtMs, currentNowMs ->
        recentInstallsCutoffMs(nowMs = currentNowMs, clearedAtMs = clearedAtMs)
    }.distinctUntilChanged()

    val appIndex: StateFlow<AppIndex> = combine(
        combine(labeledApps, appRepository.privateSpaceState, hiddenAppKeys) { apps, ps, hidden ->
            Triple(apps, ps, hidden)
        },
        resolvedFolders,
        drawerFoldersConfig,
        allResolvedShortcuts,
        recentInstallsMinTimeMs,
    ) { (apps, privateSpace, hidden), folderEntries, (drawerIds, mode), resolvedShortcuts, minInstallTimeMs ->
        val drawerFolders = if (drawerIds.isEmpty()) emptyList() else folderEntries.filter { it.id in drawerIds }
        val drawerShortcuts = if (resolvedShortcuts.isEmpty()) emptyList() else {
            resolvedShortcuts.filter { it.shortcut.isInDrawer }
        }
        buildAppIndex(
            apps = apps,
            privateSpace = privateSpace,
            hiddenAppKeys = hidden,
            folders = drawerFolders,
            drawerFoldersMode = mode,
            drawerShortcuts = drawerShortcuts,
            recentInstallsMinTimeMs = minInstallTimeMs,
        )
    }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppIndex())

    val homeEntries: StateFlow<List<HomeEntry>> = combine(
        favorites,
        folders,
        allFolderApps,
        labeledApps,
        combine(homeShortcuts, liveShortcuts, folderShortcuts) { rows, live, fShortcuts ->
            Triple(rows, live, fShortcuts)
        },
    ) { favs, folderList, fApps, apps, (shortcutRows, live, fShortcuts) ->
        if (apps.isEmpty() && folderList.isEmpty()) emptyList()
        else buildHomeEntries(favs, folderList, fApps, apps, shortcutRows, live, fShortcuts)
    }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val prefsLoaded: StateFlow<Boolean> = prefsRepository.homePrefs
        .map { true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val homePrefs: StateFlow<HomePrefs> = prefsRepository.homePrefs
        .stateIn(viewModelScope, SharingStarted.Eagerly, HomePrefs())

    private val _widgetRefreshTick = MutableStateFlow(0)

    @Volatile
    private var hasReconciledEmptyWidgetsOnce = false

    val resolvedHomeWidgets: StateFlow<List<ResolvedHomeWidget>> = combine(
        homePrefs.map { it.homeWidgets }.distinctUntilChanged(),
        appRepository.appList,
        _widgetRefreshTick,
    ) { widgets, _, _ ->
        val host = widgetHostManager ?: return@combine emptyList()
        if (widgets.isEmpty()) return@combine emptyList()
        val paused = appRepository.pausedProfileSerials()
        val priv = appRepository.privateProfileSerials()
        widgets.mapNotNull { stored ->
            if (stored.userSerialNumber in paused || stored.userSerialNumber in priv) {
                return@mapNotNull null
            }
            val info = host.getAppWidgetInfo(stored.appWidgetId) ?: return@mapNotNull null
            ResolvedHomeWidget(
                stored = stored,
                info = info,
                isReconfigurable = host.isReconfigurable(info),
            )
        }
    }
        .flowOn(ioDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val resolvedOverlayWidgets: StateFlow<List<ResolvedOverlayWidget>> = combine(
        homePrefs.map { it.overlayWidgets }.distinctUntilChanged(),
        appRepository.appList,
        _widgetRefreshTick,
    ) { widgets, _, _ ->
        val host = widgetHostManager ?: return@combine emptyList()
        if (widgets.isEmpty()) return@combine emptyList()
        val paused = appRepository.pausedProfileSerials()
        val priv = appRepository.privateProfileSerials()
        widgets.mapNotNull { stored ->
            if (stored.userSerialNumber in paused || stored.userSerialNumber in priv) {
                return@mapNotNull null
            }
            val info = host.getAppWidgetInfo(stored.appWidgetId) ?: return@mapNotNull null
            ResolvedOverlayWidget(
                stored = stored,
                info = info,
                isReconfigurable = host.isReconfigurable(info),
            )
        }
    }
        .flowOn(ioDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val resolvedFolderWidgets: StateFlow<Map<Long, ResolvedHomeWidget>> = combine(
        folders.map { list -> list.mapNotNull { f -> f.storedWidget?.let { f.id to it } } }.distinctUntilChanged(),
        appRepository.appList,
        _widgetRefreshTick,
    ) { folderWidgets, _, _ ->
        val host = widgetHostManager ?: return@combine emptyMap()
        if (folderWidgets.isEmpty()) return@combine emptyMap()
        val paused = appRepository.pausedProfileSerials()
        val priv = appRepository.privateProfileSerials()
        val out = LinkedHashMap<Long, ResolvedHomeWidget>(folderWidgets.size)
        for ((folderId, stored) in folderWidgets) {
            if (stored.userSerialNumber in paused || stored.userSerialNumber in priv) continue
            val info = host.getAppWidgetInfo(stored.appWidgetId) ?: continue
            out[folderId] = ResolvedHomeWidget(
                stored = stored,
                info = info,
                isReconfigurable = host.isReconfigurable(info),
            )
        }
        out
    }
        .flowOn(ioDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val allApps: StateFlow<List<AppInfo>> = labeledApps

    val mediaState: StateFlow<MediaPlaybackState?> = mediaPlaybackMonitor.playbackState

    val weatherSnapshot: StateFlow<WeatherSnapshot?> = prefsRepository.weatherSnapshot
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val notificationPreviews: StateFlow<Map<String, AppNotificationPreview>> =
        NotificationPreviewStore.previews

    val todoTasks: StateFlow<List<TodoTask>> = todoTaskDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val calendarEvents: StateFlow<List<CalendarEvent>> = combine(
        calendarRepository.events,
        homePrefs,
    ) { events, prefs ->
        filterCalendarEvents(events, prefs.hiddenCalendarIds)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val deviceCalendars: StateFlow<List<DeviceCalendar>> = calendarRepository.calendars

    val hasCalendarPermission: StateFlow<Boolean> = calendarRepository.hasPermission

    val hubNotifications: StateFlow<List<HubNotificationItem>> = combine(
        NotificationPreviewStore.hubItems,
        homePrefs,
    ) { items, prefs ->
        if (prefs.mutedHubPackages.isEmpty()) items
        else items.filterNot { it.packageName in prefs.mutedHubPackages }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Readable notifications per `appKey`, newest first, for the inline lists under app rows. Muted apps are left out. */
    val inlineNotifications: StateFlow<Map<String, List<HubNotificationItem>>> = hubNotifications
        .map(::groupNotificationsByApp)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val resolvedQuickChips: StateFlow<List<ResolvedQuickChip>> = combine(
        homePrefs,
        labeledApps,
    ) { prefs, apps ->
        val appsByKey = if (apps.isEmpty()) emptyMap() else apps.associateBy { it.appKey }
        prefs.quickChips.mapNotNull { chip ->
            when (chip) {
                is QuickChip.Action -> ResolvedQuickChip.Action(chip)
                is QuickChip.App -> {
                    val app = appsByKey[chip.appKey] ?: return@mapNotNull null
                    if (app.isPrivateSpace || app.isProfilePaused) null
                    else ResolvedQuickChip.App(chip = chip, app = app)
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val searchSuggestions: StateFlow<List<SearchSuggestion>> = combine(
        searchHistoryDao.observeAll(),
        labeledApps,
        hiddenAppKeys,
    ) { history, apps, hidden ->
        if (history.isEmpty() || apps.isEmpty()) return@combine emptyList()
        val appsByKey = apps.associateBy { it.appKey }
        val resolved = history.mapNotNull { entry ->
            val key = "${entry.packageName}|${entry.userHandleString.ifBlank { "0" }}"
            val app = appsByKey[key] ?: return@mapNotNull null
            if (app.isPrivateSpace || app.appKey in hidden) return@mapNotNull null
            entry to app
        }
        if (resolved.isEmpty()) return@combine emptyList()

        val lastEntry = resolved.maxBy { it.first.lastSearchedAt }
        val result = ArrayList<SearchSuggestion>(6)
        result.add(SearchSuggestion(app = lastEntry.second, isLastResult = true))

        resolved
            .asSequence()
            .filter { it.second.appKey != lastEntry.second.appKey }
            .sortedWith(
                compareByDescending<Pair<io.github.bonfiglioalessio.openlauncher.data.model.SearchHistoryEntry, AppInfo>> {
                    it.first.searchCount
                }.thenByDescending { it.first.lastSearchedAt }
            )
            .take(5)
            .forEach { (_, app) ->
                result.add(SearchSuggestion(app = app, isLastResult = false))
            }
        result
    }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredApps: StateFlow<List<AppInfo>> = combine(
        _searchQuery,
        labeledApps,
        hiddenAppKeys,
    ) { query, apps, hidden ->
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@combine emptyList()
        val normalized = normalizeAppLabel(trimmed)
        apps.mapNotNull { app ->
            // A renamed app is still found by its original name.
            val systemNormalized = if (app.hasCustomLabel) normalizeAppLabel(app.systemLabel) else null
            // Hidden apps only surface on an exact full-name match ("chrome", not "chr").
            if (app.appKey in hidden && app.normalizedLabel != normalized && systemNormalized != normalized) {
                return@mapNotNull null
            }
            val score = maxOf(
                scoreAppSearchMatch(
                    appLabel = app.appLabel,
                    normalizedLabel = app.normalizedLabel,
                    rawQuery = trimmed,
                    normalizedQuery = normalized,
                ),
                if (systemNormalized == null) {
                    0
                } else {
                    scoreAppSearchMatch(
                        appLabel = app.systemLabel,
                        normalizedLabel = systemNormalized,
                        rawQuery = trimmed,
                        normalizedQuery = normalized,
                    )
                },
            )
            if (score > 0) score to app else null
        }
            .sortedWith(
                compareByDescending<Pair<Int, AppInfo>> { it.first }
                    .thenBy { it.second.isProfilePaused }
                    .thenBy { it.second }
            )
            .map { it.second }
    }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Shortcuts Search can match. Read only while Search is open (one query per profile), and again
     * when an app changes its shortcuts; hidden apps' shortcuts are left out.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val searchableShortcuts: StateFlow<List<SearchShortcut>> = _uiMode
        .map { it is HomeUiMode.Search }
        .distinctUntilChanged()
        .flatMapLatest { searchOpen ->
            val repo = shortcutRepository
            if (!searchOpen || repo == null) {
                flowOf(emptyList())
            } else {
                combine(repo.changes, labeledApps, hiddenAppKeys) { _, apps, hidden ->
                    repo.searchableShortcuts(apps.filter { it.appKey !in hidden })
                }
            }
        }
        .flowOn(ioDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** App shortcuts matching the query, shown under the app results (using custom labels when set). */
    val filteredShortcuts: StateFlow<List<SearchShortcut>> = combine(
        _searchQuery,
        searchableShortcuts,
        homeShortcuts,
    ) { query, shortcuts, storedRows ->
        val customLabels = if (storedRows.isEmpty()) {
            emptyMap()
        } else {
            storedRows.mapNotNull { row ->
                row.customLabel?.trim()?.takeIf { it.isNotEmpty() }?.let { row.shortcutKey to it }
            }.toMap()
        }
        val labeled = if (customLabels.isEmpty()) {
            shortcuts
        } else {
            shortcuts.map { sc ->
                val key = homeShortcutKey(sc.packageName, sc.app.userSerialNumber.toString(), sc.shortcutId)
                val custom = customLabels[key] ?: return@map sc
                sc.copy(label = custom)
            }
        }
        matchSearchShortcuts(query, labeled)
    }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Contacts Search can match: read once each time Search opens with Settings → Search contacts
     * on, dropped when it closes. Never stored.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val searchableContacts: StateFlow<List<SearchContact>> = combine(
        _uiMode.map { it is HomeUiMode.Search }.distinctUntilChanged(),
        prefsRepository.homePrefs.map { it.searchContacts }.distinctUntilChanged(),
    ) { searchOpen, enabled -> searchOpen && enabled }
        .distinctUntilChanged()
        .flatMapLatest { active ->
            val repo = contactsRepository
            if (!active || repo == null) flowOf(emptyList()) else flow { emit(repo.searchableContacts()) }
        }
        .flowOn(ioDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Contacts matching the query, shown under the app results. */
    val filteredContacts: StateFlow<List<SearchContact>> = combine(
        _searchQuery,
        searchableContacts,
    ) { query, contacts -> matchSearchContacts(query, contacts) }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Opens a contact found in Search; false when no app can show it. */
    fun openSearchContact(contact: SearchContact): Boolean =
        contactsRepository?.open(contact) ?: false

    /**
     * Files Search can match: scanned once each time Search opens with SAF folders configured,
     * dropped when it closes. Never stored on disk.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val searchableFiles: StateFlow<List<SearchFile>> = combine(
        _uiMode.map { it is HomeUiMode.Search }.distinctUntilChanged(),
        prefsRepository.homePrefs.map { it.searchFileFolders }.distinctUntilChanged(),
    ) { searchOpen, folders -> if (searchOpen) folders else emptySet() }
        .distinctUntilChanged()
        .flatMapLatest { folders ->
            val repo = fileSearchRepository
            if (folders.isEmpty() || repo == null) flowOf(emptyList()) else flow { emit(repo.searchableFiles(folders)) }
        }
        .flowOn(ioDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Files matching the query, shown under the app, contact, and shortcut results. */
    val filteredFiles: StateFlow<List<SearchFile>> = combine(
        _searchQuery,
        searchableFiles,
    ) { query, files -> matchSearchFiles(query, files) }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Opens a file found in Search; false when no app can show it. */
    fun openSearchFile(file: SearchFile): Boolean =
        fileSearchRepository?.open(file) ?: false

    init {
        viewModelScope.launch(ioDispatcher) {
            appRepository.refreshAppsIfStale()
        }
        viewModelScope.launch {
            combine(appRepository.privateSpaceState, appIndex) { state, index ->
                state.isPresent && !state.isLocked && index.privateHeaderRowIndex != null
            }
                .distinctUntilChanged()
                .collect { ready ->
                    if (ready && pendingOpenPrivateSpaceOnUnlock) {
                        pendingOpenPrivateSpaceOnUnlock = false
                        _searchQuery.value = ""
                        _uiMode.value = HomeUiMode.AlphabetBrowse(scrollToPrivateSection = true)
                    }
                }
        }
        appRepository.registerCallback()
    }

    override fun onCleared() {
        appRepository.unregisterCallback()
        mediaPlaybackMonitor.stop()
    }

    fun startMediaMonitor() = mediaPlaybackMonitor.start()

    fun stopMediaMonitor() = mediaPlaybackMonitor.stop()

    fun toggleMediaPlayPause() = mediaPlaybackMonitor.togglePlayPause()

    fun pauseMedia() = mediaPlaybackMonitor.pause()

    fun skipMediaNext() = mediaPlaybackMonitor.skipToNext()

    fun skipMediaPrevious() = mediaPlaybackMonitor.skipToPrevious()

    fun openMediaApp(context: Context) = mediaPlaybackMonitor.openMediaApp(context)

    fun startScrubbing(entry: RailEntry) {
        pendingOpenPrivateSpaceOnUnlock = false
        _uiMode.value = HomeUiMode.AlphabetScrubbing(entry)
    }

    fun updateScrubbing(entry: RailEntry) {
        if (_uiMode.value != HomeUiMode.AlphabetScrubbing(entry)) {
            _uiMode.value = HomeUiMode.AlphabetScrubbing(entry)
        }
    }

    fun endScrubbing() {
        val current = _uiMode.value as? HomeUiMode.AlphabetScrubbing ?: return
        _uiMode.value = when (val entry = current.entry) {
            RailEntry.Favorites -> HomeUiMode.Home
            is RailEntry.Letter -> HomeUiMode.AlphabetBrowse(targetSection = entry.char)
            RailEntry.Folders -> HomeUiMode.AlphabetBrowse(scrollToFoldersSection = true)
            RailEntry.Work -> HomeUiMode.AlphabetBrowse(scrollToWorkSection = true)
            RailEntry.Private -> HomeUiMode.AlphabetBrowse(scrollToPrivateSection = true)
            RailEntry.Launcher -> HomeUiMode.AlphabetBrowse(scrollToLauncherFooter = true)
        }
    }

    fun jumpToRailEntry(entry: RailEntry) {
        pendingOpenPrivateSpaceOnUnlock = false
        _uiMode.value = when (entry) {
            RailEntry.Favorites -> HomeUiMode.Home
            is RailEntry.Letter -> HomeUiMode.AlphabetBrowse(targetSection = entry.char)
            RailEntry.Folders -> HomeUiMode.AlphabetBrowse(scrollToFoldersSection = true)
            RailEntry.Work -> HomeUiMode.AlphabetBrowse(scrollToWorkSection = true)
            RailEntry.Private -> HomeUiMode.AlphabetBrowse(scrollToPrivateSection = true)
            RailEntry.Launcher -> HomeUiMode.AlphabetBrowse(scrollToLauncherFooter = true)
        }
    }

    fun setPrivateSpaceLocked(locked: Boolean) {
        if (locked) pendingOpenPrivateSpaceOnUnlock = false
        viewModelScope.launch(ioDispatcher) {
            appRepository.setPrivateSpaceLocked(locked)
        }
    }

    fun openPrivateSpaceFromSearch() {
        val state = appRepository.privateSpaceState.value
        if (!state.isPresent) {
            closeSearch()
            return
        }
        _searchQuery.value = ""
        if (!state.isLocked) {
            pendingOpenPrivateSpaceOnUnlock = false
            _uiMode.value = HomeUiMode.AlphabetBrowse(scrollToPrivateSection = true)
            return
        }
        pendingOpenPrivateSpaceOnUnlock = true
        _uiMode.value = if (state.showsSection) {
            HomeUiMode.AlphabetBrowse(scrollToPrivateSection = true)
        } else {
            HomeUiMode.Home
        }
        viewModelScope.launch(ioDispatcher) {
            if (!appRepository.setPrivateSpaceLocked(false)) {
                pendingOpenPrivateSpaceOnUnlock = false
            }
        }
    }

    fun privateSpaceSettingsIntent(): IntentSender? {
        val intent = appRepository.privateSpaceSettingsIntent()
        if (intent != null) {
            appRepository.markForceRefreshOnNextResume()
        }
        return intent
    }

    fun openRecentInstalls() {
        pendingOpenPrivateSpaceOnUnlock = false
        recentInstallsNowMs.value = nowMs()
        _uiMode.value = HomeUiMode.RecentInstalls
    }

    fun clearRecentInstalls() {
        val currentNow = nowMs()
        val newestShown = appIndex.value.recentInstalls.maxOfOrNull { it.firstInstallTime } ?: 0L
        val clearedAt = maxOf(currentNow, newestShown)
        recentInstallsNowMs.value = currentNow
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setRecentInstallsClearedAtMs(clearedAt)
        }
    }

    fun openAlphabetList() {
        pendingOpenPrivateSpaceOnUnlock = false
        _uiMode.value = HomeUiMode.AlphabetBrowse(
            targetSection = null,
            scrollToLauncherFooter = false,
        )
    }

    fun closeRecentInstalls() {
        _uiMode.value = HomeUiMode.AlphabetBrowse(scrollToLauncherFooter = true)
    }

    fun openSearch() {
        pendingOpenPrivateSpaceOnUnlock = false
        _searchQuery.value = ""
        _uiMode.value = HomeUiMode.Search
    }

    fun openTimeline() {
        pendingOpenPrivateSpaceOnUnlock = false
        _uiMode.value = HomeUiMode.Timeline
    }

    fun openNotificationHub() {
        pendingOpenPrivateSpaceOnUnlock = false
        _uiMode.value = HomeUiMode.NotificationHub
    }

    fun openWidgets() {
        pendingOpenPrivateSpaceOnUnlock = false
        _uiMode.value = HomeUiMode.Widgets
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun closeSearch() {
        _searchQuery.value = ""
        _uiMode.value = HomeUiMode.Home
    }

    fun returnHome() {
        pendingOpenPrivateSpaceOnUnlock = false
        _searchQuery.value = ""
        _uiMode.value = HomeUiMode.Home
    }

    fun toggleFavorite(app: AppInfo) {
        // Private Space apps are never persisted to disk.
        if (app.isPrivateSpace) return
        val repo = folderRepository
        if (repo != null) {
            viewModelScope.launch(ioDispatcher) {
                repo.toggleTopLevelFavorite(app)
            }
            return
        }
        viewModelScope.launch(ioDispatcher) {
            val current = favoriteDao.getAllFavoritesOnce()
            val targetKey = app.appKey
            val exists = current.any { normalizedFavoriteKey(it) == targetKey }
            val updated = if (exists) {
                current
                    .filterNot { normalizedFavoriteKey(it) == targetKey }
                    .mapIndexed { index, fav -> fav.copy(position = index) }
            } else {
                val newEntry = FavoriteApp(
                    position = current.size,
                    packageName = app.packageName,
                    activityClassName = app.activityClassName,
                    displayName = app.appLabel,
                    userHandleString = app.userSerialNumber.toString(),
                )
                current + newEntry
            }
            favoriteDao.replaceAll(updated)
        }
    }

    /** Adds [shortcut] of [app] to Home, or removes it when it is already there. */
    fun toggleShortcutOnHome(app: AppInfo, shortcut: ShortcutInfo) {
        // Private Space shortcuts are never persisted to disk.
        if (app.isPrivateSpace) return
        val repo = shortcutRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.toggleOnHome(app, shortcut)
        }
    }

    fun removeHomeShortcut(shortcut: HomeShortcut) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.setShortcutPlacement(shortcut, onHome = false, inDrawer = shortcut.isInDrawer)
        }
    }

    fun setShortcutOnHome(shortcut: HomeShortcut, onHome: Boolean) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.setShortcutPlacement(shortcut, onHome = onHome, inDrawer = shortcut.isInDrawer)
        }
    }

    fun setShortcutInDrawer(shortcut: HomeShortcut, inDrawer: Boolean) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.setShortcutPlacement(shortcut, onHome = shortcut.isOnHome, inDrawer = inDrawer)
        }
    }

    fun deleteShortcutCompletely(shortcut: HomeShortcut) {
        val repo = shortcutRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.remove(shortcut)
        }
    }

    fun renameShortcut(shortcut: HomeShortcut, label: String) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.renameShortcut(shortcut, label)
        }
    }

    fun setShortcutCustomIcon(shortcut: HomeShortcut, customIcon: String?) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.setShortcutCustomIcon(shortcut, customIcon)
        }
    }

    fun toggleShortcutInFolder(shortcut: HomeShortcut, folderId: Long) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.toggleShortcutInFolder(shortcut, folderId)
        }
    }

    fun createFolderWithShortcut(
        name: String,
        shortcut: HomeShortcut,
        fallbackName: String,
        placement: FolderPlacement = FolderPlacement.HOME,
    ) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.createFolderWithShortcut(name, shortcut, fallbackName, placement)
        }
    }

    fun setFolderShortcuts(folderId: Long, shortcuts: List<FolderShortcut>) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.setFolderShortcuts(folderId, shortcuts)
        }
    }

    /** Starts a Home shortcut; false when the system refused (e.g. not the default launcher). */
    fun launchHomeShortcut(entry: HomeEntry.Shortcut): Boolean {
        val repo = shortcutRepository ?: return false
        if (!entry.isEnabled) return false
        val launched = repo.launch(entry.shortcut, entry.app.userHandle)
        if (launched) returnHome()
        return launched
    }

    /** Starts a shortcut found in Search; false when the system refused (e.g. not the default launcher). */
    fun launchSearchShortcut(shortcut: SearchShortcut): Boolean {
        val repo = shortcutRepository ?: return false
        val launched = repo.launch(shortcut)
        if (launched) returnHome()
        return launched
    }

    suspend fun acceptPinRequest(request: LauncherApps.PinItemRequest): PinShortcutResult =
        shortcutRepository?.acceptPinRequest(request) ?: PinShortcutResult.FAILED

    fun createFolder(
        name: String,
        initialApps: List<AppInfo>,
        fallbackName: String,
        placement: FolderPlacement = FolderPlacement.HOME,
        customIcon: String? = null,
    ) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.createFolder(name, initialApps, fallbackName, placement, customIcon)
        }
    }

    fun moveAppToFolder(app: AppInfo, folderId: Long) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.moveAppToFolder(app, folderId)
        }
    }

    fun toggleAppInFolder(app: AppInfo, folderId: Long) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.toggleAppInFolder(app, folderId)
        }
    }

    fun removeAppFromFolder(folderId: Long, app: AppInfo) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.removeAppFromFolder(folderId, app.packageName, app.userSerialNumber)
        }
    }

    fun updateFolder(
        folderId: Long,
        name: String,
        apps: List<FolderApp>,
        fallbackName: String,
        placement: FolderPlacement? = null,
        customIcon: String? = null,
    ) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.updateFolder(
                folderId = folderId,
                name = name,
                apps = apps,
                fallbackName = fallbackName,
                privateKeys = currentPrivateAppKeys(),
                placement = placement,
                customIcon = customIcon,
            )
        }
    }

    fun deleteFolder(folderId: Long) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            val removedWidgetId = repo.deleteFolder(folderId)
            if (removedWidgetId != null) {
                widgetHostManager?.deleteAppWidgetId(removedWidgetId)
            }
        }
    }

    fun ungroupFolder(folderId: Long) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            val removedWidgetId = repo.ungroupFolder(folderId, privateKeys = currentPrivateAppKeys())
            if (removedWidgetId != null) {
                widgetHostManager?.deleteAppWidgetId(removedWidgetId)
            }
        }
    }

    fun saveHomeLayout(draft: HomeEditDraft, folderFallbackName: String) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            val removedWidgetIds = repo.saveHomeLayout(draft, folderFallbackName, privateKeys = currentPrivateAppKeys())
            removedWidgetIds.forEach { widgetHostManager?.deleteAppWidgetId(it) }
        }
    }

    fun removeFolderWidget(folderId: Long) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            val removedWidgetId = repo.clearFolderWidget(folderId)
            if (removedWidgetId != null) {
                widgetHostManager?.deleteAppWidgetId(removedWidgetId)
            }
        }
    }

    fun setFolderWidgetHeight(folderId: Long, height: WidgetCarouselHeight) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.setFolderWidgetHeight(folderId, height)
        }
    }

    private fun currentPrivateAppKeys(): Set<String> =
        appRepository.appList.value
            .asSequence()
            .filter { it.isPrivateSpace }
            .mapTo(HashSet()) { it.appKey }

    /** Sets the icon shown for [app]; null restores the icon pack default. */
    fun setCustomAppIcon(app: AppInfo, override: AppIconOverride?) {
        // Private Space apps are never persisted to disk.
        if (app.isPrivateSpace) return
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setCustomAppIcon(app.appKey, override?.id)
        }
    }

    /** Renames [app]; a blank name, or the system one, restores the original label. */
    fun setCustomAppLabel(app: AppInfo, label: String) {
        // Private Space apps are never persisted to disk.
        if (app.isPrivateSpace) return
        val clean = sanitizeCustomAppLabel(label)
        val stored = clean.takeIf { it.isNotEmpty() && it != app.systemLabel }
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setCustomAppLabel(app.appKey, stored)
        }
    }

    fun setAppHidden(app: AppInfo, hidden: Boolean) {
        // Private Space apps are never persisted to disk (and have their own lockable section).
        if (app.isPrivateSpace) return
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setAppHidden(app.appKey, hidden)
        }
    }

    fun setAppMindfulDelay(app: AppInfo, enabled: Boolean) {
        // Private Space apps are never persisted to disk.
        if (app.isPrivateSpace) return
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setAppMindfulDelay(app.appKey, enabled)
        }
    }

    fun reorderFavorites(reordered: List<FavoriteApp>) {
        viewModelScope.launch(ioDispatcher) {
            favoriteDao.replaceAll(reordered.mapIndexed { index, fav -> fav.copy(position = index) })
        }
    }

    fun recordSearchLaunch(app: AppInfo) {
        // Private Space apps are never persisted to disk.
        if (app.isPrivateSpace) return
        viewModelScope.launch(ioDispatcher) {
            searchHistoryDao.recordLaunch(
                appKey = app.appKey,
                packageName = app.packageName,
                activityClassName = app.activityClassName,
                userHandleString = app.userSerialNumber.toString(),
                timestamp = System.currentTimeMillis(),
            )
        }
    }

    fun resolveApp(favorite: FavoriteApp): AppInfo? {
        val apps = currentApps()
        val favKey = normalizedFavoriteKey(favorite)
        return apps.firstOrNull { it.appKey == favKey }
            ?: if (favorite.userHandleString.isBlank() || favorite.userHandleString == "0") {
                apps.firstOrNull { it.packageName == favorite.packageName && it.userSerialNumber == 0L }
            } else {
                null
            }
    }

    fun resolveAppByKey(appKey: String): AppInfo? {
        if (appKey.isBlank()) return null
        val apps = currentApps()
        apps.firstOrNull { it.appKey == appKey }?.let { return it }
        val parts = appKey.split('|', limit = 2)
        val pkg = parts.firstOrNull().orEmpty()
        val serialStr = parts.getOrNull(1).orEmpty()
        if (pkg.isNotBlank() && (serialStr.isBlank() || serialStr == "0")) {
            return apps.firstOrNull { it.packageName == pkg && it.userSerialNumber == 0L }
        }
        return null
    }

    fun refreshAppsIfEmpty() {
        if (appRepository.appList.value.isEmpty()) {
            viewModelScope.launch(ioDispatcher) {
                appRepository.refreshApps()
            }
        }
    }

    fun notifyAppInfoOpened(app: AppInfo) {
        appRepository.markPendingPackageCheck(app.packageName, app.userSerialNumber)
    }

    fun notifyUninstallRequested(app: AppInfo) {
        appRepository.markPendingUninstall(app.packageName, app.userSerialNumber)
    }

    fun refreshAppsOnResume(minIntervalMs: Long = 15_000L) {
        appRepository.reconcilePendingUninstalls()
        viewModelScope.launch(ioDispatcher) {
            appRepository.refreshAppsIfStale(minIntervalMs)
        }
    }

    fun addTodoTask(
        rawInput: String,
        scheduledAt: Long? = null,
        allDay: Boolean = false,
    ) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return
        val task = TodoTask(
            text = trimmed,
            scheduledAt = scheduledAt,
            allDay = scheduledAt != null && allDay,
        )
        viewModelScope.launch(ioDispatcher) {
            todoTaskDao.insert(task)
        }
    }

    fun updateTodoTask(task: TodoTask) {
        if (task.text.isBlank()) return
        viewModelScope.launch(ioDispatcher) {
            todoTaskDao.update(task.copy(text = task.text.trim()))
        }
    }

    fun toggleTodoTask(task: TodoTask) {
        viewModelScope.launch(ioDispatcher) {
            todoTaskDao.setDone(task.id, !task.isDone)
        }
    }

    fun deleteTodoTask(id: Long) {
        viewModelScope.launch(ioDispatcher) {
            todoTaskDao.deleteById(id)
        }
    }

    fun clearDoneTodoTasks() {
        viewModelScope.launch(ioDispatcher) {
            todoTaskDao.deleteAllDone()
        }
    }

    fun refreshCalendar() {
        viewModelScope.launch(ioDispatcher) {
            calendarRepository.refresh()
        }
    }

    fun startCalendarObserver() {
        calendarRepository.startObserving()
    }

    fun stopCalendarObserver() {
        calendarRepository.stopObserving()
    }

    fun ensureCalendarWindow(startMillis: Long, endMillis: Long) {
        viewModelScope.launch(ioDispatcher) {
            calendarRepository.ensureWindowCovers(startMillis, endMillis)
        }
    }

    fun setCalendarHidden(calendarId: Long, hidden: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setCalendarHidden(calendarId, hidden)
        }
    }

    fun setHiddenCalendarIds(ids: Set<Long>) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setHiddenCalendarIds(ids)
        }
    }

    fun dismissHubNotification(key: String) {
        NotificationPreviewStore.dismissNotification(key)
    }

    fun dismissAllHubNotifications() {
        NotificationPreviewStore.dismissAll(hubNotifications.value.map { it.key })
    }

    /** Dismisses every readable notification of one app (`package|userSerial`), not only the ones shown. */
    fun dismissAppNotifications(appKey: String) {
        val keys = inlineNotifications.value[appKey]?.map { it.key }.orEmpty()
        NotificationPreviewStore.dismissAll(keys)
    }

    fun setHubPackageMuted(packageName: String, muted: Boolean) {
        if (packageName.isBlank()) return
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setHubPackageMuted(packageName, muted)
        }
    }

    fun saveQuickChips(chips: List<QuickChip>) {
        // Private Space apps must never be persisted to quick chips.
        val privateKeys = appRepository.appList.value
            .asSequence()
            .filter { it.isPrivateSpace }
            .map { it.appKey }
            .toSet()
        val sanitized = chips.filterNot { it is QuickChip.App && it.appKey in privateKeys }
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setQuickChips(sanitized)
        }
    }

    fun saveQuickChipsStyle(
        placement: QuickChipsPlacement,
        shape: QuickChipsShape,
        alignment: QuickChipsAlignment,
        displayMode: QuickChipsDisplayMode = QuickChipsDisplayMode.DEFAULT,
    ) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setQuickChipsStyle(placement, shape, alignment, displayMode)
        }
    }

    fun setShowQuickButton(show: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setShowQuickButton(show)
        }
    }

    fun setQuickButtonTapAction(action: QuickButtonAction) {
        if (isPrivateSpaceQuickButtonAction(action)) return
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setQuickButtonTapAction(action)
        }
    }

    fun setQuickButtonSwipeUpAction(action: QuickButtonAction) {
        if (isPrivateSpaceQuickButtonAction(action)) return
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setQuickButtonSwipeUpAction(action)
        }
    }

    fun setQuickButtonLongPressAction(action: QuickButtonAction) {
        if (isPrivateSpaceQuickButtonAction(action)) return
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setQuickButtonLongPressAction(action)
        }
    }

    fun setWebSearchEngine(engineId: String) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setWebSearchEngine(engineId)
        }
    }

    fun setAssistantSearchEngine(engineId: String) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setAssistantSearchEngine(engineId)
        }
    }

    fun setWeatherTempUnit(unit: WeatherTempUnit) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setWeatherTempUnit(unit)
        }
    }

    fun setWeatherAppKey(appKey: String?) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setWeatherAppKey(appKey)
        }
    }

    fun setHeaderSystemMetrics(metrics: List<SystemInfoMetric>) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setHeaderSystemMetrics(metrics)
        }
    }

    fun setHeaderActiveSystemMetric(metric: SystemInfoMetric) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setHeaderActiveSystemMetric(metric)
        }
    }

    fun setAssistantProvider(engineId: String) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setAssistantSearchEngine(engineId)
            prefsRepository.setAssistantAppKey(null)
        }
    }

    fun setAssistantAppKey(appKey: String?) {
        if (appKey != null && appRepository.appList.value.any { it.isPrivateSpace && it.appKey == appKey }) {
            return
        }
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setAssistantAppKey(appKey)
        }
    }

    private fun isPrivateSpaceQuickButtonAction(action: QuickButtonAction): Boolean =
        action is QuickButtonAction.LaunchApp &&
            appRepository.appList.value.any { it.isPrivateSpace && it.appKey == action.appKey }

    fun reconcileHomeWidgets() {
        val host = widgetHostManager ?: return
        if (host.pendingOp != null || host.hasPersistingOps()) return
        viewModelScope.launch(ioDispatcher) {
            if (host.pendingOp != null || host.hasPersistingOps()) return@launch
            val prefs = prefsRepository.homePrefs.first()
            val current = prefs.homeWidgets
            val currentOverlay = prefs.overlayWidgets
            val allFolders = folderDao?.getAllFoldersOnce().orEmpty()
            if (host.pendingOp != null || host.hasPersistingOps()) return@launch
            val folderWidgetPairs = allFolders.mapNotNull { folder ->
                folder.storedWidget?.let { folder.id to it }
            }
            if (current.isEmpty() && currentOverlay.isEmpty() && folderWidgetPairs.isEmpty()) {
                if (!hasReconciledEmptyWidgetsOnce) {
                    host.deleteOrphanedHostIds(emptySet())
                    hasReconciledEmptyWidgetsOnce = true
                }
                return@launch
            }
            hasReconciledEmptyWidgetsOnce = false
            val paused = appRepository.pausedProfileSerials()
            val priv = appRepository.privateProfileSerials()
            val result = reconcileStoredWidgets(
                stored = current,
                pausedProfileSerials = paused,
                privateProfileSerials = priv,
                isBound = { id -> host.getAppWidgetInfo(id) != null },
            )
            if (result.keptStored != current) {
                prefsRepository.setHomeWidgets(result.keptStored)
            }
            result.prunedIds.forEach { host.deleteAppWidgetId(it) }

            val overlayResult = reconcileStoredWidgets(
                stored = currentOverlay.map { it.toStoredHomeWidget() },
                pausedProfileSerials = paused,
                privateProfileSerials = priv,
                isBound = { id -> host.getAppWidgetInfo(id) != null },
            )
            val keptOverlayIds = overlayResult.keptStored.mapTo(HashSet()) { it.appWidgetId }
            val keptOverlay = currentOverlay.filter { it.appWidgetId in keptOverlayIds }
            if (keptOverlay != currentOverlay) {
                prefsRepository.setOverlayWidgets(keptOverlay)
            }
            overlayResult.prunedIds.forEach { host.deleteAppWidgetId(it) }

            val folderResult = reconcileStoredWidgets(
                stored = folderWidgetPairs.map { it.second },
                pausedProfileSerials = paused,
                privateProfileSerials = priv,
                isBound = { id -> host.getAppWidgetInfo(id) != null },
            )
            val prunedSet = folderResult.prunedIds.toSet()
            if (prunedSet.isNotEmpty()) {
                for ((folderId, stored) in folderWidgetPairs) {
                    if (stored.appWidgetId in prunedSet) {
                        folderRepository?.clearFolderWidget(folderId)
                            ?: folderDao?.updateFolderWidget(folderId, null, null, null, null)
                    }
                }
                folderResult.prunedIds.forEach { host.deleteAppWidgetId(it) }
            }

            val allKeptIds = HashSet<Int>(result.keptStored.size + keptOverlay.size + folderResult.keptStored.size)
            result.keptStored.forEach { allKeptIds.add(it.appWidgetId) }
            keptOverlay.forEach { allKeptIds.add(it.appWidgetId) }
            folderResult.keptStored.forEach { allKeptIds.add(it.appWidgetId) }
            host.deleteOrphanedHostIds(allKeptIds)
            _widgetRefreshTick.value += 1
        }
    }

    fun reorderHomeWidgets(reordered: List<StoredHomeWidget>) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setHomeWidgets(reordered)
        }
    }

    fun removeHomeWidget(appWidgetId: Int) {
        widgetHostManager?.deleteAppWidgetId(appWidgetId)
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.removeHomeWidget(appWidgetId)
        }
    }

    fun reorderOverlayWidgets(reordered: List<StoredOverlayWidget>) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setOverlayWidgets(reordered)
        }
    }

    fun removeOverlayWidget(appWidgetId: Int) {
        widgetHostManager?.deleteAppWidgetId(appWidgetId)
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.removeOverlayWidget(appWidgetId)
        }
    }

    fun setOverlayWidgetHeight(appWidgetId: Int, height: WidgetOverlayHeight) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setOverlayWidgetHeight(appWidgetId, height)
        }
    }

    fun setWidgetCarouselHeight(heightId: String) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setWidgetCarouselHeight(heightId)
        }
    }

    fun setWidgetMonochromeTheme(enabled: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setWidgetMonochromeTheme(enabled)
        }
    }

    fun setWidgetCornerRadiusDp(radiusDp: Int) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setWidgetCornerRadiusDp(radiusDp)
        }
    }

    suspend fun loadWidgetProviders(): List<WidgetProviderItem> = withContext(ioDispatcher) {
        val host = widgetHostManager ?: return@withContext emptyList()
        host.loadInstalledProviders(
            privateProfileSerials = appRepository.privateProfileSerials(),
            pausedProfileSerials = appRepository.pausedProfileSerials(),
        )
    }

    suspend fun loadPrivateProfileSerials(): Set<Long> = withContext(ioDispatcher) {
        appRepository.privateProfileSerials()
    }

    private fun normalizedFavoriteKey(favorite: FavoriteApp): String =
        "${favorite.packageName}|${favorite.userHandleString.ifBlank { "0" }}"
}

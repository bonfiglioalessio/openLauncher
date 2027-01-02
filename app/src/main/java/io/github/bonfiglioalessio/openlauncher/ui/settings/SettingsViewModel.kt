package io.github.bonfiglioalessio.openlauncher.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.bonfiglioalessio.openlauncher.data.backup.LauncherBackupRepository
import io.github.bonfiglioalessio.openlauncher.data.calendar.CalendarRepository
import io.github.bonfiglioalessio.openlauncher.data.calendar.DeviceCalendar
import io.github.bonfiglioalessio.openlauncher.data.db.FavoriteDao
import io.github.bonfiglioalessio.openlauncher.data.db.FolderDao
import io.github.bonfiglioalessio.openlauncher.data.files.FileSearchRepository
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChip
import io.github.bonfiglioalessio.openlauncher.data.model.SearchFolderInfo
import io.github.bonfiglioalessio.openlauncher.data.model.StoredHomeWidget
import io.github.bonfiglioalessio.openlauncher.data.model.applyCustomAppIcons
import io.github.bonfiglioalessio.openlauncher.data.model.applyCustomAppLabels
import io.github.bonfiglioalessio.openlauncher.data.model.sanitizeMindfulDelayAppKeys
import io.github.bonfiglioalessio.openlauncher.data.repository.AppRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.HomeFolderRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherSnapshot
import io.github.bonfiglioalessio.openlauncher.data.widget.HomeWidgetHostManager
import io.github.bonfiglioalessio.openlauncher.data.widget.WidgetProviderItem
import io.github.bonfiglioalessio.openlauncher.ui.home.HomeEditDraft
import io.github.bonfiglioalessio.openlauncher.util.AppIconCache
import io.github.bonfiglioalessio.openlauncher.util.ThemeMode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach

@HiltViewModel
class SettingsViewModel internal constructor(
    val prefsRepository: PrefsRepository,
    favoriteDao: FavoriteDao,
    folderDao: FolderDao,
    private val homeFolderRepository: HomeFolderRepository,
    private val appRepository: AppRepository,
    val widgetHostManager: HomeWidgetHostManager,
    val backupRepository: LauncherBackupRepository,
    private val calendarRepository: CalendarRepository,
    private val ioDispatcher: CoroutineDispatcher,
    private val fileSearchRepository: FileSearchRepository? = null,
) : ViewModel() {

    @Inject
    constructor(
        prefsRepository: PrefsRepository,
        favoriteDao: FavoriteDao,
        folderDao: FolderDao,
        homeFolderRepository: HomeFolderRepository,
        appRepository: AppRepository,
        widgetHostManager: HomeWidgetHostManager,
        backupRepository: LauncherBackupRepository,
        calendarRepository: CalendarRepository,
        fileSearchRepository: FileSearchRepository,
    ) : this(
        prefsRepository = prefsRepository,
        favoriteDao = favoriteDao,
        folderDao = folderDao,
        homeFolderRepository = homeFolderRepository,
        appRepository = appRepository,
        widgetHostManager = widgetHostManager,
        backupRepository = backupRepository,
        calendarRepository = calendarRepository,
        ioDispatcher = Dispatchers.IO,
        fileSearchRepository = fileSearchRepository,
    )

    private val prefsLoaded = MutableStateFlow(false)

    val homePrefs: StateFlow<HomePrefs> = prefsRepository.homePrefs
        .onEach { prefsLoaded.value = true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, HomePrefs())

    val weatherSnapshot: StateFlow<WeatherSnapshot?> = prefsRepository.weatherSnapshot
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val calendars: StateFlow<List<DeviceCalendar>> = calendarRepository.calendars

    val themeMode: StateFlow<ThemeMode> = prefsRepository.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)

    val favorites: StateFlow<List<FavoriteApp>> = favoriteDao.getAllFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val folders: StateFlow<List<HomeFolder>> = folderDao.observeAllFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val folderAppsByFolderId: StateFlow<Map<Long, List<FolderApp>>> = folderDao.observeAllFolderApps()
        .map { rows -> rows.groupBy { it.folderId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val homeShortcuts: StateFlow<List<HomeShortcut>> = homeFolderRepository.observeHomeShortcuts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val folderShortcuts: StateFlow<List<FolderShortcut>> = homeFolderRepository.observeAllFolderShortcuts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val appList: StateFlow<List<AppInfo>> = combine(
        appRepository.appList,
        prefsRepository.customAppLabels,
        prefsRepository.customAppIcons,
    ) { raw, labels, icons ->
        applyCustomAppIcons(applyCustomAppLabels(raw, labels), icons)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val hiddenApps: StateFlow<List<AppInfo>> = combine(
        appList,
        prefsRepository.hiddenAppKeys,
    ) { apps, hiddenKeys ->
        if (hiddenKeys.isEmpty()) {
            emptyList()
        } else {
            apps.filter { !it.isPrivateSpace && it.appKey in hiddenKeys }.sorted()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Installed apps shown under a name or an icon the user picked. */
    val customizedApps: StateFlow<List<AppInfo>> = appList
        .map { apps ->
            apps.filter { !it.isPrivateSpace && (it.hasCustomLabel || it.iconOverrideId != null) }.sorted()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Returns once the saved settings and the installed apps can be shown. An editor opened
     * earlier would start from the defaults, and saving it would overwrite the user's setup.
     */
    suspend fun awaitLoaded() {
        prefsLoaded.first { it }
        appList.first { it.isNotEmpty() || appRepository.appList.value.isEmpty() }
    }

    /** Gives [app] back its own name and the icon of the current pack. */
    fun resetAppCustomization(app: AppInfo) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setCustomAppLabel(app.appKey, null)
            prefsRepository.setCustomAppIcon(app.appKey, null)
        }
    }

    fun saveHomeLayout(draft: HomeEditDraft, folderFallbackName: String) {
        val privateKeys = appList.value
            .asSequence()
            .filter { it.isPrivateSpace }
            .mapTo(HashSet()) { it.appKey }
        viewModelScope.launch(ioDispatcher) {
            val removedWidgetIds = homeFolderRepository.saveHomeLayout(
                draft = draft,
                folderFallbackName = folderFallbackName,
                privateKeys = privateKeys,
            )
            removedWidgetIds.forEach { widgetHostManager.deleteAppWidgetId(it) }
        }
    }

    fun saveQuickChips(chips: List<QuickChip>) {
        // Private Space apps must never be persisted to quick chips.
        val privateKeys = appList.value
            .asSequence()
            .filter { it.isPrivateSpace }
            .mapTo(HashSet()) { it.appKey }
        val sanitized = chips.filterNot { it is QuickChip.App && it.appKey in privateKeys }
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setQuickChips(sanitized)
        }
    }

    fun saveMindfulDelayApps(selectedApps: List<AppInfo>) {
        // Private Space apps must never be persisted to mindful delay settings.
        val privateKeys = appList.value
            .asSequence()
            .filter { it.isPrivateSpace }
            .mapTo(HashSet()) { it.appKey }
        val sanitized = sanitizeMindfulDelayAppKeys(
            keys = selectedApps.filterNot { it.isPrivateSpace }.mapTo(LinkedHashSet()) { it.appKey },
            privateAppKeys = privateKeys,
        )
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setMindfulDelayAppKeys(sanitized)
        }
    }

    suspend fun loadWidgetProvidersWithPrivateSerials(): Pair<Set<Long>, List<WidgetProviderItem>> =
        withContext(ioDispatcher) {
            val priv = appRepository.privateProfileSerials()
            val paused = appRepository.pausedProfileSerials()
            priv to widgetHostManager.loadInstalledProviders(
                privateProfileSerials = priv,
                pausedProfileSerials = paused,
            )
        }

    fun reorderHomeWidgets(reordered: List<StoredHomeWidget>) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setHomeWidgets(reordered)
        }
    }

    fun removeHomeWidget(appWidgetId: Int) {
        widgetHostManager.deleteAppWidgetId(appWidgetId)
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.removeHomeWidget(appWidgetId)
        }
    }

    fun markForceRefreshOnNextResume() {
        appRepository.markForceRefreshOnNextResume()
    }

    suspend fun refreshAppsAndClearIconCache(): Int = withContext(ioDispatcher) {
        AppIconCache.clear()
        appRepository.refreshApps()
        appRepository.appList.value.size
    }

    /** Persists a preference on [viewModelScope] so closing a sheet never cancels the write. */
    fun savePref(write: suspend PrefsRepository.() -> Unit) {
        viewModelScope.launch { prefsRepository.write() }
    }

    fun refreshCalendars() {
        viewModelScope.launch(ioDispatcher) {
            calendarRepository.refresh()
        }
    }

    private val searchFileFoldersRefreshTick = MutableStateFlow(0)

    fun refreshSearchFileFolders() {
        searchFileFoldersRefreshTick.value++
    }

    val searchFileFolders: StateFlow<List<SearchFolderInfo>> = combine(
        prefsRepository.homePrefs
            .map { it.searchFileFolders }
            .distinctUntilChanged(),
        searchFileFoldersRefreshTick,
    ) { uris, _ -> uris }
        .map { uris -> fileSearchRepository?.describeFolders(uris).orEmpty() }
        .flowOn(ioDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Persists SAF read permission for [treeUri] and saves it; returns false if access failed. */
    fun addSearchFileFolder(treeUri: Uri): Boolean {
        val repo = fileSearchRepository ?: return false
        if (!repo.persistFolderAccess(treeUri)) return false
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.addSearchFileFolder(treeUri.toString())
        }
        return true
    }

    fun removeSearchFileFolder(uriString: String) {
        viewModelScope.launch(ioDispatcher) {
            fileSearchRepository?.releaseFolderAccess(uriString)
            prefsRepository.removeSearchFileFolder(uriString)
        }
    }
}

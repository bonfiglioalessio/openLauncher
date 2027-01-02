package io.github.bonfiglioalessio.openlauncher.ui.settings

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.bonfiglioalessio.openlauncher.MainActivity
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.backup.BackupReadResult
import io.github.bonfiglioalessio.openlauncher.data.backup.LauncherBackup
import io.github.bonfiglioalessio.openlauncher.data.calendar.DeviceCalendar
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChip
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipAction
import io.github.bonfiglioalessio.openlauncher.data.model.SearchFolderInfo
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherSnapshot
import io.github.bonfiglioalessio.openlauncher.service.MediaNotificationListener
import io.github.bonfiglioalessio.openlauncher.service.ScreenLockAccessibilityService
import io.github.bonfiglioalessio.openlauncher.util.AppFontPreset
import io.github.bonfiglioalessio.openlauncher.util.AppLocale
import io.github.bonfiglioalessio.openlauncher.util.AssistantSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.BUILTIN_OUTLINE_ICON_PACK
import io.github.bonfiglioalessio.openlauncher.util.BottomBarMode
import io.github.bonfiglioalessio.openlauncher.util.ClockFontPreset
import io.github.bonfiglioalessio.openlauncher.util.ClockFontSpec
import io.github.bonfiglioalessio.openlauncher.util.ClockFontWeight
import io.github.bonfiglioalessio.openlauncher.util.ClockFormat
import io.github.bonfiglioalessio.openlauncher.util.ClockStyle
import io.github.bonfiglioalessio.openlauncher.util.IconPackInfo
import io.github.bonfiglioalessio.openlauncher.util.IconPackManager
import io.github.bonfiglioalessio.openlauncher.util.ThemeMode
import io.github.bonfiglioalessio.openlauncher.util.WebSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.customAppFontVersion
import io.github.bonfiglioalessio.openlauncher.util.importCustomAppFont
import io.github.bonfiglioalessio.openlauncher.util.importCustomFont
import io.github.bonfiglioalessio.openlauncher.util.openAppInfo
import io.github.bonfiglioalessio.openlauncher.util.openDefaultLauncherSettings
import io.github.bonfiglioalessio.openlauncher.util.resolveClockFontSpec
import io.github.bonfiglioalessio.openlauncher.util.showToast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import androidx.compose.runtime.rememberUpdatedState

private val FONT_MIME_TYPES = arrayOf("font/*", "application/octet-stream", "*/*")

// Some file managers label .json files as plain text or binary.
private val BACKUP_MIME_TYPES = arrayOf("application/json", "text/plain", "application/octet-stream")

private fun Context.isGranted(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

/** True once the system no longer shows its dialog for [permission], so only its settings page can grant it. */
private fun Context.cannotAskAgain(permission: String): Boolean {
    val activity = this as? Activity ?: return false
    return !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
}

/** The permissions and system grants whose state Settings shows. [refresh] re-reads them on resume. */
@Stable
internal class SettingsPermissions(context: Context) {
    var notificationAccess by mutableStateOf(MediaNotificationListener.isEnabled(context))
        private set
    var calendar by mutableStateOf(context.isGranted(Manifest.permission.READ_CALENDAR))
    var contacts by mutableStateOf(context.isGranted(Manifest.permission.READ_CONTACTS))
    var accessibility by mutableStateOf(ScreenLockAccessibilityService.isEnabled(context))
        private set

    /**
     * Set while the user is on the app's system page to grant contacts, so that contact search
     * turns on when they come back with the permission.
     */
    var enableContactsOnReturn = false

    fun refresh(context: Context) {
        notificationAccess = MediaNotificationListener.isEnabled(context)
        calendar = context.isGranted(Manifest.permission.READ_CALENDAR)
        accessibility = ScreenLockAccessibilityService.isEnabled(context)
        contacts = context.isGranted(Manifest.permission.READ_CONTACTS)
    }
}

/** The system pickers and permission dialogs Settings opens. */
internal class SettingsLaunchers(
    val contactsPermission: ActivityResultLauncher<String>,
    val calendarPermission: ActivityResultLauncher<String>,
    val searchFolder: ActivityResultLauncher<Uri?>,
    val clockFont: ActivityResultLauncher<Array<String>>,
    val appFont: ActivityResultLauncher<Array<String>>,
    val exportBackup: ActivityResultLauncher<String>,
    val importBackup: ActivityResultLauncher<Array<String>>,
)

/**
 * Everything a Settings row or sheet needs: what to show, the sheet that is open, and the
 * actions that are more than a single preference write. Rows take it whole, so a row can move
 * to another page without its parameters following it.
 */
@Stable
internal class SettingsUi(
    val viewModel: SettingsViewModel,
    val nav: SettingsNavState,
    val permissions: SettingsPermissions,
    private val context: Context,
    private val resources: Resources,
    private val scope: CoroutineScope,
    private val launchers: SettingsLaunchers,
    private val activeSheet: MutableState<SettingsSheet?>,
    private val includeTodosInExport: MutableState<Boolean>,
    /** Leaves Settings for the Widgets page over Home, where its widgets are added and arranged. */
    val openWidgetsPage: () -> Unit,
    homePrefs: State<HomePrefs>,
    themeMode: State<ThemeMode>,
    weatherSnapshot: State<WeatherSnapshot?>,
    favorites: State<List<FavoriteApp>>,
    folders: State<List<HomeFolder>>,
    folderAppsByFolderId: State<Map<Long, List<FolderApp>>>,
    folderShortcuts: State<List<FolderShortcut>>,
    homeShortcuts: State<List<HomeShortcut>>,
    appList: State<List<AppInfo>>,
    hiddenApps: State<List<AppInfo>>,
    customizedApps: State<List<AppInfo>>,
    calendars: State<List<DeviceCalendar>>,
    searchFileFolders: State<List<SearchFolderInfo>>,
    installedIconPacks: State<List<IconPackInfo>>,
    appFontVersion: State<Int>,
) {
    val homePrefs: HomePrefs by homePrefs
    val themeMode: ThemeMode by themeMode
    val weatherSnapshot: WeatherSnapshot? by weatherSnapshot
    val favorites: List<FavoriteApp> by favorites
    val folders: List<HomeFolder> by folders
    val folderAppsByFolderId: Map<Long, List<FolderApp>> by folderAppsByFolderId
    val folderShortcuts: List<FolderShortcut> by folderShortcuts
    val homeShortcuts: List<HomeShortcut> by homeShortcuts
    val appList: List<AppInfo> by appList
    val hiddenApps: List<AppInfo> by hiddenApps
    val customizedApps: List<AppInfo> by customizedApps
    val calendars: List<DeviceCalendar> by calendars
    val searchFileFolders: List<SearchFolderInfo> by searchFileFolders
    val installedIconPacks: List<IconPackInfo> by installedIconPacks

    /** Changes whenever a custom app font is imported, so previews drawn with it reload. */
    val appFontVersion: Int by appFontVersion

    /** The language chosen when Settings opened; changing it restarts the activity. */
    val languageTag: String = AppLocale.selectedTag(context)
    val languageTags: List<String> = AppLocale.availableTags(context)

    val clockStyle: ClockStyle get() = ClockStyle.fromId(homePrefs.clockStyle)
    val clockFormat: ClockFormat get() = ClockFormat.fromId(homePrefs.clockFormat)
    val clockFontWeight: ClockFontWeight get() = ClockFontWeight.fromId(homePrefs.clockFontWeight)
    val bottomBarMode: BottomBarMode get() = BottomBarMode.fromId(homePrefs.bottomBarMode)
    val webSearchEngine: WebSearchEngine get() = WebSearchEngine.fromId(homePrefs.webSearchEngine)
    val assistantSearchEngine: AssistantSearchEngine
        get() = AssistantSearchEngine.fromId(homePrefs.assistantSearchEngine)

    /** A feature that reads notifications is on while the launcher has no notification access. */
    val notifAccessMissing: Boolean
        get() {
            val prefs = homePrefs
            val hasHubChip = prefs.showQuickChips &&
                prefs.quickChips.any { it == QuickChip.Action(QuickChipAction.HUB) }
            val hasHubGesture = prefs.gestureActions.any { it.requiresNotificationAccess }
            val needsAccess = prefs.showMediaWidget || prefs.showNotificationPreviews ||
                hasHubChip || hasHubGesture || prefs.anyInlineNotifications
            return needsAccess && !permissions.notificationAccess
        }

    /** Double tap to lock, or a gesture that locks the screen, is on while the service is off. */
    val accessibilityMissing: Boolean
        get() {
            val prefs = homePrefs
            val gestureNeedsAccessibility = prefs.gestureActions.any { it.requiresAccessibility }
            return Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                (prefs.doubleTapToLock || gestureNeedsAccessibility) &&
                !permissions.accessibility
        }

    val contactsPermissionMissing: Boolean
        get() = homePrefs.searchContacts && !permissions.contacts

    /** Apps a setting may store: Private Space apps are never persisted. */
    val persistableApps: List<AppInfo> get() = appList.filterNot { it.isPrivateSpace }

    fun isPrivateSpaceApp(appKey: String?): Boolean =
        appKey != null && appList.any { it.isPrivateSpace && it.appKey == appKey }

    /** Name of the app stored as [appKey], or its package while the app is not installed. */
    fun appLabel(appKey: String): String =
        appList.firstOrNull { it.appKey == appKey }?.appLabel ?: appKey.substringBefore('|')

    val sheet: SettingsSheet? get() = activeSheet.value

    fun open(sheet: SettingsSheet) {
        activeSheet.value = sheet
    }

    fun closeSheet() {
        activeSheet.value = null
    }

    /** Writes a preference from a row or sheet callback. */
    fun save(write: suspend PrefsRepository.() -> Unit) {
        viewModel.savePref(write)
    }

    fun requestCalendarAccess() {
        launchers.calendarPermission.launch(Manifest.permission.READ_CALENDAR)
    }

    /** Turning contact search on asks for the permission first, when it is still missing. */
    fun setSearchContacts(enabled: Boolean) {
        if (enabled && !permissions.contacts) {
            launchers.contactsPermission.launch(Manifest.permission.READ_CONTACTS)
        } else {
            save { setSearchContacts(enabled) }
        }
    }

    fun setDoubleTapToLock(enabled: Boolean) {
        save { setDoubleTapToLock(enabled) }
        if (enabled && !permissions.accessibility) open(SettingsSheet.AccessibilityDisclosure)
    }

    fun addSearchFolder() {
        runCatching { launchers.searchFolder.launch(null) }
            .onFailure { toast(R.string.settings_search_files_add_failed) }
    }

    fun importClockFont() {
        launchers.clockFont.launch(FONT_MIME_TYPES)
    }

    fun importAppFont() {
        launchers.appFont.launch(FONT_MIME_TYPES)
    }

    var exportIncludeTodos: Boolean
        get() = includeTodosInExport.value
        set(value) {
            includeTodosInExport.value = value
        }

    fun exportBackup() {
        closeSheet()
        launchers.exportBackup.launch("openlauncher-backup-${LocalDate.now()}.json")
    }

    fun importBackup() {
        launchers.importBackup.launch(BACKUP_MIME_TYPES)
    }

    fun restoreBackup(backup: LauncherBackup, folderFallbackName: String) {
        closeSheet()
        scope.launch {
            val plan = runCatching { viewModel.backupRepository.restore(backup, folderFallbackName) }
                .getOrElse {
                    toast(R.string.backup_restore_failed)
                    return@launch
                }
            context.showToast(
                if (plan.skippedApps > 0) {
                    resources.getQuantityString(
                        R.plurals.backup_restore_done_skipped,
                        plan.skippedApps,
                        plan.skippedApps,
                    )
                } else {
                    resources.getString(R.string.backup_restore_done)
                },
            )
            plan.language?.let(::applyLanguage)
        }
    }

    fun refreshApps() {
        scope.launch {
            val count = viewModel.refreshAppsAndClearIconCache()
            context.showToast(resources.getString(R.string.toast_apps_refreshed, count))
        }
    }

    fun openDefaultLauncher() {
        viewModel.markForceRefreshOnNextResume()
        context.openDefaultLauncherSettings()
    }

    fun applyLanguage(tag: String) {
        if (sheet == SettingsSheet.Language) closeSheet()
        if (tag == languageTag) return
        AppLocale.select(context, tag)
        // `Activity.recreate()` fails on MIUI: `handleRelaunchActivityLocally`
        // throws a ClassCastException in onResume, the window is left without
        // focus and the system retries the relaunch until it reports an ANR.
        // An explicit start applies the language without that code path.
        (context as? Activity)?.let { activity ->
            activity.startActivity(
                Intent(activity, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    putExtra(MainActivity.EXTRA_OPEN_SETTINGS, true)
                },
            )
        }
    }

    fun onResume() {
        permissions.refresh(context)
        if (!permissions.calendar && sheet == SettingsSheet.CalendarPicker) closeSheet()
        viewModel.refreshCalendars()
        viewModel.refreshSearchFileFolders()
        if (permissions.enableContactsOnReturn) {
            permissions.enableContactsOnReturn = false
            if (permissions.contacts) save { setSearchContacts(true) }
        }
    }

    private fun toast(@StringRes messageRes: Int) {
        context.showToast(resources.getString(messageRes))
    }
}

/**
 * Builds the [SettingsUi] of the Settings screen: registers its system pickers, collects what it
 * shows and keeps permissions and calendars fresh while it is on screen.
 */
@Composable
internal fun rememberSettingsUi(
    viewModel: SettingsViewModel,
    nav: SettingsNavState,
    activeSheet: MutableState<SettingsSheet?> = remember { mutableStateOf(null) },
    onOpenWidgetsPage: () -> Unit = {},
): SettingsUi {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val prefsRepository = viewModel.prefsRepository
    val backupRepository = viewModel.backupRepository

    val currentOnOpenWidgetsPage by rememberUpdatedState(onOpenWidgetsPage)
    val includeTodosInExport = remember { mutableStateOf(false) }
    val permissions = remember(context) { SettingsPermissions(context) }

    val contactsPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissions.contacts = granted
        if (granted) {
            permissions.enableContactsOnReturn = false
            viewModel.savePref { setSearchContacts(true) }
        } else if (context.cannotAskAgain(Manifest.permission.READ_CONTACTS)) {
            permissions.enableContactsOnReturn = true
            context.openAppInfo(context.packageName)
        }
    }
    val searchFolder = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        if (treeUri != null && !viewModel.addSearchFileFolder(treeUri)) {
            context.showToast(resources.getString(R.string.settings_search_files_add_failed))
        }
    }
    val calendarPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissions.calendar = granted
        if (granted) {
            viewModel.refreshCalendars()
        } else if (context.cannotAskAgain(Manifest.permission.READ_CALENDAR)) {
            context.openAppInfo(context.packageName)
        }
    }
    val clockFont = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                importCustomFont(context, uri).onSuccess { fileName ->
                    prefsRepository.setClockFont(ClockFontPreset.CUSTOM.id, fileName)
                    context.showToast(resources.getString(R.string.clock_font_applied, fileName))
                }.onFailure { err ->
                    context.showToast(err.message ?: resources.getString(R.string.clock_font_invalid))
                }
            }
        }
    }
    val appFont = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                importCustomAppFont(context, uri).onSuccess { fileName ->
                    prefsRepository.setAppFont(AppFontPreset.CUSTOM.id, fileName)
                    context.showToast(resources.getString(R.string.clock_font_applied, fileName))
                }.onFailure { err ->
                    context.showToast(err.message ?: resources.getString(R.string.clock_font_invalid))
                }
            }
        }
    }
    val exportBackup = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = backupRepository.export(uri, includeTodos = includeTodosInExport.value)
                context.showToast(
                    resources.getString(
                        if (saved) R.string.backup_export_done else R.string.backup_export_failed,
                    ),
                )
            }
        }
    }
    val importBackup = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                when (val result = backupRepository.read(uri)) {
                    is BackupReadResult.Valid ->
                        activeSheet.value = SettingsSheet.RestoreBackup(result.backup)
                    BackupReadResult.NotABackup ->
                        context.showToast(resources.getString(R.string.backup_import_invalid))
                    BackupReadResult.NewerVersion ->
                        context.showToast(resources.getString(R.string.backup_import_newer))
                    BackupReadResult.ReadFailed ->
                        context.showToast(resources.getString(R.string.backup_import_read_failed))
                }
            }
        }
    }
    val launchers = remember(
        contactsPermission,
        calendarPermission,
        searchFolder,
        clockFont,
        appFont,
        exportBackup,
        importBackup,
    ) {
        SettingsLaunchers(
            contactsPermission = contactsPermission,
            calendarPermission = calendarPermission,
            searchFolder = searchFolder,
            clockFont = clockFont,
            appFont = appFont,
            exportBackup = exportBackup,
            importBackup = importBackup,
        )
    }

    val homePrefs = viewModel.homePrefs.collectAsStateWithLifecycle()
    val weatherSnapshot = viewModel.weatherSnapshot.collectAsStateWithLifecycle()
    val themeMode = viewModel.themeMode.collectAsStateWithLifecycle()
    val favorites = viewModel.favorites.collectAsStateWithLifecycle()
    val folders = viewModel.folders.collectAsStateWithLifecycle()
    val folderAppsByFolderId = viewModel.folderAppsByFolderId.collectAsStateWithLifecycle()
    val folderShortcuts = viewModel.folderShortcuts.collectAsStateWithLifecycle()
    val homeShortcuts = viewModel.homeShortcuts.collectAsStateWithLifecycle()
    val appList = viewModel.appList.collectAsStateWithLifecycle()
    val hiddenApps = viewModel.hiddenApps.collectAsStateWithLifecycle()
    val customizedApps = viewModel.customizedApps.collectAsStateWithLifecycle()
    val calendars = viewModel.calendars.collectAsStateWithLifecycle()
    val searchFileFolders = viewModel.searchFileFolders.collectAsStateWithLifecycle()
    val appFontVersion = customAppFontVersion.collectAsStateWithLifecycle()
    // Read again when the picker opens or closes: a pack may have been installed meanwhile.
    val installedIconPacks = produceState<List<IconPackInfo>>(
        initialValue = emptyList(),
        activeSheet.value == SettingsSheet.IconPack,
        homePrefs.value.iconPackPackage,
    ) {
        value = withContext(Dispatchers.IO) {
            IconPackManager.queryInstalledIconPacks(context.packageManager)
        }
    }

    val ui = remember(viewModel, nav, permissions, context, resources, scope, launchers, activeSheet) {
        SettingsUi(
            viewModel = viewModel,
            nav = nav,
            permissions = permissions,
            context = context,
            resources = resources,
            scope = scope,
            launchers = launchers,
            activeSheet = activeSheet,
            includeTodosInExport = includeTodosInExport,
            openWidgetsPage = { currentOnOpenWidgetsPage() },
            homePrefs = homePrefs,
            themeMode = themeMode,
            weatherSnapshot = weatherSnapshot,
            favorites = favorites,
            folders = folders,
            folderAppsByFolderId = folderAppsByFolderId,
            folderShortcuts = folderShortcuts,
            homeShortcuts = homeShortcuts,
            appList = appList,
            hiddenApps = hiddenApps,
            customizedApps = customizedApps,
            calendars = calendars,
            searchFileFolders = searchFileFolders,
            installedIconPacks = installedIconPacks,
            appFontVersion = appFontVersion,
        )
    }

    val calendarGranted = permissions.calendar
    val calendarsShown = nav.current == SettingsPage.HOME || ui.sheet == SettingsSheet.CalendarPicker
    LaunchedEffect(calendarGranted, nav.current, ui.sheet == SettingsSheet.CalendarPicker) {
        if (calendarGranted && calendarsShown) viewModel.refreshCalendars()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, ui) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) ui.onResume()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return ui
}

/** Whether [setting] exists on this device and at this window size. */
@Composable
@ReadOnlyComposable
internal fun isAvailable(setting: Setting): Boolean = setting.isAvailable(settingsEnvironment())

@Composable
@ReadOnlyComposable
internal fun settingsEnvironment(): SettingsEnvironment {
    val configuration = LocalConfiguration.current
    return SettingsEnvironment(
        sdkInt = Build.VERSION.SDK_INT,
        smallestScreenWidthDp = configuration.smallestScreenWidthDp,
        screenWidthDp = configuration.screenWidthDp,
    )
}

@Composable
internal fun iconPackLabel(ui: SettingsUi): String = when (val pkg = ui.homePrefs.iconPackPackage) {
    null -> stringResource(R.string.icon_pack_system_default)
    BUILTIN_OUTLINE_ICON_PACK -> stringResource(R.string.icon_pack_builtin_outline)
    else -> ui.installedIconPacks.firstOrNull { it.packageName == pkg }?.label ?: pkg
}

@Composable
internal fun clockFontLabel(ui: SettingsUi): String {
    val preset = ClockFontPreset.fromId(ui.homePrefs.clockFontPreset)
    return if (preset == ClockFontPreset.CUSTOM) {
        ui.homePrefs.clockFontCustomName ?: stringResource(R.string.clock_font_custom)
    } else {
        preset.labelRes?.let { stringResource(it) } ?: preset.label
    }
}

@Composable
internal fun appFontLabel(ui: SettingsUi): String {
    val preset = AppFontPreset.fromId(ui.homePrefs.appFontPreset)
    val labelRes = preset.labelRes ?: return preset.fixedLabel.orEmpty()
    val label = stringResource(labelRes)
    return if (preset == AppFontPreset.CUSTOM) ui.homePrefs.appFontCustomName ?: label else label
}

@Composable
internal fun languageLabel(ui: SettingsUi): String =
    if (ui.languageTag == AppLocale.SYSTEM) {
        stringResource(R.string.settings_language_system)
    } else {
        AppLocale.languageName(ui.languageTag)
    }

/** The font the Home clock is drawn with, for the previews in the Clock and StandBy pages. */
@Composable
internal fun rememberClockFontSpec(ui: SettingsUi): ClockFontSpec {
    val context = LocalContext.current
    val prefs = ui.homePrefs
    return remember(
        prefs.clockFontPreset,
        prefs.clockFontWeight,
        prefs.clockFontCustomName,
        prefs.appFontPreset,
        prefs.appFontCustomName,
        ui.appFontVersion,
    ) {
        resolveClockFontSpec(
            context = context,
            presetId = prefs.clockFontPreset,
            appFontPresetId = prefs.appFontPreset,
            weightId = prefs.clockFontWeight,
        )
    }
}

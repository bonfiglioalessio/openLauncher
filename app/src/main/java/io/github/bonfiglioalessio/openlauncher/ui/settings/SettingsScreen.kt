package io.github.bonfiglioalessio.openlauncher.ui.settings

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.bonfiglioalessio.openlauncher.LocalWidgetActionController
import io.github.bonfiglioalessio.openlauncher.MainActivity
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.StandbyPreviewActivity
import io.github.bonfiglioalessio.openlauncher.data.backup.BackupReadResult
import io.github.bonfiglioalessio.openlauncher.data.backup.LauncherBackup
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.SystemInfoMetric
import io.github.bonfiglioalessio.openlauncher.ui.components.HeaderSystemMetricsSheet
import io.github.bonfiglioalessio.openlauncher.data.calendar.countShownCalendars
import io.github.bonfiglioalessio.openlauncher.data.weather.formatWeatherTemperature
import io.github.bonfiglioalessio.openlauncher.data.weather.isWeatherSnapshotFresh
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberAppLocale
import io.github.bonfiglioalessio.openlauncher.data.model.HomeSwipeDirection
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_SEARCH_FILE_FOLDERS
import io.github.bonfiglioalessio.openlauncher.data.model.QuickButtonAction
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChip
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipAction
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.widget.WidgetProviderItem
import io.github.bonfiglioalessio.openlauncher.service.MediaNotificationListener
import io.github.bonfiglioalessio.openlauncher.service.ScreenLockAccessibilityService
import io.github.bonfiglioalessio.openlauncher.ui.components.AccessibilityDisclosureDialog
import io.github.bonfiglioalessio.openlauncher.ui.components.CalendarPickerSheet
import io.github.bonfiglioalessio.openlauncher.ui.components.LocalIconPackKey
import io.github.bonfiglioalessio.openlauncher.ui.components.NiagaraBottomSheet
import io.github.bonfiglioalessio.openlauncher.ui.components.ScheduleTimePickerDialog
import io.github.bonfiglioalessio.openlauncher.ui.home.EditFavoritesSheet
import io.github.bonfiglioalessio.openlauncher.ui.home.EditQuickChipsSheet
import io.github.bonfiglioalessio.openlauncher.ui.home.EditWidgetsSheet
import io.github.bonfiglioalessio.openlauncher.ui.home.PickFavoriteAppsSheet
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeDarkText
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalSheetColors
import io.github.bonfiglioalessio.openlauncher.util.AppFontPreset
import io.github.bonfiglioalessio.openlauncher.util.AppLocale
import io.github.bonfiglioalessio.openlauncher.util.BUILTIN_OUTLINE_ICON_PACK
import io.github.bonfiglioalessio.openlauncher.util.BottomBarMode
import io.github.bonfiglioalessio.openlauncher.util.ClockFontPreset
import io.github.bonfiglioalessio.openlauncher.util.ClockFontWeight
import io.github.bonfiglioalessio.openlauncher.util.ClockFormat
import io.github.bonfiglioalessio.openlauncher.util.ClockStyle
import io.github.bonfiglioalessio.openlauncher.util.IconPackInfo
import io.github.bonfiglioalessio.openlauncher.util.IconPackManager
import io.github.bonfiglioalessio.openlauncher.util.AssistantSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.PROJECT_SUPPORT_URL
import io.github.bonfiglioalessio.openlauncher.util.WebSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.customAppFontVersion
import io.github.bonfiglioalessio.openlauncher.util.importCustomAppFont
import io.github.bonfiglioalessio.openlauncher.util.importCustomFont
import io.github.bonfiglioalessio.openlauncher.util.openAppInfo
import io.github.bonfiglioalessio.openlauncher.util.openDefaultLauncherSettings
import io.github.bonfiglioalessio.openlauncher.util.openDreamSettings
import io.github.bonfiglioalessio.openlauncher.util.openLockScreenSettings
import io.github.bonfiglioalessio.openlauncher.util.openNotificationSettings
import io.github.bonfiglioalessio.openlauncher.util.openWallpaperPicker
import io.github.bonfiglioalessio.openlauncher.util.resolveClockFontSpec
import io.github.bonfiglioalessio.openlauncher.util.showToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

enum class SettingsInitialSection {
    HUB,
    WEATHER,
    STANDBY,
}

private enum class NightDimTimeTarget {
    START,
    END,
}

private enum class SettingsDestination(val depth: Int) {
    HUB(0),
    APPEARANCE(1),
    CLOCK(2),
    STANDBY(2),
    HOME(1),
    NAVIGATION_AND_SEARCH(1),
    SYSTEM_AND_BACKUP(1),
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialSection: SettingsInitialSection = SettingsInitialSection.HUB,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val widgetController = LocalWidgetActionController.current
    val prefsRepository = viewModel.prefsRepository
    val widgetHostManager = viewModel.widgetHostManager
    val backupRepository = viewModel.backupRepository

    val homePrefs by viewModel.homePrefs.collectAsStateWithLifecycle()
    val weatherSnapshot by viewModel.weatherSnapshot.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val folderAppsByFolderId by viewModel.folderAppsByFolderId.collectAsStateWithLifecycle()
    val homeShortcuts by viewModel.homeShortcuts.collectAsStateWithLifecycle()
    val appList by viewModel.appList.collectAsStateWithLifecycle()
    val hiddenApps by viewModel.hiddenApps.collectAsStateWithLifecycle()
    val calendars by viewModel.calendars.collectAsStateWithLifecycle()
    val searchFileFolders by viewModel.searchFileFolders.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    val directToCategory = initialSection != SettingsInitialSection.HUB
    var selectedCategory by rememberSaveable(initialSection) {
        mutableStateOf(
            when (initialSection) {
                SettingsInitialSection.WEATHER -> SettingsCategory.HOME
                SettingsInitialSection.STANDBY -> SettingsCategory.APPEARANCE
                SettingsInitialSection.HUB -> null
            },
        )
    }
    var showClockScreen by rememberSaveable { mutableStateOf(false) }
    var showStandbyScreen by rememberSaveable(initialSection) {
        mutableStateOf(initialSection == SettingsInitialSection.STANDBY)
    }
    BackHandler(
        enabled = showClockScreen ||
            (showStandbyScreen && !directToCategory) ||
            (selectedCategory != null && !directToCategory),
    ) {
        if (showClockScreen) {
            showClockScreen = false
        } else if (showStandbyScreen && !directToCategory) {
            showStandbyScreen = false
        } else {
            selectedCategory = null
        }
    }

    var showEditFavorites by remember { mutableStateOf(false) }
    var showEditQuickChips by remember { mutableStateOf(false) }
    var showEditQuickButton by remember { mutableStateOf(false) }
    var showEditWidgets by remember { mutableStateOf(false) }
    var showMindfulDelayAppsPicker by remember { mutableStateOf(false) }
    var widgetProviders by remember { mutableStateOf<List<WidgetProviderItem>>(emptyList()) }
    var widgetPrivateProfileSerials by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var isLoadingWidgetProviders by remember { mutableStateOf(false) }
    var showHiddenApps by remember { mutableStateOf(false) }
    var showSearchFilesSheet by remember { mutableStateOf(false) }
    var showCalendarPicker by remember { mutableStateOf(false) }
    var showAssistantAppPicker by remember { mutableStateOf(false) }
    var showAssistantOtherAppPicker by remember { mutableStateOf(false) }
    var showCalendarAppPicker by remember { mutableStateOf(false) }
    var showWeatherTempUnitDialog by remember { mutableStateOf(false) }
    var showWeatherAppPicker by remember { mutableStateOf(false) }
    var showIconPackDialog by remember { mutableStateOf(false) }
    var showClockFontDialog by remember { mutableStateOf(false) }
    var showSystemMetricsSheet by remember { mutableStateOf(false) }
    var showStandbyMetricsSheet by remember { mutableStateOf(false) }
    var showAppFontDialog by remember { mutableStateOf(false) }
    var showNotificationBadgeStyleDialog by remember { mutableStateOf(false) }
    var showInlineNotificationsDialog by remember { mutableStateOf(false) }
    var showBottomBarDialog by remember { mutableStateOf(false) }
    var showSearchEngineDialog by remember { mutableStateOf(false) }
    var showAssistantSearchEngineDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showFavoritesDisplayModeDialog by remember { mutableStateOf(false) }
    var showDrawerDisplayModeDialog by remember { mutableStateOf(false) }
    var showSearchDisplayModeDialog by remember { mutableStateOf(false) }
    var showFavoritesSpacingDialog by remember { mutableStateOf(false) }
    var showDrawerFoldersModeDialog by remember { mutableStateOf(false) }
    var showFolderIconStyleDialog by remember { mutableStateOf(false) }
    var showFolderOpenStyleDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAccessibilityDisclosure by remember { mutableStateOf(false) }
    var showSupportSheet by remember { mutableStateOf(false) }
    var editingSwipeDirection by remember { mutableStateOf<HomeSwipeDirection?>(null) }
    var editingNightDimTime by remember { mutableStateOf<NightDimTimeTarget?>(null) }

    var isNotifAccessEnabled by remember {
        mutableStateOf(MediaNotificationListener.isEnabled(context))
    }
    var isCalendarGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var isContactsGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var pendingEnableContacts by remember { mutableStateOf(false) }
    val contactsPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        isContactsGranted = granted
        if (granted) {
            pendingEnableContacts = false
            scope.launch { prefsRepository.setSearchContacts(true) }
        } else {
            val activity = context as? Activity
            if (activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.READ_CONTACTS,
                )
            ) {
                pendingEnableContacts = true
                context.openAppInfo(context.packageName)
            }
        }
    }
    val searchFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        if (treeUri != null && !viewModel.addSearchFileFolder(treeUri)) {
            context.showToast(resources.getString(R.string.settings_search_files_add_failed))
        }
    }
    var isAccessibilityEnabled by remember {
        mutableStateOf(ScreenLockAccessibilityService.isEnabled(context))
    }
    val calendarPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        isCalendarGranted = granted
        if (granted) {
            viewModel.refreshCalendars()
        } else {
            val activity = context as? Activity
            if (activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.READ_CALENDAR,
                )
            ) {
                context.openAppInfo(context.packageName)
            }
        }
    }

    val installedIconPacks by produceState<List<IconPackInfo>>(
        initialValue = emptyList(),
        showIconPackDialog,
        homePrefs.iconPackPackage,
    ) {
        value = withContext(Dispatchers.IO) {
            IconPackManager.queryInstalledIconPacks(context.packageManager)
        }
    }
    val systemDefaultLabel = stringResource(R.string.icon_pack_system_default)
    val builtInOutlineLabel = stringResource(R.string.icon_pack_builtin_outline)
    val selectedPackLabel = remember(
        homePrefs.iconPackPackage,
        installedIconPacks,
        systemDefaultLabel,
        builtInOutlineLabel,
    ) {
        when (val pkg = homePrefs.iconPackPackage) {
            null -> systemDefaultLabel
            BUILTIN_OUTLINE_ICON_PACK -> builtInOutlineLabel
            else -> installedIconPacks.firstOrNull { it.packageName == pkg }?.label ?: pkg
        }
    }
    val selectedClockStyle = remember(homePrefs.clockStyle) {
        ClockStyle.fromId(homePrefs.clockStyle)
    }
    val selectedClockFormat = remember(homePrefs.clockFormat) {
        ClockFormat.fromId(homePrefs.clockFormat)
    }
    val selectedClockFontWeight = remember(homePrefs.clockFontWeight) {
        ClockFontWeight.fromId(homePrefs.clockFontWeight)
    }
    val customAppFontVer by customAppFontVersion.collectAsStateWithLifecycle()
    val currentClockFontSpec = remember(
        homePrefs.clockFontPreset,
        homePrefs.clockFontWeight,
        homePrefs.clockFontCustomName,
        homePrefs.appFontPreset,
        homePrefs.appFontCustomName,
        customAppFontVer,
    ) {
        resolveClockFontSpec(
            context = context,
            presetId = homePrefs.clockFontPreset,
            appFontPresetId = homePrefs.appFontPreset,
            weightId = homePrefs.clockFontWeight,
        )
    }
    val customClockFontLabel = stringResource(R.string.clock_font_custom)
    val preset = remember(homePrefs.clockFontPreset) {
        ClockFontPreset.fromId(homePrefs.clockFontPreset)
    }
    val selectedClockFontLabel = if (preset == ClockFontPreset.CUSTOM) {
        homePrefs.clockFontCustomName ?: customClockFontLabel
    } else {
        preset.labelRes?.let { stringResource(it) } ?: preset.label
    }
    val appFontPreset = remember(homePrefs.appFontPreset) {
        AppFontPreset.fromId(homePrefs.appFontPreset)
    }
    val selectedAppFontLabel = appFontPreset.labelRes?.let { resId ->
        val baseLabel = stringResource(resId)
        if (appFontPreset == AppFontPreset.CUSTOM) {
            homePrefs.appFontCustomName ?: baseLabel
        } else {
            baseLabel
        }
    } ?: appFontPreset.fixedLabel.orEmpty()
    val selectedBottomBarMode = remember(homePrefs.bottomBarMode) {
        BottomBarMode.fromId(homePrefs.bottomBarMode)
    }
    val selectedWebSearchEngine = remember(homePrefs.webSearchEngine) {
        WebSearchEngine.fromId(homePrefs.webSearchEngine)
    }
    val selectedAssistantSearchEngine = remember(homePrefs.assistantSearchEngine) {
        AssistantSearchEngine.fromId(homePrefs.assistantSearchEngine)
    }
    val appLanguageTag = remember { AppLocale.selectedTag(context) }
    val languageSystemLabel = stringResource(R.string.settings_language_system)
    val languageTags = remember(context) { AppLocale.availableTags(context) }
    val selectedLanguageLabel = if (appLanguageTag == AppLocale.SYSTEM) {
        languageSystemLabel
    } else {
        AppLocale.languageName(appLanguageTag)
    }
    val applyLanguage: (String) -> Unit = { tag ->
        showLanguageDialog = false
        if (tag != appLanguageTag) {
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
    }
    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = importCustomFont(context, uri)
                res.onSuccess { fileName ->
                    prefsRepository.setClockFont(ClockFontPreset.CUSTOM.id, fileName)
                    context.showToast(resources.getString(R.string.clock_font_applied, fileName))
                }.onFailure { err ->
                    context.showToast(err.message ?: resources.getString(R.string.clock_font_invalid))
                }
            }
        }
    }
    val appFontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = importCustomAppFont(context, uri)
                res.onSuccess { fileName ->
                    prefsRepository.setAppFont(AppFontPreset.CUSTOM.id, fileName)
                    context.showToast(resources.getString(R.string.clock_font_applied, fileName))
                }.onFailure { err ->
                    context.showToast(err.message ?: resources.getString(R.string.clock_font_invalid))
                }
            }
        }
    }

    var showExportBackup by remember { mutableStateOf(false) }
    var exportIncludeTodos by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<LauncherBackup?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = backupRepository.export(uri, includeTodos = exportIncludeTodos)
                context.showToast(
                    resources.getString(if (saved) R.string.backup_export_done else R.string.backup_export_failed),
                )
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                when (val result = backupRepository.read(uri)) {
                    is BackupReadResult.Valid -> pendingRestore = result.backup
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

    LaunchedEffect(showEditWidgets) {
        if (showEditWidgets) {
            isLoadingWidgetProviders = true
            val (privateSerials, providers) = viewModel.loadWidgetProvidersWithPrivateSerials()
            widgetPrivateProfileSerials = privateSerials
            widgetProviders = providers
            isLoadingWidgetProviders = false
        }
    }

    LaunchedEffect(isCalendarGranted, selectedCategory, showCalendarPicker) {
        if (isCalendarGranted && (selectedCategory == SettingsCategory.HOME || showCalendarPicker)) {
            viewModel.refreshCalendars()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isNotifAccessEnabled = MediaNotificationListener.isEnabled(context)
                isCalendarGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_CALENDAR,
                ) == PackageManager.PERMISSION_GRANTED
                if (!isCalendarGranted) {
                    showCalendarPicker = false
                }
                viewModel.refreshCalendars()
                viewModel.refreshSearchFileFolders()
                isAccessibilityEnabled = ScreenLockAccessibilityService.isEnabled(context)
                isContactsGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_CONTACTS,
                ) == PackageManager.PERMISSION_GRANTED
                if (pendingEnableContacts) {
                    pendingEnableContacts = false
                    if (isContactsGranted) {
                        scope.launch { prefsRepository.setSearchContacts(true) }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hasHubChip = homePrefs.showQuickChips &&
        homePrefs.quickChips.any { it == QuickChip.Action(QuickChipAction.HUB) }
    val hasHubGesture = homePrefs.gestureActions.any { it.requiresNotificationAccess }
    val needsNotifAccess = homePrefs.showMediaWidget || homePrefs.showNotificationPreviews ||
        hasHubChip || hasHubGesture || homePrefs.anyInlineNotifications
    val notifAccessMissing = needsNotifAccess && !isNotifAccessEnabled
    val gestureNeedsAccessibility = homePrefs.gestureActions.any { it.requiresAccessibility }
    val accessibilityMissing = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
        (homePrefs.doubleTapToLock || gestureNeedsAccessibility) &&
        !isAccessibilityEnabled
    val contactsPermissionMissing = homePrefs.searchContacts && !isContactsGranted

    // Restore system bars while inside Settings, with icons that contrast with its themed
    // background; on leave, hand back Home's wallpaper-driven icon color.
    val lightSettingsBackground = LocalSheetColors.current.isLight
    val homeDarkText = LocalHomeDarkText.current
    DisposableEffect(lightSettingsBackground, homeDarkText) {
        val window = (context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.show(WindowInsetsCompat.Type.systemBars())
        controller?.isAppearanceLightStatusBars = lightSettingsBackground
        controller?.isAppearanceLightNavigationBars = lightSettingsBackground
        onDispose {
            controller?.isAppearanceLightStatusBars = homeDarkText
            controller?.isAppearanceLightNavigationBars = homeDarkText
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            val currentDestination = when {
                showClockScreen -> SettingsDestination.CLOCK
                showStandbyScreen -> SettingsDestination.STANDBY
                selectedCategory == SettingsCategory.APPEARANCE -> SettingsDestination.APPEARANCE
                selectedCategory == SettingsCategory.HOME -> SettingsDestination.HOME
                selectedCategory == SettingsCategory.NAVIGATION_AND_SEARCH -> SettingsDestination.NAVIGATION_AND_SEARCH
                selectedCategory == SettingsCategory.SYSTEM_AND_BACKUP -> SettingsDestination.SYSTEM_AND_BACKUP
                else -> SettingsDestination.HUB
            }
            SettingsTopBar(
                title = stringResource(
                    when (currentDestination) {
                        SettingsDestination.HUB -> R.string.settings
                        SettingsDestination.CLOCK -> R.string.settings_clock_title
                        SettingsDestination.STANDBY -> R.string.settings_standby_title
                        else -> selectedCategory?.titleRes ?: R.string.settings
                    },
                ),
                onBack = {
                    if (showClockScreen) {
                        showClockScreen = false
                    } else if (showStandbyScreen && !directToCategory) {
                        showStandbyScreen = false
                    } else if (selectedCategory != null && !directToCategory) {
                        selectedCategory = null
                    } else {
                        onBack()
                    }
                },
                modifier = Modifier.padding(start = 12.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
            )

            AnimatedContent(
                targetState = currentDestination,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                transitionSpec = {
                    val enteringSubScreen = targetState.depth > initialState.depth
                    val offsetSpec = tween<IntOffset>(durationMillis = 200)
                    val fadeSpec = tween<Float>(durationMillis = 200)
                    if (enteringSubScreen) {
                        (slideInHorizontally(offsetSpec) { it / 4 } + fadeIn(fadeSpec)) togetherWith
                            (slideOutHorizontally(offsetSpec) { -it / 4 } + fadeOut(fadeSpec))
                    } else {
                        (slideInHorizontally(offsetSpec) { -it / 4 } + fadeIn(fadeSpec)) togetherWith
                            (slideOutHorizontally(offsetSpec) { it / 4 } + fadeOut(fadeSpec))
                    }
                },
                label = "settings_category",
            ) { destination ->
                if (destination == SettingsDestination.CLOCK) {
                    ClockSettingsContent(
                        homePrefs = homePrefs,
                        selectedClockStyle = selectedClockStyle,
                        selectedClockFormat = selectedClockFormat,
                        selectedClockFontWeight = selectedClockFontWeight,
                        currentClockFontSpec = currentClockFontSpec,
                        selectedClockFontLabel = selectedClockFontLabel,
                        onShowClockChange = { show ->
                            scope.launch { prefsRepository.setShowClock(show) }
                        },
                        onSelectStyle = { style ->
                            scope.launch { prefsRepository.setClockStyle(style.id) }
                        },
                        onOpenClockFontDialog = { showClockFontDialog = true },
                        onSelectWeight = { weight ->
                            scope.launch { prefsRepository.setClockFontWeight(weight.id) }
                        },
                        onSelectFormat = { format ->
                            scope.launch { prefsRepository.setClockFormat(format.id) }
                        },
                        onClockPositionChangeFinished = { percent ->
                            scope.launch { prefsRepository.setClockPositionPercent(percent) }
                        },
                        onOpenSystemMetricsDialog = { showSystemMetricsSheet = true },
                    )
                } else if (destination == SettingsDestination.STANDBY) {
                    StandbySettingsContent(
                        homePrefs = homePrefs,
                        selectedClockStyle = selectedClockStyle,
                        selectedClockFormat = selectedClockFormat,
                        currentClockFontSpec = currentClockFontSpec,
                        onOpenSystemDreamSettings = { context.openDreamSettings() },
                        onOpenPreview = {
                            context.startActivity(Intent(context, StandbyPreviewActivity::class.java))
                        },
                        onSelectNightMode = { mode ->
                            scope.launch { prefsRepository.setStandbyNightMode(mode) }
                        },
                        onShowDateChange = { enabled ->
                            scope.launch { prefsRepository.setStandbyShowDate(enabled) }
                        },
                        onOpenSystemMetrics = { showStandbyMetricsSheet = true },
                        onShowTimelineChange = { enabled ->
                            scope.launch { prefsRepository.setStandbyShowTimeline(enabled) }
                        },
                        onHideTimelineWhenLockedChange = { enabled ->
                            scope.launch { prefsRepository.setStandbyHideTimelineWhenLocked(enabled) }
                        },
                        onShowMediaChange = { enabled ->
                            scope.launch { prefsRepository.setStandbyShowMedia(enabled) }
                        },
                        onOpenClockSettings = { showClockScreen = true },
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    ) {
                        when (destination) {
                            SettingsDestination.HUB -> SettingsHubContent(
                                homePrefs = homePrefs,
                                notifAccessMissing = notifAccessMissing,
                                accessibilityMissing = accessibilityMissing,
                                contactsPermissionMissing = contactsPermissionMissing,
                                onSelectCategory = { selectedCategory = it },
                                onOpenSupport = { showSupportSheet = true },
                            )

                            SettingsDestination.APPEARANCE -> AppearanceSettingsContent(
                                homePrefs = homePrefs,
                                themeMode = themeMode,
                                selectedPackLabel = selectedPackLabel,
                                selectedClockStyle = selectedClockStyle,
                                selectedClockFontLabel = selectedClockFontLabel,
                                selectedClockFormat = selectedClockFormat,
                                selectedAppFontLabel = selectedAppFontLabel,
                                onOpenThemeDialog = { showThemeDialog = true },
                                onDynamicColorChange = { enabled ->
                                    scope.launch { prefsRepository.setDynamicColor(enabled) }
                                },
                                onOpenIconPackDialog = { showIconPackDialog = true },
                                onOpenClockDialog = { showClockScreen = true },
                                onOpenStandbyDialog = { showStandbyScreen = true },
                            onOpenAppFontDialog = { showAppFontDialog = true },
                            onTextScaleChangeFinished = { percent ->
                                scope.launch { prefsRepository.setTextSizeScale(percent) }
                            },
                            onSeparateTextSizesChange = { enabled ->
                                scope.launch { prefsRepository.setSeparateTextSizes(enabled) }
                            },
                            onHomeTextSpChangeFinished = { sp ->
                                scope.launch { prefsRepository.setHomeTextSizeSp(sp) }
                            },
                            onDrawerTextSpChangeFinished = { sp ->
                                scope.launch { prefsRepository.setDrawerTextSizeSp(sp) }
                            },
                            onOpenWallpaperPicker = { context.openWallpaperPicker() },
                            onOpenLockScreenSettings = { context.openLockScreenSettings() },
                            onOpenNotificationSettings = { context.openNotificationSettings() },
                            onWallpaperDimChangeFinished = { percent ->
                                scope.launch { prefsRepository.setWallpaperDimPercent(percent) }
                            },
                            onWallpaperNightDimEnabledChange = { enabled ->
                                scope.launch { prefsRepository.setWallpaperNightDimEnabled(enabled) }
                            },
                            onWallpaperNightDimPercentChangeFinished = { percent ->
                                scope.launch { prefsRepository.setWallpaperNightDimPercent(percent) }
                            },
                            onEditWallpaperNightDimStart = { editingNightDimTime = NightDimTimeTarget.START },
                            onEditWallpaperNightDimEnd = { editingNightDimTime = NightDimTimeTarget.END },
                            onSidePaddingChangeFinished = { dp ->
                                scope.launch { prefsRepository.setListSidePaddingDp(dp) }
                            },
                            onHideStatusBarChange = { enabled ->
                                scope.launch { prefsRepository.setHideStatusBar(enabled) }
                            },
                            onHideNavBarChange = { enabled ->
                                scope.launch { prefsRepository.setHideNavBar(enabled) }
                            },
                        )

                        SettingsDestination.HOME -> HomeSettingsContent(
                            homePrefs = homePrefs,
                            focusWeather = initialSection == SettingsInitialSection.WEATHER,
                            homeItemsCount = favorites.size + folders.count { it.isOnHome } + homeShortcuts.size,
                            notifAccessMissing = notifAccessMissing,
                            isCalendarGranted = isCalendarGranted,
                            shownCalendarCount = countShownCalendars(calendars, homePrefs.hiddenCalendarIds),
                            totalCalendarCount = calendars.size,
                            onOpenEditFavorites = { showEditFavorites = true },
                            onOpenFavoritesDisplayModeDialog = { showFavoritesDisplayModeDialog = true },
                            onOpenFavoritesSpacingDialog = { showFavoritesSpacingDialog = true },
                            onShowFavoritesOnHomeChange = { enabled ->
                                scope.launch { prefsRepository.setShowFavoritesOnHome(enabled) }
                            },
                            onOpenDrawerFoldersModeDialog = { showDrawerFoldersModeDialog = true },
                            onOpenFolderIconStyleDialog = { showFolderIconStyleDialog = true },
                            onOpenFolderOpenStyleDialog = { showFolderOpenStyleDialog = true },
                            onShowHomeWidgetsChange = { enabled ->
                                scope.launch { prefsRepository.setShowHomeWidgets(enabled) }
                            },
                            onOpenEditWidgets = { showEditWidgets = true },
                            onOpenEditQuickChips = { showEditQuickChips = true },
                            onShowMediaWidgetChange = { enabled ->
                                scope.launch { prefsRepository.setShowMediaWidget(enabled) }
                            },
                            onRequestCalendarAccess = {
                                calendarPermLauncher.launch(Manifest.permission.READ_CALENDAR)
                            },
                            onOpenCalendarPicker = { showCalendarPicker = true },
                            calendarAppSubtitle = homePrefs.calendarAppKey
                                ?.let { key -> appList.firstOrNull { it.appKey == key }?.appLabel ?: key.substringBefore('|') }
                                ?: stringResource(R.string.settings_system_default),
                            onOpenCalendarAppPicker = { showCalendarAppPicker = true },
                            weatherSubtitle = run {
                                val snap = weatherSnapshot
                                val locale = rememberAppLocale()
                                when {
                                    !homePrefs.showWeather -> stringResource(R.string.settings_show_weather_desc)
                                    snap != null && isWeatherSnapshotFresh(snap, System.currentTimeMillis()) -> {
                                        val temp = formatWeatherTemperature(
                                            tempKelvin = snap.tempKelvin,
                                            unit = homePrefs.resolvedWeatherTempUnit,
                                            locale = locale,
                                            includeUnitSymbol = true,
                                        )
                                        buildList {
                                            add(temp)
                                            if (snap.conditionLabel.isNotBlank()) add(snap.conditionLabel)
                                            if (snap.location.isNotBlank()) add(snap.location)
                                        }.joinToString(" · ")
                                    }
                                    else -> stringResource(R.string.settings_show_weather_waiting)
                                }
                            },
                            weatherAppSubtitle = homePrefs.weatherAppKey
                                ?.let { key -> appList.firstOrNull { it.appKey == key }?.appLabel ?: key.substringBefore('|') }
                                ?: stringResource(R.string.settings_system_default),
                            onShowWeatherChange = { enabled ->
                                scope.launch { prefsRepository.setShowWeather(enabled) }
                            },
                            onOpenWeatherTempUnitDialog = { showWeatherTempUnitDialog = true },
                            onOpenWeatherAppPicker = { showWeatherAppPicker = true },
                            onOpenNotifAccess = { MediaNotificationListener.openSettings(context) },
                            onShowNotificationPreviewsChange = { enabled ->
                                scope.launch { prefsRepository.setShowNotificationPreviews(enabled) }
                            },
                            onOpenNotificationBadgeStyleDialog = {
                                showNotificationBadgeStyleDialog = true
                            },
                            onOpenInlineNotificationsDialog = {
                                showInlineNotificationsDialog = true
                            },
                            mindfulDelayAppsCount = remember(appList, homePrefs.mindfulDelayAppKeys) {
                                appList.count { !it.isPrivateSpace && it.appKey in homePrefs.mindfulDelayAppKeys }
                            },
                            onMindfulDelayEnabledChange = { enabled ->
                                scope.launch { prefsRepository.setMindfulDelayEnabled(enabled) }
                            },
                            onMindfulDelaySecondsChangeFinished = { seconds ->
                                scope.launch { prefsRepository.setMindfulDelaySeconds(seconds) }
                            },
                            onOpenMindfulDelayAppsPicker = {
                                showMindfulDelayAppsPicker = true
                            },
                        )

                        SettingsDestination.NAVIGATION_AND_SEARCH -> {
                            val quickButtonTap = homePrefs.resolvedQuickButtonTap
                            val quickButtonSwipeUp = homePrefs.resolvedQuickButtonSwipeUp
                            val quickButtonLongPress = homePrefs.resolvedQuickButtonLongPress
                            val quickButtonTapLabel = formatQuickButtonActionLabel(quickButtonTap, appList)
                            val quickButtonSwipeLabel = formatQuickButtonActionLabel(quickButtonSwipeUp, appList)
                            val quickButtonLongPressLabel = formatQuickButtonActionLabel(quickButtonLongPress, appList)
                            val quickButtonParts = buildList {
                                if (quickButtonTap != QuickButtonAction.None) add(quickButtonTapLabel)
                                if (quickButtonSwipeUp != QuickButtonAction.None) add("↑ $quickButtonSwipeLabel")
                                if (
                                    quickButtonLongPress != QuickButtonAction.None &&
                                    quickButtonLongPress != QuickButtonAction.EditQuickButton
                                ) {
                                    add(quickButtonLongPressLabel)
                                }
                            }
                            val quickButtonSubtitle = if (!homePrefs.showQuickButton || quickButtonParts.isEmpty()) {
                                stringResource(R.string.settings_off)
                            } else {
                                quickButtonParts.joinToString(" · ")
                            }
                            NavigationAndSearchSettingsContent(
                                homePrefs = homePrefs,
                                selectedBottomBarMode = selectedBottomBarMode,
                                selectedWebSearchEngine = selectedWebSearchEngine,
                                selectedAssistantSearchEngine = selectedAssistantSearchEngine,
                                isContactsGranted = isContactsGranted,
                                searchFileFoldersCount = homePrefs.searchFileFolders.size,
                                quickButtonSubtitle = quickButtonSubtitle,
                                isAccessibilityEnabled = isAccessibilityEnabled,
                                accessibilityMissing = accessibilityMissing,
                                hiddenAppsCount = hiddenApps.size,
                                onOpenBottomBarDialog = { showBottomBarDialog = true },
                                assistantAppSubtitle = homePrefs.assistantAppKey
                                    ?.let { key -> appList.firstOrNull { it.appKey == key }?.appLabel ?: key.substringBefore('|') }
                                    ?: selectedAssistantSearchEngine.label,
                                onOpenAssistantAppPicker = { showAssistantAppPicker = true },
                                onSearchWebChange = { enabled ->
                                    scope.launch { prefsRepository.setSearchWeb(enabled) }
                                },
                                onOpenSearchEngineDialog = { showSearchEngineDialog = true },
                                onSearchAssistantChange = { enabled ->
                                    scope.launch { prefsRepository.setSearchAssistant(enabled) }
                                },
                                onOpenAssistantSearchEngineDialog = { showAssistantSearchEngineDialog = true },
                                onSearchContactsChange = { enabled ->
                                    if (enabled && !isContactsGranted) {
                                        contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                                    } else {
                                        scope.launch { prefsRepository.setSearchContacts(enabled) }
                                    }
                                },
                                onOpenSearchFiles = { showSearchFilesSheet = true },
                                onOpenSearchDisplayModeDialog = { showSearchDisplayModeDialog = true },
                                swipeSubtitle = { direction ->
                                    formatQuickButtonActionLabel(homePrefs.resolvedSwipe(direction), appList)
                                },
                                onEditSwipe = { direction -> editingSwipeDirection = direction },
                                onOpenEditQuickButton = { showEditQuickButton = true },
                                onDoubleTapToLockChange = { enabled ->
                                    scope.launch { prefsRepository.setDoubleTapToLock(enabled) }
                                    if (enabled && !isAccessibilityEnabled) {
                                        showAccessibilityDisclosure = true
                                    }
                                },
                                onOpenAccessibilityDisclosure = { showAccessibilityDisclosure = true },
                                onOpenHiddenApps = { showHiddenApps = true },
                                onOpenDrawerDisplayModeDialog = { showDrawerDisplayModeDialog = true },
                                onLeftHandModeChange = { enabled ->
                                    scope.launch { prefsRepository.setLeftHandMode(enabled) }
                                },
                                onAlphabetOnBothSidesChange = { enabled ->
                                    scope.launch { prefsRepository.setAlphabetOnBothSides(enabled) }
                                },
                                onAlphabetRightSideOnlyChange = { enabled ->
                                    scope.launch { prefsRepository.setAlphabetRightSideOnly(enabled) }
                                },
                                onAlphabetEdgeSizeChangeFinished = { sizeDp ->
                                    scope.launch { prefsRepository.setAlphabetEdgeSizeDp(sizeDp) }
                                },
                                onShowAlphabetOnHomeChange = { enabled ->
                                    scope.launch { prefsRepository.setShowAlphabetOnHome(enabled) }
                                },
                                onAlphabetPosChangeFinished = { percent ->
                                    scope.launch { prefsRepository.setAlphabetRailPositionPercent(percent) }
                                },
                            )
                        }

                        SettingsDestination.SYSTEM_AND_BACKUP -> SystemAndBackupSettingsContent(
                            selectedLanguageLabel = selectedLanguageLabel,
                            onExportBackup = { showExportBackup = true },
                            onImportBackup = {
                                // Some file managers label .json files as plain text or binary.
                                importLauncher.launch(
                                    arrayOf("application/json", "text/plain", "application/octet-stream"),
                                )
                            },
                            onRefreshApps = {
                                scope.launch {
                                    val count = viewModel.refreshAppsAndClearIconCache()
                                    context.showToast(resources.getString(R.string.toast_apps_refreshed, count))
                                }
                            },
                            onOpenDefaultLauncher = {
                                viewModel.markForceRefreshOnNextResume()
                                context.openDefaultLauncherSettings()
                            },
                            onOpenLanguageDialog = { showLanguageDialog = true },
                        )

                        SettingsDestination.CLOCK,
                        SettingsDestination.STANDBY,
                        -> Unit
                    }
                }
                }
            }
        }
    }

    if (showEditFavorites) {
        val folderFallbackName = stringResource(R.string.folder_default_name)
        NiagaraBottomSheet(
            onDismiss = { showEditFavorites = false },
            sheetGesturesEnabled = false,
        ) {
            CompositionLocalProvider(LocalIconPackKey provides homePrefs.iconPackPackage) {
                EditFavoritesSheet(
                    favorites = favorites,
                    folders = folders.filter { it.isOnHome },
                    folderAppsByFolderId = folderAppsByFolderId,
                    shortcuts = homeShortcuts,
                    allApps = appList,
                    resolveApp = { fav ->
                        val serial = fav.userHandleString.toLongOrNull() ?: 0L
                        appList.firstOrNull {
                            it.packageName == fav.packageName && it.userSerialNumber == serial
                        } ?: appList.firstOrNull { it.packageName == fav.packageName }
                    },
                    onSave = { draft ->
                        viewModel.saveHomeLayout(draft, folderFallbackName)
                        showEditFavorites = false
                    },
                    onDismiss = { showEditFavorites = false },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showEditQuickChips) {
        NiagaraBottomSheet(
            onDismiss = { showEditQuickChips = false },
            sheetGesturesEnabled = false,
        ) {
            CompositionLocalProvider(LocalIconPackKey provides homePrefs.iconPackPackage) {
                EditQuickChipsSheet(
                    currentChips = homePrefs.quickChips,
                    allApps = appList,
                    showQuickChips = homePrefs.showQuickChips,
                    onToggleShowQuickChips = { enabled ->
                        scope.launch { prefsRepository.setShowQuickChips(enabled) }
                    },
                    placement = homePrefs.resolvedQuickChipsPlacement,
                    shape = homePrefs.resolvedQuickChipsShape,
                    alignment = homePrefs.resolvedQuickChipsAlignment,
                    displayMode = homePrefs.resolvedQuickChipsDisplayMode,
                    onSaveStyle = { p, s, a, d ->
                        scope.launch { prefsRepository.setQuickChipsStyle(p, s, a, d) }
                    },
                    onSave = { updated ->
                        viewModel.saveQuickChips(updated)
                        showEditQuickChips = false
                    },
                    onDismiss = { showEditQuickChips = false },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showEditQuickButton) {
        NiagaraBottomSheet(onDismiss = { showEditQuickButton = false }) {
            CompositionLocalProvider(LocalIconPackKey provides homePrefs.iconPackPackage) {
                EditQuickButtonSheet(
                    showQuickButton = homePrefs.showQuickButton,
                    tapAction = homePrefs.resolvedQuickButtonTap,
                    swipeUpAction = homePrefs.resolvedQuickButtonSwipeUp,
                    longPressAction = homePrefs.resolvedQuickButtonLongPress,
                    apps = appList.filterNot { it.isPrivateSpace },
                    isAccessibilityEnabled = isAccessibilityEnabled,
                    onShowQuickButtonChange = { enabled ->
                        scope.launch { prefsRepository.setShowQuickButton(enabled) }
                    },
                    onTapActionChange = { action ->
                        val isPrivate = action is QuickButtonAction.LaunchApp &&
                            appList.any { it.isPrivateSpace && it.appKey == action.appKey }
                        if (!isPrivate) {
                            scope.launch { prefsRepository.setQuickButtonTapAction(action) }
                        }
                    },
                    onSwipeUpActionChange = { action ->
                        val isPrivate = action is QuickButtonAction.LaunchApp &&
                            appList.any { it.isPrivateSpace && it.appKey == action.appKey }
                        if (!isPrivate) {
                            scope.launch { prefsRepository.setQuickButtonSwipeUpAction(action) }
                        }
                    },
                    onLongPressActionChange = { action ->
                        val isPrivate = action is QuickButtonAction.LaunchApp &&
                            appList.any { it.isPrivateSpace && it.appKey == action.appKey }
                        if (!isPrivate) {
                            scope.launch { prefsRepository.setQuickButtonLongPressAction(action) }
                        }
                    },
                    onOpenAccessibilityDisclosure = {
                        showEditQuickButton = false
                        showAccessibilityDisclosure = true
                    },
                    onDismiss = { showEditQuickButton = false },
                )
            }
        }
    }

    if (showEditWidgets) {
        NiagaraBottomSheet(
            onDismiss = { showEditWidgets = false },
            sheetGesturesEnabled = false,
        ) {
            CompositionLocalProvider(LocalIconPackKey provides homePrefs.iconPackPackage) {
                EditWidgetsSheet(
                    activeWidgets = homePrefs.homeWidgets,
                    carouselHeight = WidgetCarouselHeight.fromId(homePrefs.widgetCarouselHeight),
                    monochromeTheme = homePrefs.widgetMonochromeTheme,
                    onMonochromeThemeChange = { enabled ->
                        scope.launch { prefsRepository.setWidgetMonochromeTheme(enabled) }
                    },
                    cornerRadiusDp = homePrefs.widgetCornerRadiusDp,
                    onCornerRadiusChange = { radiusDp ->
                        scope.launch { prefsRepository.setWidgetCornerRadiusDp(radiusDp) }
                    },
                    hostManager = widgetHostManager,
                    allApps = appList,
                    providers = widgetProviders,
                    isLoadingProviders = isLoadingWidgetProviders,
                    privateProfileSerials = widgetPrivateProfileSerials,
                    onHeightChange = { preset ->
                        scope.launch { prefsRepository.setWidgetCarouselHeight(preset.id) }
                    },
                    onReorder = viewModel::reorderHomeWidgets,
                    onReconfigure = { id -> widgetController?.reconfigureWidget(id) },
                    onRemove = viewModel::removeHomeWidget,
                    onAddWidget = { item -> widgetController?.addWidget(item) },
                    onDismiss = { showEditWidgets = false },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showHiddenApps) {
        HiddenAppsSheet(
            iconPackPackage = homePrefs.iconPackPackage,
            hiddenApps = hiddenApps,
            onShowApp = { app -> scope.launch { prefsRepository.setAppHidden(app.appKey, false) } },
            onDismiss = { showHiddenApps = false },
        )
    }

    if (showMindfulDelayAppsPicker) {
        NiagaraBottomSheet(
            onDismiss = { showMindfulDelayAppsPicker = false },
            sheetGesturesEnabled = false,
        ) {
            CompositionLocalProvider(LocalIconPackKey provides homePrefs.iconPackPackage) {
                val initialSelectedKeys = remember(showMindfulDelayAppsPicker, homePrefs.mindfulDelayAppKeys) {
                    homePrefs.mindfulDelayAppKeys
                }
                PickFavoriteAppsSheet(
                    allApps = appList,
                    initialSelectedKeys = initialSelectedKeys,
                    title = stringResource(R.string.mindful_delay_picker_title),
                    includePausedProfiles = true,
                    selectedFirst = true,
                    onSave = { selected ->
                        viewModel.saveMindfulDelayApps(selected)
                        showMindfulDelayAppsPicker = false
                    },
                    onDismiss = { showMindfulDelayAppsPicker = false },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showCalendarPicker && isCalendarGranted) {
        CalendarPickerSheet(
            calendars = calendars,
            hiddenCalendarIds = homePrefs.hiddenCalendarIds,
            onToggleCalendar = { calendarId, shown ->
                scope.launch { prefsRepository.setCalendarHidden(calendarId, hidden = !shown) }
            },
            onSetHiddenCalendarIds = { ids ->
                scope.launch { prefsRepository.setHiddenCalendarIds(ids) }
            },
            onDismiss = { showCalendarPicker = false },
        )
    }

    if (showIconPackDialog) {
        IconPackPickerSheet(
            selectedPackage = homePrefs.iconPackPackage,
            installedIconPacks = installedIconPacks,
            onSelect = { pkg ->
                scope.launch { prefsRepository.setIconPackPackage(pkg) }
                showIconPackDialog = false
            },
            onDismiss = { showIconPackDialog = false },
        )
    }

    if (showClockFontDialog) {
        ClockFontPickerSheet(
            selectedStyle = selectedClockStyle,
            selectedPresetId = homePrefs.clockFontPreset,
            selectedWeightId = homePrefs.clockFontWeight,
            customFontName = homePrefs.clockFontCustomName,
            appFontPreset = homePrefs.appFontPreset,
            appFontLabel = selectedAppFontLabel,
            appFontVersion = customAppFontVer,
            onSelectPreset = { preset ->
                scope.launch { prefsRepository.setClockFont(preset.id) }
            },
            onSelectCustom = {
                scope.launch {
                    prefsRepository.setClockFont(
                        ClockFontPreset.CUSTOM.id,
                        homePrefs.clockFontCustomName,
                    )
                }
            },
            onImportFont = {
                fontPickerLauncher.launch(
                    arrayOf("font/*", "application/octet-stream", "*/*"),
                )
            },
            onDismiss = { showClockFontDialog = false },
        )
    }

    if (showStandbyMetricsSheet) {
        NiagaraBottomSheet(onDismiss = { showStandbyMetricsSheet = false }) {
            HeaderSystemMetricsSheet(
                enabledMetrics = homePrefs.standbySystemMetrics,
                description = stringResource(R.string.standby_system_info_desc),
                onToggleMetric = { metric, enabled ->
                    val updated = if (enabled) {
                        homePrefs.standbySystemMetrics + metric
                    } else {
                        homePrefs.standbySystemMetrics - metric
                    }
                    scope.launch { prefsRepository.setStandbySystemMetrics(updated) }
                },
            )
        }
    }

    if (showSystemMetricsSheet) {
        NiagaraBottomSheet(onDismiss = { showSystemMetricsSheet = false }) {
            HeaderSystemMetricsSheet(
                enabledMetrics = homePrefs.headerSystemMetrics,
                onToggleMetric = { metric, enabled ->
                    val updated = if (enabled) {
                        SystemInfoMetric.entries.filter { it == metric || it in homePrefs.headerSystemMetrics }
                    } else {
                        homePrefs.headerSystemMetrics.filterNot { it == metric }
                    }
                    scope.launch { prefsRepository.setHeaderSystemMetrics(updated) }
                },
            )
        }
    }

    if (showAppFontDialog) {
        AppFontPickerSheet(
            selectedPresetId = homePrefs.appFontPreset,
            customFontName = homePrefs.appFontCustomName,
            customFontVersion = customAppFontVer,
            onSelectPreset = { preset ->
                scope.launch { prefsRepository.setAppFont(preset.id) }
            },
            onSelectCustom = {
                scope.launch {
                    prefsRepository.setAppFont(
                        AppFontPreset.CUSTOM.id,
                        homePrefs.appFontCustomName,
                    )
                }
            },
            onImportFont = {
                appFontPickerLauncher.launch(
                    arrayOf("font/*", "application/octet-stream", "*/*"),
                )
            },
            onDismiss = { showAppFontDialog = false },
        )
    }

    if (showInlineNotificationsDialog) {
        InlineNotificationsSheet(
            favorites = homePrefs.inlineNotificationsFavorites,
            folders = homePrefs.inlineNotificationsFolders,
            appList = homePrefs.inlineNotificationsAppList,
            onFavoritesChange = { enabled ->
                scope.launch { prefsRepository.setInlineNotificationsFavorites(enabled) }
            },
            onFoldersChange = { enabled ->
                scope.launch { prefsRepository.setInlineNotificationsFolders(enabled) }
            },
            onAppListChange = { enabled ->
                scope.launch { prefsRepository.setInlineNotificationsAppList(enabled) }
            },
            onDismiss = { showInlineNotificationsDialog = false },
        )
    }

    if (showBottomBarDialog) {
        BottomBarPickerSheet(
            selectedMode = selectedBottomBarMode,
            onSelect = { mode ->
                scope.launch { prefsRepository.setBottomBarMode(mode.id) }
                showBottomBarDialog = false
            },
            onDismiss = { showBottomBarDialog = false },
        )
    }

    if (showFavoritesDisplayModeDialog) {
        FavoritesDisplayModePickerSheet(
            selectedMode = homePrefs.resolvedFavoritesDisplayMode,
            onSelect = { mode ->
                scope.launch { prefsRepository.setFavoritesDisplayMode(mode) }
                showFavoritesDisplayModeDialog = false
            },
            onDismiss = { showFavoritesDisplayModeDialog = false },
        )
    }

    if (showDrawerDisplayModeDialog) {
        FavoritesDisplayModePickerSheet(
            title = stringResource(R.string.settings_drawer_display_mode),
            selectedMode = homePrefs.resolvedDrawerDisplayMode,
            onSelect = { mode ->
                scope.launch { prefsRepository.setDrawerDisplayMode(mode) }
                showDrawerDisplayModeDialog = false
            },
            onDismiss = { showDrawerDisplayModeDialog = false },
        )
    }

    if (showSearchDisplayModeDialog) {
        FavoritesDisplayModePickerSheet(
            title = stringResource(R.string.settings_search_display_mode),
            selectedMode = homePrefs.resolvedSearchDisplayMode,
            onSelect = { mode ->
                scope.launch { prefsRepository.setSearchDisplayMode(mode) }
                showSearchDisplayModeDialog = false
            },
            onDismiss = { showSearchDisplayModeDialog = false },
        )
    }

    if (showFavoritesSpacingDialog) {
        FavoritesSpacingPickerSheet(
            selectedSpacing = homePrefs.resolvedFavoritesSpacing,
            onSelect = { spacing ->
                scope.launch { prefsRepository.setFavoritesSpacing(spacing) }
                showFavoritesSpacingDialog = false
            },
            onDismiss = { showFavoritesSpacingDialog = false },
        )
    }

    if (showDrawerFoldersModeDialog) {
        DrawerFoldersModePickerSheet(
            selectedMode = homePrefs.resolvedDrawerFoldersMode,
            onSelect = { mode ->
                scope.launch { prefsRepository.setDrawerFoldersMode(mode) }
                showDrawerFoldersModeDialog = false
            },
            onDismiss = { showDrawerFoldersModeDialog = false },
        )
    }

    if (showFolderIconStyleDialog) {
        FolderIconStylePickerSheet(
            selectedStyle = homePrefs.resolvedFolderIconStyle,
            onSelect = { style ->
                scope.launch { prefsRepository.setFolderIconStyle(style) }
                showFolderIconStyleDialog = false
            },
            onDismiss = { showFolderIconStyleDialog = false },
        )
    }

    if (showFolderOpenStyleDialog) {
        FolderOpenStylePickerSheet(
            selectedStyle = homePrefs.resolvedFolderOpenStyle,
            onSelect = { style ->
                scope.launch { prefsRepository.setFolderOpenStyle(style) }
                showFolderOpenStyleDialog = false
            },
            onDismiss = { showFolderOpenStyleDialog = false },
        )
    }

    if (showNotificationBadgeStyleDialog) {
        NotificationBadgeStylePickerSheet(
            selectedStyle = homePrefs.resolvedNotificationBadgeStyle,
            onSelect = { style ->
                scope.launch { prefsRepository.setNotificationBadgeStyle(style) }
                showNotificationBadgeStyleDialog = false
            },
            onDismiss = { showNotificationBadgeStyleDialog = false },
        )
    }

    if (showThemeDialog) {
        ThemePickerSheet(
            selectedMode = themeMode,
            onSelect = { mode ->
                scope.launch { prefsRepository.setThemeMode(mode) }
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false },
        )
    }

    editingNightDimTime?.let { target ->
        val initialMinutes = when (target) {
            NightDimTimeTarget.START -> homePrefs.wallpaperNightDimStartMinutes
            NightDimTimeTarget.END -> homePrefs.wallpaperNightDimEndMinutes
        }
        val titleRes = when (target) {
            NightDimTimeTarget.START -> R.string.settings_wallpaper_night_dim_start
            NightDimTimeTarget.END -> R.string.settings_wallpaper_night_dim_end
        }
        val use24h = remember(selectedClockFormat, context) {
            selectedClockFormat.is24Hour(context)
        }
        ScheduleTimePickerDialog(
            initialHour = initialMinutes / 60,
            initialMinute = initialMinutes % 60,
            use24h = use24h,
            title = stringResource(titleRes),
            onDismiss = { editingNightDimTime = null },
            onTimeSelected = { hour, minute ->
                val minutes = hour * 60 + minute
                scope.launch {
                    when (target) {
                        NightDimTimeTarget.START -> prefsRepository.setWallpaperNightDimStartMinutes(minutes)
                        NightDimTimeTarget.END -> prefsRepository.setWallpaperNightDimEndMinutes(minutes)
                    }
                }
            },
        )
    }

    if (showSearchEngineDialog) {
        SearchEnginePickerSheet(
            selectedEngine = selectedWebSearchEngine,
            onSelect = { engine ->
                scope.launch { prefsRepository.setWebSearchEngine(engine.id) }
                showSearchEngineDialog = false
            },
            onDismiss = { showSearchEngineDialog = false },
        )
    }

    if (showAssistantSearchEngineDialog) {
        AssistantSearchEnginePickerSheet(
            selectedEngine = selectedAssistantSearchEngine,
            onSelect = { engine ->
                scope.launch { prefsRepository.setAssistantSearchEngine(engine.id) }
                showAssistantSearchEngineDialog = false
            },
            onDismiss = { showAssistantSearchEngineDialog = false },
        )
    }

    val activeSwipeDirection = editingSwipeDirection
    if (activeSwipeDirection != null) {
        NiagaraBottomSheet(onDismiss = { editingSwipeDirection = null }) {
            CompositionLocalProvider(LocalIconPackKey provides homePrefs.iconPackPackage) {
                QuickButtonActionPickerContent(
                    title = stringResource(homeSwipeTitleRes(activeSwipeDirection)),
                    selectedAction = homePrefs.resolvedSwipe(activeSwipeDirection),
                    includeEditQuickButton = false,
                    // Private Space apps are never persisted (gesture bindings live in prefs).
                    apps = appList.filterNot { it.isPrivateSpace },
                    onBack = null,
                    onSelect = { chosen ->
                        scope.launch { prefsRepository.setHomeSwipeAction(activeSwipeDirection, chosen) }
                        editingSwipeDirection = null
                        if (chosen.requiresAccessibility && !isAccessibilityEnabled) {
                            showAccessibilityDisclosure = true
                        }
                    },
                )
            }
        }
    }

    if (showAssistantAppPicker) {
        AssistantProviderPickerSheet(
            selectedEngine = selectedAssistantSearchEngine,
            selectedCustomAppKey = homePrefs.assistantAppKey,
            apps = appList,
            onSelectProvider = { engine ->
                scope.launch {
                    prefsRepository.setAssistantSearchEngine(engine.id)
                    prefsRepository.setAssistantAppKey(null)
                }
                showAssistantAppPicker = false
            },
            onSelectOtherApp = {
                showAssistantAppPicker = false
                showAssistantOtherAppPicker = true
            },
            onDismiss = { showAssistantAppPicker = false },
        )
    }

    if (showAssistantOtherAppPicker) {
        NiagaraBottomSheet(onDismiss = { showAssistantOtherAppPicker = false }) {
            CompositionLocalProvider(LocalIconPackKey provides homePrefs.iconPackPackage) {
                DefaultAppPickerSheet(
                    title = stringResource(R.string.settings_assistant_app),
                    selectedAppKey = homePrefs.assistantAppKey,
                    apps = appList.filterNot { it.isPrivateSpace },
                    onSelect = { selectedKey ->
                        val isPrivate = selectedKey != null &&
                            appList.any { it.isPrivateSpace && it.appKey == selectedKey }
                        if (!isPrivate) {
                            scope.launch { prefsRepository.setAssistantAppKey(selectedKey) }
                        }
                        showAssistantOtherAppPicker = false
                    },
                )
            }
        }
    }

    if (showCalendarAppPicker) {
        NiagaraBottomSheet(onDismiss = { showCalendarAppPicker = false }) {
            CompositionLocalProvider(LocalIconPackKey provides homePrefs.iconPackPackage) {
                DefaultAppPickerSheet(
                    title = stringResource(R.string.settings_calendar_app),
                    selectedAppKey = homePrefs.calendarAppKey,
                    apps = appList.filterNot { it.isPrivateSpace },
                    onSelect = { selectedKey ->
                        val isPrivate = selectedKey != null &&
                            appList.any { it.isPrivateSpace && it.appKey == selectedKey }
                        if (!isPrivate) {
                            scope.launch { prefsRepository.setCalendarAppKey(selectedKey) }
                        }
                        showCalendarAppPicker = false
                    },
                )
            }
        }
    }

    if (showWeatherTempUnitDialog) {
        WeatherTempUnitPickerSheet(
            selectedUnit = homePrefs.resolvedWeatherTempUnit,
            onSelect = { unit ->
                scope.launch { prefsRepository.setWeatherTempUnit(unit) }
                showWeatherTempUnitDialog = false
            },
            onDismiss = { showWeatherTempUnitDialog = false },
        )
    }

    if (showWeatherAppPicker) {
        NiagaraBottomSheet(onDismiss = { showWeatherAppPicker = false }) {
            CompositionLocalProvider(LocalIconPackKey provides homePrefs.iconPackPackage) {
                DefaultAppPickerSheet(
                    title = stringResource(R.string.settings_weather_app),
                    selectedAppKey = homePrefs.weatherAppKey,
                    apps = appList.filterNot { it.isPrivateSpace },
                    onSelect = { selectedKey ->
                        val isPrivate = selectedKey != null &&
                            appList.any { it.isPrivateSpace && it.appKey == selectedKey }
                        if (!isPrivate) {
                            scope.launch { prefsRepository.setWeatherAppKey(selectedKey) }
                        }
                        showWeatherAppPicker = false
                    },
                )
            }
        }
    }

    if (showLanguageDialog) {
        LanguagePickerSheet(
            selectedTag = appLanguageTag,
            systemLabel = languageSystemLabel,
            languageTags = languageTags,
            onSelect = applyLanguage,
            onDismiss = { showLanguageDialog = false },
        )
    }

    if (showExportBackup) {
        ExportBackupDialog(
            includeTodos = exportIncludeTodos,
            onIncludeTodosChange = { exportIncludeTodos = it },
            onConfirm = {
                showExportBackup = false
                exportLauncher.launch("openlauncher-backup-${LocalDate.now()}.json")
            },
            onDismiss = { showExportBackup = false },
        )
    }

    pendingRestore?.let { backup ->
        val folderFallbackName = stringResource(R.string.folder_default_name)
        RestoreBackupDialog(
            replacesTodos = backup.todos != null,
            onConfirm = {
                pendingRestore = null
                scope.launch {
                    val plan = runCatching { backupRepository.restore(backup, folderFallbackName) }
                        .getOrElse {
                            context.showToast(resources.getString(R.string.backup_restore_failed))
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
                    plan.language?.let(applyLanguage)
                }
            },
            onDismiss = { pendingRestore = null },
        )
    }

    if (showAccessibilityDisclosure) {
        AccessibilityDisclosureDialog(
            onConfirm = {
                showAccessibilityDisclosure = false
                ScreenLockAccessibilityService.openSettings(context)
            },
            onDismiss = { showAccessibilityDisclosure = false },
        )
    }

    if (showSupportSheet) {
        SupportOpenLauncherSheet(
            onOpenSupportPage = {
                showSupportSheet = false
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(PROJECT_SUPPORT_URL))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            },
            onDismiss = { showSupportSheet = false },
        )
    }

    if (showSearchFilesSheet) {
        SearchFilesSheet(
            folders = searchFileFolders,
            maxFolders = MAX_SEARCH_FILE_FOLDERS,
            onAddFolder = {
                runCatching { searchFolderPickerLauncher.launch(null) }
                    .onFailure {
                        context.showToast(resources.getString(R.string.settings_search_files_add_failed))
                    }
            },
            onRemoveFolder = { uri -> viewModel.removeSearchFileFolder(uri) },
            onDismiss = { showSearchFilesSheet = false },
        )
    }
}

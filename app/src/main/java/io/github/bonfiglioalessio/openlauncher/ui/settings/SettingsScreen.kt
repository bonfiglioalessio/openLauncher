package io.github.bonfiglioalessio.openlauncher.ui.settings

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import io.github.bonfiglioalessio.openlauncher.data.backup.BackupReadResult
import io.github.bonfiglioalessio.openlauncher.data.backup.LauncherBackup
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_TEXT_SCALE_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_TEXT_SCALE_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChip
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipAction
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.widget.WidgetProviderItem
import io.github.bonfiglioalessio.openlauncher.service.MediaNotificationListener
import io.github.bonfiglioalessio.openlauncher.service.ScreenLockAccessibilityService
import io.github.bonfiglioalessio.openlauncher.ui.components.AccessibilityDisclosureDialog
import io.github.bonfiglioalessio.openlauncher.ui.components.LocalIconPackKey
import io.github.bonfiglioalessio.openlauncher.ui.components.NiagaraBottomSheet
import io.github.bonfiglioalessio.openlauncher.ui.home.EditFavoritesSheet
import io.github.bonfiglioalessio.openlauncher.ui.home.EditQuickChipsSheet
import io.github.bonfiglioalessio.openlauncher.ui.home.EditWidgetsSheet
import io.github.bonfiglioalessio.openlauncher.ui.home.widgetHeightLabelRes
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeDarkText
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalSheetColors
import io.github.bonfiglioalessio.openlauncher.util.AppLocale
import io.github.bonfiglioalessio.openlauncher.util.BUILTIN_OUTLINE_ICON_PACK
import io.github.bonfiglioalessio.openlauncher.util.BottomBarMode
import io.github.bonfiglioalessio.openlauncher.util.ClockFontPreset
import io.github.bonfiglioalessio.openlauncher.util.ClockFormat
import io.github.bonfiglioalessio.openlauncher.util.ClockStyle
import io.github.bonfiglioalessio.openlauncher.util.HomeSwipeAction
import io.github.bonfiglioalessio.openlauncher.util.HorizontalSwipeDirection
import io.github.bonfiglioalessio.openlauncher.util.IconPackInfo
import io.github.bonfiglioalessio.openlauncher.util.IconPackManager
import io.github.bonfiglioalessio.openlauncher.util.WebSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.importCustomFont
import io.github.bonfiglioalessio.openlauncher.util.openAppInfo
import io.github.bonfiglioalessio.openlauncher.util.openDefaultLauncherSettings
import io.github.bonfiglioalessio.openlauncher.util.resolveClockFontSpec
import io.github.bonfiglioalessio.openlauncher.util.resolveHomeSwipeAction
import io.github.bonfiglioalessio.openlauncher.util.showToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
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
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val folderAppsByFolderId by viewModel.folderAppsByFolderId.collectAsStateWithLifecycle()
    val homeShortcuts by viewModel.homeShortcuts.collectAsStateWithLifecycle()
    val appList by viewModel.appList.collectAsStateWithLifecycle()
    val hiddenApps by viewModel.hiddenApps.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    var showEditFavorites by remember { mutableStateOf(false) }
    var showEditQuickChips by remember { mutableStateOf(false) }
    var showEditWidgets by remember { mutableStateOf(false) }
    var widgetProviders by remember { mutableStateOf<List<WidgetProviderItem>>(emptyList()) }
    var widgetPrivateProfileSerials by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var isLoadingWidgetProviders by remember { mutableStateOf(false) }
    var showHiddenApps by remember { mutableStateOf(false) }
    var showIconPackDialog by remember { mutableStateOf(false) }
    var showClockStyleDialog by remember { mutableStateOf(false) }
    var showClockFormatDialog by remember { mutableStateOf(false) }
    var showClockFontDialog by remember { mutableStateOf(false) }
    var showBottomBarDialog by remember { mutableStateOf(false) }
    var showSearchEngineDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showFavoritesDisplayModeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAccessibilityDisclosure by remember { mutableStateOf(false) }
    var editingSwipeDirection by remember { mutableStateOf<HorizontalSwipeDirection?>(null) }

    var textScaleSlider by remember(homePrefs.textSizeScale) {
        mutableFloatStateOf(homePrefs.textSizeScale)
    }
    var homeTextSpSlider by remember(homePrefs.homeTextSizeSp) {
        mutableFloatStateOf(homePrefs.homeTextSizeSp.toFloat())
    }
    var drawerTextSpSlider by remember(homePrefs.drawerTextSizeSp) {
        mutableFloatStateOf(homePrefs.drawerTextSizeSp.toFloat())
    }
    var alphabetPosSlider by remember(homePrefs.alphabetRailPositionPercent) {
        mutableFloatStateOf(homePrefs.alphabetRailPositionPercent.toFloat())
    }
    var wallpaperDimSlider by remember(homePrefs.wallpaperDimPercent) {
        mutableFloatStateOf(homePrefs.wallpaperDimPercent.toFloat())
    }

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
    var isAccessibilityEnabled by remember {
        mutableStateOf(ScreenLockAccessibilityService.isEnabled(context))
    }
    val calendarPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        isCalendarGranted = granted
        if (!granted) {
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
    val currentClockFontSpec = remember(homePrefs.clockFontPreset, homePrefs.clockFontCustomName) {
        resolveClockFontSpec(context, homePrefs.clockFontPreset)
    }
    val customClockFontLabel = stringResource(R.string.clock_font_custom)
    val selectedClockFontLabel = remember(
        homePrefs.clockFontPreset,
        homePrefs.clockFontCustomName,
        customClockFontLabel,
    ) {
        val preset = ClockFontPreset.fromId(homePrefs.clockFontPreset)
        if (preset == ClockFontPreset.CUSTOM) {
            homePrefs.clockFontCustomName ?: customClockFontLabel
        } else {
            preset.label
        }
    }
    val selectedBottomBarMode = remember(homePrefs.bottomBarMode) {
        BottomBarMode.fromId(homePrefs.bottomBarMode)
    }
    val selectedWebSearchEngine = remember(homePrefs.webSearchEngine) {
        WebSearchEngine.fromId(homePrefs.webSearchEngine)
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
    val resolvedSwipeRight = remember(homePrefs.swipeRightAction, homePrefs.leftHandMode) {
        resolveHomeSwipeAction(
            direction = HorizontalSwipeDirection.RIGHT,
            configured = HomeSwipeAction.fromStorageValue(homePrefs.swipeRightAction),
            leftHandMode = homePrefs.leftHandMode,
        )
    }
    val resolvedSwipeLeft = remember(homePrefs.swipeLeftAction, homePrefs.leftHandMode) {
        resolveHomeSwipeAction(
            direction = HorizontalSwipeDirection.LEFT,
            configured = HomeSwipeAction.fromStorageValue(homePrefs.swipeLeftAction),
            leftHandMode = homePrefs.leftHandMode,
        )
    }
    val swipeOffLabel = stringResource(R.string.settings_off)
    val swipeAllAppsLabel = stringResource(R.string.swipe_action_all_apps)
    val formatSwipeSubtitle: (HomeSwipeAction) -> String = { action ->
        when (action) {
            HomeSwipeAction.None,
            HomeSwipeAction.Default -> swipeOffLabel
            HomeSwipeAction.AllApps -> swipeAllAppsLabel
            is HomeSwipeAction.LaunchApp -> {
                appList.firstOrNull { it.appKey == action.appKey }?.appLabel
                    ?: action.appKey.substringBefore('|')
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
                    showClockFontDialog = false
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

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isNotifAccessEnabled = MediaNotificationListener.isEnabled(context)
                isCalendarGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_CALENDAR,
                ) == PackageManager.PERMISSION_GRANTED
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
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.action_back),
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            SectionHeader(stringResource(R.string.settings_section_favorites))
            val homeItemsCount = favorites.size + folders.size + homeShortcuts.size
            SettingsAction(
                title = stringResource(R.string.settings_manage_favorites),
                subtitle = pluralStringResource(
                    R.plurals.settings_favorites_count,
                    homeItemsCount,
                    homeItemsCount,
                ),
                onClick = { showEditFavorites = true },
            )
            val favoritesDisplayMode = homePrefs.resolvedFavoritesDisplayMode
            SettingsAction(
                title = stringResource(R.string.settings_favorites_display_mode),
                subtitle = favoritesDisplayModeLabel(favoritesDisplayMode),
                onClick = { showFavoritesDisplayModeDialog = true },
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            SectionHeader(stringResource(R.string.settings_section_drawer))
            SettingsAction(
                title = stringResource(R.string.settings_hidden_apps),
                subtitle = if (hiddenApps.isEmpty()) {
                    stringResource(R.string.settings_hidden_apps_none)
                } else {
                    pluralStringResource(
                        R.plurals.settings_hidden_apps_count,
                        hiddenApps.size,
                        hiddenApps.size,
                    )
                },
                onClick = { showHiddenApps = true },
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            SectionHeader(stringResource(R.string.settings_section_appearance))

            SettingsAction(
                title = stringResource(R.string.settings_theme),
                subtitle = themeModeLabel(themeMode),
                onClick = { showThemeDialog = true },
            )

            SettingsToggle(
                title = stringResource(R.string.settings_hide_status_bar),
                subtitle = stringResource(R.string.settings_hide_status_bar_desc),
                checked = homePrefs.hideStatusBar,
                onCheckedChange = { scope.launch { prefsRepository.setHideStatusBar(it) } },
            )
            SettingsToggle(
                title = stringResource(R.string.settings_hide_nav_bar),
                subtitle = stringResource(R.string.settings_hide_nav_bar_desc),
                checked = homePrefs.hideNavBar,
                onCheckedChange = { scope.launch { prefsRepository.setHideNavBar(it) } },
            )
            SettingsToggle(
                title = stringResource(R.string.settings_left_hand_mode),
                subtitle = stringResource(R.string.settings_left_hand_mode_desc),
                checked = homePrefs.leftHandMode,
                onCheckedChange = { scope.launch { prefsRepository.setLeftHandMode(it) } },
            )
            SettingsToggle(
                title = stringResource(R.string.settings_alphabet_both_sides),
                subtitle = stringResource(R.string.settings_alphabet_both_sides_desc),
                checked = homePrefs.alphabetOnBothSides,
                onCheckedChange = { scope.launch { prefsRepository.setAlphabetOnBothSides(it) } },
            )
            SettingsToggle(
                title = stringResource(R.string.settings_show_alphabet_home),
                subtitle = stringResource(R.string.settings_show_alphabet_home_desc),
                checked = homePrefs.showAlphabetOnHome,
                onCheckedChange = { scope.launch { prefsRepository.setShowAlphabetOnHome(it) } },
            )
            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)) {
                val posRounded = alphabetPosSlider.roundToInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.settings_alphabet_position),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = "$posRounded%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(R.string.settings_alphabet_position_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = alphabetPosSlider,
                    onValueChange = { alphabetPosSlider = it },
                    onValueChangeFinished = {
                        scope.launch {
                            prefsRepository.setAlphabetRailPositionPercent(alphabetPosSlider.roundToInt())
                        }
                    },
                    valueRange = 0f..100f,
                    steps = 19,
                )
            }
            SettingsToggle(
                title = stringResource(R.string.settings_media_widget),
                subtitle = stringResource(R.string.settings_media_widget_desc),
                checked = homePrefs.showMediaWidget,
                onCheckedChange = { scope.launch { prefsRepository.setShowMediaWidget(it) } },
            )
            SettingsAction(
                title = stringResource(R.string.settings_bottom_bar),
                subtitle = when (selectedBottomBarMode) {
                    BottomBarMode.NONE -> stringResource(R.string.bottom_bar_off)
                    BottomBarMode.SEARCH -> stringResource(R.string.bottom_bar_search)
                    BottomBarMode.GEMINI -> stringResource(R.string.bottom_bar_gemini)
                },
                onClick = { showBottomBarDialog = true },
            )
            SettingsAction(
                title = stringResource(R.string.settings_web_search_engine),
                subtitle = selectedWebSearchEngine.label,
                onClick = { showSearchEngineDialog = true },
            )
            SettingsToggle(
                title = stringResource(R.string.settings_search_contacts),
                subtitle = stringResource(
                    if (homePrefs.searchContacts && !isContactsGranted) {
                        R.string.settings_search_contacts_needs_permission
                    } else {
                        R.string.settings_search_contacts_desc
                    }
                ),
                checked = homePrefs.searchContacts && isContactsGranted,
                onCheckedChange = { enabled ->
                    if (enabled && !isContactsGranted) {
                        contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                    } else {
                        scope.launch { prefsRepository.setSearchContacts(enabled) }
                    }
                },
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            SectionHeader(stringResource(R.string.settings_section_notifications))
            SettingsToggle(
                title = stringResource(R.string.settings_notif_badges),
                subtitle = stringResource(R.string.settings_notif_badges_desc),
                checked = homePrefs.showNotificationPreviews,
                onCheckedChange = { scope.launch { prefsRepository.setShowNotificationPreviews(it) } },
            )
            Column(modifier = Modifier.padding(top = 12.dp, bottom = 2.dp, start = 4.dp, end = 4.dp)) {
                Text(
                    text = stringResource(R.string.settings_inline_notif_where),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = stringResource(R.string.settings_inline_notif_where_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SettingsToggle(
                title = stringResource(R.string.settings_inline_notif_favorites),
                subtitle = stringResource(R.string.settings_inline_notif_favorites_desc),
                checked = homePrefs.inlineNotificationsFavorites,
                onCheckedChange = { scope.launch { prefsRepository.setInlineNotificationsFavorites(it) } },
            )
            SettingsToggle(
                title = stringResource(R.string.settings_inline_notif_folders),
                subtitle = stringResource(R.string.settings_inline_notif_folders_desc),
                checked = homePrefs.inlineNotificationsFolders,
                onCheckedChange = { scope.launch { prefsRepository.setInlineNotificationsFolders(it) } },
            )
            SettingsToggle(
                title = stringResource(R.string.settings_inline_notif_app_list),
                subtitle = stringResource(R.string.settings_inline_notif_app_list_desc),
                checked = homePrefs.inlineNotificationsAppList,
                onCheckedChange = { scope.launch { prefsRepository.setInlineNotificationsAppList(it) } },
            )
            val hasHubChip = homePrefs.showQuickChips &&
                homePrefs.quickChips.any { it == QuickChip.Action(QuickChipAction.HUB) }
            val needsNotifAccess = homePrefs.showMediaWidget || homePrefs.showNotificationPreviews ||
                hasHubChip || homePrefs.anyInlineNotifications
            if (needsNotifAccess && !isNotifAccessEnabled) {
                SettingsAction(
                    title = stringResource(R.string.settings_enable_notif_access),
                    subtitle = stringResource(R.string.settings_enable_notif_access_hub_desc),
                    onClick = { MediaNotificationListener.openSettings(context) },
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            SectionHeader(stringResource(R.string.settings_section_home_widgets))
            SettingsToggle(
                title = stringResource(R.string.settings_show_home_widgets),
                subtitle = stringResource(R.string.settings_show_home_widgets_desc),
                checked = homePrefs.showHomeWidgets,
                onCheckedChange = { scope.launch { prefsRepository.setShowHomeWidgets(it) } },
            )
            val carouselHeightPreset = WidgetCarouselHeight.fromId(homePrefs.widgetCarouselHeight)
            val carouselHeightLabel = stringResource(widgetHeightLabelRes(carouselHeightPreset))
            SettingsAction(
                title = stringResource(R.string.settings_widget_carousel),
                subtitle = if (homePrefs.homeWidgets.isEmpty()) {
                    stringResource(R.string.settings_widget_carousel_empty)
                } else {
                    pluralStringResource(
                        R.plurals.settings_widget_carousel_summary,
                        homePrefs.homeWidgets.size,
                        homePrefs.homeWidgets.size,
                        carouselHeightLabel,
                    )
                },
                onClick = { showEditWidgets = true },
            )
            SettingsAction(
                title = stringResource(R.string.settings_quick_chips_title),
                subtitle = if (!homePrefs.showQuickChips) {
                    stringResource(R.string.settings_off)
                } else {
                    pluralStringResource(
                        R.plurals.settings_quick_chips_on_summary,
                        homePrefs.quickChips.size,
                        homePrefs.quickChips.size,
                    )
                },
                onClick = { showEditQuickChips = true },
            )
            SettingsAction(
                title = stringResource(R.string.settings_calendar_access),
                subtitle = stringResource(
                    if (isCalendarGranted) R.string.settings_calendar_granted else R.string.settings_calendar_not_granted
                ),
                onClick = {
                    if (!isCalendarGranted) {
                        calendarPermLauncher.launch(Manifest.permission.READ_CALENDAR)
                    }
                },
            )
            SettingsAction(
                title = stringResource(R.string.settings_icon_pack),
                subtitle = selectedPackLabel,
                onClick = { showIconPackDialog = true },
            )
            SettingsAction(
                title = stringResource(R.string.settings_clock_style),
                subtitle = stringResource(selectedClockStyle.labelRes),
                onClick = { showClockStyleDialog = true },
            )
            SettingsAction(
                title = stringResource(R.string.settings_clock_format),
                subtitle = stringResource(ClockFormat.fromId(homePrefs.clockFormat).labelRes),
                onClick = { showClockFormatDialog = true },
            )
            SettingsAction(
                title = stringResource(R.string.settings_clock_font),
                subtitle = selectedClockFontLabel,
                onClick = { showClockFontDialog = true },
            )

            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.settings_text_size),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = "${(textScaleSlider * 100).roundToInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Slider(
                    value = textScaleSlider,
                    onValueChange = { textScaleSlider = it },
                    onValueChangeFinished = {
                        scope.launch {
                            prefsRepository.setTextSizeScale((textScaleSlider * 100).roundToInt())
                        }
                    },
                    valueRange = MIN_TEXT_SCALE_PERCENT / 100f..MAX_TEXT_SCALE_PERCENT / 100f,
                    steps = (MAX_TEXT_SCALE_PERCENT - MIN_TEXT_SCALE_PERCENT) / 5 - 1,
                )
            }

            SettingsToggle(
                title = stringResource(R.string.settings_separate_text_sizes),
                subtitle = stringResource(R.string.settings_separate_text_sizes_desc),
                checked = homePrefs.separateTextSizes,
                onCheckedChange = { scope.launch { prefsRepository.setSeparateTextSizes(it) } },
            )
            if (homePrefs.separateTextSizes) {
                TextSizeSpSlider(
                    title = stringResource(R.string.settings_home_text_size),
                    value = homeTextSpSlider,
                    onValueChange = { homeTextSpSlider = it },
                    onValueChangeFinished = {
                        scope.launch { prefsRepository.setHomeTextSizeSp(homeTextSpSlider.roundToInt()) }
                    },
                )
                TextSizeSpSlider(
                    title = stringResource(R.string.settings_drawer_text_size),
                    value = drawerTextSpSlider,
                    onValueChange = { drawerTextSpSlider = it },
                    onValueChangeFinished = {
                        scope.launch { prefsRepository.setDrawerTextSizeSp(drawerTextSpSlider.roundToInt()) }
                    },
                )
            }

            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)) {
                val dimRounded = wallpaperDimSlider.roundToInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.settings_wallpaper_dim),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = if (dimRounded == 0) stringResource(R.string.settings_off) else "$dimRounded%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(R.string.settings_wallpaper_dim_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = wallpaperDimSlider,
                    onValueChange = { wallpaperDimSlider = it },
                    onValueChangeFinished = {
                        scope.launch {
                            prefsRepository.setWallpaperDimPercent(wallpaperDimSlider.roundToInt())
                        }
                    },
                    valueRange = 0f..70f,
                    steps = 13,
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            SectionHeader(stringResource(R.string.settings_section_gestures))
            SettingsAction(
                title = stringResource(R.string.settings_swipe_right),
                subtitle = formatSwipeSubtitle(resolvedSwipeRight),
                onClick = { editingSwipeDirection = HorizontalSwipeDirection.RIGHT },
            )
            SettingsAction(
                title = stringResource(R.string.settings_swipe_left),
                subtitle = formatSwipeSubtitle(resolvedSwipeLeft),
                onClick = { editingSwipeDirection = HorizontalSwipeDirection.LEFT },
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                SettingsToggle(
                    title = stringResource(R.string.settings_double_tap_lock),
                    subtitle = stringResource(R.string.settings_double_tap_lock_desc),
                    checked = homePrefs.doubleTapToLock,
                    onCheckedChange = { enabled ->
                        scope.launch { prefsRepository.setDoubleTapToLock(enabled) }
                        if (enabled && !isAccessibilityEnabled) {
                            showAccessibilityDisclosure = true
                        }
                    },
                )
                if (homePrefs.doubleTapToLock && !isAccessibilityEnabled) {
                    SettingsAction(
                        title = stringResource(R.string.settings_enable_accessibility),
                        subtitle = stringResource(R.string.settings_enable_accessibility_desc),
                        onClick = { showAccessibilityDisclosure = true },
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            SectionHeader(stringResource(R.string.settings_section_backup))
            SettingsAction(
                title = stringResource(R.string.settings_backup_export),
                subtitle = stringResource(R.string.settings_backup_export_desc),
                onClick = { showExportBackup = true },
            )
            SettingsAction(
                title = stringResource(R.string.settings_backup_import),
                subtitle = stringResource(R.string.settings_backup_import_desc),
                // Some file managers label .json files as plain text or binary.
                onClick = {
                    importLauncher.launch(
                        arrayOf("application/json", "text/plain", "application/octet-stream"),
                    )
                },
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            SectionHeader(stringResource(R.string.settings_section_system))
            SettingsAction(
                title = stringResource(R.string.settings_refresh_apps),
                subtitle = stringResource(R.string.settings_refresh_apps_desc),
                onClick = {
                    scope.launch {
                        val count = viewModel.refreshAppsAndClearIconCache()
                        context.showToast(resources.getString(R.string.toast_apps_refreshed, count))
                    }
                },
            )
            SettingsAction(
                title = stringResource(R.string.settings_default_launcher),
                subtitle = stringResource(R.string.settings_default_launcher_desc),
                onClick = { context.openDefaultLauncherSettings() },
            )
            SettingsAction(
                title = stringResource(R.string.settings_language),
                subtitle = selectedLanguageLabel,
                onClick = { showLanguageDialog = true },
            )

            val appVersion = remember(context) {
                runCatching {
                    context.packageManager.getPackageInfo(context.packageName, 0).versionName
                }.getOrNull().orEmpty().ifBlank { "1.0.0" }
            }
            Spacer(modifier = Modifier.height(28.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
            Spacer(modifier = Modifier.height(20.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(
                        R.string.settings_footer_version,
                        stringResource(R.string.app_name),
                        appVersion,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.settings_footer_license),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.settings_footer_repo),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clickable {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://github.com/bonfiglioalessio/openLauncher"),
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Text(
                    text = stringResource(R.string.settings_footer_privacy),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clickable {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://bonfiglioalessio.github.io/openLauncher/privacy-policy.html"),
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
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
                    folders = folders,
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

    if (showClockStyleDialog) {
        ClockStylePickerSheet(
            selectedStyleId = homePrefs.clockStyle,
            currentClockFontSpec = currentClockFontSpec,
            clockFontPreset = homePrefs.clockFontPreset,
            clockFontCustomName = homePrefs.clockFontCustomName,
            onSelect = { style ->
                scope.launch { prefsRepository.setClockStyle(style.id) }
                showClockStyleDialog = false
            },
            onDismiss = { showClockStyleDialog = false },
        )
    }

    if (showClockFormatDialog) {
        ClockFormatPickerSheet(
            selectedFormatId = homePrefs.clockFormat,
            onSelect = { format ->
                scope.launch { prefsRepository.setClockFormat(format.id) }
                showClockFormatDialog = false
            },
            onDismiss = { showClockFormatDialog = false },
        )
    }

    if (showClockFontDialog) {
        ClockFontPickerSheet(
            selectedPresetId = homePrefs.clockFontPreset,
            customFontName = homePrefs.clockFontCustomName,
            selectedClockStyle = selectedClockStyle,
            onSelectPreset = { preset ->
                scope.launch { prefsRepository.setClockFont(preset.id) }
                showClockFontDialog = false
            },
            onSelectCustom = {
                scope.launch {
                    prefsRepository.setClockFont(
                        ClockFontPreset.CUSTOM.id,
                        homePrefs.clockFontCustomName,
                    )
                }
                showClockFontDialog = false
            },
            onImportFont = {
                fontPickerLauncher.launch(
                    arrayOf("font/*", "application/octet-stream", "*/*"),
                )
            },
            onDismiss = { showClockFontDialog = false },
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

    val activeSwipeDirection = editingSwipeDirection
    if (activeSwipeDirection != null) {
        val sheetTitle = when (activeSwipeDirection) {
            HorizontalSwipeDirection.RIGHT -> stringResource(R.string.settings_swipe_right)
            HorizontalSwipeDirection.LEFT -> stringResource(R.string.settings_swipe_left)
        }
        val currentSelection = when (activeSwipeDirection) {
            HorizontalSwipeDirection.RIGHT -> resolvedSwipeRight
            HorizontalSwipeDirection.LEFT -> resolvedSwipeLeft
        }
        NiagaraBottomSheet(onDismiss = { editingSwipeDirection = null }) {
            CompositionLocalProvider(LocalIconPackKey provides homePrefs.iconPackPackage) {
                SwipeActionPickerSheet(
                    title = sheetTitle,
                    selectedAction = currentSelection,
                    // Private Space apps are never persisted (gesture bindings live in prefs).
                    apps = appList.filterNot { it.isPrivateSpace },
                    onSelect = { chosen ->
                        scope.launch {
                            when (activeSwipeDirection) {
                                HorizontalSwipeDirection.RIGHT -> prefsRepository.setSwipeRightAction(chosen)
                                HorizontalSwipeDirection.LEFT -> prefsRepository.setSwipeLeftAction(chosen)
                            }
                        }
                        editingSwipeDirection = null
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
}

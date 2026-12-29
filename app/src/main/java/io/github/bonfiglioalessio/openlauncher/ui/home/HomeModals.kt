package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.bonfiglioalessio.openlauncher.LocalShortcutActionController
import io.github.bonfiglioalessio.openlauncher.LocalWidgetActionController
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.calendar.CalendarEvent
import io.github.bonfiglioalessio.openlauncher.data.calendar.countShownCalendars
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderOpenStyle
import io.github.bonfiglioalessio.openlauncher.data.model.FolderPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_OVERLAY_WIDGETS
import io.github.bonfiglioalessio.openlauncher.data.model.SearchShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.notification.AppNotificationPreview
import io.github.bonfiglioalessio.openlauncher.data.notification.HubNotificationItem
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationPreviewStore
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.SystemInfoMetric
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.SystemInfoSnapshot
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherSnapshot
import io.github.bonfiglioalessio.openlauncher.data.widget.WidgetProviderItem
import io.github.bonfiglioalessio.openlauncher.data.widget.filterWidgetProviders
import io.github.bonfiglioalessio.openlauncher.data.widget.groupWidgetProvidersByApp
import io.github.bonfiglioalessio.openlauncher.data.widget.readSystemWidgetCornerRadiusPx
import io.github.bonfiglioalessio.openlauncher.data.widget.resolveWidgetCornerRadiusDp
import io.github.bonfiglioalessio.openlauncher.service.ScreenLockAccessibilityService
import io.github.bonfiglioalessio.openlauncher.ui.components.AccessibilityDisclosureDialog
import io.github.bonfiglioalessio.openlauncher.ui.components.AppActionModal
import io.github.bonfiglioalessio.openlauncher.ui.components.CalendarPickerSheet
import io.github.bonfiglioalessio.openlauncher.ui.components.ChangeIconSheet
import io.github.bonfiglioalessio.openlauncher.ui.components.ChangeShortcutIconSheet
import io.github.bonfiglioalessio.openlauncher.ui.components.HeaderSystemMetricsSheet
import io.github.bonfiglioalessio.openlauncher.ui.components.HomeQuickMenuSheet
import io.github.bonfiglioalessio.openlauncher.ui.components.InWindowBottomSheet
import io.github.bonfiglioalessio.openlauncher.ui.components.InWindowPopup
import io.github.bonfiglioalessio.openlauncher.ui.components.InlineNotificationActions
import io.github.bonfiglioalessio.openlauncher.ui.components.LocalIconPackKey
import io.github.bonfiglioalessio.openlauncher.ui.components.MindfulDelayOverlay
import io.github.bonfiglioalessio.openlauncher.ui.components.NiagaraBottomSheet
import io.github.bonfiglioalessio.openlauncher.ui.components.NotificationReplySheet
import io.github.bonfiglioalessio.openlauncher.ui.components.PendingMindfulLaunch
import io.github.bonfiglioalessio.openlauncher.ui.components.PendingNotificationReply
import io.github.bonfiglioalessio.openlauncher.ui.components.RenameAppSheet
import io.github.bonfiglioalessio.openlauncher.ui.components.RenameShortcutSheet
import io.github.bonfiglioalessio.openlauncher.ui.components.ShortcutActionModal
import io.github.bonfiglioalessio.openlauncher.ui.components.SystemInfoDetailsSheet
import io.github.bonfiglioalessio.openlauncher.ui.components.WeatherDetailsSheet
import io.github.bonfiglioalessio.openlauncher.ui.settings.AssistantProviderPickerSheet
import io.github.bonfiglioalessio.openlauncher.ui.settings.AssistantSearchEnginePickerSheet
import io.github.bonfiglioalessio.openlauncher.ui.settings.DefaultAppPickerSheet
import io.github.bonfiglioalessio.openlauncher.ui.settings.EditQuickButtonSheet
import io.github.bonfiglioalessio.openlauncher.ui.settings.SearchEnginePickerSheet
import io.github.bonfiglioalessio.openlauncher.ui.settings.WeatherTempUnitPickerSheet
import io.github.bonfiglioalessio.openlauncher.util.AppLauncher
import io.github.bonfiglioalessio.openlauncher.util.AssistantSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.WebSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.canOpenWeatherApp
import io.github.bonfiglioalessio.openlauncher.util.insertCalendarEvent
import io.github.bonfiglioalessio.openlauncher.util.openAppInfo
import io.github.bonfiglioalessio.openlauncher.util.openAssistantSearch
import io.github.bonfiglioalessio.openlauncher.util.openBatterySettings
import io.github.bonfiglioalessio.openlauncher.util.openCalendarEvent
import io.github.bonfiglioalessio.openlauncher.util.openDefaultLauncherSettings
import io.github.bonfiglioalessio.openlauncher.util.openSearch
import io.github.bonfiglioalessio.openlauncher.util.openStorageSettings
import io.github.bonfiglioalessio.openlauncher.util.openWallpaperPicker
import io.github.bonfiglioalessio.openlauncher.util.showToast
import io.github.bonfiglioalessio.openlauncher.util.uninstallApp

@Stable
internal class HomeModalState {
    var modalApp by mutableStateOf<AppInfo?>(null)
    var modalFolderContextId by mutableStateOf<Long?>(null)
    var modalShortcut by mutableStateOf<HomeEntry.Shortcut?>(null)
    var openFolderId by mutableStateOf<Long?>(null)
    var editingFolderId by mutableStateOf<Long?>(null)
    var addToFolderApp by mutableStateOf<AppInfo?>(null)
    var addToFolderShortcut by mutableStateOf<HomeEntry.Shortcut?>(null)
    var renameApp by mutableStateOf<AppInfo?>(null)
    var renameShortcut by mutableStateOf<HomeEntry.Shortcut?>(null)
    var changeIconApp by mutableStateOf<AppInfo?>(null)
    var changeIconShortcut by mutableStateOf<HomeEntry.Shortcut?>(null)
    var showTodoEditor by mutableStateOf(false)
    var editingTodoTask by mutableStateOf<TodoTask?>(null)
    var todoInitialDayMillis by mutableStateOf<Long?>(null)
    var todoEditorInitialKind by mutableStateOf(EditorEntryKind.TODO)
    var showEditQuickChips by mutableStateOf(false)
    var showEditQuickButton by mutableStateOf(false)
    var showEditAssistantApp by mutableStateOf(false)
    var showEditAssistantOtherApp by mutableStateOf(false)
    var showEditWebSearchEngine by mutableStateOf(false)
    var showEditWidgets by mutableStateOf(false)
    var sortFavoritesMode by mutableStateOf(false)
    var showAccessibilityDisclosure by mutableStateOf(false)
    var showWeatherDetails by mutableStateOf(false)
    var showEditWeatherApp by mutableStateOf(false)
    var showEditWeatherTempUnit by mutableStateOf(false)
    var systemInfoSheetSnapshot by mutableStateOf<SystemInfoSnapshot?>(null)
    var showEditSystemMetrics by mutableStateOf(false)
    var showHomeMenu by mutableStateOf(false)
    var replyTarget by mutableStateOf<PendingNotificationReply?>(null)
    var pendingMindfulLaunch by mutableStateOf<PendingMindfulLaunch?>(null)

    fun openNewTodo(
        dayMillis: Long? = null,
        initialKind: EditorEntryKind = EditorEntryKind.TODO,
    ) {
        editingTodoTask = null
        todoInitialDayMillis = dayMillis
        todoEditorInitialKind = initialKind
        showTodoEditor = true
    }

    fun openEditTodo(task: TodoTask) {
        editingTodoTask = task
        todoInitialDayMillis = null
        todoEditorInitialKind = EditorEntryKind.TODO
        showTodoEditor = true
    }

    fun dismissAll() {
        modalApp = null
        modalFolderContextId = null
        modalShortcut = null
        openFolderId = null
        editingFolderId = null
        addToFolderApp = null
        addToFolderShortcut = null
        renameApp = null
        renameShortcut = null
        changeIconApp = null
        changeIconShortcut = null
        showTodoEditor = false
        editingTodoTask = null
        todoInitialDayMillis = null
        showEditQuickChips = false
        showEditQuickButton = false
        showEditAssistantApp = false
        showEditAssistantOtherApp = false
        showEditWebSearchEngine = false
        showEditWidgets = false
        sortFavoritesMode = false
        showAccessibilityDisclosure = false
        showWeatherDetails = false
        showEditWeatherApp = false
        showEditWeatherTempUnit = false
        systemInfoSheetSnapshot = null
        showEditSystemMetrics = false
        showHomeMenu = false
        replyTarget = null
        pendingMindfulLaunch = null
    }
}

@Composable
internal fun rememberHomeModalState(): HomeModalState = remember { HomeModalState() }

@Composable
internal fun BoxScope.HomeModalsHost(
    modals: HomeModalState,
    viewModel: HomeViewModel,
    uiMode: HomeUiMode,
    homeEntries: List<HomeEntry>,
    folders: List<HomeFolder>,
    resolvedFolders: List<HomeEntry.Folder>,
    resolvedFolderWidgets: Map<Long, ResolvedHomeWidget>,
    folderAppsByFolderId: Map<Long, List<FolderApp>>,
    folderIdsByAppKey: Map<String, Set<Long>>,
    favoriteKeys: Set<String>,
    hiddenAppKeys: Set<String>,
    homeShortcutKeys: Set<String>,
    homePrefs: HomePrefs,
    allApps: List<AppInfo>,
    activeIconPackKey: String?,
    notificationPreviews: Map<String, AppNotificationPreview>,
    inlineNotifications: Map<String, List<HubNotificationItem>>,
    inlineNotificationActions: InlineNotificationActions,
    nowMillis: Long,
    weatherSnapshot: WeatherSnapshot? = null,
    onOpenWeatherApp: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onLaunchApp: (AppInfo, Boolean) -> Unit,
    onLaunchHomeShortcut: (HomeEntry.Shortcut) -> Unit,
    onExecutePendingMindfulLaunch: (PendingMindfulLaunch) -> Unit,
    onAppLabelRenamed: (AppInfo, String) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val widgetController = LocalWidgetActionController.current
    val shortcutController = LocalShortcutActionController.current
    val hostMgr = viewModel.widgetHostManager

    var widgetProviders by remember { mutableStateOf<List<WidgetProviderItem>>(emptyList()) }
    var widgetPrivateProfileSerials by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var isLoadingWidgetProviders by remember { mutableStateOf(false) }

    val needsWidgetProviders = modals.showEditWidgets || modals.editingFolderId != null
    LaunchedEffect(needsWidgetProviders) {
        if (needsWidgetProviders) {
            isLoadingWidgetProviders = true
            widgetPrivateProfileSerials = viewModel.loadPrivateProfileSerials()
            widgetProviders = viewModel.loadWidgetProviders()
            isLoadingWidgetProviders = false
        }
    }

    // 6. Shared Niagara-Style 3-Action App Modal
    val activeModalApp = modals.modalApp
    if (activeModalApp != null) {
        val activeContextFolderId = modals.modalFolderContextId
        AppActionModal(
            app = activeModalApp,
            isFavorite = activeModalApp.appKey in favoriteKeys,
            onToggleFavorite = { viewModel.toggleFavorite(activeModalApp) },
            isHidden = activeModalApp.appKey in hiddenAppKeys,
            onToggleHidden = {
                viewModel.setAppHidden(
                    app = activeModalApp,
                    hidden = activeModalApp.appKey !in hiddenAppKeys,
                )
            },
            isMindfulDelayed = activeModalApp.appKey in homePrefs.mindfulDelayAppKeys,
            onToggleMindfulDelay = if (homePrefs.mindfulDelayEnabled && !activeModalApp.isPrivateSpace) {
                {
                    viewModel.setAppMindfulDelay(
                        app = activeModalApp,
                        enabled = activeModalApp.appKey !in homePrefs.mindfulDelayAppKeys,
                    )
                }
            } else {
                null
            },
            onAddToFolder = if (!activeModalApp.isPrivateSpace) {
                { modals.addToFolderApp = activeModalApp }
            } else {
                null
            },
            onRename = if (!activeModalApp.isPrivateSpace) {
                { modals.renameApp = activeModalApp }
            } else {
                null
            },
            onChangeIcon = if (!activeModalApp.isPrivateSpace) {
                { modals.changeIconApp = activeModalApp }
            } else {
                null
            },
            homeShortcutKeys = homeShortcutKeys,
            onToggleShortcutOnHome = if (!activeModalApp.isPrivateSpace) {
                { shortcut -> viewModel.toggleShortcutOnHome(activeModalApp, shortcut.shortcutInfo) }
            } else {
                null
            },
            onCreateShortcut = if (!activeModalApp.isPrivateSpace && shortcutController != null) {
                { item -> shortcutController.createShortcut(item) }
            } else {
                null
            },
            onRemoveFromFolder = if (activeContextFolderId != null && !activeModalApp.isPrivateSpace) {
                { viewModel.removeAppFromFolder(activeContextFolderId, activeModalApp) }
            } else {
                null
            },
            onSortFavorites = if (
                !activeModalApp.isPrivateSpace &&
                activeModalApp.appKey in favoriteKeys &&
                uiMode is HomeUiMode.Home &&
                modals.openFolderId == null
            ) {
                { modals.sortFavoritesMode = true }
            } else {
                null
            },
            onAppInfo = {
                viewModel.notifyAppInfoOpened(activeModalApp)
                context.openAppInfo(
                    packageName = activeModalApp.packageName,
                    activityClassName = activeModalApp.activityClassName,
                    userHandle = activeModalApp.userHandle,
                )
            },
            onUninstall = {
                viewModel.notifyUninstallRequested(activeModalApp)
                context.uninstallApp(
                    packageName = activeModalApp.packageName,
                    userHandle = activeModalApp.userHandle,
                )
            },
            onDismiss = {
                modals.modalApp = null
                modals.modalFolderContextId = null
            },
        )
    }

    // 6a. Shortcut long-press menu
    val activeModalShortcut = modals.modalShortcut
    if (activeModalShortcut != null) {
        ShortcutActionModal(
            entry = activeModalShortcut,
            onRemoveFromHome = { viewModel.removeHomeShortcut(activeModalShortcut.shortcut) },
            onAddToHome = { viewModel.setShortcutOnHome(activeModalShortcut.shortcut, onHome = true) },
            onToggleAppList = {
                viewModel.setShortcutInDrawer(
                    activeModalShortcut.shortcut,
                    inDrawer = !activeModalShortcut.shortcut.isInDrawer,
                )
            },
            onAddToFolder = { modals.addToFolderShortcut = activeModalShortcut },
            onRename = { modals.renameShortcut = activeModalShortcut },
            onChangeIcon = { modals.changeIconShortcut = activeModalShortcut },
            onDeleteCompletely = { viewModel.deleteShortcutCompletely(activeModalShortcut.shortcut) },
            onOpenApp = { onLaunchApp(activeModalShortcut.app, false) },
            onAppInfo = {
                viewModel.notifyAppInfoOpened(activeModalShortcut.app)
                context.openAppInfo(
                    packageName = activeModalShortcut.app.packageName,
                    activityClassName = activeModalShortcut.app.activityClassName,
                    userHandle = activeModalShortcut.app.userHandle,
                )
            },
            onDismiss = { modals.modalShortcut = null },
        )
    }

    // 6b. Home Folder Popup Sheet
    val activePopupFolder = modals.openFolderId?.let { id ->
        resolvedFolders.firstOrNull { it.id == id }
            ?: homeEntries.filterIsInstance<HomeEntry.Folder>().firstOrNull { it.id == id }
    }
    LaunchedEffect(modals.openFolderId, activePopupFolder) {
        if (modals.openFolderId != null && activePopupFolder == null) {
            modals.openFolderId = null
        }
    }
    // In-window sheet or popup: ModalBottomSheet's per-open window cost a ~50 ms Binder call.
    val isPopupFolderStyle = homePrefs.resolvedFolderOpenStyle == FolderOpenStyle.POPUP
    val shortcutUnavailableText = stringResource(R.string.shortcut_unavailable)
    val folderPopupBody: @Composable (HomeEntry.Folder) -> Unit = { shownFolder ->
        val folderOpenedFromHome = uiMode is HomeUiMode.Home
        CompositionLocalProvider(LocalIconPackKey provides activeIconPackKey) {
            FolderPopupSheet(
                folder = shownFolder,
                notificationPreviews = notificationPreviews,
                showNotificationPreviews = homePrefs.showNotificationPreviews,
                inlineNotifications = inlineNotifications,
                inlineEnabled = homePrefs.inlineNotificationsFolders,
                nowMillis = nowMillis,
                showIcons = if (folderOpenedFromHome) homePrefs.showFavoriteIcons else homePrefs.showDrawerIcons,
                showLabels = if (folderOpenedFromHome) homePrefs.showFavoriteLabels else homePrefs.showDrawerLabels,
                inlineActions = remember(inlineNotificationActions) {
                    InlineNotificationActions(
                        onOpen = { item ->
                            modals.openFolderId = null
                            inlineNotificationActions.onOpen(item)
                        },
                        onDismiss = inlineNotificationActions.onDismiss,
                        onClearApp = inlineNotificationActions.onClearApp,
                        onAction = inlineNotificationActions.onAction,
                        onReply = { item, action ->
                            modals.openFolderId = null
                            inlineNotificationActions.onReply(item, action)
                        },
                    )
                },
                onAppClick = { app ->
                    modals.openFolderId = null
                    onLaunchApp(app, false)
                },
                onAppLongClick = { app ->
                    modals.openFolderId = null
                    modals.modalFolderContextId = shownFolder.id
                    modals.modalApp = app
                },
                onShortcutClick = { shortcut ->
                    modals.openFolderId = null
                    onLaunchHomeShortcut(shortcut)
                },
                onShortcutLongClick = { shortcut ->
                    modals.openFolderId = null
                    modals.modalShortcut = shortcut
                },
                onEditFolder = {
                    modals.openFolderId = null
                    modals.editingFolderId = shownFolder.id
                },
                onDismiss = { modals.openFolderId = null },
                resolvedWidget = resolvedFolderWidgets[shownFolder.id],
                widgetHostManager = hostMgr,
                widgetMonochromeTheme = homePrefs.widgetMonochromeTheme,
                widgetCornerRadiusDp = homePrefs.widgetCornerRadiusDp,
                isPopupStyle = isPopupFolderStyle,
            )
        }
    }
    InWindowBottomSheet(
        item = if (!isPopupFolderStyle) activePopupFolder else null,
        onDismiss = { modals.openFolderId = null },
        content = { folderPopupBody(it) },
    )
    InWindowPopup(
        item = if (isPopupFolderStyle) activePopupFolder else null,
        onDismiss = { modals.openFolderId = null },
        content = { folderPopupBody(it) },
    )

    // 6c. Edit Folder Sheet
    val activeEditingFolder = modals.editingFolderId?.let { id ->
        folders.firstOrNull { it.id == id }
    }
    LaunchedEffect(modals.editingFolderId, activeEditingFolder) {
        if (modals.editingFolderId != null && activeEditingFolder == null) {
            modals.editingFolderId = null
        }
    }
    if (activeEditingFolder != null) {
        val folderFallbackName = stringResource(R.string.folder_default_name)
        val rawFolderApps = folderAppsByFolderId[activeEditingFolder.id].orEmpty()
        val resolvedEditingFolder = resolvedFolders.firstOrNull { it.id == activeEditingFolder.id }
        val allResolvedShortcuts by viewModel.allResolvedShortcuts.collectAsStateWithLifecycle()
        NiagaraBottomSheet(
            onDismiss = { modals.editingFolderId = null },
            sheetGesturesEnabled = false,
        ) {
            CompositionLocalProvider(LocalIconPackKey provides activeIconPackKey) {
                key(activeEditingFolder.id) {
                    EditFolderSheet(
                        isNewFolder = false,
                        initialName = activeEditingFolder.name,
                        initialApps = rawFolderApps,
                        initialPlacement = activeEditingFolder.resolvedPlacement,
                        initialCustomIcon = activeEditingFolder.customIcon,
                        allApps = allApps,
                        initialShortcuts = resolvedEditingFolder?.shortcuts.orEmpty(),
                        availableShortcuts = allResolvedShortcuts,
                        onSaveShortcuts = { shortcuts ->
                            viewModel.setFolderShortcuts(activeEditingFolder.id, shortcuts)
                        },
                        folderWidget = activeEditingFolder.storedWidget,
                        resolvedFolderWidget = resolvedFolderWidgets[activeEditingFolder.id],
                        folderWidgetHeight = activeEditingFolder.resolvedWidgetHeight,
                        widgetHostManager = hostMgr,
                        widgetProviders = widgetProviders,
                        isLoadingWidgetProviders = isLoadingWidgetProviders,
                        widgetPrivateProfileSerials = widgetPrivateProfileSerials,
                        widgetCornerRadiusDp = homePrefs.widgetCornerRadiusDp,
                        onAddFolderWidget = { item ->
                            widgetController?.addFolderWidget(activeEditingFolder.id, item)
                        },
                        onRemoveFolderWidget = {
                            viewModel.removeFolderWidget(activeEditingFolder.id)
                        },
                        onReconfigureFolderWidget = { id ->
                            widgetController?.reconfigureWidget(id)
                        },
                        onFolderWidgetHeightChange = { height ->
                            viewModel.setFolderWidgetHeight(activeEditingFolder.id, height)
                        },
                        onSave = { name, apps, placement, customIcon ->
                            viewModel.updateFolder(
                                folderId = activeEditingFolder.id,
                                name = name,
                                apps = apps,
                                fallbackName = folderFallbackName,
                                placement = placement,
                                customIcon = customIcon,
                            )
                            modals.editingFolderId = null
                        },
                        onUngroup = {
                            viewModel.ungroupFolder(activeEditingFolder.id)
                            modals.editingFolderId = null
                        },
                        onDelete = {
                            viewModel.deleteFolder(activeEditingFolder.id)
                            modals.editingFolderId = null
                        },
                        onDismiss = { modals.editingFolderId = null },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    // 6c'. Rename App Sheet
    val activeRenameApp = modals.renameApp
    if (activeRenameApp != null) {
        RenameAppSheet(
            app = activeRenameApp,
            onSave = { label ->
                if (modals.sortFavoritesMode) {
                    onAppLabelRenamed(activeRenameApp, label)
                } else {
                    viewModel.setCustomAppLabel(activeRenameApp, label)
                }
            },
            onDismiss = { modals.renameApp = null },
        )
    }

    // 6c''. Change Icon Sheet
    val activeChangeIconApp = modals.changeIconApp
    if (activeChangeIconApp != null) {
        ChangeIconSheet(
            app = activeChangeIconApp,
            iconPackKey = activeIconPackKey,
            onPick = { choice -> viewModel.setCustomAppIcon(activeChangeIconApp, choice) },
            onDismiss = { modals.changeIconApp = null },
        )
    }

    // 6c'''. Rename Shortcut Sheet
    val activeRenameShortcut = modals.renameShortcut
    if (activeRenameShortcut != null) {
        RenameShortcutSheet(
            entry = activeRenameShortcut,
            onSave = { label -> viewModel.renameShortcut(activeRenameShortcut.shortcut, label) },
            onDismiss = { modals.renameShortcut = null },
        )
    }

    // 6c''''. Change Shortcut Icon Sheet
    val activeChangeIconShortcut = modals.changeIconShortcut
    if (activeChangeIconShortcut != null) {
        ChangeShortcutIconSheet(
            entry = activeChangeIconShortcut,
            iconPackKey = activeIconPackKey,
            onPick = { customIcon ->
                viewModel.setShortcutCustomIcon(activeChangeIconShortcut.shortcut, customIcon)
            },
            onDismiss = { modals.changeIconShortcut = null },
        )
    }

    // 6d. Add App to Folder Sheet
    val activeAddToFolderApp = modals.addToFolderApp
    if (activeAddToFolderApp != null) {
        val folderFallbackName = stringResource(R.string.folder_default_name)
        val folderItemCounts = remember(resolvedFolders, folderAppsByFolderId) {
            folders.associate { folder ->
                folder.id to (resolvedFolders.firstOrNull { it.id == folder.id }?.totalItemCount
                    ?: folderAppsByFolderId[folder.id].orEmpty().size)
            }
        }
        val foldersWithShortcuts = remember(resolvedFolders) {
            resolvedFolders.filter { it.shortcuts.isNotEmpty() }.mapTo(mutableSetOf()) { it.id }
        }
        NiagaraBottomSheet(onDismiss = { modals.addToFolderApp = null }) {
            CompositionLocalProvider(LocalIconPackKey provides activeIconPackKey) {
                AddToFolderSheet(
                    app = activeAddToFolderApp,
                    folders = folders,
                    memberFolderIds = folderIdsByAppKey[activeAddToFolderApp.appKey].orEmpty(),
                    folderAppCounts = folderItemCounts,
                    foldersWithShortcuts = foldersWithShortcuts,
                    initialPlacement = if (uiMode is HomeUiMode.Home) {
                        FolderPlacement.HOME
                    } else {
                        FolderPlacement.DRAWER
                    },
                    onToggleFolder = { folderId ->
                        viewModel.toggleAppInFolder(activeAddToFolderApp, folderId)
                    },
                    onCreateFolderWithApp = { name, placement ->
                        viewModel.createFolder(
                            name = name,
                            initialApps = listOf(activeAddToFolderApp),
                            fallbackName = folderFallbackName,
                            placement = placement,
                        )
                        modals.addToFolderApp = null
                    },
                    onDismiss = { modals.addToFolderApp = null },
                )
            }
        }
    }

    // 6d'. Add Shortcut to Folder Sheet
    val activeAddToFolderShortcut = modals.addToFolderShortcut
    if (activeAddToFolderShortcut != null) {
        val folderFallbackName = stringResource(R.string.folder_default_name)
        val folderIdsByShortcutKey by viewModel.folderIdsByShortcutKey.collectAsStateWithLifecycle()
        val folderItemCounts = remember(resolvedFolders, folderAppsByFolderId) {
            folders.associate { folder ->
                folder.id to (resolvedFolders.firstOrNull { it.id == folder.id }?.totalItemCount
                    ?: folderAppsByFolderId[folder.id].orEmpty().size)
            }
        }
        val foldersWithShortcuts = remember(resolvedFolders) {
            resolvedFolders.filter { it.shortcuts.isNotEmpty() }.mapTo(mutableSetOf()) { it.id }
        }
        NiagaraBottomSheet(onDismiss = { modals.addToFolderShortcut = null }) {
            CompositionLocalProvider(LocalIconPackKey provides activeIconPackKey) {
                AddShortcutToFolderSheet(
                    shortcut = activeAddToFolderShortcut,
                    folders = folders,
                    memberFolderIds = folderIdsByShortcutKey[activeAddToFolderShortcut.shortcut.shortcutKey].orEmpty(),
                    folderItemCounts = folderItemCounts,
                    foldersWithShortcuts = foldersWithShortcuts,
                    initialPlacement = if (uiMode is HomeUiMode.Home) {
                        FolderPlacement.HOME
                    } else {
                        FolderPlacement.DRAWER
                    },
                    onToggleFolder = { folderId ->
                        viewModel.toggleShortcutInFolder(activeAddToFolderShortcut.shortcut, folderId)
                    },
                    onCreateFolderWithShortcut = { name, placement ->
                        viewModel.createFolderWithShortcut(
                            name = name,
                            shortcut = activeAddToFolderShortcut.shortcut,
                            fallbackName = folderFallbackName,
                            placement = placement,
                        )
                        modals.addToFolderShortcut = null
                    },
                    onDismiss = { modals.addToFolderShortcut = null },
                )
            }
        }
    }

    // 7. Event / To-Do Editor Bottom Sheet
    if (modals.showTodoEditor) {
        NiagaraBottomSheet(onDismiss = { modals.showTodoEditor = false }) {
            TodoEditorSheet(
                existingTask = modals.editingTodoTask,
                initialDayMillis = modals.todoInitialDayMillis,
                initialKind = modals.todoEditorInitialKind,
                onSaveNew = { rawText, scheduledAt, allDay ->
                    viewModel.addTodoTask(
                        rawInput = rawText,
                        scheduledAt = scheduledAt,
                        allDay = allDay,
                    )
                },
                onUpdateExisting = { updated -> viewModel.updateTodoTask(updated) },
                onDeleteExisting = { id -> viewModel.deleteTodoTask(id) },
                onOpenGoogleCalendarInsert = { startMillis, endMillis, allDay, title ->
                    val preferredCalendarPkg = homePrefs.calendarAppKey
                        ?.let(viewModel::resolveAppByKey)
                        ?.takeIf { it.userSerialNumber == 0L }
                        ?.packageName
                    context.insertCalendarEvent(
                        startMillis = startMillis,
                        endMillis = endMillis,
                        allDay = allDay,
                        title = title,
                        preferredPackage = preferredCalendarPkg,
                    )
                },
                onDismiss = { modals.showTodoEditor = false },
            )
        }
    }

    // 8. Customize Quick Chips Bottom Sheet
    if (modals.showEditQuickChips) {
        NiagaraBottomSheet(
            onDismiss = { modals.showEditQuickChips = false },
            sheetGesturesEnabled = false,
        ) {
            CompositionLocalProvider(LocalIconPackKey provides activeIconPackKey) {
                EditQuickChipsSheet(
                    currentChips = homePrefs.quickChips,
                    allApps = allApps,
                    placement = homePrefs.resolvedQuickChipsPlacement,
                    shape = homePrefs.resolvedQuickChipsShape,
                    alignment = homePrefs.resolvedQuickChipsAlignment,
                    displayMode = homePrefs.resolvedQuickChipsDisplayMode,
                    onSaveStyle = { p, s, a, d -> viewModel.saveQuickChipsStyle(p, s, a, d) },
                    onSave = { updated ->
                        viewModel.saveQuickChips(updated)
                        modals.showEditQuickChips = false
                    },
                    onDismiss = { modals.showEditQuickChips = false },
                )
            }
        }
    }

    // 8b. Customize Quick Button Bottom Sheet
    if (modals.showEditQuickButton) {
        NiagaraBottomSheet(onDismiss = { modals.showEditQuickButton = false }) {
            CompositionLocalProvider(LocalIconPackKey provides activeIconPackKey) {
                EditQuickButtonSheet(
                    showQuickButton = homePrefs.showQuickButton,
                    tapAction = homePrefs.resolvedQuickButtonTap,
                    swipeUpAction = homePrefs.resolvedQuickButtonSwipeUp,
                    longPressAction = homePrefs.resolvedQuickButtonLongPress,
                    apps = allApps,
                    isAccessibilityEnabled = ScreenLockAccessibilityService.isEnabled(context),
                    onShowQuickButtonChange = { enabled ->
                        viewModel.setShowQuickButton(enabled)
                    },
                    onTapActionChange = { action ->
                        viewModel.setQuickButtonTapAction(action)
                    },
                    onSwipeUpActionChange = { action ->
                        viewModel.setQuickButtonSwipeUpAction(action)
                    },
                    onLongPressActionChange = { action ->
                        viewModel.setQuickButtonLongPressAction(action)
                    },
                    onOpenAccessibilityDisclosure = {
                        modals.showEditQuickButton = false
                        modals.showAccessibilityDisclosure = true
                    },
                    onDismiss = { modals.showEditQuickButton = false },
                )
            }
        }
    }

    // 8c. Quick-pick default Assistant provider from Home bottom bar long-press
    if (modals.showEditAssistantApp) {
        AssistantProviderPickerSheet(
            selectedEngine = AssistantSearchEngine.fromId(homePrefs.assistantSearchEngine),
            selectedCustomAppKey = homePrefs.assistantAppKey,
            apps = allApps,
            onSelectProvider = { engine ->
                viewModel.setAssistantProvider(engine.id)
                modals.showEditAssistantApp = false
            },
            onSelectOtherApp = {
                modals.showEditAssistantApp = false
                modals.showEditAssistantOtherApp = true
            },
            onDismiss = { modals.showEditAssistantApp = false },
        )
    }

    if (modals.showEditAssistantOtherApp) {
        NiagaraBottomSheet(onDismiss = { modals.showEditAssistantOtherApp = false }) {
            CompositionLocalProvider(LocalIconPackKey provides activeIconPackKey) {
                DefaultAppPickerSheet(
                    title = stringResource(R.string.settings_assistant_app),
                    selectedAppKey = homePrefs.assistantAppKey,
                    apps = allApps.filterNot { it.isPrivateSpace },
                    onSelect = { key ->
                        viewModel.setAssistantAppKey(key)
                        modals.showEditAssistantOtherApp = false
                    },
                )
            }
        }
    }

    // 8d. Quick-pick Web search engine from Home search bar long-press
    if (modals.showEditWebSearchEngine) {
        SearchEnginePickerSheet(
            selectedEngine = WebSearchEngine.fromId(homePrefs.webSearchEngine),
            onSelect = { engine ->
                viewModel.setWebSearchEngine(engine.id)
                modals.showEditWebSearchEngine = false
            },
            onDismiss = { modals.showEditWebSearchEngine = false },
        )
    }

    // 9. Customize Home Widget Carousel Bottom Sheet
    if (modals.showEditWidgets && hostMgr != null) {
        NiagaraBottomSheet(
            onDismiss = { modals.showEditWidgets = false },
            sheetGesturesEnabled = false,
        ) {
            CompositionLocalProvider(LocalIconPackKey provides activeIconPackKey) {
                EditWidgetsSheet(
                    activeWidgets = homePrefs.homeWidgets,
                    carouselHeight = WidgetCarouselHeight.fromId(homePrefs.widgetCarouselHeight),
                    monochromeTheme = homePrefs.widgetMonochromeTheme,
                    onMonochromeThemeChange = { viewModel.setWidgetMonochromeTheme(it) },
                    cornerRadiusDp = homePrefs.widgetCornerRadiusDp,
                    onCornerRadiusChange = { viewModel.setWidgetCornerRadiusDp(it) },
                    hostManager = hostMgr,
                    allApps = allApps,
                    providers = widgetProviders,
                    isLoadingProviders = isLoadingWidgetProviders,
                    privateProfileSerials = widgetPrivateProfileSerials,
                    onHeightChange = { preset -> viewModel.setWidgetCarouselHeight(preset.id) },
                    onReorder = { reordered -> viewModel.reorderHomeWidgets(reordered) },
                    onReconfigure = { id -> widgetController?.reconfigureWidget(id) },
                    onRemove = { id -> viewModel.removeHomeWidget(id) },
                    onAddWidget = { item -> widgetController?.addWidget(item) },
                    onDismiss = { modals.showEditWidgets = false },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (modals.showAccessibilityDisclosure) {
        AccessibilityDisclosureDialog(
            onConfirm = {
                modals.showAccessibilityDisclosure = false
                ScreenLockAccessibilityService.openSettings(context)
            },
            onDismiss = { modals.showAccessibilityDisclosure = false },
        )
    }

    InWindowBottomSheet(
        item = if (modals.showWeatherDetails) weatherSnapshot else null,
        onDismiss = { modals.showWeatherDetails = false },
    ) { snapshot ->
        val weatherTarget = remember(homePrefs.weatherAppKey, allApps) {
            homePrefs.weatherAppKey?.let(viewModel::resolveAppByKey)
        }
        val canOpen = remember(weatherTarget, context) {
            weatherTarget != null || context.canOpenWeatherApp(preferredPackageName = null)
        }
        val weatherAppLabel = weatherTarget?.appLabel
            ?: stringResource(R.string.settings_system_default)
        WeatherDetailsSheet(
            snapshot = snapshot,
            tempUnit = homePrefs.resolvedWeatherTempUnit,
            nowMillis = nowMillis,
            canOpenWeatherApp = canOpen,
            weatherAppLabel = weatherAppLabel,
            onOpenWeatherApp = onOpenWeatherApp,
            onChooseWeatherApp = { modals.showEditWeatherApp = true },
            onChooseTempUnit = { modals.showEditWeatherTempUnit = true },
            onOpenSettings = onOpenSettings,
            onDismiss = { modals.showWeatherDetails = false },
        )
    }

    InWindowBottomSheet(
        item = modals.systemInfoSheetSnapshot,
        onDismiss = { modals.systemInfoSheetSnapshot = null },
    ) { snapshot ->
        SystemInfoDetailsSheet(
            snapshot = snapshot,
            tempUnit = homePrefs.resolvedWeatherTempUnit,
            onOpenBatterySettings = { context.openBatterySettings() },
            onOpenStorageSettings = { context.openStorageSettings() },
            onCustomizeMetrics = { modals.showEditSystemMetrics = true },
            onDismiss = { modals.systemInfoSheetSnapshot = null },
        )
    }

    InWindowBottomSheet(
        item = if (modals.showHomeMenu) Unit else null,
        onDismiss = { modals.showHomeMenu = false },
    ) {
        HomeQuickMenuSheet(
            showFavoritesOnHome = homePrefs.showFavoritesOnHome,
            onEditFavorites = { modals.sortFavoritesMode = true },
            onEditWidgets = { modals.showEditWidgets = true },
            onOpenWallpaperPicker = { context.openWallpaperPicker() },
            onOpenSettings = onOpenSettings,
            onDismiss = { modals.showHomeMenu = false },
        )
    }

    if (modals.showEditSystemMetrics) {
        NiagaraBottomSheet(onDismiss = { modals.showEditSystemMetrics = false }) {
            HeaderSystemMetricsSheet(
                enabledMetrics = homePrefs.headerSystemMetrics,
                onToggleMetric = { metric, enabled ->
                    val updated = if (enabled) {
                        SystemInfoMetric.entries.filter { it == metric || it in homePrefs.headerSystemMetrics }
                    } else {
                        homePrefs.headerSystemMetrics.filterNot { it == metric }
                    }
                    viewModel.setHeaderSystemMetrics(updated)
                },
            )
        }
    }

    if (modals.showEditWeatherApp) {
        NiagaraBottomSheet(onDismiss = { modals.showEditWeatherApp = false }) {
            CompositionLocalProvider(LocalIconPackKey provides activeIconPackKey) {
                DefaultAppPickerSheet(
                    title = stringResource(R.string.settings_weather_app),
                    selectedAppKey = homePrefs.weatherAppKey,
                    apps = allApps.filterNot { it.isPrivateSpace },
                    onSelect = { key ->
                        viewModel.setWeatherAppKey(key)
                        modals.showEditWeatherApp = false
                    },
                )
            }
        }
    }

    if (modals.showEditWeatherTempUnit) {
        WeatherTempUnitPickerSheet(
            selectedUnit = homePrefs.resolvedWeatherTempUnit,
            onSelect = { unit ->
                viewModel.setWeatherTempUnit(unit)
                modals.showEditWeatherTempUnit = false
            },
            onDismiss = { modals.showEditWeatherTempUnit = false },
        )
    }

    val activeReplyTarget = modals.replyTarget
    if (activeReplyTarget != null) {
        val haptic = LocalHapticFeedback.current
        val resources = LocalResources.current
        NotificationReplySheet(
            target = activeReplyTarget,
            onSend = { replyText, fromChoice ->
                val ok = NotificationPreviewStore.sendReply(
                    context = context,
                    key = activeReplyTarget.item.key,
                    actionIndex = activeReplyTarget.action.index,
                    replyText = replyText,
                    fromChoice = fromChoice,
                )
                if (ok) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    context.showToast(resources.getString(R.string.toast_notif_reply_sent))
                } else {
                    context.showToast(resources.getString(R.string.toast_notif_action_unavailable))
                }
            },
            onDismiss = { modals.replyTarget = null },
        )
    }

    CompositionLocalProvider(LocalIconPackKey provides activeIconPackKey) {
        MindfulDelayOverlay(
            target = modals.pendingMindfulLaunch,
            delaySeconds = homePrefs.mindfulDelaySeconds,
            onCancel = { modals.pendingMindfulLaunch = null },
            onComplete = { pending ->
                modals.pendingMindfulLaunch = null
                onExecutePendingMindfulLaunch(pending)
            },
        )
    }
}

@Composable
internal fun HomeSearchLayer(
    viewModel: HomeViewModel,
    hiddenAppKeys: Set<String>,
    webSearchEnabled: Boolean,
    webSearchEngine: WebSearchEngine,
    assistantSearchEnabled: Boolean,
    assistantSearchEngine: AssistantSearchEngine,
    onLaunchApp: (AppInfo) -> Unit,
    onLaunchSearchShortcut: (SearchShortcut) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    showIcons: Boolean = true,
    showLabels: Boolean = true,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchSuggestions by viewModel.searchSuggestions.collectAsStateWithLifecycle()
    val filteredApps by viewModel.filteredApps.collectAsStateWithLifecycle()
    val filteredShortcuts by viewModel.filteredShortcuts.collectAsStateWithLifecycle()
    val filteredContacts by viewModel.filteredContacts.collectAsStateWithLifecycle()
    val filteredFiles by viewModel.filteredFiles.collectAsStateWithLifecycle()
    val privateSpaceState by viewModel.privateSpaceState.collectAsStateWithLifecycle()
    var showWebSearchEnginePicker by remember { mutableStateOf(false) }
    var showAssistantSearchEnginePicker by remember { mutableStateOf(false) }

    SearchOverlay(
        query = searchQuery,
        suggestions = searchSuggestions,
        filteredApps = filteredApps,
        hiddenAppKeys = hiddenAppKeys,
        showIcons = showIcons,
        showLabels = showLabels,
        onQueryChange = { viewModel.updateSearchQuery(it) },
        onAppClick = onLaunchApp,
        onAppLongClick = onAppLongClick,
        filteredShortcuts = filteredShortcuts,
        onShortcutClick = onLaunchSearchShortcut,
        // The app's long-press menu lists its shortcuts, with + to put one on Home.
        onShortcutLongClick = { onAppLongClick(it.app) },
        filteredContacts = filteredContacts,
        onContactClick = { contact ->
            if (viewModel.openSearchContact(contact)) {
                viewModel.closeSearch()
            } else {
                context.showToast(resources.getString(R.string.search_contact_unavailable))
            }
        },
        filteredFiles = filteredFiles,
        onFileClick = { file ->
            if (viewModel.openSearchFile(file)) {
                viewModel.closeSearch()
            } else {
                context.showToast(resources.getString(R.string.search_file_unavailable))
            }
        },
        onClose = { viewModel.closeSearch() },
        webSearchEnabled = webSearchEnabled,
        webSearchEngineLabel = webSearchEngine.label,
        onWebSearch = { q ->
            context.openSearch(q, webSearchEngine)
            viewModel.closeSearch()
        },
        onWebSearchLongClick = { showWebSearchEnginePicker = true },
        assistantSearchEnabled = assistantSearchEnabled,
        assistantSearchEngineLabel = assistantSearchEngine.label,
        onAssistantSearch = { q ->
            context.openAssistantSearch(q, assistantSearchEngine)
            viewModel.closeSearch()
        },
        onAssistantSearchLongClick = { showAssistantSearchEnginePicker = true },
        privateSpaceState = privateSpaceState,
        onPrivateSpaceClick = {
            if (privateSpaceState.requiresDefaultHome) {
                viewModel.closeSearch()
                context.openDefaultLauncherSettings()
            } else {
                viewModel.openPrivateSpaceFromSearch()
            }
        },
        onQuickAddTodo = { rawTodo, scheduledAt, allDay ->
            viewModel.addTodoTask(rawTodo, scheduledAt, allDay)
            viewModel.closeSearch()
        },
    )

    if (showWebSearchEnginePicker) {
        SearchEnginePickerSheet(
            selectedEngine = webSearchEngine,
            onSelect = { engine ->
                viewModel.setWebSearchEngine(engine.id)
                showWebSearchEnginePicker = false
            },
            onDismiss = { showWebSearchEnginePicker = false },
        )
    }

    if (showAssistantSearchEnginePicker) {
        AssistantSearchEnginePickerSheet(
            selectedEngine = assistantSearchEngine,
            onSelect = { engine ->
                viewModel.setAssistantSearchEngine(engine.id)
                showAssistantSearchEnginePicker = false
            },
            onDismiss = { showAssistantSearchEnginePicker = false },
        )
    }
}

@Composable
internal fun HomeTimelineLayer(
    viewModel: HomeViewModel,
    todoTasks: List<TodoTask>,
    calendarEvents: List<CalendarEvent>,
    nowMillis: Long,
    onAddTask: (Long?) -> Unit,
    onEditTask: (TodoTask) -> Unit,
) {
    val context = LocalContext.current
    val hasCalendarPermission by viewModel.hasCalendarPermission.collectAsStateWithLifecycle()
    val deviceCalendars by viewModel.deviceCalendars.collectAsStateWithLifecycle()
    val homePrefs by viewModel.homePrefs.collectAsStateWithLifecycle()
    var showCalendarPicker by remember { mutableStateOf(false) }
    val shownCalendarCount = remember(deviceCalendars, homePrefs.hiddenCalendarIds) {
        countShownCalendars(deviceCalendars, homePrefs.hiddenCalendarIds)
    }

    TimelineOverlay(
        todoTasks = todoTasks,
        calendarEvents = calendarEvents,
        hasCalendarPermission = hasCalendarPermission,
        onCalendarPermissionGranted = {
            viewModel.startCalendarObserver()
            viewModel.refreshCalendar()
        },
        nowMillis = nowMillis,
        onEnsureWindow = { start, end -> viewModel.ensureCalendarWindow(start, end) },
        onAddTask = onAddTask,
        onToggleTask = { task -> viewModel.toggleTodoTask(task) },
        onEditTask = onEditTask,
        onOpenCalendarEvent = { event ->
            val target = homePrefs.calendarAppKey?.let(viewModel::resolveAppByKey)
            if (target != null && target.userSerialNumber != 0L) {
                AppLauncher.launch(
                    context = context,
                    packageName = target.packageName,
                    activityClassName = target.activityClassName,
                    userHandle = target.userHandle,
                )
            } else {
                context.openCalendarEvent(
                    eventId = event.eventId,
                    startMillis = event.startMillis,
                    endMillis = event.endMillis,
                    preferredPackage = target?.packageName,
                )
            }
        },
        onClose = { viewModel.returnHome() },
        shownCalendarCount = shownCalendarCount,
        totalCalendarCount = deviceCalendars.size,
        onOpenCalendarPicker = {
            viewModel.refreshCalendar()
            showCalendarPicker = true
        },
    )

    if (showCalendarPicker && hasCalendarPermission) {
        CalendarPickerSheet(
            calendars = deviceCalendars,
            hiddenCalendarIds = homePrefs.hiddenCalendarIds,
            onToggleCalendar = { calendarId, shown ->
                viewModel.setCalendarHidden(calendarId, hidden = !shown)
            },
            onSetHiddenCalendarIds = { ids ->
                viewModel.setHiddenCalendarIds(ids)
            },
            onDismiss = { showCalendarPicker = false },
        )
    }
}

@Composable
internal fun HomeWidgetsLayer(
    viewModel: HomeViewModel,
    widgets: List<ResolvedOverlayWidget>,
    homePrefs: HomePrefs,
    allApps: List<AppInfo>,
    activeIconPackKey: String?,
) {
    val hostManager = viewModel.widgetHostManager
    val widgetController = LocalWidgetActionController.current
    val context = LocalContext.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    var showWidgetPicker by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var providers by remember { mutableStateOf<List<WidgetProviderItem>>(emptyList()) }
    var privateProfileSerials by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var isLoadingProviders by remember { mutableStateOf(false) }

    LaunchedEffect(showWidgetPicker) {
        if (!showWidgetPicker || hostManager == null) return@LaunchedEffect
        isLoadingProviders = true
        providers = viewModel.loadWidgetProviders()
        privateProfileSerials = viewModel.loadPrivateProfileSerials()
        isLoadingProviders = false
    }

    WidgetsOverlay(
        widgets = widgets,
        hostManager = hostManager,
        monochromeTheme = homePrefs.widgetMonochromeTheme,
        cornerRadiusDp = homePrefs.widgetCornerRadiusDp,
        onOpenWidgetPicker = {
            searchQuery = ""
            showWidgetPicker = true
        },
        onReorder = { reordered -> viewModel.reorderOverlayWidgets(reordered) },
        onHeightChange = { id, height -> viewModel.setOverlayWidgetHeight(id, height) },
        onReconfigure = { id -> widgetController?.reconfigureWidget(id) },
        onRemove = { id -> viewModel.removeOverlayWidget(id) },
        onClose = { viewModel.returnHome() },
    )

    if (showWidgetPicker && hostManager != null) {
        val appsByPkgSerial = remember(allApps) {
            allApps.associateBy { "${it.packageName}|${it.userSerialNumber}" }
        }
        val appsByPkg = remember(allApps) {
            allApps.associateBy { it.packageName }
        }
        val filteredProviders = remember(providers, searchQuery, privateProfileSerials) {
            filterWidgetProviders(
                providers = providers,
                query = searchQuery,
                privateProfileSerials = privateProfileSerials,
            )
        }
        val groupedProviders = remember(filteredProviders) {
            groupWidgetProvidersByApp(filteredProviders)
        }
        val systemCornerPx = remember(context) { readSystemWidgetCornerRadiusPx(context) }
        val resolvedCornerRadiusDp = remember(homePrefs.widgetCornerRadiusDp, systemCornerPx, density) {
            resolveWidgetCornerRadiusDp(
                configuredDp = homePrefs.widgetCornerRadiusDp,
                systemRadiusPx = systemCornerPx,
                density = density.density,
            )
        }
        NiagaraBottomSheet(
            onDismiss = { showWidgetPicker = false },
            sheetGesturesEnabled = false,
        ) {
            CompositionLocalProvider(LocalIconPackKey provides activeIconPackKey) {
                WidgetPickerContent(
                    groupedProviders = groupedProviders,
                    totalMatchedCount = filteredProviders.size,
                    hasAnyProviders = providers.isNotEmpty(),
                    isLoadingProviders = isLoadingProviders,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    canAddMore = widgets.size < MAX_OVERLAY_WIDGETS,
                    hostManager = hostManager,
                    appsByPkgSerial = appsByPkgSerial,
                    appsByPkg = appsByPkg,
                    previewCornerRadiusDp = resolvedCornerRadiusDp,
                    onBack = { showWidgetPicker = false },
                    onSelectWidget = { item ->
                        showWidgetPicker = false
                        widgetController?.addOverlayWidget(item)
                    },
                )
            }
        }
    }
}

package io.github.bonfiglioalessio.openlauncher.ui.home

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.overscroll
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.normalizeFolderName
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.sanitizeCustomAppLabel
import io.github.bonfiglioalessio.openlauncher.data.model.withCustomLabel
import io.github.bonfiglioalessio.openlauncher.ui.components.ButtonFill
import io.github.bonfiglioalessio.openlauncher.ui.components.DragDropListState
import io.github.bonfiglioalessio.openlauncher.ui.components.NiagaraBottomSheet
import io.github.bonfiglioalessio.openlauncher.ui.components.dragHandle
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberDragDropListState
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import java.text.Collator
import kotlin.math.abs
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.bonfiglioalessio.openlauncher.LocalWidgetActionController
import io.github.bonfiglioalessio.openlauncher.MainActivity
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.calendar.UpcomingGlanceItem
import io.github.bonfiglioalessio.openlauncher.data.calendar.pickUpcomingGlanceItem
import io.github.bonfiglioalessio.openlauncher.data.media.MediaPlaybackState
import io.github.bonfiglioalessio.openlauncher.data.model.AlphabetListRow
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FolderOpenStyle
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.model.HomeSwipeDirection
import io.github.bonfiglioalessio.openlauncher.data.model.QuickButtonAction
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChip
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipAction
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.RailEntry
import io.github.bonfiglioalessio.openlauncher.data.model.SearchShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.model.aggregateFolderNotifications
import io.github.bonfiglioalessio.openlauncher.data.model.effectiveWallpaperDimPercent
import io.github.bonfiglioalessio.openlauncher.data.model.localMinutesOfDay
import io.github.bonfiglioalessio.openlauncher.data.model.shouldTriggerMindfulDelay
import io.github.bonfiglioalessio.openlauncher.data.notification.HubNotificationItem
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationActionInfo
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationPreviewStore
import io.github.bonfiglioalessio.openlauncher.ui.components.PendingMindfulLaunch
import io.github.bonfiglioalessio.openlauncher.ui.components.PendingNotificationReply
import io.github.bonfiglioalessio.openlauncher.service.ScreenLockAccessibilityService
import io.github.bonfiglioalessio.openlauncher.ui.components.ClockBatteryHeader
import io.github.bonfiglioalessio.openlauncher.ui.components.ExpandableAppRow
import io.github.bonfiglioalessio.openlauncher.ui.components.FolderRow
import io.github.bonfiglioalessio.openlauncher.ui.components.GeminiBar
import io.github.bonfiglioalessio.openlauncher.ui.components.HomeGlanceSection
import io.github.bonfiglioalessio.openlauncher.ui.components.HomeSearchBar
import io.github.bonfiglioalessio.openlauncher.ui.components.HomeShortcutRow
import io.github.bonfiglioalessio.openlauncher.ui.components.HomeWidgetCarousel
import io.github.bonfiglioalessio.openlauncher.ui.components.InlineNotificationActions
import io.github.bonfiglioalessio.openlauncher.ui.components.LocalIconGeneration
import io.github.bonfiglioalessio.openlauncher.ui.components.LocalIconPackKey
import io.github.bonfiglioalessio.openlauncher.ui.components.ExpandedMediaPlayerWidget
import io.github.bonfiglioalessio.openlauncher.ui.components.LocalNotificationBadgeStyle
import io.github.bonfiglioalessio.openlauncher.ui.components.MediaPlayerWidget
import io.github.bonfiglioalessio.openlauncher.ui.components.mediaDismissKey
import io.github.bonfiglioalessio.openlauncher.ui.components.nextDismissedMediaKey
import io.github.bonfiglioalessio.openlauncher.ui.components.NiagaraWaveRail
import io.github.bonfiglioalessio.openlauncher.ui.components.QuickActionButton
import io.github.bonfiglioalessio.openlauncher.ui.components.QuickChipsRow
import io.github.bonfiglioalessio.openlauncher.ui.components.RailScrubVisualState
import io.github.bonfiglioalessio.openlauncher.ui.components.RailSide
import io.github.bonfiglioalessio.openlauncher.ui.components.resolveDualRailVisibility
import io.github.bonfiglioalessio.openlauncher.ui.components.shouldFillRowWidth
import io.github.bonfiglioalessio.openlauncher.ui.theme.AreaTextScale
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColorDim
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperTextShadow
import io.github.bonfiglioalessio.openlauncher.ui.theme.homeControlSurface
import io.github.bonfiglioalessio.openlauncher.util.AppIconCache
import io.github.bonfiglioalessio.openlauncher.util.AppLauncher
import io.github.bonfiglioalessio.openlauncher.util.AssistantSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.BUILTIN_OUTLINE_ICON_PACK
import io.github.bonfiglioalessio.openlauncher.util.BottomBarMode
import io.github.bonfiglioalessio.openlauncher.util.DEFAULT_CLOCK_POSITION_PERCENT
import io.github.bonfiglioalessio.openlauncher.util.HomeBoundarySwipeController
import io.github.bonfiglioalessio.openlauncher.util.IconPackManager
import io.github.bonfiglioalessio.openlauncher.util.MediaWidgetStyle
import io.github.bonfiglioalessio.openlauncher.util.LocalIconTransitionHost
import io.github.bonfiglioalessio.openlauncher.util.LocalIsHomeSurface
import io.github.bonfiglioalessio.openlauncher.util.MAX_CLOCK_POSITION_PERCENT
import io.github.bonfiglioalessio.openlauncher.util.MIN_CLOCK_POSITION_PERCENT
import io.github.bonfiglioalessio.openlauncher.util.SwipeDirection
import io.github.bonfiglioalessio.openlauncher.util.WebSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.expandNotificationDrawer
import io.github.bonfiglioalessio.openlauncher.util.openCalendarEvent
import io.github.bonfiglioalessio.openlauncher.util.openClockApp
import io.github.bonfiglioalessio.openlauncher.util.openDefaultLauncherSettings
import io.github.bonfiglioalessio.openlauncher.util.openGeminiApp
import io.github.bonfiglioalessio.openlauncher.util.openGeminiText
import io.github.bonfiglioalessio.openlauncher.util.openGeminiVoice
import io.github.bonfiglioalessio.openlauncher.util.openVoiceAssistantPackage
import io.github.bonfiglioalessio.openlauncher.util.openQuickWebSearch
import io.github.bonfiglioalessio.openlauncher.util.openUrl
import io.github.bonfiglioalessio.openlauncher.util.openWeatherApp
import io.github.bonfiglioalessio.openlauncher.util.preferredPersonalClockPackage
import io.github.bonfiglioalessio.openlauncher.util.showToast
import io.github.bonfiglioalessio.openlauncher.util.startSystemIntentSender
import io.github.bonfiglioalessio.openlauncher.util.toggleTorch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeDarkText
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalUse24hClock
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeControlColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalWallpaperBlur
import io.github.bonfiglioalessio.openlauncher.ui.theme.homeControlColorsOver
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperBlurRequest
import io.github.bonfiglioalessio.openlauncher.util.ClockFormat
import io.github.bonfiglioalessio.openlauncher.ui.theme.LightWallpaperOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.components.LocalInvertOutlineIcons
import io.github.bonfiglioalessio.openlauncher.ui.settings.Setting
import io.github.bonfiglioalessio.openlauncher.ui.settings.SettingsSheet

@Composable
internal fun HomeScreen(
    onNavigateToSettings: (Setting?) -> Unit,
    openWidgetsPage: Boolean = false,
    onWidgetsPageOpened: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val view = LocalView.current
    val density = LocalDensity.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val uiMode by viewModel.uiMode.collectAsStateWithLifecycle()
    val appIndex by viewModel.appIndex.collectAsStateWithLifecycle()
    val homeEntries by viewModel.homeEntries.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val resolvedFolders by viewModel.resolvedFolders.collectAsStateWithLifecycle()
    val folderAppsByFolderId by viewModel.folderAppsByFolderId.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val homeShortcuts by viewModel.homeShortcuts.collectAsStateWithLifecycle()
    val folderIdsByAppKey by viewModel.folderIdsByAppKey.collectAsStateWithLifecycle()
    val favoriteKeys by viewModel.favoriteKeys.collectAsStateWithLifecycle()
    val hiddenAppKeys by viewModel.hiddenAppKeys.collectAsStateWithLifecycle()
    val homeShortcutKeys by viewModel.homeShortcutKeys.collectAsStateWithLifecycle()
    val prefsLoaded by viewModel.prefsLoaded.collectAsStateWithLifecycle()
    val homePrefs by viewModel.homePrefs.collectAsStateWithLifecycle()
    val mediaState by viewModel.mediaState.collectAsStateWithLifecycle()
    val weatherSnapshot by viewModel.weatherSnapshot.collectAsStateWithLifecycle()
    val notificationPreviews by viewModel.notificationPreviews.collectAsStateWithLifecycle()
    val allApps by viewModel.allApps.collectAsStateWithLifecycle()
    val todoTasks by viewModel.todoTasks.collectAsStateWithLifecycle()
    val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
    val hubNotifications by viewModel.hubNotifications.collectAsStateWithLifecycle()
    val inlineNotifications by viewModel.inlineNotifications.collectAsStateWithLifecycle()
    val resolvedQuickChips by viewModel.resolvedQuickChips.collectAsStateWithLifecycle()
    val resolvedHomeWidgets by viewModel.resolvedHomeWidgets.collectAsStateWithLifecycle()
    val resolvedOverlayWidgets by viewModel.resolvedOverlayWidgets.collectAsStateWithLifecycle()
    val resolvedFolderWidgets by viewModel.resolvedFolderWidgets.collectAsStateWithLifecycle()
    val widgetController = LocalWidgetActionController.current

    val haptic = LocalHapticFeedback.current
    val modals = rememberHomeModalState()
    val wideLayout = rememberWideLayoutInfo(
        twoColumnLayout = if (modals.sortFavoritesMode) false else homePrefs.twoColumnLayout,
        allowHomeRotation = homePrefs.allowHomeRotation,
        sidePaddingOffsetDp = homePrefs.homeSidePaddingOffsetDp,
    )
    val animatedWideSidePad by animateDpAsState(
        targetValue = wideLayout.wideSidePaddingDp.dp,
        label = "wideSidePad",
    )
    val animatedWideContentWidth by animateDpAsState(
        targetValue = wideLayout.contentWidthDp.dp,
        label = "wideContentWidth",
    )
    val sortFavorites = remember { mutableStateListOf<HomeEntry>() }
    var sortOriginalKeys by remember { mutableStateOf(emptyList<String>()) }
    val pendingSortFolders = remember { mutableStateListOf<PendingSortFolder>() }
    val pendingSortRenames = remember { mutableMapOf<String, Pair<AppInfo, String>>() }
    val pendingSortDrawerFolders = remember { mutableListOf<PendingSortDrawerFolder>() }
    var nextSortFolderId by remember { mutableLongStateOf(-1L) }
    var showNewFolderSheet by remember { mutableStateOf(false) }
    var showPickAppsSheet by remember { mutableStateOf(false) }
    val sortAllAppsByKey = remember(allApps) {
        allApps.filterNot { it.isPrivateSpace }.associateBy { it.appKey }
    }
    val sortPrivateKeys = remember(allApps) {
        allApps.filter { it.isPrivateSpace }.mapTo(HashSet()) { it.appKey }
    }
    val folderFallbackName = stringResource(R.string.folder_default_name)
    LaunchedEffect(modals.sortFavoritesMode) {
        pendingSortFolders.clear()
        pendingSortRenames.clear()
        pendingSortDrawerFolders.clear()
        if (modals.sortFavoritesMode) {
            sortFavorites.clear()
            sortFavorites.addAll(homeEntries)
            sortOriginalKeys = homeEntries.map { it.stableKey }
            nextSortFolderId = -1L
            showNewFolderSheet = false
            showPickAppsSheet = false
        }
    }
    fun saveSortOrder() {
        if (!modals.sortFavoritesMode) return
        val orderedKeys = sortFavorites.map { it.stableKey }
        val orderedKeySet = orderedKeys.toSet()
        val removedKeys = sortOriginalKeys.filterNot { it in orderedKeySet }.toSet()
        val base = HomeEditDraft.fromStored(
            favorites = favorites,
            folders = folders.filter { it.isOnHome },
            folderAppsByFolderId = folderAppsByFolderId,
            shortcuts = homeShortcuts,
        )
        val pruned = if (removedKeys.isEmpty()) {
            base
        } else {
            base.copy(entries = base.entries.filterNot { it.stableKey in removedKeys })
        }
        val withNewFolders = if (pendingSortFolders.isEmpty()) {
            pruned
        } else {
            pruned.copy(
                entries = pruned.entries + pendingSortFolders.map { folder ->
                    HomeEditEntry.Folder(
                        id = folder.tempId,
                        name = folder.name,
                        placement = folder.placement.id,
                        customIcon = folder.customIcon,
                    )
                },
                folderApps = pruned.folderApps + pendingSortFolders.associate { folder ->
                    folder.tempId to folder.apps.mapIndexed { idx, app ->
                        app.copy(folderId = folder.tempId, position = idx)
                    }
                },
            )
        }
        val existingKeys = withNewFolders.entries.mapTo(HashSet()) { it.stableKey }
        val addedApps = sortFavorites
            .filterIsInstance<HomeEntry.App>()
            .filter { entry ->
                !entry.appInfo.isPrivateSpace &&
                    entry.appInfo.appKey !in sortPrivateKeys &&
                    entry.stableKey !in existingKeys
            }
            .map { entry ->
                HomeEditEntry.App(
                    FavoriteApp(
                        position = 0,
                        packageName = entry.appInfo.packageName,
                        activityClassName = entry.appInfo.activityClassName,
                        displayName = entry.appInfo.appLabel,
                        userHandleString = entry.appInfo.userSerialNumber.toString(),
                    ),
                )
            }
        val withAddedApps = if (addedApps.isEmpty()) {
            withNewFolders
        } else {
            withNewFolders.copy(entries = withNewFolders.entries + addedApps)
        }
        val draft = withAddedApps.reorderedByHomeKeys(orderedKeys)
        pendingSortRenames.values.forEach { (app, label) ->
            viewModel.setCustomAppLabel(app, label)
        }
        pendingSortDrawerFolders.forEach { folder ->
            viewModel.createFolder(
                name = folder.name,
                initialApps = folder.apps,
                fallbackName = folderFallbackName,
                placement = FolderPlacement.DRAWER,
                customIcon = folder.customIcon,
            )
        }
        viewModel.saveHomeLayout(draft, folderFallbackName)
        modals.sortFavoritesMode = false
    }
    fun sortSortFavorites() {
        if (sortFavorites.size <= 1) return
        val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }
        val labelFor: (HomeEntry) -> String = { entry ->
            when (entry) {
                is HomeEntry.App -> entry.appInfo.appLabel
                is HomeEntry.Folder -> entry.name
                is HomeEntry.Shortcut -> entry.label
            }
        }
        val sorted = sortFavorites.sortedWith { a, b ->
            val cmp = collator.compare(labelFor(a).trim(), labelFor(b).trim())
            if (cmp != 0) cmp else a.stableKey.compareTo(b.stableKey)
        }
        if (sorted.map { it.stableKey } != sortFavorites.map { it.stableKey }) {
            sortFavorites.clear()
            sortFavorites.addAll(sorted)
        }
    }
    fun addPendingFolder(
        name: String,
        apps: List<FolderApp>,
        placement: FolderPlacement,
        customIcon: String?,
    ) {
        val cleanApps = apps
            .filterNot { it.appKey in sortPrivateKeys }
            .mapIndexed { idx, app ->
                app.copy(
                    position = idx,
                    userHandleString = app.userHandleString.ifBlank { "0" },
                )
            }
        val tempId = nextSortFolderId
        nextSortFolderId = tempId - 1L
        val normalizedName = normalizeFolderName(name, folderFallbackName)
        if (placement == FolderPlacement.DRAWER) {
            pendingSortDrawerFolders.add(
                PendingSortDrawerFolder(
                    name = normalizedName,
                    apps = cleanApps.mapNotNull { sortAllAppsByKey[it.appKey] },
                    customIcon = customIcon,
                )
            )
            showNewFolderSheet = false
            return
        }
        val addedKeys = cleanApps.mapTo(HashSet()) { it.appKey }
        val movedEntries = sortFavorites.filter { entry ->
            entry is HomeEntry.App && entry.appInfo.appKey in addedKeys
        }
        pendingSortFolders.add(
            PendingSortFolder(
                tempId = tempId,
                name = normalizedName,
                apps = cleanApps,
                placement = placement,
                customIcon = customIcon,
                restoredEntries = movedEntries,
            )
        )
        sortFavorites.removeAll { entry ->
            entry is HomeEntry.App && entry.appInfo.appKey in addedKeys
        }
        sortFavorites.add(
            HomeEntry.Folder(
                id = tempId,
                name = normalizedName,
                position = sortFavorites.size,
                apps = cleanApps.mapNotNull { sortAllAppsByKey[it.appKey] },
                totalStoredCount = cleanApps.size,
                customIcon = customIcon,
            )
        )
        showNewFolderSheet = false
    }
    fun applyPickedSortApps(selectedApps: List<AppInfo>) {
        val clean = selectedApps.filterNot { it.isPrivateSpace || it.appKey in sortPrivateKeys }
        val selectedKeys = clean.mapTo(HashSet()) { it.appKey }
        val kept = sortFavorites.filter { entry ->
            when (entry) {
                is HomeEntry.App -> entry.appInfo.appKey in selectedKeys
                is HomeEntry.Folder,
                is HomeEntry.Shortcut,
                -> true
            }
        }
        val keptAppKeys = kept.mapNotNullTo(HashSet()) { entry ->
            (entry as? HomeEntry.App)?.appInfo?.appKey
        }
        val added = clean.mapNotNull { app ->
            if (!keptAppKeys.add(app.appKey)) return@mapNotNull null
            HomeEntry.App(
                position = 0,
                appInfo = app,
            )
        }
        sortFavorites.clear()
        sortFavorites.addAll(kept + added)
        showPickAppsSheet = false
    }
    fun removeSortEntry(entry: HomeEntry) {
        val index = sortFavorites.indexOfFirst { it.stableKey == entry.stableKey }
        if (index < 0) return
        sortFavorites.removeAt(index)
        if (entry !is HomeEntry.Folder || entry.id >= 0L) return
        val pendingIndex = pendingSortFolders.indexOfFirst { it.tempId == entry.id }
        if (pendingIndex < 0) return
        val pending = pendingSortFolders.removeAt(pendingIndex)
        val seenKeys = sortFavorites.mapTo(HashSet()) { it.stableKey }
        val restored = pending.restoredEntries.filter { seenKeys.add(it.stableKey) }
        sortFavorites.addAll(index.coerceAtMost(sortFavorites.size), restored)
    }
    fun applyRenamedAppLabel(app: AppInfo, rawLabel: String) {
        val index = sortFavorites.indexOfFirst { it is HomeEntry.App && it.appInfo.appKey == app.appKey }
        if (index < 0) return
        val current = sortFavorites[index] as HomeEntry.App
        val clean = sanitizeCustomAppLabel(rawLabel)
        val resolved = clean.takeIf { it.isNotEmpty() && it != current.appInfo.systemLabel }
            ?: current.appInfo.systemLabel
        sortFavorites[index] = current.copy(appInfo = current.appInfo.withCustomLabel(resolved))
        if (modals.sortFavoritesMode) {
            pendingSortRenames[app.appKey] = app to resolved
        }
    }
    BackHandler(modals.sortFavoritesMode) { modals.sortFavoritesMode = false }
    var activeIconPackKey by remember { mutableStateOf(AppIconCache.activeIconPackPackage()) }
    var iconPackSynced by remember { mutableStateOf(false) }
    var syncedIconPackPref by remember { mutableStateOf<String?>(null) }
    val iconGeneration by AppIconCache.iconGeneration.collectAsStateWithLifecycle()
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isTorchOn by remember { mutableStateOf(false) }
    val carouselBoundsHolder = remember { object { var rect: Rect = Rect.Zero } }
    val upcomingItem = remember(homePrefs.showHomeWidgets, todoTasks, calendarEvents, nowMillis) {
        if (homePrefs.showHomeWidgets) pickUpcomingGlanceItem(todoTasks, calendarEvents, nowMillis)
        else null
    }
    val hasUpcomingCard = upcomingItem != null
    val hasTodoCard = homePrefs.showHomeWidgets && if (upcomingItem is UpcomingGlanceItem.Task) {
        todoTasks.any { it.id != upcomingItem.task.id }
    } else {
        todoTasks.isNotEmpty()
    }
    val hasGlanceContent = hasUpcomingCard || hasTodoCard
    val carouselHeight = remember(homePrefs.widgetCarouselHeight) {
        WidgetCarouselHeight.fromId(homePrefs.widgetCarouselHeight)
    }
    val hostManager = viewModel.widgetHostManager
    val hasCarouselWidgets = resolvedHomeWidgets.isNotEmpty() && hostManager != null
    LaunchedEffect(hasCarouselWidgets) {
        if (!hasCarouselWidgets) {
            carouselBoundsHolder.rect = Rect.Zero
        }
    }
    val topSpacerFraction = computeHomeTopSpacerFraction(
        showClock = homePrefs.showClock,
        clockPositionPercent = homePrefs.clockPositionPercent,
        hasCarouselWidgets = hasCarouselWidgets,
        carouselHeight = carouselHeight,
        hasUpcomingCard = hasUpcomingCard,
        hasTodoCard = hasTodoCard,
        compactHeight = wideLayout.compactHeight,
    )
    val showChipsBar = homePrefs.showQuickChips && resolvedQuickChips.isNotEmpty()
    val quickChipsPlacement = homePrefs.resolvedQuickChipsPlacement
    val showChipsAtTop = showChipsBar && quickChipsPlacement == QuickChipsPlacement.TOP
    val showChipsBelowClock = showChipsBar && quickChipsPlacement == QuickChipsPlacement.BELOW_CLOCK
    val showChipsAboveFavorites = showChipsBar && quickChipsPlacement == QuickChipsPlacement.ABOVE_FAVORITES
    val showChipsAtBottom = showChipsBar && quickChipsPlacement == QuickChipsPlacement.BOTTOM
    val favoritesStartIndex = computeFavoritesStartIndex(
        showClock = homePrefs.showClock,
        hasCarouselWidgets = hasCarouselWidgets,
        hasGlanceContent = hasGlanceContent,
        hasChipsBelowClock = showChipsBelowClock,
        hasChipsAboveFavorites = showChipsAboveFavorites,
    )
    val homeListState = rememberLazyListState()
    val favoritesSortDragState = rememberDragDropListState(
        listState = homeListState,
        canMoveTo = { index ->
            index in favoritesStartIndex until favoritesStartIndex + sortFavorites.size
        },
        onMove = { fromListIndex, toListIndex ->
            val info = homeListState.layoutInfo.visibleItemsInfo
            val fromKey = info.firstOrNull { it.index == fromListIndex }?.key as? String
            val toKey = info.firstOrNull { it.index == toListIndex }?.key as? String
            val from = sortFavorites.indexOfFirst { it.stableKey == fromKey }
            val to = sortFavorites.indexOfFirst { it.stableKey == toKey }
            if (from >= 0 && to >= 0 && from != to) {
                sortFavorites.add(to, sortFavorites.removeAt(from))
            }
        },
    )
    val homeOverscroll = rememberOverscrollEffect()
    var expandedFavoriteKeys by remember { mutableStateOf(emptySet<String>()) }
    var activeScrubSide by remember { mutableStateOf<RailSide?>(null) }
    // Shared rail visuals so left-edge scrubs animate the visible right-side rail.
    val dualScrubVisualState = remember { RailScrubVisualState() }
    // Only the single-visible-rail mode shares rail visuals between both edge instances.
    val shareScrubVisuals = homePrefs.alphabetOnBothSides && homePrefs.alphabetRightSideOnly

    // Full page is a HomeUiMode; sheet and popup folders stay modals.
    val fullPageFolderStyle = homePrefs.resolvedFolderOpenStyle == FolderOpenStyle.FULL_PAGE
    val openFolder: (Long) -> Unit = remember(viewModel, modals, fullPageFolderStyle) {
        { folderId ->
            if (fullPageFolderStyle) viewModel.openFolderPage(folderId)
            else modals.openFolderId = folderId
        }
    }

    val isHomeUiMode = uiMode is HomeUiMode.Home
    LaunchedEffect(isHomeUiMode, homePrefs.alphabetOnBothSides) {
        if (isHomeUiMode || !homePrefs.alphabetOnBothSides) {
            activeScrubSide = null
        }
    }
    val railVisibility = resolveDualRailVisibility(
        leftHandMode = homePrefs.leftHandMode,
        alphabetOnBothSides = homePrefs.alphabetOnBothSides,
        showAlphabetOnHome = homePrefs.showAlphabetOnHome && !modals.sortFavoritesMode,
        isScrubbing = uiMode is HomeUiMode.AlphabetScrubbing,
        isAlphabetBrowse = uiMode is HomeUiMode.AlphabetBrowse,
        activeScrubSide = activeScrubSide,
        rightSideOnly = homePrefs.alphabetRightSideOnly,
    )

    LaunchedEffect(prefsLoaded, homePrefs.iconPackPackage) {
        if (!prefsLoaded) return@LaunchedEffect
        val requested = homePrefs.iconPackPackage?.trim()?.takeIf { it.isNotEmpty() }
        if (requested == AppIconCache.activeIconPackPackage()) {
            activeIconPackKey = requested
            syncedIconPackPref = homePrefs.iconPackPackage
            iconPackSynced = true
            return@LaunchedEffect
        }
        if (requested == BUILTIN_OUTLINE_ICON_PACK) {
            AppIconCache.setBuiltInOutlineMode()
            activeIconPackKey = BUILTIN_OUTLINE_ICON_PACK
            syncedIconPackPref = homePrefs.iconPackPackage
            iconPackSynced = true
            return@LaunchedEffect
        }
        val loadedPack = IconPackManager.loadIconPack(context, requested)
        AppIconCache.setActiveIconPack(loadedPack)
        activeIconPackKey = loadedPack?.packageName
        syncedIconPackPref = homePrefs.iconPackPackage
        iconPackSynced = true
    }

    LaunchedEffect(homePrefs.showNotificationPreviews) {
        NotificationPreviewStore.setEnabled(homePrefs.showNotificationPreviews)
    }

    val needsHubSync = (homePrefs.showQuickChips && homePrefs.quickChips.any { it == QuickChip.Action(QuickChipAction.HUB) }) ||
        homePrefs.gestureActions.any { it.requiresNotificationAccess } ||
        uiMode is HomeUiMode.NotificationHub
    LaunchedEffect(needsHubSync) {
        NotificationPreviewStore.setHubEnabled(needsHubSync)
    }

    // Notification texts are read only while a surface can expand them.
    LaunchedEffect(homePrefs.anyInlineNotifications) {
        NotificationPreviewStore.setInlineEnabled(homePrefs.anyInlineNotifications)
    }

    DisposableEffect(context, lifecycleOwner) {
        val timeReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                nowMillis = System.currentTimeMillis()
            }
        }
        val timeFilter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        var receiverRegistered = false
        fun startSignals() {
            if (!receiverRegistered) {
                context.registerReceiver(timeReceiver, timeFilter)
                receiverRegistered = true
            }
            nowMillis = System.currentTimeMillis()
            viewModel.startCalendarObserver()
        }
        fun stopSignals() {
            if (receiverRegistered) {
                runCatching { context.unregisterReceiver(timeReceiver) }
                receiverRegistered = false
            }
            viewModel.stopCalendarObserver()
        }

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            startSignals()
        }
        NotificationPreviewStore.setHomeActive(
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        )
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    NotificationPreviewStore.setHomeActive(true)
                    startSignals()
                }
                Lifecycle.Event.ON_RESUME -> {
                    nowMillis = System.currentTimeMillis()
                    viewModel.refreshCalendar()
                }
                Lifecycle.Event.ON_STOP -> {
                    NotificationPreviewStore.setHomeActive(false)
                    stopSignals()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            NotificationPreviewStore.setHomeActive(false)
            stopSignals()
        }
    }

    // Full-screen layers over Home: status bar shown, wave rail hidden. Keyed on this predicate
    // instead of uiMode so letter scrubbing never re-runs WindowInsetsControllerCompat.
    val isFullScreenLayer = uiMode is HomeUiMode.Search ||
        uiMode is HomeUiMode.RecentInstalls ||
        uiMode is HomeUiMode.Timeline ||
        uiMode is HomeUiMode.NotificationHub ||
        uiMode is HomeUiMode.Widgets ||
        uiMode is HomeUiMode.FolderPage
    // Manage immersive status & navigation bars cleanly without touching settings screens.
    val showSystemStatusBar = isFullScreenLayer
    val darkSystemBarIcons = LocalHomeDarkText.current && !showSystemStatusBar
    DisposableEffect(showSystemStatusBar, homePrefs.hideStatusBar, homePrefs.hideNavBar, darkSystemBarIcons) {
        val window = (context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            // Dark icons over a light wallpaper; overlays add a dark scrim, so they keep light icons.
            controller.isAppearanceLightStatusBars = darkSystemBarIcons
            controller.isAppearanceLightNavigationBars = darkSystemBarIcons
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            val shouldHideStatus = homePrefs.hideStatusBar && !showSystemStatusBar
            val shouldHideNav = homePrefs.hideNavBar
            if (shouldHideStatus) {
                controller.hide(WindowInsetsCompat.Type.statusBars())
            } else {
                controller.show(WindowInsetsCompat.Type.statusBars())
            }
            if (shouldHideNav) {
                controller.hide(WindowInsetsCompat.Type.navigationBars())
            } else {
                controller.show(WindowInsetsCompat.Type.navigationBars())
            }
        }
        onDispose { }
    }

    // Opt-in wallpaper blur (Android 12+). The value changes when a page opens or closes and when
    // a scrub shows its first list, never between two letters: a scrub writes the window once.
    val wallpaperBlur = LocalWallpaperBlur.current
    val wallpaperBlurHeld = remember { BooleanArray(1) }
    val wallpaperBlurred = wallpaperBlurWanted(wallpaperBlur.mode, uiMode, wallpaperBlurHeld[0])
    wallpaperBlurHeld[0] = wallpaperBlurred
    WallpaperBlurRequest(
        radiusPx = if (wallpaperBlurred) with(density) { wallpaperBlur.radiusDp.dp.roundToPx() } else 0,
    )

    // Settings leaves its Widgets page row to Home, which owns that page.
    LaunchedEffect(openWidgetsPage) {
        if (openWidgetsPage) {
            viewModel.openWidgets()
            onWidgetsPageOpened()
        }
    }

    LaunchedEffect(Unit) {
        MainActivity.homePressed.collect {
            modals.dismissAll()
            keyboardController?.hide()
            viewModel.returnHome()
            if (homeListState.firstVisibleItemIndex > 0 || homeListState.firstVisibleItemScrollOffset > 0) {
                homeListState.animateScrollToItem(0)
            }
        }
    }

    DisposableEffect(lifecycleOwner, homePrefs.showMediaWidget) {
        if (homePrefs.showMediaWidget &&
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        ) {
            viewModel.startMediaMonitor()
        } else {
            viewModel.stopMediaMonitor()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (homePrefs.showMediaWidget) viewModel.startMediaMonitor()
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshAppsOnResume()
                    viewModel.reconcileHomeWidgets()
                }
                Lifecycle.Event.ON_STOP -> viewModel.stopMediaMonitor()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopMediaMonitor()
        }
    }

    // Pre-warm Home app & top-4 folder preview icons immediately, then warm all drawer icons in one IO pass
    LaunchedEffect(
        prefsLoaded,
        iconPackSynced,
        syncedIconPackPref,
        homePrefs.iconPackPackage,
        homeEntries,
        appIndex,
        activeIconPackKey,
        iconGeneration,
        homePrefs.showQuickButton,
        homePrefs.quickButtonTapAction,
        homePrefs.assistantSearchEngine,
        homePrefs.assistantAppKey,
        wideLayout.iconScale,
        homePrefs.homeIconSizeDp,
        homePrefs.drawerIconSizeDp,
    ) {
        if (!prefsLoaded || !iconPackSynced || syncedIconPackPref != homePrefs.iconPackPackage) {
            return@LaunchedEffect
        }
        if (homeEntries.isEmpty() && appIndex.flatRows.isEmpty()) return@LaunchedEffect
        val homeIconPx = with(density) { (homePrefs.homeIconSizeDp * wideLayout.iconScale).dp.roundToPx() }
        val drawerIconPx = with(density) { (homePrefs.drawerIconSizeDp * wideLayout.iconScale).dp.roundToPx() }
        val densityDpi = resources.displayMetrics.densityDpi
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        val packageManager = context.packageManager
        withContext(Dispatchers.IO) {
            val homeAppsToWarm = buildList {
                homeEntries.forEach { entry ->
                    when (entry) {
                        is HomeEntry.App -> add(entry.appInfo)
                        is HomeEntry.Folder -> addAll(entry.apps.take(4))
                        is HomeEntry.Shortcut -> add(entry.app)
                    }
                }
                if (homePrefs.showQuickButton) {
                    listOf(
                        homePrefs.resolvedQuickButtonTap,
                        homePrefs.resolvedQuickButtonSwipeUp,
                        homePrefs.resolvedQuickButtonLongPress,
                    ).forEach { action ->
                        if (action is QuickButtonAction.LaunchApp) {
                            viewModel.resolveAppByKey(action.appKey)?.let(::add)
                        }
                    }
                }
                if (BottomBarMode.fromId(homePrefs.bottomBarMode) == BottomBarMode.GEMINI) {
                    val engine = AssistantSearchEngine.fromId(homePrefs.assistantSearchEngine)
                    val customApp = homePrefs.assistantAppKey?.let(viewModel::resolveAppByKey)
                    (customApp ?: engine.resolveInstalledApp(allApps))?.let(::add)
                }
            }.distinctBy { it.appKey }
            homeAppsToWarm.forEach { resolved ->
                AppIconCache.loadIcon(
                    launcherApps = launcherApps,
                    packageName = resolved.packageName,
                    activityClassName = resolved.activityClassName,
                    userHandle = resolved.userHandle,
                    userSerialNumber = resolved.userSerialNumber,
                    sizePx = homeIconPx,
                    densityDpi = densityDpi,
                    packageManager = packageManager,
                    appLabel = resolved.systemLabel,
                    iconOverrideId = resolved.iconOverrideId,
                )
            }
            delay(250)
            val allDrawerApps = appIndex.flatRows.mapNotNull {
                when (it) {
                    is AlphabetListRow.App -> it.app
                    is AlphabetListRow.WorkApp -> it.app
                    is AlphabetListRow.PrivateApp -> it.app
                    else -> null
                }
            }
            AppIconCache.prewarmAll(
                launcherApps = launcherApps,
                apps = allDrawerApps,
                sizePx = drawerIconPx,
                densityDpi = densityDpi,
                packageManager = packageManager,
            )
        }
    }

    val transitionHost = LocalIconTransitionHost.current
    val executeLaunchApp: (AppInfo, Boolean, Boolean) -> Unit = { app, fromSearch, preferHome ->
        val transition = transitionHost?.buildTransitionFor(app, preferHome = preferHome)
        val ok = AppLauncher.launch(
            context = context,
            packageName = app.packageName,
            activityClassName = app.activityClassName,
            userHandle = app.userHandle,
            transition = transition,
        )
        if (ok) {
            if (fromSearch) viewModel.recordSearchLaunch(app)
            viewModel.returnHome()
        } else {
            context.showToast(resources.getString(R.string.app_not_found))
        }
    }
    val launchApp: (AppInfo, Boolean) -> Unit = { app, fromSearch ->
        val preferHome = !fromSearch && uiMode is HomeUiMode.Home && modals.openFolderId == null
        if (shouldTriggerMindfulDelay(homePrefs.mindfulDelayEnabled, homePrefs.mindfulDelayAppKeys, app)) {
            keyboardController?.hide()
            modals.pendingMindfulLaunch = PendingMindfulLaunch.App(
                app = app,
                fromSearch = fromSearch,
                preferHomeTransition = preferHome,
            )
        } else {
            executeLaunchApp(app, fromSearch, preferHome)
        }
    }
    val executeLaunchHomeShortcut: (HomeEntry.Shortcut) -> Unit = { entry ->
        if (!viewModel.launchHomeShortcut(entry)) {
            context.showToast(
                entry.disabledMessage ?: resources.getString(R.string.shortcut_unavailable),
            )
        }
    }
    val launchHomeShortcut: (HomeEntry.Shortcut) -> Unit = { entry ->
        if (entry.isEnabled &&
            shouldTriggerMindfulDelay(homePrefs.mindfulDelayEnabled, homePrefs.mindfulDelayAppKeys, entry.app)
        ) {
            keyboardController?.hide()
            modals.pendingMindfulLaunch = PendingMindfulLaunch.HomeShortcut(
                app = entry.app,
                entry = entry,
            )
        } else {
            executeLaunchHomeShortcut(entry)
        }
    }
    val executeLaunchSearchShortcut: (SearchShortcut) -> Unit = { shortcut ->
        if (!viewModel.launchSearchShortcut(shortcut)) {
            context.showToast(resources.getString(R.string.shortcut_unavailable))
        }
    }
    val launchSearchShortcut: (SearchShortcut) -> Unit = { shortcut ->
        if (shouldTriggerMindfulDelay(homePrefs.mindfulDelayEnabled, homePrefs.mindfulDelayAppKeys, shortcut.app)) {
            keyboardController?.hide()
            modals.pendingMindfulLaunch = PendingMindfulLaunch.SearchShortcutTarget(
                app = shortcut.app,
                shortcut = shortcut,
            )
        } else {
            executeLaunchSearchShortcut(shortcut)
        }
    }
    val executePendingMindfulLaunch: (PendingMindfulLaunch) -> Unit = { pending ->
        when (pending) {
            is PendingMindfulLaunch.App ->
                executeLaunchApp(pending.app, pending.fromSearch, pending.preferHomeTransition)
            is PendingMindfulLaunch.HomeShortcut ->
                executeLaunchHomeShortcut(pending.entry)
            is PendingMindfulLaunch.SearchShortcutTarget ->
                executeLaunchSearchShortcut(pending.shortcut)
        }
    }

    val selectedAssistantEngine = remember(homePrefs.assistantSearchEngine) {
        AssistantSearchEngine.fromId(homePrefs.assistantSearchEngine)
    }
    val customAssistantApp = remember(homePrefs.assistantAppKey, allApps) {
        homePrefs.assistantAppKey?.let { key -> allApps.firstOrNull { it.appKey == key } }
    }
    val resolvedAssistantApp = remember(customAssistantApp, selectedAssistantEngine, allApps) {
        customAssistantApp ?: selectedAssistantEngine.resolveInstalledApp(allApps)
    }
    val resolvedAssistantLabel = customAssistantApp?.appLabel ?: selectedAssistantEngine.label

    val openAssistantText: () -> Unit = {
        when {
            customAssistantApp != null -> launchApp(customAssistantApp, false)
            selectedAssistantEngine == AssistantSearchEngine.GEMINI -> context.openGeminiText()
            resolvedAssistantApp != null -> launchApp(resolvedAssistantApp, false)
            else -> context.openUrl(selectedAssistantEngine.homeUrl)
        }
    }
    val openAssistantApp: () -> Unit = {
        when {
            customAssistantApp != null -> launchApp(customAssistantApp, false)
            selectedAssistantEngine == AssistantSearchEngine.GEMINI -> context.openGeminiApp()
            resolvedAssistantApp != null -> launchApp(resolvedAssistantApp, false)
            else -> context.openUrl(selectedAssistantEngine.homeUrl)
        }
    }
    val openAssistantVoice: () -> Unit = {
        when {
            customAssistantApp != null -> {
                if (customAssistantApp.userSerialNumber != 0L ||
                    !context.openVoiceAssistantPackage(customAssistantApp.packageName)
                ) {
                    launchApp(customAssistantApp, false)
                }
            }
            selectedAssistantEngine == AssistantSearchEngine.GEMINI -> context.openGeminiVoice()
            resolvedAssistantApp != null -> {
                if (resolvedAssistantApp.userSerialNumber != 0L ||
                    !context.openVoiceAssistantPackage(resolvedAssistantApp.packageName)
                ) {
                    launchApp(resolvedAssistantApp, false)
                }
            }
            else -> context.openUrl(selectedAssistantEngine.homeUrl)
        }
    }
    val openCalendarEventWithPref: (Long, Long, Long) -> Unit = { eventId, startMillis, endMillis ->
        val target = homePrefs.calendarAppKey?.let(viewModel::resolveAppByKey)
        if (target != null && target.userSerialNumber != 0L) {
            launchApp(target, false)
        } else {
            context.openCalendarEvent(
                eventId = eventId,
                startMillis = startMillis,
                endMillis = endMillis,
                preferredPackage = target?.packageName,
            )
        }
    }
    val openWeatherAppOrToast: () -> Unit = {
        val target = homePrefs.weatherAppKey?.let(viewModel::resolveAppByKey)
        if (target != null && target.userSerialNumber != 0L) {
            launchApp(target, false)
        } else if (!context.openWeatherApp(preferredPackageName = target?.packageName)) {
            context.showToast(resources.getString(R.string.toast_no_weather_app))
        }
    }
    val openWeatherAppWithPref: () -> Unit = {
        val target = homePrefs.weatherAppKey?.let(viewModel::resolveAppByKey)
        if (target != null && target.userSerialNumber != 0L) {
            launchApp(target, false)
        } else if (!context.openWeatherApp(preferredPackageName = target?.packageName)) {
            modals.showWeatherDetails = true
        }
    }
    // Quick alarm/timer intents can only address a package in the current profile. A Work profile
    // clock app is still used when tapping the Home clock (AppLauncher starts it in its profile),
    // but quick actions fall back to the untargeted system intent.
    val preferredClockPackage = remember(homePrefs.clockAppKey, allApps) {
        preferredPersonalClockPackage(homePrefs.clockAppKey, viewModel::resolveAppByKey)
    }
    val openClockAppWithPref: () -> Unit = {
        context.openClockApp(homePrefs.clockAppKey?.let(viewModel::resolveAppByKey))
    }

    val openNotificationApp: (HubNotificationItem) -> Unit = { item ->
        if (NotificationPreviewStore.openNotification(context, item.key)) {
            viewModel.returnHome()
        } else {
            val resolvedApp = viewModel.resolveAppByKey(item.appKey)
            if (resolvedApp != null) {
                launchApp(resolvedApp, false)
            } else {
                val fallbackIntent = context.packageManager
                    .getLaunchIntentForPackage(item.packageName)
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (fallbackIntent != null) {
                    runCatching { context.startActivity(fallbackIntent) }
                    viewModel.returnHome()
                } else {
                    context.showToast(resources.getString(R.string.app_not_found))
                }
            }
        }
    }
    val currentOpenNotificationApp by rememberUpdatedState(openNotificationApp)
    val invokeNotificationAction: (HubNotificationItem, NotificationActionInfo) -> Unit = { item, action ->
        if (NotificationPreviewStore.invokeAction(context, item.key, action.index)) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else {
            context.showToast(resources.getString(R.string.toast_notif_action_unavailable))
        }
    }
    val startNotificationReply: (HubNotificationItem, NotificationActionInfo) -> Unit = { item, action ->
        modals.replyTarget = PendingNotificationReply(item, action)
    }
    val currentInvokeNotificationAction by rememberUpdatedState(invokeNotificationAction)
    val currentStartNotificationReply by rememberUpdatedState(startNotificationReply)
    val inlineNotificationActions = remember(viewModel) {
        InlineNotificationActions(
            onOpen = { item -> currentOpenNotificationApp(item) },
            onDismiss = { item -> viewModel.dismissHubNotification(item.key) },
            onClearApp = { appKey -> viewModel.dismissAppNotifications(appKey) },
            onAction = { item, action -> currentInvokeNotificationAction(item, action) },
            onReply = { item, action -> currentStartNotificationReply(item, action) },
        )
    }

    val showHomeContent = uiMode is HomeUiMode.Home ||
        (uiMode is HomeUiMode.AlphabetScrubbing && (uiMode as HomeUiMode.AlphabetScrubbing).entry == RailEntry.Favorites)
    val homeAlphaState = animateFloatAsState(
        targetValue = if (showHomeContent) 1f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "homeAlpha",
    )
    val homeScaleState = animateFloatAsState(
        targetValue = if (showHomeContent) 1f else 0.94f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "homeScale",
    )
    val homeOffsetYPx = with(density) { (-16).dp.toPx() }
    val homeOffsetYState = animateFloatAsState(
        targetValue = if (uiMode is HomeUiMode.Search) homeOffsetYPx else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "homeOffsetY",
    )

    val currentUiMode by rememberUpdatedState(uiMode)
    val webSearchEngine = WebSearchEngine.fromId(homePrefs.webSearchEngine)
    val runGestureAction: (QuickButtonAction) -> Unit = { action ->
        when (action) {
            QuickButtonAction.None -> Unit
            QuickButtonAction.Search -> viewModel.openSearch()
            QuickButtonAction.WebSearch -> context.openQuickWebSearch(webSearchEngine)
            QuickButtonAction.Assistant -> openAssistantText()
            QuickButtonAction.LockScreen -> {
                if (!ScreenLockAccessibilityService.lockScreen()) {
                    modals.open(SettingsSheet.AccessibilityDisclosure)
                }
            }
            QuickButtonAction.ExpandNotifications -> context.expandNotificationDrawer()
            QuickButtonAction.EditQuickButton -> modals.open(SettingsSheet.EditQuickButton)
            QuickButtonAction.AllApps -> viewModel.openAlphabetList()
            QuickButtonAction.Timeline -> viewModel.openTimeline()
            QuickButtonAction.Hub -> viewModel.openNotificationHub()
            QuickButtonAction.Widgets -> viewModel.openWidgets()
            QuickButtonAction.Torch -> {
                val next = context.toggleTorch(!isTorchOn)
                if (next != null) {
                    isTorchOn = next
                } else {
                    context.showToast(resources.getString(R.string.toast_no_torch))
                }
            }
            QuickButtonAction.AddTodo -> modals.openNewTodo()
            QuickButtonAction.Settings -> {
                viewModel.returnHome()
                onNavigateToSettings(null)
            }
            is QuickButtonAction.LaunchApp -> {
                val target = viewModel.resolveAppByKey(action.appKey)
                if (target != null) {
                    launchApp(target, false)
                } else {
                    context.showToast(resources.getString(R.string.app_not_found))
                }
            }
        }
    }
    val currentHomePrefs by rememberUpdatedState(homePrefs)
    val currentRunGestureAction by rememberUpdatedState(runGestureAction)
    val swipeThresholdPx = with(density) { 40.dp.toPx() }
    val staticPullThresholdPx = with(density) { 48.dp.toPx() }
    val scrollablePullThresholdPx = with(density) { 80.dp.toPx() }
    val flingVelocityThresholdPx = with(density) { 1500.dp.toPx() }
    val minFlickPullPx = with(density) { 12.dp.toPx() }
    val homeSwipeController = remember(
        staticPullThresholdPx,
        scrollablePullThresholdPx,
        flingVelocityThresholdPx,
        minFlickPullPx,
    ) {
        HomeBoundarySwipeController(
            staticPullThresholdPx = staticPullThresholdPx,
            scrollablePullThresholdPx = scrollablePullThresholdPx,
            flingVelocityThresholdPx = flingVelocityThresholdPx,
            minFlickPullPx = minFlickPullPx,
        )
    }
    LaunchedEffect(uiMode) {
        homeSwipeController.reset()
    }
    val homeNestedScroll = remember(homeSwipeController, homeListState, homeOverscroll) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (currentUiMode is HomeUiMode.Home && source == NestedScrollSource.UserInput) {
                    homeSwipeController.onPreScrollDelta(available.y)
                }
                if (homeOverscroll?.isInProgress != true) return Offset.Zero
                var forwarded = Offset.Zero
                val consumed = homeOverscroll.applyToScroll(Offset(0f, available.y), source) { delta ->
                    forwarded = delta
                    delta
                }
                return consumed - forwarded
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (currentUiMode is HomeUiMode.Home && source == NestedScrollSource.UserInput) {
                    if (homeSwipeController.onPostScroll(
                            consumedY = consumed.y,
                            availableY = available.y,
                            canScrollForward = homeListState.canScrollForward,
                            canScrollBackward = homeListState.canScrollBackward,
                        ) &&
                        currentHomePrefs.resolvedSwipe(
                            if (available.y < 0f) HomeSwipeDirection.UP else HomeSwipeDirection.DOWN,
                        ) != QuickButtonAction.None
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
                return homeOverscroll?.applyToScroll(Offset(0f, available.y), source) { Offset.Zero }
                    ?: Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (currentUiMode is HomeUiMode.Home) {
                    val direction = homeSwipeController.onPreFling(
                        velocityY = available.y,
                        canScrollForward = homeListState.canScrollForward,
                        canScrollBackward = homeListState.canScrollBackward,
                    )
                    val action = when (direction) {
                        SwipeDirection.UP -> currentHomePrefs.resolvedSwipe(HomeSwipeDirection.UP)
                        SwipeDirection.DOWN -> currentHomePrefs.resolvedSwipe(HomeSwipeDirection.DOWN)
                        null -> QuickButtonAction.None
                    }
                    if (action != QuickButtonAction.None) {
                        currentRunGestureAction(action)
                        homeOverscroll?.applyToFling(Velocity(0f, available.y)) { Velocity.Zero }
                        return Velocity(0f, available.y)
                    }
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                homeSwipeController.onPostFling()
                homeOverscroll?.applyToFling(Velocity(0f, available.y)) { Velocity.Zero }
                return if (homeOverscroll == null) Velocity.Zero else Velocity(0f, available.y)
            }
        }
    }

    val effectiveDimPercent = effectiveWallpaperDimPercent(
        baseDimPercent = homePrefs.wallpaperDimPercent,
        nightDimEnabled = homePrefs.wallpaperNightDimEnabled,
        nightDimPercent = homePrefs.wallpaperNightDimPercent,
        startMinutes = homePrefs.wallpaperNightDimStartMinutes,
        endMinutes = homePrefs.wallpaperNightDimEndMinutes,
        nowMinutes = localMinutesOfDay(nowMillis),
    )
    val dimAlphaState = animateFloatAsState(
        targetValue = effectiveDimPercent / 100f,
        animationSpec = tween(durationMillis = 400),
        label = "wallpaper_dim",
    )
    val bottomBarMode = BottomBarMode.fromId(homePrefs.bottomBarMode)
    val assistantSearchEngine = remember(homePrefs.assistantSearchEngine) {
        AssistantSearchEngine.fromId(homePrefs.assistantSearchEngine)
    }
    val homeDarkText = LocalHomeDarkText.current
    val use24hClock = remember(homePrefs.clockFormat, nowMillis, context) {
        ClockFormat.fromId(homePrefs.clockFormat).is24Hour(context)
    }
    CompositionLocalProvider(
        LocalUse24hClock provides use24hClock,
        LocalIconPackKey provides activeIconPackKey,
        LocalIconGeneration provides iconGeneration,
        LocalNotificationBadgeStyle provides homePrefs.resolvedNotificationBadgeStyle,
        LocalOverlayText provides if (homeDarkText) LightWallpaperOverlayText else WallpaperOverlayText,
        LocalInvertOutlineIcons provides homeDarkText,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val alpha = dimAlphaState.value
                    if (alpha > 0f) {
                        drawRect(Color.Black.copy(alpha = alpha))
                    }
                },
        ) {
        // 1. Immersive Wallpaper-First Home Layer
        AreaTextScale(homePrefs.homeTextScale) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = homeAlphaState.value
                    val s = homeScaleState.value
                    scaleX = s
                    scaleY = s
                    translationY = homeOffsetYState.value
                }
                .then(
                    if (!showHomeContent) {
                        Modifier.clearAndSetSemantics { hideFromAccessibility() }
                    } else {
                        Modifier
                    }
                )
                .pointerInput(showHomeContent) {
                    if (!showHomeContent) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
                }
                .pointerInput(swipeThresholdPx, modals.sortFavoritesMode) {
                    if (modals.sortFavoritesMode) return@pointerInput
                    var totalDx = 0f
                    var totalDy = 0f
                    var triggered = false
                    var startedInCarousel = false
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            totalDx = 0f
                            totalDy = 0f
                            triggered = false
                            startedInCarousel = carouselBoundsHolder.rect != Rect.Zero &&
                                carouselBoundsHolder.rect.contains(startOffset)
                        },
                        onDrag = { change, dragAmount ->
                            if (triggered || startedInCarousel || change.isConsumed || currentUiMode !is HomeUiMode.Home) {
                                return@detectDragGestures
                            }
                            totalDx += dragAmount.x
                            totalDy += dragAmount.y
                            val absX = abs(totalDx)
                            val absY = abs(totalDy)
                            if (maxOf(absX, absY) >= swipeThresholdPx) {
                                triggered = true
                                change.consume()
                                val direction = when {
                                    absY >= absX && totalDy > 0f -> HomeSwipeDirection.DOWN
                                    absY >= absX -> HomeSwipeDirection.UP
                                    totalDx > 0f -> HomeSwipeDirection.RIGHT
                                    else -> HomeSwipeDirection.LEFT
                                }
                                currentRunGestureAction(currentHomePrefs.resolvedSwipe(direction))
                            }
                        },
                    )
                }
                .pointerInput(
                    homePrefs.doubleTapToLock,
                    modals.sortFavoritesMode,
                ) {
                    if (modals.sortFavoritesMode) return@pointerInput
                    detectTapGestures(
                        onDoubleTap = if (homePrefs.doubleTapToLock) {
                            { tapOffset ->
                                if (currentUiMode is HomeUiMode.Home &&
                                    (carouselBoundsHolder.rect == Rect.Zero ||
                                        !carouselBoundsHolder.rect.contains(tapOffset))
                                ) {
                                    if (!ScreenLockAccessibilityService.lockScreen()) {
                                        modals.open(SettingsSheet.AccessibilityDisclosure)
                                    }
                                }
                            }
                        } else {
                            null
                        },
                        onLongPress = { tapOffset ->
                            if (currentUiMode is HomeUiMode.Home &&
                                (carouselBoundsHolder.rect == Rect.Zero ||
                                    !carouselBoundsHolder.rect.contains(tapOffset))
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                modals.showHomeMenu = true
                            }
                        },
                    )
                },
        ) {
            val showBottomBar = bottomBarMode != BottomBarMode.NONE
            var dismissedMediaKey by remember { mutableStateOf<String?>(null) }
            val currentMediaKey = mediaState?.let(::mediaDismissKey)
            // Written and read only inside the effect, so tracking it never recomposes Home.
            var previousMediaState by remember { mutableStateOf<MediaPlaybackState?>(null) }
            LaunchedEffect(mediaState) {
                dismissedMediaKey = nextDismissedMediaKey(dismissedMediaKey, previousMediaState, mediaState)
                previousMediaState = mediaState
            }
            val mediaWidgetStyle = homePrefs.resolvedMediaWidgetStyle
            val expandedMedia = mediaWidgetStyle == MediaWidgetStyle.EXPANDED
            LaunchedEffect(mediaWidgetStyle) {
                viewModel.setMediaWidgetStyle(mediaWidgetStyle)
            }
            val showMedia = homePrefs.showMediaWidget &&
                mediaState != null &&
                currentMediaKey != dismissedMediaKey
            val showQuickButton = homePrefs.showQuickButton
            val hasBottomDock = showQuickButton || showMedia || showChipsAtBottom || showBottomBar
            var bottomDockHeightPx by remember { mutableIntStateOf(0) }
            LaunchedEffect(hasBottomDock) {
                if (!hasBottomDock) bottomDockHeightPx = 0
            }
            var topChipsHeightPx by remember { mutableIntStateOf(0) }
            LaunchedEffect(showChipsAtTop) {
                if (!showChipsAtTop) topChipsHeightPx = 0
            }
            val topChipsHeightDp = with(density) { topChipsHeightPx.toDp() }
            val renderQuickChipsRow: @Composable (PaddingValues) -> Unit = { padding ->
                QuickChipsRow(
                    chips = resolvedQuickChips,
                    hubNotificationCount = hubNotifications.size,
                    isTorchOn = isTorchOn,
                    notificationPreviews = notificationPreviews,
                    showNotificationBadges = homePrefs.showNotificationPreviews,
                    badgeStyle = homePrefs.resolvedNotificationBadgeStyle,
                    shape = homePrefs.resolvedQuickChipsShape,
                    alignment = homePrefs.resolvedQuickChipsAlignment,
                    displayMode = homePrefs.resolvedQuickChipsDisplayMode,
                    contentPadding = padding,
                    onActionClick = { action ->
                        when (action) {
                            QuickChipAction.ALL_APPS -> viewModel.openAlphabetList()
                            QuickChipAction.TIMELINE -> viewModel.openTimeline()
                            QuickChipAction.HUB -> viewModel.openNotificationHub()
                            QuickChipAction.WIDGETS -> viewModel.openWidgets()
                            QuickChipAction.ADD_TODO -> modals.openNewTodo()
                            QuickChipAction.TORCH -> {
                                val next = context.toggleTorch(!isTorchOn)
                                if (next != null) {
                                    isTorchOn = next
                                } else {
                                    context.showToast(resources.getString(R.string.toast_no_torch))
                                }
                            }
                            QuickChipAction.SEARCH -> viewModel.openSearch()
                            QuickChipAction.SETTINGS -> {
                                viewModel.returnHome()
                                onNavigateToSettings(null)
                            }
                        }
                    },
                    onAppClick = { app -> launchApp(app, false) },
                    onCustomizeChips = { modals.open(SettingsSheet.EditQuickChips) },
                )
            }
            var lastMediaState by remember { mutableStateOf<MediaPlaybackState?>(null) }
            if (mediaState != null) {
                lastMediaState = mediaState
            }
            val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val bottomDockHeightDp = with(density) { bottomDockHeightPx.toDp() }
            val bottomListPadding = maxOf(
                32.dp + navBarBottomDp,
                bottomDockHeightDp + 16.dp,
            ) + if (modals.sortFavoritesMode) 140.dp else 0.dp

            val (defaultStartPad, defaultEndPad) = listInsets(
                leftHandMode = railVisibility.activeSide == RailSide.LEFT,
                railVisible = homePrefs.showAlphabetOnHome,
            )
            val (appsStartPad, appsEndPad) = listInsets(
                leftHandMode = railVisibility.activeSide == RailSide.LEFT,
                railVisible = homePrefs.showAlphabetOnHome,
                sidePaddingDp = homePrefs.listSidePaddingDp,
            )
            val listStartPad = maxOf(defaultStartPad, animatedWideSidePad)
            val listEndPad = maxOf(defaultEndPad, animatedWideSidePad)
            val contentStartPad = maxOf(appsStartPad, animatedWideSidePad)
            val contentEndPad = maxOf(appsEndPad, animatedWideSidePad)
            val dockHorizontalPad = (24.dp - animatedWideSidePad).coerceAtLeast(0.dp)
            val quickButtonHorizontalPad = (64.dp - animatedWideSidePad).coerceAtLeast(0.dp)
            val containerSize = LocalWindowInfo.current.containerSize
            val containerHeightDp = with(density) { containerSize.height.toDp() }
            val fillRowWidth = wideLayout.twoColumnActive ||
                shouldFillRowWidth(with(density) { containerSize.width.toDp() })
            val homeIconSize = (homePrefs.homeIconSizeDp * wideLayout.iconScale).dp
            val safeTopInsets = if (homePrefs.hideStatusBar) {
                WindowInsets.displayCutout
            } else {
                WindowInsets.statusBars.union(WindowInsets.displayCutout)
            }
            val safeTopDp = safeTopInsets.asPaddingValues().calculateTopPadding()
            val topChipsOffsetDp = maxOf(safeTopDp + 8.dp, 16.dp)
            val minTopContentPaddingDp = if (showChipsAtTop && !modals.sortFavoritesMode) {
                (topChipsOffsetDp - safeTopDp) + topChipsHeightDp + 16.dp
            } else {
                16.dp
            }
            val contentTopPaddingDp = (containerHeightDp * topSpacerFraction - safeTopDp)
                .coerceAtLeast(minTopContentPaddingDp)

            CompositionLocalProvider(LocalIsHomeSurface provides true) {
                LazyColumn(
                    state = homeListState,
                    overscrollEffect = null,
                contentPadding = PaddingValues(
                    top = contentTopPaddingDp,
                    bottom = bottomListPadding,
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = safeTopDp)
                    .pointerInput(homeListState, homeSwipeController, modals.sortFavoritesMode) {
                        if (modals.sortFavoritesMode) return@pointerInput
                        try {
                            awaitEachGesture {
                                awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial,
                                )
                                homeSwipeController.onGestureStart(
                                    isScrollInProgress = homeListState.isScrollInProgress,
                                    canScrollForward = homeListState.canScrollForward,
                                    canScrollBackward = homeListState.canScrollBackward,
                                )
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.changes.size > 1 ||
                                        event.changes.any { it.changedToUpIgnoreConsumed() && it.isConsumed }
                                    ) {
                                        homeSwipeController.onGestureCancel()
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        } finally {
                            homeSwipeController.onGestureCancel()
                        }
                    }
                    .overscroll(homeOverscroll)
                    .then(
                        if (modals.sortFavoritesMode) Modifier
                        else Modifier.nestedScroll(homeNestedScroll),
                    ),
            ) {
                if (homePrefs.showClock) {
                    item(key = "home_clock_header") {
                        ClockBatteryHeader(
                            onClockClick = openClockAppWithPref,
                            onDateClick = {
                                viewModel.openTimeline()
                            },
                            onClockLongClick = { onNavigateToSettings(Setting.CLOCK_STYLE) },
                            clockFontPreset = homePrefs.clockFontPreset,
                            clockFontWeight = homePrefs.clockFontWeight,
                            clockFontCustomName = homePrefs.clockFontCustomName,
                            appFontPreset = homePrefs.appFontPreset,
                            clockStyle = homePrefs.clockStyle,
                            clockFormat = homePrefs.clockFormat,
                            showDate = homePrefs.showDate,
                            showNextAlarm = homePrefs.showNextAlarm,
                            weather = if (homePrefs.showWeather) weatherSnapshot else null,
                            weatherTempUnit = homePrefs.resolvedWeatherTempUnit,
                            onWeatherClick = openWeatherAppWithPref,
                            onWeatherLongClick = { modals.showWeatherDetails = true },
                            enabledSystemMetrics = homePrefs.headerSystemMetrics,
                            activeSystemMetric = homePrefs.resolvedActiveSystemMetric,
                            onSelectSystemMetric = viewModel::setHeaderActiveSystemMetric,
                            onSystemInfoLongClick = { snapshot ->
                                modals.systemInfoSheetSnapshot = snapshot
                            },
                            modifier = Modifier.padding(start = listStartPad, end = listEndPad),
                        )
                    }
                }

                if (showChipsBelowClock) {
                    item(key = "home_quick_chips_below_clock") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (homePrefs.showClock) {
                                Spacer(modifier = Modifier.height(14.dp))
                            }
                            renderQuickChipsRow(PaddingValues(start = listStartPad, end = listEndPad))
                            Spacer(
                                modifier = Modifier.height(
                                    if (hasCarouselWidgets || hasGlanceContent) 14.dp else 12.dp,
                                ),
                            )
                        }
                    }
                }

                if (hasCarouselWidgets) {
                    item(key = "home_widget_carousel") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = listStartPad, end = listEndPad),
                        ) {
                            if (homePrefs.showClock && !showChipsBelowClock) {
                                Spacer(modifier = Modifier.height(14.dp))
                            }
                            HomeWidgetCarousel(
                                hasGlanceContent = hasGlanceContent,
                                glanceContent = {
                                    HomeGlanceSection(
                                        upcomingItem = upcomingItem,
                                        todoTasks = todoTasks,
                                        nowMillis = nowMillis,
                                        inCarousel = true,
                                        onOpenTimeline = { viewModel.openTimeline() },
                                        onOpenCalendarEvent = { item ->
                                            openCalendarEventWithPref(
                                                item.event.eventId,
                                                item.event.startMillis,
                                                item.event.endMillis,
                                            )
                                        },
                                        onCompleteUpcomingTask = { task -> viewModel.toggleTodoTask(task) },
                                        onToggleTask = { task -> viewModel.toggleTodoTask(task) },
                                        onEditTask = { task -> modals.openEditTodo(task) },
                                        onAddTask = { modals.openNewTodo() },
                                        onClearDoneTasks = { viewModel.clearDoneTodoTasks() },
                                    )
                                },
                                widgets = resolvedHomeWidgets,
                                hostManager = hostManager,
                                carouselHeight = carouselHeight,
                                monochromeTheme = homePrefs.widgetMonochromeTheme,
                                cornerRadiusDp = homePrefs.widgetCornerRadiusDp,
                                onOpenWidgetManager = { modals.open(SettingsSheet.EditWidgets) },
                                onBoundsChanged = { carouselBoundsHolder.rect = it },
                                dotsContentDescription = stringResource(R.string.edit_widgets_carousel_dots_cd),
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                } else if (hasGlanceContent) {
                    item(key = "home_glance_section") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = listStartPad, end = listEndPad),
                        ) {
                            if (homePrefs.showClock && !showChipsBelowClock) {
                                Spacer(modifier = Modifier.height(14.dp))
                            }
                            HomeGlanceSection(
                                upcomingItem = upcomingItem,
                                todoTasks = todoTasks,
                                nowMillis = nowMillis,
                                onOpenTimeline = { viewModel.openTimeline() },
                                onOpenCalendarEvent = { item ->
                                    openCalendarEventWithPref(
                                        item.event.eventId,
                                        item.event.startMillis,
                                        item.event.endMillis,
                                    )
                                },
                                onCompleteUpcomingTask = { task -> viewModel.toggleTodoTask(task) },
                                onToggleTask = { task -> viewModel.toggleTodoTask(task) },
                                onEditTask = { task -> modals.openEditTodo(task) },
                                onAddTask = { modals.openNewTodo() },
                                onClearDoneTasks = { viewModel.clearDoneTodoTasks() },
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                } else if (homePrefs.showClock && !showChipsBelowClock) {
                    item(key = "home_header_spacer") {
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }

                if (showChipsAboveFavorites) {
                    item(key = "home_quick_chips") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            renderQuickChipsRow(PaddingValues(start = listStartPad, end = listEndPad))
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }

                if (homePrefs.showFavoritesOnHome) {
                    val favoritesVerticalPadding = homePrefs.resolvedFavoritesSpacing.verticalPaddingDp.dp
                    val displayedEntries = if (modals.sortFavoritesMode) sortFavorites else homeEntries
                    if (displayedEntries.isEmpty()) {
                        item(key = "home_empty_favorites") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = contentStartPad, end = contentEndPad),
                            ) {
                                Text(
                                    text = stringResource(R.string.home_empty_favorites),
                                    style = MaterialTheme.typography.bodyMedium.copy(shadow = LocalOverlayText.current.shadow),
                                    color = LocalOverlayText.current.textDim,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                                Text(
                                    text = stringResource(
                                        if (modals.sortFavoritesMode) {
                                            R.string.sort_favorites_empty_hint
                                        } else {
                                            R.string.home_empty_drawer_hint
                                        },
                                    ),
                                    style = MaterialTheme.typography.bodySmall.copy(shadow = LocalOverlayText.current.shadow),
                                    color = LocalOverlayText.current.textDim,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    } else {
                        val sorting = modals.sortFavoritesMode
                        val noOp: () -> Unit = {}
                        val renderEntry: @Composable (HomeEntry) -> Unit = { entry ->
                            when (entry) {
                                is HomeEntry.App -> {
                                    val resolved = entry.appInfo
                                    val notifCount = if (homePrefs.showNotificationPreviews) {
                                        notificationPreviews[resolved.appKey]?.count ?: 0
                                    } else {
                                        0
                                    }
                                    ExpandableAppRow(
                                        app = resolved,
                                        badgeCount = notifCount,
                                        notifications = inlineNotifications[resolved.appKey].orEmpty(),
                                        inlineEnabled = homePrefs.inlineNotificationsFavorites && !sorting,
                                        expanded = resolved.appKey in expandedFavoriteKeys,
                                        onExpandedChange = { open ->
                                            expandedFavoriteKeys = if (open) {
                                                expandedFavoriteKeys + resolved.appKey
                                            } else {
                                                expandedFavoriteKeys - resolved.appKey
                                            }
                                        },
                                        actions = inlineNotificationActions,
                                        nowMillis = nowMillis,
                                        showIcon = homePrefs.showFavoriteIcons,
                                        showLabel = homePrefs.showFavoriteLabels,
                                        fillWidth = fillRowWidth,
                                        iconSize = homeIconSize,
                                        onClick = if (sorting) noOp else { { launchApp(resolved, false) } },
                                        onLongClick = if (sorting) {
                                            noOp
                                        } else {
                                            {
                                                modals.modalFolderContextId = null
                                                modals.modalApp = resolved
                                            }
                                        },
                                        onSwipeAction = if (sorting) {
                                            noOp
                                        } else {
                                            {
                                                modals.modalFolderContextId = null
                                                modals.modalApp = resolved
                                            }
                                        },
                                        swipeDirection = if (homePrefs.leftHandMode) -1f else 1f,
                                        verticalPadding = favoritesVerticalPadding,
                                    )
                                }

                                is HomeEntry.Folder -> {
                                    val folderNotifCount = aggregateFolderNotifications(
                                        folderApps = entry.apps,
                                        previews = notificationPreviews,
                                        showPreviews = homePrefs.showNotificationPreviews,
                                    )
                                    FolderRow(
                                        folder = entry,
                                        notificationCount = folderNotifCount,
                                        showIcon = homePrefs.showFavoriteIcons,
                                        showLabel = homePrefs.showFavoriteLabels,
                                        fillWidth = fillRowWidth,
                                        iconSize = homeIconSize,
                                        onClick = if (sorting) noOp else { { openFolder(entry.id) } },
                                        onLongClick = if (sorting) noOp else { { modals.editingFolderId = entry.id } },
                                        onSwipeAction = if (sorting) noOp else { { modals.editingFolderId = entry.id } },
                                        swipeDirection = if (homePrefs.leftHandMode) -1f else 1f,
                                        verticalPadding = favoritesVerticalPadding,
                                        folderIconStyle = homePrefs.resolvedFolderIconStyle,
                                    )
                                }

                                is HomeEntry.Shortcut -> {
                                    HomeShortcutRow(
                                        entry = entry,
                                        showIcon = homePrefs.showFavoriteIcons,
                                        showLabel = homePrefs.showFavoriteLabels,
                                        fillWidth = fillRowWidth,
                                        iconSize = homeIconSize,
                                        onClick = if (sorting) noOp else { { launchHomeShortcut(entry) } },
                                        onLongClick = if (sorting) noOp else { { modals.modalShortcut = entry } },
                                        onSwipeAction = if (sorting) noOp else { { modals.modalShortcut = entry } },
                                        swipeDirection = if (homePrefs.leftHandMode) -1f else 1f,
                                        verticalPadding = favoritesVerticalPadding,
                                    )
                                }
                            }
                        }
                        if (sorting) {
                            itemsIndexed(
                                items = sortFavorites,
                                key = { _, entry -> entry.stableKey },
                            ) { index, entry ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = contentStartPad, end = contentEndPad),
                                ) {
                                    SortableFavoriteRow(
                                        dragDropState = favoritesSortDragState,
                                        listIndex = favoritesStartIndex + index,
                                        onRemove = { removeSortEntry(entry) },
                                        onRename = if (entry is HomeEntry.App) {
                                            { modals.renameApp = (entry as HomeEntry.App).appInfo }
                                        } else {
                                            null
                                        },
                                    ) {
                                        renderEntry(entry)
                                    }
                                }
                            }
                        } else if (wideLayout.twoColumnActive) {
                            val pairedEntries = homeEntries.chunked(2)
                            items(
                                items = pairedEntries,
                                key = { "home_pair:" + it.first().stableKey },
                            ) { pair ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = contentStartPad, end = contentEndPad),
                                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                                ) {
                                    Box(modifier = Modifier.weight(1f)) { renderEntry(pair[0]) }
                                    if (pair.size > 1) {
                                        Box(modifier = Modifier.weight(1f)) { renderEntry(pair[1]) }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            items(
                                items = homeEntries,
                                key = { it.stableKey },
                            ) { entry ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = contentStartPad, end = contentEndPad),
                                ) {
                                    renderEntry(entry)
                                }
                            }
                        }
                    }
                }
            }
            }

            if (modals.sortFavoritesMode) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = animatedWideContentWidth)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(
                            horizontal = dockHorizontalPad,
                            vertical = if (wideLayout.compactHeight) 10.dp else 18.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(
                        if (wideLayout.compactHeight) 8.dp else 10.dp,
                    ),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SortModePill(
                            text = stringResource(R.string.edit_favorites_add_apps),
                            iconRes = R.drawable.ic_add,
                            compact = true,
                            modifier = Modifier.weight(1f),
                            onClick = { showPickAppsSheet = true },
                        )
                        SortModePill(
                            text = stringResource(R.string.new_folder),
                            iconRes = R.drawable.ic_folder,
                            compact = true,
                            modifier = Modifier.weight(1f),
                            onClick = { showNewFolderSheet = true },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SortModePill(
                            text = stringResource(R.string.edit_favorites_sort_az),
                            iconRes = R.drawable.ic_sort_by_alpha,
                            compact = true,
                            modifier = Modifier.weight(1f),
                            onClick = { sortSortFavorites() },
                        )
                        SortModePill(
                            text = stringResource(R.string.action_cancel),
                            compact = true,
                            modifier = Modifier.weight(1f),
                            onClick = { modals.sortFavoritesMode = false },
                        )
                    }
                    SortModePill(
                        text = stringResource(R.string.save_order),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { saveSortOrder() },
                    )
                }
            }

            if (modals.sortFavoritesMode && showPickAppsSheet) {
                NiagaraBottomSheet(
                    onDismiss = { showPickAppsSheet = false },
                    sheetGesturesEnabled = false,
                ) {
                    CompositionLocalProvider(LocalIconPackKey provides activeIconPackKey) {
                        val initialSelectedKeys = remember(showPickAppsSheet) {
                            sortFavorites.mapNotNullTo(HashSet()) { entry ->
                                (entry as? HomeEntry.App)?.appInfo?.appKey
                            }
                        }
                        PickFavoriteAppsSheet(
                            allApps = allApps,
                            initialSelectedKeys = initialSelectedKeys,
                            onSave = { selected -> applyPickedSortApps(selected) },
                            onDismiss = { showPickAppsSheet = false },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            if (modals.sortFavoritesMode && showNewFolderSheet) {
                NiagaraBottomSheet(
                    onDismiss = { showNewFolderSheet = false },
                    sheetGesturesEnabled = false,
                ) {
                    CompositionLocalProvider(LocalIconPackKey provides activeIconPackKey) {
                        EditFolderSheet(
                            isNewFolder = true,
                            initialName = "",
                            initialApps = emptyList(),
                            allApps = allApps,
                            onSave = { name, apps, placement, customIcon ->
                                addPendingFolder(name, apps, placement, customIcon)
                            },
                            onUngroup = null,
                            onDelete = null,
                            onDismiss = { showNewFolderSheet = false },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            if (showChipsAtTop && !modals.sortFavoritesMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(top = topChipsOffsetDp)
                        .onSizeChanged { topChipsHeightPx = if (showChipsAtTop) it.height else 0 },
                ) {
                    renderQuickChipsRow(PaddingValues(start = listStartPad, end = listEndPad))
                }
            }

            if (hasBottomDock && !modals.sortFavoritesMode) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = animatedWideContentWidth)
                        .fillMaxWidth()
                        .onSizeChanged { bottomDockHeightPx = if (hasBottomDock) it.height else 0 }
                        .navigationBarsPadding()
                        .padding(vertical = if (wideLayout.compactHeight) 10.dp else 18.dp),
                    verticalArrangement = Arrangement.spacedBy(
                        if (wideLayout.compactHeight) 8.dp else 12.dp,
                    ),
                ) {
                    if (showQuickButton) {
                        val tapAction = homePrefs.resolvedQuickButtonTap
                        val swipeUpAction = homePrefs.resolvedQuickButtonSwipeUp
                        val longPressAction = homePrefs.resolvedQuickButtonLongPress
                        val resolvedTapApp = remember(tapAction, allApps) {
                            (tapAction as? QuickButtonAction.LaunchApp)?.let { target ->
                                allApps.firstOrNull { it.appKey == target.appKey }
                            }
                        }
                        val resolvedSwipeUpApp = remember(swipeUpAction, allApps) {
                            (swipeUpAction as? QuickButtonAction.LaunchApp)?.let { target ->
                                allApps.firstOrNull { it.appKey == target.appKey }
                            }
                        }
                        val resolvedLongPressApp = remember(longPressAction, allApps) {
                            (longPressAction as? QuickButtonAction.LaunchApp)?.let { target ->
                                allApps.firstOrNull { it.appKey == target.appKey }
                            }
                        }
                        QuickActionButton(
                            tapAction = tapAction,
                            swipeUpAction = swipeUpAction,
                            longPressAction = longPressAction,
                            resolvedTapApp = resolvedTapApp,
                            resolvedSwipeUpApp = resolvedSwipeUpApp,
                            resolvedLongPressApp = resolvedLongPressApp,
                            hubNotificationCount = hubNotifications.size,
                            isTorchOn = isTorchOn,
                            onTap = { runGestureAction(tapAction) },
                            onSwipeUp = { runGestureAction(swipeUpAction) },
                            onLongClick = { runGestureAction(longPressAction) },
                            modifier = Modifier
                                .align(if (homePrefs.leftHandMode) Alignment.Start else Alignment.End)
                                .padding(horizontal = quickButtonHorizontalPad),
                        )
                    }

                    if (showChipsAtBottom) {
                        renderQuickChipsRow(PaddingValues(horizontal = dockHorizontalPad))
                    }

                    AnimatedVisibility(
                        visible = showMedia,
                        enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 3 },
                        exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 3 },
                        modifier = Modifier.padding(horizontal = dockHorizontalPad),
                    ) {
                        val activeMedia = mediaState ?: lastMediaState
                        if (activeMedia != null) {
                            val mediaWidgetVisible = showHomeContent && showMedia
                            if (expandedMedia) {
                                ExpandedMediaPlayerWidget(
                                    state = activeMedia,
                                    onPrevious = { viewModel.skipMediaPrevious() },
                                    onTogglePlayPause = { viewModel.toggleMediaPlayPause() },
                                    onNext = { viewModel.skipMediaNext() },
                                    onOpenApp = { viewModel.openMediaApp(context) },
                                    onSeek = { positionMs -> viewModel.seekMediaTo(positionMs) },
                                    onCustomAction = { action -> viewModel.sendMediaCustomAction(action) },
                                    onDismiss = {
                                        currentMediaKey?.let { dismissedMediaKey = it }
                                        viewModel.pauseMedia()
                                    },
                                    onLongClick = { modals.open(SettingsSheet.MediaWidgetStyle) },
                                    height = homePrefs.resolvedMediaWidgetHeight,
                                    // The expanded card's seek polling and squiggle frame loop only
                                    // run while Home content is showing and the card is not dismissed.
                                    isVisible = mediaWidgetVisible,
                                )
                            } else {
                                MediaPlayerWidget(
                                    state = activeMedia,
                                    onPrevious = { viewModel.skipMediaPrevious() },
                                    onTogglePlayPause = { viewModel.toggleMediaPlayPause() },
                                    onNext = { viewModel.skipMediaNext() },
                                    onOpenApp = { viewModel.openMediaApp(context) },
                                    onDismiss = {
                                        currentMediaKey?.let { dismissedMediaKey = it }
                                        viewModel.pauseMedia()
                                    },
                                    onLongClick = { modals.open(SettingsSheet.MediaWidgetStyle) },
                                )
                            }
                        }
                    }

                    when (bottomBarMode) {
                        BottomBarMode.SEARCH -> HomeSearchBar(
                            onSearchClick = { viewModel.openSearch() },
                            onVoiceClick = { openAssistantVoice() },
                            webSearchEnabled = homePrefs.searchWeb,
                            assistantAppLabel = resolvedAssistantLabel,
                            onSearchLongClick = if (homePrefs.searchWeb) {
                                { modals.open(SettingsSheet.SearchEngine) }
                            } else {
                                null
                            },
                            onVoiceLongClick = { modals.open(SettingsSheet.AssistantApp) },
                            modifier = Modifier.padding(horizontal = dockHorizontalPad),
                        )
                        BottomBarMode.GEMINI -> {
                            val isGeminiAssistant =
                                (customAssistantApp == null && selectedAssistantEngine == AssistantSearchEngine.GEMINI) ||
                                    customAssistantApp?.packageName in AssistantSearchEngine.GEMINI.appPackages
                            GeminiBar(
                                onAskClick = { openAssistantText() },
                                onVoiceClick = { openAssistantVoice() },
                                onLiveClick = { openAssistantApp() },
                                assistantApp = resolvedAssistantApp,
                                assistantLabel = resolvedAssistantLabel,
                                showVoiceAndLiveActions = isGeminiAssistant,
                                onLongClick = { modals.open(SettingsSheet.AssistantApp) },
                                modifier = Modifier.padding(horizontal = dockHorizontalPad),
                            )
                        }
                        BottomBarMode.NONE -> Unit
                    }
                }
            }
        }
        }

        // 2. Alphabet Scrubbing & Scrollable A-Z List Overlay
        val isAlphabetActive = uiMode is HomeUiMode.AlphabetScrubbing || uiMode is HomeUiMode.AlphabetBrowse
        val isAlphabetVisible = uiMode is HomeUiMode.AlphabetBrowse ||
            (uiMode is HomeUiMode.AlphabetScrubbing && (uiMode as HomeUiMode.AlphabetScrubbing).entry != RailEntry.Favorites)
        var lastAlphabetMode by remember { mutableStateOf<HomeUiMode>(HomeUiMode.AlphabetBrowse()) }
        if (isAlphabetVisible) {
            lastAlphabetMode = uiMode
        }
        AnimatedVisibility(
            visible = isAlphabetVisible,
            enter = fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                scaleIn(tween(210, easing = FastOutSlowInEasing), initialScale = 0.96f),
            exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                scaleOut(tween(200, easing = FastOutSlowInEasing), targetScale = 0.96f),
        ) {
            AreaTextScale(homePrefs.drawerTextScale) {
                AlphabetOverlay(
                    mode = if (isAlphabetVisible) uiMode else lastAlphabetMode,
                    isActive = isAlphabetActive,
                    appIndex = appIndex,
                    leftHandMode = railVisibility.activeSide == RailSide.LEFT,
                    sidePaddingDp = homePrefs.listSidePaddingDp,
                    notificationPreviews = notificationPreviews,
                    showNotificationBadges = homePrefs.showNotificationPreviews,
                    inlineNotifications = inlineNotifications,
                    inlineNotificationsEnabled = homePrefs.inlineNotificationsAppList,
                    inlineNotificationActions = inlineNotificationActions,
                    nowMillis = nowMillis,
                    wideSidePaddingDp = wideLayout.wideSidePaddingDp,
                    iconSize = (homePrefs.drawerIconSizeDp * wideLayout.iconScale).dp,
                    twoColumn = wideLayout.twoColumnActive,
                    onAppClick = { launchApp(it, false) },
                    onAppLongClick = { modals.modalApp = it },
                    onFolderClick = { openFolder(it) },
                    onFolderLongClick = { modals.editingFolderId = it },
                    onShortcutClick = launchHomeShortcut,
                    onShortcutLongClick = { modals.modalShortcut = it },
                    onOpenRecentInstalls = { viewModel.openRecentInstalls() },
                    folderIconStyle = homePrefs.resolvedFolderIconStyle,
                    showIcons = homePrefs.showDrawerIcons,
                    showLabels = homePrefs.showDrawerLabels,
                    onOpenSettings = {
                        viewModel.returnHome()
                        onNavigateToSettings(null)
                    },
                    onReturnHome = { viewModel.returnHome() },
                    onOpenSearch = { viewModel.openSearch() },
                    onSetPrivateSpaceLocked = { locked -> viewModel.setPrivateSpaceLocked(locked) },
                    onOpenPrivateSpaceSettings = {
                        context.startSystemIntentSender(viewModel.privateSpaceSettingsIntent())
                    },
                    onOpenDefaultLauncherSettings = {
                        context.openDefaultLauncherSettings()
                    },
                )
            }
        }

        // 3. GPU-Driven Wave Alphabet Rail (optionally visible on Home, always touchable on edge)
        if (!modals.sortFavoritesMode && !isFullScreenLayer) {
            val isScrubbing = uiMode is HomeUiMode.AlphabetScrubbing
            val isAlphabetBrowse = uiMode is HomeUiMode.AlphabetBrowse
            val activeEntry = (uiMode as? HomeUiMode.AlphabetScrubbing)?.entry
            val currentRailEntry = when (val mode = uiMode) {
                HomeUiMode.Home -> RailEntry.Favorites
                is HomeUiMode.AlphabetScrubbing -> mode.entry
                is HomeUiMode.AlphabetBrowse -> when {
                    mode.scrollToLauncherFooter -> RailEntry.Launcher
                    mode.scrollToFoldersSection && appIndex.foldersHeaderRowIndex != null -> RailEntry.Folders
                    mode.scrollToWorkSection && appIndex.workHeaderRowIndex != null -> RailEntry.Work
                    mode.scrollToPrivateSection && appIndex.privateHeaderRowIndex != null -> RailEntry.Private
                    mode.targetSection != null -> RailEntry.Letter(mode.targetSection)
                    else -> appIndex.railEntries.firstOrNull {
                        it is RailEntry.Letter || it == RailEntry.Folders ||
                            it is RailEntry.Work || it is RailEntry.Private
                    }
                        ?: RailEntry.Favorites
                }
                else -> null
            }
            val restingAlpha = if (!isAlphabetBrowse && !isScrubbing) 0.58f else 0.78f

            if (!homePrefs.alphabetOnBothSides) {
                val isSingleVisible = railVisibility.leftVisible || railVisibility.rightVisible
                NiagaraWaveRail(
                    entries = appIndex.railEntries,
                    isVisible = isSingleVisible,
                    isScrubbing = isScrubbing,
                    activeEntry = activeEntry,
                    leftHandMode = homePrefs.leftHandMode,
                    onScrubStart = { viewModel.startScrubbing(it) },
                    onScrubMove = { viewModel.updateScrubbing(it) },
                    onScrubEnd = { viewModel.endScrubbing() },
                    allowSystemBackGesture = isAlphabetBrowse,
                    restingAlpha = restingAlpha,
                    isOnHome = isHomeUiMode,
                    restingPositionPercent = homePrefs.alphabetRailPositionPercent,
                    currentEntry = currentRailEntry,
                    engagementScale = wideLayout.railScale,
                    onAccessibilitySelect = { viewModel.jumpToRailEntry(it) },
                    edgeSizeDp = homePrefs.alphabetEdgeSizeDp,
                    modifier = Modifier
                        .align(if (homePrefs.leftHandMode) Alignment.CenterStart else Alignment.CenterEnd),
                )
            } else {
                NiagaraWaveRail(
                    entries = appIndex.railEntries,
                    isVisible = railVisibility.leftVisible,
                    isScrubbing = railVisibility.leftScrubbing,
                    activeEntry = if (railVisibility.leftScrubbing) activeEntry else null,
                    leftHandMode = true,
                    onScrubStart = { entry ->
                        activeScrubSide = RailSide.LEFT
                        viewModel.startScrubbing(entry)
                    },
                    onScrubMove = { entry ->
                        if (activeScrubSide == RailSide.LEFT) {
                            viewModel.updateScrubbing(entry)
                        }
                    },
                    onScrubEnd = {
                        if (activeScrubSide == RailSide.LEFT) {
                            viewModel.endScrubbing()
                        }
                    },
                    allowSystemBackGesture = isAlphabetBrowse,
                    restingAlpha = restingAlpha,
                    isOnHome = isHomeUiMode,
                    restingPositionPercent = homePrefs.alphabetRailPositionPercent,
                    currentEntry = currentRailEntry,
                    exposeSemantics = railVisibility.activeSide == RailSide.LEFT,
                    onAccessibilitySelect = { viewModel.jumpToRailEntry(it) },
                    edgeSizeDp = homePrefs.alphabetEdgeSizeDp,
                    scrubVisualState = if (shareScrubVisuals) dualScrubVisualState else null,
                    ownsRestingAnimation = !shareScrubVisuals || railVisibility.activeSide == RailSide.LEFT,
                    partnerRailVisible = shareScrubVisuals && (railVisibility.leftVisible || railVisibility.rightVisible),
                    engagementScale = wideLayout.railScale,
                    modifier = Modifier.align(Alignment.CenterStart),
                )
                NiagaraWaveRail(
                    entries = appIndex.railEntries,
                    isVisible = railVisibility.rightVisible,
                    isScrubbing = railVisibility.rightScrubbing,
                    activeEntry = if (railVisibility.rightScrubbing) activeEntry else null,
                    leftHandMode = false,
                    onScrubStart = { entry ->
                        activeScrubSide = RailSide.RIGHT
                        viewModel.startScrubbing(entry)
                    },
                    onScrubMove = { entry ->
                        if (activeScrubSide == RailSide.RIGHT) {
                            viewModel.updateScrubbing(entry)
                        }
                    },
                    onScrubEnd = {
                        if (activeScrubSide == RailSide.RIGHT) {
                            viewModel.endScrubbing()
                        }
                    },
                    allowSystemBackGesture = isAlphabetBrowse,
                    restingAlpha = restingAlpha,
                    isOnHome = isHomeUiMode,
                    restingPositionPercent = homePrefs.alphabetRailPositionPercent,
                    currentEntry = currentRailEntry,
                    exposeSemantics = railVisibility.activeSide == RailSide.RIGHT,
                    onAccessibilitySelect = { viewModel.jumpToRailEntry(it) },
                    edgeSizeDp = homePrefs.alphabetEdgeSizeDp,
                    scrubVisualState = if (shareScrubVisuals) dualScrubVisualState else null,
                    ownsRestingAnimation = !shareScrubVisuals || railVisibility.activeSide == RailSide.RIGHT,
                    partnerRailVisible = shareScrubVisuals && (railVisibility.leftVisible || railVisibility.rightVisible),
                    engagementScale = wideLayout.railScale,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
        }

        // 4. Recent Installs Overlay
        AnimatedVisibility(
            visible = uiMode is HomeUiMode.RecentInstalls,
            enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.96f),
            exit = fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                scaleOut(tween(180, easing = FastOutSlowInEasing), targetScale = 0.96f),
        ) {
            // Dark-scrim overlay: keep the white wallpaper text even on light wallpapers.
            CompositionLocalProvider(
                LocalOverlayText provides WallpaperOverlayText,
                LocalInvertOutlineIcons provides false,
            ) {
                AreaTextScale(homePrefs.drawerTextScale) {
                    RecentInstallsOverlay(
                        recentApps = appIndex.recentInstalls,
                        iconSize = homePrefs.drawerIconSizeDp.dp,
                        showIcons = homePrefs.showDrawerIcons,
                        showLabels = homePrefs.showDrawerLabels,
                        onAppClick = { launchApp(it, false) },
                        onAppLongClick = { modals.modalApp = it },
                        onClearAll = { viewModel.clearRecentInstalls() },
                        onBack = { viewModel.closeRecentInstalls() },
                    )
                }
            }
        }

        // 5. Search Overlay
        AnimatedVisibility(
            visible = uiMode is HomeUiMode.Search,
            enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 12 } +
                scaleIn(tween(240, easing = FastOutSlowInEasing), initialScale = 0.96f),
            exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 14 } +
                scaleOut(tween(200, easing = FastOutSlowInEasing), targetScale = 0.96f),
        ) {
            // Dark-scrim overlay: keep the white wallpaper text even on light wallpapers.
            CompositionLocalProvider(
                LocalOverlayText provides WallpaperOverlayText,
                LocalInvertOutlineIcons provides false,
                LocalHomeControlColors provides homeControlColorsOver(frosted = LocalWallpaperBlur.current.isOn),
            ) {
                AreaTextScale(homePrefs.drawerTextScale) {
                    HomeSearchLayer(
                        viewModel = viewModel,
                        hiddenAppKeys = hiddenAppKeys,
                        webSearchEnabled = homePrefs.searchWeb,
                        webSearchEngine = webSearchEngine,
                        assistantSearchEnabled = homePrefs.searchAssistant,
                        assistantSearchEngine = assistantSearchEngine,
                        iconSize = homePrefs.drawerIconSizeDp.dp,
                        preferredClockPackage = preferredClockPackage,
                        showIcons = homePrefs.showSearchIcons,
                        showLabels = homePrefs.showSearchLabels,
                        onLaunchApp = { launchApp(it, true) },
                        onLaunchSearchShortcut = launchSearchShortcut,
                        onOpenSheet = modals::open,
                        onAppLongClick = { modals.modalApp = it },
                    )
                }
            }
        }

        // 5b. Timeline Overlay
        AnimatedVisibility(
            visible = uiMode is HomeUiMode.Timeline,
            enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.96f),
            exit = fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                scaleOut(tween(180, easing = FastOutSlowInEasing), targetScale = 0.96f),
        ) {
            // Dark-scrim overlay: keep the white wallpaper text even on light wallpapers.
            CompositionLocalProvider(
                LocalOverlayText provides WallpaperOverlayText,
                LocalInvertOutlineIcons provides false,
                LocalHomeControlColors provides homeControlColorsOver(frosted = true),
            ) {
                HomeTimelineLayer(
                    viewModel = viewModel,
                    todoTasks = todoTasks,
                    calendarEvents = calendarEvents,
                    nowMillis = nowMillis,
                    onAddTask = { dayMillis -> modals.openNewTodo(dayMillis, EditorEntryKind.EVENT) },
                    onEditTask = { task -> modals.openEditTodo(task) },
                    onOpenSheet = modals::open,
                )
            }
        }

        // 5c. Notification Hub Overlay
        AnimatedVisibility(
            visible = uiMode is HomeUiMode.NotificationHub,
            enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.96f),
            exit = fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                scaleOut(tween(180, easing = FastOutSlowInEasing), targetScale = 0.96f),
        ) {
            // Dark-scrim overlay: keep the white wallpaper text even on light wallpapers.
            CompositionLocalProvider(
                LocalOverlayText provides WallpaperOverlayText,
                LocalInvertOutlineIcons provides false,
                LocalHomeControlColors provides homeControlColorsOver(frosted = true),
            ) {
                NotificationHubOverlay(
                    notifications = hubNotifications,
                    mutedPackages = homePrefs.mutedHubPackages,
                    allApps = allApps,
                    onOpenNotificationApp = openNotificationApp,
                    onDismissNotification = { key -> viewModel.dismissHubNotification(key) },
                    onDismissNotifications = { keys -> viewModel.dismissHubNotifications(keys) },
                    onClearAll = { viewModel.dismissAllHubNotifications() },
                    onMutePackage = { pkg, appLabel ->
                        viewModel.setHubPackageMuted(pkg, muted = true)
                        context.showToast(resources.getString(R.string.hub_mute_toast, appLabel))
                    },
                    onUnmutePackage = { pkg -> viewModel.setHubPackageMuted(pkg, muted = false) },
                    onClose = { viewModel.returnHome() },
                    onInvokeAction = invokeNotificationAction,
                    onStartReply = startNotificationReply,
                )
            }
        }

        // 5d. Widgets Overlay
        AnimatedVisibility(
            visible = uiMode is HomeUiMode.Widgets,
            enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.96f),
            exit = fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                scaleOut(tween(180, easing = FastOutSlowInEasing), targetScale = 0.96f),
        ) {
            // Dark-scrim overlay: keep the white wallpaper text even on light wallpapers.
            CompositionLocalProvider(
                LocalOverlayText provides WallpaperOverlayText,
                LocalInvertOutlineIcons provides false,
                LocalHomeControlColors provides homeControlColorsOver(frosted = true),
            ) {
                HomeWidgetsLayer(
                    viewModel = viewModel,
                    widgets = resolvedOverlayWidgets,
                    homePrefs = homePrefs,
                    allApps = allApps,
                    activeIconPackKey = activeIconPackKey,
                )
            }
        }

        HomeModalsHost(
            modals = modals,
            viewModel = viewModel,
            uiMode = uiMode,
            homeEntries = homeEntries,
            folders = folders,
            resolvedFolders = resolvedFolders,
            resolvedFolderWidgets = resolvedFolderWidgets,
            folderAppsByFolderId = folderAppsByFolderId,
            folderIdsByAppKey = folderIdsByAppKey,
            favoriteKeys = favoriteKeys,
            hiddenAppKeys = hiddenAppKeys,
            homeShortcutKeys = homeShortcutKeys,
            homePrefs = homePrefs,
            allApps = allApps,
            activeIconPackKey = activeIconPackKey,
            notificationPreviews = notificationPreviews,
            inlineNotifications = inlineNotifications,
            inlineNotificationActions = inlineNotificationActions,
            nowMillis = nowMillis,
            weatherSnapshot = weatherSnapshot,
            onOpenWeatherApp = openWeatherAppOrToast,
            onOpenSettings = { setting ->
                viewModel.returnHome()
                onNavigateToSettings(setting)
            },
            onLaunchApp = launchApp,
            onLaunchHomeShortcut = launchHomeShortcut,
            onExecutePendingMindfulLaunch = executePendingMindfulLaunch,
            onAppLabelRenamed = { app, label -> applyRenamedAppLabel(app, label) },
        )
        }
    }
}

internal fun computeFavoritesStartIndex(
    showClock: Boolean,
    hasCarouselWidgets: Boolean,
    hasGlanceContent: Boolean,
    hasChipsBelowClock: Boolean = false,
    hasChipsAboveFavorites: Boolean = false,
): Int {
    val hasWidgetOrGlance = hasCarouselWidgets || hasGlanceContent
    return (if (showClock) 1 else 0) +
        (if (hasChipsBelowClock) 1 else 0) +
        (if (hasWidgetOrGlance || (showClock && !hasChipsBelowClock)) 1 else 0) +
        (if (hasChipsAboveFavorites) 1 else 0)
}

internal fun computeHomeTopSpacerFraction(
    showClock: Boolean,
    clockPositionPercent: Int,
    hasCarouselWidgets: Boolean,
    carouselHeight: WidgetCarouselHeight,
    hasUpcomingCard: Boolean,
    hasTodoCard: Boolean,
    compactHeight: Boolean = false,
): Float {
    val baseFraction = when {
        hasCarouselWidgets -> when (carouselHeight) {
            WidgetCarouselHeight.COMPACT -> 0.17f
            WidgetCarouselHeight.MEDIUM -> 0.13f
            WidgetCarouselHeight.LARGE -> 0.09f
        }
        hasUpcomingCard && hasTodoCard -> 0.16f
        hasUpcomingCard || hasTodoCard -> 0.19f
        else -> 0.24f
    }
    val fraction = if (!showClock) {
        when {
            hasCarouselWidgets -> 0.06f
            hasUpcomingCard || hasTodoCard -> 0.10f
            else -> 0.14f
        }
    } else {
        val clamped = clockPositionPercent.coerceIn(
            MIN_CLOCK_POSITION_PERCENT,
            MAX_CLOCK_POSITION_PERCENT,
        )
        val minFraction = 0.04f
        val maxFraction = (baseFraction + 0.16f).coerceAtMost(0.40f)
        if (clamped <= DEFAULT_CLOCK_POSITION_PERCENT) {
            val t = clamped / DEFAULT_CLOCK_POSITION_PERCENT.toFloat()
            minFraction + (baseFraction - minFraction) * t
        } else {
            val t = (clamped - DEFAULT_CLOCK_POSITION_PERCENT) /
                (MAX_CLOCK_POSITION_PERCENT - DEFAULT_CLOCK_POSITION_PERCENT).toFloat()
            baseFraction + (maxFraction - baseFraction) * t
        }
    }
    return if (compactHeight) (fraction * 0.75f).coerceAtLeast(0.04f) else fraction
}

@Composable
private fun SortableFavoriteRow(
    dragDropState: DragDropListState,
    listIndex: Int,
    onRemove: () -> Unit,
    onRename: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    // The round buttons have no rim in the plain style and the glass one in the glass style.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (dragDropState.draggingItemIndex == listIndex) 1f else 0f)
            .offset { IntOffset(0, dragDropState.offsetForItem(listIndex).y) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f)) { content() }
        if (onRename != null) {
            Icon(
                painter = painterResource(R.drawable.ic_edit),
                contentDescription = stringResource(R.string.rename_app),
                tint = HomeTextColor.copy(alpha = 0.86f),
                modifier = Modifier
                    .padding(start = 2.dp, end = 2.dp)
                    .size(36.dp)
                    .homeControlSurface(fill = ButtonFill, rim = Color.Transparent, shape = CircleShape)
                    .clickable { onRename() }
                    .padding(8.dp),
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_drag_handle),
            contentDescription = stringResource(R.string.action_reorder),
            tint = HomeTextColor.copy(alpha = 0.72f),
            modifier = Modifier
                .padding(start = 2.dp, end = 2.dp)
                .size(36.dp)
                .homeControlSurface(fill = ButtonFill, rim = Color.Transparent, shape = CircleShape)
                .dragHandle(dragDropState, listIndex)
                .padding(5.dp),
        )
        Icon(
            painter = painterResource(R.drawable.ic_close),
            contentDescription = stringResource(R.string.action_remove),
            tint = HomeTextColor.copy(alpha = 0.72f),
            modifier = Modifier
                .padding(end = 10.dp)
                .size(36.dp)
                .homeControlSurface(fill = ButtonFill, rim = Color.Transparent, shape = CircleShape)
                .clickable { onRemove() }
                .padding(8.dp),
        )
    }
}

private data class PendingSortFolder(
    val tempId: Long,
    val name: String,
    val apps: List<FolderApp>,
    val placement: FolderPlacement,
    val customIcon: String?,
    val restoredEntries: List<HomeEntry>,
)

private data class PendingSortDrawerFolder(
    val name: String,
    val apps: List<AppInfo>,
    val customIcon: String?,
)

@Composable
private fun SortModePill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int? = null,
    compact: Boolean = false,
) {
    val shape = RoundedCornerShape(26.dp)
    Row(
        modifier = modifier
            .height(if (compact) 44.dp else 48.dp)
            .homeControlSurface(fill = ButtonFill, rim = HomeTextColor.copy(alpha = 0.22f), shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 6.dp else 0.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = HomeTextColor,
                modifier = Modifier.size(if (compact) 16.dp else 18.dp),
            )
            Spacer(modifier = Modifier.width(if (compact) 5.dp else 8.dp))
        }
        Text(
            text = text,
            color = HomeTextColor,
            style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

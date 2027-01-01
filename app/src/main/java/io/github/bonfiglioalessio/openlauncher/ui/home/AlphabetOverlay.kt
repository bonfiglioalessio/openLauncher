package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AlphabetListRow
import io.github.bonfiglioalessio.openlauncher.data.model.AppIndex
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FolderIconStyle
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.model.RailEntry
import io.github.bonfiglioalessio.openlauncher.data.model.aggregateFolderNotifications
import io.github.bonfiglioalessio.openlauncher.data.model.computeSectionChar
import io.github.bonfiglioalessio.openlauncher.data.notification.AppNotificationPreview
import io.github.bonfiglioalessio.openlauncher.data.notification.HubNotificationItem
import io.github.bonfiglioalessio.openlauncher.ui.components.AppRow
import io.github.bonfiglioalessio.openlauncher.ui.components.ButtonFill
import io.github.bonfiglioalessio.openlauncher.ui.components.ExpandableAppRow
import io.github.bonfiglioalessio.openlauncher.ui.components.FolderRow
import io.github.bonfiglioalessio.openlauncher.ui.components.HomeShortcutRow
import io.github.bonfiglioalessio.openlauncher.ui.components.InlineNotificationActions
import io.github.bonfiglioalessio.openlauncher.ui.components.resolveRowTouchTargetStyle
import io.github.bonfiglioalessio.openlauncher.ui.components.shouldFillRowWidth
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColorDim
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperTextShadow
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeControlColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalWallpaperBlur
import io.github.bonfiglioalessio.openlauncher.ui.theme.homeControlColorsOver
import io.github.bonfiglioalessio.openlauncher.ui.theme.homeControlSurface
import kotlin.math.abs

const val MIN_LIST_SIDE_PADDING_DP = 12
const val MAX_LIST_SIDE_PADDING_DP = 64
const val DEFAULT_LIST_SIDE_PADDING_DP = 24

fun clampListSidePaddingDp(dp: Int): Int =
    dp.coerceIn(MIN_LIST_SIDE_PADDING_DP, MAX_LIST_SIDE_PADDING_DP)

/**
 * Horizontal content insets (start, end) shared by the Home list and the A-Z app list. When
 * [railVisible], the rail side reserves the wave alphabet's 44dp touch strip and the left side
 * uses [sidePaddingDp]; without a shown rail the left edge uses [sidePaddingDp] while the right
 * edge keeps the standard margin.
 */
internal fun listInsets(
    leftHandMode: Boolean,
    railVisible: Boolean = true,
    sidePaddingDp: Int = DEFAULT_LIST_SIDE_PADDING_DP,
): Pair<Dp, Dp> {
    val sidePad = clampListSidePaddingDp(sidePaddingDp).dp
    return when {
        !railVisible -> sidePad to OppositeEdgeInset
        leftHandMode -> maxOf(RailEdgeInset, sidePad) to OppositeEdgeInset
        else -> sidePad to RailEdgeInset
    }
}

private val RailEdgeInset = 44.dp
private val OppositeEdgeInset = 24.dp

internal data class VisibleRowInfo(
    val index: Int,
    val offset: Int,
)

internal sealed interface AlphabetDisplayRow {
    val railEntry: RailEntry

    data class Single(
        val row: AlphabetListRow,
        override val railEntry: RailEntry,
    ) : AlphabetDisplayRow

    data class Pair(
        val first: AlphabetListRow,
        val second: AlphabetListRow?,
        override val railEntry: RailEntry,
    ) : AlphabetDisplayRow
}

@Immutable
internal data class AlphabetDisplayLayout(
    val rows: List<AlphabetDisplayRow>,
    val sectionRowIndices: Map<Char, Int>,
    val foldersHeaderRowIndex: Int?,
    val workHeaderRowIndex: Int?,
    val privateHeaderRowIndex: Int?,
    val launcherFooterRowIndex: Int,
) {
    fun targetIndexFor(entry: RailEntry): Int? = when (entry) {
        is RailEntry.Letter -> sectionRowIndices[entry.char]
        RailEntry.Folders -> foldersHeaderRowIndex
        RailEntry.Work -> workHeaderRowIndex
        RailEntry.Private -> privateHeaderRowIndex
        RailEntry.Launcher -> launcherFooterRowIndex
        RailEntry.Favorites -> null
    }
}

private fun railEntryForRow(row: AlphabetListRow): RailEntry = when (row) {
    is AlphabetListRow.Header -> RailEntry.Letter(row.char)
    is AlphabetListRow.App -> RailEntry.Letter(row.app.sectionChar)
    is AlphabetListRow.Shortcut -> RailEntry.Letter(row.sectionChar)
    is AlphabetListRow.Folder -> row.sectionChar?.let { RailEntry.Letter(it) } ?: RailEntry.Folders
    AlphabetListRow.FoldersHeader -> RailEntry.Folders
    AlphabetListRow.WorkHeader,
    is AlphabetListRow.WorkApp,
    is AlphabetListRow.WorkShortcut -> RailEntry.Work
    is AlphabetListRow.PrivateHeader,
    is AlphabetListRow.PrivateApp,
    AlphabetListRow.PrivateLockAction -> RailEntry.Private
    AlphabetListRow.LauncherFooter -> RailEntry.Launcher
}

private fun isPairableDrawerItem(row: AlphabetListRow): Boolean = when (row) {
    is AlphabetListRow.App,
    is AlphabetListRow.Shortcut,
    is AlphabetListRow.Folder,
    is AlphabetListRow.WorkApp,
    is AlphabetListRow.WorkShortcut,
    is AlphabetListRow.PrivateApp -> true
    is AlphabetListRow.Header,
    AlphabetListRow.FoldersHeader,
    AlphabetListRow.WorkHeader,
    is AlphabetListRow.PrivateHeader,
    AlphabetListRow.PrivateLockAction,
    AlphabetListRow.LauncherFooter -> false
}

private fun alphabetRowKey(row: AlphabetListRow): String = when (row) {
    is AlphabetListRow.Header -> "header_${row.char}"
    is AlphabetListRow.App -> "app_${row.app.appKey}"
    is AlphabetListRow.Shortcut -> "shortcut_${row.entry.shortcut.shortcutKey}"
    is AlphabetListRow.Folder -> "folder_${row.folder.id}"
    AlphabetListRow.FoldersHeader -> "folders_header"
    AlphabetListRow.WorkHeader -> "work_header"
    is AlphabetListRow.WorkApp -> "work_app_${row.app.appKey}"
    is AlphabetListRow.WorkShortcut -> "work_shortcut_${row.entry.shortcut.shortcutKey}"
    is AlphabetListRow.PrivateHeader -> "private_header"
    is AlphabetListRow.PrivateApp -> "private_app_${row.app.appKey}"
    AlphabetListRow.PrivateLockAction -> "private_lock_action"
    AlphabetListRow.LauncherFooter -> "launcher_footer"
}

internal fun buildAlphabetDisplayLayout(
    appIndex: AppIndex,
    twoColumn: Boolean,
): AlphabetDisplayLayout {
    if (!twoColumn) {
        return AlphabetDisplayLayout(
            rows = appIndex.flatRows.map { AlphabetDisplayRow.Single(it, railEntryForRow(it)) },
            sectionRowIndices = appIndex.sectionRowIndices,
            foldersHeaderRowIndex = appIndex.foldersHeaderRowIndex,
            workHeaderRowIndex = appIndex.workHeaderRowIndex,
            privateHeaderRowIndex = appIndex.privateHeaderRowIndex,
            launcherFooterRowIndex = appIndex.launcherFooterRowIndex,
        )
    }

    val rows = ArrayList<AlphabetDisplayRow>(appIndex.flatRows.size)
    val sectionRowIndices = LinkedHashMap<Char, Int>(appIndex.sectionRowIndices.size)
    var foldersHeaderRowIndex: Int? = null
    var workHeaderRowIndex: Int? = null
    var privateHeaderRowIndex: Int? = null
    var launcherFooterRowIndex = 0
    var pendingFirst: AlphabetListRow? = null
    var pendingEntry: RailEntry? = null

    fun flushPending() {
        val first = pendingFirst ?: return
        val entry = pendingEntry ?: return
        rows.add(AlphabetDisplayRow.Pair(first, second = null, railEntry = entry))
        pendingFirst = null
        pendingEntry = null
    }

    for (row in appIndex.flatRows) {
        val entry = railEntryForRow(row)
        if (isPairableDrawerItem(row)) {
            val first = pendingFirst
            if (first != null && pendingEntry == entry) {
                rows.add(AlphabetDisplayRow.Pair(first, second = row, railEntry = entry))
                pendingFirst = null
                pendingEntry = null
            } else {
                flushPending()
                pendingFirst = row
                pendingEntry = entry
            }
        } else {
            flushPending()
            val displayIndex = rows.size
            when (row) {
                is AlphabetListRow.Header -> sectionRowIndices[row.char] = displayIndex
                AlphabetListRow.FoldersHeader -> foldersHeaderRowIndex = displayIndex
                AlphabetListRow.WorkHeader -> workHeaderRowIndex = displayIndex
                is AlphabetListRow.PrivateHeader -> privateHeaderRowIndex = displayIndex
                AlphabetListRow.LauncherFooter -> launcherFooterRowIndex = displayIndex
                else -> Unit
            }
            rows.add(AlphabetDisplayRow.Single(row, entry))
        }
    }
    flushPending()

    return AlphabetDisplayLayout(
        rows = rows,
        sectionRowIndices = sectionRowIndices,
        foldersHeaderRowIndex = foldersHeaderRowIndex,
        workHeaderRowIndex = workHeaderRowIndex,
        privateHeaderRowIndex = privateHeaderRowIndex,
        launcherFooterRowIndex = launcherFooterRowIndex,
    )
}

internal fun resolveDisplayedScrubEntry(
    activeEntry: RailEntry?,
    layout: AlphabetDisplayLayout,
    visibleRows: List<VisibleRowInfo>,
    firstVisibleItemIndex: Int,
): RailEntry? {
    if (activeEntry == null) return null
    if (activeEntry == RailEntry.Favorites) return RailEntry.Favorites
    if (visibleRows.isEmpty()) return activeEntry

    val targetRowIndex = layout.targetIndexFor(activeEntry)
    if (targetRowIndex != null && visibleRows.any { it.index == targetRowIndex && it.offset >= 0 }) {
        return activeEntry
    }

    return layout.rows.getOrNull(firstVisibleItemIndex)?.railEntry ?: activeEntry
}

internal fun resolveDisplayedScrubEntry(
    activeEntry: RailEntry?,
    appIndex: AppIndex,
    visibleRows: List<VisibleRowInfo>,
    firstVisibleItemIndex: Int,
): RailEntry? = resolveDisplayedScrubEntry(
    activeEntry = activeEntry,
    layout = buildAlphabetDisplayLayout(appIndex, twoColumn = false),
    visibleRows = visibleRows,
    firstVisibleItemIndex = firstVisibleItemIndex,
)

internal fun computeRowEdgeAlpha(
    centerY: Float,
    viewportHeight: Float,
    topClearPx: Float,
    topFadeEndPx: Float,
    bottomClearPx: Float,
    bottomFadeHeightPx: Float,
): Float {
    val topSpan = (topFadeEndPx - topClearPx).coerceAtLeast(1f)
    val topFactor = ((centerY - topClearPx) / topSpan).coerceIn(0f, 1f)

    val bottomFadeStart = viewportHeight - bottomFadeHeightPx
    val bottomFadeEnd = viewportHeight - bottomClearPx
    val bottomSpan = (bottomFadeEnd - bottomFadeStart).coerceAtLeast(1f)
    val bottomFactor = ((bottomFadeEnd - centerY) / bottomSpan).coerceIn(0f, 1f)

    return (topFactor * bottomFactor).coerceIn(0f, 1f)
}

@Composable
fun AlphabetOverlay(
    mode: HomeUiMode,
    appIndex: AppIndex,
    leftHandMode: Boolean,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onOpenRecentInstalls: () -> Unit,
    onOpenSettings: () -> Unit,
    onReturnHome: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    onFolderClick: (Long) -> Unit = {},
    onFolderLongClick: (Long) -> Unit = {},
    onShortcutClick: (HomeEntry.Shortcut) -> Unit = {},
    onShortcutLongClick: (HomeEntry.Shortcut) -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onSetPrivateSpaceLocked: (Boolean) -> Unit = {},
    onOpenPrivateSpaceSettings: (() -> Unit)? = null,
    onOpenDefaultLauncherSettings: () -> Unit = {},
    notificationPreviews: Map<String, AppNotificationPreview> = emptyMap(),
    showNotificationBadges: Boolean = false,
    inlineNotifications: Map<String, List<HubNotificationItem>> = emptyMap(),
    /** Settings → Notifications → App list: one expandable inline-notification row at a time. */
    inlineNotificationsEnabled: Boolean = false,
    inlineNotificationActions: InlineNotificationActions? = null,
    nowMillis: Long = 0L,
    folderIconStyle: FolderIconStyle = FolderIconStyle.CARD,
    sidePaddingDp: Int = DEFAULT_LIST_SIDE_PADDING_DP,
    showIcons: Boolean = true,
    showLabels: Boolean = true,
    /** Symmetric side padding that centers the app list on wide screens (like Home). */
    wideSidePaddingDp: Int = 0,
    /** Icon size for drawer rows, scaled on wide screens. */
    iconSize: Dp = 32.dp,
    /** Lay out contiguous drawer items in two columns on wide screens. */
    twoColumn: Boolean = false,
) {
    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val screenHeightDp = with(density) { containerSize.height.toDp().value }
    val fillRowWidth = twoColumn || wideSidePaddingDp > 0 ||
        shouldFillRowWidth(with(density) { containerSize.width.toDp() })
    val isScrubbing = mode is HomeUiMode.AlphabetScrubbing
    val activeEntry = (mode as? HomeUiMode.AlphabetScrubbing)?.entry
    val displayLayout = remember(appIndex, twoColumn) {
        buildAlphabetDisplayLayout(appIndex, twoColumn)
    }

    BackHandler(enabled = isActive, onBack = onReturnHome)

    // One row open at a time: the list is long. Scrubbing or leaving the list closes it.
    var expandedAppKey by remember { mutableStateOf<String?>(null) }
    val canExpandRows = isActive && !isScrubbing
    LaunchedEffect(canExpandRows) {
        if (!canExpandRows) expandedAppKey = null
    }

    val otherSectionsAlphaState = animateFloatAsState(
        targetValue = if (isScrubbing) 0f else 1f,
        animationSpec = if (isScrubbing) snap() else tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "otherSectionsAlpha",
    )

    val initialTargetIndex = remember(displayLayout) {
        when (mode) {
            is HomeUiMode.AlphabetScrubbing -> displayLayout.targetIndexFor(mode.entry) ?: 0
            is HomeUiMode.AlphabetBrowse -> when {
                mode.scrollToLauncherFooter -> displayLayout.launcherFooterRowIndex
                mode.scrollToFoldersSection -> displayLayout.foldersHeaderRowIndex ?: 0
                mode.scrollToWorkSection -> displayLayout.workHeaderRowIndex ?: 0
                mode.scrollToPrivateSection -> displayLayout.privateHeaderRowIndex ?: 0
                mode.targetSection != null -> displayLayout.sectionRowIndices[mode.targetSection] ?: 0
                else -> 0
            }
            else -> 0
        }.coerceIn(0, (displayLayout.rows.size - 1).coerceAtLeast(0))
    }

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialTargetIndex)
    val sectionNudgeY = remember { Animatable(0f) }
    val nudgePx = with(density) { 14.dp.toPx() }
    val topClearPx = with(density) { 44.dp.toPx() }
    val topFadeEndPx = with(density) { 104.dp.toPx() }
    val bottomFadeHeightPx = with(density) { 56.dp.toPx() }
    val bottomClearPx = with(density) { 14.dp.toPx() }
    var lastRailOrder by remember { mutableIntStateOf(-1) }
    var lastRequestedScrollIndex by remember(displayLayout) { mutableIntStateOf(-1) }

    val displayedScrubEntryState = remember(displayLayout, activeEntry) {
        derivedStateOf {
            val visibleRows = listState.layoutInfo.visibleItemsInfo.map {
                VisibleRowInfo(index = it.index, offset = it.offset)
            }
            resolveDisplayedScrubEntry(
                activeEntry = activeEntry,
                layout = displayLayout,
                visibleRows = visibleRows,
                firstVisibleItemIndex = listState.firstVisibleItemIndex,
            )
        }
    }

    // Request scroll synchronously before layout so fast scrubbing stays locked to activeEntry in the same frame
    SideEffect {
        if (activeEntry == null || activeEntry == RailEntry.Favorites) {
            lastRequestedScrollIndex = -1
        } else {
            val targetIndex = displayLayout.targetIndexFor(activeEntry)
            if (targetIndex != null && targetIndex in displayLayout.rows.indices && targetIndex != lastRequestedScrollIndex) {
                lastRequestedScrollIndex = targetIndex
                listState.requestScrollToItem(targetIndex)
            }
        }
    }

    // Directional micro-nudge when stepping between sections while scrubbing
    LaunchedEffect(activeEntry, appIndex) {
        val entry = activeEntry ?: return@LaunchedEffect
        if (entry == RailEntry.Favorites) return@LaunchedEffect

        val railOrder = appIndex.railEntries.indexOf(entry)
        val direction = when {
            lastRailOrder < 0 -> 0f
            railOrder > lastRailOrder -> 1f
            railOrder < lastRailOrder -> -1f
            else -> 0f
        }
        lastRailOrder = railOrder

        if (direction != 0f) {
            sectionNudgeY.snapTo(direction * nudgePx)
            sectionNudgeY.animateTo(0f, tween(durationMillis = 110))
        }
    }

    LaunchedEffect(mode, displayLayout) {
        if (mode is HomeUiMode.AlphabetBrowse) {
            lastRailOrder = -1
            val targetIndex = when {
                mode.scrollToLauncherFooter -> displayLayout.launcherFooterRowIndex
                mode.scrollToFoldersSection -> displayLayout.foldersHeaderRowIndex
                mode.scrollToWorkSection -> displayLayout.workHeaderRowIndex
                mode.scrollToPrivateSection -> displayLayout.privateHeaderRowIndex
                mode.targetSection != null -> displayLayout.sectionRowIndices[mode.targetSection] ?: 0
                else -> null
            }
            if (targetIndex != null && targetIndex in displayLayout.rows.indices &&
                listState.firstVisibleItemIndex != targetIndex
            ) {
                listState.requestScrollToItem(targetIndex)
            }
        }
    }

    // After the system confirms an unlock, bring the freshly revealed Private section into view.
    val privateHeaderIndex = displayLayout.privateHeaderRowIndex
    val privateHeader = (privateHeaderIndex?.let { displayLayout.rows.getOrNull(it) } as? AlphabetDisplayRow.Single)
        ?.row as? AlphabetListRow.PrivateHeader
    val isPrivateLocked = privateHeader?.takeUnless { it.requiresDefaultHome }?.isLocked
    var previousPrivateLocked by remember { mutableStateOf(isPrivateLocked) }
    LaunchedEffect(isPrivateLocked) {
        val wasLocked = previousPrivateLocked
        previousPrivateLocked = isPrivateLocked
        if (wasLocked == true && isPrivateLocked == false && isActive && !isScrubbing &&
            privateHeaderIndex != null
        ) {
            listState.animateScrollToItem(privateHeaderIndex)
        }
    }

    val topPad = if (screenHeightDp <= 640f) {
        minOf(screenHeightDp * 0.24f, 96f).dp
    } else {
        (screenHeightDp * 0.24f).dp
    }
    val bottomPad = if (screenHeightDp <= 640f) {
        minOf(screenHeightDp * 0.44f, 180f).dp
    } else {
        (screenHeightDp * 0.44f).dp
    }
    val (startPad, endPad) = listInsets(leftHandMode, sidePaddingDp = sidePaddingDp)
    val widePad = wideSidePaddingDp.dp
    val listStartPad = maxOf(startPad, widePad)
    val listEndPad = maxOf(endPad, widePad)
    val swipeBackThresholdPx = with(density) { 64.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LocalOverlayText.current.listScrim)
            .pointerInput(leftHandMode, isScrubbing, isActive) {
                if (isScrubbing || !isActive) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var totalDx = 0f
                    var totalDy = 0f
                    var fired = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed || change.isConsumed) break
                        val delta = change.positionChange()
                        totalDx += delta.x
                        totalDy += delta.y
                        if (!fired && abs(totalDx) > abs(totalDy) * 1.4f) {
                            val swipeToHome = if (leftHandMode) {
                                totalDx < -swipeBackThresholdPx
                            } else {
                                totalDx > swipeBackThresholdPx
                            }
                            if (swipeToHome) {
                                fired = true
                                change.consume()
                                onReturnHome()
                            }
                        }
                    }
                }
            },
    ) {
        LazyColumn(
            state = listState,
            userScrollEnabled = !isScrubbing,
            contentPadding = PaddingValues(
                top = topPad,
                bottom = bottomPad,
                start = listStartPad,
                end = listEndPad,
            ),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = sectionNudgeY.value },
        ) {
            itemsIndexed(
                items = displayLayout.rows,
                key = { _, displayRow ->
                    when (displayRow) {
                        is AlphabetDisplayRow.Single -> alphabetRowKey(displayRow.row)
                        is AlphabetDisplayRow.Pair -> "pair_${alphabetRowKey(displayRow.first)}"
                    }
                },
                contentType = { _, displayRow ->
                    when (displayRow) {
                        is AlphabetDisplayRow.Pair -> 6
                        is AlphabetDisplayRow.Single -> when (displayRow.row) {
                            is AlphabetListRow.Header -> 0
                            is AlphabetListRow.App,
                            is AlphabetListRow.Shortcut,
                            is AlphabetListRow.Folder,
                            is AlphabetListRow.WorkApp,
                            is AlphabetListRow.WorkShortcut,
                            is AlphabetListRow.PrivateApp -> 1
                            AlphabetListRow.LauncherFooter -> 2
                            AlphabetListRow.WorkHeader,
                            AlphabetListRow.FoldersHeader -> 3
                            is AlphabetListRow.PrivateHeader -> 4
                            AlphabetListRow.PrivateLockAction -> 5
                        }
                    }
                },
            ) { rowIndex, displayRow ->
                val isPrivateRow = displayRow.railEntry == RailEntry.Private
                val isFolderRow = displayRow.railEntry == RailEntry.Folders

                // Read inside graphicsLayer blocks only, so scrolling never recomposes rows.
                fun rowBaseAlpha(): Float {
                    val isRowActive = when (val entry = displayedScrubEntryState.value) {
                        null -> true
                        RailEntry.Favorites -> false
                        else -> displayRow.railEntry == entry
                    }
                    return if (isRowActive) 1f else otherSectionsAlphaState.value
                }

                fun rowEdgeAlpha(baseAlpha: Float): Float {
                    if (isScrubbing || baseAlpha <= 0f) return 1f
                    val layoutInfo = listState.layoutInfo
                    val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == rowIndex }
                    val viewportH = layoutInfo.viewportSize.height.toFloat()
                    if (itemInfo == null || viewportH <= 0f) return 1f
                    val centerY = layoutInfo.beforeContentPadding + itemInfo.offset + itemInfo.size * 0.5f
                    return computeRowEdgeAlpha(
                        centerY = centerY,
                        viewportHeight = viewportH,
                        topClearPx = topClearPx,
                        topFadeEndPx = topFadeEndPx,
                        bottomClearPx = bottomClearPx,
                        bottomFadeHeightPx = bottomFadeHeightPx,
                    )
                }

                val renderItemRow: @Composable (AlphabetListRow) -> Unit = { itemRow ->
                    when (itemRow) {
                        is AlphabetListRow.App,
                        is AlphabetListRow.WorkApp,
                        is AlphabetListRow.PrivateApp -> {
                            val appItem = when (itemRow) {
                                is AlphabetListRow.WorkApp -> itemRow.app
                                is AlphabetListRow.PrivateApp -> itemRow.app
                                else -> (itemRow as AlphabetListRow.App).app
                            }
                            val badgeCount = if (showNotificationBadges) {
                                notificationPreviews[appItem.appKey]?.count ?: 0
                            } else {
                                0
                            }
                            if (inlineNotificationsEnabled && inlineNotificationActions != null) {
                                ExpandableAppRow(
                                    app = appItem,
                                    badgeCount = badgeCount,
                                    notifications = inlineNotifications[appItem.appKey].orEmpty(),
                                    inlineEnabled = true,
                                    expanded = expandedAppKey == appItem.appKey,
                                    onExpandedChange = { open ->
                                        expandedAppKey = when {
                                            open -> appItem.appKey
                                            expandedAppKey == appItem.appKey -> null
                                            else -> expandedAppKey
                                        }
                                    },
                                    actions = inlineNotificationActions,
                                    nowMillis = nowMillis,
                                    toggleEnabled = canExpandRows,
                                    showIcon = showIcons,
                                    showLabel = showLabels,
                                    fillWidth = fillRowWidth,
                                    iconSize = iconSize,
                                    onClick = { onAppClick(appItem) },
                                    onLongClick = { onAppLongClick(appItem) },
                                    onSwipeAction = { onAppLongClick(appItem) },
                                    swipeDirection = if (leftHandMode) -1f else 1f,
                                )
                            } else {
                                AppRow(
                                    app = appItem,
                                    notificationCount = badgeCount,
                                    showIcon = showIcons,
                                    showLabel = showLabels,
                                    fillWidth = fillRowWidth,
                                    iconSize = iconSize,
                                    onClick = { onAppClick(appItem) },
                                    onLongClick = { onAppLongClick(appItem) },
                                    onSwipeAction = { onAppLongClick(appItem) },
                                    swipeDirection = if (leftHandMode) -1f else 1f,
                                )
                            }
                        }

                        is AlphabetListRow.Shortcut,
                        is AlphabetListRow.WorkShortcut -> {
                            val entry = when (itemRow) {
                                is AlphabetListRow.WorkShortcut -> itemRow.entry
                                else -> (itemRow as AlphabetListRow.Shortcut).entry
                            }
                            HomeShortcutRow(
                                entry = entry,
                                iconSize = iconSize,
                                showIcon = showIcons,
                                showLabel = showLabels,
                                fillWidth = fillRowWidth,
                                onClick = { onShortcutClick(entry) },
                                onLongClick = { onShortcutLongClick(entry) },
                                onSwipeAction = { onShortcutLongClick(entry) },
                                swipeDirection = if (leftHandMode) -1f else 1f,
                            )
                        }

                        is AlphabetListRow.Folder -> {
                            val folder = itemRow.folder
                            val folderNotifCount = aggregateFolderNotifications(
                                folderApps = folder.apps,
                                previews = notificationPreviews,
                                showPreviews = showNotificationBadges,
                            )
                            FolderRow(
                                folder = folder,
                                notificationCount = folderNotifCount,
                                showIcon = showIcons,
                                showLabel = showLabels,
                                fillWidth = fillRowWidth,
                                iconSize = iconSize,
                                onClick = { onFolderClick(folder.id) },
                                onLongClick = { onFolderLongClick(folder.id) },
                                onSwipeAction = { onFolderLongClick(folder.id) },
                                swipeDirection = if (leftHandMode) -1f else 1f,
                                folderIconStyle = folderIconStyle,
                            )
                        }

                        else -> Unit
                    }
                }

                Box(
                    modifier = Modifier
                        // Inline folders sit inside the A-Z list: no placement animations, so fast
                        // scrubbing never animates them. Folders in the dedicated section keep them.
                        .then(
                            if (isPrivateRow || (isFolderRow && appIndex.foldersHaveOwnSection)) {
                                Modifier.animateItem()
                            } else {
                                Modifier
                            }
                        )
                        .graphicsLayer {
                            val baseAlpha = rowBaseAlpha()
                            alpha = baseAlpha * rowEdgeAlpha(baseAlpha)
                        },
                ) {
                    when (displayRow) {
                        is AlphabetDisplayRow.Pair -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(24.dp),
                            ) {
                                Box(modifier = Modifier.weight(1f)) { renderItemRow(displayRow.first) }
                                if (displayRow.second != null) {
                                    Box(modifier = Modifier.weight(1f)) { renderItemRow(displayRow.second) }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }

                        is AlphabetDisplayRow.Single -> when (val row = displayRow.row) {
                            is AlphabetListRow.Header -> {
                                Text(
                                    text = row.char.toString(),
                                    style = MaterialTheme.typography.titleLarge.copy(shadow = LocalOverlayText.current.shadow),
                                    color = LocalOverlayText.current.textDim,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .padding(top = 18.dp, bottom = 6.dp)
                                        .semantics { heading() },
                                )
                            }

                            is AlphabetListRow.App,
                            is AlphabetListRow.WorkApp,
                            is AlphabetListRow.PrivateApp,
                            is AlphabetListRow.Shortcut,
                            is AlphabetListRow.WorkShortcut,
                            is AlphabetListRow.Folder -> renderItemRow(row)

                            AlphabetListRow.FoldersHeader -> {
                                ProfileSectionHeader(
                                    iconRes = R.drawable.ic_folder,
                                    title = stringResource(R.string.drawer_folders_section_title),
                                    fillWidth = fillRowWidth,
                                )
                            }

                            AlphabetListRow.WorkHeader -> {
                                ProfileSectionHeader(
                                    iconRes = R.drawable.ic_work,
                                    title = stringResource(R.string.work_section_title),
                                    fillWidth = fillRowWidth,
                                )
                            }

                            is AlphabetListRow.PrivateHeader -> {
                                PrivateSpaceHeader(
                                    isLocked = row.isLocked,
                                    requiresDefaultHome = row.requiresDefaultHome,
                                    onSetLocked = onSetPrivateSpaceLocked,
                                    onOpenSettings = onOpenPrivateSpaceSettings,
                                    onOpenDefaultLauncherSettings = onOpenDefaultLauncherSettings,
                                    iconSize = iconSize,
                                    showIcons = showIcons,
                                    fillWidth = fillRowWidth,
                                )
                            }

                            AlphabetListRow.PrivateLockAction -> {
                                FooterActionRow(
                                    iconRes = R.drawable.ic_lock,
                                    label = stringResource(R.string.private_lock_short),
                                    onClick = { onSetPrivateSpaceLocked(true) },
                                    iconSize = iconSize,
                                    onClickLabel = stringResource(R.string.private_lock),
                                    showIcon = showIcons,
                                    showLabel = showLabels,
                                    fillWidth = fillRowWidth,
                                )
                            }

                            AlphabetListRow.LauncherFooter -> {
                                Column(modifier = Modifier.padding(top = 24.dp)) {
                                    LauncherFooterSection(
                                        onOpenRecentInstalls = onOpenRecentInstalls,
                                        onOpenSettings = onOpenSettings,
                                        iconSize = iconSize,
                                        showIcons = showIcons,
                                        showLabels = showLabels,
                                        fillWidth = fillRowWidth,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val searchBtnInteraction = remember { MutableInteractionSource() }
        // The drawer's wallpaper is blurred whenever the blur is on, also when Home's is not.
        CompositionLocalProvider(
            LocalHomeControlColors provides homeControlColorsOver(frosted = LocalWallpaperBlur.current.isOn),
        ) {
            Box(
                modifier = Modifier
                    .align(if (leftHandMode) Alignment.BottomStart else Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(
                        start = if (leftHandMode) 64.dp else 0.dp,
                        end = if (leftHandMode) 0.dp else 64.dp,
                        bottom = 28.dp,
                    )
                    .size(52.dp)
                    .graphicsLayer { alpha = otherSectionsAlphaState.value }
                    .homeControlSurface(
                        fill = ButtonFill,
                        rim = HomeTextColor.copy(alpha = 0.22f),
                        shape = CircleShape,
                    )
                    .clickable(
                        interactionSource = searchBtnInteraction,
                        indication = null,
                        enabled = !isScrubbing && isActive,
                        onClick = onOpenSearch,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = stringResource(R.string.search_placeholder),
                    tint = HomeTextColor,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun LauncherFooterSection(
    onOpenRecentInstalls: () -> Unit,
    onOpenSettings: () -> Unit,
    iconSize: Dp,
    showIcons: Boolean = true,
    showLabels: Boolean = true,
    fillWidth: Boolean = true,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleMedium.copy(shadow = LocalOverlayText.current.shadow),
            color = LocalOverlayText.current.textDim,
            modifier = Modifier
                .padding(bottom = 12.dp)
                .semantics { heading() },
        )
        FooterActionRow(
            iconRes = R.drawable.ic_history,
            label = stringResource(R.string.recent_installs),
            onClick = onOpenRecentInstalls,
            iconSize = iconSize,
            showIcon = showIcons,
            showLabel = showLabels,
            fillWidth = fillWidth,
        )
        FooterActionRow(
            iconRes = R.drawable.ic_settings,
            label = stringResource(R.string.settings),
            onClick = onOpenSettings,
            iconSize = iconSize,
            showIcon = showIcons,
            showLabel = showLabels,
            fillWidth = fillWidth,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FooterActionRow(
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
    iconSize: Dp,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    showIcon: Boolean = true,
    showLabel: Boolean = true,
    fillWidth: Boolean = true,
) {
    val effectiveShowLabel = showLabel || !showIcon
    val iconOnly = showIcon && !effectiveShowLabel && subtitle.isNullOrBlank()
    val touchStyle = resolveRowTouchTargetStyle(
        fillWidth = fillWidth,
        showIcon = showIcon,
        iconOnly = iconOnly,
        verticalPadding = 12.dp,
    )
    Row(
        modifier = modifier
            .then(if (touchStyle.fillWidth) Modifier.fillMaxWidth() else Modifier)
            .defaultMinSize(minWidth = touchStyle.minWidth, minHeight = touchStyle.minHeight)
            .then(if (touchStyle.clipRounded) Modifier.clip(RoundedCornerShape(12.dp)) else Modifier)
            .then(if (!effectiveShowLabel) Modifier.semantics { contentDescription = label } else Modifier)
            .combinedClickable(
                onClickLabel = onClickLabel,
                onLongClickLabel = onLongClickLabel,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(top = 12.dp, bottom = 12.dp, end = touchStyle.endPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showIcon) {
            Box(
                modifier = Modifier.size(iconSize),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = LocalOverlayText.current.text,
                    modifier = Modifier.size(iconSize * 0.8125f),
                )
            }
        }
        if (effectiveShowLabel || subtitle != null) {
            if (showIcon) {
                Spacer(modifier = Modifier.width(18.dp))
            }
            Column(modifier = Modifier.weight(1f, fill = touchStyle.fillWidth)) {
                if (effectiveShowLabel) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge.copy(shadow = LocalOverlayText.current.shadow),
                        color = LocalOverlayText.current.text,
                    )
                }
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(shadow = LocalOverlayText.current.shadow),
                        color = LocalOverlayText.current.textDim,
                    )
                }
            }
        }
    }
}

/**
 * Section header shared by the Work and Private sections so both read as plain wallpaper
 * typography (icon + title, like the A–Z letter headers).
 */
@Composable
private fun ProfileSectionHeader(
    iconRes: Int,
    title: String,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = true,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = 40.dp)
            .padding(top = 24.dp, bottom = 8.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = LocalOverlayText.current.textDim,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(shadow = LocalOverlayText.current.shadow),
            color = LocalOverlayText.current.textDim,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .weight(1f, fill = fillWidth)
                .semantics { heading() },
        )
    }
}

/**
 * Private Space header in the drawer's own vocabulary (outline icon + text, no filled surfaces).
 * Unlocked: the same typographic header as Work; the "Lock" action is a footer-style row closing
 * the section. Locked: a single footer-style row ("Private" / "Tap to unlock") that triggers the
 * system unlock challenge. Long-press (or the accessibility action) opens Private Space settings.
 */
@Composable
private fun PrivateSpaceHeader(
    isLocked: Boolean,
    requiresDefaultHome: Boolean,
    onSetLocked: (Boolean) -> Unit,
    onOpenSettings: (() -> Unit)?,
    onOpenDefaultLauncherSettings: () -> Unit,
    iconSize: Dp,
    modifier: Modifier = Modifier,
    showIcons: Boolean = true,
    fillWidth: Boolean = true,
) {
    val title = stringResource(R.string.private_section_title)
    if (requiresDefaultHome) {
        val requiresDefaultSubtitle = stringResource(R.string.private_requires_default_home)
        FooterActionRow(
            iconRes = R.drawable.ic_lock,
            label = title,
            subtitle = requiresDefaultSubtitle,
            onClick = onOpenDefaultLauncherSettings,
            iconSize = iconSize,
            onClickLabel = stringResource(R.string.settings_default_launcher),
            onLongClick = null,
            showIcon = showIcons,
            showLabel = true,
            fillWidth = fillWidth,
            modifier = modifier
                .padding(top = 12.dp)
                .semantics {
                    heading()
                    stateDescription = requiresDefaultSubtitle
                },
        )
        return
    }
    val stateLabel = stringResource(
        if (isLocked) R.string.private_locked_state else R.string.private_unlocked_state
    )
    val settingsLabel = stringResource(R.string.private_settings)
    val headerSemantics = Modifier.semantics {
        heading()
        stateDescription = stateLabel
        if (onOpenSettings != null) {
            customActions = listOf(
                CustomAccessibilityAction(settingsLabel) {
                    onOpenSettings()
                    true
                },
            )
        }
    }

    if (isLocked) {
        FooterActionRow(
            iconRes = R.drawable.ic_lock,
            label = title,
            subtitle = stringResource(R.string.private_tap_to_unlock),
            onClick = { onSetLocked(false) },
            iconSize = iconSize,
            onClickLabel = stringResource(R.string.private_unlock),
            onLongClick = onOpenSettings,
            onLongClickLabel = settingsLabel.takeIf { onOpenSettings != null },
            showIcon = showIcons,
            showLabel = true,
            fillWidth = fillWidth,
            modifier = modifier
                .padding(top = 12.dp)
                .then(headerSemantics),
        )
        return
    }

    ProfileSectionHeader(
        iconRes = R.drawable.ic_lock_open,
        title = title,
        fillWidth = fillWidth,
        modifier = modifier
            .pointerInput(onOpenSettings) {
                if (onOpenSettings != null) detectTapGestures(onLongPress = { onOpenSettings() })
            }
            .then(headerSemantics),
    )
}

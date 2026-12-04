package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AlphabetListRow
import io.github.bonfiglioalessio.openlauncher.data.model.AppIndex
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.RailEntry
import io.github.bonfiglioalessio.openlauncher.ui.components.AppRow
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColorDim
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperTextShadow
import kotlin.math.abs

internal data class VisibleRowInfo(
    val index: Int,
    val offset: Int,
)

internal fun resolveDisplayedScrubEntry(
    activeEntry: RailEntry?,
    appIndex: AppIndex,
    visibleRows: List<VisibleRowInfo>,
    firstVisibleItemIndex: Int,
): RailEntry? {
    if (activeEntry == null) return null
    if (activeEntry == RailEntry.Favorites) return RailEntry.Favorites
    if (visibleRows.isEmpty()) return activeEntry

    val targetRowIndex = when (activeEntry) {
        is RailEntry.Letter -> appIndex.sectionRowIndices[activeEntry.char]
        RailEntry.Work -> appIndex.workHeaderRowIndex
        RailEntry.Launcher -> appIndex.launcherFooterRowIndex
        RailEntry.Favorites -> null
    }
    if (targetRowIndex != null && visibleRows.any { it.index == targetRowIndex && it.offset >= 0 }) {
        return activeEntry
    }

    return when (val row = appIndex.flatRows.getOrNull(firstVisibleItemIndex)) {
        is AlphabetListRow.Header -> RailEntry.Letter(row.char)
        is AlphabetListRow.App -> RailEntry.Letter(row.app.sectionChar)
        AlphabetListRow.WorkHeader,
        is AlphabetListRow.WorkApp -> RailEntry.Work
        AlphabetListRow.LauncherFooter -> RailEntry.Launcher
        null -> activeEntry
    }
}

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
    onOpenSearch: () -> Unit = {},
) {
    val density = LocalDensity.current
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val isScrubbing = mode is HomeUiMode.AlphabetScrubbing
    val activeEntry = (mode as? HomeUiMode.AlphabetScrubbing)?.entry

    BackHandler(enabled = isActive, onBack = onReturnHome)

    val otherSectionsAlphaState = animateFloatAsState(
        targetValue = if (isScrubbing) 0f else 1f,
        animationSpec = if (isScrubbing) snap() else tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "otherSectionsAlpha",
    )

    val initialTargetIndex = remember(appIndex) {
        when (mode) {
            is HomeUiMode.AlphabetScrubbing -> when (val e = mode.entry) {
                is RailEntry.Letter -> appIndex.sectionRowIndices[e.char] ?: 0
                RailEntry.Work -> appIndex.workHeaderRowIndex ?: 0
                RailEntry.Launcher -> appIndex.launcherFooterRowIndex
                RailEntry.Favorites -> 0
            }
            is HomeUiMode.AlphabetBrowse -> when {
                mode.scrollToLauncherFooter -> appIndex.launcherFooterRowIndex
                mode.scrollToWorkSection -> appIndex.workHeaderRowIndex ?: 0
                mode.targetSection != null -> appIndex.sectionRowIndices[mode.targetSection] ?: 0
                else -> 0
            }
            else -> 0
        }.coerceIn(0, (appIndex.flatRows.size - 1).coerceAtLeast(0))
    }

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialTargetIndex)
    val sectionNudgeY = remember { Animatable(0f) }
    val nudgePx = with(density) { 14.dp.toPx() }
    val topClearPx = with(density) { 44.dp.toPx() }
    val topFadeEndPx = with(density) { 104.dp.toPx() }
    val bottomFadeHeightPx = with(density) { 56.dp.toPx() }
    val bottomClearPx = with(density) { 14.dp.toPx() }
    var lastRailOrder by remember { mutableIntStateOf(-1) }
    var lastRequestedScrollIndex by remember(appIndex) { mutableIntStateOf(-1) }

    val displayedScrubEntryState = remember(appIndex, activeEntry) {
        derivedStateOf {
            val visibleRows = listState.layoutInfo.visibleItemsInfo.map {
                VisibleRowInfo(index = it.index, offset = it.offset)
            }
            resolveDisplayedScrubEntry(
                activeEntry = activeEntry,
                appIndex = appIndex,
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
            val targetIndex = when (activeEntry) {
                is RailEntry.Letter -> appIndex.sectionRowIndices[activeEntry.char]
                RailEntry.Work -> appIndex.workHeaderRowIndex
                RailEntry.Launcher -> appIndex.launcherFooterRowIndex
                RailEntry.Favorites -> null
            }
            if (targetIndex != null && targetIndex in appIndex.flatRows.indices && targetIndex != lastRequestedScrollIndex) {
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

    LaunchedEffect(mode) {
        if (mode is HomeUiMode.AlphabetBrowse) {
            lastRailOrder = -1
            val targetIndex = when {
                mode.scrollToLauncherFooter -> appIndex.launcherFooterRowIndex
                mode.scrollToWorkSection -> appIndex.workHeaderRowIndex
                mode.targetSection != null -> appIndex.sectionRowIndices[mode.targetSection] ?: 0
                else -> null
            }
            if (targetIndex != null && targetIndex in appIndex.flatRows.indices &&
                listState.firstVisibleItemIndex != targetIndex
            ) {
                listState.requestScrollToItem(targetIndex)
            }
        }
    }

    val topPad = (screenHeightDp * 0.24f).dp
    val bottomPad = (screenHeightDp * 0.44f).dp
    val startPad = if (leftHandMode) 76.dp else 28.dp
    val endPad = if (leftHandMode) 28.dp else 76.dp
    val swipeBackThresholdPx = with(density) { 64.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.16f))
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
                start = startPad,
                end = endPad,
            ),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = sectionNudgeY.value },
        ) {
            itemsIndexed(
                items = appIndex.flatRows,
                key = { _, row ->
                    when (row) {
                        is AlphabetListRow.Header -> "header_${row.char}"
                        is AlphabetListRow.App -> "app_${row.app.appKey}"
                        AlphabetListRow.WorkHeader -> "work_header"
                        is AlphabetListRow.WorkApp -> "work_app_${row.app.appKey}"
                        AlphabetListRow.LauncherFooter -> "launcher_footer"
                    }
                },
                contentType = { _, row ->
                    when (row) {
                        is AlphabetListRow.Header -> 0
                        is AlphabetListRow.App,
                        is AlphabetListRow.WorkApp -> 1
                        AlphabetListRow.LauncherFooter -> 2
                        AlphabetListRow.WorkHeader -> 3
                    }
                },
            ) { rowIndex, row ->
                Box(
                    modifier = Modifier.graphicsLayer {
                        val entry = displayedScrubEntryState.value
                        val isRowActive = when (entry) {
                            is RailEntry.Letter -> when (row) {
                                is AlphabetListRow.Header -> row.char == entry.char
                                is AlphabetListRow.App -> row.app.sectionChar == entry.char
                                AlphabetListRow.WorkHeader,
                                is AlphabetListRow.WorkApp,
                                AlphabetListRow.LauncherFooter -> false
                            }
                            RailEntry.Work -> row is AlphabetListRow.WorkHeader || row is AlphabetListRow.WorkApp
                            RailEntry.Launcher -> row is AlphabetListRow.LauncherFooter
                            RailEntry.Favorites -> false
                            null -> true
                        }
                        val baseAlpha = if (isRowActive) 1f else otherSectionsAlphaState.value
                        val edgeAlpha = if (isScrubbing || baseAlpha <= 0f) {
                            1f
                        } else {
                            val layoutInfo = listState.layoutInfo
                            val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == rowIndex }
                            val viewportH = layoutInfo.viewportSize.height.toFloat()
                            if (itemInfo != null && viewportH > 0f) {
                                val centerY = layoutInfo.beforeContentPadding + itemInfo.offset + itemInfo.size * 0.5f
                                computeRowEdgeAlpha(
                                    centerY = centerY,
                                    viewportHeight = viewportH,
                                    topClearPx = topClearPx,
                                    topFadeEndPx = topFadeEndPx,
                                    bottomClearPx = bottomClearPx,
                                    bottomFadeHeightPx = bottomFadeHeightPx,
                                )
                            } else {
                                1f
                            }
                        }
                        alpha = baseAlpha * edgeAlpha
                    },
                ) {
                    when (row) {
                        is AlphabetListRow.Header -> {
                            Text(
                                text = row.char.toString(),
                                style = MaterialTheme.typography.titleLarge.copy(shadow = WallpaperTextShadow),
                                color = HomeTextColorDim,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .padding(top = 18.dp, bottom = 6.dp)
                                    .semantics { heading() },
                            )
                        }

                        is AlphabetListRow.App,
                        is AlphabetListRow.WorkApp -> {
                            val appItem = if (row is AlphabetListRow.WorkApp) {
                                row.app
                            } else {
                                (row as AlphabetListRow.App).app
                            }
                            AppRow(
                                app = appItem,
                                onClick = { onAppClick(appItem) },
                                onLongClick = { onAppLongClick(appItem) },
                                onSwipeAction = { onAppLongClick(appItem) },
                                swipeDirection = if (leftHandMode) -1f else 1f,
                            )
                        }

                        AlphabetListRow.WorkHeader -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .padding(top = 24.dp, bottom = 8.dp)
                                    .semantics { heading() },
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_work),
                                    contentDescription = null,
                                    tint = HomeTextColorDim,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.work_section_title),
                                    style = MaterialTheme.typography.titleLarge.copy(shadow = WallpaperTextShadow),
                                    color = HomeTextColorDim,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }

                        AlphabetListRow.LauncherFooter -> {
                            Column(modifier = Modifier.padding(top = 24.dp)) {
                                LauncherFooterSection(
                                    onOpenRecentInstalls = onOpenRecentInstalls,
                                    onOpenSettings = onOpenSettings,
                                )
                            }
                        }
                    }
                }
            }
        }

        val searchBtnInteraction = remember { MutableInteractionSource() }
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
                .clip(CircleShape)
                .background(Color(0xBB1C1C1E))
                .border(1.dp, HomeTextColor.copy(alpha = 0.22f), CircleShape)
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

@Composable
private fun LauncherFooterSection(
    onOpenRecentInstalls: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleMedium.copy(shadow = WallpaperTextShadow),
            color = HomeTextColorDim,
            modifier = Modifier
                .padding(bottom = 12.dp)
                .semantics { heading() },
        )
        FooterActionRow(
            iconRes = R.drawable.ic_history,
            label = stringResource(R.string.recent_installs),
            onClick = onOpenRecentInstalls,
        )
        FooterActionRow(
            iconRes = R.drawable.ic_settings,
            label = stringResource(R.string.settings),
            onClick = onOpenSettings,
        )
    }
}

@Composable
private fun FooterActionRow(
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = HomeTextColor,
            modifier = Modifier.size(26.dp),
        )
        Spacer(modifier = Modifier.width(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(shadow = WallpaperTextShadow),
            color = HomeTextColor,
        )
    }
}

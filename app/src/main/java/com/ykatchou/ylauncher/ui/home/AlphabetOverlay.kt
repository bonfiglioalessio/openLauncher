package com.ykatchou.ylauncher.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ykatchou.ylauncher.R
import com.ykatchou.ylauncher.data.model.AlphabetListRow
import com.ykatchou.ylauncher.data.model.AppIndex
import com.ykatchou.ylauncher.data.model.AppInfo
import com.ykatchou.ylauncher.data.model.RailEntry
import com.ykatchou.ylauncher.ui.components.AppRow
import com.ykatchou.ylauncher.ui.theme.HomeTextColor
import com.ykatchou.ylauncher.ui.theme.HomeTextColorDim
import com.ykatchou.ylauncher.ui.theme.WallpaperTextShadow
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
        RailEntry.Launcher -> appIndex.launcherFooterRowIndex
        RailEntry.Favorites -> null
    }
    if (targetRowIndex != null && visibleRows.any { it.index == targetRowIndex && it.offset >= 0 }) {
        return activeEntry
    }

    return when (val row = appIndex.flatRows.getOrNull(firstVisibleItemIndex)) {
        is AlphabetListRow.Header -> RailEntry.Letter(row.char)
        is AlphabetListRow.App -> RailEntry.Letter(row.app.sectionChar)
        AlphabetListRow.LauncherFooter -> RailEntry.Launcher
        null -> activeEntry
    }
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
) {
    val density = LocalDensity.current
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val isScrubbing = mode is HomeUiMode.AlphabetScrubbing
    val activeEntry = (mode as? HomeUiMode.AlphabetScrubbing)?.entry
    val showOverlay = mode is HomeUiMode.AlphabetBrowse ||
        (mode is HomeUiMode.AlphabetScrubbing && mode.entry != RailEntry.Favorites)

    BackHandler(onBack = onReturnHome)

    val overlayAlphaState = animateFloatAsState(
        targetValue = if (showOverlay) 1f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "alphabetOverlayAlpha",
    )
    val otherSectionsAlphaState = animateFloatAsState(
        targetValue = if (isScrubbing) 0f else 1f,
        animationSpec = if (isScrubbing) snap() else tween(durationMillis = 180),
        label = "otherSectionsAlpha",
    )

    val initialTargetIndex = remember(appIndex) {
        when (mode) {
            is HomeUiMode.AlphabetScrubbing -> when (val e = mode.entry) {
                is RailEntry.Letter -> appIndex.sectionRowIndices[e.char] ?: 0
                RailEntry.Launcher -> appIndex.launcherFooterRowIndex
                RailEntry.Favorites -> 0
            }
            is HomeUiMode.AlphabetBrowse -> when {
                mode.scrollToLauncherFooter -> appIndex.launcherFooterRowIndex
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
            .graphicsLayer { alpha = overlayAlphaState.value }
            .background(Color.Black.copy(alpha = 0.16f))
            .pointerInput(leftHandMode, isScrubbing) {
                if (isScrubbing) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var totalDx = 0f
                    var totalDy = 0f
                    var fired = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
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
                .graphicsLayer {
                    translationY = sectionNudgeY.value
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    val topClearStop = (topClearPx / topFadeEndPx).coerceIn(0f, 0.99f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.Transparent,
                            topClearStop to Color.Transparent,
                            1f to Color.Black,
                            startY = 0f,
                            endY = topFadeEndPx,
                        ),
                        topLeft = Offset.Zero,
                        size = Size(size.width, topFadeEndPx.coerceAtMost(size.height)),
                        blendMode = BlendMode.DstIn,
                    )
                    val bottomFadeTop = (size.height - bottomFadeHeightPx).coerceAtLeast(topFadeEndPx)
                    if (size.height > bottomFadeTop) {
                        val bottomHeight = size.height - bottomFadeTop
                        val solidEndStop = ((bottomHeight - bottomClearPx) / bottomHeight).coerceIn(0.01f, 1f)
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Black,
                                solidEndStop to Color.Transparent,
                                1f to Color.Transparent,
                                startY = bottomFadeTop,
                                endY = size.height,
                            ),
                            topLeft = Offset(0f, bottomFadeTop),
                            size = Size(size.width, bottomHeight),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                },
        ) {
            items(
                items = appIndex.flatRows,
                key = { row ->
                    when (row) {
                        is AlphabetListRow.Header -> "header_${row.char}"
                        is AlphabetListRow.App -> "app_${row.app.appKey}"
                        AlphabetListRow.LauncherFooter -> "launcher_footer"
                    }
                },
                contentType = { row ->
                    when (row) {
                        is AlphabetListRow.Header -> 0
                        is AlphabetListRow.App -> 1
                        AlphabetListRow.LauncherFooter -> 2
                    }
                },
            ) { row ->
                Box(
                    modifier = Modifier.graphicsLayer {
                        val entry = displayedScrubEntryState.value
                        val isRowActive = when (entry) {
                            is RailEntry.Letter -> when (row) {
                                is AlphabetListRow.Header -> row.char == entry.char
                                is AlphabetListRow.App -> row.app.sectionChar == entry.char
                                AlphabetListRow.LauncherFooter -> false
                            }
                            RailEntry.Launcher -> row is AlphabetListRow.LauncherFooter
                            RailEntry.Favorites -> false
                            null -> true
                        }
                        alpha = if (isRowActive) 1f else otherSectionsAlphaState.value
                    },
                ) {
                    when (row) {
                        is AlphabetListRow.Header -> {
                            Text(
                                text = row.char.toString(),
                                style = MaterialTheme.typography.titleLarge.copy(shadow = WallpaperTextShadow),
                                color = HomeTextColorDim,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(top = 18.dp, bottom = 6.dp),
                            )
                        }

                        is AlphabetListRow.App -> {
                            AppRow(
                                app = row.app,
                                onClick = { onAppClick(row.app) },
                                onLongClick = { onAppLongClick(row.app) },
                            )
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
            modifier = Modifier.padding(bottom = 12.dp),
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

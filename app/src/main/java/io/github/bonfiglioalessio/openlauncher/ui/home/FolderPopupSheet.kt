package io.github.bonfiglioalessio.openlauncher.ui.home

import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_ICON_SIZE_DP
import io.github.bonfiglioalessio.openlauncher.data.model.FolderOpenStyle
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.model.WIDGET_CORNER_RADIUS_AUTO
import io.github.bonfiglioalessio.openlauncher.data.notification.AppNotificationPreview
import io.github.bonfiglioalessio.openlauncher.data.notification.HubNotificationItem
import io.github.bonfiglioalessio.openlauncher.data.widget.HomeWidgetHostManager
import io.github.bonfiglioalessio.openlauncher.data.widget.OpenLauncherAppWidgetHostView
import io.github.bonfiglioalessio.openlauncher.ui.components.ExpandableAppRow
import io.github.bonfiglioalessio.openlauncher.ui.components.HomeShortcutRow
import io.github.bonfiglioalessio.openlauncher.ui.components.InlineNotificationActions
import io.github.bonfiglioalessio.openlauncher.ui.components.OverlayHeader
import io.github.bonfiglioalessio.openlauncher.ui.components.OverlayHeaderIconAction
import io.github.bonfiglioalessio.openlauncher.ui.components.overlayTopFade
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberOverlayHeaderHorizontalPadding
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeControlColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetAccent
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetOnAccent
import io.github.bonfiglioalessio.openlauncher.util.SwipeDirection
import io.github.bonfiglioalessio.openlauncher.util.SwipeThresholdTracker
import kotlin.math.roundToInt

/** App-list height cap per container; `null` (full page) fills the height left below the widget. */
internal fun folderAppListMaxHeight(style: FolderOpenStyle, hasWidget: Boolean): Dp? = when (style) {
    FolderOpenStyle.BOTTOM_SHEET, FolderOpenStyle.FLOATING_SHEET -> if (hasWidget) 280.dp else 420.dp
    FolderOpenStyle.POPUP -> if (hasWidget) 240.dp else 380.dp
    FolderOpenStyle.FULL_PAGE -> null
}

private fun LazyListState.isAtTop(): Boolean =
    firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0

/**
 * A folder rendered in the container chosen by [openStyle]: the compact sheet/popup body, or the
 * full-screen page that uses the shared overlay header, padding and top fade.
 */
@Composable
fun FolderPopupSheet(
    folder: HomeEntry.Folder,
    notificationPreviews: Map<String, AppNotificationPreview>,
    showNotificationPreviews: Boolean,
    inlineNotifications: Map<String, List<HubNotificationItem>>,
    inlineEnabled: Boolean,
    nowMillis: Long,
    inlineActions: InlineNotificationActions,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onShortcutClick: (HomeEntry.Shortcut) -> Unit = {},
    onShortcutLongClick: (HomeEntry.Shortcut) -> Unit = {},
    onEditFolder: () -> Unit,
    onDismiss: () -> Unit,
    openStyle: FolderOpenStyle,
    modifier: Modifier = Modifier,
    resolvedWidget: ResolvedHomeWidget? = null,
    widgetHostManager: HomeWidgetHostManager? = null,
    widgetMonochromeTheme: Boolean = true,
    widgetCornerRadiusDp: Int = WIDGET_CORNER_RADIUS_AUTO,
    showIcons: Boolean = true,
    showLabels: Boolean = true,
    /** Two-column app grid for wide-screen tablets. */
    appsTwoColumn: Boolean = false,
    /** Wide-screen icon scale; full-page rows grow with it instead of shrinking. */
    iconScale: Float = 1f,
    /** Icon size of the area the folder was opened from; folder icons grow and shrink with it. */
    iconSizeDp: Int = DEFAULT_ICON_SIZE_DP,
) {
    val isFullPage = openStyle == FolderOpenStyle.FULL_PAGE
    val hasWidget = resolvedWidget != null && widgetHostManager != null
    val maxAppsHeight = folderAppListMaxHeight(openStyle, hasWidget)
    val listState = remember(folder.id) { LazyListState() }
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val itemIconSize = when {
        isFullPage -> (36f * iconScale).dp
        appsTwoColumn -> 30.dp
        else -> 36.dp
    } * (iconSizeDp / DEFAULT_ICON_SIZE_DP.toFloat())

    // Full page closes on a downward swipe from the top of the list, like Search.
    val dismissThresholdPx = with(LocalDensity.current) { 48.dp.toPx() }
    val listSwipeTracker = remember(folder.id, dismissThresholdPx) {
        SwipeThresholdTracker(dismissThresholdPx)
    }
    val listSwipeDismiss = remember(listState, listSwipeTracker) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (listState.isAtTop() && source == NestedScrollSource.UserInput && available.y > 0f) {
                    if (listSwipeTracker.onDelta(available.y) == SwipeDirection.DOWN) {
                        currentOnDismiss()
                        return available
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                listSwipeTracker.reset()
                return Velocity.Zero
            }
        }
    }
    // Full page: drags starting outside the list (the header) close too; widgets keep their own.
    val pageSwipeDismiss = if (isFullPage) {
        Modifier.pointerInput(listState, dismissThresholdPx) {
            val tracker = SwipeThresholdTracker(dismissThresholdPx)
            detectVerticalDragGestures(
                onDragStart = { tracker.reset() },
                onDragEnd = { tracker.reset() },
                onDragCancel = { tracker.reset() },
                onVerticalDrag = { _, dragAmount ->
                    if (listState.isAtTop() && tracker.onDelta(dragAmount) == SwipeDirection.DOWN) {
                        currentOnDismiss()
                    }
                },
            )
        }
    } else {
        Modifier
    }

    val headerPad = rememberOverlayHeaderHorizontalPadding()
    // The full page matches the two-column Home/drawer width on tablets.
    val horizontalPad = rememberOverlayHorizontalPadding(
        maxContentWidthDp = if (appsTwoColumn) TWO_COLUMN_MAX_CONTENT_DP else 560,
    )
    val sheetPad = if (appsTwoColumn) 28.dp else 20.dp
    val widgetContent: (@Composable () -> Unit)? = if (hasWidget) {
        {
            FolderWidgetSlot(
                folder = folder,
                resolvedWidget = resolvedWidget,
                widgetHostManager = widgetHostManager,
                widgetMonochromeTheme = widgetMonochromeTheme,
                widgetCornerRadiusDp = widgetCornerRadiusDp,
                onEditFolder = onEditFolder,
            )
        }
    } else {
        null
    }

    Column(
        modifier = modifier.then(
            if (isFullPage) {
                Modifier
                    .fillMaxSize()
                    .then(pageSwipeDismiss)
            } else {
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = sheetPad,
                        end = sheetPad,
                        top = if (appsTwoColumn) 8.dp else 6.dp,
                        bottom = if (appsTwoColumn) 12.dp else 6.dp,
                    )
            },
        ),
    ) {
        if (isFullPage) {
            // Tapping the overlay header is not an empty wallpaper area: keep the page open.
            Box(modifier = Modifier.pointerInput(Unit) { detectTapGestures { } }) {
                OverlayHeader(
                    title = folder.name,
                    onBack = onDismiss,
                    count = folder.totalItemCount,
                    modifier = Modifier.padding(horizontal = headerPad),
                ) {
                    OverlayHeaderIconAction(
                        icon = R.drawable.ic_edit,
                        contentDescription = stringResource(R.string.folder_edit_cd),
                        onClick = onEditFolder,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        } else {
            FolderSheetHeader(folder = folder, onEditFolder = onEditFolder)
            HorizontalDivider(
                color = SheetInk.copy(alpha = 0.10f),
                modifier = Modifier.padding(
                    top = if (appsTwoColumn) 10.dp else 8.dp,
                    bottom = if (appsTwoColumn) 12.dp else 8.dp,
                ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isFullPage) Modifier.weight(1f) else Modifier)
                .padding(
                    start = if (isFullPage) horizontalPad else 0.dp,
                    end = if (isFullPage) horizontalPad else 0.dp,
                    bottom = if (isFullPage) 12.dp else 0.dp,
                ),
        ) {
            // Sheet and popup pin the widget above the list; the full page scrolls it with the
            // list, so a tall widget cannot squeeze the apps down to nothing in landscape.
            if (!isFullPage) {
                widgetContent?.invoke()
            }
            if (folder.totalItemCount == 0 && !hasWidget) {
                FolderEmptyState(
                    isFullPage = isFullPage,
                    onEditFolder = onEditFolder,
                    modifier = if (isFullPage) {
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    } else {
                        Modifier.fillMaxWidth()
                    },
                    verticalArrangement = if (isFullPage) Arrangement.Center else Arrangement.Top,
                )
            } else if (isFullPage || folder.totalItemCount > 0) {
                val listModifier = when {
                    isFullPage -> Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .overlayTopFade(listState)
                        .nestedScroll(listSwipeDismiss)
                    maxAppsHeight != null -> Modifier.fillMaxWidth().heightIn(max = maxAppsHeight)
                    else -> Modifier.fillMaxWidth()
                }
                FolderItemList(
                    folder = folder,
                    notificationPreviews = notificationPreviews,
                    showNotificationPreviews = showNotificationPreviews,
                    inlineNotifications = inlineNotifications,
                    inlineEnabled = inlineEnabled,
                    nowMillis = nowMillis,
                    inlineActions = inlineActions,
                    onAppClick = onAppClick,
                    onAppLongClick = onAppLongClick,
                    onShortcutClick = onShortcutClick,
                    onShortcutLongClick = onShortcutLongClick,
                    showIcons = showIcons,
                    showLabels = showLabels,
                    appsTwoColumn = appsTwoColumn,
                    iconSize = itemIconSize,
                    leadingContent = if (isFullPage) widgetContent else null,
                    state = listState,
                    modifier = listModifier,
                )
            }
        }
    }
}

@Composable
private fun FolderSheetHeader(
    folder: HomeEntry.Folder,
    onEditFolder: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = folder.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(modifier = Modifier.width(8.dp))
            val countRes = if (folder.shortcuts.isNotEmpty()) {
                R.plurals.folder_items_count
            } else {
                R.plurals.folder_apps_count
            }
            Text(
                text = "· ${pluralStringResource(countRes, folder.totalItemCount, folder.totalItemCount)}",
                style = MaterialTheme.typography.labelMedium,
                color = SheetInk.copy(alpha = 0.52f),
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        IconButton(
            onClick = onEditFolder,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_edit),
                contentDescription = stringResource(R.string.folder_edit_cd),
                tint = SheetInk.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun FolderWidgetSlot(
    folder: HomeEntry.Folder,
    resolvedWidget: ResolvedHomeWidget?,
    widgetHostManager: HomeWidgetHostManager?,
    widgetMonochromeTheme: Boolean,
    widgetCornerRadiusDp: Int,
    onEditFolder: () -> Unit,
) {
    if (resolvedWidget != null && widgetHostManager != null) {
        val density = LocalDensity.current
        var widthDp by remember(resolvedWidget.stored.appWidgetId) { mutableIntStateOf(0) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(folder.widgetHeight.heightDp.dp)
                .onSizeChanged { size ->
                    val wDp = with(density) { size.width.toDp().value.roundToInt() }
                    if (wDp > 0 && wDp != widthDp) {
                        widthDp = wDp
                    }
                },
        ) {
            val syncHostView: (FrameLayout) -> Unit = { container ->
                val hostView = widgetHostManager.getOrCreateHostView(
                    appWidgetId = resolvedWidget.stored.appWidgetId,
                    info = resolvedWidget.info,
                    detachFromExistingParent = false,
                )
                widgetHostManager.attachHostViewToContainer(container, hostView)
                (hostView as? OpenLauncherAppWidgetHostView)?.onLongPressWidget = onEditFolder
                widgetHostManager.applyHostViewTheme(hostView, widgetMonochromeTheme)
                widgetHostManager.applyHostViewCornerRadius(hostView, widgetCornerRadiusDp)
                if (widthDp > 0) {
                    widgetHostManager.updateHostViewSize(
                        view = hostView,
                        widthDp = widthDp,
                        heightDp = folder.widgetHeight.heightDp,
                    )
                }
            }
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).also(syncHostView)
                },
                update = syncHostView,
                onReset = { container ->
                    widgetHostManager.detachHostViewFromContainer(container)
                },
                onRelease = { container ->
                    widgetHostManager.detachHostViewFromContainer(container)
                },
                modifier = Modifier.matchParentSize(),
            )
        }
        if (folder.totalItemCount > 0) {
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun FolderEmptyState(
    isFullPage: Boolean,
    onEditFolder: () -> Unit,
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
) {
    // Sheets keep Material You sheet ink and accent; the full page sits on the wallpaper.
    val overlayText = LocalOverlayText.current
    val controls = LocalHomeControlColors.current
    val hintColor = if (isFullPage) overlayText.text.copy(alpha = 0.62f) else SheetInk.copy(alpha = 0.62f)
    val hintShadow = if (isFullPage) overlayText.shadow else null
    val buttonFill = if (isFullPage) controls.active else SheetAccent
    val buttonContent = if (isFullPage) controls.onActive else SheetOnAccent
    Column(
        modifier = modifier.padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = verticalArrangement,
    ) {
        Text(
            text = stringResource(R.string.folder_empty_hint),
            style = MaterialTheme.typography.bodyMedium.copy(shadow = hintShadow),
            color = hintColor,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(buttonFill)
                .clickable { onEditFolder() }
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = null,
                tint = buttonContent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.folder_add_apps),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = buttonContent,
            )
        }
    }
}

/** Optional leading row scrolled with the folder list (the full-page folder widget). */
private fun LazyListScope.leadingFolderItem(content: (@Composable () -> Unit)?) {
    if (content != null) {
        item(key = "folder_widget") { content() }
    }
}

@Composable
private fun FolderItemList(
    folder: HomeEntry.Folder,
    notificationPreviews: Map<String, AppNotificationPreview>,
    showNotificationPreviews: Boolean,
    inlineNotifications: Map<String, List<HubNotificationItem>>,
    inlineEnabled: Boolean,
    nowMillis: Long,
    inlineActions: InlineNotificationActions,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onShortcutClick: (HomeEntry.Shortcut) -> Unit,
    onShortcutLongClick: (HomeEntry.Shortcut) -> Unit,
    showIcons: Boolean,
    showLabels: Boolean,
    appsTwoColumn: Boolean,
    iconSize: Dp,
    leadingContent: (@Composable () -> Unit)? = null,
    state: LazyListState,
    modifier: Modifier = Modifier,
) {
    var expandedAppKeys by remember(folder.id) { mutableStateOf(emptySet<String>()) }
    val effectiveShowLabels = showLabels || !showIcons
    val renderApp: @Composable (AppInfo) -> Unit = { app ->
        val notifCount = if (showNotificationPreviews) {
            notificationPreviews[app.appKey]?.count ?: 0
        } else {
            0
        }
        val subtitle = if (effectiveShowLabels && app.isWorkProfile) {
            stringResource(R.string.work_section_title)
        } else {
            null
        }
        ExpandableAppRow(
            app = app,
            subtitle = subtitle,
            badgeCount = notifCount,
            notifications = inlineNotifications[app.appKey].orEmpty(),
            inlineEnabled = inlineEnabled,
            expanded = app.appKey in expandedAppKeys,
            onExpandedChange = { open ->
                expandedAppKeys = if (open) expandedAppKeys + app.appKey else expandedAppKeys - app.appKey
            },
            actions = inlineActions,
            nowMillis = nowMillis,
            iconSize = iconSize,
            showIcon = showIcons,
            showLabel = showLabels,
            onClick = { onAppClick(app) },
            onLongClick = { onAppLongClick(app) },
        )
    }
    val renderShortcut: @Composable (HomeEntry.Shortcut) -> Unit = { shortcut ->
        HomeShortcutRow(
            entry = shortcut,
            iconSize = iconSize,
            showIcon = showIcons,
            showLabel = showLabels,
            onClick = { onShortcutClick(shortcut) },
            onLongClick = { onShortcutLongClick(shortcut) },
        )
    }
    if (appsTwoColumn) {
        val appRows = remember(folder.apps) { folder.apps.chunked(2) }
        val shortcutRows = remember(folder.shortcuts) { folder.shortcuts.chunked(2) }
        LazyColumn(
            state = state,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = modifier,
        ) {
            leadingFolderItem(leadingContent)
            items(
                items = appRows,
                key = { it.first().appKey },
            ) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) { renderApp(pair[0]) }
                    if (pair.size > 1) {
                        Box(modifier = Modifier.weight(1f)) { renderApp(pair[1]) }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            items(
                items = shortcutRows,
                key = { it.first().stableKey },
            ) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) { renderShortcut(pair[0]) }
                    if (pair.size > 1) {
                        Box(modifier = Modifier.weight(1f)) { renderShortcut(pair[1]) }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    } else {
        LazyColumn(
            state = state,
            modifier = modifier,
        ) {
            leadingFolderItem(leadingContent)
            items(
                items = folder.apps,
                key = { it.appKey },
            ) { app -> renderApp(app) }
            items(
                items = folder.shortcuts,
                key = { it.stableKey },
            ) { shortcut -> renderShortcut(shortcut) }
        }
    }
}

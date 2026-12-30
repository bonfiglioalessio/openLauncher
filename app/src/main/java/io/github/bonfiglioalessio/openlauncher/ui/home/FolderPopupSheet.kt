package io.github.bonfiglioalessio.openlauncher.ui.home

import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.model.WIDGET_CORNER_RADIUS_AUTO
import io.github.bonfiglioalessio.openlauncher.data.notification.AppNotificationPreview
import io.github.bonfiglioalessio.openlauncher.data.notification.HubNotificationItem
import io.github.bonfiglioalessio.openlauncher.data.widget.HomeWidgetHostManager
import io.github.bonfiglioalessio.openlauncher.data.widget.OpenLauncherAppWidgetHostView
import io.github.bonfiglioalessio.openlauncher.ui.components.ExpandableAppRow
import io.github.bonfiglioalessio.openlauncher.ui.components.HomeShortcutRow
import io.github.bonfiglioalessio.openlauncher.ui.components.InlineNotificationActions
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetAccent
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk
import kotlin.math.roundToInt
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetOnAccent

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
    modifier: Modifier = Modifier,
    resolvedWidget: ResolvedHomeWidget? = null,
    widgetHostManager: HomeWidgetHostManager? = null,
    widgetMonochromeTheme: Boolean = true,
    widgetCornerRadiusDp: Int = WIDGET_CORNER_RADIUS_AUTO,
    isPopupStyle: Boolean = false,
    showIcons: Boolean = true,
    showLabels: Boolean = true,
    /** Two-column app grid for wide-screen tablets. */
    appsTwoColumn: Boolean = false,
) {
    var expandedAppKeys by remember(folder.id) { mutableStateOf(emptySet<String>()) }
    val hasWidget = resolvedWidget != null && widgetHostManager != null
    val effectiveShowLabels = showLabels || !showIcons

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = if (appsTwoColumn) 28.dp else 20.dp,
                end = if (appsTwoColumn) 28.dp else 20.dp,
                top = if (appsTwoColumn) 8.dp else 6.dp,
                bottom = if (appsTwoColumn) 12.dp else 6.dp,
            ),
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

        HorizontalDivider(
            color = SheetInk.copy(alpha = 0.10f),
            modifier = Modifier.padding(
                top = if (appsTwoColumn) 10.dp else 8.dp,
                bottom = if (appsTwoColumn) 12.dp else 8.dp,
            ),
        )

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

        if (folder.totalItemCount == 0 && !hasWidget) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.folder_empty_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SheetInk.copy(alpha = 0.62f),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(SheetAccent)
                        .clickable { onEditFolder() }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        tint = SheetOnAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.folder_add_apps),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = SheetOnAccent,
                    )
                }
            }
        } else if (folder.totalItemCount > 0) {
            val maxAppsHeight = when {
                hasWidget && isPopupStyle -> 240.dp
                hasWidget -> 280.dp
                isPopupStyle -> 380.dp
                else -> 420.dp
            }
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
                    iconSize = if (appsTwoColumn) 30.dp else 36.dp,
                    showIcon = showIcons,
                    showLabel = showLabels,
                    onClick = {
                        onDismiss()
                        onAppClick(app)
                    },
                    onLongClick = { onAppLongClick(app) },
                )
            }
            val renderShortcut: @Composable (HomeEntry.Shortcut) -> Unit = { shortcut ->
                HomeShortcutRow(
                    entry = shortcut,
                    iconSize = if (appsTwoColumn) 30.dp else 36.dp,
                    showIcon = showIcons,
                    showLabel = showLabels,
                    onClick = {
                        onDismiss()
                        onShortcutClick(shortcut)
                    },
                    onLongClick = { onShortcutLongClick(shortcut) },
                )
            }
            if (appsTwoColumn) {
                val appRows = remember(folder.apps) { folder.apps.chunked(2) }
                val shortcutRows = remember(folder.shortcuts) { folder.shortcuts.chunked(2) }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxAppsHeight),
                ) {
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxAppsHeight),
                ) {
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
    }
}

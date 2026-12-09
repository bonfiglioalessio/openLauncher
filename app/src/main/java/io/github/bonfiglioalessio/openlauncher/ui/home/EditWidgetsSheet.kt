package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_HOME_WIDGETS
import io.github.bonfiglioalessio.openlauncher.data.model.StoredHomeWidget
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.widget.HomeWidgetHostManager
import io.github.bonfiglioalessio.openlauncher.data.widget.WidgetProviderItem
import io.github.bonfiglioalessio.openlauncher.data.widget.filterWidgetProviders
import io.github.bonfiglioalessio.openlauncher.ui.components.AppIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.dragHandle
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberDragDropListState

@Composable
fun EditWidgetsSheet(
    activeWidgets: List<StoredHomeWidget>,
    carouselHeight: WidgetCarouselHeight,
    hostManager: HomeWidgetHostManager,
    allApps: List<AppInfo>,
    providers: List<WidgetProviderItem>,
    isLoadingProviders: Boolean,
    privateProfileSerials: Set<Long>,
    onHeightChange: (WidgetCarouselHeight) -> Unit,
    onReorder: (List<StoredHomeWidget>) -> Unit,
    onReconfigure: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onAddWidget: (WidgetProviderItem) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val pm = context.packageManager
    val editList = remember { activeWidgets.toMutableStateList() }
    var didReorder by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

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
    val canAddMore = activeWidgets.size < MAX_HOME_WIDGETS

    val activeListState = rememberLazyListState()
    val dragDropState = rememberDragDropListState(
        listState = activeListState,
        onMove = { from, to ->
            if (from in editList.indices && to in editList.indices) {
                editList.add(to, editList.removeAt(from))
                didReorder = true
            }
        },
    )
    LaunchedEffect(activeWidgets, dragDropState.draggingItemIndex) {
        if (dragDropState.draggingItemIndex == null && !didReorder && editList.toList() != activeWidgets) {
            editList.clear()
            editList.addAll(activeWidgets)
        }
    }
    LaunchedEffect(dragDropState.draggingItemIndex) {
        if (dragDropState.draggingItemIndex == null && didReorder) {
            didReorder = false
            onReorder(editList.toList())
        }
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.edit_widgets_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_done),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.10f),
            modifier = Modifier.padding(vertical = 8.dp),
        )

        Text(
            text = stringResource(R.string.edit_widgets_height),
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = 0.65f),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WidgetCarouselHeight.entries.forEach { preset ->
                val selected = preset == carouselHeight
                val label = stringResource(widgetHeightLabelRes(preset))
                val shape = RoundedCornerShape(12.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(
                            if (selected) Color.White.copy(alpha = 0.22f)
                            else Color.White.copy(alpha = 0.07f),
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
                            shape = shape,
                        )
                        .clickable { onHeightChange(preset) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = Color.White,
                    )
                }
            }
        }

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.10f),
            modifier = Modifier.padding(vertical = 10.dp),
        )

        Text(
            text = stringResource(R.string.edit_widgets_active),
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = 0.65f),
        )
        Spacer(modifier = Modifier.height(6.dp))

        if (editList.isEmpty()) {
            Text(
                text = stringResource(R.string.edit_widgets_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.58f),
                modifier = Modifier.padding(vertical = 8.dp),
            )
        } else {
            LazyColumn(
                state = activeListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 180.dp),
            ) {
                itemsIndexed(
                    items = editList,
                    key = { _, item -> item.appWidgetId },
                ) { index, widget ->
                    val isDragging = dragDropState.draggingItemIndex == index
                    val info = remember(widget.appWidgetId) {
                        hostManager.getAppWidgetInfo(widget.appWidgetId)
                    }
                    val appInfo = appsByPkgSerial["${widget.packageName}|${widget.userSerialNumber}"]
                        ?: appsByPkg[widget.packageName]
                    val widgetLabel = remember(widget.appWidgetId, info) {
                        runCatching { info?.loadLabel(pm) }.getOrNull()
                            ?.takeIf { it.isNotBlank() }
                            ?: appInfo?.appLabel
                            ?: widget.packageName
                    }
                    val appLabel = appInfo?.appLabel ?: widget.packageName
                    val reconfigurable = info != null && hostManager.isReconfigurable(info)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 1f else 0f)
                            .offset { dragDropState.offsetForItem(index) }
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_drag_handle),
                            contentDescription = stringResource(R.string.action_reorder),
                            tint = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier
                                .size(28.dp)
                                .padding(4.dp)
                                .dragHandle(dragDropState, index),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (appInfo != null) {
                            AppIcon(app = appInfo, size = 24.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = widgetLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (widget.userSerialNumber != 0L) {
                                    "$appLabel · ${stringResource(R.string.edit_widgets_work_badge)}"
                                } else {
                                    appLabel
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.55f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (reconfigurable) {
                            IconButton(
                                onClick = { onReconfigure(widget.appWidgetId) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_settings),
                                    contentDescription = stringResource(R.string.edit_widgets_reconfigure_cd),
                                    tint = Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = { onRemove(widget.appWidgetId) },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(R.string.action_remove),
                                tint = Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.10f),
            modifier = Modifier.padding(vertical = 10.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.edit_widgets_add),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.65f),
            )
            if (!canAddMore) {
                Text(
                    text = stringResource(R.string.edit_widgets_max_reached, MAX_HOME_WIDGETS),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.58f),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            if (searchQuery.isEmpty()) {
                Text(
                    text = stringResource(R.string.edit_widgets_search_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.45f),
                )
            }
            BasicTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                cursorBrush = SolidColor(Color.White),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        when {
            isLoadingProviders && providers.isEmpty() -> {
                Text(
                    text = stringResource(R.string.edit_widgets_loading),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.58f),
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
            filteredProviders.isEmpty() -> {
                Text(
                    text = stringResource(R.string.edit_widgets_no_matches),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.58f),
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(
                        items = filteredProviders,
                        key = { "${it.provider.flattenToShortString()}|${it.userSerialNumber}" },
                    ) { providerItem ->
                        WidgetProviderRow(
                            item = providerItem,
                            hostManager = hostManager,
                            enabled = canAddMore,
                            onClick = { if (canAddMore) onAddWidget(providerItem) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetProviderRow(
    item: WidgetProviderItem,
    hostManager: HomeWidgetHostManager,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val density = LocalDensity.current
    val maxPreviewW = with(density) { 56.dp.roundToPx() }
    val maxPreviewH = with(density) { 42.dp.roundToPx() }
    var previewBitmap by remember(item.provider, item.userSerialNumber) {
        mutableStateOf<ImageBitmap?>(null)
    }
    LaunchedEffect(item.provider, item.userSerialNumber) {
        previewBitmap = hostManager.loadPreviewBitmap(item.providerInfo, maxPreviewW, maxPreviewH)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.06f)),
            contentAlignment = Alignment.Center,
        ) {
            val bmp = previewBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(width = 50.dp, height = 36.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.widgetLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = buildString {
                append(item.appLabel)
                append(" · ")
                append("${item.spanX}×${item.spanY}")
                if (item.isWorkProfile) {
                    append(" · ")
                    append(stringResource(R.string.edit_widgets_work_badge))
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.58f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_add),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(18.dp),
        )
    }
}

internal fun widgetHeightLabelRes(height: WidgetCarouselHeight): Int = when (height) {
    WidgetCarouselHeight.COMPACT -> R.string.widget_height_compact
    WidgetCarouselHeight.MEDIUM -> R.string.widget_height_medium
    WidgetCarouselHeight.LARGE -> R.string.widget_height_large
}

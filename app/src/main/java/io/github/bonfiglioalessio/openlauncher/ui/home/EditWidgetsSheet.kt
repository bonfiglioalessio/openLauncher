package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_HOME_WIDGETS
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_WIDGET_CORNER_RADIUS_DP
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_WIDGET_CORNER_RADIUS_DP
import io.github.bonfiglioalessio.openlauncher.data.model.StoredHomeWidget
import io.github.bonfiglioalessio.openlauncher.data.model.WIDGET_CORNER_RADIUS_AUTO
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.widget.HomeWidgetHostManager
import io.github.bonfiglioalessio.openlauncher.data.widget.WidgetProviderAppGroup
import io.github.bonfiglioalessio.openlauncher.data.widget.WidgetProviderItem
import io.github.bonfiglioalessio.openlauncher.data.widget.filterWidgetProviders
import io.github.bonfiglioalessio.openlauncher.data.widget.groupWidgetProvidersByApp
import io.github.bonfiglioalessio.openlauncher.data.widget.readSystemWidgetCornerRadiusPx
import io.github.bonfiglioalessio.openlauncher.data.widget.resolveWidgetCornerRadiusDp
import io.github.bonfiglioalessio.openlauncher.ui.components.AppIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.DragDropListState
import io.github.bonfiglioalessio.openlauncher.ui.components.dragHandle
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberDragDropListState
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalSheetColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetAccent
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetOnAccent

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
    monochromeTheme: Boolean = true,
    onMonochromeThemeChange: (Boolean) -> Unit = {},
    cornerRadiusDp: Int = WIDGET_CORNER_RADIUS_AUTO,
    onCornerRadiusChange: (Int) -> Unit = {},
) {
    val editList = remember { activeWidgets.toMutableStateList() }
    var didReorder by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showingPicker by remember { mutableStateOf(false) }

    BackHandler(enabled = showingPicker) {
        showingPicker = false
    }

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

    val context = LocalContext.current
    val density = LocalDensity.current
    val resolvedCornerRadiusDp = remember(cornerRadiusDp, density.density) {
        resolveWidgetCornerRadiusDp(
            configuredDp = cornerRadiusDp,
            systemRadiusPx = readSystemWidgetCornerRadiusPx(context),
            density = density.density,
        )
    }

    AnimatedContent(
        targetState = showingPicker,
        label = "widgetSheetView",
        modifier = modifier,
    ) { isPicker ->
        if (!isPicker) {
            WidgetManagerContent(
                editList = editList,
                activeListState = activeListState,
                dragDropState = dragDropState,
                carouselHeight = carouselHeight,
                hostManager = hostManager,
                appsByPkgSerial = appsByPkgSerial,
                appsByPkg = appsByPkg,
                canAddMore = canAddMore,
                monochromeTheme = monochromeTheme,
                onMonochromeThemeChange = onMonochromeThemeChange,
                cornerRadiusDp = cornerRadiusDp,
                resolvedCornerRadiusDp = resolvedCornerRadiusDp,
                onCornerRadiusChange = onCornerRadiusChange,
                onHeightChange = onHeightChange,
                onReconfigure = onReconfigure,
                onRemove = onRemove,
                onOpenPicker = { showingPicker = true },
                onDismiss = onDismiss,
            )
        } else {
            WidgetPickerContent(
                groupedProviders = groupedProviders,
                totalMatchedCount = filteredProviders.size,
                hasAnyProviders = providers.isNotEmpty(),
                isLoadingProviders = isLoadingProviders,
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                canAddMore = canAddMore,
                hostManager = hostManager,
                appsByPkgSerial = appsByPkgSerial,
                appsByPkg = appsByPkg,
                previewCornerRadiusDp = resolvedCornerRadiusDp,
                onBack = { showingPicker = false },
                onSelectWidget = { providerItem ->
                    onAddWidget(providerItem)
                    showingPicker = false
                },
            )
        }
    }
}

@Composable
private fun WidgetManagerContent(
    editList: List<StoredHomeWidget>,
    activeListState: LazyListState,
    dragDropState: DragDropListState,
    carouselHeight: WidgetCarouselHeight,
    hostManager: HomeWidgetHostManager,
    appsByPkgSerial: Map<String, AppInfo>,
    appsByPkg: Map<String, AppInfo>,
    canAddMore: Boolean,
    monochromeTheme: Boolean,
    onMonochromeThemeChange: (Boolean) -> Unit,
    cornerRadiusDp: Int,
    resolvedCornerRadiusDp: Int,
    onCornerRadiusChange: (Int) -> Unit,
    onHeightChange: (WidgetCarouselHeight) -> Unit,
    onReconfigure: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onOpenPicker: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val pm = context.packageManager

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.edit_widgets_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = SheetInk,
                )
                if (editList.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(SheetInk.copy(alpha = 0.12f))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "${editList.size}/$MAX_HOME_WIDGETS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = SheetInk.copy(alpha = 0.85f),
                        )
                    }
                }
            }
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_save),
                    color = SheetInk,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (editList.isEmpty()) {
            val emptyShape = RoundedCornerShape(20.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(emptyShape)
                    .background(SheetInk.copy(alpha = 0.05f))
                    .border(1.dp, SheetInk.copy(alpha = 0.10f), emptyShape)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(SheetInk.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_apps),
                        contentDescription = null,
                        tint = SheetInk.copy(alpha = 0.88f),
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.edit_widgets_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SheetInk.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(16.dp))
                AddWidgetCtaButton(
                    enabled = true,
                    label = stringResource(R.string.edit_widgets_add),
                    onClick = onOpenPicker,
                )
            }
        } else {
            LazyColumn(
                state = activeListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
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
                    val cardShape = RoundedCornerShape(16.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 1f else 0f)
                            .offset { dragDropState.offsetForItem(index) }
                            .clip(cardShape)
                            .background(SheetInk.copy(alpha = if (isDragging) 0.14f else 0.07f))
                            .border(
                                width = 1.dp,
                                color = SheetInk.copy(alpha = if (isDragging) 0.28f else 0.10f),
                                shape = cardShape,
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_drag_handle),
                            contentDescription = stringResource(R.string.action_reorder),
                            tint = SheetInk.copy(alpha = 0.6f),
                            modifier = Modifier
                                .size(28.dp)
                                .padding(4.dp)
                                .dragHandle(dragDropState, index),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (appInfo != null) {
                            AppIcon(app = appInfo, size = 26.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = widgetLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = SheetInk,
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
                                color = SheetInk.copy(alpha = 0.58f),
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
                                    tint = SheetInk.copy(alpha = 0.72f),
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
                                tint = SheetInk.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.edit_widgets_height),
                style = MaterialTheme.typography.labelLarge,
                color = SheetInk.copy(alpha = 0.65f),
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
                                if (selected) SheetInk.copy(alpha = 0.22f)
                                else SheetInk.copy(alpha = 0.07f),
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) SheetInk.copy(alpha = 0.55f) else SheetInk.copy(alpha = 0.14f),
                                shape = shape,
                            )
                            .clickable { onHeightChange(preset) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = SheetInk,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            var cornerSliderValue by remember(resolvedCornerRadiusDp, cornerRadiusDp) {
                mutableFloatStateOf(resolvedCornerRadiusDp.toFloat())
            }
            val sliderDp = ((cornerSliderValue / 2f).roundToInt() * 2)
                .coerceIn(MIN_WIDGET_CORNER_RADIUS_DP, MAX_WIDGET_CORNER_RADIUS_DP)
            val isAutoRadius = cornerRadiusDp == WIDGET_CORNER_RADIUS_AUTO
            val autoChipShape = RoundedCornerShape(10.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.edit_widgets_corner_radius),
                    style = MaterialTheme.typography.labelLarge,
                    color = SheetInk.copy(alpha = 0.65f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.edit_widgets_corner_radius_dp_value, sliderDp),
                        style = MaterialTheme.typography.labelMedium,
                        color = SheetInk.copy(alpha = 0.72f),
                    )
                    Box(
                        modifier = Modifier
                            .clip(autoChipShape)
                            .background(
                                if (isAutoRadius) SheetInk.copy(alpha = 0.22f)
                                else SheetInk.copy(alpha = 0.07f),
                            )
                            .border(
                                width = 1.dp,
                                color = if (isAutoRadius) SheetInk.copy(alpha = 0.55f) else SheetInk.copy(alpha = 0.14f),
                                shape = autoChipShape,
                            )
                            .clickable { onCornerRadiusChange(WIDGET_CORNER_RADIUS_AUTO) }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.edit_widgets_corner_radius_auto),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isAutoRadius) FontWeight.SemiBold else FontWeight.Normal,
                            color = SheetInk,
                        )
                    }
                }
            }
            Slider(
                value = cornerSliderValue,
                onValueChange = { cornerSliderValue = it },
                onValueChangeFinished = {
                    val snappedDp = ((cornerSliderValue / 2f).roundToInt() * 2)
                        .coerceIn(MIN_WIDGET_CORNER_RADIUS_DP, MAX_WIDGET_CORNER_RADIUS_DP)
                    cornerSliderValue = snappedDp.toFloat()
                    onCornerRadiusChange(snappedDp)
                },
                valueRange = MIN_WIDGET_CORNER_RADIUS_DP.toFloat()..MAX_WIDGET_CORNER_RADIUS_DP.toFloat(),
                steps = 15,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onMonochromeThemeChange(!monochromeTheme) }
                    .padding(vertical = 6.dp, horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = stringResource(R.string.edit_widgets_monochrome_theme),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = SheetInk,
                    )
                    Text(
                        text = stringResource(R.string.edit_widgets_monochrome_theme_desc),
                        style = MaterialTheme.typography.labelSmall,
                        color = SheetInk.copy(alpha = 0.58f),
                    )
                }
                Switch(
                    checked = monochromeTheme,
                    onCheckedChange = onMonochromeThemeChange,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            AddWidgetCtaButton(
                enabled = canAddMore,
                label = if (canAddMore) {
                    stringResource(R.string.edit_widgets_add)
                } else {
                    stringResource(R.string.edit_widgets_max_reached, MAX_HOME_WIDGETS)
                },
                onClick = onOpenPicker,
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.edit_widgets_tip_long_press),
                style = MaterialTheme.typography.labelSmall,
                color = SheetInk.copy(alpha = 0.48f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AddWidgetCtaButton(
    enabled: Boolean,
    label: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (enabled) SheetAccent else SheetInk.copy(alpha = 0.10f),
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (enabled) {
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = null,
                tint = SheetOnAccent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) SheetOnAccent else SheetInk.copy(alpha = 0.45f),
        )
    }
}

@Composable
internal fun WidgetPickerContent(
    groupedProviders: List<WidgetProviderAppGroup>,
    totalMatchedCount: Int,
    hasAnyProviders: Boolean,
    isLoadingProviders: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    canAddMore: Boolean,
    hostManager: HomeWidgetHostManager,
    appsByPkgSerial: Map<String, AppInfo>,
    appsByPkg: Map<String, AppInfo>,
    previewCornerRadiusDp: Int,
    onBack: () -> Unit,
    onSelectWidget: (WidgetProviderItem) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.84f)
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.action_back),
                    tint = SheetInk,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.edit_widgets_add),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
                modifier = Modifier.weight(1f),
            )
            if (totalMatchedCount > 0) {
                Text(
                    text = totalMatchedCount.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = SheetInk.copy(alpha = 0.50f),
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val searchShape = RoundedCornerShape(14.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(searchShape)
                .background(SheetInk.copy(alpha = 0.08f))
                .border(1.dp, SheetInk.copy(alpha = 0.12f), searchShape)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                tint = SheetInk.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = stringResource(R.string.edit_widgets_search_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SheetInk.copy(alpha = 0.45f),
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = SheetInk),
                    cursorBrush = SolidColor(SheetInk),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (searchQuery.isNotEmpty()) {
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = { onSearchQueryChange("") },
                    modifier = Modifier.size(24.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.action_remove),
                        tint = SheetInk.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {
            isLoadingProviders && !hasAnyProviders -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.edit_widgets_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SheetInk.copy(alpha = 0.58f),
                    )
                }
            }
            groupedProviders.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.edit_widgets_no_matches),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SheetInk.copy(alpha = 0.58f),
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                ) {
                    items(
                        items = groupedProviders,
                        key = { "${it.packageName}|${it.userSerialNumber}|${it.isWorkProfile}" },
                    ) { group ->
                        val groupApp = appsByPkgSerial["${group.packageName}|${group.userSerialNumber}"]
                            ?: appsByPkg[group.packageName]
                        WidgetGroupSection(
                            group = group,
                            groupApp = groupApp,
                            hostManager = hostManager,
                            canAddMore = canAddMore,
                            previewCornerRadiusDp = previewCornerRadiusDp,
                            onSelectWidget = onSelectWidget,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetGroupSection(
    group: WidgetProviderAppGroup,
    groupApp: AppInfo?,
    hostManager: HomeWidgetHostManager,
    canAddMore: Boolean,
    previewCornerRadiusDp: Int,
    onSelectWidget: (WidgetProviderItem) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (groupApp != null) {
                AppIcon(app = groupApp, size = 22.dp)
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = group.appLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = SheetInk.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (group.isWorkProfile) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(SheetInk.copy(alpha = 0.12f))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.edit_widgets_work_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = SheetInk.copy(alpha = 0.80f),
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SheetInk.copy(alpha = 0.08f))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = group.widgets.size.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = SheetInk.copy(alpha = 0.55f),
                )
            }
        }

        group.widgets.forEach { providerItem ->
            WidgetProviderPreviewCard(
                item = providerItem,
                hostManager = hostManager,
                enabled = canAddMore,
                previewCornerRadiusDp = previewCornerRadiusDp,
                onClick = { if (canAddMore) onSelectWidget(providerItem) },
            )
        }
    }
}

@Composable
private fun WidgetProviderPreviewCard(
    item: WidgetProviderItem,
    hostManager: HomeWidgetHostManager,
    enabled: Boolean,
    previewCornerRadiusDp: Int,
    onClick: () -> Unit,
) {
    val density = LocalDensity.current
    val maxPreviewW = with(density) { 260.dp.roundToPx() }
    val maxPreviewH = with(density) { 104.dp.roundToPx() }
    var previewBitmap by remember(item.provider, item.userSerialNumber) {
        mutableStateOf<ImageBitmap?>(null)
    }
    LaunchedEffect(item.provider, item.userSerialNumber) {
        previewBitmap = hostManager.loadPreviewBitmap(item.providerInfo, maxPreviewW, maxPreviewH)
    }

    val cardShape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clip(cardShape)
            .background(SheetInk.copy(alpha = 0.06f))
            .border(1.dp, SheetInk.copy(alpha = 0.10f), cardShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.widgetLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = SheetInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(SheetInk.copy(alpha = 0.08f))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "${item.spanX}×${item.spanY}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SheetInk.copy(alpha = 0.72f),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(SheetInk.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                    tint = SheetInk,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val previewShape = RoundedCornerShape(12.dp)
        val previewImageShape = RoundedCornerShape((previewCornerRadiusDp * 0.65f).coerceIn(0f, 20f).dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(108.dp)
                .clip(previewShape)
                .background(LocalSheetColors.current.well)
                .padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val bmp = previewBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.clip(previewImageShape),
                )
            }
        }

        val desc = item.description
        if (!desc.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = desc,
                style = MaterialTheme.typography.labelSmall,
                color = SheetInk.copy(alpha = 0.58f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

fun widgetHeightLabelRes(preset: WidgetCarouselHeight): Int = when (preset) {
    WidgetCarouselHeight.COMPACT -> R.string.widget_height_compact
    WidgetCarouselHeight.MEDIUM -> R.string.widget_height_medium
    WidgetCarouselHeight.LARGE -> R.string.widget_height_large
}

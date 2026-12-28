package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.ui.graphics.SolidColor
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
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.FolderShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_FOLDER_NAME_LENGTH
import io.github.bonfiglioalessio.openlauncher.data.model.StoredHomeWidget
import io.github.bonfiglioalessio.openlauncher.data.model.WIDGET_CORNER_RADIUS_AUTO
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.model.normalizeAppLabel
import io.github.bonfiglioalessio.openlauncher.data.widget.HomeWidgetHostManager
import io.github.bonfiglioalessio.openlauncher.data.widget.WidgetProviderItem
import io.github.bonfiglioalessio.openlauncher.data.widget.filterWidgetProviders
import io.github.bonfiglioalessio.openlauncher.data.widget.groupWidgetProvidersByApp
import io.github.bonfiglioalessio.openlauncher.data.widget.readSystemWidgetCornerRadiusPx
import io.github.bonfiglioalessio.openlauncher.data.widget.resolveWidgetCornerRadiusDp
import io.github.bonfiglioalessio.openlauncher.ui.components.AppIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.FolderIconPickerBody
import io.github.bonfiglioalessio.openlauncher.ui.components.FolderPreviewIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.LocalIconPackKey
import io.github.bonfiglioalessio.openlauncher.ui.components.ShortcutIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.dragHandle
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberDragDropListState
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalSheetColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetAccent
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetOnAccent

@Composable
fun EditFolderSheet(
    isNewFolder: Boolean,
    initialName: String,
    initialApps: List<FolderApp>,
    allApps: List<AppInfo>,
    onSave: (name: String, apps: List<FolderApp>, placement: FolderPlacement, customIcon: String?) -> Unit,
    onUngroup: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    initialPlacement: FolderPlacement = FolderPlacement.HOME,
    initialCustomIcon: String? = null,
    folderWidget: StoredHomeWidget? = null,
    resolvedFolderWidget: ResolvedHomeWidget? = null,
    folderWidgetHeight: WidgetCarouselHeight = WidgetCarouselHeight.MEDIUM,
    widgetHostManager: HomeWidgetHostManager? = null,
    widgetProviders: List<WidgetProviderItem> = emptyList(),
    isLoadingWidgetProviders: Boolean = false,
    widgetPrivateProfileSerials: Set<Long> = emptySet(),
    widgetCornerRadiusDp: Int = WIDGET_CORNER_RADIUS_AUTO,
    onAddFolderWidget: ((WidgetProviderItem) -> Unit)? = null,
    onRemoveFolderWidget: (() -> Unit)? = null,
    onReconfigureFolderWidget: ((Int) -> Unit)? = null,
    onFolderWidgetHeightChange: ((WidgetCarouselHeight) -> Unit)? = null,
    initialShortcuts: List<HomeEntry.Shortcut> = emptyList(),
    availableShortcuts: List<HomeEntry.Shortcut> = emptyList(),
    onSaveShortcuts: ((List<FolderShortcut>) -> Unit)? = null,
) {
    var folderName by remember { mutableStateOf(initialName.take(MAX_FOLDER_NAME_LENGTH)) }
    var placement by remember { mutableStateOf(initialPlacement) }
    var customIcon by remember { mutableStateOf(initialCustomIcon) }
    val folderAppsList = remember { initialApps.toMutableStateList() }
    val selectedShortcutKeys = remember {
        initialShortcuts.map { it.shortcut.shortcutKey }.toMutableStateList()
    }
    var showingPicker by remember { mutableStateOf(false) }
    var showingIconPicker by remember { mutableStateOf(false) }
    var showingWidgetPicker by remember { mutableStateOf(false) }
    var widgetSearchQuery by remember { mutableStateOf("") }

    BackHandler(enabled = showingPicker || showingIconPicker || showingWidgetPicker) {
        when {
            showingWidgetPicker -> showingWidgetPicker = false
            showingIconPicker -> showingIconPicker = false
            else -> showingPicker = false
        }
    }

    val selectableApps = remember(allApps) {
        allApps.filterNot { it.isPrivateSpace || it.isProfilePaused }
    }
    val selectableByKey = remember(selectableApps) {
        selectableApps.associateBy { it.appKey }
    }
    val appsByKey = remember(allApps) {
        allApps.filterNot { it.isPrivateSpace }.associateBy { it.appKey }
    }
    val appsByPkg = remember(allApps) {
        allApps.filterNot { it.isPrivateSpace }.associateBy { it.packageName }
    }

    val viewState = when {
        showingWidgetPicker -> EditFolderView.WIDGET_PICKER
        showingIconPicker -> EditFolderView.ICON_PICKER
        showingPicker -> EditFolderView.APP_PICKER
        else -> EditFolderView.MAIN
    }

    AnimatedContent(
        targetState = viewState,
        label = "editFolderSheetView",
        modifier = modifier,
    ) { viewMode ->
        when (viewMode) {
            EditFolderView.MAIN -> {
            val listState = rememberLazyListState()
            val dragDropState = rememberDragDropListState(
                listState = listState,
                onMove = { from, to ->
                    if (from in folderAppsList.indices && to in folderAppsList.indices) {
                        folderAppsList.add(to, folderAppsList.removeAt(from))
                    }
                },
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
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
                        text = stringResource(
                            if (isNewFolder) R.string.create_folder_title else R.string.edit_folder_title
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = SheetInk,
                    )
                    Row {
                        TextButton(onClick = onDismiss) {
                            Text(
                                text = stringResource(R.string.action_cancel),
                                color = SheetInk.copy(alpha = 0.72f),
                            )
                        }
                        TextButton(
                            onClick = {
                                val normalized = folderAppsList.mapIndexed { idx, app ->
                                    app.copy(position = idx)
                                }
                                if (onSaveShortcuts != null) {
                                    val shortcutMap = (initialShortcuts + availableShortcuts)
                                        .associateBy { it.shortcut.shortcutKey }
                                    val savedShortcuts = selectedShortcutKeys.mapIndexedNotNull { idx, key ->
                                        val sc = shortcutMap[key]?.shortcut ?: return@mapIndexedNotNull null
                                        FolderShortcut(
                                            folderId = 0L,
                                            position = idx,
                                            packageName = sc.packageName,
                                            shortcutId = sc.shortcutId,
                                            userHandleString = sc.userSerial,
                                        )
                                    }
                                    onSaveShortcuts(savedShortcuts)
                                }
                                onSave(folderName, normalized, placement, customIcon)
                            },
                        ) {
                            Text(
                                text = stringResource(R.string.action_save),
                                color = SheetInk,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val inputShape = RoundedCornerShape(14.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(inputShape)
                        .background(SheetInk.copy(alpha = 0.08f))
                        .border(1.dp, SheetInk.copy(alpha = 0.14f), inputShape)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                ) {
                    if (folderName.isEmpty()) {
                        Text(
                            text = stringResource(R.string.folder_name_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = SheetInk.copy(alpha = 0.45f),
                        )
                    }
                    BasicTextField(
                        value = folderName,
                        onValueChange = { folderName = it.take(MAX_FOLDER_NAME_LENGTH) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = SheetInk),
                        cursorBrush = SolidColor(SheetInk),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.folder_placement_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = SheetInk.copy(alpha = 0.62f),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FolderPlacement.entries.forEach { option ->
                        val selected = placement == option
                        val optionShape = RoundedCornerShape(12.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(optionShape)
                                .background(if (selected) SheetAccent else SheetInk.copy(alpha = 0.08f))
                                .border(
                                    width = 1.dp,
                                    color = if (selected) SheetAccent else SheetInk.copy(alpha = 0.14f),
                                    shape = optionShape,
                                )
                                .clickable { placement = option }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(folderPlacementLabelRes(option)),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) SheetOnAccent else SheetInk.copy(alpha = 0.78f),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.folder_icon_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = SheetInk.copy(alpha = 0.62f),
                )
                Spacer(modifier = Modifier.height(6.dp))
                val iconRowShape = RoundedCornerShape(12.dp)
                val previewApps = folderAppsList.mapNotNull { item ->
                    selectableByKey[item.appKey] ?: appsByKey[item.appKey]
                }.take(4)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(iconRowShape)
                        .background(SheetInk.copy(alpha = 0.08f))
                        .border(1.dp, SheetInk.copy(alpha = 0.14f), iconRowShape)
                        .clickable { showingIconPicker = true }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FolderPreviewIcon(
                        apps = previewApps,
                        boxSize = 30.dp,
                        iconSize = 11.dp,
                        cornerRadius = 8.dp,
                        customIcon = customIcon,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (customIcon == null) {
                            stringResource(R.string.folder_icon_default_subtitle)
                        } else {
                            stringResource(R.string.folder_icon_custom_subtitle)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = SheetInk,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(R.string.change_icon),
                        style = MaterialTheme.typography.labelLarge,
                        color = SheetInk.copy(alpha = 0.78f),
                    )
                }

                if (!isNewFolder && widgetHostManager != null && onAddFolderWidget != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.folder_widget_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = SheetInk.copy(alpha = 0.62f),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val widgetRowShape = RoundedCornerShape(12.dp)
                    if (folderWidget == null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(widgetRowShape)
                                .background(SheetInk.copy(alpha = 0.08f))
                                .border(1.dp, SheetInk.copy(alpha = 0.14f), widgetRowShape)
                                .clickable {
                                    widgetSearchQuery = ""
                                    showingWidgetPicker = true
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_add),
                                contentDescription = null,
                                tint = SheetInk.copy(alpha = 0.85f),
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.folder_widget_add),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = SheetInk,
                                )
                                Text(
                                    text = stringResource(R.string.folder_widget_empty_desc),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SheetInk.copy(alpha = 0.58f),
                                )
                            }
                        }
                    } else {
                        val context = LocalContext.current
                        val pm = context.packageManager
                        val widgetAppInfo = appsByKey["${folderWidget.packageName}|${folderWidget.userSerialNumber}"]
                            ?: appsByPkg[folderWidget.packageName]
                        val info = resolvedFolderWidget?.info
                            ?: remember(folderWidget.appWidgetId) {
                                widgetHostManager.getAppWidgetInfo(folderWidget.appWidgetId)
                            }
                        val widgetLabel = remember(folderWidget.appWidgetId, info, widgetAppInfo) {
                            runCatching { info?.loadLabel(pm) }.getOrNull()
                                ?.takeIf { it.isNotBlank() }
                                ?: widgetAppInfo?.appLabel
                                ?: folderWidget.packageName
                        }
                        val appLabel = widgetAppInfo?.appLabel ?: folderWidget.packageName
                        val widgetSubtitle = when {
                            resolvedFolderWidget == null && folderWidget.userSerialNumber != 0L ->
                                stringResource(R.string.work_paused_label)
                            folderWidget.userSerialNumber != 0L ->
                                "$appLabel · ${stringResource(R.string.edit_widgets_work_badge)}"
                            else -> appLabel
                        }
                        val reconfigurable = resolvedFolderWidget?.isReconfigurable == true ||
                            (info != null && widgetHostManager.isReconfigurable(info))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(widgetRowShape)
                                .background(SheetInk.copy(alpha = 0.08f))
                                .border(1.dp, SheetInk.copy(alpha = 0.14f), widgetRowShape)
                                .clickable {
                                    widgetSearchQuery = ""
                                    showingWidgetPicker = true
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (widgetAppInfo != null) {
                                AppIcon(app = widgetAppInfo, size = 26.dp)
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
                                    text = widgetSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SheetInk.copy(alpha = 0.58f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = stringResource(R.string.folder_widget_change),
                                style = MaterialTheme.typography.labelMedium,
                                color = SheetInk.copy(alpha = 0.72f),
                                modifier = Modifier.padding(end = 4.dp),
                            )
                            if (reconfigurable && onReconfigureFolderWidget != null) {
                                IconButton(
                                    onClick = { onReconfigureFolderWidget(folderWidget.appWidgetId) },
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
                            if (onRemoveFolderWidget != null) {
                                IconButton(
                                    onClick = onRemoveFolderWidget,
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

                        if (onFolderWidgetHeightChange != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.folder_widget_height),
                                style = MaterialTheme.typography.labelMedium,
                                color = SheetInk.copy(alpha = 0.62f),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                WidgetCarouselHeight.entries.forEach { preset ->
                                    val selected = preset == folderWidgetHeight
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
                                            .clickable { onFolderWidgetHeightChange(preset) }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(widgetHeightLabelRes(preset)),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = SheetInk,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (folderAppsList.isEmpty()) {
                    Text(
                        text = stringResource(R.string.folder_empty_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SheetInk.copy(alpha = 0.58f),
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                    ) {
                        itemsIndexed(
                            items = folderAppsList,
                            key = { _, item -> item.appKey },
                        ) { index, item ->
                            val isDragging = dragDropState.draggingItemIndex == index
                            val resolved = appsByKey[item.appKey]
                            val rowShape = RoundedCornerShape(12.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (isDragging) 1f else 0f)
                                    .offset { dragDropState.offsetForItem(index) }
                                    .clip(rowShape)
                                    .background(
                                        if (isDragging) SheetInk.copy(alpha = 0.12f)
                                        else Color.Transparent
                                    )
                                    .padding(vertical = 7.dp, horizontal = 4.dp),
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
                                val hasWorkUser = resolved?.isWorkProfile == true ||
                                    (item.userHandleString.isNotBlank() && item.userHandleString != "0")
                                val isDimmed = resolved == null || resolved.isProfilePaused
                                if (resolved != null) {
                                    Box(
                                        modifier = if (resolved.isProfilePaused) Modifier.alpha(0.55f) else Modifier,
                                    ) {
                                        AppIcon(app = resolved, size = 28.dp)
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(SheetInk.copy(alpha = 0.08f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painter = painterResource(
                                                if (hasWorkUser) R.drawable.ic_work else R.drawable.ic_folder
                                            ),
                                            contentDescription = null,
                                            tint = SheetInk.copy(alpha = 0.6f),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = resolved?.appLabel ?: item.displayName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = SheetInk.copy(alpha = if (isDimmed) 0.68f else 1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val subtitle = when {
                                        resolved?.isProfilePaused == true && resolved.isWorkProfile ->
                                            stringResource(R.string.work_paused_label)
                                        resolved?.isProfilePaused == true ->
                                            stringResource(R.string.folder_app_paused_label)
                                        resolved?.isWorkProfile == true ->
                                            stringResource(R.string.work_section_title)
                                        resolved == null && hasWorkUser ->
                                            stringResource(R.string.work_paused_label)
                                        resolved == null ->
                                            stringResource(R.string.folder_app_paused_label)
                                        else -> null
                                    }
                                    if (subtitle != null) {
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SheetInk.copy(alpha = 0.55f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { folderAppsList.removeAll { it.appKey == item.appKey } },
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
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SheetAccent)
                        .clickable { showingPicker = true }
                        .padding(vertical = 11.dp, horizontal = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        tint = SheetOnAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.folder_add_apps),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = SheetOnAccent,
                    )
                }

                if (!isNewFolder && onSaveShortcuts != null && (availableShortcuts.isNotEmpty() || initialShortcuts.isNotEmpty())) {
                    val allShortcutOptions = remember(availableShortcuts, initialShortcuts) {
                        (initialShortcuts + availableShortcuts).distinctBy { it.shortcut.shortcutKey }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.folder_edit_shortcuts_section),
                        style = MaterialTheme.typography.labelLarge,
                        color = SheetInk.copy(alpha = 0.62f),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    allShortcutOptions.forEach { entry ->
                        val key = entry.shortcut.shortcutKey
                        val selected = key in selectedShortcutKeys
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (selected) selectedShortcutKeys.remove(key)
                                    else selectedShortcutKeys.add(key)
                                }
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ShortcutIcon(
                                app = entry.app,
                                shortcutId = entry.shortcut.shortcutId,
                                size = 28.dp,
                                showAppBadge = true,
                                customIcon = entry.shortcut.customIcon,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SheetInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = entry.app.appLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SheetInk.copy(alpha = 0.55f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (selected) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_check),
                                    contentDescription = null,
                                    tint = SheetInk,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                if (!isNewFolder && (onUngroup != null || onDelete != null)) {
                    HorizontalDivider(
                        color = SheetInk.copy(alpha = 0.10f),
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        if (onUngroup != null) {
                            TextButton(onClick = onUngroup) {
                                Text(
                                    text = stringResource(R.string.folder_ungroup),
                                    color = SheetInk.copy(alpha = 0.85f),
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }
                        if (onDelete != null) {
                            TextButton(onClick = onDelete) {
                                Text(
                                    text = stringResource(R.string.folder_delete),
                                    color = LocalSheetColors.current.danger,
                                )
                            }
                        }
                    }
                }
            }
            }
            EditFolderView.APP_PICKER -> {
            var pickerQuery by remember { mutableStateOf("") }
            var selectedKeys by remember(showingPicker) {
                mutableStateOf(folderAppsList.map { it.appKey }.toSet())
            }

            val normalizedQuery = remember(pickerQuery) { normalizeAppLabel(pickerQuery.trim()) }
            val filteredApps = remember(selectableApps, normalizedQuery) {
                if (normalizedQuery.isEmpty()) selectableApps
                else selectableApps.filter { it.normalizedLabel.contains(normalizedQuery) }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.82f)
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { showingPicker = false },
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
                        text = stringResource(R.string.folder_select_apps),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = SheetInk,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            val kept = folderAppsList.filter { item ->
                                item.appKey !in selectableByKey || item.appKey in selectedKeys
                            }
                            val keptKeys = kept.mapTo(HashSet()) { it.appKey }
                            val added = selectableApps
                                .asSequence()
                                .filter { it.appKey in selectedKeys && it.appKey !in keptKeys }
                                .map { app ->
                                    FolderApp(
                                        folderId = 0L,
                                        position = 0,
                                        packageName = app.packageName,
                                        activityClassName = app.activityClassName,
                                        displayName = app.appLabel,
                                        userHandleString = app.userSerialNumber.toString(),
                                    )
                                }
                                .toList()
                            folderAppsList.clear()
                            folderAppsList.addAll((kept + added).mapIndexed { idx, app -> app.copy(position = idx) })
                            showingPicker = false
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.action_save),
                            color = SheetInk,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val searchShape = RoundedCornerShape(14.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(searchShape)
                        .background(SheetInk.copy(alpha = 0.08f))
                        .border(1.dp, SheetInk.copy(alpha = 0.12f), searchShape)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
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
                        if (pickerQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.folder_search_apps_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SheetInk.copy(alpha = 0.45f),
                            )
                        }
                        BasicTextField(
                            value = pickerQuery,
                            onValueChange = { pickerQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = SheetInk),
                            cursorBrush = SolidColor(SheetInk),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (pickerQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { pickerQuery = "" },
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

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 12.dp),
                ) {
                    items(
                        items = filteredApps,
                        key = { it.appKey },
                    ) { app ->
                        val checked = app.appKey in selectedKeys
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedKeys = if (checked) {
                                        selectedKeys - app.appKey
                                    } else {
                                        selectedKeys + app.appKey
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIcon(app = app, size = 30.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.appLabel,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = SheetInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (app.isWorkProfile) {
                                    Text(
                                        text = stringResource(R.string.work_section_title),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SheetInk.copy(alpha = 0.55f),
                                    )
                                }
                            }
                            Icon(
                                painter = painterResource(
                                    if (checked) R.drawable.ic_checkbox_checked else R.drawable.ic_checkbox_unchecked
                                ),
                                contentDescription = null,
                                tint = SheetInk.copy(alpha = if (checked) 1f else 0.55f),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
            }
            EditFolderView.ICON_PICKER -> {
                val iconPackKey = LocalIconPackKey.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.82f)
                        .padding(vertical = 6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { showingIconPicker = false },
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.change_folder_icon_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = SheetInk,
                            )
                            Text(
                                text = folderName.ifBlank { stringResource(R.string.folder_default_name) },
                                style = MaterialTheme.typography.bodySmall,
                                color = SheetInk.copy(alpha = 0.6f),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FolderIconPickerBody(
                        iconPackKey = iconPackKey,
                        currentCustomIcon = customIcon,
                        onPick = { picked ->
                            customIcon = picked
                            showingIconPicker = false
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            EditFolderView.WIDGET_PICKER -> {
                val hostMgr = widgetHostManager
                if (hostMgr != null && onAddFolderWidget != null) {
                    val context = LocalContext.current
                    val density = LocalDensity.current
                    val resolvedCornerRadiusDp = remember(widgetCornerRadiusDp, density.density) {
                        resolveWidgetCornerRadiusDp(
                            configuredDp = widgetCornerRadiusDp,
                            systemRadiusPx = readSystemWidgetCornerRadiusPx(context),
                            density = density.density,
                        )
                    }
                    val filteredProviders = remember(widgetProviders, widgetSearchQuery, widgetPrivateProfileSerials) {
                        filterWidgetProviders(
                            providers = widgetProviders,
                            query = widgetSearchQuery,
                            privateProfileSerials = widgetPrivateProfileSerials,
                        )
                    }
                    val groupedProviders = remember(filteredProviders) {
                        groupWidgetProvidersByApp(filteredProviders)
                    }
                    WidgetPickerContent(
                        groupedProviders = groupedProviders,
                        totalMatchedCount = filteredProviders.size,
                        hasAnyProviders = widgetProviders.isNotEmpty(),
                        isLoadingProviders = isLoadingWidgetProviders,
                        searchQuery = widgetSearchQuery,
                        onSearchQueryChange = { widgetSearchQuery = it },
                        canAddMore = true,
                        hostManager = hostMgr,
                        appsByPkgSerial = appsByKey,
                        appsByPkg = appsByPkg,
                        previewCornerRadiusDp = resolvedCornerRadiusDp,
                        onBack = { showingWidgetPicker = false },
                        onSelectWidget = { item ->
                            onAddFolderWidget(item)
                            showingWidgetPicker = false
                        },
                    )
                }
            }
        }
    }
}

private enum class EditFolderView { MAIN, APP_PICKER, ICON_PICKER, WIDGET_PICKER }

private fun folderPlacementLabelRes(placement: FolderPlacement): Int = when (placement) {
    FolderPlacement.HOME -> R.string.folder_placement_home
    FolderPlacement.DRAWER -> R.string.folder_placement_drawer
    FolderPlacement.BOTH -> R.string.folder_placement_both
}

package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChip
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipAction
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsAlignment
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsDisplayMode
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsShape
import io.github.bonfiglioalessio.openlauncher.data.model.normalizeAppLabel
import io.github.bonfiglioalessio.openlauncher.ui.components.AppIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.dragHandle
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberDragDropListState
import io.github.bonfiglioalessio.openlauncher.ui.components.resolveQuickChipCornerShape
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk

@Composable
fun EditQuickChipsSheet(
    currentChips: List<QuickChip>,
    allApps: List<AppInfo>,
    showQuickChips: Boolean,
    onToggleShowQuickChips: (Boolean) -> Unit,
    placement: QuickChipsPlacement,
    shape: QuickChipsShape,
    alignment: QuickChipsAlignment,
    displayMode: QuickChipsDisplayMode,
    onSaveStyle: (QuickChipsPlacement, QuickChipsShape, QuickChipsAlignment, QuickChipsDisplayMode) -> Unit,
    onSave: (List<QuickChip>) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val editList = remember(currentChips) { currentChips.toMutableStateList() }
    var selectedPlacement by remember(placement) { mutableStateOf(placement) }
    var selectedShape by remember(shape) { mutableStateOf(shape) }
    var selectedAlignment by remember(alignment) { mutableStateOf(alignment) }
    var selectedDisplayMode by remember(displayMode) { mutableStateOf(displayMode) }
    val activeKeys = editList.map { it.storageKey }.toSet()
    val appsByKey = remember(allApps) { allApps.associateBy { it.appKey } }
    var appFilter by remember { mutableStateOf("") }

    val availableActions = QuickChipAction.entries.filter { action ->
        "action:${action.id}" !in activeKeys
    }

    val availableApps = remember(allApps, activeKeys, appFilter) {
        val normalized = normalizeAppLabel(appFilter.trim())
        allApps.asSequence()
            .filter { !it.isPrivateSpace && "app:${it.appKey}" !in activeKeys }
            .filter { app ->
                normalized.isEmpty() || app.normalizedLabel.contains(normalized)
            }
            .take(40)
            .toList()
    }

    val listState = rememberLazyListState()
    val dragDropState = rememberDragDropListState(
        listState = listState,
        onMove = { from, to ->
            if (from in editList.indices && to in editList.indices) {
                editList.add(to, editList.removeAt(from))
            }
        },
    )

    Column(
        modifier = modifier
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.edit_chips_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Row {
                if (showQuickChips) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel), color = SheetInk.copy(alpha = 0.72f))
                    }
                    TextButton(
                        onClick = {
                            onSaveStyle(
                                selectedPlacement,
                                selectedShape,
                                selectedAlignment,
                                selectedDisplayMode,
                            )
                            onSave(editList.toList())
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.action_save),
                            color = SheetInk,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                } else {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = stringResource(R.string.action_done),
                            color = SheetInk,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            color = SheetInk.copy(alpha = 0.10f),
            modifier = Modifier.padding(vertical = 8.dp),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
        ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleShowQuickChips(!showQuickChips) }
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = stringResource(R.string.settings_show_quick_chips),
                    style = MaterialTheme.typography.bodyLarge,
                    color = SheetInk,
                )
                Text(
                    text = stringResource(R.string.settings_show_quick_chips_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = SheetInk.copy(alpha = 0.62f),
                )
            }
            Switch(
                checked = showQuickChips,
                onCheckedChange = onToggleShowQuickChips,
            )
        }
        HorizontalDivider(
            color = SheetInk.copy(alpha = 0.10f),
            modifier = Modifier.padding(vertical = 8.dp),
        )

        if (!showQuickChips) {
            Text(
                text = stringResource(R.string.edit_chips_disabled_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = SheetInk.copy(alpha = 0.62f),
                modifier = Modifier.padding(vertical = 14.dp),
            )
            return@Column
        }

        Text(
            text = stringResource(R.string.edit_chips_placement),
            style = MaterialTheme.typography.labelLarge,
            color = SheetInk.copy(alpha = 0.65f),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickChipsPlacement.entries.chunked(2).forEach { rowOptions ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowOptions.forEach { option ->
                        val selected = option == selectedPlacement
                        val optionShape = RoundedCornerShape(12.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(optionShape)
                                .background(
                                    if (selected) SheetInk.copy(alpha = 0.22f)
                                    else SheetInk.copy(alpha = 0.07f),
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) SheetInk.copy(alpha = 0.55f) else SheetInk.copy(alpha = 0.14f),
                                    shape = optionShape,
                                )
                                .clickable { selectedPlacement = option }
                                .padding(horizontal = 6.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(placementLabelRes(option)),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = SheetInk,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.edit_chips_shape),
            style = MaterialTheme.typography.labelLarge,
            color = SheetInk.copy(alpha = 0.65f),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickChipsShape.entries.forEach { option ->
                val selected = option == selectedShape
                val optionShape = resolveQuickChipCornerShape(option)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(optionShape)
                        .background(
                            if (selected) SheetInk.copy(alpha = 0.22f)
                            else SheetInk.copy(alpha = 0.07f),
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) SheetInk.copy(alpha = 0.55f) else SheetInk.copy(alpha = 0.14f),
                            shape = optionShape,
                        )
                        .clickable { selectedShape = option }
                        .padding(horizontal = 6.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(shapeLabelRes(option)),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = SheetInk,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.edit_chips_alignment),
            style = MaterialTheme.typography.labelLarge,
            color = SheetInk.copy(alpha = 0.65f),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickChipsAlignment.entries.forEach { option ->
                val selected = option == selectedAlignment
                val optionShape = RoundedCornerShape(12.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(optionShape)
                        .background(
                            if (selected) SheetInk.copy(alpha = 0.22f)
                            else SheetInk.copy(alpha = 0.07f),
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) SheetInk.copy(alpha = 0.55f) else SheetInk.copy(alpha = 0.14f),
                            shape = optionShape,
                        )
                        .clickable { selectedAlignment = option }
                        .padding(horizontal = 6.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(alignmentLabelRes(option)),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = SheetInk,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.edit_chips_display_mode),
            style = MaterialTheme.typography.labelLarge,
            color = SheetInk.copy(alpha = 0.65f),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickChipsDisplayMode.entries.forEach { option ->
                val selected = option == selectedDisplayMode
                val optionShape = RoundedCornerShape(12.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(optionShape)
                        .background(
                            if (selected) SheetInk.copy(alpha = 0.22f)
                            else SheetInk.copy(alpha = 0.07f),
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) SheetInk.copy(alpha = 0.55f) else SheetInk.copy(alpha = 0.14f),
                            shape = optionShape,
                        )
                        .clickable { selectedDisplayMode = option }
                        .padding(horizontal = 6.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(displayModeLabelRes(option)),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = SheetInk,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        HorizontalDivider(
            color = SheetInk.copy(alpha = 0.10f),
            modifier = Modifier.padding(vertical = 8.dp),
        )

        Text(
            text = stringResource(R.string.edit_chips_active),
            style = MaterialTheme.typography.labelLarge,
            color = SheetInk.copy(alpha = 0.65f),
        )
        Spacer(modifier = Modifier.height(6.dp))

        if (editList.isEmpty()) {
            Text(
                text = stringResource(R.string.edit_chips_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = SheetInk.copy(alpha = 0.58f),
                modifier = Modifier.padding(vertical = 12.dp),
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp),
            ) {
                itemsIndexed(
                    items = editList,
                    key = { _, item -> item.storageKey },
                ) { index, chip ->
                    val isDragging = dragDropState.draggingItemIndex == index
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 1f else 0f)
                            .offset { dragDropState.offsetForItem(index) }
                            .padding(vertical = 6.dp),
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
                        Spacer(modifier = Modifier.width(10.dp))
                        when (chip) {
                            is QuickChip.Action -> {
                                Icon(
                                    painter = painterResource(actionIconRes(chip.action)),
                                    contentDescription = null,
                                    tint = SheetInk.copy(alpha = 0.85f),
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(actionLabelRes(chip.action)),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = SheetInk,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            is QuickChip.App -> {
                                val resolved = appsByKey[chip.appKey]
                                if (resolved != null) {
                                    AppIcon(app = resolved, size = 24.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                }
                                Text(
                                    text = resolved?.appLabel ?: chip.appKey.substringBefore('|'),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = SheetInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        IconButton(
                            onClick = { editList.removeAt(index) },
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

        if (availableActions.isNotEmpty()) {
            HorizontalDivider(
                color = SheetInk.copy(alpha = 0.10f),
                modifier = Modifier.padding(vertical = 8.dp),
            )
            Text(
                text = stringResource(R.string.edit_chips_add_actions),
                style = MaterialTheme.typography.labelLarge,
                color = SheetInk.copy(alpha = 0.65f),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                availableActions.forEach { action ->
                    val shape = RoundedCornerShape(14.dp)
                    Row(
                        modifier = Modifier
                            .clip(shape)
                            .background(SheetInk.copy(alpha = 0.08f))
                            .border(1.dp, SheetInk.copy(alpha = 0.16f), shape)
                            .clickable { editList.add(QuickChip.Action(action)) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = null,
                            tint = SheetInk.copy(alpha = 0.8f),
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(actionLabelRes(action)),
                            style = MaterialTheme.typography.labelLarge,
                            color = SheetInk,
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            color = SheetInk.copy(alpha = 0.10f),
            modifier = Modifier.padding(vertical = 8.dp),
        )
        Text(
            text = stringResource(R.string.edit_chips_add_apps),
            style = MaterialTheme.typography.labelLarge,
            color = SheetInk.copy(alpha = 0.65f),
        )
        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SheetInk.copy(alpha = 0.08f))
                .border(1.dp, SheetInk.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            if (appFilter.isEmpty()) {
                Text(
                    text = stringResource(R.string.edit_chips_search_apps),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SheetInk.copy(alpha = 0.45f),
                )
            }
            BasicTextField(
                value = appFilter,
                onValueChange = { appFilter = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = SheetInk),
                cursorBrush = SolidColor(SheetInk),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 180.dp),
        ) {
            items(
                items = availableApps,
                key = { it.appKey },
            ) { app ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { editList.add(QuickChip.App(app.appKey)) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(app = app, size = 24.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = app.appLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SheetInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        tint = SheetInk.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        }
    }
}

private fun placementLabelRes(placement: QuickChipsPlacement): Int = when (placement) {
    QuickChipsPlacement.TOP -> R.string.quick_chips_placement_top
    QuickChipsPlacement.BELOW_CLOCK -> R.string.quick_chips_placement_below_clock
    QuickChipsPlacement.ABOVE_FAVORITES -> R.string.quick_chips_placement_above_favorites
    QuickChipsPlacement.BOTTOM -> R.string.quick_chips_placement_bottom
}

private fun shapeLabelRes(shape: QuickChipsShape): Int = when (shape) {
    QuickChipsShape.SQUARE -> R.string.quick_chips_shape_square
    QuickChipsShape.ROUNDED -> R.string.quick_chips_shape_rounded
    QuickChipsShape.PILL -> R.string.quick_chips_shape_pill
}

private fun alignmentLabelRes(alignment: QuickChipsAlignment): Int = when (alignment) {
    QuickChipsAlignment.START -> R.string.quick_chips_alignment_start
    QuickChipsAlignment.CENTER -> R.string.quick_chips_alignment_center
}

private fun displayModeLabelRes(mode: QuickChipsDisplayMode): Int = when (mode) {
    QuickChipsDisplayMode.DEFAULT -> R.string.favorites_display_default
    QuickChipsDisplayMode.ICONS_ONLY -> R.string.favorites_display_icons_only
    QuickChipsDisplayMode.TEXT_ONLY -> R.string.quick_chips_display_text_only
}

private fun actionIconRes(action: QuickChipAction): Int = when (action) {
    QuickChipAction.ALL_APPS -> R.drawable.ic_apps
    QuickChipAction.TIMELINE -> R.drawable.ic_calendar
    QuickChipAction.HUB -> R.drawable.ic_notifications
    QuickChipAction.WIDGETS -> R.drawable.ic_widgets
    QuickChipAction.ADD_TODO -> R.drawable.ic_checklist
    QuickChipAction.TORCH -> R.drawable.ic_flashlight
    QuickChipAction.SEARCH -> R.drawable.ic_search
    QuickChipAction.SETTINGS -> R.drawable.ic_settings
}

private fun actionLabelRes(action: QuickChipAction): Int = when (action) {
    QuickChipAction.ALL_APPS -> R.string.chip_all_apps
    QuickChipAction.TIMELINE -> R.string.chip_timeline
    QuickChipAction.HUB -> R.string.chip_hub
    QuickChipAction.WIDGETS -> R.string.chip_widgets
    QuickChipAction.ADD_TODO -> R.string.chip_add_todo
    QuickChipAction.TORCH -> R.string.chip_torch
    QuickChipAction.SEARCH -> R.string.chip_search
    QuickChipAction.SETTINGS -> R.string.chip_settings
}

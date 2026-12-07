package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChip
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipAction
import io.github.bonfiglioalessio.openlauncher.data.model.normalizeAppLabel
import io.github.bonfiglioalessio.openlauncher.ui.components.AppIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.dragHandle
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberDragDropListState

@Composable
fun EditQuickChipsSheet(
    currentChips: List<QuickChip>,
    allApps: List<AppInfo>,
    onSave: (List<QuickChip>) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    showQuickChips: Boolean? = null,
    onToggleShowQuickChips: ((Boolean) -> Unit)? = null,
) {
    val chipsEnabled = showQuickChips != false
    val editList = remember(currentChips) { currentChips.toMutableStateList() }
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

    Column(modifier = modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.edit_chips_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Row {
                if (chipsEnabled) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel), color = Color.White.copy(alpha = 0.72f))
                    }
                    TextButton(onClick = { onSave(editList.toList()) }) {
                        Text(
                            text = stringResource(R.string.action_save),
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                } else {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = stringResource(R.string.action_done),
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.10f),
            modifier = Modifier.padding(vertical = 8.dp),
        )

        if (showQuickChips != null && onToggleShowQuickChips != null) {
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
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.settings_show_quick_chips_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.62f),
                    )
                }
                Switch(
                    checked = showQuickChips,
                    onCheckedChange = onToggleShowQuickChips,
                )
            }
            HorizontalDivider(
                color = Color.White.copy(alpha = 0.10f),
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }

        if (!chipsEnabled) {
            Text(
                text = stringResource(R.string.edit_chips_disabled_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.62f),
                modifier = Modifier.padding(vertical = 14.dp),
            )
            return@Column
        }

        Text(
            text = stringResource(R.string.edit_chips_active),
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = 0.65f),
        )
        Spacer(modifier = Modifier.height(6.dp))

        if (editList.isEmpty()) {
            Text(
                text = stringResource(R.string.edit_chips_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.58f),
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
                            tint = Color.White.copy(alpha = 0.6f),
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
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(actionLabelRes(chip.action)),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White,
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
                                    color = Color.White,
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
                                tint = Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        if (availableActions.isNotEmpty()) {
            HorizontalDivider(
                color = Color.White.copy(alpha = 0.10f),
                modifier = Modifier.padding(vertical = 8.dp),
            )
            Text(
                text = stringResource(R.string.edit_chips_add_actions),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.65f),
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
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
                            .clickable { editList.add(QuickChip.Action(action)) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(actionLabelRes(action)),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.10f),
            modifier = Modifier.padding(vertical = 8.dp),
        )
        Text(
            text = stringResource(R.string.edit_chips_add_apps),
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = 0.65f),
        )
        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            if (appFilter.isEmpty()) {
                Text(
                    text = stringResource(R.string.edit_chips_search_apps),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.45f),
                )
            }
            BasicTextField(
                value = appFilter,
                onValueChange = { appFilter = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                cursorBrush = SolidColor(Color.White),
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
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

private fun actionIconRes(action: QuickChipAction): Int = when (action) {
    QuickChipAction.ALL_APPS -> R.drawable.ic_apps
    QuickChipAction.TIMELINE -> R.drawable.ic_calendar
    QuickChipAction.HUB -> R.drawable.ic_notifications
    QuickChipAction.ADD_TODO -> R.drawable.ic_checklist
    QuickChipAction.TORCH -> R.drawable.ic_flashlight
    QuickChipAction.SEARCH -> R.drawable.ic_search
    QuickChipAction.SETTINGS -> R.drawable.ic_settings
}

private fun actionLabelRes(action: QuickChipAction): Int = when (action) {
    QuickChipAction.ALL_APPS -> R.string.chip_all_apps
    QuickChipAction.TIMELINE -> R.string.chip_timeline
    QuickChipAction.HUB -> R.string.chip_hub
    QuickChipAction.ADD_TODO -> R.string.chip_add_todo
    QuickChipAction.TORCH -> R.string.chip_torch
    QuickChipAction.SEARCH -> R.string.chip_search
    QuickChipAction.SETTINGS -> R.string.chip_settings
}

package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.ShortcutPlacement
import io.github.bonfiglioalessio.openlauncher.ui.components.AppIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.ShortcutIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.FolderPreviewIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.dragHandle
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberDragDropListState
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk

private sealed interface EditFavoritesSheetMode {
    data object Overview : EditFavoritesSheetMode
    data object PickApps : EditFavoritesSheetMode
    data object NewFolder : EditFavoritesSheetMode
    data class EditFolder(val folderId: Long) : EditFavoritesSheetMode
}

@Composable
fun EditFavoritesSheet(
    favorites: List<FavoriteApp>,
    folders: List<HomeFolder>,
    folderAppsByFolderId: Map<Long, List<FolderApp>>,
    allApps: List<AppInfo>,
    resolveApp: (FavoriteApp) -> AppInfo?,
    onSave: (HomeEditDraft) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    shortcuts: List<HomeShortcut> = emptyList(),
    folderShortcuts: List<FolderShortcut> = emptyList(),
) {
    var draft by remember {
        mutableStateOf(
            HomeEditDraft.fromStored(
                favorites = favorites,
                folders = folders,
                folderAppsByFolderId = folderAppsByFolderId,
                shortcuts = shortcuts,
                folderShortcutsByFolderId = folderShortcuts.groupBy { it.folderId },
            )
        )
    }
    var editingDraftFolderId by remember { mutableStateOf<Long?>(null) }
    var creatingNewDraftFolder by remember { mutableStateOf(false) }
    var pickingApps by remember { mutableStateOf(false) }

    val folderFallbackName = stringResource(R.string.folder_default_name)
    val privateKeys = remember(allApps) {
        allApps.filter { it.isPrivateSpace }.mapTo(HashSet()) { it.appKey }
    }
    val allAppsByKey = remember(allApps) {
        allApps.filterNot { it.isPrivateSpace }.associateBy { it.appKey }
    }

    val sheetMode: EditFavoritesSheetMode = when {
        pickingApps -> EditFavoritesSheetMode.PickApps
        creatingNewDraftFolder -> EditFavoritesSheetMode.NewFolder
        editingDraftFolderId != null -> EditFavoritesSheetMode.EditFolder(editingDraftFolderId!!)
        else -> EditFavoritesSheetMode.Overview
    }

    BackHandler(enabled = sheetMode !is EditFavoritesSheetMode.Overview) {
        pickingApps = false
        creatingNewDraftFolder = false
        editingDraftFolderId = null
    }

    AnimatedContent(
        targetState = sheetMode,
        label = "editFavoritesSheetMode",
        modifier = modifier,
    ) { mode ->
        when (mode) {
            EditFavoritesSheetMode.PickApps -> {
                val initialKeys = remember(pickingApps, draft.entries) {
                    draft.entries.mapNotNullTo(HashSet()) { entry ->
                        (entry as? HomeEditEntry.App)?.let { appEntry ->
                            "${appEntry.favorite.packageName}|${appEntry.favorite.userHandleString.ifBlank { "0" }}"
                        }
                    }
                }
                PickFavoriteAppsSheet(
                    allApps = allApps,
                    initialSelectedKeys = initialKeys,
                    onSave = { selected ->
                        draft = draft.applySelectedApps(selected, privateKeys)
                        pickingApps = false
                    },
                    onDismiss = { pickingApps = false },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            EditFavoritesSheetMode.NewFolder -> {
                EditFolderSheet(
                    isNewFolder = true,
                    initialName = "",
                    initialApps = emptyList(),
                    allApps = allApps,
                    onSave = { name, apps, placement, customIcon ->
                        draft = draft.createDraftFolder(
                            name = name,
                            apps = apps,
                            fallbackName = folderFallbackName,
                            privateKeys = privateKeys,
                            placement = placement,
                            customIcon = customIcon,
                        )
                        creatingNewDraftFolder = false
                    },
                    onUngroup = null,
                    onDelete = null,
                    onDismiss = { creatingNewDraftFolder = false },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            is EditFavoritesSheetMode.EditFolder -> {
                val targetFolder = draft.entries
                    .filterIsInstance<HomeEditEntry.Folder>()
                    .firstOrNull { it.id == mode.folderId }
                val targetApps = draft.folderApps[mode.folderId].orEmpty()
                EditFolderSheet(
                    isNewFolder = false,
                    initialName = targetFolder?.name.orEmpty(),
                    initialApps = targetApps,
                    initialPlacement = targetFolder?.resolvedPlacement ?: FolderPlacement.HOME,
                    initialCustomIcon = targetFolder?.customIcon,
                    allApps = allApps,
                    initialShortcuts = resolveFolderShortcutEntries(
                        memberships = draft.shortcutsForFolder(mode.folderId),
                        shortcuts = shortcuts,
                        allAppsByKey = allAppsByKey,
                    ).map { entry ->
                        entry.copy(shortcut = entry.shortcut.copy(placement = ShortcutPlacement.FOLDER_ONLY.id))
                    },
                    availableShortcuts = (shortcuts + draft.folderShortcuts.orEmpty().values.flatten().map { fs ->
                        HomeShortcut(
                            position = fs.position,
                            packageName = fs.packageName,
                            shortcutId = fs.shortcutId,
                            label = "",
                            userHandleString = fs.userSerial,
                            placement = ShortcutPlacement.FOLDER_ONLY.id,
                        )
                    }).distinctBy { it.shortcutKey }.mapNotNull { row ->
                        val owner = allAppsByKey[row.appKey] ?: return@mapNotNull null
                        HomeEntry.Shortcut(
                            position = 0,
                            shortcut = row.copy(placement = ShortcutPlacement.FOLDER_ONLY.id),
                            app = owner,
                            label = row.effectiveLabel(null),
                            systemLabel = row.label,
                        )
                    },
                    onSaveShortcuts = { savedShortcuts ->
                        val currentDraft = draft
                        val currentFolder = currentDraft.entries
                            .filterIsInstance<HomeEditEntry.Folder>()
                            .firstOrNull { it.id == mode.folderId }
                        draft = currentDraft.updateDraftFolder(
                            folderId = mode.folderId,
                            name = currentFolder?.name.orEmpty(),
                            apps = currentDraft.folderApps[mode.folderId].orEmpty(),
                            fallbackName = folderFallbackName,
                            privateKeys = privateKeys,
                            placement = currentFolder?.resolvedPlacement,
                            customIcon = currentFolder?.customIcon,
                            shortcuts = savedShortcuts,
                        )
                    },
                    onSave = { name, apps, placement, customIcon ->
                        draft = draft.updateDraftFolder(
                            folderId = mode.folderId,
                            name = name,
                            apps = apps,
                            fallbackName = folderFallbackName,
                            privateKeys = privateKeys,
                            placement = placement,
                            customIcon = customIcon,
                            shortcuts = draft.shortcutsForFolder(mode.folderId),
                        )
                        editingDraftFolderId = null
                    },
                    onUngroup = {
                        draft = draft.ungroupDraftFolder(mode.folderId)
                        editingDraftFolderId = null
                    },
                    onDelete = {
                        val idx = draft.entries.indexOfFirst {
                            it is HomeEditEntry.Folder && it.id == mode.folderId
                        }
                        if (idx >= 0) {
                            draft = draft.removeEntry(idx)
                        }
                        editingDraftFolderId = null
                    },
                    onDismiss = { editingDraftFolderId = null },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            EditFavoritesSheetMode.Overview -> {
                val listState = rememberLazyListState()
                val dragDropState = rememberDragDropListState(
                    listState = listState,
                    onMove = { from, to ->
                        draft = draft.moveEntry(from, to)
                    },
                    canAcceptDrop = { from, target ->
                        val dragged = draft.entries.getOrNull(from)
                        (dragged is HomeEditEntry.App || dragged is HomeEditEntry.Shortcut) &&
                            draft.entries.getOrNull(target) is HomeEditEntry.Folder
                    },
                    onDropOnTarget = { from, target ->
                        draft = draft.mergeAppIntoFolder(from, target)
                    },
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.edit_favorites_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = SheetInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Row {
                            TextButton(onClick = onDismiss) {
                                Text(
                                    text = stringResource(R.string.action_cancel),
                                    color = SheetInk.copy(alpha = 0.72f),
                                )
                            }
                            TextButton(onClick = { onSave(draft) }) {
                                Text(
                                    text = stringResource(R.string.action_save),
                                    color = SheetInk,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    val actionButtonShape = RoundedCornerShape(14.dp)
                    val canSort = draft.entries.size > 1
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(actionButtonShape)
                            .background(SheetInk.copy(alpha = 0.08f))
                            .border(1.dp, SheetInk.copy(alpha = 0.14f), actionButtonShape)
                            .clickable { pickingApps = true }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = null,
                            tint = SheetInk.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.edit_favorites_add_apps),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = SheetInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(actionButtonShape)
                                .background(SheetInk.copy(alpha = 0.08f))
                                .border(1.dp, SheetInk.copy(alpha = 0.14f), actionButtonShape)
                                .clickable { creatingNewDraftFolder = true }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_folder),
                                contentDescription = null,
                                tint = SheetInk.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.new_folder),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = SheetInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .alpha(if (canSort) 1f else 0.4f)
                                .clip(actionButtonShape)
                                .background(SheetInk.copy(alpha = 0.08f))
                                .border(1.dp, SheetInk.copy(alpha = 0.14f), actionButtonShape)
                                .clickable(enabled = canSort) {
                                    draft = draft.sortedAlphabetically(
                                        labelFor = { entry ->
                                            when (entry) {
                                                is HomeEditEntry.App ->
                                                    resolveApp(entry.favorite)?.appLabel
                                                        ?: entry.favorite.displayName
                                                is HomeEditEntry.Folder -> entry.name
                                                is HomeEditEntry.Shortcut -> entry.shortcut.label
                                            }
                                        },
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_sort_by_alpha),
                                contentDescription = null,
                                tint = SheetInk.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.edit_favorites_sort_az),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = SheetInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (draft.entries.isEmpty()) {
                        Text(
                            text = stringResource(R.string.edit_favorites_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SheetInk.copy(alpha = 0.58f),
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp),
                        ) {
                            itemsIndexed(
                                items = draft.entries,
                                key = { _, entry -> entry.stableKey },
                            ) { index, entry ->
                                val isDragging = dragDropState.draggingItemIndex == index
                                val isDropTarget = dragDropState.hoveredDropTargetIndex == index
                                val rowShape = RoundedCornerShape(12.dp)

                                when (entry) {
                                    is HomeEditEntry.App -> {
                                        val app = resolveApp(entry.favorite)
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
                                                .padding(vertical = 8.dp, horizontal = 4.dp),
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
                                            if (app != null) {
                                                AppIcon(app = app, size = 26.dp)
                                                Spacer(modifier = Modifier.width(12.dp))
                                            } else {
                                                Spacer(modifier = Modifier.size(26.dp))
                                                Spacer(modifier = Modifier.width(12.dp))
                                            }
                                            Text(
                                                text = app?.appLabel ?: entry.favorite.displayName,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = SheetInk.copy(alpha = if (app != null) 1f else 0.68f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            IconButton(
                                                onClick = { draft = draft.removeEntry(index) },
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

                                    is HomeEditEntry.Shortcut -> {
                                        val owner = allAppsByKey[entry.shortcut.appKey]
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
                                                .padding(vertical = 8.dp, horizontal = 4.dp),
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
                                            if (owner != null) {
                                                ShortcutIcon(
                                                    app = owner,
                                                    shortcutId = entry.shortcut.shortcutId,
                                                    size = 26.dp,
                                                    showAppBadge = true,
                                                    customIcon = entry.shortcut.customIcon,
                                                )
                                            } else {
                                                Spacer(modifier = Modifier.size(26.dp))
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = entry.shortcut.label.ifBlank {
                                                        owner?.appLabel ?: entry.shortcut.packageName
                                                    },
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = SheetInk.copy(alpha = if (owner != null) 1f else 0.68f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (owner != null) {
                                                    Text(
                                                        text = owner.appLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = SheetInk.copy(alpha = 0.58f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { draft = draft.removeEntry(index) },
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

                                    is HomeEditEntry.Folder -> {
                                        val rawFolderApps = draft.folderApps[entry.id].orEmpty()
                                        val rawFolderShortcuts = draft.shortcutsForFolder(entry.id)
                                        val resolvedPreviewApps = remember(rawFolderApps, allAppsByKey) {
                                            rawFolderApps.mapNotNull { allAppsByKey[it.appKey] }
                                        }
                                        val resolvedPreviewShortcuts = remember(
                                            rawFolderShortcuts,
                                            shortcuts,
                                            allAppsByKey,
                                        ) {
                                            resolveFolderShortcutEntries(
                                                memberships = rawFolderShortcuts,
                                                shortcuts = shortcuts,
                                                allAppsByKey = allAppsByKey,
                                            )
                                        }
                                        val totalFolderItems = rawFolderApps.size + rawFolderShortcuts.size
                                        val rowBackground = when {
                                            isDropTarget -> SheetInk.copy(alpha = 0.14f)
                                            isDragging -> SheetInk.copy(alpha = 0.12f)
                                            else -> Color.Transparent
                                        }
                                        val borderModifier = if (isDropTarget) {
                                            Modifier.border(
                                                width = 1.dp,
                                                color = SheetInk.copy(alpha = 0.45f),
                                                shape = rowShape,
                                            )
                                        } else {
                                            Modifier
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .zIndex(if (isDragging) 1f else 0f)
                                                .offset { dragDropState.offsetForItem(index) }
                                                .clip(rowShape)
                                                .background(rowBackground)
                                                .then(borderModifier)
                                                .padding(vertical = 8.dp, horizontal = 4.dp),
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
                                            FolderPreviewIcon(
                                                apps = resolvedPreviewApps,
                                                boxSize = 26.dp,
                                                iconSize = 10.dp,
                                                cornerRadius = 7.dp,
                                                customIcon = entry.customIcon,
                                                shortcuts = resolvedPreviewShortcuts,
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(1.dp),
                                            ) {
                                                Text(
                                                    text = entry.name,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = FontWeight.Medium,
                                                    color = SheetInk,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = if (isDropTarget) {
                                                        stringResource(R.string.folder_drop_to_add)
                                                    } else {
                                                        pluralStringResource(
                                                            R.plurals.folder_apps_count,
                                                            totalFolderItems,
                                                            totalFolderItems,
                                                        )
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SheetInk.copy(
                                                        alpha = if (isDropTarget) 0.92f else 0.58f
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            IconButton(
                                                onClick = { editingDraftFolderId = entry.id },
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_edit),
                                                    contentDescription = stringResource(R.string.folder_edit_cd),
                                                    tint = SheetInk.copy(alpha = 0.68f),
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = { draft = draft.removeEntry(index) },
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
                        }
                    }
                }
            }
        }
    }
}

/** Resolves one folder's stored shortcut memberships into displayable entries for the favorites sheet. */
internal fun resolveFolderShortcutEntries(
    memberships: List<FolderShortcut>,
    shortcuts: List<HomeShortcut>,
    allAppsByKey: Map<String, AppInfo>,
): List<HomeEntry.Shortcut> {
    val storedByKey = shortcuts.associateBy { it.shortcutKey }
    return memberships.mapNotNull { membership ->
        val owner = allAppsByKey[membership.appKey] ?: return@mapNotNull null
        val row = storedByKey[membership.shortcutKey] ?: HomeShortcut(
            position = membership.position,
            packageName = membership.packageName,
            shortcutId = membership.shortcutId,
            label = "",
            userHandleString = membership.userSerial,
        )
        HomeEntry.Shortcut(
            position = membership.position,
            shortcut = row.copy(userHandleString = membership.userSerial),
            app = owner,
            label = row.effectiveLabel(null),
            systemLabel = row.label,
        )
    }
}

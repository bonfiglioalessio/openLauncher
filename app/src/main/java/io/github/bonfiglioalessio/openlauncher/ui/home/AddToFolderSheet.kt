package io.github.bonfiglioalessio.openlauncher.ui.home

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FolderPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_FOLDER_NAME_LENGTH
import io.github.bonfiglioalessio.openlauncher.ui.components.AppIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.ShortcutIcon
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetAccent
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetOnAccent

@Composable
fun AddToFolderSheet(
    app: AppInfo,
    folders: List<HomeFolder>,
    memberFolderIds: Set<Long>,
    folderAppCounts: Map<Long, Int>,
    onToggleFolder: (folderId: Long) -> Unit,
    onCreateFolderWithApp: (name: String, placement: FolderPlacement) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    initialPlacement: FolderPlacement = FolderPlacement.HOME,
    foldersWithShortcuts: Set<Long> = emptySet(),
) {
    AddItemToFolderSheet(
        headerIcon = { AppIcon(app = app, size = 32.dp) },
        itemLabel = app.appLabel,
        folders = folders,
        memberFolderIds = memberFolderIds,
        folderItemCounts = folderAppCounts,
        onToggleFolder = onToggleFolder,
        onCreateFolderWithItem = onCreateFolderWithApp,
        onDismiss = onDismiss,
        modifier = modifier,
        initialPlacement = initialPlacement,
        foldersWithShortcuts = foldersWithShortcuts,
    )
}

@Composable
fun AddShortcutToFolderSheet(
    shortcut: HomeEntry.Shortcut,
    folders: List<HomeFolder>,
    memberFolderIds: Set<Long>,
    folderItemCounts: Map<Long, Int>,
    onToggleFolder: (folderId: Long) -> Unit,
    onCreateFolderWithShortcut: (name: String, placement: FolderPlacement) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    initialPlacement: FolderPlacement = FolderPlacement.HOME,
    foldersWithShortcuts: Set<Long> = emptySet(),
) {
    AddItemToFolderSheet(
        headerIcon = {
            ShortcutIcon(
                app = shortcut.app,
                shortcutId = shortcut.shortcut.shortcutId,
                size = 32.dp,
                showAppBadge = true,
                customIcon = shortcut.shortcut.customIcon,
            )
        },
        itemLabel = shortcut.label,
        folders = folders,
        memberFolderIds = memberFolderIds,
        folderItemCounts = folderItemCounts,
        onToggleFolder = onToggleFolder,
        onCreateFolderWithItem = onCreateFolderWithShortcut,
        onDismiss = onDismiss,
        modifier = modifier,
        initialPlacement = initialPlacement,
        foldersWithShortcuts = foldersWithShortcuts,
    )
}

@Composable
private fun AddItemToFolderSheet(
    headerIcon: @Composable () -> Unit,
    itemLabel: String,
    folders: List<HomeFolder>,
    memberFolderIds: Set<Long>,
    folderItemCounts: Map<Long, Int>,
    onToggleFolder: (folderId: Long) -> Unit,
    onCreateFolderWithItem: (name: String, placement: FolderPlacement) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    initialPlacement: FolderPlacement = FolderPlacement.HOME,
    foldersWithShortcuts: Set<Long> = emptySet(),
) {
    var newFolderName by remember { mutableStateOf("") }
    var newFolderPlacement by remember(initialPlacement) { mutableStateOf(initialPlacement) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            headerIcon()
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.add_to_folder),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SheetInk,
                )
                Text(
                    text = itemLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = SheetInk.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = SheetInk.copy(alpha = 0.72f),
                )
            }
        }

        HorizontalDivider(
            color = SheetInk.copy(alpha = 0.10f),
            modifier = Modifier.padding(vertical = 8.dp),
        )

        if (folders.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
            ) {
                items(
                    items = folders,
                    key = { it.id },
                ) { folder ->
                    val isMember = folder.id in memberFolderIds
                    val count = folderItemCounts[folder.id] ?: 0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onToggleFolder(folder.id)
                                onDismiss()
                            }
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_folder),
                            contentDescription = null,
                            tint = SheetInk.copy(alpha = 0.85f),
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = SheetInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val countRes = if (folder.id in foldersWithShortcuts) {
                                R.plurals.folder_items_count
                            } else {
                                R.plurals.folder_apps_count
                            }
                            val countText = pluralStringResource(countRes, count, count)
                            val subtitleText = when (folder.resolvedPlacement) {
                                FolderPlacement.HOME -> countText
                                FolderPlacement.DRAWER -> "$countText · ${stringResource(R.string.folder_placement_drawer)}"
                                FolderPlacement.BOTH -> "$countText · ${stringResource(R.string.folder_placement_both)}"
                            }
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = SheetInk.copy(alpha = 0.55f),
                            )
                        }
                        if (isMember) {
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
            Spacer(modifier = Modifier.height(10.dp))
        }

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
                val selected = newFolderPlacement == option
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
                        .clickable { newFolderPlacement = option }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(addFolderPlacementLabelRes(option)),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) SheetOnAccent else SheetInk.copy(alpha = 0.78f),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        val inputShape = RoundedCornerShape(14.dp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(inputShape)
                    .background(SheetInk.copy(alpha = 0.08f))
                    .border(1.dp, SheetInk.copy(alpha = 0.12f), inputShape)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                if (newFolderName.isEmpty()) {
                    Text(
                        text = stringResource(R.string.folder_name_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SheetInk.copy(alpha = 0.45f),
                    )
                }
                BasicTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it.take(MAX_FOLDER_NAME_LENGTH) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = SheetInk),
                    cursorBrush = SolidColor(SheetInk),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(SheetAccent)
                    .clickable {
                        onCreateFolderWithItem(newFolderName, newFolderPlacement)
                        onDismiss()
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                    tint = SheetOnAccent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.folder_default_name),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = SheetOnAccent,
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

private fun addFolderPlacementLabelRes(placement: FolderPlacement): Int = when (placement) {
    FolderPlacement.HOME -> R.string.folder_placement_home
    FolderPlacement.DRAWER -> R.string.folder_placement_drawer
    FolderPlacement.BOTH -> R.string.folder_placement_both
}

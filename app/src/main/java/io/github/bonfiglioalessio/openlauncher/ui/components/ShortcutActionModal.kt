package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk

/** Long-press menu of a shortcut on Home. */
@Composable
fun ShortcutActionModal(
    entry: HomeEntry.Shortcut,
    onRemoveFromHome: () -> Unit,
    onOpenApp: () -> Unit,
    onAppInfo: () -> Unit,
    onDismiss: () -> Unit,
    onAddToHome: (() -> Unit)? = null,
    onToggleAppList: (() -> Unit)? = null,
    onAddToFolder: (() -> Unit)? = null,
    onRename: (() -> Unit)? = null,
    onChangeIcon: (() -> Unit)? = null,
    onDeleteCompletely: (() -> Unit)? = null,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShortcutIcon(
                    app = entry.app,
                    shortcutId = entry.shortcut.shortcutId,
                    size = 38.dp,
                    customIcon = entry.shortcut.customIcon,
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = SheetInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = entry.disabledMessage ?: formatShortcutSubtitle(
                            shortcutLabel = entry.label,
                            appLabel = entry.app.appLabel,
                            shortcutTag = stringResource(R.string.shortcut_subtitle_tag),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = SheetInk.copy(alpha = 0.62f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = SheetInk.copy(alpha = 0.10f))
            Spacer(modifier = Modifier.height(4.dp))

            if (entry.shortcut.isOnHome) {
                ShortcutModalRow(
                    iconRes = R.drawable.ic_favorite,
                    label = stringResource(R.string.shortcut_remove_from_home),
                    onClick = {
                        onRemoveFromHome()
                        onDismiss()
                    },
                )
            } else if (onAddToHome != null) {
                ShortcutModalRow(
                    iconRes = R.drawable.ic_favorite,
                    label = stringResource(R.string.shortcut_add_to_home_action),
                    onClick = {
                        onAddToHome()
                        onDismiss()
                    },
                )
            }
            if (onToggleAppList != null) {
                ShortcutModalRow(
                    iconRes = R.drawable.ic_apps,
                    label = stringResource(
                        if (entry.shortcut.isInDrawer) {
                            R.string.shortcut_remove_from_app_list
                        } else {
                            R.string.shortcut_add_to_app_list
                        },
                    ),
                    onClick = {
                        onToggleAppList()
                        onDismiss()
                    },
                )
            }
            if (onAddToFolder != null) {
                ShortcutModalRow(
                    iconRes = R.drawable.ic_folder,
                    label = stringResource(R.string.add_to_folder),
                    onClick = {
                        onDismiss()
                        onAddToFolder()
                    },
                )
            }
            if (onRename != null) {
                ShortcutModalRow(
                    iconRes = R.drawable.ic_edit,
                    label = stringResource(R.string.rename_app),
                    onClick = {
                        onDismiss()
                        onRename()
                    },
                )
            }
            if (onChangeIcon != null) {
                ShortcutModalRow(
                    iconRes = R.drawable.ic_palette,
                    label = stringResource(R.string.change_icon_title),
                    onClick = {
                        onDismiss()
                        onChangeIcon()
                    },
                )
            }
            ShortcutModalRow(
                iconRes = R.drawable.ic_open_in_new,
                label = stringResource(R.string.shortcut_open_app, entry.app.appLabel),
                onClick = {
                    onDismiss()
                    onOpenApp()
                },
            )
            ShortcutModalRow(
                iconRes = R.drawable.ic_info,
                label = stringResource(R.string.app_info),
                onClick = {
                    onDismiss()
                    onAppInfo()
                },
            )
            if (onDeleteCompletely != null) {
                ShortcutModalRow(
                    iconRes = R.drawable.ic_delete,
                    label = stringResource(R.string.shortcut_delete_action),
                    onClick = {
                        onDeleteCompletely()
                        onDismiss()
                    },
                )
            }
        }
    }
}

@Composable
private fun ShortcutModalRow(
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = SheetInk.copy(alpha = 0.9f),
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = SheetInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

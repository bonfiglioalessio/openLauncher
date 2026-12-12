package io.github.bonfiglioalessio.openlauncher.ui.home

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.notification.AppNotificationPreview
import io.github.bonfiglioalessio.openlauncher.data.notification.HubNotificationItem
import io.github.bonfiglioalessio.openlauncher.ui.components.ExpandableAppRow
import io.github.bonfiglioalessio.openlauncher.ui.components.InlineNotificationActions
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetOnInk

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
    onEditFolder: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expandedAppKeys by remember(folder.id) { mutableStateOf(emptySet<String>()) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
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
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(SheetInk.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.folder_apps_count,
                            folder.apps.size,
                            folder.apps.size,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = SheetInk.copy(alpha = 0.80f),
                    )
                }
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
            modifier = Modifier.padding(vertical = 8.dp),
        )

        if (folder.apps.isEmpty()) {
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
                        .background(SheetInk)
                        .clickable { onEditFolder() }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        tint = SheetOnInk,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.folder_add_apps),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = SheetOnInk,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
            ) {
                items(
                    items = folder.apps,
                    key = { it.appKey },
                ) { app ->
                    val notifCount = if (showNotificationPreviews) {
                        notificationPreviews[app.appKey]?.count ?: 0
                    } else {
                        0
                    }
                    val subtitle = if (app.isWorkProfile) {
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
                        iconSize = 36.dp,
                        onClick = {
                            onDismiss()
                            onAppClick(app)
                        },
                        onLongClick = { onAppLongClick(app) },
                    )
                }
            }
        }
    }
}

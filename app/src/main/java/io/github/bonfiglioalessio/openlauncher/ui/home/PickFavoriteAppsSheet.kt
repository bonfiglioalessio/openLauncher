package io.github.bonfiglioalessio.openlauncher.ui.home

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.normalizeAppLabel
import io.github.bonfiglioalessio.openlauncher.ui.components.AppIcon
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetAccent
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetOnAccent

@Composable
fun PickFavoriteAppsSheet(
    allApps: List<AppInfo>,
    initialSelectedKeys: Set<String>,
    onSave: (List<AppInfo>) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.pick_favorite_apps_title),
    includePausedProfiles: Boolean = false,
    selectedFirst: Boolean = false,
) {
    val selectableApps = remember(allApps, includePausedProfiles, selectedFirst, initialSelectedKeys) {
        val comparator = if (selectedFirst) {
            compareByDescending<AppInfo> { it.appKey in initialSelectedKeys }
                .thenBy { it.normalizedLabel }
                .thenBy { it.userSerialNumber }
        } else {
            compareBy<AppInfo> { it.normalizedLabel }
                .thenBy { it.userSerialNumber }
        }
        allApps
            .filterNot { if (includePausedProfiles) it.isPrivateSpace else it.isPrivateSpace || it.isProfilePaused }
            .sortedWith(comparator)
    }
    var query by remember { mutableStateOf("") }
    var selectedKeys by remember(initialSelectedKeys) { mutableStateOf(initialSelectedKeys) }
    val normalizedQuery = remember(query) { normalizeAppLabel(query.trim()) }
    val filteredApps = remember(selectableApps, normalizedQuery) {
        if (normalizedQuery.isEmpty()) selectableApps
        else selectableApps.filter { it.normalizedLabel.contains(normalizedQuery) }
    }

    Column(
        modifier = modifier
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
                onClick = onDismiss,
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
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = {
                    val chosen = selectableApps.filter { it.appKey in selectedKeys }
                    onSave(chosen)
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
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.pick_favorite_apps_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SheetInk.copy(alpha = 0.45f),
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = SheetInk),
                    cursorBrush = SolidColor(SheetInk),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.action_clear),
                    tint = SheetInk.copy(alpha = 0.55f),
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { query = "" },
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(
                items = filteredApps,
                key = { it.appKey },
            ) { app ->
                val isSelected = app.appKey in selectedKeys
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            selectedKeys = if (isSelected) {
                                selectedKeys - app.appKey
                            } else {
                                selectedKeys + app.appKey
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(
                        app = app,
                        size = 34.dp,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = app.appLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = SheetInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (app.isWorkProfile) {
                        Icon(
                            painter = painterResource(R.drawable.ic_work),
                            contentDescription = null,
                            tint = SheetInk.copy(alpha = 0.55f),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(16.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) SheetAccent else SheetInk.copy(alpha = 0.08f))
                            .border(
                                width = 1.dp,
                                color = if (isSelected) SheetAccent else SheetInk.copy(alpha = 0.25f),
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                tint = SheetOnAccent,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.normalizeAppLabel
import io.github.bonfiglioalessio.openlauncher.data.model.scoreAppSearchMatch
import io.github.bonfiglioalessio.openlauncher.ui.components.AppIcon
import io.github.bonfiglioalessio.openlauncher.util.HomeSwipeAction
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk

@Composable
fun SwipeActionPickerSheet(
    title: String,
    selectedAction: HomeSwipeAction,
    apps: List<AppInfo>,
    onSelect: (HomeSwipeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val trimmedQuery = query.trim()

    val displayedApps = remember(trimmedQuery, apps) {
        if (trimmedQuery.isEmpty()) {
            apps
        } else {
            val normalizedQuery = normalizeAppLabel(trimmedQuery)
            apps.mapNotNull { app ->
                val score = scoreAppSearchMatch(
                    appLabel = app.appLabel,
                    normalizedLabel = app.normalizedLabel,
                    rawQuery = trimmedQuery,
                    normalizedQuery = normalizedQuery,
                )
                if (score > 0) score to app else null
            }
                .sortedWith(compareByDescending<Pair<Int, AppInfo>> { it.first }.thenBy { it.second })
                .map { it.second }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight(0.75f)
            .imePadding()
            .padding(horizontal = 22.dp, vertical = 6.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = SheetInk,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SheetInk.copy(alpha = 0.08f))
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                tint = SheetInk.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SheetInk.copy(alpha = 0.5f),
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
                IconButton(
                    onClick = { query = "" },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.action_clear),
                        tint = SheetInk.copy(alpha = 0.7f),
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
        ) {
            if (trimmedQuery.isEmpty()) {
                item(key = "__none__") {
                    SwipePickerOptionRow(
                        title = stringResource(R.string.settings_off),
                        selected = selectedAction == HomeSwipeAction.None,
                        onClick = { onSelect(HomeSwipeAction.None) },
                    )
                }
                item(key = "__all_apps__") {
                    SwipePickerOptionRow(
                        title = stringResource(R.string.swipe_action_all_apps),
                        subtitle = stringResource(R.string.swipe_action_all_apps_desc),
                        selected = selectedAction == HomeSwipeAction.AllApps,
                        onClick = { onSelect(HomeSwipeAction.AllApps) },
                    )
                }
                item(key = "__divider__") {
                    HorizontalDivider(
                        color = SheetInk.copy(alpha = 0.10f),
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }
            }

            items(
                items = displayedApps,
                key = { it.appKey },
            ) { app ->
                val isSelected = selectedAction == HomeSwipeAction.LaunchApp(app.appKey)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(HomeSwipeAction.LaunchApp(app.appKey)) }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(app = app, size = 28.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = app.appLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = SheetInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                    )
                    Text(
                        text = if (isSelected) "✓" else "",
                        style = MaterialTheme.typography.bodyLarge,
                        color = SheetInk,
                    )
                }
            }

            if (trimmedQuery.isNotEmpty() && displayedApps.isEmpty()) {
                item(key = "__empty__") {
                    Text(
                        text = stringResource(R.string.swipe_action_no_results),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SheetInk.copy(alpha = 0.62f),
                        modifier = Modifier.padding(vertical = 16.dp, horizontal = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SwipePickerOptionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = SheetInk,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SheetInk.copy(alpha = 0.62f),
                )
            }
        }
        Text(
            text = if (selected) "✓" else "",
            style = MaterialTheme.typography.bodyLarge,
            color = SheetInk,
        )
    }
}

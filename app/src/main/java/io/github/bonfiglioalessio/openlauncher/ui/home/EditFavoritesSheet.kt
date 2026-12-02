package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.ui.components.AppIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.dragHandle
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberDragDropListState

@Composable
fun EditFavoritesSheet(
    favorites: List<FavoriteApp>,
    resolveApp: (FavoriteApp) -> AppInfo?,
    onSave: (List<FavoriteApp>) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val editList = remember(favorites) { favorites.toMutableStateList() }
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
                text = stringResource(R.string.edit_favorites_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Row {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel), color = Color.White.copy(alpha = 0.72f))
                }
                TextButton(onClick = {
                    onSave(editList.mapIndexed { index, fav -> fav.copy(position = index) })
                }) {
                    Text(stringResource(R.string.action_save), color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.10f),
            modifier = Modifier.padding(vertical = 8.dp),
        )

        if (editList.isEmpty()) {
            Text(
                text = stringResource(R.string.edit_favorites_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.62f),
                modifier = Modifier.padding(vertical = 24.dp),
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
            ) {
                itemsIndexed(
                    items = editList,
                    key = { _, item -> item.appKey },
                ) { index, fav ->
                    val isDragging = dragDropState.draggingItemIndex == index
                    val resolved = resolveApp(fav)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 1f else 0f)
                            .offset { dragDropState.offsetForItem(index) }
                            .padding(vertical = 8.dp),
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
                        if (resolved != null) {
                            AppIcon(app = resolved, size = 28.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                        Text(
                            text = resolved?.appLabel ?: fav.displayName,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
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
    }
}

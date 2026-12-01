package com.ykatchou.ylauncher.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ykatchou.ylauncher.data.model.AppInfo
import com.ykatchou.ylauncher.data.model.FavoriteApp

@Composable
fun EditFavoritesSheet(
    favorites: List<FavoriteApp>,
    resolveApp: (FavoriteApp) -> AppInfo?,
    onSave: (List<FavoriteApp>) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier)
}

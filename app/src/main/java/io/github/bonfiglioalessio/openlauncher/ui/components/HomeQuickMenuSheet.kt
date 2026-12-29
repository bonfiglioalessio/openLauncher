package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.annotation.DrawableRes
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
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk

@Composable
fun HomeQuickMenuSheet(
    showFavoritesOnHome: Boolean,
    onEditFavorites: () -> Unit,
    onEditWidgets: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)) {
        Text(
            text = stringResource(R.string.home_menu_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = SheetInk,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
        )
        HorizontalDivider(color = SheetInk.copy(alpha = 0.10f))
        Spacer(modifier = Modifier.height(4.dp))
        if (showFavoritesOnHome) {
            HomeQuickMenuRow(
                iconRes = R.drawable.ic_edit,
                label = stringResource(R.string.home_menu_edit_favorites),
                onClick = {
                    onDismiss()
                    onEditFavorites()
                },
            )
        }
        HomeQuickMenuRow(
            iconRes = R.drawable.ic_widgets,
            label = stringResource(R.string.home_menu_widgets),
            onClick = {
                onDismiss()
                onEditWidgets()
            },
        )
        HomeQuickMenuRow(
            iconRes = R.drawable.ic_palette,
            label = stringResource(R.string.home_menu_wallpaper),
            onClick = {
                onDismiss()
                onOpenWallpaperPicker()
            },
        )
        HomeQuickMenuRow(
            iconRes = R.drawable.ic_settings,
            label = stringResource(R.string.settings),
            onClick = {
                onDismiss()
                onOpenSettings()
            },
        )
    }
}

@Composable
private fun HomeQuickMenuRow(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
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

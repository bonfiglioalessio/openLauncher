package com.ykatchou.ylauncher.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ykatchou.ylauncher.R
import com.ykatchou.ylauncher.data.model.AlphabetListRow
import com.ykatchou.ylauncher.data.model.AppIndex
import com.ykatchou.ylauncher.data.model.AppInfo
import com.ykatchou.ylauncher.data.model.RailEntry
import com.ykatchou.ylauncher.ui.components.AppRow
import com.ykatchou.ylauncher.ui.theme.HomeTextColor
import com.ykatchou.ylauncher.ui.theme.HomeTextColorDim
import com.ykatchou.ylauncher.ui.theme.WallpaperTextShadow

@Composable
fun AlphabetOverlay(
    mode: HomeUiMode,
    appIndex: AppIndex,
    leftHandMode: Boolean,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onOpenRecentInstalls: () -> Unit,
    onOpenSettings: () -> Unit,
    onReturnHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val startPad = if (leftHandMode) 64.dp else 28.dp
    val endPad = if (leftHandMode) 28.dp else 64.dp

    when (mode) {
        is HomeUiMode.AlphabetScrubbing -> {
            if (mode.entry == RailEntry.Favorites) return

            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(start = startPad, end = endPad),
            ) {
                when (val entry = mode.entry) {
                    is RailEntry.Letter -> {
                        val apps = appIndex.appsBySection[entry.char].orEmpty()
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = entry.char.toString(),
                                style = MaterialTheme.typography.titleLarge.copy(shadow = WallpaperTextShadow),
                                color = HomeTextColorDim,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(bottom = 12.dp),
                            )
                            apps.forEach { app ->
                                AppRow(
                                    app = app,
                                    onClick = { onAppClick(app) },
                                    onLongClick = { onAppLongClick(app) },
                                )
                            }
                        }
                    }

                    RailEntry.Launcher -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 48.dp),
                            contentAlignment = Alignment.BottomStart,
                        ) {
                            LauncherFooterSection(
                                onOpenRecentInstalls = onOpenRecentInstalls,
                                onOpenSettings = onOpenSettings,
                            )
                        }
                    }

                    RailEntry.Favorites -> Unit
                }
            }
        }

        is HomeUiMode.AlphabetBrowse -> {
            BackHandler(onBack = onReturnHome)

            val targetIndex = when {
                mode.scrollToLauncherFooter -> appIndex.launcherFooterRowIndex
                mode.targetSection != null -> appIndex.sectionRowIndices[mode.targetSection] ?: 0
                else -> 0
            }.coerceIn(0, (appIndex.flatRows.size - 1).coerceAtLeast(0))

            val listState = rememberLazyListState(initialFirstVisibleItemIndex = targetIndex)
            LaunchedEffect(targetIndex) {
                if (targetIndex in appIndex.flatRows.indices) {
                    listState.scrollToItem(targetIndex)
                }
            }

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    top = 72.dp,
                    bottom = 96.dp,
                    start = startPad,
                    end = endPad,
                ),
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f)),
            ) {
                items(
                    items = appIndex.flatRows,
                    key = { row ->
                        when (row) {
                            is AlphabetListRow.Header -> "header_${row.char}"
                            is AlphabetListRow.App -> "app_${row.app.appKey}"
                            AlphabetListRow.LauncherFooter -> "launcher_footer"
                        }
                    },
                ) { row ->
                    when (row) {
                        is AlphabetListRow.Header -> {
                            Text(
                                text = row.char.toString(),
                                style = MaterialTheme.typography.titleLarge.copy(shadow = WallpaperTextShadow),
                                color = HomeTextColorDim,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
                            )
                        }

                        is AlphabetListRow.App -> {
                            AppRow(
                                app = row.app,
                                onClick = { onAppClick(row.app) },
                                onLongClick = { onAppLongClick(row.app) },
                            )
                        }

                        AlphabetListRow.LauncherFooter -> {
                            Spacer(modifier = Modifier.height(28.dp))
                            LauncherFooterSection(
                                onOpenRecentInstalls = onOpenRecentInstalls,
                                onOpenSettings = onOpenSettings,
                            )
                        }
                    }
                }
            }
        }

        else -> Unit
    }
}

@Composable
private fun LauncherFooterSection(
    onOpenRecentInstalls: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleMedium.copy(shadow = WallpaperTextShadow),
            color = HomeTextColorDim,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        FooterActionRow(
            iconRes = R.drawable.ic_history,
            label = stringResource(R.string.recent_installs),
            onClick = onOpenRecentInstalls,
        )
        FooterActionRow(
            iconRes = R.drawable.ic_settings,
            label = stringResource(R.string.settings),
            onClick = onOpenSettings,
        )
    }
}

@Composable
private fun FooterActionRow(
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = HomeTextColor,
            modifier = Modifier.size(26.dp),
        )
        Spacer(modifier = Modifier.width(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(shadow = WallpaperTextShadow),
            color = HomeTextColor,
        )
    }
}

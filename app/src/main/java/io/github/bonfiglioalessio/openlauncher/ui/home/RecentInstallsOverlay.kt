package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_ICON_SIZE_DP
import io.github.bonfiglioalessio.openlauncher.ui.components.AppRow
import io.github.bonfiglioalessio.openlauncher.ui.components.OverlayHeader
import io.github.bonfiglioalessio.openlauncher.ui.components.OverlayHeaderTextAction
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberOverlayHeaderHorizontalPadding
import io.github.bonfiglioalessio.openlauncher.ui.components.overlayTopFade
import io.github.bonfiglioalessio.openlauncher.ui.components.shouldFillRowWidth
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColorDim
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperTextShadow
import io.github.bonfiglioalessio.openlauncher.ui.theme.rowsPageScrim

@Composable
fun RecentInstallsOverlay(
    recentApps: List<AppInfo>,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = DEFAULT_ICON_SIZE_DP.dp,
    showIcons: Boolean = true,
    showLabels: Boolean = true,
) {
    BackHandler(onBack = onBack)
    val density = LocalDensity.current
    val fillRowWidth = shouldFillRowWidth(with(density) { LocalWindowInfo.current.containerSize.width.toDp() })

    val headerPad = rememberOverlayHeaderHorizontalPadding()
    val horizontalPad = rememberOverlayHorizontalPadding()
    Column(
        modifier = modifier
            .fillMaxSize()
            // In the glass style the page is the glass, as a full-page folder is.
            .background(rowsPageScrim(0.58f))
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
            .navigationBarsPadding(),
    ) {
        OverlayHeader(
            title = stringResource(R.string.recent_installs),
            onBack = onBack,
            count = recentApps.size,
            modifier = Modifier.padding(horizontal = headerPad),
        ) {
            if (recentApps.isNotEmpty()) {
                OverlayHeaderTextAction(
                    text = stringResource(R.string.recent_installs_clear_all),
                    onClick = onClearAll,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (recentApps.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad)
                    .padding(vertical = 32.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_history),
                    contentDescription = null,
                    tint = HomeTextColorDim.copy(alpha = 0.5f),
                    modifier = Modifier.size(32.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.recent_installs_empty_title),
                    style = MaterialTheme.typography.titleMedium.copy(shadow = WallpaperTextShadow),
                    fontWeight = FontWeight.SemiBold,
                    color = HomeTextColor,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.recent_installs_empty_desc),
                    style = MaterialTheme.typography.bodySmall.copy(shadow = WallpaperTextShadow),
                    color = HomeTextColorDim,
                )
            }
        } else {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = horizontalPad, end = horizontalPad, bottom = 32.dp),
                modifier = Modifier.fillMaxSize().overlayTopFade(listState),
            ) {
                items(
                    items = recentApps,
                    key = { it.appKey },
                ) { app ->
                    AppRow(
                        app = app,
                        iconSize = iconSize,
                        showIcon = showIcons,
                        showLabel = showLabels,
                        fillWidth = fillRowWidth,
                        onClick = { onAppClick(app) },
                        onLongClick = { onAppLongClick(app) },
                        onSwipeAction = { onAppLongClick(app) },
                    )
                }
            }
        }
    }
}

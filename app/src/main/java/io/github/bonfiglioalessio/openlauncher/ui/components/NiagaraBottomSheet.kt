package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.ui.home.LARGE_SCREEN_SW_DP
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalSheetColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.OverlayTextColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperOverlayText

/** What to draw under the content of every sheet opened below the provider; null for nothing. */
internal val LocalSheetFooter = staticCompositionLocalOf<(@Composable () -> Unit)?> { null }

/**
 * Shared Niagara-style bottom sheet rising cleanly from the bottom edge.
 * Dark or light following the system theme (see [LocalSheetColors]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NiagaraBottomSheet(
    onDismiss: () -> Unit,
    sheetGesturesEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = LocalSheetColors.current
    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val config = LocalConfiguration.current
    val windowWidthDp = if (containerSize.width > 0) {
        with(density) { containerSize.width.toDp() }
    } else {
        config.screenWidthDp.dp
    }
    val windowHeightDp = if (containerSize.height > 0) {
        with(density) { containerSize.height.toDp() }
    } else {
        config.screenHeightDp.dp
    }
    val isFloating = windowWidthDp >= LARGE_SCREEN_SW_DP.dp && windowHeightDp >= 520.dp
    val sheetShape = if (isFloating) {
        RoundedCornerShape(28.dp)
    } else {
        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = sheetGesturesEnabled,
        modifier = Modifier
            .statusBarsPadding()
            .then(
                if (isFloating) {
                    Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                } else {
                    Modifier
                },
            ),
        sheetMaxWidth = 560.dp,
        shape = sheetShape,
        containerColor = colors.container,
        contentColor = colors.ink,
        scrimColor = Color.Black.copy(alpha = 0.50f),
        contentWindowInsets = { WindowInsets(0) },
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(
                        top = if (isFloating) 14.dp else 12.dp,
                        bottom = if (isFloating) 8.dp else 6.dp,
                    )
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.ink.copy(alpha = 0.28f)),
            )
        },
    ) {
        val overlayText = if (colors.isLight) {
            OverlayTextColors(
                text = colors.ink,
                textDim = colors.ink.copy(alpha = 0.74f),
                shadow = null,
                isDarkText = true,
            )
        } else {
            WallpaperOverlayText
        }
        CompositionLocalProvider(
            LocalInvertOutlineIcons provides colors.isLight,
            LocalOverlayText provides overlayText,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isFloating) Modifier else Modifier.navigationBarsPadding())
                    .padding(bottom = if (isFloating) 16.dp else 12.dp),
            ) {
                val footer = LocalSheetFooter.current
                if (footer == null) {
                    content()
                } else {
                    // Tall content gives up the room the footer needs, so both stay on screen.
                    Column(modifier = Modifier.weight(1f, fill = false), content = content)
                    footer()
                }
            }
        }
    }
}

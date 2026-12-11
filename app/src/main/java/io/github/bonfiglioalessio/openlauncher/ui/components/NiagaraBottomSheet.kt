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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalSheetColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.OverlayTextColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperOverlayText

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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = sheetGesturesEnabled,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.container,
        contentColor = colors.ink,
        scrimColor = Color.Black.copy(alpha = 0.50f),
        contentWindowInsets = { WindowInsets(0) },
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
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
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp),
                content = content,
            )
        }
    }
}

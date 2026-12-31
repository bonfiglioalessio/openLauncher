package io.github.bonfiglioalessio.openlauncher.ui.components

import android.os.Build
import android.view.View
import android.view.ViewParent
import android.view.Window
import android.view.WindowManager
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import io.github.bonfiglioalessio.openlauncher.ui.home.LARGE_SCREEN_SW_DP
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeDarkText
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalSheetColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalWallpaperBlur
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalWallpaperColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.OverlayTextColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.SHEET_SCRIM_ALPHA
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.frostedContainer
import io.github.bonfiglioalessio.openlauncher.ui.theme.glassPanelEdge
import io.github.bonfiglioalessio.openlauncher.ui.theme.glassPanels
import io.github.bonfiglioalessio.openlauncher.ui.theme.tintedContainer

/**
 * While the wallpaper blur option is on, blurs everything behind the sheet's own window, the
 * launcher's content included. The sheet opens that window anyway and SurfaceFlinger does the
 * blur, so the app draws nothing extra.
 */
@Composable
private fun SheetBlurBehind() {
    val blur = LocalWallpaperBlur.current
    if (!blur.isOn || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val view = LocalView.current
    val radiusPx = with(LocalDensity.current) { blur.radiusDp.dp.roundToPx() }
    DisposableEffect(view, radiusPx) {
        view.dialogWindow()?.let { window ->
            val attrs = window.attributes
            attrs.flags = attrs.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            attrs.blurBehindRadius = radiusPx
            // The system drops a blur layer that is fully transparent: keep a dim behind it.
            if (attrs.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND == 0) {
                attrs.flags = attrs.flags or WindowManager.LayoutParams.FLAG_DIM_BEHIND
                attrs.dimAmount = SHEET_BLUR_DIM_AMOUNT
            }
            window.attributes = attrs
        }
        onDispose { }
    }
}

private const val SHEET_BLUR_DIM_AMOUNT = 0.01f

/** The window of the dialog this view is shown in, or null outside a dialog. */
private fun View.dialogWindow(): Window? {
    var current: ViewParent? = parent
    while (current != null) {
        if (current is DialogWindowProvider) return current.window
        current = current.parent
    }
    return null
}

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
    val glass = glassPanels()
    // This sheet blurs everything behind its own window (SheetBlurBehind), so glass can show it.
    val frosted = glass && LocalWallpaperBlur.current.isOn
    val lightBackdrop = LocalHomeDarkText.current
    val wallpaperColor = LocalWallpaperColor.current
    val containerColor = remember(colors, glass, frosted, lightBackdrop, wallpaperColor) {
        when {
            frosted -> colors.frostedContainer(lightBackdrop)
            // Nothing shows through an opaque glass sheet: it takes the wallpaper's color instead.
            glass -> colors.tintedContainer(wallpaperColor)
            else -> colors.container
        }
    }
    val sheetTopInset = remember { mutableFloatStateOf(0f) }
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
        containerColor = containerColor,
        contentColor = colors.ink,
        scrimColor = Color.Black.copy(alpha = SHEET_SCRIM_ALPHA),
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
        SheetBlurBehind()
        CompositionLocalProvider(
            LocalInvertOutlineIcons provides colors.isLight,
            LocalOverlayText provides overlayText,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (glass) {
                            Modifier
                                // The sheet starts above this column, at its drag handle.
                                .onPlaced { sheetTopInset.floatValue = it.positionInParent().y }
                                .glassPanelEdge(sheetShape, openBottom = !isFloating) { sheetTopInset.floatValue }
                        } else {
                            Modifier
                        },
                    )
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

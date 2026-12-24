package io.github.bonfiglioalessio.openlauncher.util

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * Wallpaper dim (percent) from which Home keeps white text even on a light wallpaper:
 * the black dim layer already darkens it enough for white text to read.
 */
const val DARK_TEXT_MAX_DIM_PERCENT = 30

/** Combines the wallpaper hint with the user's dim setting; unit-testable. */
fun shouldUseDarkHomeText(wallpaperSupportsDarkText: Boolean, wallpaperDimPercent: Int): Boolean =
    wallpaperSupportsDarkText && wallpaperDimPercent < DARK_TEXT_MAX_DIM_PERCENT

/**
 * True when the system wallpaper is light enough for dark text, from the platform's
 * [WallpaperColors.HINT_SUPPORTS_DARK_TEXT] hint (Android 8.1+). Updates live when the
 * wallpaper changes. Always false on Android 8.0, where the hint does not exist.
 */
@Composable
fun rememberWallpaperSupportsDarkText(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) rememberSupportsDarkTextApi27() else false

@RequiresApi(Build.VERSION_CODES.O_MR1)
@Composable
private fun rememberSupportsDarkTextApi27(): Boolean {
    val context = LocalContext.current
    val wallpaperManager = remember(context) { WallpaperManager.getInstance(context) }
    var supportsDarkText by remember(wallpaperManager) {
        mutableStateOf(wallpaperManager.supportsDarkText())
    }
    val syncState = remember(wallpaperManager) { object { var needsSyncOnReattach = false } }
    DisposableEffect(wallpaperManager) {
        val listener = WallpaperManager.OnColorsChangedListener { colors, which ->
            if ((which and WallpaperManager.FLAG_SYSTEM) != 0) {
                supportsDarkText = colors.supportsDarkText()
            }
        }
        wallpaperManager.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
        // Skip the redundant read on initial attach since remember() just queried the system.
        if (syncState.needsSyncOnReattach) {
            supportsDarkText = wallpaperManager.supportsDarkText()
        }
        onDispose {
            syncState.needsSyncOnReattach = true
            wallpaperManager.removeOnColorsChangedListener(listener)
        }
    }
    return supportsDarkText
}

@RequiresApi(Build.VERSION_CODES.O_MR1)
private fun WallpaperManager.supportsDarkText(): Boolean =
    getWallpaperColors(WallpaperManager.FLAG_SYSTEM).supportsDarkText()

/**
 * Android 12+ exposes the platform hint; on 8.1–11 it is hidden, so fall back to the
 * luminance of the wallpaper's primary color.
 */
@RequiresApi(Build.VERSION_CODES.O_MR1)
private fun WallpaperColors?.supportsDarkText(): Boolean {
    if (this == null) return false
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
    } else {
        primaryColor.luminance() > LIGHT_WALLPAPER_MIN_LUMINANCE
    }
}

private const val LIGHT_WALLPAPER_MIN_LUMINANCE = 0.55f

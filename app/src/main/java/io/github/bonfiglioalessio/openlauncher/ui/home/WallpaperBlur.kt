package io.github.bonfiglioalessio.openlauncher.ui.home

import android.os.Build
import android.view.Window
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import io.github.bonfiglioalessio.openlauncher.data.model.WallpaperBlurMode
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperBlurRequests

/**
 * Whether the wallpaper behind the Home window is blurred, for the chosen [blurMode] in [uiMode].
 *
 * With [WallpaperBlurMode.OVERLAYS] the full-screen pages are blurred and Home stays sharp.
 * While the finger is on the letter rail the answer is [wasBlurred]: changing the window there
 * would be a WindowManager call in the middle of a scrub.
 */
internal fun wallpaperBlurWanted(
    blurMode: WallpaperBlurMode,
    uiMode: HomeUiMode,
    wasBlurred: Boolean,
): Boolean = when (blurMode) {
    WallpaperBlurMode.OFF -> false
    WallpaperBlurMode.ALWAYS -> true
    WallpaperBlurMode.OVERLAYS -> when (uiMode) {
        HomeUiMode.Home -> false
        is HomeUiMode.AlphabetScrubbing -> wasBlurred
        is HomeUiMode.AlphabetBrowse,
        HomeUiMode.RecentInstalls,
        HomeUiMode.Search,
        HomeUiMode.Timeline,
        HomeUiMode.NotificationHub,
        HomeUiMode.Widgets,
        is HomeUiMode.FolderPage,
        -> true
    }
}

/**
 * The system drops a blur layer that is fully transparent (seen on Android 17), so the blur comes
 * with a dim too faint to see.
 */
private const val BLUR_DIM_AMOUNT = 0.01f

/**
 * Applies the blur the screens on show ask for (see [WallpaperBlurRequests]). It sits at the root,
 * above the navigation, so the window has one writer.
 */
@Composable
internal fun WallpaperBlurHost(requests: WallpaperBlurRequests) {
    WallpaperBlurEffect(radiusPx = requests.radiusPx)
}

/**
 * Blurs the wallpaper behind the Home window by [radiusPx] (0 for none) on Android 12+.
 *
 * SurfaceFlinger blurs while compositing and reuses the result while the wallpaper stands still,
 * so the app draws nothing extra and scrolling costs nothing. Only the wallpaper is blurred: what
 * the launcher draws stays sharp. The window is written only when [radiusPx] changes, and cleared
 * when this leaves the composition.
 */
@Composable
private fun WallpaperBlurEffect(radiusPx: Int) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window, radiusPx) {
        setWallpaperBlur(window, radiusPx)
        onDispose { }
    }
    DisposableEffect(window) {
        onDispose { setWallpaperBlur(window, 0) }
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private fun setWallpaperBlur(window: Window, radiusPx: Int) {
    val blurFlags = WindowManager.LayoutParams.FLAG_BLUR_BEHIND or WindowManager.LayoutParams.FLAG_DIM_BEHIND
    val wantedFlags = if (radiusPx > 0) blurFlags else 0
    val attrs = window.attributes
    if (attrs.flags and blurFlags == wantedFlags && attrs.blurBehindRadius == radiusPx) return
    attrs.flags = (attrs.flags and blurFlags.inv()) or wantedFlags
    attrs.blurBehindRadius = radiusPx
    if (radiusPx > 0) attrs.dimAmount = BLUR_DIM_AMOUNT
    window.attributes = attrs
}

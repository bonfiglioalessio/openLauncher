package io.github.bonfiglioalessio.openlauncher.ui.theme

import android.os.Build
import android.view.WindowManager
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import io.github.bonfiglioalessio.openlauncher.data.model.WallpaperBlurMode
import io.github.bonfiglioalessio.openlauncher.data.model.wallpaperBlurRadiusDp
import java.util.function.Consumer

/** Whether the system can blur what is behind a window (Android 12+). */
@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
fun supportsWallpaperBlur(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.S

/**
 * The wallpaper blur as it applies right now. [mode] is [WallpaperBlurMode.OFF] when the option
 * is off, on Android 11 and older, and while the system has blur switched off (Battery Saver,
 * reduced effects, a GPU that cannot do it): everything then looks as it does without the option.
 */
@Immutable
data class WallpaperBlurState(
    val mode: WallpaperBlurMode = WallpaperBlurMode.OFF,
    val radiusDp: Int = 0,
) {
    val isOn: Boolean get() = mode != WallpaperBlurMode.OFF
}

val LocalWallpaperBlur = staticCompositionLocalOf { WallpaperBlurState() }

/** The blur to apply for the saved [mode] and [level], given what the system allows. */
internal fun resolveWallpaperBlur(
    mode: WallpaperBlurMode,
    level: Int,
    systemBlurEnabled: Boolean,
): WallpaperBlurState = if (mode == WallpaperBlurMode.OFF || !systemBlurEnabled) {
    WallpaperBlurState()
} else {
    WallpaperBlurState(mode = mode, radiusDp = wallpaperBlurRadiusDp(level))
}

/** [resolveWallpaperBlur] kept up to date; the system is only listened to while the option is on. */
@Composable
fun rememberWallpaperBlurState(mode: WallpaperBlurMode, level: Int): WallpaperBlurState {
    val systemBlurEnabled = if (mode != WallpaperBlurMode.OFF && supportsWallpaperBlur()) {
        rememberCrossWindowBlurEnabled()
    } else {
        false
    }
    return remember(mode, level, systemBlurEnabled) { resolveWallpaperBlur(mode, level, systemBlurEnabled) }
}

@RequiresApi(Build.VERSION_CODES.S)
@Composable
private fun rememberCrossWindowBlurEnabled(): Boolean {
    val context = LocalContext.current
    val windowManager = remember(context) { context.getSystemService(WindowManager::class.java) }
    var enabled by remember(windowManager) { mutableStateOf(windowManager.isCrossWindowBlurEnabled) }
    DisposableEffect(windowManager) {
        val listener = Consumer<Boolean> { enabled = it }
        windowManager.addCrossWindowBlurEnabledListener(listener)
        onDispose { windowManager.removeCrossWindowBlurEnabledListener(listener) }
    }
    return enabled
}

/**
 * Darkest scrim a full-screen page needs over a blurred wallpaper. Blur removes the detail that
 * makes text hard to read, and at this alpha white text keeps 4.5:1 even on a white wallpaper.
 */
const val BLURRED_PAGE_SCRIM_ALPHA = 0.56f

/** Alpha of a full-screen page scrim: [plain], capped when the wallpaper behind it is [blurred]. */
fun pageScrimAlpha(plain: Float, blurred: Boolean): Float =
    if (blurred) minOf(plain, BLURRED_PAGE_SCRIM_ALPHA) else plain

/** Veil of a page of text over a blurred wallpaper that takes white text. */
const val TEXT_PAGE_VEIL_ALPHA = 0.68f

/** Contrast the veil keeps for its dimmest text over a light wallpaper: WCAG 4.5:1 and a margin. */
private const val VEIL_TEXT_CONTRAST = 4.6f
private const val VEIL_ALPHA_STEP = 0.01f

/**
 * Background of a page of text (Settings) shown over the blurred wallpaper instead of a solid
 * fill: [background] made see-through. Over a [lightWallpaper] the veil has to carry the contrast
 * alone, so it is only as see-through as [dimmestText] allows over white.
 */
fun textPageVeil(background: Color, dimmestText: Color, lightWallpaper: Boolean): Color {
    var alpha = TEXT_PAGE_VEIL_ALPHA
    if (lightWallpaper) {
        while (alpha < 1f && contrastRatio(dimmestText, background.copy(alpha = alpha).compositeOver(Color.White)) < VEIL_TEXT_CONTRAST) {
            alpha += VEIL_ALPHA_STEP
        }
    }
    return background.copy(alpha = alpha.coerceAtMost(1f))
}

/** WCAG contrast ratio of two opaque colors. */
internal fun contrastRatio(first: Color, second: Color): Float {
    val a = first.luminance()
    val b = second.luminance()
    return (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
}

/**
 * What each screen on show wants the wallpaper blur to be. The window gets the largest radius, so
 * a screen handing over to another (Home to Settings) never clears a blur the other still wants,
 * and the window keeps a single writer.
 */
@Stable
class WallpaperBlurRequests {
    private val radii = mutableStateMapOf<Any, Int>()

    /** Radius to apply now, in pixels; 0 for no blur. */
    val radiusPx: Int get() = radii.values.maxOrNull() ?: 0

    fun set(owner: Any, radiusPx: Int) {
        radii[owner] = radiusPx
    }

    fun clear(owner: Any) {
        radii.remove(owner)
    }
}

val LocalWallpaperBlurRequests = staticCompositionLocalOf<WallpaperBlurRequests?> { null }

/** Asks for the wallpaper behind the launcher to be blurred by [radiusPx] while this is composed. */
@Composable
fun WallpaperBlurRequest(radiusPx: Int) {
    val requests = LocalWallpaperBlurRequests.current ?: return
    val owner = remember { Any() }
    DisposableEffect(requests, owner, radiusPx) {
        requests.set(owner, radiusPx)
        onDispose { }
    }
    DisposableEffect(requests, owner) {
        onDispose { requests.clear(owner) }
    }
}

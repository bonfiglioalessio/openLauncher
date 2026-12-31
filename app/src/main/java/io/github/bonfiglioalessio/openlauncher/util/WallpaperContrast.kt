package io.github.bonfiglioalessio.openlauncher.util

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.bonfiglioalessio.openlauncher.data.model.clampWallpaperDimPercent
import io.github.bonfiglioalessio.openlauncher.data.model.clampWallpaperNightDimPercent
import io.github.bonfiglioalessio.openlauncher.data.model.isMinuteInNightWindow
import io.github.bonfiglioalessio.openlauncher.data.model.localMinutesOfDay

/**
 * Wallpaper dim (percent) from which Home keeps white text even on a light wallpaper:
 * the black dim layer already darkens it enough for white text to read.
 */
const val DARK_TEXT_MAX_DIM_PERCENT = 30

/** Combines the wallpaper hint with the user's dim setting; unit-testable. */
fun shouldUseDarkHomeText(wallpaperSupportsDarkText: Boolean, wallpaperDimPercent: Int): Boolean =
    wallpaperSupportsDarkText && wallpaperDimPercent < DARK_TEXT_MAX_DIM_PERCENT

/**
 * Tracks whether the current local time falls inside the night-dim window using system
 * time broadcasts only while the lifecycle is started (zero polling, zero permissions).
 * Holding only a Boolean prevents minute-by-minute root recompositions.
 */
@Composable
fun rememberEffectiveWallpaperDimPercent(
    baseDimPercent: Int,
    nightDimEnabled: Boolean,
    nightDimPercent: Int,
    startMinutes: Int,
    endMinutes: Int,
): Int {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isNight by remember(nightDimEnabled, startMinutes, endMinutes) {
        mutableStateOf(
            nightDimEnabled && isMinuteInNightWindow(
                nowMinutes = localMinutesOfDay(System.currentTimeMillis()),
                startMinutes = startMinutes,
                endMinutes = endMinutes,
            ),
        )
    }

    // Keyed on the window too: isNight is a new state when it changes, and the receiver must update that one.
    DisposableEffect(nightDimEnabled, startMinutes, endMinutes, context, lifecycleOwner) {
        if (!nightDimEnabled) {
            return@DisposableEffect onDispose {}
        }
        fun refresh() {
            isNight = isMinuteInNightWindow(
                nowMinutes = localMinutesOfDay(System.currentTimeMillis()),
                startMinutes = startMinutes,
                endMinutes = endMinutes,
            )
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                refresh()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        var registered = false
        fun start() {
            if (!registered) {
                ContextCompat.registerReceiver(
                    context,
                    receiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED,
                )
                registered = true
            }
            refresh()
        }
        fun stop() {
            if (registered) {
                runCatching { context.unregisterReceiver(receiver) }
                registered = false
            }
        }

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            start()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> start()
                Lifecycle.Event.ON_RESUME -> refresh()
                Lifecycle.Event.ON_STOP -> stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            stop()
        }
    }

    val base = clampWallpaperDimPercent(baseDimPercent)
    return if (nightDimEnabled && isNight) {
        maxOf(base, clampWallpaperNightDimPercent(nightDimPercent))
    } else {
        base
    }
}

/** What the launcher takes from the colors the system reports for the wallpaper. */
@Immutable
data class WallpaperLook(
    /**
     * True when the wallpaper is light enough for dark text, from the platform's
     * [WallpaperColors.HINT_SUPPORTS_DARK_TEXT] hint.
     */
    val supportsDarkText: Boolean = false,
    /** The wallpaper's dominant color; [Color.Unspecified] when the system reports none. */
    val primaryColor: Color = Color.Unspecified,
)

/**
 * The system wallpaper's [WallpaperLook] (Android 8.1+), updated live when the wallpaper
 * changes. On Android 8.0, where the system reports no colors, it is the default: no dark text,
 * no color.
 */
@Composable
fun rememberWallpaperLook(): WallpaperLook =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) rememberWallpaperLookApi27() else WallpaperLook()

@RequiresApi(Build.VERSION_CODES.O_MR1)
@Composable
private fun rememberWallpaperLookApi27(): WallpaperLook {
    val context = LocalContext.current
    val wallpaperManager = remember(context) { WallpaperManager.getInstance(context) }
    var look by remember(wallpaperManager) { mutableStateOf(wallpaperManager.look()) }
    val syncState = remember(wallpaperManager) { object { var needsSyncOnReattach = false } }
    DisposableEffect(wallpaperManager) {
        val listener = WallpaperManager.OnColorsChangedListener { colors, which ->
            if ((which and WallpaperManager.FLAG_SYSTEM) != 0) {
                look = colors.look()
            }
        }
        wallpaperManager.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
        // Skip the redundant read on initial attach since remember() just queried the system.
        if (syncState.needsSyncOnReattach) {
            look = wallpaperManager.look()
        }
        onDispose {
            syncState.needsSyncOnReattach = true
            wallpaperManager.removeOnColorsChangedListener(listener)
        }
    }
    return look
}

@RequiresApi(Build.VERSION_CODES.O_MR1)
private fun WallpaperManager.look(): WallpaperLook = getWallpaperColors(WallpaperManager.FLAG_SYSTEM).look()

@RequiresApi(Build.VERSION_CODES.O_MR1)
private fun WallpaperColors?.look(): WallpaperLook = WallpaperLook(
    supportsDarkText = supportsDarkText(),
    primaryColor = this?.primaryColor?.let { Color(it.toArgb()) } ?: Color.Unspecified,
)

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

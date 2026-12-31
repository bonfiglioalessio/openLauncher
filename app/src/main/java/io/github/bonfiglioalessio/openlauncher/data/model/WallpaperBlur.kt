package io.github.bonfiglioalessio.openlauncher.data.model

/** Where the system blurs the wallpaper behind the launcher (Android 12+). */
enum class WallpaperBlurMode(val id: String) {
    OFF("off"),

    /** Behind the full-screen pages: app list, Search, Timeline, Hub, Widgets, recent installs, full-page folders. */
    OVERLAYS("overlays"),

    /** Behind Home too. */
    ALWAYS("always");

    companion object {
        fun fromId(id: String?): WallpaperBlurMode =
            entries.firstOrNull { it.id == id?.trim() } ?: OFF
    }
}

const val MIN_WALLPAPER_BLUR_LEVEL = 1
const val MAX_WALLPAPER_BLUR_LEVEL = 3
const val DEFAULT_WALLPAPER_BLUR_LEVEL = 2

fun clampWallpaperBlurLevel(level: Int): Int =
    level.coerceIn(MIN_WALLPAPER_BLUR_LEVEL, MAX_WALLPAPER_BLUR_LEVEL)

/** Blur radius of an intensity [level], in dp. The radius does not change what the blur costs. */
fun wallpaperBlurRadiusDp(level: Int): Int = when (clampWallpaperBlurLevel(level)) {
    1 -> 20
    2 -> 48
    else -> 80
}

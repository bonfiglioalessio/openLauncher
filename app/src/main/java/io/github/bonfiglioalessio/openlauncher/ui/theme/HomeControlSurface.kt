package io.github.bonfiglioalessio.openlauncher.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** What a control drawn over the wallpaper is showing, for its rim in the glass style. */
enum class HomeControlState {
    /** Nothing to report. */
    Idle,

    /** Something new: unread notifications, an event or a task due now. */
    Lit,

    /** Switched on (torch): an opaque fill, which the glass style leaves alone. */
    Active,
}

/** Lightest scrim of the Search page, which the Search field is drawn on. */
internal const val SEARCH_SCRIM_ALPHA = 0.28f

/** Alpha of glass cards and buttons over a wallpaper that takes white text. */
private const val GLASS_ALPHA = 0.46f
private const val GLASS_SEARCH_FIELD_ALPHA = 0.40f

/** How much more opaque than a plain control one with something new stays. */
private const val GLASS_UNREAD_EXTRA_ALPHA = 0.16f

/** Contrast glass fills keep for white text over a light wallpaper: WCAG 4.5:1 and a margin. */
private const val GLASS_TEXT_CONTRAST = 4.6f
private const val GLASS_MIN_SAFE_ALPHA = 0.5f
private const val GLASS_ALPHA_STEP = 0.01f

/** Sheen where a line of text sits, around the middle of a control: see [GlassSheen]. */
private const val GLASS_SHEEN_AT_TEXT = 0.02f

/** Sheen at the top edge, where the first line of a tall card sits (a Hub or Timeline card). */
internal const val GLASS_SHEEN_AT_TOP = 0.10f

/**
 * The same fills, more see-through, for the glass style.
 *
 * Over a wallpaper that takes white text the fills go down to [GLASS_ALPHA]: they are darker than
 * any backdrop on which white text is hard to read, so text on a control is never less readable
 * than the Home labels beside it, which sit on the bare wallpaper.
 *
 * Over a [lightWallpaper] (Home labels turn dark, the controls keep white content) the fill has
 * to carry the contrast alone: each one is as see-through as it can be while white text on it
 * stays readable over white. Dynamic color tints the fills lighter, so that alpha is worked out
 * per color; the Search field sits on the Search scrim and can go lower.
 */
internal fun HomeControlColors.asGlass(lightWallpaper: Boolean): HomeControlColors {
    val wallpaper = Color.White
    val searchBackdrop = Color.Black.copy(alpha = SEARCH_SCRIM_ALPHA).compositeOver(wallpaper)
    val cardAlpha = if (lightWallpaper) card.safeGlassAlpha(wallpaper) else GLASS_ALPHA
    val buttonAlpha = if (lightWallpaper) button.safeGlassAlpha(wallpaper) else GLASS_ALPHA
    val searchFieldAlpha =
        if (lightWallpaper) searchField.safeGlassAlpha(searchBackdrop) else GLASS_SEARCH_FIELD_ALPHA
    val searchButtonAlpha = if (lightWallpaper) searchButton.safeGlassAlpha(wallpaper) else GLASS_ALPHA
    val unreadAlpha = maxOf(
        if (lightWallpaper) unread.safeGlassAlpha(wallpaper) else 0f,
        maxOf(cardAlpha, buttonAlpha) + GLASS_UNREAD_EXTRA_ALPHA,
    )
    return copy(
        card = card.atMostAlpha(cardAlpha),
        button = button.atMostAlpha(buttonAlpha),
        searchField = searchField.atMostAlpha(searchFieldAlpha),
        searchButton = searchButton.atMostAlpha(searchButtonAlpha),
        unread = unread.atMostAlpha(unreadAlpha),
        glass = true,
    )
}

private fun Color.atMostAlpha(maxAlpha: Float): Color = if (alpha > maxAlpha) copy(alpha = maxAlpha) else this

/** The most see-through alpha of this fill, up to its own, that keeps white text readable over [backdrop]. */
private fun Color.safeGlassAlpha(backdrop: Color): Float {
    var safeAlpha = GLASS_MIN_SAFE_ALPHA
    while (safeAlpha < alpha && whiteTextContrastOn(copy(alpha = safeAlpha), backdrop) < GLASS_TEXT_CONTRAST) {
        safeAlpha += GLASS_ALPHA_STEP
    }
    return safeAlpha
}

/** WCAG contrast of white text on [fill], under the [sheen] of its line, over [backdrop]. */
internal fun whiteTextContrastOn(fill: Color, backdrop: Color, sheen: Float = GLASS_SHEEN_AT_TEXT): Float {
    val surface = Color.White.copy(alpha = sheen).compositeOver(fill.compositeOver(backdrop))
    return 1.05f / (surface.luminance() + 0.05f)
}

/** Light falling on the top half of the glass. */
private val GlassSheen = Brush.verticalGradient(
    0f to Color.White.copy(alpha = GLASS_SHEEN_AT_TOP),
    0.5f to Color.White.copy(alpha = GLASS_SHEEN_AT_TEXT),
    1f to Color.Transparent,
)

/** Rim lit from the top left, with a fainter glint at the bottom right. */
private val GlassRim = Brush.linearGradient(
    0f to Color.White.copy(alpha = 0.50f),
    0.4f to Color.White.copy(alpha = 0.10f),
    0.75f to Color.White.copy(alpha = 0.06f),
    1f to Color.White.copy(alpha = 0.26f),
)

/** [GlassRim] of a control with something new to show. */
private val GlassRimLit = Brush.linearGradient(
    0f to Color.White.copy(alpha = 0.90f),
    0.5f to Color.White.copy(alpha = 0.45f),
    1f to Color.White.copy(alpha = 0.70f),
)

/**
 * Fill of a control standing on a page with a dark scrim of its own (the Hub, Timeline, Widgets):
 * the light [tint] it has there in the plain style, and in the glass style the card fill of the
 * controls over the wallpaper, which keeps white text readable under the sheen.
 */
@Composable
@ReadOnlyComposable
internal fun pageControlFill(tint: Color): Color {
    val controls = LocalHomeControlColors.current
    return if (controls.glass) controls.card else tint
}

/**
 * Fill and rim of a control drawn over the wallpaper, clipped to [shape].
 *
 * Plain style: [fill] and a [rim] line. Glass style ([HomeControlColors.glass]): the fill gets a
 * sheen and the rim is lit from the top left, brighter for [HomeControlState.Lit]; an
 * [HomeControlState.Active] control keeps its opaque look. Both styles draw straight into the
 * control's own bounds, with no offscreen layer.
 */
@Composable
@ReadOnlyComposable
fun Modifier.homeControlSurface(
    fill: Color,
    rim: Color,
    shape: Shape,
    state: HomeControlState = HomeControlState.Idle,
    rimWidth: Dp = 1.dp,
): Modifier {
    val filled = clip(shape).background(fill)
    return if (!LocalHomeControlColors.current.glass || state == HomeControlState.Active) {
        filled.border(rimWidth, rim, shape)
    } else {
        filled
            .background(GlassSheen)
            .border(rimWidth, if (state == HomeControlState.Lit) GlassRimLit else GlassRim, shape)
    }
}

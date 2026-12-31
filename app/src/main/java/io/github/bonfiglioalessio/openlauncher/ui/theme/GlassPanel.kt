package io.github.bonfiglioalessio.openlauncher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.isUnspecified
import androidx.compose.ui.unit.dp
import kotlin.math.hypot

/** Scrim every sheet and popup puts over what is behind it. */
internal const val SHEET_SCRIM_ALPHA = 0.50f

/**
 * Scrim of a glass sheet or popup drawn inside the launcher's window: Material's own 32%. Its fill
 * is opaque, so no text depends on the scrim, and Home stays alive around the panel instead of
 * going dark with it. A frosted sheet keeps [SHEET_SCRIM_ALPHA]: its text is read over the scrim.
 */
internal const val GLASS_IN_WINDOW_SCRIM_ALPHA = 0.32f

/** The faintest text on a sheet is [SheetColors.ink] at this alpha (captions, hints). */
internal const val SHEET_DIMMEST_INK_ALPHA = 0.52f

/** Alpha of a frosted sheet's fill over a backdrop that takes white text. */
private const val FROSTED_SHEET_ALPHA = 0.58f

/** Contrast the faintest sheet text keeps over a light backdrop: WCAG 4.5:1 and a margin. */
private const val FROSTED_TEXT_CONTRAST = 4.6f
private const val FROSTED_ALPHA_STEP = 0.01f

/**
 * A glass panel with an opaque fill takes the wallpaper's color in place of showing it: this much
 * of the color over the fill, brought to one lightness and with its chroma held back, so a vivid
 * wallpaper gives a tinted dark panel and never a colored one. Text loses about 0.2 of contrast
 * whatever the color.
 */
private const val PANEL_TINT_ALPHA = 0.16f
private const val PANEL_TINT_LIGHTNESS = 0.42f
private const val PANEL_TINT_MAX_CHROMA = 0.06f

/** The system wallpaper's dominant color; [Color.Unspecified] when the system reports none. */
val LocalWallpaperColor = staticCompositionLocalOf { Color.Unspecified }

private val PanelSheenHeight = 64.dp
private val PanelRimFade = 160.dp
private val PanelRimWidth = 1.dp

/**
 * Whether sheets and popups are drawn in the glass style: glass controls on and a dark sheet.
 * A light sheet stays plain: its fill is opaque on purpose and a white edge would not show on it.
 */
@Composable
@ReadOnlyComposable
internal fun glassPanels(): Boolean = LocalHomeControlColors.current.glass && !LocalSheetColors.current.isLight

/**
 * Fill of a glass sheet that blurs everything behind its own window: the container made
 * see-through, so the blurred backdrop shows. Only for a sheet with a window of its own while the
 * wallpaper blur is on. A sheet or popup drawn inside the launcher's window keeps its fill: what
 * the launcher draws behind it is not blurred and its text would show through.
 *
 * Over a [lightBackdrop] (a light wallpaper under Home) the fill is only as see-through as the
 * faintest sheet text allows over white behind the scrim; with a container that leaves no room
 * (Dynamic color) it stays as it is.
 */
internal fun SheetColors.frostedContainer(lightBackdrop: Boolean): Color {
    var alpha = FROSTED_SHEET_ALPHA
    if (lightBackdrop) {
        val backdrop = brightestSheetBackdrop()
        while (alpha < container.alpha &&
            dimmestInkContrast(container.copy(alpha = alpha), backdrop) < FROSTED_TEXT_CONTRAST
        ) {
            alpha += FROSTED_ALPHA_STEP
        }
    }
    return if (container.alpha > alpha) container.copy(alpha = alpha) else container
}

/**
 * Fill of a glass sheet or popup that cannot show what is behind it (inside the launcher's window,
 * or with the wallpaper blur off): the container with a tint of the [wallpaper]'s dominant color,
 * so the panel belongs to the wallpaper as the see-through controls do. Opaque as the container
 * is; unchanged when the wallpaper has no color to give.
 */
internal fun SheetColors.tintedContainer(wallpaper: Color): Color {
    if (wallpaper.isUnspecified) return container
    val lab = wallpaper.convert(ColorSpaces.Oklab)
    val chroma = hypot(lab.green, lab.blue)
    val keep = if (chroma > PANEL_TINT_MAX_CHROMA) PANEL_TINT_MAX_CHROMA / chroma else 1f
    val tint = Color(
        red = PANEL_TINT_LIGHTNESS,
        green = lab.green * keep,
        blue = lab.blue * keep,
        colorSpace = ColorSpaces.Oklab,
    ).convert(ColorSpaces.Srgb)
    return tint.copy(alpha = PANEL_TINT_ALPHA).compositeOver(container.copy(alpha = 1f)).copy(alpha = container.alpha)
}

/** The brightest a sheet's backdrop gets: white behind the scrim. */
internal fun brightestSheetBackdrop(): Color = Color.Black.copy(alpha = SHEET_SCRIM_ALPHA).compositeOver(Color.White)

/** Contrast of the faintest sheet text on [fill] over [backdrop]. */
internal fun SheetColors.dimmestInkContrast(fill: Color, backdrop: Color): Float =
    inkContrast(SHEET_DIMMEST_INK_ALPHA, fill, backdrop)

/** Contrast of sheet text drawn with [ink] at [inkAlpha] on [fill] over [backdrop]. */
internal fun SheetColors.inkContrast(inkAlpha: Float, fill: Color, backdrop: Color): Float {
    val surface = fill.compositeOver(backdrop)
    return contrastRatio(ink.copy(alpha = inkAlpha).compositeOver(surface), surface)
}

/**
 * Sheen and lit edge of a sheet or popup in the glass style, over its fill: two gradients inside
 * the panel, no layer. Put it after the clip and the fill. The sheen fades out above where a
 * sheet's text starts.
 *
 * [openBottom] leaves out the edge along the bottom, for a sheet that ends at the bottom of the
 * screen. [topInset] is how far above this element the panel starts, in pixels, when something
 * else draws its top (the drag handle of a Material sheet).
 */
internal fun Modifier.glassPanelEdge(
    shape: Shape,
    openBottom: Boolean = false,
    topInset: () -> Float = { 0f },
): Modifier = drawWithCache {
    val stroke = PanelRimWidth.toPx()
    val sheenHeight = PanelSheenHeight.toPx()
    val sheen = Brush.verticalGradient(
        0f to Color.White.copy(alpha = 0.06f),
        1f to Color.Transparent,
        startY = 0f,
        endY = sheenHeight,
    )
    // Lit from the top left, like the controls; lower down it is the plain outline of a popup.
    val rim = Brush.linearGradient(
        0f to Color.White.copy(alpha = 0.46f),
        0.35f to Color.White.copy(alpha = 0.16f),
        1f to Color.White.copy(alpha = 0.10f),
        start = Offset.Zero,
        end = Offset(size.width, PanelRimFade.toPx()),
    )
    onDrawWithContent {
        val inset = topInset()
        val panelHeight = size.height + inset
        translate(top = -inset) {
            drawRect(brush = sheen, size = Size(size.width, minOf(sheenHeight, panelHeight)))
        }
        drawContent()
        // Half a stroke in, so the whole line is inside the panel's clip; an open bottom is
        // pushed past it.
        val outline = shape.createOutline(
            Size(size.width - stroke, panelHeight - stroke + if (openBottom) stroke * 2 else 0f),
            layoutDirection,
            this,
        )
        translate(left = stroke / 2, top = stroke / 2 - inset) {
            drawOutline(outline, brush = rim, style = Stroke(width = stroke))
        }
    }
}

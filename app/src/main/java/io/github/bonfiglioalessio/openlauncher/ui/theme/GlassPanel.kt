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

/** Scrim a plain sheet or popup puts over what is behind it. */
internal const val SHEET_SCRIM_ALPHA = 0.50f

/**
 * Scrim of a glass sheet or popup: Material's own 32%. What is behind the panel stays alive around
 * it instead of going dark with it, and no text depends on the scrim: the panel is opaque.
 */
internal const val GLASS_PANEL_SCRIM_ALPHA = 0.32f

/**
 * Scrim of a full-screen page that is glass itself (a page of rows): [plain] unless the glass
 * style is on. Such a page has no panel, its text sits on the scrim and only the wallpaper is
 * behind it, so the scrim is the glass: it dims the wallpaper as a glass panel dims Home, and its
 * text stays easier to read than the Home labels, which sit on the bare wallpaper. Over a
 * [lightWallpaper] white text needs the plain scrim.
 */
internal fun glassPageScrimAlpha(plain: Float, glass: Boolean, lightWallpaper: Boolean): Float =
    if (glass && !lightWallpaper) minOf(plain, GLASS_PANEL_SCRIM_ALPHA) else plain

/**
 * Scrim of a page of rows over the wallpaper (a full-page folder, Recently installed) for the
 * style, the blur and the wallpaper on show: [plain] through [pageScrimAlpha] and
 * [glassPageScrimAlpha].
 */
@Composable
@ReadOnlyComposable
internal fun rowsPageScrim(plain: Float): Color = Color.Black.copy(
    alpha = glassPageScrimAlpha(
        plain = pageScrimAlpha(plain, LocalWallpaperBlur.current.isOn),
        glass = LocalHomeControlColors.current.glass,
        lightWallpaper = LocalHomeDarkText.current,
    ),
)

/**
 * A glass panel takes the wallpaper's color in place of showing it: this much of the color over
 * the fill, brought to one lightness and with its chroma held back, so a vivid wallpaper gives a
 * tinted dark panel and never a colored one. Text loses about 0.2 of contrast whatever the color.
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
 * Fill of a glass sheet or popup: the container with a tint of the [wallpaper]'s dominant color,
 * so the panel belongs to the wallpaper as the see-through controls do. Opaque as the container
 * is, because nothing behind a panel is blurred and its text would show through: the system blurs
 * only the wallpaper behind the launcher's window, and Home blurred behind a panel with a window
 * of its own was tried and did not look right. Unchanged when the wallpaper has no color to give.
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

package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.ui.home.LARGE_SCREEN_SW_DP
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColorDim
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperTextShadow

private val ActionShape = RoundedCornerShape(10.dp)

@Composable
private fun isWideOverlayWindow(): Boolean {
    val density = LocalDensity.current
    val containerWidthPx = LocalWindowInfo.current.containerSize.width
    val widthDp = if (containerWidthPx > 0) {
        with(density) { containerWidthPx.toDp() }
    } else {
        LocalConfiguration.current.screenWidthDp.dp
    }
    return widthDp >= LARGE_SCREEN_SW_DP.dp
}

/** Side padding for [OverlayHeader]: full-width bar aligned with the screen edges on wide displays. */
@Composable
fun rememberOverlayHeaderHorizontalPadding(): Dp =
    if (isWideOverlayWindow()) 24.dp else 20.dp

/**
 * Shared header of the full-screen overlays (Notification Hub, Timeline, Widgets, Recently
 * installed): back arrow and [actions] on the first row with title and optional `· count` below
 * on narrow screens, or a single full-width bar on wide screens.
 * The gap under the title is left to the caller. A null or zero [count] is not shown.
 */
@Composable
fun OverlayHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val isWide = isWideOverlayWindow()
    if (isWide) {
        Column(modifier = modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(ActionShape)
                        .clickable(role = Role.Button, onClick = onBack),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.action_back),
                        tint = HomeTextColor,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall.copy(shadow = WallpaperTextShadow),
                        color = HomeTextColor,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (count != null && count > 0) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "· $count",
                            style = MaterialTheme.typography.titleMedium.copy(shadow = WallpaperTextShadow),
                            color = HomeTextColorDim.copy(alpha = 0.55f),
                            maxLines = 1,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
        }
    } else {
        Column(modifier = modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(ActionShape)
                        .clickable(role = Role.Button, onClick = onBack),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.action_back),
                        tint = HomeTextColor,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(shadow = WallpaperTextShadow),
                    color = HomeTextColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (count != null && count > 0) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "· $count",
                        style = MaterialTheme.typography.titleMedium.copy(shadow = WallpaperTextShadow),
                        color = HomeTextColorDim.copy(alpha = 0.55f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Text action for [OverlayHeader], such as "Clear all" or "Edit". */
@Composable
fun OverlayHeaderTextAction(
    text: String,
    onClick: () -> Unit,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(shadow = WallpaperTextShadow),
        color = HomeTextColor.copy(alpha = 0.85f),
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(ActionShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

/** Icon action for [OverlayHeader], such as "+". */
@Composable
fun OverlayHeaderIconAction(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(ActionShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = HomeTextColor,
            modifier = Modifier.size(22.dp),
        )
    }
}

private val EdgeFadeHeight = 56.dp

/** Fades content scrolled under an [OverlayHeader] instead of cutting it off. Put it before `verticalScroll`. */
fun Modifier.overlayTopFade(state: ScrollState): Modifier = edgeFade(atBottom = false) { state.value }

/** [overlayTopFade] for a lazy list using [state]. */
fun Modifier.overlayTopFade(state: LazyListState): Modifier = edgeFade(atBottom = false) {
    if (state.firstVisibleItemIndex > 0) Int.MAX_VALUE else state.firstVisibleItemScrollOffset
}

/** Mirrors [overlayTopFade] at the bottom edge while the list has more content below. */
fun Modifier.overlayBottomFade(state: LazyListState): Modifier = edgeFade(atBottom = true) {
    val info = state.layoutInfo
    val last = info.visibleItemsInfo.lastOrNull()
    when {
        last == null || !state.canScrollForward -> 0
        last.index < info.totalItemsCount - 1 -> Int.MAX_VALUE
        else -> last.offset + last.size - info.viewportEndOffset
    }
}

/**
 * The offscreen layer covers only the fade strip, never the whole list, and [hiddenPx], the content
 * scrolled past the edge, is read in the draw phase only, so scrolling causes no recomposition.
 */
private fun Modifier.edgeFade(atBottom: Boolean, hiddenPx: () -> Int): Modifier = drawWithCache {
    val fadePx = EdgeFadeHeight.roundToPx().toFloat()
    // Eased stops: stays dark longer near the edge and has no visible end on the content side.
    val brush = Brush.verticalGradient(
        0f to Color.Transparent,
        0.35f to Color.Black.copy(alpha = 0.15f),
        0.7f to Color.Black.copy(alpha = 0.65f),
        1f to Color.Black,
        startY = 0f,
        endY = fadePx,
    )
    val layerPaint = Paint()
    onDrawWithContent {
        // Grows with the first pixels of scroll, so nothing is faded while at the edge.
        val strip = hiddenPx().toFloat().coerceAtMost(fadePx)
        if (strip <= 0f) {
            drawContent()
            return@onDrawWithContent
        }
        val stripTop = if (atBottom) size.height - strip else 0f
        val stripBottom = stripTop + strip
        clipRect(
            top = if (atBottom) 0f else stripBottom,
            bottom = if (atBottom) stripTop else size.height,
        ) { this@onDrawWithContent.drawContent() }
        val canvas = drawContext.canvas
        canvas.saveLayer(Rect(0f, stripTop, size.width, stripBottom), layerPaint)
        clipRect(top = stripTop, bottom = stripBottom) { this@onDrawWithContent.drawContent() }
        // The mask is drawn unclipped and past the edge: on a layer moved by a fraction of a pixel,
        // an exact fit leaves the outermost row of the content unfaded.
        val mask: DrawScope.() -> Unit = {
            drawRect(
                brush = brush,
                topLeft = Offset(0f, -fadePx),
                size = Size(size.width, fadePx * 2),
                blendMode = BlendMode.DstIn,
            )
        }
        if (atBottom) {
            // Squeezed into a short strip, so the last row never ends in a hard cut.
            translate(top = size.height) { scale(1f, -strip / fadePx, pivot = Offset.Zero, block = mask) }
        } else {
            translate(top = strip - fadePx, block = mask)
        }
        canvas.restore()
    }
}

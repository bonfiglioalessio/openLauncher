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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColorDim
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperTextShadow

/** Side padding of every full-screen overlay, so the back arrow and title never shift between them. */
val OverlayHorizontalPadding = 20.dp

private val ActionShape = RoundedCornerShape(10.dp)

/**
 * Shared header of the full-screen overlays (Notification Hub, Timeline, Widgets, Recently
 * installed): back arrow and [actions] on the first row, title and optional `· count` below.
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

private val TopFadeHeight = 56.dp

/** Fades content scrolled under an [OverlayHeader] instead of cutting it off. Put it before `verticalScroll`. */
fun Modifier.overlayTopFade(state: ScrollState): Modifier = overlayTopFade { state.value }

/** [overlayTopFade] for a lazy list using [state]. */
fun Modifier.overlayTopFade(state: LazyListState): Modifier = overlayTopFade {
    if (state.firstVisibleItemIndex > 0) Int.MAX_VALUE else state.firstVisibleItemScrollOffset
}

/**
 * The offscreen layer covers only the fade strip, never the whole list, and [scrollOffset] is read
 * in the draw phase only, so scrolling causes no recomposition.
 */
private fun Modifier.overlayTopFade(scrollOffset: () -> Int): Modifier = drawWithCache {
    val fadePx = TopFadeHeight.roundToPx().toFloat()
    // Eased stops: stays dark longer near the title and has no visible edge at the bottom.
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
        // Grows with the first pixels of scroll, so nothing is faded while at the top.
        val strip = scrollOffset().toFloat().coerceAtMost(fadePx)
        if (strip <= 0f) {
            drawContent()
            return@onDrawWithContent
        }
        clipRect(top = strip) { this@onDrawWithContent.drawContent() }
        val canvas = drawContext.canvas
        canvas.saveLayer(Rect(0f, 0f, size.width, strip), layerPaint)
        clipRect(bottom = strip) {
            this@onDrawWithContent.drawContent()
            translate(top = strip - fadePx) {
                drawRect(brush, size = Size(size.width, fadePx), blendMode = BlendMode.DstIn)
            }
        }
        canvas.restore()
    }
}

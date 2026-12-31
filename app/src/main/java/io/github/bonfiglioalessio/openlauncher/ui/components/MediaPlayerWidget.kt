package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.media.MediaPlaybackState
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColorDim
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeControlColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperTextShadow
import io.github.bonfiglioalessio.openlauncher.ui.theme.homeControlSurface
import kotlinx.coroutines.launch
import kotlin.math.abs

internal fun mediaDismissKey(state: MediaPlaybackState): String =
    "${state.packageName}|${state.title}|${state.artist}"

/**
 * Next value of the Home media card's dismissed key. A swipe keeps the card hidden for that track
 * while it stays paused; it comes back when playback resumes, the track or app changes, or the
 * session ends.
 */
internal fun nextDismissedMediaKey(
    dismissedKey: String?,
    previous: MediaPlaybackState?,
    current: MediaPlaybackState?,
): String? {
    if (dismissedKey == null || current == null) return null
    if (mediaDismissKey(current) != dismissedKey) return null
    if (current.isPlaying && previous?.isPlaying == false) return null
    return dismissedKey
}

internal fun shouldDismissMediaCard(
    offsetPx: Float,
    velocityPx: Float,
    widthPx: Int,
): Boolean {
    if (widthPx <= 0) return false
    val distanceThreshold = widthPx * 0.35f
    if (abs(offsetPx) >= distanceThreshold) return true
    return abs(velocityPx) >= 1_200f &&
        abs(offsetPx) > 16f &&
        ((velocityPx > 0f && offsetPx > 0f) || (velocityPx < 0f && offsetPx < 0f))
}

/** Card colors: Home defaults, overridden by StandBy for its low-light red Night mode. */
@Immutable
internal data class MediaPlayerColors(
    val content: Color,
    val contentDim: Color,
    val card: Color,
    val border: Color,
    val buttonFill: Color,
    val artworkFilter: ColorFilter? = null,
)

@Composable
@ReadOnlyComposable
internal fun homeMediaPlayerColors(): MediaPlayerColors = MediaPlayerColors(
    content = HomeTextColor,
    contentDim = HomeTextColorDim,
    card = LocalHomeControlColors.current.card,
    border = Color.White.copy(alpha = 0.14f),
    buttonFill = Color.White.copy(alpha = 0.12f),
)

/** With a null [onOpenApp] the card swallows taps, so near misses on the controls do nothing. */
@Composable
internal fun MediaPlayerWidget(
    state: MediaPlaybackState,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onOpenApp: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    colors: MediaPlayerColors = homeMediaPlayerColors(),
) {
    val cardShape = RoundedCornerShape(22.dp)
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val offsetX = remember { Animatable(0f) }
    var widthPx by remember { mutableIntStateOf(0) }
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val dismissKey = mediaDismissKey(state)
    LaunchedEffect(dismissKey) {
        offsetX.snapTo(0f)
    }
    val dragState = rememberDraggableState { delta ->
        scope.launch {
            offsetX.snapTo(offsetX.value + delta)
        }
    }
    val dismissLabel = stringResource(R.string.media_dismiss)
    Row(
        // Whole card opens the app; horizontal swipe pauses and hides it until playback resumes, transport controls keep their own taps.
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { widthPx = it.width }
            .graphicsLayer {
                val tx = offsetX.value
                translationX = tx
                alpha = if (widthPx > 0) {
                    (1f - (abs(tx) / (widthPx * 0.85f))).coerceIn(0f, 1f)
                } else {
                    1f
                }
            }
            .then(
                if (onDismiss != null) {
                    Modifier.draggable(
                        state = dragState,
                        orientation = Orientation.Horizontal,
                        onDragStopped = { velocity ->
                            val currentOffset = offsetX.value
                            if (shouldDismissMediaCard(currentOffset, velocity, widthPx)) {
                                val target = (if (currentOffset >= 0f) 1f else -1f) *
                                    widthPx.coerceAtLeast(1) * 1.15f
                                scope.launch {
                                    offsetX.animateTo(target, tween(150))
                                    currentOnDismiss?.invoke()
                                }
                            } else {
                                scope.launch {
                                    offsetX.animateTo(0f, tween(180))
                                }
                            }
                        },
                    )
                } else {
                    Modifier
                }
            )
            .semantics {
                if (onDismiss != null) {
                    customActions = listOf(
                        CustomAccessibilityAction(dismissLabel) {
                            currentOnDismiss?.invoke()
                            true
                        }
                    )
                }
            }
            .homeControlSurface(fill = colors.card, rim = colors.border, shape = cardShape)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = if (onOpenApp != null || onLongClick != null) {
                    ripple(bounded = true, color = colors.content.copy(alpha = 0.18f))
                } else {
                    null
                },
                onClickLabel = if (onOpenApp != null) stringResource(R.string.media_open_app) else null,
                onClick = { onOpenApp?.invoke() },
                onLongClickLabel = if (onLongClick != null) {
                    stringResource(R.string.settings_media_widget_style)
                } else {
                    null
                },
                onLongClick = onLongClick?.let { callback ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        callback()
                    }
                },
            )
            .padding(all = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val artShape = RoundedCornerShape(12.dp)
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(artShape)
                .background(Color(0xCC1C1C20))
                .border(0.75.dp, colors.border, artShape),
            contentAlignment = Alignment.Center,
        ) {
            if (state.artwork != null) {
                Image(
                    bitmap = state.artwork,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = colors.artworkFilter,
                    modifier = Modifier.size(52.dp),
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_play),
                    contentDescription = null,
                    tint = colors.contentDim,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = state.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    shadow = WallpaperTextShadow,
                ),
                fontWeight = FontWeight.SemiBold,
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (state.artist.isNotBlank()) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = state.artist,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        shadow = WallpaperTextShadow,
                    ),
                    color = colors.contentDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MediaControlIcon(
                iconRes = R.drawable.ic_skip_previous,
                contentDescription = stringResource(R.string.media_previous),
                tint = colors.content,
                onClick = onPrevious,
            )

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(colors.buttonFill)
                    .border(1.35.dp, colors.content.copy(alpha = 0.88f), CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true, color = colors.content.copy(alpha = 0.25f)),
                        onClick = onTogglePlayPause,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(
                        if (state.isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                    ),
                    contentDescription = stringResource(
                        if (state.isPlaying) R.string.media_pause else R.string.media_play
                    ),
                    tint = colors.content,
                    modifier = Modifier
                        .size(21.dp)
                        .offset(x = if (state.isPlaying) 0.dp else 1.dp),
                )
            }

            MediaControlIcon(
                iconRes = R.drawable.ic_skip_next,
                contentDescription = stringResource(R.string.media_next),
                tint = colors.content,
                onClick = onNext,
            )
        }
    }
}

@Composable
private fun MediaControlIcon(
    iconRes: Int,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = tint.copy(alpha = 0.25f)),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(21.dp),
        )
    }
}

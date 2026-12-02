package com.ykatchou.ylauncher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ykatchou.ylauncher.R
import com.ykatchou.ylauncher.data.media.MediaPlaybackState
import com.ykatchou.ylauncher.ui.theme.HomeTextColor
import com.ykatchou.ylauncher.ui.theme.HomeTextColorDim
import com.ykatchou.ylauncher.ui.theme.WallpaperTextShadow

@Composable
fun MediaPlayerWidget(
    state: MediaPlaybackState,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onOpenApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(Color(0x94121215))
            .border(1.dp, Color.White.copy(alpha = 0.12f), cardShape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val artShape = RoundedCornerShape(12.dp)
        Box(
            modifier = Modifier
                .size(70.dp)
                .clip(artShape)
                .background(Color(0xCC1C1C20))
                .border(0.75.dp, Color.White.copy(alpha = 0.14f), artShape)
                .clickable(onClick = onOpenApp),
            contentAlignment = Alignment.Center,
        ) {
            if (state.artwork != null) {
                Image(
                    bitmap = state.artwork,
                    contentDescription = state.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(70.dp),
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_play),
                    contentDescription = null,
                    tint = HomeTextColorDim,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 14.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOpenApp,
                    ),
            ) {
                Text(
                    text = state.title,
                    style = MaterialTheme.typography.titleMedium.copy(shadow = WallpaperTextShadow),
                    fontWeight = FontWeight.SemiBold,
                    color = HomeTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (state.artist.isNotBlank()) {
                    Text(
                        text = state.artist,
                        style = MaterialTheme.typography.bodyMedium.copy(shadow = WallpaperTextShadow),
                        color = HomeTextColorDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MediaControlIcon(
                    iconRes = R.drawable.ic_skip_previous,
                    contentDescription = "Precedente",
                    onClick = onPrevious,
                )

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.4.dp, HomeTextColor.copy(alpha = 0.9f), CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = HomeTextColor.copy(alpha = 0.25f)),
                            onClick = onTogglePlayPause,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(
                            if (state.isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                        ),
                        contentDescription = if (state.isPlaying) "Pausa" else "Riproduci",
                        tint = HomeTextColor,
                        modifier = Modifier
                            .size(20.dp)
                            .offset(x = if (state.isPlaying) 0.dp else 1.dp),
                    )
                }

                MediaControlIcon(
                    iconRes = R.drawable.ic_skip_next,
                    contentDescription = "Successivo",
                    onClick = onNext,
                )
            }
        }
    }
}

@Composable
private fun MediaControlIcon(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = HomeTextColor.copy(alpha = 0.25f)),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = HomeTextColor,
            modifier = Modifier.size(20.dp),
        )
    }
}

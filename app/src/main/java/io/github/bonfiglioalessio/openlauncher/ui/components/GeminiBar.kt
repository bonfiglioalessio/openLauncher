package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R

@Composable
fun GeminiBar(
    onAskClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onLiveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HomeBottomPill(
        iconRes = R.drawable.ic_gemini_sparkle,
        label = stringResource(R.string.gemini_ask),
        onMainClick = onAskClick,
        modifier = modifier,
    ) {
        PillActionButton(
            iconRes = R.drawable.ic_mic_outline,
            contentDescription = stringResource(R.string.gemini_voice_cd),
            onClick = onVoiceClick,
        )
        Spacer(modifier = Modifier.width(2.dp))
        PillActionButton(
            iconRes = R.drawable.ic_voice_wave,
            contentDescription = stringResource(R.string.gemini_open_cd),
            onClick = onLiveClick,
        )
    }
}

@Composable
fun HomeSearchBar(
    onSearchClick: () -> Unit,
    onVoiceClick: () -> Unit,
    modifier: Modifier = Modifier,
    webSearchEnabled: Boolean = true,
) {
    HomeBottomPill(
        iconRes = R.drawable.ic_search,
        label = stringResource(if (webSearchEnabled) R.string.search_bar_hint else R.string.search_placeholder),
        onMainClick = onSearchClick,
        modifier = modifier,
    ) {
        PillActionButton(
            iconRes = R.drawable.ic_mic_outline,
            contentDescription = stringResource(R.string.gemini_voice_cd),
            onClick = onVoiceClick,
        )
    }
}

@Composable
private fun HomeBottomPill(
    iconRes: Int,
    label: String,
    onMainClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingActions: @Composable () -> Unit,
) {
    val pillShape = RoundedCornerShape(30.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(pillShape)
            .background(Color(0xCC16161A))
            .border(1.dp, Color.White.copy(alpha = 0.14f), pillShape)
            .padding(start = 18.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.16f)),
                    onClick = onMainClick,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        trailingActions()
    }
}

@Composable
private fun PillActionButton(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.22f)),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
    }
}

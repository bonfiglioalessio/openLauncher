package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeControlColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.homeControlSurface

@Composable
fun GeminiBar(
    onAskClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onLiveClick: () -> Unit,
    modifier: Modifier = Modifier,
    assistantApp: AppInfo? = null,
    assistantLabel: String? = null,
    showVoiceAndLiveActions: Boolean = true,
    onLongClick: (() -> Unit)? = null,
) {
    val displayLabel = assistantApp?.appLabel ?: assistantLabel
    val label = displayLabel?.let {
        stringResource(R.string.assistant_ask_app, it)
    } ?: stringResource(R.string.gemini_ask)
    val voiceCd = displayLabel?.let {
        stringResource(R.string.assistant_voice_app_cd, it)
    } ?: stringResource(R.string.gemini_voice_cd)
    val openCd = displayLabel?.let {
        stringResource(R.string.assistant_open_app_cd, it)
    } ?: stringResource(R.string.gemini_open_cd)

    HomeBottomPill(
        leadingIcon = {
            if (assistantApp != null) {
                CompositionLocalProvider(LocalInvertOutlineIcons provides false) {
                    AppIcon(app = assistantApp, size = 22.dp)
                }
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_gemini_sparkle),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
        label = label,
        onMainClick = onAskClick,
        onMainLongClick = onLongClick,
        modifier = modifier,
        trailingActions = if (showVoiceAndLiveActions) {
            {
                PillActionButton(
                    iconRes = R.drawable.ic_mic_outline,
                    contentDescription = voiceCd,
                    onClick = onVoiceClick,
                    onLongClick = onLongClick,
                )
                Spacer(modifier = Modifier.width(2.dp))
                PillActionButton(
                    iconRes = R.drawable.ic_voice_wave,
                    contentDescription = openCd,
                    onClick = onLiveClick,
                    onLongClick = onLongClick,
                )
            }
        } else {
            null
        },
    )
}

@Composable
fun HomeSearchBar(
    onSearchClick: () -> Unit,
    onVoiceClick: () -> Unit,
    modifier: Modifier = Modifier,
    webSearchEnabled: Boolean = true,
    assistantAppLabel: String? = null,
    onSearchLongClick: (() -> Unit)? = null,
    onVoiceLongClick: (() -> Unit)? = null,
) {
    val voiceCd = assistantAppLabel?.let {
        stringResource(R.string.assistant_voice_app_cd, it)
    } ?: stringResource(R.string.gemini_voice_cd)

    HomeBottomPill(
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        },
        label = stringResource(if (webSearchEnabled) R.string.search_bar_hint else R.string.search_placeholder),
        onMainClick = onSearchClick,
        onMainLongClick = onSearchLongClick,
        modifier = modifier,
    ) {
        PillActionButton(
            iconRes = R.drawable.ic_mic_outline,
            contentDescription = voiceCd,
            onClick = onVoiceClick,
            onLongClick = onVoiceLongClick,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeBottomPill(
    leadingIcon: @Composable () -> Unit,
    label: String,
    onMainClick: () -> Unit,
    onMainLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    trailingActions: (@Composable () -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val pillShape = RoundedCornerShape(30.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .homeControlSurface(
                fill = LocalHomeControlColors.current.card,
                rim = Color.White.copy(alpha = 0.14f),
                shape = pillShape,
            )
            .padding(start = 18.dp, end = if (trailingActions != null) 8.dp else 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.16f)),
                    onClick = onMainClick,
                    onLongClick = onMainLongClick?.let { cb ->
                        {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            cb()
                        }
                    },
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leadingIcon()
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        trailingActions?.invoke()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PillActionButton(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.22f)),
                onClick = onClick,
                onLongClick = onLongClick?.let { cb ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        cb()
                    }
                },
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

package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.notification.formatNotificationBadge
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperTextShadow

@Composable
fun FolderPreviewIcon(
    apps: List<AppInfo>,
    boxSize: Dp = 38.dp,
    iconSize: Dp = 14.dp,
    cornerRadius: Dp = 10.dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(boxSize)
            .clip(shape)
            .background(LocalOverlayText.current.text.copy(alpha = 0.08f))
            .border(width = 1.dp, color = LocalOverlayText.current.text.copy(alpha = 0.14f), shape = shape),
        contentAlignment = Alignment.Center,
    ) {
        val previewApps = apps.take(4)
        if (previewApps.isEmpty()) {
            Icon(
                painter = painterResource(R.drawable.ic_folder),
                contentDescription = null,
                tint = LocalOverlayText.current.text.copy(alpha = 0.72f),
                modifier = Modifier.size(boxSize * 0.52f),
            )
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                for (rowIdx in 0 until 2) {
                    val first = previewApps.getOrNull(rowIdx * 2)
                    val second = previewApps.getOrNull(rowIdx * 2 + 1)
                    if (first != null || second != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MiniFolderSlot(first, iconSize)
                            MiniFolderSlot(second, iconSize)
                        }
                    } else {
                        Spacer(modifier = Modifier.size(iconSize))
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniFolderSlot(
    app: AppInfo?,
    iconSize: Dp,
) {
    if (app != null) {
        AppIcon(app = app, size = iconSize)
    } else {
        Spacer(modifier = Modifier.size(iconSize))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderRow(
    folder: HomeEntry.Folder,
    notificationCount: Int = 0,
    showLabel: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSwipeAction: (() -> Unit)? = null,
    swipeDirection: Float = 1f,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val overlayText = LocalOverlayText.current
    val rippleIndication = remember(overlayText) { ripple(color = overlayText.text.copy(alpha = 0.2f)) }
    val typography = MaterialTheme.typography
    val labelStyle = remember(typography, overlayText) {
        typography.bodyLarge.copy(shadow = overlayText.shadow)
    }
    val badgeStyle = remember(typography) {
        typography.labelSmall.copy(
            fontSize = 10.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum",
        )
    }
    val badgeLabel = formatNotificationBadge(notificationCount)
    val swipeOffsetPx = remember { mutableFloatStateOf(0f) }
    val iconOnly = !showLabel

    Row(
        modifier = modifier
            .then(if (iconOnly) Modifier.defaultMinSize(minWidth = 48.dp) else Modifier.fillMaxWidth())
            .graphicsLayer {
                translationX = swipeOffsetPx.floatValue
            }
            .then(if (iconOnly) Modifier.clip(RoundedCornerShape(12.dp)) else Modifier)
            .then(if (!showLabel) Modifier.semantics { contentDescription = folder.name } else Modifier)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = rippleIndication,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .horizontalSwipeNudge(
                swipeOffsetPx = swipeOffsetPx,
                onSwipeAction = onSwipeAction,
                swipeDirection = swipeDirection,
            )
            .padding(top = 10.dp, bottom = 10.dp, end = if (iconOnly) 16.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.Center) {
            FolderPreviewIcon(
                apps = folder.apps,
                boxSize = 38.dp,
                iconSize = 14.dp,
                cornerRadius = 10.dp,
            )
            if (badgeLabel != null) {
                NotificationCountBadge(
                    badgeLabel = badgeLabel,
                    badgeStyle = badgeStyle,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 5.dp, y = (-4).dp),
                )
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.width(18.dp))
            Text(
                text = folder.name,
                style = labelStyle,
                color = LocalOverlayText.current.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

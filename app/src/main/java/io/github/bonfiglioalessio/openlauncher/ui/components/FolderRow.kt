package io.github.bonfiglioalessio.openlauncher.ui.components

import android.content.ComponentName
import android.os.Process
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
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
import io.github.bonfiglioalessio.openlauncher.data.model.FolderIconStyle
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationBadgeStyle
import io.github.bonfiglioalessio.openlauncher.data.notification.formatNotificationBadge
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperTextShadow
import io.github.bonfiglioalessio.openlauncher.ui.theme.homeControlSurface
import io.github.bonfiglioalessio.openlauncher.util.AppIconOverride
import io.github.bonfiglioalessio.openlauncher.util.IconBoundsTarget
import io.github.bonfiglioalessio.openlauncher.util.LocalIconTransitionHost
import io.github.bonfiglioalessio.openlauncher.util.LocalIsHomeSurface
import io.github.bonfiglioalessio.openlauncher.util.loadFolderCustomIconBitmap
import kotlin.math.roundToInt

@Composable
fun FolderPreviewIcon(
    apps: List<AppInfo>,
    boxSize: Dp = 32.dp,
    iconSize: Dp = 12.dp,
    cornerRadius: Dp = 8.dp,
    modifier: Modifier = Modifier,
    customIcon: String? = null,
    iconStyle: FolderIconStyle = FolderIconStyle.CARD,
    shortcuts: List<HomeEntry.Shortcut> = emptyList(),
) {
    val shape = RoundedCornerShape(cornerRadius)
    val bare = iconStyle == FolderIconStyle.BARE
    val context = LocalContext.current
    val override = remember(customIcon) { AppIconOverride.parse(customIcon) }
    val sizePx = with(LocalDensity.current) { boxSize.roundToPx() }
    val customBitmap by produceState<ImageBitmap?>(null, override, sizePx) {
        val renderable = override as? AppIconOverride.Outline ?: override as? AppIconOverride.Pack
        value = if (renderable == null) null else loadFolderCustomIconBitmap(context, renderable, sizePx)
    }
    Box(
        modifier = modifier
            .size(boxSize)
            .then(
                when {
                    bare -> Modifier
                    // Dark ink (a light wallpaper or a light sheet): the white glass edge would not show.
                    LocalOverlayText.current.isDarkText ->
                        Modifier
                            .clip(shape)
                            .background(LocalOverlayText.current.text.copy(alpha = 0.08f))
                            .border(width = 1.dp, color = LocalOverlayText.current.text.copy(alpha = 0.14f), shape = shape)
                    else -> Modifier.homeControlSurface(
                        fill = LocalOverlayText.current.text.copy(alpha = 0.08f),
                        rim = LocalOverlayText.current.text.copy(alpha = 0.14f),
                        shape = shape,
                    )
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        val custom = customBitmap
        if (custom != null) {
            Image(
                bitmap = custom,
                contentDescription = null,
                modifier = Modifier.size(if (bare) boxSize else boxSize * 0.76f),
                colorFilter = if (
                    override is AppIconOverride.Outline && LocalInvertOutlineIcons.current
                ) {
                    InvertRgbColorFilter
                } else {
                    null
                },
            )
            return@Box
        }
        val previewItems: List<Any> = remember(apps, shortcuts) {
            buildList(4) {
                for (app in apps) {
                    if (size >= 4) break
                    add(app)
                }
                for (sc in shortcuts) {
                    if (size >= 4) break
                    add(sc)
                }
            }
        }
        if (previewItems.isEmpty()) {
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
                    val first = previewItems.getOrNull(rowIdx * 2)
                    val second = previewItems.getOrNull(rowIdx * 2 + 1)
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
    item: Any?,
    iconSize: Dp,
) {
    when (item) {
        is AppInfo -> AppIcon(app = item, size = iconSize)
        is HomeEntry.Shortcut -> ShortcutIcon(
            app = item.app,
            shortcutId = item.shortcut.shortcutId,
            size = iconSize,
            showAppBadge = false,
            customIcon = item.shortcut.customIcon,
        )
        else -> Spacer(modifier = Modifier.size(iconSize))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderRow(
    folder: HomeEntry.Folder,
    notificationCount: Int = 0,
    iconSize: Dp = 32.dp,
    showIcon: Boolean = true,
    showLabel: Boolean = true,
    fillWidth: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSwipeAction: (() -> Unit)? = null,
    swipeDirection: Float = 1f,
    verticalPadding: Dp = DEFAULT_ROW_VERTICAL_PADDING,
    modifier: Modifier = Modifier,
    folderIconStyle: FolderIconStyle = FolderIconStyle.CARD,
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
    val notificationBadgeStyle = LocalNotificationBadgeStyle.current
    val swipeOffsetPx = remember { mutableFloatStateOf(0f) }
    val effectiveShowLabel = showLabel || !showIcon
    val iconOnly = showIcon && !effectiveShowLabel
    val touchStyle = resolveRowTouchTargetStyle(
        fillWidth = fillWidth,
        showIcon = showIcon,
        iconOnly = iconOnly,
        verticalPadding = verticalPadding,
    )
    val transitionHost = LocalIconTransitionHost.current
    val isHomeSurface = LocalIsHomeSurface.current
    val hostView = LocalView.current
    val publicFolderApps = remember(folder.apps) { folder.apps.filterNot { it.isPrivateSpace } }
    val folderTarget = remember(transitionHost, folder.id, publicFolderApps, isHomeSurface, hostView) {
        if (transitionHost == null || publicFolderApps.isEmpty()) {
            null
        } else {
            IconBoundsTarget(
                appKeys = publicFolderApps.map { it.appKey }.toSet(),
                components = publicFolderApps.mapNotNull { app ->
                    app.activityClassName?.let { ComponentName(app.packageName, it) }
                },
                userHandle = Process.myUserHandle(),
                isHomeSurface = isHomeSurface,
                isFolder = true,
                view = hostView,
            )
        }
    }
    if (transitionHost != null && folderTarget != null) {
        DisposableEffect(transitionHost, folderTarget) {
            transitionHost.register(folderTarget)
            onDispose { transitionHost.unregister(folderTarget) }
        }
    }

    val boundsModifier = if (folderTarget != null) {
        Modifier.onGloballyPositioned { coords ->
            val rect = coords.boundsInWindow()
            folderTarget.boundsInWindow.set(
                rect.left.roundToInt(),
                rect.top.roundToInt(),
                rect.right.roundToInt(),
                rect.bottom.roundToInt(),
            )
        }
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .then(if (touchStyle.fillWidth) Modifier.fillMaxWidth() else Modifier)
            .defaultMinSize(minWidth = touchStyle.minWidth, minHeight = touchStyle.minHeight)
            .then(if (!showIcon) boundsModifier else Modifier)
            .graphicsLayer {
                translationX = swipeOffsetPx.floatValue
            }
            .then(if (touchStyle.clipRounded) Modifier.clip(RoundedCornerShape(12.dp)) else Modifier)
            .then(if (!effectiveShowLabel) Modifier.semantics { contentDescription = folder.name } else Modifier)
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
            .padding(top = verticalPadding, bottom = verticalPadding, end = touchStyle.endPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showIcon) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = boundsModifier,
            ) {
                FolderPreviewIcon(
                    apps = folder.apps,
                    boxSize = iconSize,
                    iconSize = iconSize * 0.375f,
                    cornerRadius = iconSize * 0.25f,
                    customIcon = folder.customIcon,
                    iconStyle = folderIconStyle,
                    shortcuts = folder.shortcuts,
                )
                if (badgeLabel != null) {
                    NotificationCountBadge(
                        badgeLabel = badgeLabel,
                        badgeStyle = badgeStyle,
                        style = notificationBadgeStyle,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(
                                x = if (notificationBadgeStyle == NotificationBadgeStyle.DOT) 2.dp else 5.dp,
                                y = if (notificationBadgeStyle == NotificationBadgeStyle.DOT) (-2).dp else (-4).dp,
                            ),
                    )
                }
            }
        }

        if (effectiveShowLabel) {
            if (showIcon) {
                Spacer(modifier = Modifier.width(18.dp))
            }
            Row(
                modifier = Modifier.weight(1f, fill = touchStyle.fillWidth),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = folder.name,
                    style = labelStyle,
                    color = LocalOverlayText.current.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!showIcon && badgeLabel != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    NotificationCountBadge(
                        badgeLabel = badgeLabel,
                        badgeStyle = badgeStyle,
                        style = notificationBadgeStyle,
                    )
                }
            }
        }
    }
}

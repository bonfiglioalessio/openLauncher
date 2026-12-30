package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.model.SearchShortcut
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.util.AppIconOverride
import io.github.bonfiglioalessio.openlauncher.util.BUILTIN_OUTLINE_ICON_PACK
import io.github.bonfiglioalessio.openlauncher.util.ShortcutIconCache
import io.github.bonfiglioalessio.openlauncher.util.loadFolderCustomIconBitmap

internal fun formatShortcutSubtitle(
    shortcutLabel: String,
    appLabel: String,
    shortcutTag: String,
): String {
    val cleanShortcut = shortcutLabel.trim()
    val cleanApp = appLabel.trim()
    val cleanTag = shortcutTag.trim()
    return if (cleanApp.isNotEmpty() && !cleanApp.equals(cleanShortcut, ignoreCase = true)) {
        "$cleanApp · $cleanTag"
    } else {
        cleanTag
    }
}

/**
 * Icon of an app shortcut. Shows the owning [app]'s icon while loading or when the shortcut has
 * none; with [showAppBadge] the app icon is also drawn small in the corner, as Android does.
 * When [customIcon] is set, renders the chosen outline glyph or icon-pack drawable instead.
 */
@Composable
fun ShortcutIcon(
    app: AppInfo,
    shortcutId: String,
    size: Dp,
    modifier: Modifier = Modifier,
    showAppBadge: Boolean = false,
    customIcon: String? = null,
) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { size.roundToPx() }
    val override = remember(customIcon) { AppIconOverride.parse(customIcon) }
    val customBitmap by produceState<ImageBitmap?>(null, override, sizePx) {
        val renderable = override as? AppIconOverride.Outline ?: override as? AppIconOverride.Pack
        value = if (renderable == null) null else loadFolderCustomIconBitmap(context, renderable, sizePx)
    }
    if (customBitmap != null) {
        Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
            Image(
                bitmap = customBitmap!!,
                contentDescription = null,
                modifier = Modifier.size(size),
                colorFilter = if (override is AppIconOverride.Outline && LocalInvertOutlineIcons.current) {
                    InvertRgbColorFilter
                } else {
                    null
                },
            )
        }
        return
    }
    val isOutlineMode = LocalIconPackKey.current == BUILTIN_OUTLINE_ICON_PACK
    val isLightSurface = LocalInvertOutlineIcons.current
    var bitmap by remember(app.appKey, shortcutId, sizePx, isOutlineMode) {
        mutableStateOf(
            ShortcutIconCache.getIfCached(
                packageName = app.packageName,
                userSerial = app.userSerialNumber,
                shortcutId = shortcutId,
                sizePx = sizePx,
                outlineMode = isOutlineMode,
            ),
        )
    }
    if (bitmap == null) {
        LaunchedEffect(app.appKey, shortcutId, sizePx, isOutlineMode) {
            bitmap = ShortcutIconCache.load(
                context = context,
                packageName = app.packageName,
                shortcutId = shortcutId,
                userHandle = app.userHandle,
                userSerial = app.userSerialNumber,
                sizePx = sizePx,
                outlineMode = isOutlineMode,
            )
        }
    }
    Box(modifier = modifier.size(size)) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                modifier = Modifier.size(size),
                colorFilter = if (isOutlineMode && isLightSurface) InvertRgbColorFilter else null,
            )
            if (showAppBadge) {
                val badgeSize = size * 0.46f
                if (isOutlineMode) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = size * 0.1f, y = size * 0.1f)
                            .size(badgeSize)
                            .clip(CircleShape)
                            .background(if (isLightSurface) Color.White else Color.Black)
                            .border(
                                width = 0.75.dp,
                                color = (if (isLightSurface) Color.Black else Color.White).copy(alpha = 0.45f),
                                shape = CircleShape,
                            ),
                    ) {
                        AppIcon(app = app, size = badgeSize * 0.76f)
                    }
                } else {
                    AppIcon(
                        app = app,
                        size = badgeSize,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = size * 0.1f, y = size * 0.1f),
                    )
                }
            }
        } else {
            AppIcon(app = app, size = size)
        }
    }
}

/** A shortcut on Home, laid out like [AppRow]. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeShortcutRow(
    entry: HomeEntry.Shortcut,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    iconSize: Dp = 32.dp,
    showIcon: Boolean = true,
    showLabel: Boolean = true,
    showSubtitle: Boolean = true,
    fillWidth: Boolean = true,
    onSwipeAction: (() -> Unit)? = null,
    swipeDirection: Float = 1f,
    verticalPadding: Dp = DEFAULT_ROW_VERTICAL_PADDING,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val overlayText = LocalOverlayText.current
    val rippleIndication = remember(overlayText) { ripple(color = overlayText.text.copy(alpha = 0.2f)) }
    val typography = MaterialTheme.typography
    val labelStyle = remember(typography, overlayText) {
        typography.bodyLarge.copy(shadow = overlayText.shadow)
    }
    val subtitleStyle = remember(typography, overlayText) {
        typography.bodySmall.copy(shadow = overlayText.shadow)
    }
    val shortcutTag = stringResource(R.string.shortcut_subtitle_tag)
    val subtitleText = if (showSubtitle) {
        formatShortcutSubtitle(entry.label, entry.app.appLabel, shortcutTag)
    } else {
        null
    }
    val swipeOffsetPx = remember { mutableFloatStateOf(0f) }
    val dimmed = !entry.isEnabled
    val effectiveShowLabel = showLabel || !showIcon
    val iconOnly = showIcon && !effectiveShowLabel
    val touchStyle = resolveRowTouchTargetStyle(
        fillWidth = fillWidth,
        showIcon = showIcon,
        iconOnly = iconOnly,
        verticalPadding = verticalPadding,
    )

    Row(
        modifier = modifier
            .then(if (touchStyle.fillWidth) Modifier.fillMaxWidth() else Modifier)
            .defaultMinSize(minWidth = touchStyle.minWidth, minHeight = touchStyle.minHeight)
            .graphicsLayer {
                translationX = swipeOffsetPx.floatValue
                alpha = if (dimmed) 0.5f else 1f
            }
            .then(if (touchStyle.clipRounded) Modifier.clip(RoundedCornerShape(12.dp)) else Modifier)
            .then(if (!effectiveShowLabel) Modifier.semantics { contentDescription = entry.label } else Modifier)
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
            ShortcutIcon(
                app = entry.app,
                shortcutId = entry.shortcut.shortcutId,
                size = iconSize,
                showAppBadge = true,
                customIcon = entry.shortcut.customIcon,
            )
        }
        if (effectiveShowLabel) {
            if (showIcon) {
                Spacer(modifier = Modifier.width(18.dp))
            }
            Column(modifier = Modifier.weight(1f, fill = touchStyle.fillWidth)) {
                Text(
                    text = entry.label,
                    style = labelStyle,
                    color = overlayText.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitleText.isNullOrBlank()) {
                    Text(
                        text = subtitleText,
                        style = subtitleStyle,
                        color = overlayText.textDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** A shortcut in Search results, laid out like [AppRow] with the owning app as [subtitle]. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchShortcutRow(
    shortcut: SearchShortcut,
    subtitle: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 32.dp,
    showIcon: Boolean = true,
    showLabel: Boolean = true,
    fillWidth: Boolean = true,
    onSwipeAction: (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val overlayText = LocalOverlayText.current
    val rippleIndication = remember(overlayText) { ripple(color = overlayText.text.copy(alpha = 0.2f)) }
    val typography = MaterialTheme.typography
    val labelStyle = remember(typography, overlayText) {
        typography.bodyLarge.copy(shadow = overlayText.shadow)
    }
    val subtitleStyle = remember(typography, overlayText) {
        typography.bodySmall.copy(shadow = overlayText.shadow)
    }
    val swipeOffsetPx = remember { mutableFloatStateOf(0f) }
    val effectiveShowLabel = showLabel || !showIcon
    val iconOnly = showIcon && !effectiveShowLabel
    val touchStyle = resolveRowTouchTargetStyle(
        fillWidth = fillWidth,
        showIcon = showIcon,
        iconOnly = iconOnly,
    )

    Row(
        modifier = modifier
            .then(if (touchStyle.fillWidth) Modifier.fillMaxWidth() else Modifier)
            .defaultMinSize(minWidth = touchStyle.minWidth, minHeight = touchStyle.minHeight)
            .graphicsLayer {
                translationX = swipeOffsetPx.floatValue
                alpha = if (shortcut.app.isProfilePaused) 0.5f else 1f
            }
            .then(if (touchStyle.clipRounded) Modifier.clip(RoundedCornerShape(12.dp)) else Modifier)
            .then(if (!effectiveShowLabel) Modifier.semantics { contentDescription = shortcut.label } else Modifier)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = rippleIndication,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .horizontalSwipeNudge(
                swipeOffsetPx = swipeOffsetPx,
                onSwipeAction = onSwipeAction,
                swipeDirection = 1f,
            )
            .padding(top = 10.dp, bottom = 10.dp, end = touchStyle.endPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showIcon) {
            ShortcutIcon(
                app = shortcut.app,
                shortcutId = shortcut.shortcutId,
                size = iconSize,
                showAppBadge = true,
            )
        }
        if (effectiveShowLabel) {
            if (showIcon) {
                Spacer(modifier = Modifier.width(18.dp))
            }
            Column(modifier = Modifier.weight(1f, fill = touchStyle.fillWidth)) {
                Text(
                    text = shortcut.label,
                    style = labelStyle,
                    color = overlayText.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = subtitleStyle,
                    color = overlayText.textDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

package io.github.bonfiglioalessio.openlauncher.ui.components

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import io.github.bonfiglioalessio.openlauncher.R
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationBadgeStyle
import io.github.bonfiglioalessio.openlauncher.data.notification.formatNotificationBadge
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColorDim
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperTextShadow
import io.github.bonfiglioalessio.openlauncher.util.AppIconCache
import io.github.bonfiglioalessio.openlauncher.util.AppIconOverride
import io.github.bonfiglioalessio.openlauncher.util.BUILTIN_OUTLINE_ICON_PACK
import io.github.bonfiglioalessio.openlauncher.util.IconBoundsTarget
import io.github.bonfiglioalessio.openlauncher.util.LocalIconTransitionHost
import io.github.bonfiglioalessio.openlauncher.util.LocalIsHomeSurface
import kotlin.math.abs
import kotlin.math.roundToInt

val LocalIconPackKey = compositionLocalOf<String?> { null }

val LocalIconGeneration = compositionLocalOf { 0 }

val LocalNotificationBadgeStyle = compositionLocalOf { NotificationBadgeStyle.COUNT }

/**
 * True on light surfaces (light-theme sheets): the built-in outline pack is drawn white with a
 * dark shadow, so it is inverted there to dark strokes with a light halo to stay visible.
 */
val LocalInvertOutlineIcons = compositionLocalOf { false }

internal val InvertRgbColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
)

internal fun computeSwipeNudgePx(
    directionalDx: Float,
    maxNudgePx: Float,
    swipeDirection: Float,
): Float {
    if (maxNudgePx <= 0f || directionalDx <= 0f) return 0f
    val sign = if (swipeDirection >= 0f) 1f else -1f
    return (directionalDx * 0.35f).coerceIn(0f, maxNudgePx) * sign
}

@Composable
fun AppIcon(
    app: AppInfo,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val sizePx = with(density) { size.roundToPx() }
    val densityDpi = LocalResources.current.displayMetrics.densityDpi
    val iconPackKey = LocalIconPackKey.current
    val iconGeneration = LocalIconGeneration.current

    val launcherApps = remember(context) {
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    }
    val iconOverride = remember(app.iconOverrideId) { AppIconOverride.parse(app.iconOverrideId) }
    var iconBitmap by remember(app.appKey, sizePx, iconPackKey, iconGeneration, app.iconOverrideId) {
        mutableStateOf(
            AppIconCache.getIfCached(app.packageName, app.userSerialNumber, sizePx, iconOverride?.id),
        )
    }
    if (iconBitmap == null) {
        LaunchedEffect(app.appKey, sizePx, iconPackKey, iconGeneration, app.iconOverrideId) {
            iconBitmap = AppIconCache.loadIcon(
                launcherApps = launcherApps,
                packageName = app.packageName,
                activityClassName = app.activityClassName,
                userHandle = app.userHandle,
                userSerialNumber = app.userSerialNumber,
                sizePx = sizePx,
                densityDpi = densityDpi,
                packageManager = context.packageManager,
                // The system name keeps the outline glyph stable when the user renames the app.
                appLabel = app.systemLabel,
                iconOverrideId = iconOverride?.id,
            )
        }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = iconBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                modifier = Modifier.size(size),
                // Only white outline strokes are inverted; a picked colored icon stays as it is.
                colorFilter = if (
                    LocalInvertOutlineIcons.current &&
                    (iconOverride?.isMonochromeOutline ?: (iconPackKey == BUILTIN_OUTLINE_ICON_PACK))
                ) {
                    InvertRgbColorFilter
                } else {
                    null
                },
            )
            // Icon packs drop the system profile badge, so overlay a monochrome one instead.
            val badgeRes = when {
                iconPackKey == null -> null
                app.isPrivateSpace -> R.drawable.ic_lock
                app.isWorkProfile -> R.drawable.ic_work
                else -> null
            }
            if (badgeRes != null) {
                ProfileBadge(
                    iconRes = badgeRes,
                    iconSize = size,
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            }
        }
    }
}

/** Small white-on-black profile badge (lock / briefcase) sized relative to the app icon. */
@Composable
private fun ProfileBadge(
    iconRes: Int,
    iconSize: Dp,
    modifier: Modifier = Modifier,
) {
    val badgeSize = iconSize * 0.46f
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .offset(x = iconSize * 0.08f, y = iconSize * 0.08f)
            .size(badgeSize)
            .clip(CircleShape)
            .background(Color.Black)
            .border(width = 1.dp, color = Color.White.copy(alpha = 0.85f), shape = CircleShape),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(badgeSize * 0.56f),
        )
    }
}

internal val WIDE_SCREEN_ROW_WRAP_BREAKPOINT: Dp = 600.dp

internal val DEFAULT_ROW_VERTICAL_PADDING: Dp = 10.dp

internal fun shouldFillRowWidth(containerWidth: Dp): Boolean =
    containerWidth < WIDE_SCREEN_ROW_WRAP_BREAKPOINT

internal data class RowTouchTargetStyle(
    val fillWidth: Boolean,
    val minWidth: Dp,
    val minHeight: Dp,
    val clipRounded: Boolean,
    val endPadding: Dp,
)

internal fun resolveRowTouchTargetStyle(
    fillWidth: Boolean,
    showIcon: Boolean,
    iconOnly: Boolean,
    verticalPadding: Dp = DEFAULT_ROW_VERTICAL_PADDING,
): RowTouchTargetStyle {
    val namesOnlyMinHeight = if (verticalPadding < DEFAULT_ROW_VERTICAL_PADDING) {
        (28.dp + verticalPadding * 2).coerceAtLeast(36.dp)
    } else {
        48.dp
    }
    return when {
        iconOnly -> RowTouchTargetStyle(
            fillWidth = false,
            minWidth = 48.dp,
            minHeight = Dp.Unspecified,
            clipRounded = true,
            endPadding = 16.dp,
        )
        fillWidth -> RowTouchTargetStyle(
            fillWidth = true,
            minWidth = Dp.Unspecified,
            minHeight = if (!showIcon) namesOnlyMinHeight else Dp.Unspecified,
            clipRounded = false,
            endPadding = 0.dp,
        )
        else -> RowTouchTargetStyle(
            fillWidth = false,
            minWidth = 48.dp,
            minHeight = if (!showIcon) namesOnlyMinHeight else Dp.Unspecified,
            clipRounded = true,
            endPadding = 12.dp,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppRow(
    app: AppInfo,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    subtitle: String? = null,
    notificationCount: Int = 0,
    iconSize: Dp = 32.dp,
    dimmed: Boolean = false,
    showIcon: Boolean = true,
    showLabel: Boolean = true,
    fillWidth: Boolean = true,
    onSwipeAction: (() -> Unit)? = null,
    swipeDirection: Float = 1f,
    verticalPadding: Dp = DEFAULT_ROW_VERTICAL_PADDING,
    modifier: Modifier = Modifier,
    /** Optional control at the end of the row (e.g. the inline-notifications toggle); it handles its own taps. */
    trailing: (@Composable () -> Unit)? = null,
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
    val iconOnly = showIcon && !effectiveShowLabel && subtitle.isNullOrBlank()
    val transitionHost = LocalIconTransitionHost.current
    val isHomeSurface = LocalIsHomeSurface.current
    val hostView = LocalView.current
    val density = LocalDensity.current
    val iconOverrideId = app.iconOverrideId
    val currentThumbnailProvider by rememberUpdatedState {
        if (!showIcon) {
            null
        } else {
            val sizePx = with(density) { iconSize.roundToPx() }
            AppIconCache.getIfCached(
                packageName = app.packageName,
                userSerialNumber = app.userSerialNumber,
                sizePx = sizePx,
                iconOverrideId = AppIconOverride.parse(iconOverrideId)?.id,
            )?.asAndroidBitmap()
        }
    }
    val iconTarget = remember(transitionHost, app.appKey, isHomeSurface, hostView) {
        if (transitionHost == null || app.isPrivateSpace) {
            null
        } else {
            IconBoundsTarget(
                appKeys = setOf(app.appKey),
                components = listOfNotNull(
                    app.activityClassName?.let { ComponentName(app.packageName, it) },
                ),
                userHandle = app.userHandle,
                isHomeSurface = isHomeSurface,
                isFolder = false,
                view = hostView,
                thumbnailProvider = { currentThumbnailProvider() },
            )
        }
    }
    if (transitionHost != null && iconTarget != null) {
        DisposableEffect(transitionHost, iconTarget) {
            transitionHost.register(iconTarget)
            onDispose { transitionHost.unregister(iconTarget) }
        }
    }
    val boundsModifier = if (iconTarget != null) {
        Modifier.onGloballyPositioned { coords ->
            val rect = coords.boundsInWindow()
            iconTarget.boundsInWindow.set(
                rect.left.roundToInt(),
                rect.top.roundToInt(),
                rect.right.roundToInt(),
                rect.bottom.roundToInt(),
            )
        }
    } else {
        Modifier
    }

    val touchStyle = resolveRowTouchTargetStyle(
        fillWidth = fillWidth,
        showIcon = showIcon,
        iconOnly = iconOnly,
        verticalPadding = verticalPadding,
    )
    val rowContent: @Composable RowScope.() -> Unit = {
        if (showIcon) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = boundsModifier,
            ) {
                AppIcon(app = app, size = iconSize)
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

        if (effectiveShowLabel || !subtitle.isNullOrBlank()) {
            if (showIcon) {
                Spacer(modifier = Modifier.width(18.dp))
            }

            Column(modifier = Modifier.weight(1f, fill = touchStyle.fillWidth)) {
                if (effectiveShowLabel) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = app.appLabel,
                            style = labelStyle,
                            color = overlayText.text,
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
                if (!subtitle.isNullOrBlank()) {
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

    if (trailing == null) {
        Row(
            modifier = modifier
                .then(if (touchStyle.fillWidth) Modifier.fillMaxWidth() else Modifier)
                .defaultMinSize(minWidth = touchStyle.minWidth, minHeight = touchStyle.minHeight)
                .then(if (!showIcon) boundsModifier else Modifier)
                .graphicsLayer {
                    translationX = swipeOffsetPx.floatValue
                    alpha = if (dimmed) 0.5f else 1f
                }
                .then(if (touchStyle.clipRounded) Modifier.clip(RoundedCornerShape(12.dp)) else Modifier)
                .then(if (!effectiveShowLabel) Modifier.semantics { contentDescription = app.appLabel } else Modifier)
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
            content = rowContent,
        )
    } else {
        Row(
            modifier = modifier
                .then(if (iconOnly) Modifier else Modifier.fillMaxWidth())
                .graphicsLayer {
                    translationX = swipeOffsetPx.floatValue
                    alpha = if (dimmed) 0.5f else 1f
                },
            horizontalArrangement = if (iconOnly || touchStyle.fillWidth) Arrangement.Start else Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .then(if (iconOnly) Modifier else Modifier.weight(1f, fill = touchStyle.fillWidth))
                    .defaultMinSize(minWidth = touchStyle.minWidth, minHeight = touchStyle.minHeight)
                    .then(if (!showIcon) boundsModifier else Modifier)
                    .then(if (touchStyle.clipRounded) Modifier.clip(RoundedCornerShape(12.dp)) else Modifier)
                    .then(if (!effectiveShowLabel) Modifier.semantics { contentDescription = app.appLabel } else Modifier)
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
                content = rowContent,
            )
            if (!effectiveShowLabel && subtitle.isNullOrBlank()) Spacer(modifier = Modifier.width(4.dp))
            trailing()
        }
    }
}

@Composable
internal fun Modifier.horizontalSwipeNudge(
    swipeOffsetPx: MutableFloatState,
    onSwipeAction: (() -> Unit)?,
    swipeDirection: Float = 1f,
): Modifier {
    if (onSwipeAction == null) return this
    val density = LocalDensity.current
    val view = LocalView.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val triggerThresholdPx = with(density) { 48.dp.toPx() }
    val maxNudgePx = with(density) { 24.dp.toPx() }
    val currentOnSwipeAction by rememberUpdatedState(onSwipeAction)

    return pointerInput(swipeDirection) {
        val dir = if (swipeDirection >= 0f) 1f else -1f
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var totalDx = 0f
            var totalDy = 0f
            var horizontalLocked = false
            var fired = false
            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id }
                        ?: event.changes.firstOrNull()
                        ?: break
                    if (!change.pressed) break
                    if (change.isConsumed) break

                    val delta = change.positionChange()
                    totalDx += delta.x
                    totalDy += delta.y

                    if (!horizontalLocked) {
                        val absX = abs(totalDx)
                        val absY = abs(totalDy)
                        if (maxOf(absX, absY) >= touchSlop) {
                            if (absY >= absX || totalDx * dir <= 0f) {
                                break
                            }
                            if (absX > absY * 1.4f) {
                                horizontalLocked = true
                            }
                        }
                    }

                    if (horizontalLocked) {
                        change.consume()
                        val directionalDx = (totalDx * dir).coerceAtLeast(0f)
                        swipeOffsetPx.floatValue = computeSwipeNudgePx(
                            directionalDx = directionalDx,
                            maxNudgePx = maxNudgePx,
                            swipeDirection = dir,
                        )
                        if (!fired && directionalDx >= triggerThresholdPx) {
                            fired = true
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            currentOnSwipeAction.invoke()
                        }
                    }
                }
            } finally {
                swipeOffsetPx.floatValue = 0f
            }
        }
    }
}

@Composable
internal fun NotificationCountBadge(
    badgeLabel: String,
    badgeStyle: TextStyle,
    modifier: Modifier = Modifier,
    style: NotificationBadgeStyle = LocalNotificationBadgeStyle.current,
) {
    if (style == NotificationBadgeStyle.DOT) {
        Box(
            modifier = modifier
                .size(10.dp)
                .background(
                    color = HomeTextColor,
                    shape = CircleShape,
                )
                .border(
                    width = 1.5.dp,
                    color = Color(0xE60D0D10),
                    shape = CircleShape,
                ),
        )
        return
    }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
            .background(
                color = HomeTextColor,
                shape = CircleShape,
            )
            .border(
                width = 1.5.dp,
                color = Color(0xE60D0D10),
                shape = CircleShape,
            )
            .padding(horizontal = 4.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = badgeLabel,
            style = badgeStyle,
            color = Color(0xFF0D0D10),
            maxLines = 1,
        )
    }
}

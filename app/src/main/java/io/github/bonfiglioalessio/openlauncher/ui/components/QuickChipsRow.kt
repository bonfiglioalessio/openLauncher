package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipAction
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsAlignment
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsDisplayMode
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsShape
import io.github.bonfiglioalessio.openlauncher.data.notification.AppNotificationPreview
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationBadgeStyle
import io.github.bonfiglioalessio.openlauncher.data.notification.formatNotificationBadge
import io.github.bonfiglioalessio.openlauncher.ui.home.ResolvedQuickChip
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeControlState
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColorDim
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeControlColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.homeControlSurface

private val ChipFill: Color
    @Composable @ReadOnlyComposable get() = LocalHomeControlColors.current.card
private val ChipFillUnread: Color
    @Composable @ReadOnlyComposable get() = LocalHomeControlColors.current.unread
private val ChipBorder = Color.White.copy(alpha = 0.14f)
private val ChipBorderHighlight = Color.White.copy(alpha = 0.55f)
private val ChipActive: Color
    @Composable @ReadOnlyComposable get() = LocalHomeControlColors.current.active
private val ChipOnActive: Color
    @Composable @ReadOnlyComposable get() = LocalHomeControlColors.current.onActive

internal fun resolveQuickChipAppNotificationCount(
    appKey: String,
    previews: Map<String, AppNotificationPreview>,
    showBadges: Boolean,
): Int = if (showBadges) previews[appKey]?.count ?: 0 else 0

internal fun formatQuickChipAppLabel(
    appLabel: String,
    notificationCount: Int,
    badgeStyle: NotificationBadgeStyle = NotificationBadgeStyle.COUNT,
): String {
    if (badgeStyle == NotificationBadgeStyle.DOT) return appLabel
    val badge = formatNotificationBadge(notificationCount) ?: return appLabel
    return "$appLabel · $badge"
}

internal fun shouldShowQuickChipDot(
    hasUnread: Boolean,
    badgeStyle: NotificationBadgeStyle,
): Boolean = hasUnread && badgeStyle == NotificationBadgeStyle.DOT

internal fun shouldShowQuickChipCount(
    hasUnread: Boolean,
    badgeStyle: NotificationBadgeStyle,
): Boolean = hasUnread && badgeStyle == NotificationBadgeStyle.COUNT

@Composable
private fun QuickChipNotificationDot() {
    Box(
        modifier = Modifier
            .size(6.dp)
            .background(color = HomeTextColor, shape = CircleShape),
    )
}

internal fun resolveQuickChipCornerShape(shape: QuickChipsShape): Shape = when (shape) {
    QuickChipsShape.SQUARE -> RoundedCornerShape(6.dp)
    QuickChipsShape.ROUNDED -> RoundedCornerShape(16.dp)
    QuickChipsShape.PILL -> CircleShape
}

internal fun resolveQuickChipsArrangement(alignment: QuickChipsAlignment): Arrangement.Horizontal =
    when (alignment) {
        QuickChipsAlignment.START -> Arrangement.spacedBy(6.dp)
        QuickChipsAlignment.CENTER -> Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    }

internal fun resolveQuickChipsSnapPosition(alignment: QuickChipsAlignment): SnapPosition =
    when (alignment) {
        QuickChipsAlignment.START -> SnapPosition.Start
        QuickChipsAlignment.CENTER -> SnapPosition.Center
    }

internal fun resolveQuickChipActionIconRes(
    action: QuickChipAction,
    showText: Boolean,
): Int? = when (action) {
    QuickChipAction.ALL_APPS -> R.drawable.ic_apps
    QuickChipAction.TIMELINE -> R.drawable.ic_calendar
    QuickChipAction.HUB -> R.drawable.ic_notifications
    QuickChipAction.WIDGETS -> R.drawable.ic_widgets
    QuickChipAction.ADD_TODO -> if (showText) null else R.drawable.ic_checklist
    QuickChipAction.TORCH -> R.drawable.ic_flashlight
    QuickChipAction.SEARCH -> R.drawable.ic_search
    QuickChipAction.SETTINGS -> R.drawable.ic_settings
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuickChipsRow(
    chips: List<ResolvedQuickChip>,
    hubNotificationCount: Int,
    isTorchOn: Boolean,
    onActionClick: (QuickChipAction) -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onCustomizeChips: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp),
    notificationPreviews: Map<String, AppNotificationPreview> = emptyMap(),
    showNotificationBadges: Boolean = false,
    badgeStyle: NotificationBadgeStyle = LocalNotificationBadgeStyle.current,
    shape: QuickChipsShape = QuickChipsShape.ROUNDED,
    alignment: QuickChipsAlignment = QuickChipsAlignment.START,
    displayMode: QuickChipsDisplayMode = QuickChipsDisplayMode.DEFAULT,
) {
    if (chips.isEmpty()) return

    val haptic = LocalHapticFeedback.current
    val chipShape = resolveQuickChipCornerShape(shape)
    val showIcon = displayMode.showIcon
    val showText = displayMode.showText
    val horizontalChipPadding = when {
        !showText -> 10.dp
        shape == QuickChipsShape.PILL -> 12.dp
        else -> 10.dp
    }
    val verticalChipPadding = if (!showText) 8.dp else 6.dp
    val listState = rememberLazyListState()
    val flingBehavior = rememberSnapFlingBehavior(
        lazyListState = listState,
        snapPosition = resolveQuickChipsSnapPosition(alignment),
    )

    LazyRow(
        state = listState,
        flingBehavior = flingBehavior,
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = resolveQuickChipsArrangement(alignment),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(
            items = chips,
            key = { it.chip.storageKey },
        ) { item ->
            when (item) {
                is ResolvedQuickChip.Action -> {
                    val action = item.chip.action
                    val torchActive = action == QuickChipAction.TORCH && isTorchOn
                    val hubUnread = action == QuickChipAction.HUB && hubNotificationCount > 0
                    val isHighlighted = torchActive || hubUnread
                    val label = when (action) {
                        QuickChipAction.ALL_APPS -> stringResource(R.string.chip_all_apps)
                        QuickChipAction.TIMELINE -> stringResource(R.string.chip_timeline)
                        QuickChipAction.HUB -> if (shouldShowQuickChipCount(hubUnread, badgeStyle)) {
                            stringResource(R.string.chip_hub_count, hubNotificationCount)
                        } else {
                            stringResource(R.string.chip_hub)
                        }
                        QuickChipAction.WIDGETS -> stringResource(R.string.chip_widgets)
                        QuickChipAction.ADD_TODO -> stringResource(R.string.chip_add_todo)
                        QuickChipAction.TORCH -> stringResource(
                            if (isTorchOn) R.string.chip_torch_on else R.string.chip_torch
                        )
                        QuickChipAction.SEARCH -> stringResource(R.string.chip_search)
                        QuickChipAction.SETTINGS -> stringResource(R.string.chip_settings)
                    }
                    val iconRes = if (showIcon) resolveQuickChipActionIconRes(action, showText) else null

                    Row(
                        modifier = Modifier
                            .homeControlSurface(
                                fill = when {
                                    torchActive -> ChipActive
                                    hubUnread -> ChipFillUnread
                                    else -> ChipFill
                                },
                                rim = when {
                                    torchActive -> ChipActive
                                    hubUnread -> ChipBorderHighlight
                                    else -> ChipBorder
                                },
                                shape = chipShape,
                                state = when {
                                    torchActive -> HomeControlState.Active
                                    hubUnread -> HomeControlState.Lit
                                    else -> HomeControlState.Idle
                                },
                            )
                            .then(if (!showText) Modifier.semantics { contentDescription = label } else Modifier)
                            .combinedClickable(
                                onClick = { onActionClick(action) },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onCustomizeChips()
                                },
                            )
                            .padding(horizontal = horizontalChipPadding, vertical = verticalChipPadding),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (iconRes != null) {
                            Icon(
                                painter = painterResource(iconRes),
                                contentDescription = null,
                                tint = when {
                                    torchActive -> ChipOnActive
                                    hubUnread -> HomeTextColor
                                    else -> HomeTextColorDim
                                },
                                modifier = Modifier.size(if (showText) 14.dp else 16.dp),
                            )
                        }
                        if (showText) {
                            if (iconRes != null) {
                                Spacer(modifier = Modifier.width(5.dp))
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Medium,
                                color = when {
                                    torchActive -> ChipOnActive
                                    hubUnread -> HomeTextColor
                                    else -> HomeTextColorDim
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (shouldShowQuickChipDot(hubUnread, badgeStyle)) {
                                Spacer(modifier = Modifier.width(6.dp))
                                QuickChipNotificationDot()
                            }
                        } else if (hubUnread) {
                            Spacer(modifier = Modifier.width(4.dp))
                            if (badgeStyle == NotificationBadgeStyle.DOT) {
                                QuickChipNotificationDot()
                            } else {
                                Text(
                                    text = formatNotificationBadge(hubNotificationCount) ?: hubNotificationCount.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = HomeTextColor,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                is ResolvedQuickChip.App -> {
                    val unreadCount = resolveQuickChipAppNotificationCount(
                        appKey = item.app.appKey,
                        previews = notificationPreviews,
                        showBadges = showNotificationBadges,
                    )
                    val hasUnread = unreadCount > 0
                    val label = formatQuickChipAppLabel(item.app.appLabel, unreadCount, badgeStyle)
                    Row(
                        modifier = Modifier
                            .homeControlSurface(
                                fill = if (hasUnread) ChipFillUnread else ChipFill,
                                rim = if (hasUnread) ChipBorderHighlight else ChipBorder,
                                shape = chipShape,
                                state = if (hasUnread) HomeControlState.Lit else HomeControlState.Idle,
                            )
                            .then(if (!showText) Modifier.semantics { contentDescription = label } else Modifier)
                            .combinedClickable(
                                onClick = { onAppClick(item.app) },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onCustomizeChips()
                                },
                            )
                            .padding(horizontal = horizontalChipPadding, vertical = verticalChipPadding),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (showIcon) {
                            AppIcon(app = item.app, size = if (showText) 16.dp else 18.dp)
                        }
                        if (showText) {
                            if (showIcon) {
                                Spacer(modifier = Modifier.width(5.dp))
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (hasUnread) HomeTextColor else HomeTextColor.copy(alpha = 0.90f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (shouldShowQuickChipDot(hasUnread, badgeStyle)) {
                                Spacer(modifier = Modifier.width(6.dp))
                                QuickChipNotificationDot()
                            }
                        } else if (hasUnread) {
                            Spacer(modifier = Modifier.width(4.dp))
                            if (badgeStyle == NotificationBadgeStyle.DOT) {
                                QuickChipNotificationDot()
                            } else {
                                Text(
                                    text = formatNotificationBadge(unreadCount).orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = HomeTextColor,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

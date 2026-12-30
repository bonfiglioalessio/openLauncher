package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.notification.HubNotificationItem
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationActionInfo
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText

/** Newest notifications an expanded row shows; the rest stay in the Hub. */
const val INLINE_NOTIFICATION_LIMIT = 3

/** What the inline notification lists do; one instance per screen, remembered by the host. */
@Immutable
class InlineNotificationActions(
    val onOpen: (HubNotificationItem) -> Unit,
    val onDismiss: (HubNotificationItem) -> Unit,
    val onClearApp: (appKey: String) -> Unit,
    val onAction: (HubNotificationItem, NotificationActionInfo) -> Unit = { _, _ -> },
    val onReply: (HubNotificationItem, NotificationActionInfo) -> Unit = { _, _ -> },
)

/**
 * Badge count for a row: the count-only badge when it is on, otherwise the readable
 * notifications when the row can expand, so an expandable row always shows a number.
 */
fun inlineBadgeCount(badgeCount: Int, expandableCount: Int): Int =
    if (badgeCount > 0) badgeCount else expandableCount

/**
 * [AppRow] whose notifications open in place: a chevron at the end of the row toggles the
 * newest [INLINE_NOTIFICATION_LIMIT] notifications under it. Tapping the row still launches
 * the app. With [inlineEnabled] off, or no readable notification, it is a plain [AppRow] with
 * the count-only badge; a row left without notifications collapses on its own.
 */
@Composable
fun ExpandableAppRow(
    app: AppInfo,
    badgeCount: Int,
    notifications: List<HubNotificationItem>,
    inlineEnabled: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    actions: InlineNotificationActions,
    nowMillis: Long,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    toggleEnabled: Boolean = true,
    subtitle: String? = null,
    iconSize: Dp = 32.dp,
    showIcon: Boolean = true,
    showLabel: Boolean = true,
    fillWidth: Boolean = true,
    onSwipeAction: (() -> Unit)? = null,
    swipeDirection: Float = 1f,
    verticalPadding: Dp = DEFAULT_ROW_VERTICAL_PADDING,
) {
    val expandable = inlineEnabled && notifications.isNotEmpty()
    val isOpen = expanded && expandable
    val currentOnExpandedChange by rememberUpdatedState(onExpandedChange)

    // Dismissed or emptied notifications collapse the row instead of leaving a gap, and keep it
    // closed when a new notification arrives later.
    LaunchedEffect(expanded, expandable, toggleEnabled) {
        if (expanded && (!expandable || !toggleEnabled)) currentOnExpandedChange(false)
    }

    Column(modifier = modifier) {
        AppRow(
            app = app,
            subtitle = subtitle,
            notificationCount = if (expandable) {
                inlineBadgeCount(badgeCount, notifications.size)
            } else {
                badgeCount
            },
            iconSize = iconSize,
            showIcon = showIcon,
            showLabel = showLabel,
            fillWidth = fillWidth,
            onClick = onClick,
            onLongClick = onLongClick,
            onSwipeAction = onSwipeAction,
            swipeDirection = swipeDirection,
            verticalPadding = verticalPadding,
            trailing = if (expandable) {
                {
                    InlineNotificationToggle(
                        count = notifications.size,
                        expanded = isOpen,
                        enabled = toggleEnabled,
                        height = iconSize,
                        onToggle = { onExpandedChange(!isOpen) },
                    )
                }
            } else {
                null
            },
        )

        AnimatedVisibility(
            visible = isOpen,
            enter = expandVertically(tween(200, easing = FastOutSlowInEasing)) +
                fadeIn(tween(180)),
            exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) +
                fadeOut(tween(120)),
        ) {
            InlineNotificationList(
                appKey = app.appKey,
                notifications = notifications,
                nowMillis = nowMillis,
                actions = actions,
                startIndent = if (showIcon && showLabel) iconSize + 18.dp else 4.dp,
            )
        }
    }
}

@Composable
private fun InlineNotificationToggle(
    count: Int,
    expanded: Boolean,
    enabled: Boolean,
    height: Dp,
    onToggle: () -> Unit,
) {
    val overlayText = LocalOverlayText.current
    val rotation by animateFloatAsState(
        targetValue = if (expanded) -90f else 90f,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "inlineNotificationChevron",
    )
    val countText = pluralStringResource(R.plurals.notification_preview_count, count, count)
    val state = stringResource(
        if (expanded) R.string.inline_notif_state_expanded else R.string.inline_notif_state_collapsed,
    )
    val stateText = stringResource(R.string.inline_notif_state, countText, state)
    val expandLabel = stringResource(R.string.inline_notif_expand)
    val collapseLabel = stringResource(R.string.inline_notif_collapse)
    val currentOnToggle by rememberUpdatedState(onToggle)

    Box(
        modifier = Modifier
            .size(width = 48.dp, height = maxOf(height, 32.dp))
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = null,
                indication = ripple(color = overlayText.text.copy(alpha = 0.2f)),
                onClickLabel = if (expanded) collapseLabel else expandLabel,
                onClick = onToggle,
            )
            .semantics {
                stateDescription = stateText
                if (enabled) {
                    if (expanded) {
                        collapse(label = collapseLabel) { currentOnToggle(); true }
                    } else {
                        expand(label = expandLabel) { currentOnToggle(); true }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = overlayText.textDim,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer { rotationZ = rotation },
        )
    }
}

/**
 * The newest notifications of one app as plain text rows (no cards): title, relative time and
 * text, each opening the app on tap and with its own dismiss button, then "Clear all".
 */
@Composable
private fun InlineNotificationList(
    appKey: String,
    notifications: List<HubNotificationItem>,
    nowMillis: Long,
    actions: InlineNotificationActions,
    startIndent: Dp,
) {
    val shown = notifications.take(INLINE_NOTIFICATION_LIMIT)
    val hiddenCount = notifications.size - shown.size
    val overlayText = LocalOverlayText.current
    val typography = MaterialTheme.typography
    val titleStyle = remember(typography, overlayText) {
        typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, shadow = overlayText.shadow)
    }
    val bodyStyle = remember(typography, overlayText) {
        typography.bodySmall.copy(shadow = overlayText.shadow)
    }
    val metaStyle = remember(typography, overlayText) {
        typography.labelSmall.copy(shadow = overlayText.shadow)
    }
    val rippleIndication = remember(overlayText) { ripple(color = overlayText.text.copy(alpha = 0.2f)) }
    val openLabel = stringResource(R.string.inline_notif_open)
    val dismissLabel = stringResource(R.string.inline_notif_dismiss)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startIndent, bottom = 8.dp)
            .semantics { collectionInfo = CollectionInfo(rowCount = shown.size, columnCount = 1) },
    ) {
        shown.forEachIndexed { index, item ->
            if (index > 0) {
                HorizontalDivider(
                    color = overlayText.text.copy(alpha = 0.08f),
                    thickness = 0.5.dp,
                    modifier = Modifier.padding(start = 4.dp, end = 8.dp, top = 8.dp, bottom = 10.dp),
                )
            }
            val heading = item.title.ifEmpty { item.text }
            val body = if (item.title.isEmpty()) "" else item.text
            val relTime = formatRelativeNotificationTime(item.postTime, nowMillis)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(
                                interactionSource = null,
                                indication = rippleIndication,
                                onClickLabel = openLabel,
                                onClick = { actions.onOpen(item) },
                            )
                            .semantics(mergeDescendants = true) {
                                collectionItemInfo = CollectionItemInfo(
                                    rowIndex = index,
                                    rowSpan = 1,
                                    columnIndex = 0,
                                    columnSpan = 1,
                                )
                                customActions = buildList {
                                    add(
                                        CustomAccessibilityAction(dismissLabel) {
                                            actions.onDismiss(item)
                                            true
                                        },
                                    )
                                    item.actions.forEach { action ->
                                        add(
                                            CustomAccessibilityAction(action.title) {
                                                if (action.isReply) {
                                                    actions.onReply(item, action)
                                                } else {
                                                    actions.onAction(item, action)
                                                }
                                                true
                                            },
                                        )
                                    }
                                }
                            }
                            .padding(start = 4.dp, top = 2.dp, bottom = 2.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = heading,
                                style = titleStyle,
                                color = overlayText.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = relTime,
                                style = metaStyle,
                                color = overlayText.textDim,
                                maxLines = 1,
                            )
                        }
                        if (body.isNotEmpty()) {
                            Text(
                                text = body,
                                style = bodyStyle,
                                color = overlayText.textDim,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (item.actions.isNotEmpty()) {
                        NotificationActionChipsRow(
                            actions = item.actions,
                            contentColor = overlayText.text,
                            onActionClick = { action ->
                                if (action.isReply) {
                                    actions.onReply(item, action)
                                } else {
                                    actions.onAction(item, action)
                                }
                            },
                            textShadow = overlayText.shadow,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(
                            interactionSource = null,
                            indication = rippleIndication,
                            role = Role.Button,
                            onClick = { actions.onDismiss(item) },
                        )
                        .semantics { contentDescription = dismissLabel },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = null,
                        tint = overlayText.textDim,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hiddenCount > 0) {
                Text(
                    text = pluralStringResource(R.plurals.inline_notif_more, hiddenCount, hiddenCount),
                    style = metaStyle,
                    color = overlayText.textDim,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp),
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(
                        interactionSource = null,
                        indication = rippleIndication,
                        role = Role.Button,
                        onClick = { actions.onClearApp(appKey) },
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = null,
                    tint = overlayText.textDim,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.inline_notif_clear_app),
                    style = metaStyle,
                    color = overlayText.text,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
fun NotificationActionChipsRow(
    actions: List<NotificationActionInfo>,
    contentColor: Color,
    onActionClick: (NotificationActionInfo) -> Unit,
    modifier: Modifier = Modifier,
    textShadow: Shadow? = null,
) {
    if (actions.isEmpty()) return
    val shape = RoundedCornerShape(8.dp)
    val typography = MaterialTheme.typography
    val actionStyle = remember(typography, textShadow) {
        typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, shadow = textShadow)
    }
    val rippleIndication = remember(contentColor) { ripple(color = contentColor.copy(alpha = 0.2f)) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        actions.forEach { action ->
            Row(
                modifier = Modifier
                    .clip(shape)
                    .clickable(
                        interactionSource = null,
                        indication = rippleIndication,
                        role = Role.Button,
                        onClick = { onActionClick(action) },
                    )
                    .padding(horizontal = 4.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (action.isReply) {
                    Icon(
                        painter = painterResource(R.drawable.ic_reply),
                        contentDescription = null,
                        tint = contentColor.copy(alpha = 0.88f),
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = action.title,
                    style = actionStyle,
                    color = contentColor.copy(alpha = if (action.isReply) 0.94f else 0.76f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun formatRelativeNotificationTime(postTimeMillis: Long, nowMillis: Long): String {
    val diffMins = ((nowMillis - postTimeMillis).coerceAtLeast(0L) / 60_000L).toInt()
    return when {
        diffMins < 1 -> stringResource(R.string.hub_time_now)
        diffMins < 60 -> stringResource(R.string.hub_time_mins, diffMins)
        diffMins < 1440 -> stringResource(R.string.hub_time_hours, diffMins / 60)
        else -> stringResource(R.string.hub_time_days, diffMins / 1440)
    }
}

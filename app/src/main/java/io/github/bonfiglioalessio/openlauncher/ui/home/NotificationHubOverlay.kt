package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.notification.HubNotificationItem
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationActionInfo
import io.github.bonfiglioalessio.openlauncher.service.MediaNotificationListener
import io.github.bonfiglioalessio.openlauncher.ui.components.AppIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.NotificationActionChipsRow
import io.github.bonfiglioalessio.openlauncher.ui.components.OverlayHeader
import io.github.bonfiglioalessio.openlauncher.ui.components.OverlayHeaderTextAction
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberOverlayHeaderHorizontalPadding
import io.github.bonfiglioalessio.openlauncher.ui.components.overlayTopFade
import io.github.bonfiglioalessio.openlauncher.ui.components.formatRelativeNotificationTime
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColorDim
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeControlColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalWallpaperBlur
import io.github.bonfiglioalessio.openlauncher.ui.theme.homeControlSurface
import io.github.bonfiglioalessio.openlauncher.ui.theme.pageScrimAlpha
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private val HubCardShape = RoundedCornerShape(18.dp)

/**
 * Fill of a Hub card: a light tint over the Hub's dark scrim. In the glass style it is the card
 * fill of the other controls over the wallpaper, which keeps text readable under their sheen.
 */
private val HubCardFill: Color
    @Composable @ReadOnlyComposable
    get() {
        val controls = LocalHomeControlColors.current
        return if (controls.glass) controls.card else Color.White.copy(alpha = 0.065f)
    }

@Immutable
internal data class HubAppGroup(
    val appKey: String,
    val packageName: String,
    val userSerialNumber: Long,
    val appLabel: String,
    val items: List<HubNotificationItem>,
)

/**
 * Groups notifications by profile-scoped [HubNotificationItem.appKey], keeping first-seen
 * group order (newest notification first) and original item order within each group.
 */
internal fun groupHubNotifications(
    notifications: List<HubNotificationItem>,
): List<HubAppGroup> {
    if (notifications.isEmpty()) return emptyList()
    val grouped = LinkedHashMap<String, MutableList<HubNotificationItem>>()
    for (item in notifications) {
        grouped.getOrPut(item.appKey) { mutableListOf() }.add(item)
    }
    return grouped.map { (appKey, items) ->
        val first = items.first()
        HubAppGroup(
            appKey = appKey,
            packageName = first.packageName,
            userSerialNumber = first.userSerialNumber,
            appLabel = first.appLabel,
            items = items,
        )
    }
}

/**
 * Returns `+1` for right-dismiss, `-1` for left-dismiss, or `0` if cancelled or below threshold.
 */
internal fun resolveHubCardSwipeDirection(
    offsetX: Float,
    thresholdPx: Float,
    cancelled: Boolean,
): Int {
    if (cancelled || abs(offsetX) < thresholdPx) return 0
    return if (offsetX >= 0f) 1 else -1
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotificationHubOverlay(
    notifications: List<HubNotificationItem>,
    mutedPackages: Set<String>,
    allApps: List<AppInfo>,
    onOpenNotificationApp: (HubNotificationItem) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAll: () -> Unit,
    onMutePackage: (packageName: String, appLabel: String) -> Unit,
    onUnmutePackage: (String) -> Unit,
    onClose: () -> Unit,
    onInvokeAction: (HubNotificationItem, NotificationActionInfo) -> Unit = { _, _ -> },
    onStartReply: (HubNotificationItem, NotificationActionInfo) -> Unit = { _, _ -> },
    onDismissNotifications: (List<String>) -> Unit = { keys -> keys.forEach(onDismissNotification) },
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isAccessEnabled by remember { mutableStateOf(MediaNotificationListener.isEnabled(context)) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    DisposableEffect(lifecycleOwner) {
        isAccessEnabled = MediaNotificationListener.isEnabled(context)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isAccessEnabled = MediaNotificationListener.isEnabled(context)
                nowMillis = System.currentTimeMillis()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val appsByKey = remember(allApps) { allApps.associateBy { it.appKey } }
    val appsByPackage = remember(allApps) { allApps.associateBy { it.packageName } }
    val groups = remember(notifications) { groupHubNotifications(notifications) }

    val headerPad = rememberOverlayHeaderHorizontalPadding()
    val horizontalPad = rememberOverlayHorizontalPadding()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = pageScrimAlpha(0.78f, LocalWallpaperBlur.current.isOn)))
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
            .navigationBarsPadding(),
    ) {
        OverlayHeader(
            title = stringResource(R.string.hub_title),
            onBack = onClose,
            count = notifications.size,
            modifier = Modifier.padding(horizontal = headerPad),
        ) {
            if (notifications.isNotEmpty()) {
                OverlayHeaderTextAction(text = stringResource(R.string.hub_clear_all), onClick = onClearAll)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!isAccessEnabled) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad)
                    .homeControlSurface(fill = HubCardFill, rim = Color.Transparent, shape = HubCardShape)
                    .padding(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_notifications),
                        contentDescription = null,
                        tint = HomeTextColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.hub_permission_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = HomeTextColor,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.hub_permission_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HomeTextColorDim,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.hub_open_settings),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = HomeTextColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable { MediaNotificationListener.openSettings(context) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                top = 4.dp,
                bottom = 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .overlayTopFade(listState),
        ) {
            if (isAccessEnabled && groups.isEmpty()) {
                item(key = "hub_empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_notifications),
                            contentDescription = null,
                            tint = HomeTextColorDim.copy(alpha = 0.5f),
                            modifier = Modifier.size(32.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.hub_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = HomeTextColor,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.hub_empty_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = HomeTextColorDim,
                        )
                    }
                }
            } else {
                items(
                    items = groups,
                    key = { it.appKey },
                ) { group ->
                    val matchedApp = appsByKey[group.appKey] ?: appsByPackage[group.packageName]
                    HubAppGroupCard(
                        group = group,
                        matchedApp = matchedApp,
                        nowMillis = nowMillis,
                        onOpenNotificationApp = onOpenNotificationApp,
                        onDismissNotification = onDismissNotification,
                        onDismissGroup = onDismissNotifications,
                        onMutePackage = onMutePackage,
                        onInvokeAction = onInvokeAction,
                        onStartReply = onStartReply,
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }

        if (mutedPackages.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad),
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.hub_muted_apps),
                    style = MaterialTheme.typography.labelSmall,
                    color = HomeTextColorDim.copy(alpha = 0.65f),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    mutedPackages.sorted().forEach { pkg ->
                        val label = appsByPackage[pkg]?.appLabel ?: pkg
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button) { onUnmutePackage(pkg) }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_notifications_off),
                                contentDescription = null,
                                tint = HomeTextColorDim,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = HomeTextColorDim,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HubAppGroupCard(
    group: HubAppGroup,
    matchedApp: AppInfo?,
    nowMillis: Long,
    onOpenNotificationApp: (HubNotificationItem) -> Unit,
    onDismissNotification: (String) -> Unit,
    onDismissGroup: (List<String>) -> Unit,
    onMutePackage: (packageName: String, appLabel: String) -> Unit,
    onInvokeAction: (HubNotificationItem, NotificationActionInfo) -> Unit,
    onStartReply: (HubNotificationItem, NotificationActionInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val dismissThresholdPx = with(density) { 96.dp.toPx() }
    val scope = rememberCoroutineScope()
    val offsetX = remember(group.appKey) { Animatable(0f) }
    var isDismissing by remember(group.appKey) { mutableStateOf(false) }
    val currentGroupItems by rememberUpdatedState(group.items)
    val currentOnDismissGroup by rememberUpdatedState(onDismissGroup)

    val muteLabel = stringResource(R.string.hub_mute_app, group.appLabel)
    val dismissLabel = stringResource(R.string.inline_notif_dismiss)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = offsetX.value
                alpha = (1f - (abs(offsetX.value) / (dismissThresholdPx * 1.6f))).coerceIn(0f, 1f)
            }
            .pointerInput(group.appKey, dismissThresholdPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (isDismissing) return@awaitEachGesture
                    var totalDx = 0f
                    var totalDy = 0f
                    var locked = false
                    var cancelled = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break
                        if (change.isConsumed) {
                            cancelled = true
                            break
                        }
                        if (!change.pressed) break
                        val d = change.positionChange()
                        totalDx += d.x
                        totalDy += d.y
                        if (!locked) {
                            val absX = abs(totalDx)
                            val absY = abs(totalDy)
                            if (maxOf(absX, absY) >= touchSlop) {
                                if (absY >= absX) break
                                if (absX > absY * 1.3f) locked = true
                            }
                        }
                        if (locked) {
                            change.consume()
                            val target = totalDx
                            scope.launch { offsetX.snapTo(target) }
                        }
                    }
                    if (locked) {
                        val direction = resolveHubCardSwipeDirection(totalDx, dismissThresholdPx, cancelled)
                        if (direction != 0) {
                            isDismissing = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val exitDistance = maxOf(size.width.toFloat(), dismissThresholdPx * 3f)
                            val keysToDismiss = currentGroupItems.map { it.key }
                            scope.launch {
                                offsetX.animateTo(direction * exitDistance, tween(140))
                                currentOnDismissGroup(keysToDismiss)
                                delay(250L)
                                offsetX.snapTo(0f)
                                isDismissing = false
                            }
                        } else {
                            scope.launch { offsetX.animateTo(0f, tween(180)) }
                        }
                    }
                }
            }
            .homeControlSurface(fill = HubCardFill, rim = Color.Transparent, shape = HubCardShape)
            .padding(horizontal = 12.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .combinedClickable(
                    onClick = { onOpenNotificationApp(group.items.first()) },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onMutePackage(group.packageName, group.appLabel)
                    },
                )
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(dismissLabel) {
                            onDismissGroup(group.items.map { it.key })
                            true
                        },
                        CustomAccessibilityAction(muteLabel) {
                            onMutePackage(group.packageName, group.appLabel)
                            true
                        },
                    )
                }
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (matchedApp != null) {
                AppIcon(app = matchedApp, size = 18.dp)
            } else {
                Box(
                    modifier = Modifier.size(18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_notifications),
                        contentDescription = null,
                        tint = HomeTextColorDim.copy(alpha = 0.60f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = group.appLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = HomeTextColorDim.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (group.items.size > 1) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "· ${group.items.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = HomeTextColorDim.copy(alpha = 0.48f),
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        group.items.forEachIndexed { itemIndex, item ->
            if (itemIndex > 0) {
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.06f),
                    thickness = 0.5.dp,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                )
            }
            HubNotificationRow(
                item = item,
                nowMillis = nowMillis,
                muteLabel = muteLabel,
                onOpen = { onOpenNotificationApp(item) },
                onDismiss = { onDismissNotification(item.key) },
                onMute = { onMutePackage(item.packageName, item.appLabel) },
                onInvokeAction = { action -> onInvokeAction(item, action) },
                onStartReply = { action -> onStartReply(item, action) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HubNotificationRow(
    item: HubNotificationItem,
    nowMillis: Long,
    muteLabel: String,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    onMute: () -> Unit,
    onInvokeAction: (NotificationActionInfo) -> Unit = {},
    onStartReply: (NotificationActionInfo) -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    val heading = item.title.ifEmpty { item.text }
    val body = if (item.title.isEmpty()) "" else item.text
    val relTime = formatRelativeNotificationTime(item.postTime, nowMillis)
    val dismissLabel = stringResource(R.string.inline_notif_dismiss)

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .combinedClickable(
                    onClick = onOpen,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onMute()
                    },
                )
                .semantics(mergeDescendants = true) {
                    customActions = listOf(
                        CustomAccessibilityAction(dismissLabel) {
                            onDismiss()
                            true
                        },
                        CustomAccessibilityAction(muteLabel) {
                            onMute()
                            true
                        },
                    )
                }
                .padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = heading,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = HomeTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = relTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = HomeTextColorDim.copy(alpha = 0.52f),
                    maxLines = 1,
                )
            }
            if (body.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = HomeTextColorDim.copy(alpha = 0.78f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (item.actions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(2.dp))
            NotificationActionChipsRow(
                actions = item.actions,
                contentColor = HomeTextColor,
                onActionClick = { action ->
                    if (action.isReply) {
                        onStartReply(action)
                    } else {
                        onInvokeAction(action)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

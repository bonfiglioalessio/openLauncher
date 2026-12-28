package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import io.github.bonfiglioalessio.openlauncher.ui.components.NotificationActionChipsRow
import io.github.bonfiglioalessio.openlauncher.ui.components.formatRelativeNotificationTime
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColorDim
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeControlColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperTextShadow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private val HubCardBg: Color
    @Composable @ReadOnlyComposable get() = LocalHomeControlColors.current.card
private val HubCardBorder = Color.White.copy(alpha = 0.14f)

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

    val packageLabels = remember(allApps) {
        allApps.associate { it.packageName to it.appLabel }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onClose)
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.action_back),
                    tint = HomeTextColor,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (notifications.isNotEmpty()) {
                        "${stringResource(R.string.hub_title)} · ${notifications.size}"
                    } else {
                        stringResource(R.string.hub_title)
                    },
                    style = MaterialTheme.typography.titleLarge.copy(shadow = WallpaperTextShadow),
                    color = HomeTextColor,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (notifications.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.hub_clear_all),
                    style = MaterialTheme.typography.labelLarge,
                    color = HomeTextColor,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onClearAll)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (!isAccessEnabled) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(HubCardBg)
                    .border(1.dp, HubCardBorder, RoundedCornerShape(18.dp))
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
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .clickable { MediaNotificationListener.openSettings(context) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (isAccessEnabled && notifications.isEmpty()) {
                item(key = "hub_empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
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
                    items = notifications,
                    key = { it.key },
                ) { item ->
                    HubNotificationCard(
                        item = item,
                        nowMillis = nowMillis,
                        onOpen = { onOpenNotificationApp(item) },
                        onDismiss = { onDismissNotification(item.key) },
                        onMute = { onMutePackage(item.packageName, item.appLabel) },
                        onInvokeAction = { action -> onInvokeAction(item, action) },
                        onStartReply = { action -> onStartReply(item, action) },
                    )
                }
            }
        }

        if (mutedPackages.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.hub_muted_apps),
                style = MaterialTheme.typography.labelMedium,
                color = HomeTextColorDim,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                mutedPackages.sorted().forEach { pkg ->
                    val label = packageLabels[pkg] ?: pkg
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(HubCardBg)
                            .border(1.dp, HubCardBorder, RoundedCornerShape(14.dp))
                            .clickable { onUnmutePackage(pkg) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_notifications_off),
                            contentDescription = null,
                            tint = HomeTextColorDim,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HubNotificationCard(
    item: HubNotificationItem,
    nowMillis: Long,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    onMute: () -> Unit,
    onInvokeAction: (NotificationActionInfo) -> Unit = {},
    onStartReply: (NotificationActionInfo) -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val dismissThresholdPx = with(density) { 96.dp.toPx() }
    val scope = rememberCoroutineScope()
    val offsetX = remember(item.key) { Animatable(0f) }

    val shape = RoundedCornerShape(16.dp)
    val relTime = formatRelativeNotificationTime(item.postTime, nowMillis)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = offsetX.value
                alpha = (1f - (offsetX.value / (dismissThresholdPx * 1.4f))).coerceIn(0.25f, 1f)
            }
            .clip(shape)
            .background(HubCardBg)
            .border(1.dp, HubCardBorder, shape)
            .combinedClickable(
                onClick = onOpen,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onMute()
                },
            )
            .pointerInput(item.key, dismissThresholdPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var totalDx = 0f
                    var totalDy = 0f
                    var locked = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break
                        if (!change.pressed || change.isConsumed) break
                        val d = change.positionChange()
                        totalDx += d.x
                        totalDy += d.y
                        if (!locked) {
                            val absX = abs(totalDx)
                            val absY = abs(totalDy)
                            if (maxOf(absX, absY) >= touchSlop) {
                                if (absY >= absX || totalDx <= 0f) break
                                if (absX > absY * 1.3f) locked = true
                            }
                        }
                        if (locked) {
                            change.consume()
                            val clamped = totalDx.coerceAtLeast(0f)
                            scope.launch { offsetX.snapTo(clamped) }
                        }
                    }
                    if (locked) {
                        if (offsetX.value >= dismissThresholdPx) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDismiss()
                        } else {
                            scope.launch { offsetX.animateTo(0f, tween(180)) }
                        }
                    }
                }
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.85f)),
                )
                Text(
                    text = item.appLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = HomeTextColorDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = relTime,
                style = MaterialTheme.typography.labelSmall,
                color = HomeTextColorDim.copy(alpha = 0.75f),
            )
        }

        if (item.title.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = HomeTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (item.text.isNotEmpty()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.text,
                style = MaterialTheme.typography.bodyMedium,
                color = HomeTextColorDim,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (item.actions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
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
            )
        }
    }
}

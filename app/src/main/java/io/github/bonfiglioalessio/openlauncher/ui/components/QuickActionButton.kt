package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_QUICK_BUTTON_LONG_PRESS
import io.github.bonfiglioalessio.openlauncher.data.model.QuickButtonAction
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeControlState
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeControlColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.homeControlSurface

internal val ButtonFill: Color
    @Composable @ReadOnlyComposable get() = LocalHomeControlColors.current.button
private val ButtonFillUnread: Color
    @Composable @ReadOnlyComposable get() = LocalHomeControlColors.current.unread
private val ButtonActive: Color
    @Composable @ReadOnlyComposable get() = LocalHomeControlColors.current.active
private val ButtonOnActive: Color
    @Composable @ReadOnlyComposable get() = LocalHomeControlColors.current.onActive

internal fun computeQuickButtonSwipeOffsetPx(deltaY: Float, maxLiftPx: Float): Float {
    if (deltaY >= 0f || maxLiftPx <= 0f) return 0f
    return -minOf(-deltaY * 0.45f, maxLiftPx)
}

internal fun isQuickButtonSwipeTriggered(
    deltaX: Float,
    deltaY: Float,
    thresholdPx: Float,
): Boolean {
    if (thresholdPx <= 0f || deltaY >= 0f) return false
    val upward = -deltaY
    return upward >= thresholdPx && upward > abs(deltaX) * 0.75f
}

@DrawableRes
internal fun quickButtonIconRes(action: QuickButtonAction): Int = when (action) {
    QuickButtonAction.Search -> R.drawable.ic_search
    QuickButtonAction.WebSearch -> R.drawable.ic_open_in_new
    QuickButtonAction.Assistant -> R.drawable.ic_gemini_sparkle
    QuickButtonAction.LockScreen -> R.drawable.ic_lock
    QuickButtonAction.ExpandNotifications -> R.drawable.ic_notifications
    QuickButtonAction.EditQuickButton -> R.drawable.ic_edit
    QuickButtonAction.AllApps -> R.drawable.ic_apps
    QuickButtonAction.Timeline -> R.drawable.ic_calendar
    QuickButtonAction.Hub -> R.drawable.ic_notifications
    QuickButtonAction.Widgets -> R.drawable.ic_widgets
    QuickButtonAction.Torch -> R.drawable.ic_flashlight
    QuickButtonAction.AddTodo -> R.drawable.ic_add
    QuickButtonAction.Settings -> R.drawable.ic_settings
    QuickButtonAction.None -> R.drawable.ic_apps
    is QuickButtonAction.LaunchApp -> R.drawable.ic_apps
}

@Composable
internal fun quickButtonActionLabel(
    action: QuickButtonAction,
    resolvedApp: AppInfo?,
): String = when (action) {
    QuickButtonAction.None -> stringResource(R.string.settings_off)
    QuickButtonAction.Search -> stringResource(R.string.chip_search)
    QuickButtonAction.WebSearch -> stringResource(R.string.quick_button_action_web_search)
    QuickButtonAction.Assistant -> stringResource(R.string.quick_button_action_assistant)
    QuickButtonAction.LockScreen -> stringResource(R.string.quick_button_action_lock_screen)
    QuickButtonAction.ExpandNotifications -> stringResource(R.string.quick_button_action_expand_notifications)
    QuickButtonAction.EditQuickButton -> stringResource(R.string.quick_button_action_edit)
    QuickButtonAction.AllApps -> stringResource(R.string.swipe_action_all_apps)
    QuickButtonAction.Timeline -> stringResource(R.string.chip_timeline)
    QuickButtonAction.Hub -> stringResource(R.string.chip_hub)
    QuickButtonAction.Widgets -> stringResource(R.string.chip_widgets)
    QuickButtonAction.Torch -> stringResource(R.string.chip_torch)
    QuickButtonAction.AddTodo -> stringResource(R.string.chip_add_todo)
    QuickButtonAction.Settings -> stringResource(R.string.chip_settings)
    is QuickButtonAction.LaunchApp -> resolvedApp?.appLabel ?: action.appKey.substringBefore('|')
}

@Composable
fun QuickActionButton(
    tapAction: QuickButtonAction,
    swipeUpAction: QuickButtonAction,
    resolvedTapApp: AppInfo?,
    resolvedSwipeUpApp: AppInfo?,
    hubNotificationCount: Int,
    isTorchOn: Boolean,
    onTap: () -> Unit,
    onSwipeUp: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    longPressAction: QuickButtonAction = DEFAULT_QUICK_BUTTON_LONG_PRESS,
    resolvedLongPressApp: AppInfo? = null,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val maxLiftPx = with(density) { 16.dp.toPx() }
    val swipeThresholdPx = with(density) { 32.dp.toPx() }
    val dragOffsetY = remember { Animatable(0f) }

    val currentTapAction by rememberUpdatedState(tapAction)
    val currentSwipeUpAction by rememberUpdatedState(swipeUpAction)
    val currentLongPressAction by rememberUpdatedState(longPressAction)
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnSwipeUp by rememberUpdatedState(onSwipeUp)
    val currentOnLongClick by rememberUpdatedState(onLongClick)

    val displayedAction = when {
        tapAction != QuickButtonAction.None -> tapAction
        swipeUpAction != QuickButtonAction.None -> swipeUpAction
        else -> longPressAction
    }
    val displayedApp = when {
        tapAction != QuickButtonAction.None -> resolvedTapApp
        swipeUpAction != QuickButtonAction.None -> resolvedSwipeUpApp
        else -> resolvedLongPressApp
    }

    val torchActive = displayedAction == QuickButtonAction.Torch && isTorchOn
    val hubUnread = (
        tapAction == QuickButtonAction.Hub ||
            swipeUpAction == QuickButtonAction.Hub ||
            longPressAction == QuickButtonAction.Hub
        ) && hubNotificationCount > 0
    val displayedHubUnread = displayedAction == QuickButtonAction.Hub && hubNotificationCount > 0

    val buttonLabel = stringResource(R.string.settings_quick_button_title)
    val tapLabel = quickButtonActionLabel(tapAction, resolvedTapApp)
    val swipeUpLabel = quickButtonActionLabel(swipeUpAction, resolvedSwipeUpApp)
    val customizeCd = stringResource(R.string.quick_button_customize_cd)
    val longPressLabel = if (longPressAction == QuickButtonAction.EditQuickButton) {
        customizeCd
    } else {
        quickButtonActionLabel(longPressAction, resolvedLongPressApp)
    }
    val swipeUpCd = stringResource(R.string.quick_button_swipe_up_cd, swipeUpLabel)

    Box(
        modifier = modifier
            .size(52.dp)
            .graphicsLayer { translationY = dragOffsetY.value }
            .semantics {
                contentDescription = if (tapAction != QuickButtonAction.None) {
                    "$buttonLabel, $tapLabel"
                } else {
                    buttonLabel
                }
                if (tapAction != QuickButtonAction.None) {
                    onClick(label = tapLabel) {
                        currentOnTap()
                        true
                    }
                }
                if (longPressAction != QuickButtonAction.None) {
                    onLongClick(label = longPressLabel) {
                        currentOnLongClick()
                        true
                    }
                }
                if (swipeUpAction != QuickButtonAction.None) {
                    customActions = listOf(
                        CustomAccessibilityAction(label = swipeUpCd) {
                            currentOnSwipeUp()
                            true
                        },
                    )
                }
            }
            .pointerInput(maxLiftPx, swipeThresholdPx) {
                val touchSlop = viewConfiguration.touchSlop
                val longPressTimeoutMs = viewConfiguration.longPressTimeoutMillis

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()

                    val pointerId = down.id
                    var totalDx = 0f
                    var totalDy = 0f
                    var isDragging = false
                    var triggeredLongPress = false
                    var triggeredSwipeHaptic = false
                    var released = false
                    val startTimeMs = System.currentTimeMillis()

                    while (!released) {
                        val remainingMs = if (
                            !isDragging &&
                            !triggeredLongPress &&
                            currentLongPressAction != QuickButtonAction.None
                        ) {
                            (longPressTimeoutMs - (System.currentTimeMillis() - startTimeMs)).coerceAtLeast(1L)
                        } else {
                            null
                        }

                        val event = if (remainingMs != null) {
                            withTimeoutOrNull(remainingMs) { awaitPointerEvent() }
                        } else {
                            awaitPointerEvent()
                        }

                        if (event == null) {
                            triggeredLongPress = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentOnLongClick()
                            // Drain remaining events until all pointers lift.
                            while (true) {
                                val drain = awaitPointerEvent()
                                drain.changes.forEach { it.consume() }
                                if (drain.changes.none { it.pressed }) {
                                    released = true
                                    break
                                }
                            }
                            break
                        }

                        val change = event.changes.firstOrNull { it.id == pointerId } ?: event.changes.firstOrNull()
                        if (change == null) break

                        val delta = change.positionChange()
                        change.consume()

                        if (!change.pressed) {
                            released = true
                            break
                        }

                        totalDx += delta.x
                        totalDy += delta.y

                        if (!isDragging && (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop)) {
                            isDragging = true
                        }

                        if (isDragging && currentSwipeUpAction != QuickButtonAction.None) {
                            val targetOffset = computeQuickButtonSwipeOffsetPx(totalDy, maxLiftPx)
                            scope.launch { dragOffsetY.snapTo(targetOffset) }

                            val meetsThreshold = isQuickButtonSwipeTriggered(totalDx, totalDy, swipeThresholdPx)
                            if (meetsThreshold && !triggeredSwipeHaptic) {
                                triggeredSwipeHaptic = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else if (!meetsThreshold && triggeredSwipeHaptic) {
                                triggeredSwipeHaptic = false
                            }
                        }
                    }

                    if (dragOffsetY.value != 0f) {
                        scope.launch {
                            dragOffsetY.animateTo(0f, animationSpec = tween(durationMillis = 160))
                        }
                    }

                    if (!triggeredLongPress && released) {
                        val swipeUpEnabled = currentSwipeUpAction != QuickButtonAction.None
                        if (swipeUpEnabled && isQuickButtonSwipeTriggered(totalDx, totalDy, swipeThresholdPx)) {
                            currentOnSwipeUp()
                        } else if (!isDragging && currentTapAction != QuickButtonAction.None) {
                            currentOnTap()
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .homeControlSurface(
                    fill = when {
                        torchActive -> ButtonActive
                        displayedHubUnread -> ButtonFillUnread
                        else -> ButtonFill
                    },
                    rim = when {
                        torchActive -> ButtonActive
                        displayedHubUnread -> Color.White.copy(alpha = 0.55f)
                        else -> HomeTextColor.copy(alpha = 0.22f)
                    },
                    shape = CircleShape,
                    state = when {
                        torchActive -> HomeControlState.Active
                        displayedHubUnread -> HomeControlState.Lit
                        else -> HomeControlState.Idle
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (displayedAction is QuickButtonAction.LaunchApp && displayedApp != null) {
                AppIcon(app = displayedApp, size = 26.dp)
            } else {
                Icon(
                    painter = painterResource(
                        if (displayedAction == QuickButtonAction.None) R.drawable.ic_search
                        else quickButtonIconRes(displayedAction),
                    ),
                    contentDescription = null,
                    tint = if (torchActive) ButtonOnActive else HomeTextColor,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        if (hubUnread && !torchActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-4).dp, y = 4.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.5.dp, Color(0xFF1C1C1E), CircleShape),
            )
        }
    }
}

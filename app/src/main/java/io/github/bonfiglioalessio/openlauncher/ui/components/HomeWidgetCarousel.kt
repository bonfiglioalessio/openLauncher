package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.bonfiglioalessio.openlauncher.data.model.CarouselSlot
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.model.buildCarouselSlots
import io.github.bonfiglioalessio.openlauncher.data.widget.HomeWidgetHostManager
import io.github.bonfiglioalessio.openlauncher.data.widget.OpenLauncherAppWidgetHostView
import io.github.bonfiglioalessio.openlauncher.ui.home.ResolvedHomeWidget
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeWidgetCarousel(
    hasGlanceContent: Boolean,
    glanceContent: @Composable () -> Unit,
    widgets: List<ResolvedHomeWidget>,
    hostManager: HomeWidgetHostManager,
    carouselHeight: WidgetCarouselHeight,
    onOpenWidgetManager: () -> Unit,
    onBoundsChanged: (Rect) -> Unit,
    modifier: Modifier = Modifier,
    monochromeTheme: Boolean = true,
    dotsContentDescription: String? = null,
) {
    val slots = remember(hasGlanceContent, widgets) {
        buildCarouselSlots(
            hasGlanceContent = hasGlanceContent,
            activeWidgetIds = widgets.map { it.stored.appWidgetId },
        )
    }

    DisposableEffect(Unit) {
        onDispose { onBoundsChanged(Rect.Zero) }
    }

    if (slots.isEmpty()) {
        LaunchedEffect(Unit) { onBoundsChanged(Rect.Zero) }
        return
    }

    val widgetsById = remember(widgets) {
        widgets.associateBy { it.stored.appWidgetId }
    }
    val pagerState = rememberPagerState(initialPage = 0) { slots.size }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val latestOpenWidgetManager by rememberUpdatedState(onOpenWidgetManager)

    LaunchedEffect(slots.size) {
        if (slots.isNotEmpty() && pagerState.currentPage >= slots.size) {
            pagerState.scrollToPage(slots.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) },
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 16.dp,
            beyondViewportPageCount = 1,
            key = { index ->
                when (val slot = slots[index]) {
                    CarouselSlot.Glance -> "glance"
                    is CarouselSlot.Widget -> "widget:${slot.appWidgetId}"
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(carouselHeight.heightDp.dp),
        ) { pageIndex ->
            val pageMotionModifier = Modifier.graphicsLayer {
                val pageOffset = pagerState.getOffsetDistanceInPages(pageIndex).absoluteValue.coerceIn(0f, 1f)
                val scale = 1f - (0.04f * pageOffset)
                scaleX = scale
                scaleY = scale
                alpha = 1f - (0.18f * pageOffset)
            }
            when (val slot = slots[pageIndex]) {
                CarouselSlot.Glance -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(pageMotionModifier)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        glanceContent()
                    }
                }
                is CarouselSlot.Widget -> {
                    val resolved = widgetsById[slot.appWidgetId]
                    if (resolved != null) {
                        var widthDp by remember(resolved.stored.appWidgetId) { mutableIntStateOf(0) }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(pageMotionModifier)
                                .onSizeChanged { size ->
                                    val wDp = with(density) { size.width.toDp().value.roundToInt() }
                                    if (wDp > 0 && wDp != widthDp) {
                                        widthDp = wDp
                                    }
                                },
                        ) {
                            AndroidView(
                                factory = {
                                    hostManager.getOrCreateHostView(
                                        appWidgetId = resolved.stored.appWidgetId,
                                        info = resolved.info,
                                    ).also { hostView ->
                                        (hostView as? OpenLauncherAppWidgetHostView)?.onLongPressWidget = {
                                            latestOpenWidgetManager()
                                        }
                                        hostManager.applyHostViewTheme(hostView, monochromeTheme)
                                        if (widthDp > 0) {
                                            hostManager.updateHostViewSize(
                                                view = hostView,
                                                widthDp = widthDp,
                                                heightDp = carouselHeight.heightDp,
                                            )
                                        }
                                    }
                                },
                                update = { hostView ->
                                    (hostView as? OpenLauncherAppWidgetHostView)?.onLongPressWidget = {
                                        latestOpenWidgetManager()
                                    }
                                    hostManager.applyHostViewTheme(hostView, monochromeTheme)
                                    if (widthDp > 0) {
                                        hostManager.updateHostViewSize(
                                            view = hostView,
                                            widthDp = widthDp,
                                            heightDp = carouselHeight.heightDp,
                                        )
                                    }
                                },
                                onRelease = { hostView ->
                                    hostManager.releaseHostView(hostView)
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }

        if (slots.size > 1) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .then(
                        if (!dotsContentDescription.isNullOrBlank()) {
                            Modifier.semantics(mergeDescendants = true) {
                                contentDescription = dotsContentDescription
                            }
                        } else {
                            Modifier
                        }
                    )
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            val next = (pagerState.currentPage + 1) % slots.size
                            scope.launch { pagerState.animateScrollToPage(next) }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenWidgetManager()
                        },
                    )
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(slots.size) { index ->
                    val isCurrent = index == pagerState.currentPage
                    val pillWidth by animateDpAsState(
                        targetValue = if (isCurrent) 18.dp else 5.dp,
                        animationSpec = tween(220),
                        label = "widgetPillWidth",
                    )
                    Box(
                        modifier = Modifier
                            .width(pillWidth)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(
                                Color.White.copy(alpha = if (isCurrent) 0.90f else 0.28f),
                            ),
                    )
                }
            }
        }
    }
}

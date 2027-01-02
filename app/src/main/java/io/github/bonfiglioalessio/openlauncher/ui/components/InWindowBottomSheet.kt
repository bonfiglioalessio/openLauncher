package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.ui.home.LARGE_SCREEN_SW_DP
import io.github.bonfiglioalessio.openlauncher.ui.theme.GLASS_PANEL_SCRIM_ALPHA
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalSheetColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalWallpaperColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.OverlayTextColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.SHEET_SCRIM_ALPHA
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.glassPanelEdge
import io.github.bonfiglioalessio.openlauncher.ui.theme.glassPanels
import io.github.bonfiglioalessio.openlauncher.ui.theme.rowsPageScrim
import io.github.bonfiglioalessio.openlauncher.ui.theme.tintedContainer
import kotlinx.coroutines.launch

private val EnterEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val ExitEasing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
private const val ENTER_MS = 300
private const val EXIT_MS = 200
private const val SETTLE_MS = 180
private const val DISMISS_FRACTION = 0.25f
private const val DISMISS_VELOCITY = 1_400f

/** Least space around a floating sheet on a phone; a taller navigation bar takes its place. */
private val FloatingSheetMargins = WindowInsets(left = 16.dp, right = 16.dp, bottom = 16.dp)

/**
 * Bottom sheet drawn inside the caller's window, styled like [NiagaraBottomSheet].
 *
 * [NiagaraBottomSheet] wraps Material3 `ModalBottomSheet`, which adds a new
 * window on every open: a synchronous WindowManager Binder call (~50 ms on a
 * folder open) plus a fresh composition, layout and surface for that window.
 * This sheet stays in the caller's window, so opening it only composes its content.
 *
 * Shown while [item] is non-null; the last item stays on screen during the exit
 * animation. Place it as a full-size child of a root `Box`. Scrim alpha and sheet
 * offset are read only inside `graphicsLayer`, so the slide and the drag never
 * recompose. Dismiss: scrim tap, Back, or a downward drag or fling (also when an
 * inner list is pulled down past its top).
 *
 * [floating] detaches the sheet from the screen edges, as it always is on large screens.
 */
@Composable
fun <T : Any> BoxScope.InWindowBottomSheet(
    item: T?,
    onDismiss: () -> Unit,
    floating: Boolean = false,
    content: @Composable ColumnScope.(T) -> Unit,
) {
    val visible = item != null
    // Plain holder, not state: only read while composing [item] or the exit frames.
    val lastItem = remember { arrayOfNulls<Any>(1) }
    if (item != null) lastItem[0] = item
    var mounted by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    val dragOffset = remember { mutableFloatStateOf(0f) }
    val sheetHeight = remember { IntArray(1) }
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    LaunchedEffect(visible) {
        if (visible) {
            mounted = true
            dragOffset.floatValue = 0f
            progress.animateTo(1f, tween(ENTER_MS, easing = EnterEasing))
        } else {
            progress.animateTo(0f, tween(EXIT_MS, easing = ExitEasing))
            mounted = false
            lastItem[0] = null
        }
    }

    if (!visible && !mounted) return
    @Suppress("UNCHECKED_CAST")
    val shown = (item ?: lastItem[0]) as T? ?: return

    BackHandler(enabled = visible) { currentOnDismiss() }

    fun settle(velocity: Float) {
        val height = sheetHeight[0].toFloat()
        val pulled = dragOffset.floatValue
        if (height > 0f && (pulled > height * DISMISS_FRACTION || (pulled > 0f && velocity > DISMISS_VELOCITY))) {
            currentOnDismiss()
        } else if (pulled > 0f) {
            scope.launch {
                animate(pulled, 0f, animationSpec = tween(SETTLE_MS, easing = EnterEasing)) { value, _ ->
                    dragOffset.floatValue = value
                }
            }
        }
    }

    val dragState = rememberDraggableState { delta ->
        dragOffset.floatValue = (dragOffset.floatValue + delta).coerceAtLeast(0f)
    }
    val nestedScroll = remember {
        object : NestedScrollConnection {
            // Pushing up while the sheet is pulled down: lift the sheet back first.
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val pulled = dragOffset.floatValue
                if (available.y < 0f && pulled > 0f) {
                    val used = maxOf(available.y, -pulled)
                    dragOffset.floatValue = pulled + used
                    return Offset(0f, used)
                }
                return Offset.Zero
            }

            // A list already at its top hands the leftover downward drag to the sheet.
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    dragOffset.floatValue += available.y
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragOffset.floatValue > 0f) {
                    settle(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val colors = LocalSheetColors.current
    val glass = glassPanels()
    val scrimAlpha = if (glass) GLASS_PANEL_SCRIM_ALPHA else SHEET_SCRIM_ALPHA
    val wallpaperColor = LocalWallpaperColor.current
    val fill = remember(colors, glass, wallpaperColor) {
        if (glass) colors.tintedContainer(wallpaperColor) else colors.container
    }
    val closeLabel = stringResource(R.string.sheet_close_cd)
    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val config = LocalConfiguration.current
    val windowWidthDp = if (containerSize.width > 0) {
        with(density) { containerSize.width.toDp() }
    } else {
        config.screenWidthDp.dp
    }
    val windowHeightDp = if (containerSize.height > 0) {
        with(density) { containerSize.height.toDp() }
    } else {
        config.screenHeightDp.dp
    }
    val isLargeWindow = windowWidthDp >= LARGE_SCREEN_SW_DP.dp && windowHeightDp >= 520.dp
    val isFloating = floating || isLargeWindow
    val sheetShape = if (isFloating) {
        RoundedCornerShape(28.dp)
    } else {
        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    }
    val dismissExtraPx = if (isFloating) with(density) { 64.dp.toPx() } else 0f

    Box(
        modifier = Modifier
            .matchParentSize()
            .graphicsLayer { alpha = progress.value }
            .background(Color.Black.copy(alpha = scrimAlpha))
            .pointerInput(Unit) { detectTapGestures { currentOnDismiss() } }
            .semantics {
                contentDescription = closeLabel
                onClick { currentOnDismiss(); true }
            },
    )

    Column(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .then(
                when {
                    isLargeWindow ->
                        Modifier
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                    isFloating ->
                        Modifier.windowInsetsPadding(WindowInsets.navigationBars.union(FloatingSheetMargins))
                    else -> Modifier
                },
            )
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .onSizeChanged { sheetHeight[0] = it.height }
            .graphicsLayer {
                translationY = (size.height + dismissExtraPx) * (1f - progress.value) + dragOffset.floatValue
            }
            .clip(sheetShape)
            // Opaque in the glass style too: the launcher's own content behind this sheet is not
            // blurred, and its text would show through.
            .background(fill)
            .then(
                when {
                    glass -> Modifier.glassPanelEdge(sheetShape, openBottom = !isFloating)
                    isFloating -> Modifier.border(1.dp, colors.ink.copy(alpha = 0.10f), sheetShape)
                    else -> Modifier
                },
            )
            .nestedScroll(nestedScroll)
            .draggable(
                state = dragState,
                orientation = Orientation.Vertical,
                enabled = visible,
                onDragStopped = { velocity -> settle(velocity) },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .padding(
                    top = if (isFloating) 14.dp else 12.dp,
                    bottom = if (isFloating) 8.dp else 6.dp,
                )
                .width(36.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(colors.ink.copy(alpha = 0.28f)),
        )
        val overlayText = if (colors.isLight) {
            OverlayTextColors(
                text = colors.ink,
                textDim = colors.ink.copy(alpha = 0.74f),
                shadow = null,
                isDarkText = true,
            )
        } else {
            WallpaperOverlayText
        }
        CompositionLocalProvider(
            LocalInvertOutlineIcons provides colors.isLight,
            LocalOverlayText provides overlayText,
            LocalContentColor provides colors.ink,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isFloating) Modifier else Modifier.navigationBarsPadding())
                    .padding(bottom = if (isFloating) 16.dp else 12.dp),
            ) {
                content(shown)
            }
        }
    }
}

/**
 * Centered popup card drawn inside the caller's window, styled like [InWindowBottomSheet].
 *
 * Uses GPU-only scale/alpha/translation animations in `graphicsLayer` with zero per-open
 * WindowManager Binder calls, making folder content easier to reach higher on screen.
 */
@Composable
fun <T : Any> BoxScope.InWindowPopup(
    item: T?,
    onDismiss: () -> Unit,
    maxWidth: Dp = 420.dp,
    content: @Composable ColumnScope.(T) -> Unit,
) {
    val visible = item != null
    val lastItem = remember { arrayOfNulls<Any>(1) }
    if (item != null) lastItem[0] = item
    var mounted by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    LaunchedEffect(visible) {
        if (visible) {
            mounted = true
            progress.animateTo(1f, tween(ENTER_MS, easing = EnterEasing))
        } else {
            progress.animateTo(0f, tween(EXIT_MS, easing = ExitEasing))
            mounted = false
            lastItem[0] = null
        }
    }

    if (!visible && !mounted) return
    @Suppress("UNCHECKED_CAST")
    val shown = (item ?: lastItem[0]) as T? ?: return

    BackHandler(enabled = visible) { currentOnDismiss() }

    val colors = LocalSheetColors.current
    val glass = glassPanels()
    val scrimAlpha = if (glass) GLASS_PANEL_SCRIM_ALPHA else SHEET_SCRIM_ALPHA
    val wallpaperColor = LocalWallpaperColor.current
    val fill = remember(colors, glass, wallpaperColor) {
        if (glass) colors.tintedContainer(wallpaperColor) else colors.container
    }
    val closeLabel = stringResource(R.string.sheet_close_cd)
    val popupShape = RoundedCornerShape(28.dp)

    Box(
        modifier = Modifier
            .matchParentSize()
            .graphicsLayer { alpha = progress.value }
            .background(Color.Black.copy(alpha = scrimAlpha))
            .pointerInput(Unit) { detectTapGestures { currentOnDismiss() } }
            .semantics {
                contentDescription = closeLabel
                onClick { currentOnDismiss(); true }
            },
    )

    Column(
        modifier = Modifier
            .align(Alignment.Center)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp)
            .widthIn(max = maxWidth)
            .fillMaxWidth()
            .graphicsLayer {
                val p = progress.value
                alpha = p
                val scale = 0.92f + 0.08f * p
                scaleX = scale
                scaleY = scale
                translationY = (1f - p) * 24f
            }
            .clip(popupShape)
            .background(fill)
            .then(
                if (glass) {
                    Modifier.glassPanelEdge(popupShape)
                } else {
                    Modifier.border(1.dp, colors.ink.copy(alpha = 0.10f), popupShape)
                },
            )
            .pointerInput(Unit) { detectTapGestures { } },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val overlayText = if (colors.isLight) {
            OverlayTextColors(
                text = colors.ink,
                textDim = colors.ink.copy(alpha = 0.74f),
                shadow = null,
                isDarkText = true,
            )
        } else {
            WallpaperOverlayText
        }
        CompositionLocalProvider(
            LocalInvertOutlineIcons provides colors.isLight,
            LocalOverlayText provides overlayText,
            LocalContentColor provides colors.ink,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
            ) {
                content(shown)
            }
        }
    }
}

/**
 * Full-screen page over the dimmed wallpaper inside the caller's window, for content that follows
 * the overlay header and padding conventions. Dismisses on Back or a tap outside interactive
 * children; the page consumes every tap so Home underneath never receives one.
 */
@Composable
fun <T : Any> BoxScope.InWindowFullPage(
    item: T?,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(T) -> Unit,
) {
    val visible = item != null
    val lastItem = remember { arrayOfNulls<Any>(1) }
    if (item != null) lastItem[0] = item
    var mounted by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    LaunchedEffect(visible) {
        if (visible) {
            mounted = true
            progress.animateTo(1f, tween(ENTER_MS, easing = EnterEasing))
        } else {
            progress.animateTo(0f, tween(EXIT_MS, easing = ExitEasing))
            mounted = false
            lastItem[0] = null
        }
    }

    if (!visible && !mounted) return
    @Suppress("UNCHECKED_CAST")
    val shown = (item ?: lastItem[0]) as T? ?: return

    BackHandler(enabled = visible) { currentOnDismiss() }

    // Same dark scrim as the other overlay-header pages (e.g. Recently installed). In the glass
    // style the page is the glass: no panel, a lighter scrim that lets the wallpaper through.
    Box(
        modifier = Modifier
            .matchParentSize()
            .graphicsLayer { alpha = progress.value }
            .background(rowsPageScrim(0.58f)),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = progress.value
                alpha = p
                translationY = (1f - p) * 24.dp.toPx()
            }
            // Empty wallpaper closes the page; children consume their own taps.
            .pointerInput(Unit) { detectTapGestures { currentOnDismiss() } }
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
            .navigationBarsPadding(),
    ) {
        CompositionLocalProvider(
            LocalInvertOutlineIcons provides false,
            LocalOverlayText provides WallpaperOverlayText,
            LocalContentColor provides Color.White,
        ) {
            content(shown)
        }
    }
}

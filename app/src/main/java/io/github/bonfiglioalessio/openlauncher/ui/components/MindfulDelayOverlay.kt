package io.github.bonfiglioalessio.openlauncher.ui.components

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.model.SearchShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.clampMindfulDelaySeconds
import io.github.bonfiglioalessio.openlauncher.data.model.mindfulDelayRemainingSeconds
import io.github.bonfiglioalessio.openlauncher.ui.theme.GLASS_PANEL_SCRIM_ALPHA
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalSheetColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalWallpaperColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.glassPanelEdge
import io.github.bonfiglioalessio.openlauncher.ui.theme.glassPanels
import io.github.bonfiglioalessio.openlauncher.ui.theme.tintedContainer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val MindfulEnterEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val MindfulExitEasing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
private const val MINDFUL_ENTER_MS = 220
private const val MINDFUL_EXIT_MS = 180
private const val MINDFUL_TICK_MS = 50L

/** Scrim of the plain card; the glass one dims as the other glass panels do. */
private const val MINDFUL_SCRIM_ALPHA = 0.56f

internal sealed interface PendingMindfulLaunch {
    val app: AppInfo

    data class App(
        override val app: AppInfo,
        val fromSearch: Boolean,
        val preferHomeTransition: Boolean,
    ) : PendingMindfulLaunch

    data class HomeShortcut(
        override val app: AppInfo,
        val entry: HomeEntry.Shortcut,
    ) : PendingMindfulLaunch

    data class SearchShortcutTarget(
        override val app: AppInfo,
        val shortcut: SearchShortcut,
    ) : PendingMindfulLaunch
}

/**
 * In-window countdown overlay shown before opening an app configured for Mindful delay.
 *
 * Uses wall-clock elapsed time (`SystemClock.elapsedRealtime()`) so system animator scale
 * settings ("Remove animations") cannot bypass the pause.
 */
@Composable
internal fun BoxScope.MindfulDelayOverlay(
    target: PendingMindfulLaunch?,
    delaySeconds: Int,
    onCancel: () -> Unit,
    onComplete: (PendingMindfulLaunch) -> Unit,
) {
    val visible = target != null
    val lastTarget = remember { arrayOfNulls<PendingMindfulLaunch>(1) }
    if (target != null) lastTarget[0] = target
    var mounted by remember { mutableStateOf(false) }
    val cardProgress = remember { Animatable(0f) }
    val ringProgress = remember { Animatable(0f) }
    val clampedSeconds = clampMindfulDelaySeconds(delaySeconds)
    var remainingSeconds by remember(target, clampedSeconds) { mutableIntStateOf(clampedSeconds) }
    val currentOnCancel by rememberUpdatedState(onCancel)
    val currentOnComplete by rememberUpdatedState(onComplete)
    val lifecycleOwner = LocalLifecycleOwner.current

    // Shared per-launch resolution guard so Cancel, Back, ON_STOP, timer expiry, and Open anyway
    // can never double-launch or launch after cancellation.
    val resolvedHolder = remember(target) { BooleanArray(1) }

    val cancelOnce: () -> Unit = {
        if (!resolvedHolder[0]) {
            resolvedHolder[0] = true
            currentOnCancel()
        }
    }

    val completeOnce: (PendingMindfulLaunch) -> Unit = { pending ->
        if (!resolvedHolder[0]) {
            resolvedHolder[0] = true
            currentOnComplete(pending)
        }
    }

    LaunchedEffect(visible) {
        if (visible) {
            mounted = true
            cardProgress.animateTo(1f, tween(MINDFUL_ENTER_MS, easing = MindfulEnterEasing))
        } else {
            cardProgress.animateTo(0f, tween(MINDFUL_EXIT_MS, easing = MindfulExitEasing))
            mounted = false
            lastTarget[0] = null
        }
    }

    LaunchedEffect(target, clampedSeconds) {
        if (target == null) return@LaunchedEffect
        val totalMs = clampedSeconds * 1_000L
        val endElapsed = SystemClock.elapsedRealtime() + totalMs
        remainingSeconds = clampedSeconds
        ringProgress.snapTo(0f)
        val ringJob = launch {
            ringProgress.animateTo(1f, tween(totalMs.toInt(), easing = LinearEasing))
        }
        try {
            while (true) {
                val remainingMs = endElapsed - SystemClock.elapsedRealtime()
                if (remainingMs <= 0L) {
                    remainingSeconds = 0
                    completeOnce(target)
                    break
                }
                val displaySeconds = mindfulDelayRemainingSeconds(remainingMs)
                if (displaySeconds != remainingSeconds) {
                    remainingSeconds = displaySeconds
                }
                delay(minOf(MINDFUL_TICK_MS, remainingMs))
            }
        } finally {
            ringJob.cancel()
        }
    }

    DisposableEffect(lifecycleOwner, visible) {
        if (!visible) return@DisposableEffect onDispose { }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                cancelOnce()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (!visible && !mounted) return
    val shown = target ?: lastTarget[0] ?: return

    BackHandler(enabled = visible) { cancelOnce() }

    val colors = LocalSheetColors.current
    // Glass style: the same panel as sheets and popups (tinted opaque fill, lit edge, lighter scrim).
    val glass = glassPanels()
    val scrimAlpha = if (glass) GLASS_PANEL_SCRIM_ALPHA else MINDFUL_SCRIM_ALPHA
    val wallpaperColor = LocalWallpaperColor.current
    val fill = remember(colors, glass, wallpaperColor) {
        if (glass) colors.tintedContainer(wallpaperColor) else colors.container
    }
    val closeLabel = stringResource(R.string.action_cancel)
    val cardShape = RoundedCornerShape(28.dp)

    Box(
        modifier = Modifier
            .matchParentSize()
            .graphicsLayer { alpha = cardProgress.value }
            .background(Color.Black.copy(alpha = scrimAlpha))
            .pointerInput(Unit) { detectTapGestures { cancelOnce() } }
            .semantics {
                contentDescription = closeLabel
                onClick { cancelOnce(); true }
            },
    )

    Column(
        modifier = Modifier
            .align(Alignment.Center)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 32.dp)
            .widthIn(max = 340.dp)
            .fillMaxWidth()
            .graphicsLayer {
                val p = cardProgress.value
                alpha = p
                val scale = 0.92f + 0.08f * p
                scaleX = scale
                scaleY = scale
                translationY = (1f - p) * 20f
            }
            .clip(cardShape)
            .background(fill)
            .then(
                if (glass) {
                    Modifier.glassPanelEdge(cardShape)
                } else {
                    Modifier.border(1.dp, colors.ink.copy(alpha = 0.10f), cardShape)
                },
            )
            .pointerInput(Unit) { detectTapGestures { } }
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CompositionLocalProvider(
            LocalInvertOutlineIcons provides colors.isLight,
            LocalContentColor provides colors.ink,
        ) {
            val trackColor = colors.ink.copy(alpha = 0.12f)
            val accentColor = colors.accent
            Box(
                modifier = Modifier.size(88.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 3.5.dp.toPx()
                    val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    drawCircle(
                        color = trackColor,
                        style = stroke,
                    )
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = 360f * ringProgress.value,
                        useCenter = false,
                        style = stroke,
                    )
                }
                AppIcon(app = shown.app, size = 46.dp)
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = shown.app.appLabel,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.mindful_delay_opening_in, remainingSeconds.coerceAtLeast(1)),
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                color = colors.ink.copy(alpha = 0.68f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(24.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(23.dp))
                    .background(colors.accent)
                    .clickable(enabled = visible) { cancelOnce() },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(21.dp))
                    .clickable(enabled = visible) { completeOnce(shown) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.mindful_delay_open_anyway),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = colors.ink.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** The row to scroll to for [target]: itself when it is on screen, else its nearest shown parent. */
internal fun resolveFocusAnchor(target: Setting, shown: Set<Setting>): Setting? =
    generateSequence(target) { it.parent }.firstOrNull { it in shown }

/**
 * Scrolls Settings to the row it was opened on. Every row registers itself through
 * [rememberSettingAnchor]; the request is dropped once served, so it does not repeat when
 * the screen is restored.
 */
@Stable
internal class SettingsFocusState(private val pendingId: MutableState<String?>) {
    private val anchors = mutableMapOf<Setting, BringIntoViewRequester>()

    /** The row still waiting to be scrolled to. */
    val target: Setting? get() = Setting.fromId(pendingId.value)

    /** The row just scrolled to, tinted for a moment so the eye finds it. */
    var highlighted: Setting? by mutableStateOf(null)
        private set

    /** Asks for [setting] to be shown once its page is on screen. */
    fun request(setting: Setting) {
        pendingId.value = setting.id
    }

    fun clearHighlight() {
        highlighted = null
    }

    fun attach(setting: Setting, requester: BringIntoViewRequester) {
        anchors[setting] = requester
    }

    fun detach(setting: Setting, requester: BringIntoViewRequester) {
        if (anchors[setting] === requester) anchors.remove(setting)
    }

    /** Brings [target] into view, together with the rows it reveals when they fit beside it. */
    suspend fun showTarget() {
        val wanted = target ?: return
        val anchor = resolveFocusAnchor(wanted, anchors.keys)
        if (anchor != null) {
            val lastRevealed = Setting.entries.lastOrNull { it.parent == anchor && it in anchors }
            lastRevealed?.let { anchors[it] }?.bringIntoView()
            anchors[anchor]?.bringIntoView()
            highlighted = anchor
        }
        pendingId.value = null
    }
}

@Composable
internal fun rememberSettingsFocus(focus: Setting?): SettingsFocusState {
    val pendingId = rememberSaveable(focus) { mutableStateOf(focus?.id) }
    return remember(pendingId) { SettingsFocusState(pendingId) }
}

/** Null outside the Settings screen, where rows have nothing to register with. */
internal val LocalSettingsFocus = staticCompositionLocalOf<SettingsFocusState?> { null }

/**
 * Registers the row of [setting] with [LocalSettingsFocus]. Attach the result to the whole row
 * with [settingAnchor], so that Settings can scroll to it and tint it.
 */
@Composable
internal fun rememberSettingAnchor(setting: Setting): SettingAnchor {
    val focus = LocalSettingsFocus.current
    val requester = remember { BringIntoViewRequester() }
    DisposableEffect(focus, setting, requester) {
        focus?.attach(setting, requester)
        onDispose { focus?.detach(setting, requester) }
    }
    val tintAlpha = animateFloatAsState(
        targetValue = if (focus?.highlighted == setting) HIGHLIGHT_ALPHA else 0f,
        animationSpec = tween(durationMillis = 350),
        label = "setting_highlight",
    )
    val tint = MaterialTheme.colorScheme.primary
    return remember(requester, tint, tintAlpha) { SettingAnchor(requester, tint, tintAlpha) }
}

/** Where a row is, and the tint it shows while Settings points at it. */
internal class SettingAnchor(
    val requester: BringIntoViewRequester,
    val tint: Color,
    val tintAlpha: State<Float>,
)

/** Marks the row a [rememberSettingAnchor] stands for. */
internal fun Modifier.settingAnchor(anchor: SettingAnchor): Modifier = this
    .bringIntoViewRequester(anchor.requester)
    .drawBehind {
        val alpha = anchor.tintAlpha.value
        if (alpha > 0f) {
            drawRoundRect(color = anchor.tint, cornerRadius = CornerRadius(12.dp.toPx()), alpha = alpha)
        }
    }

private const val HIGHLIGHT_ALPHA = 0.18f

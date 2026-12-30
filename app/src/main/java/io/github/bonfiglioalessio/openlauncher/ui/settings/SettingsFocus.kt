package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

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
 * with [settingAnchor], so that Settings can scroll to it.
 */
@Composable
internal fun rememberSettingAnchor(setting: Setting): BringIntoViewRequester {
    val focus = LocalSettingsFocus.current
    val requester = remember { BringIntoViewRequester() }
    DisposableEffect(focus, setting, requester) {
        focus?.attach(setting, requester)
        onDispose { focus?.detach(setting, requester) }
    }
    return requester
}

/** Marks the row a [rememberSettingAnchor] stands for. */
internal fun Modifier.settingAnchor(anchor: BringIntoViewRequester): Modifier = bringIntoViewRequester(anchor)

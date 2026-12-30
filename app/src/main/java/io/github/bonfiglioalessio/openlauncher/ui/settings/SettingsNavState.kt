package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.navigation.NavController

/** Name of the optional route argument that carries a [Setting.id] to open Settings on. */
const val SETTINGS_FOCUS_ARG = "focus"

/** The single Settings destination: the hub, or the page of the row named by the focus argument. */
const val SETTINGS_ROUTE = "settings?$SETTINGS_FOCUS_ARG={$SETTINGS_FOCUS_ARG}"

/** Route to Settings, opened on the hub or straight on the page that holds [focus]. */
internal fun settingsRoute(focus: Setting? = null): String =
    if (focus == null) "settings" else "settings?$SETTINGS_FOCUS_ARG=${focus.id}"

/**
 * Opens Settings on [focus], unless it is already on top opened on that same row: a request
 * that arrives twice (the Screen saver gear tapped again) then keeps the page the user is on.
 */
internal fun NavController.openSettingsOn(focus: Setting) {
    val top = currentBackStackEntry
    val alreadyOpen = top?.destination?.route == SETTINGS_ROUTE &&
        top.arguments?.getString(SETTINGS_FOCUS_ARG) == focus.id
    if (!alreadyOpen) navigate(settingsRoute(focus))
}

/**
 * The pages opened inside Settings, oldest first. Entered from the hub the stack grows as the
 * user walks in; entered on a row ([settingsRoute] with a focus) it starts on that row's page,
 * so Back leaves Settings instead of climbing to a hub the user never saw.
 */
@Stable
internal class SettingsNavState(initialStack: List<SettingsPage>) {

    constructor(focus: Setting?) : this(listOf(focus?.page ?: SettingsPage.HUB))

    private val stack = mutableStateListOf<SettingsPage>().apply {
        addAll(initialStack.ifEmpty { listOf(SettingsPage.HUB) })
    }

    val current: SettingsPage get() = stack.last()

    /** False on the page Settings was entered on: Back then closes Settings. */
    val canGoBack: Boolean get() = stack.size > 1

    fun open(page: SettingsPage) {
        if (page != current) stack.add(page)
    }

    /** Returns to the previous page, or returns false when there is none. */
    fun back(): Boolean {
        if (!canGoBack) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    companion object {
        val Saver: Saver<SettingsNavState, Any> = listSaver(
            save = { state -> state.stack.map { it.name } },
            restore = { names ->
                SettingsNavState(names.mapNotNull { name -> SettingsPage.entries.firstOrNull { it.name == name } })
            },
        )
    }
}

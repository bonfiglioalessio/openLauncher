package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable

@Immutable
sealed interface QuickButtonAction {
    data object None : QuickButtonAction
    data object Search : QuickButtonAction
    data object WebSearch : QuickButtonAction
    data object Assistant : QuickButtonAction
    data object LockScreen : QuickButtonAction
    data object ExpandNotifications : QuickButtonAction
    data object EditQuickButton : QuickButtonAction
    data object AllApps : QuickButtonAction
    data object Timeline : QuickButtonAction
    data object Hub : QuickButtonAction
    data object Widgets : QuickButtonAction
    data object Torch : QuickButtonAction
    data object AddTodo : QuickButtonAction
    data object Settings : QuickButtonAction
    data class LaunchApp(val appKey: String) : QuickButtonAction

    val requiresAccessibility: Boolean
        get() = this == LockScreen

    val requiresNotificationAccess: Boolean
        get() = this == Hub

    fun toStorageValue(): String = when (this) {
        None -> ID_NONE
        Search -> ID_SEARCH
        WebSearch -> ID_WEB_SEARCH
        Assistant -> ID_ASSISTANT
        LockScreen -> ID_LOCK_SCREEN
        ExpandNotifications -> ID_EXPAND_NOTIFICATIONS
        EditQuickButton -> ID_EDIT_QUICK_BUTTON
        AllApps -> ID_ALL_APPS
        Timeline -> ID_TIMELINE
        Hub -> ID_HUB
        Widgets -> ID_WIDGETS
        Torch -> ID_TORCH
        AddTodo -> ID_ADD_TODO
        Settings -> ID_SETTINGS
        is LaunchApp -> "$APP_PREFIX$appKey"
    }

    companion object {
        const val ID_NONE = "none"
        const val ID_SEARCH = "search"
        const val ID_WEB_SEARCH = "web_search"
        const val ID_ASSISTANT = "assistant"
        const val ID_LOCK_SCREEN = "lock_screen"
        const val ID_EXPAND_NOTIFICATIONS = "expand_notifications"
        const val ID_EDIT_QUICK_BUTTON = "edit_quick_button"
        const val ID_ALL_APPS = "all_apps"
        const val ID_TIMELINE = "timeline"
        const val ID_HUB = "hub"
        const val ID_WIDGETS = "widgets"
        const val ID_TORCH = "torch"
        const val ID_ADD_TODO = "add_todo"
        const val ID_SETTINGS = "settings"
        const val APP_PREFIX = "app:"

        val builtInActions: List<QuickButtonAction>
            get() = listOf(
                None,
                Search,
                WebSearch,
                Assistant,
                LockScreen,
                ExpandNotifications,
                EditQuickButton,
                AllApps,
                Timeline,
                Hub,
                Widgets,
                Torch,
                AddTodo,
                Settings,
            )

        fun isBuiltInId(id: String): Boolean = when (id) {
            ID_NONE,
            ID_SEARCH,
            ID_WEB_SEARCH,
            ID_ASSISTANT,
            ID_LOCK_SCREEN,
            ID_EXPAND_NOTIFICATIONS,
            ID_EDIT_QUICK_BUTTON,
            ID_ALL_APPS,
            ID_TIMELINE,
            ID_HUB,
            ID_WIDGETS,
            ID_TORCH,
            ID_ADD_TODO,
            ID_SETTINGS,
            -> true
            else -> false
        }

        fun fromStorageValue(raw: String?, default: QuickButtonAction): QuickButtonAction {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return default
            when (trimmed) {
                ID_NONE -> return None
                ID_SEARCH -> return Search
                ID_WEB_SEARCH -> return WebSearch
                ID_ASSISTANT -> return Assistant
                ID_LOCK_SCREEN -> return LockScreen
                ID_EXPAND_NOTIFICATIONS -> return ExpandNotifications
                ID_EDIT_QUICK_BUTTON -> return EditQuickButton
                ID_ALL_APPS -> return AllApps
                ID_TIMELINE -> return Timeline
                ID_HUB -> return Hub
                ID_WIDGETS -> return Widgets
                ID_TORCH -> return Torch
                ID_ADD_TODO -> return AddTodo
                ID_SETTINGS -> return Settings
            }
            if (trimmed.startsWith(APP_PREFIX)) {
                val appKey = trimmed.removePrefix(APP_PREFIX).trim()
                if (appKey.isNotEmpty() && appKey.contains('|')) {
                    return LaunchApp(appKey)
                }
            }
            return default
        }
    }
}

val DEFAULT_QUICK_BUTTON_TAP: QuickButtonAction = QuickButtonAction.Search
val DEFAULT_QUICK_BUTTON_SWIPE_UP: QuickButtonAction = QuickButtonAction.WebSearch
val DEFAULT_QUICK_BUTTON_LONG_PRESS: QuickButtonAction = QuickButtonAction.EditQuickButton

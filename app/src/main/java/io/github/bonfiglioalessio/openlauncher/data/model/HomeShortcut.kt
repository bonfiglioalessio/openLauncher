package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity

/**
 * An app shortcut (`ShortcutInfo`) placed on Home, next to favorites and folders.
 *
 * Positions share one space with `favorite_apps` and `home_folders`. Rows are keyed by
 * `(packageName, shortcutId, userHandleString)` so the same shortcut id of two profiles never
 * collides. Private Space shortcuts are never stored.
 */
@Immutable
@Entity(
    tableName = "home_shortcuts",
    primaryKeys = ["packageName", "shortcutId", "userHandleString"],
)
data class HomeShortcut(
    val position: Int,
    val packageName: String,
    val shortcutId: String,
    /** Last label seen, shown while the live one cannot be read (e.g. not the default launcher). */
    val label: String,
    val userHandleString: String = "0",
) {
    val userSerial: String get() = userHandleString.ifBlank { "0" }

    /** Key of the app that owns the shortcut (`package|userSerial`), like [AppInfo.appKey]. */
    val appKey: String get() = "$packageName|$userSerial"

    val shortcutKey: String get() = homeShortcutKey(packageName, userSerial, shortcutId)
}

fun homeShortcutKey(packageName: String, userSerial: String, shortcutId: String): String =
    "$packageName|${userSerial.ifBlank { "0" }}|$shortcutId"

/** What the system currently reports for a stored shortcut. */
@Immutable
data class LiveShortcut(
    val label: String,
    val isEnabled: Boolean = true,
    val disabledMessage: String? = null,
)

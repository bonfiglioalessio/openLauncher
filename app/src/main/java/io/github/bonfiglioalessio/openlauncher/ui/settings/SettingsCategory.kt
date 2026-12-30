package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.bonfiglioalessio.openlauncher.R

/** A row of the Settings hub and the [page] it opens. */
internal enum class SettingsCategory(
    val page: SettingsPage,
    @param:StringRes val subtitleRes: Int,
    @param:DrawableRes val iconRes: Int,
) {
    APPEARANCE(
        page = SettingsPage.APPEARANCE,
        subtitleRes = R.string.settings_category_appearance_desc,
        iconRes = R.drawable.ic_palette,
    ),
    HOME(
        page = SettingsPage.HOME,
        subtitleRes = R.string.settings_category_home_desc,
        iconRes = R.drawable.ic_home,
    ),
    GESTURES(
        page = SettingsPage.GESTURES,
        subtitleRes = R.string.settings_category_gestures_desc,
        iconRes = R.drawable.ic_touch_app,
    ),
    APP_LIST(
        page = SettingsPage.APP_LIST,
        subtitleRes = R.string.settings_category_app_list_desc,
        iconRes = R.drawable.ic_apps,
    ),
    SEARCH(
        page = SettingsPage.SEARCH,
        subtitleRes = R.string.settings_category_search_desc,
        iconRes = R.drawable.ic_search,
    ),
    NOTIFICATIONS(
        page = SettingsPage.NOTIFICATIONS,
        subtitleRes = R.string.settings_category_notifications_desc,
        iconRes = R.drawable.ic_notifications,
    ),
    STANDBY(
        page = SettingsPage.STANDBY,
        subtitleRes = R.string.settings_category_standby_desc,
        iconRes = R.drawable.ic_alarm,
    ),
    SYSTEM_AND_BACKUP(
        page = SettingsPage.SYSTEM_AND_BACKUP,
        subtitleRes = R.string.settings_category_system_backup_desc,
        iconRes = R.drawable.ic_settings,
    ),
    ;

    @get:StringRes
    val titleRes: Int get() = page.titleRes
}

internal fun SettingsCategory.needsAttention(
    notifAccessMissing: Boolean,
    accessibilityMissing: Boolean,
    contactsPermissionMissing: Boolean,
): Boolean = when (this) {
    SettingsCategory.NOTIFICATIONS -> notifAccessMissing
    SettingsCategory.GESTURES -> accessibilityMissing
    SettingsCategory.SEARCH -> contactsPermissionMissing
    SettingsCategory.APPEARANCE,
    SettingsCategory.HOME,
    SettingsCategory.APP_LIST,
    SettingsCategory.STANDBY,
    SettingsCategory.SYSTEM_AND_BACKUP,
    -> false
}

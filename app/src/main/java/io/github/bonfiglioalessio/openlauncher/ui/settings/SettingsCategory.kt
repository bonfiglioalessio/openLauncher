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
    NAVIGATION_AND_SEARCH(
        page = SettingsPage.NAVIGATION_AND_SEARCH,
        subtitleRes = R.string.settings_category_navigation_search_desc,
        iconRes = R.drawable.ic_search,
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
    SettingsCategory.HOME -> notifAccessMissing
    SettingsCategory.NAVIGATION_AND_SEARCH -> accessibilityMissing || contactsPermissionMissing
    SettingsCategory.APPEARANCE,
    SettingsCategory.SYSTEM_AND_BACKUP,
    -> false
}

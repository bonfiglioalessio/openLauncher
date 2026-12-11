package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

/**
 * Locale of the app language, independent from the system [android.content.res.Configuration].
 *
 * [androidx.compose.ui.platform.LocalConfiguration] follows the device language when
 * `uiMode` changes (MainActivity handles that change itself), so date and countdown
 * formatters must read the saved language instead.
 */
val LocalAppLocale = staticCompositionLocalOf { Locale.getDefault() }

@Composable
fun rememberAppLocale(): Locale = LocalAppLocale.current

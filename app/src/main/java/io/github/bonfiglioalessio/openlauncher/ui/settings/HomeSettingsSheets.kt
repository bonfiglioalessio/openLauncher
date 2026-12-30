package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.ui.components.LocalSheetFooter
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk

/**
 * Shows over Home the very sheet Settings opens for the same option, plus an "All settings" link
 * to its row. Nothing is created until [activeSheet] first holds one, so Home starts as fast as
 * without it.
 */
@Composable
internal fun HomeSettingsSheets(
    activeSheet: MutableState<SettingsSheet?>,
    onOpenSettings: (Setting?) -> Unit,
) {
    val sheet = activeSheet.value ?: return
    val viewModel = hiltViewModel<SettingsViewModel>()
    val loaded by produceState(initialValue = false, viewModel) {
        viewModel.awaitLoaded()
        value = true
    }
    if (!loaded) return

    val nav = remember { SettingsNavState(focus = null) }
    val ui = rememberSettingsUi(viewModel, nav, activeSheet)
    CompositionLocalProvider(
        LocalSheetFooter provides {
            AllSettingsLink(
                onClick = {
                    ui.closeSheet()
                    onOpenSettings(sheet.setting)
                },
            )
        },
    ) {
        SettingsSheetsHost(ui)
    }
}

@Composable
private fun AllSettingsLink(onClick: () -> Unit) {
    HorizontalDivider(
        color = SheetInk.copy(alpha = 0.10f),
        modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 26.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_settings),
            contentDescription = null,
            tint = SheetInk.copy(alpha = 0.72f),
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.settings_all_settings),
            style = MaterialTheme.typography.bodyMedium,
            color = SheetInk,
        )
    }
}

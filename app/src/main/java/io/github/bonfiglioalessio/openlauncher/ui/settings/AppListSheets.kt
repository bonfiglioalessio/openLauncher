package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.ui.components.AppIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.LocalIconPackKey
import io.github.bonfiglioalessio.openlauncher.ui.components.NiagaraBottomSheet
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk

/** The apps renamed or given another icon from their long-press menu, each with a way back. */
@Composable
internal fun CustomizedAppsSheet(
    iconPackPackage: String?,
    apps: List<AppInfo>,
    onReset: (AppInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    AppListSheet(
        title = stringResource(R.string.settings_customized_apps),
        description = stringResource(R.string.settings_customized_apps_desc),
        iconPackPackage = iconPackPackage,
        onDismiss = onDismiss,
    ) {
        apps.forEach { app ->
            val original = stringResource(R.string.rename_app_original, app.systemLabel)
            val customIcon = stringResource(R.string.settings_customized_apps_icon)
            AppListSheetRow(
                app = app,
                label = app.appLabel,
                subtitle = listOfNotNull(
                    original.takeIf { app.hasCustomLabel },
                    customIcon.takeIf { app.iconOverrideId != null },
                    stringResource(R.string.work_section_title).takeIf { app.isWorkProfile },
                ).joinToString(" · "),
                actionLabel = stringResource(R.string.action_reset),
                onAction = { onReset(app) },
            )
        }
    }
}

/** The apps muted from the Notification Hub. An uninstalled one is listed by package name. */
@Composable
internal fun MutedHubAppsSheet(
    iconPackPackage: String?,
    mutedPackages: Set<String>,
    apps: List<AppInfo>,
    onUnmute: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val muted = remember(mutedPackages, apps) {
        mutedPackages
            .map { pkg -> pkg to apps.firstOrNull { it.packageName == pkg } }
            .sortedBy { (pkg, app) -> (app?.appLabel ?: pkg).lowercase() }
    }
    AppListSheet(
        title = stringResource(R.string.settings_muted_hub_apps),
        description = stringResource(R.string.settings_muted_hub_apps_desc),
        iconPackPackage = iconPackPackage,
        onDismiss = onDismiss,
    ) {
        muted.forEach { (pkg, app) ->
            AppListSheetRow(
                app = app,
                label = app?.appLabel ?: pkg,
                subtitle = "",
                actionLabel = stringResource(R.string.settings_muted_hub_apps_unmute),
                onAction = { onUnmute(pkg) },
            )
        }
    }
}

@Composable
private fun AppListSheet(
    title: String,
    description: String,
    iconPackPackage: String?,
    onDismiss: () -> Unit,
    rows: @Composable () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        CompositionLocalProvider(LocalIconPackKey provides iconPackPackage) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 6.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = SheetInk,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SheetInk.copy(alpha = 0.62f),
                )
                Spacer(modifier = Modifier.height(10.dp))
                rows()
            }
        }
    }
}

@Composable
private fun AppListSheetRow(
    app: AppInfo?,
    label: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (app != null) {
            AppIcon(app = app, size = 32.dp)
            Spacer(modifier = Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = SheetInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SheetInk.copy(alpha = 0.62f),
                )
            }
        }
        TextButton(onClick = onAction) {
            Text(text = actionLabel, color = SheetInk, fontWeight = FontWeight.SemiBold)
        }
    }
}

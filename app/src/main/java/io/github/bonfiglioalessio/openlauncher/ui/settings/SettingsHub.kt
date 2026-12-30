package io.github.bonfiglioalessio.openlauncher.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.util.IssueEnvironment
import io.github.bonfiglioalessio.openlauncher.util.PROJECT_PRIVACY_POLICY_URL
import io.github.bonfiglioalessio.openlauncher.util.PROJECT_REPO_URL
import io.github.bonfiglioalessio.openlauncher.util.issueAndroidVersion
import io.github.bonfiglioalessio.openlauncher.util.issueDeviceName
import io.github.bonfiglioalessio.openlauncher.util.issueReportedSettings
import io.github.bonfiglioalessio.openlauncher.util.showToast
import io.github.bonfiglioalessio.openlauncher.util.toBugReportUrl
import io.github.bonfiglioalessio.openlauncher.util.toMarkdown

/**
 * The first page of Settings: the search field, one row per category, then the app's version and
 * links. While [query] is not blank its results take the place of everything under the field.
 */
@Composable
internal fun SettingsHubPage(
    ui: SettingsUi,
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenSetting: (Setting) -> Unit,
) {
    SettingsSearchField(query = query, onQueryChange = onQueryChange)
    Spacer(modifier = Modifier.height(8.dp))
    if (query.isNotBlank()) {
        SettingsSearchResults(query = query, onOpenSetting = onOpenSetting)
        return
    }
    SettingsCategory.entries.forEach { category ->
        SettingsCategoryRow(
            iconRes = category.iconRes,
            title = stringResource(category.titleRes),
            subtitle = stringResource(category.subtitleRes),
            showAttentionDot = category.needsAttention(
                notifAccessMissing = ui.notifAccessMissing,
                accessibilityMissing = ui.accessibilityMissing,
                contactsPermissionMissing = ui.contactsPermissionMissing,
            ),
            onClick = { ui.nav.open(category.page) },
        )
    }
    SettingsFooter(
        homePrefs = ui.homePrefs,
        onOpenSupport = { ui.open(SettingsSheet.Support) },
    )
}

@Composable
private fun SettingsFooter(
    homePrefs: HomePrefs,
    onOpenSupport: () -> Unit,
) {
    val context = LocalContext.current
    val appVersion = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "1.0.0" }
    }
    val language = LocalConfiguration.current.locales[0].toLanguageTag()
    val copiedMessage = stringResource(R.string.settings_environment_copied)
    // Built on tap so the report reflects the settings and language at that moment.
    fun issueEnvironment() = IssueEnvironment(
        appVersion = appVersion,
        device = issueDeviceName(Build.MANUFACTURER, Build.MODEL),
        androidVersion = issueAndroidVersion(Build.VERSION.RELEASE, Build.VERSION.SDK_INT),
        language = language,
        settings = issueReportedSettings(homePrefs),
    )
    fun openUrl(url: String) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
    Spacer(modifier = Modifier.height(28.dp))
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
    Spacer(modifier = Modifier.height(20.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(
                R.string.settings_footer_version,
                stringResource(R.string.app_name),
                appVersion,
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.settings_footer_license),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Surface(
            onClick = onOpenSupport,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_favorite),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.settings_support_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalArrangement = Arrangement.Center,
        ) {
            SettingsFooterLink(stringResource(R.string.settings_footer_repo)) {
                openUrl(PROJECT_REPO_URL)
            }
            SettingsFooterDot()
            SettingsFooterLink(stringResource(R.string.settings_report_issue)) {
                openUrl(issueEnvironment().toBugReportUrl())
            }
            SettingsFooterDot()
            SettingsFooterLink(stringResource(R.string.settings_footer_privacy)) {
                openUrl(PROJECT_PRIVACY_POLICY_URL)
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        SettingsFooterLink(
            text = stringResource(R.string.settings_copy_environment),
            muted = true,
        ) {
            val details = issueEnvironment().toMarkdown()
            context.getSystemService(ClipboardManager::class.java)
                ?.setPrimaryClip(ClipData.newPlainText(copiedMessage, details))
            // Android 13+ confirms clipboard copies itself.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) context.showToast(copiedMessage)
        }
    }
}

@Composable
private fun SettingsFooterLink(
    text: String,
    muted: Boolean = false,
    onClick: () -> Unit,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = if (muted) {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
        },
        textAlign = TextAlign.Center,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
    )
}

@Composable
private fun SettingsFooterDot() {
    Text(
        text = "·",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.padding(vertical = 6.dp),
    )
}

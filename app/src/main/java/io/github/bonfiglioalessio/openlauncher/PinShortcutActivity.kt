package io.github.bonfiglioalessio.openlauncher

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import io.github.bonfiglioalessio.openlauncher.data.model.ShortcutPlacement
import io.github.bonfiglioalessio.openlauncher.data.repository.HomeShortcutRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.PinShortcutResult
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.displayLabel
import io.github.bonfiglioalessio.openlauncher.ui.components.NiagaraBottomSheet
import io.github.bonfiglioalessio.openlauncher.ui.theme.OpenLauncherTheme
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetAccent
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetOnAccent
import io.github.bonfiglioalessio.openlauncher.util.AppFontPreset
import io.github.bonfiglioalessio.openlauncher.util.AppLocale
import io.github.bonfiglioalessio.openlauncher.util.ThemeMode
import io.github.bonfiglioalessio.openlauncher.util.customAppFontVersion
import io.github.bonfiglioalessio.openlauncher.util.resolveAppFontFamily
import io.github.bonfiglioalessio.openlauncher.util.showToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Asks the user to confirm a shortcut an app wants on Home (`ShortcutManager.requestPinShortcut`,
 * delivered by the system as `ACTION_CONFIRM_PIN_SHORTCUT` to the default launcher).
 */
@AndroidEntryPoint
class PinShortcutActivity : ComponentActivity() {

    @Inject lateinit var shortcutRepository: HomeShortcutRepository
    @Inject lateinit var prefsRepository: PrefsRepository

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocale.wrap(base))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val launcherApps = getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        val request = runCatching { launcherApps.getPinItemRequest(intent) }.getOrNull()
        val info = request?.shortcutInfo
        if (
            request == null || info == null || !request.isValid ||
            request.requestType != LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT
        ) {
            finish()
            return
        }
        val shortcutLabel = info.displayLabel().orEmpty()
        val densityDpi = resources.displayMetrics.densityDpi
        val iconSizePx = (48 * resources.displayMetrics.density).toInt()

        setContent {
            val fontScale by prefsRepository.textSizeScale.collectAsState(initial = 1f)
            val appFontPreset by prefsRepository.appFontPreset.collectAsState(initial = AppFontPreset.DEFAULT)
            val appFontVersion by customAppFontVersion.collectAsState()
            val appFontFamily = remember(appFontPreset, appFontVersion) {
                resolveAppFontFamily(applicationContext, appFontPreset)
            }
            val themeMode by prefsRepository.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
            val dynamicColor by prefsRepository.dynamicColor.collectAsState(initial = false)
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }
            val icon by produceState<ImageBitmap?>(initialValue = null) {
                value = withContext(Dispatchers.IO) {
                    runCatching {
                        launcherApps.getShortcutIconDrawable(info, densityDpi)
                            ?.toBitmap(iconSizePx, iconSizePx)
                            ?.asImageBitmap()
                    }.getOrNull()
                }
            }
            val appLabel by produceState(initialValue = info.`package`) {
                value = withContext(Dispatchers.IO) {
                    runCatching {
                        launcherApps.getApplicationInfo(info.`package`, 0, info.userHandle)
                            .loadLabel(packageManager).toString()
                    }.getOrDefault(info.`package`)
                }
            }
            var busy by remember { mutableStateOf(false) }
            OpenLauncherTheme(
                darkTheme = darkTheme,
                dynamicColor = dynamicColor,
                fontScale = fontScale,
                appFontFamily = appFontFamily,
            ) {
                PinShortcutSheet(
                    shortcutLabel = shortcutLabel.ifEmpty { appLabel },
                    appLabel = appLabel,
                    icon = icon,
                    onAdd = { placement ->
                        if (busy) return@PinShortcutSheet
                        busy = true
                        lifecycleScope.launch {
                            val result = shortcutRepository.acceptPinRequest(request, placement)
                            pinResultMessage(this@PinShortcutActivity, result, placement)?.let { showToast(it) }
                            finish()
                        }
                    },
                    onDismiss = { if (!busy) finish() },
                )
            }
        }
    }
}

/** Toast text for the outcome of adding a shortcut. */
fun pinResultMessage(
    context: Context,
    result: PinShortcutResult,
    placement: ShortcutPlacement = ShortcutPlacement.HOME,
): String? = when (result) {
    PinShortcutResult.ADDED -> context.getString(
        if (placement == ShortcutPlacement.DRAWER) R.string.shortcut_added_drawer_toast
        else R.string.shortcut_added_toast,
    )
    PinShortcutResult.REMOVED -> null
    PinShortcutResult.ALREADY_ON_HOME -> context.getString(R.string.shortcut_already_on_home)
    PinShortcutResult.PRIVATE_SPACE -> context.getString(R.string.shortcut_private_space_unsupported)
    PinShortcutResult.FAILED -> context.getString(R.string.shortcut_add_failed)
}

@Composable
private fun PinShortcutSheet(
    shortcutLabel: String,
    appLabel: String,
    icon: ImageBitmap?,
    onAdd: (ShortcutPlacement) -> Unit,
    onDismiss: () -> Unit,
) {
    var placement by remember { mutableStateOf(ShortcutPlacement.HOME) }
    val placementOptions = remember {
        listOf(
            ShortcutPlacement.HOME to R.string.shortcut_pin_place_home,
            ShortcutPlacement.DRAWER to R.string.shortcut_pin_place_drawer,
            ShortcutPlacement.BOTH to R.string.shortcut_pin_place_both,
        )
    }
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
            Text(
                text = stringResource(R.string.shortcut_pin_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(40.dp))
                } else {
                    Spacer(modifier = Modifier.size(40.dp))
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shortcutLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = SheetInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.shortcut_pin_from_app, appLabel),
                        style = MaterialTheme.typography.bodySmall,
                        color = SheetInk.copy(alpha = 0.62f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                placementOptions.forEach { (option, labelRes) ->
                    val selected = placement == option
                    val optionShape = RoundedCornerShape(12.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(optionShape)
                            .background(if (selected) SheetAccent else SheetInk.copy(alpha = 0.08f))
                            .border(
                                width = 1.dp,
                                color = if (selected) SheetAccent else SheetInk.copy(alpha = 0.14f),
                                shape = optionShape,
                            )
                            .clickable { placement = option }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) SheetOnAccent else SheetInk.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(R.string.action_cancel), color = SheetInk.copy(alpha = 0.72f))
                }
                TextButton(onClick = { onAdd(placement) }) {
                    Text(
                        text = stringResource(R.string.action_save),
                        color = SheetInk,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

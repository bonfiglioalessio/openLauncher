package com.ykatchou.ylauncher.ui.settings

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ykatchou.ylauncher.R
import com.ykatchou.ylauncher.data.db.FavoriteDao
import com.ykatchou.ylauncher.data.repository.AppRepository
import com.ykatchou.ylauncher.data.repository.HomePrefs
import com.ykatchou.ylauncher.data.repository.PrefsRepository
import com.ykatchou.ylauncher.service.MediaNotificationListener
import com.ykatchou.ylauncher.ui.components.ClockTimeText
import com.ykatchou.ylauncher.ui.components.LocalIconPackKey
import com.ykatchou.ylauncher.ui.components.NiagaraBottomSheet
import com.ykatchou.ylauncher.ui.home.EditFavoritesSheet
import com.ykatchou.ylauncher.util.BUILTIN_OUTLINE_ICON_PACK
import com.ykatchou.ylauncher.util.BUILTIN_OUTLINE_ICON_PACK_LABEL
import com.ykatchou.ylauncher.util.ClockFontPreset
import com.ykatchou.ylauncher.util.ClockStyle
import com.ykatchou.ylauncher.util.IconPackManager
import com.ykatchou.ylauncher.util.customFontFile
import com.ykatchou.ylauncher.util.importCustomFont
import com.ykatchou.ylauncher.util.openDefaultLauncherSettings
import com.ykatchou.ylauncher.util.resolveClockFontSpec
import com.ykatchou.ylauncher.util.showToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    prefsRepository: PrefsRepository,
    favoriteDao: FavoriteDao,
    appRepository: AppRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val homePrefs by prefsRepository.homePrefs.collectAsState(initial = HomePrefs())
    val favorites by favoriteDao.getAllFavorites().collectAsState(initial = emptyList())
    val appList by appRepository.appList.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    var showEditFavorites by remember { mutableStateOf(false) }
    var showIconPackDialog by remember { mutableStateOf(false) }
    var showClockStyleDialog by remember { mutableStateOf(false) }
    var showClockFontDialog by remember { mutableStateOf(false) }
    var textScaleSlider by remember(homePrefs.textSizeScale) {
        mutableFloatStateOf(homePrefs.textSizeScale)
    }
    var wallpaperDimSlider by remember(homePrefs.wallpaperDimPercent) {
        mutableFloatStateOf(homePrefs.wallpaperDimPercent.toFloat())
    }
    var isNotifAccessEnabled by remember {
        mutableStateOf(MediaNotificationListener.isEnabled(context))
    }
    val installedIconPacks = remember(showIconPackDialog, homePrefs.iconPackPackage) {
        IconPackManager.queryInstalledIconPacks(context.packageManager)
    }
    val selectedPackLabel = remember(homePrefs.iconPackPackage, installedIconPacks) {
        when (val pkg = homePrefs.iconPackPackage) {
            null -> "Predefinito di sistema"
            BUILTIN_OUTLINE_ICON_PACK -> BUILTIN_OUTLINE_ICON_PACK_LABEL
            else -> installedIconPacks.firstOrNull { it.packageName == pkg }?.label ?: pkg
        }
    }
    val selectedClockStyle = remember(homePrefs.clockStyle) {
        ClockStyle.fromId(homePrefs.clockStyle)
    }
    val currentClockFontSpec = remember(homePrefs.clockFontPreset, homePrefs.clockFontCustomName) {
        resolveClockFontSpec(context, homePrefs.clockFontPreset)
    }
    val selectedClockFontLabel = remember(homePrefs.clockFontPreset, homePrefs.clockFontCustomName) {
        val preset = ClockFontPreset.fromId(homePrefs.clockFontPreset)
        if (preset == ClockFontPreset.CUSTOM) {
            homePrefs.clockFontCustomName ?: "Personalizzato"
        } else {
            preset.label
        }
    }
    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = importCustomFont(context, uri)
                res.onSuccess { fileName ->
                    prefsRepository.setClockFont(ClockFontPreset.CUSTOM.id, fileName)
                    context.showToast("Font applicato: $fileName")
                    showClockFontDialog = false
                }.onFailure { err ->
                    context.showToast(err.message ?: "File font non valido (.ttf / .otf)")
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isNotifAccessEnabled = MediaNotificationListener.isEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Restore system bars while inside Settings
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = "Indietro",
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Impostazioni",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            SectionHeader("Preferiti")
            SettingsAction(
                title = "Gestisci e riordina preferiti",
                subtitle = "${favorites.size} app in Home",
                onClick = { showEditFavorites = true },
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            SectionHeader("Aspetto")

            SettingsToggle(
                title = "Nascondi barra di stato in Home",
                subtitle = "Schermo intero senza orologio e icone di sistema",
                checked = homePrefs.hideStatusBar,
                onCheckedChange = { scope.launch { prefsRepository.setHideStatusBar(it) } },
            )
            SettingsToggle(
                title = "Nascondi barra di navigazione in Home",
                subtitle = "Rende invisibile la barra inferiore in Home",
                checked = homePrefs.hideNavBar,
                onCheckedChange = { scope.launch { prefsRepository.setHideNavBar(it) } },
            )
            SettingsToggle(
                title = "Modalità mano sinistra",
                subtitle = "Sposta la barra alfabetica sul bordo sinistro",
                checked = homePrefs.leftHandMode,
                onCheckedChange = { scope.launch { prefsRepository.setLeftHandMode(it) } },
            )
            SettingsToggle(
                title = "Widget media in Home",
                subtitle = "Mostra Spotify e i controlli media quando in riproduzione",
                checked = homePrefs.showMediaWidget,
                onCheckedChange = { scope.launch { prefsRepository.setShowMediaWidget(it) } },
            )
            SettingsToggle(
                title = "Badge notifiche sui preferiti",
                subtitle = "Mostra solo il numero di notifiche (es. 1) senza testo per privacy",
                checked = homePrefs.showNotificationPreviews,
                onCheckedChange = { scope.launch { prefsRepository.setShowNotificationPreviews(it) } },
            )
            SettingsToggle(
                title = "Barra \"Chiedi a Gemini\" in Home",
                subtitle = "Mostra la pillola rapida in basso per aprire Gemini o la voce",
                checked = homePrefs.showGeminiBar,
                onCheckedChange = { scope.launch { prefsRepository.setShowGeminiBar(it) } },
            )
            if ((homePrefs.showMediaWidget || homePrefs.showNotificationPreviews) && !isNotifAccessEnabled) {
                SettingsAction(
                    title = "Abilita accesso notifiche",
                    subtitle = "Necessario per leggere Spotify e i badge notifiche in Home",
                    onClick = { MediaNotificationListener.openSettings(context) },
                )
            }
            SettingsAction(
                title = "Pacchetto icone",
                subtitle = selectedPackLabel,
                onClick = { showIconPackDialog = true },
            )
            SettingsAction(
                title = "Stile orologio",
                subtitle = selectedClockStyle.label,
                onClick = { showClockStyleDialog = true },
            )
            SettingsAction(
                title = "Font orologio",
                subtitle = selectedClockFontLabel,
                onClick = { showClockFontDialog = true },
            )

            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Dimensione testo",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = "${(textScaleSlider * 100).roundToInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Slider(
                    value = textScaleSlider,
                    onValueChange = { textScaleSlider = it },
                    onValueChangeFinished = {
                        scope.launch {
                            prefsRepository.setTextSizeScale((textScaleSlider * 100).roundToInt())
                        }
                    },
                    valueRange = 0.85f..1.30f,
                    steps = 8,
                )
            }

            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)) {
                val dimRounded = wallpaperDimSlider.roundToInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Oscura sfondo",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = if (dimRounded == 0) "Off" else "$dimRounded%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "Aggiunge un velo scuro sopra lo sfondo per migliorare la leggibilità",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = wallpaperDimSlider,
                    onValueChange = { wallpaperDimSlider = it },
                    onValueChangeFinished = {
                        scope.launch {
                            prefsRepository.setWallpaperDimPercent(wallpaperDimSlider.roundToInt())
                        }
                    },
                    valueRange = 0f..70f,
                    steps = 13,
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            SectionHeader("Sistema")
            SettingsAction(
                title = "Imposta come launcher predefinito",
                subtitle = "Scegli OpenLauncher come schermata Home di sistema",
                onClick = { context.openDefaultLauncherSettings() },
            )
        }
    }

    if (showEditFavorites) {
        NiagaraBottomSheet(
            onDismiss = { showEditFavorites = false },
            sheetGesturesEnabled = false,
        ) {
            CompositionLocalProvider(LocalIconPackKey provides homePrefs.iconPackPackage) {
                EditFavoritesSheet(
                    favorites = favorites,
                    resolveApp = { fav ->
                        val serial = fav.userHandleString.toLongOrNull() ?: 0L
                        appList.firstOrNull {
                            it.packageName == fav.packageName && it.userSerialNumber == serial
                        } ?: appList.firstOrNull { it.packageName == fav.packageName }
                    },
                    onSave = { reordered ->
                        scope.launch(Dispatchers.IO) {
                            favoriteDao.replaceAll(reordered)
                        }
                        showEditFavorites = false
                    },
                    onDismiss = { showEditFavorites = false },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showIconPackDialog) {
        NiagaraBottomSheet(onDismiss = { showIconPackDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 6.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Pacchetto icone",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(10.dp))
                PickerOptionRow(
                    title = "Predefinito di sistema",
                    selected = homePrefs.iconPackPackage == null,
                    onClick = {
                        scope.launch { prefsRepository.setIconPackPackage(null) }
                        showIconPackDialog = false
                    },
                )
                PickerOptionRow(
                    title = BUILTIN_OUTLINE_ICON_PACK_LABEL,
                    subtitle = "Icone minimaliste bianche a contorno",
                    selected = homePrefs.iconPackPackage == BUILTIN_OUTLINE_ICON_PACK,
                    onClick = {
                        scope.launch { prefsRepository.setIconPackPackage(BUILTIN_OUTLINE_ICON_PACK) }
                        showIconPackDialog = false
                    },
                )
                if (installedIconPacks.isEmpty()) {
                    Text(
                        text = "Puoi anche installare icon pack esterni compatibili (Nova/ADW/Apex).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.62f),
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                } else {
                    installedIconPacks.forEach { pack ->
                        PickerOptionRow(
                            title = pack.label,
                            selected = homePrefs.iconPackPackage == pack.packageName,
                            onClick = {
                                scope.launch { prefsRepository.setIconPackPackage(pack.packageName) }
                                showIconPackDialog = false
                            },
                        )
                    }
                }
            }
        }
    }

    if (showClockStyleDialog) {
        NiagaraBottomSheet(onDismiss = { showClockStyleDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 6.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Stile orologio",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(10.dp))
                ClockStyle.entries.forEach { style ->
                    PickerOptionRow(
                        title = style.label,
                        subtitle = style.subtitle,
                        selected = homePrefs.clockStyle == style.id,
                        trailingContent = {
                            ClockTimeText(
                                hours = "12",
                                minutes = "39",
                                fontSpec = currentClockFontSpec,
                                style = style,
                                scale = 0.36f,
                            )
                        },
                        onClick = {
                            scope.launch { prefsRepository.setClockStyle(style.id) }
                            showClockStyleDialog = false
                        },
                    )
                }
            }
        }
    }

    if (showClockFontDialog) {
        val hasImportedCustom = remember(showClockFontDialog, homePrefs.clockFontCustomName) {
            customFontFile(context).isFile
        }
        NiagaraBottomSheet(onDismiss = { showClockFontDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 6.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Font orologio",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(10.dp))
                ClockFontPreset.entries
                    .filterNot { it == ClockFontPreset.CUSTOM }
                    .forEach { preset ->
                        val previewSpec = remember(preset) {
                            resolveClockFontSpec(context, preset.id)
                        }
                        PickerOptionRow(
                            title = preset.label,
                            selected = homePrefs.clockFontPreset == preset.id,
                            trailingContent = {
                                ClockTimeText(
                                    hours = "12",
                                    minutes = "39",
                                    fontSpec = previewSpec,
                                    style = selectedClockStyle,
                                    scale = 0.36f,
                                )
                            },
                            onClick = {
                                scope.launch { prefsRepository.setClockFont(preset.id) }
                                showClockFontDialog = false
                            },
                        )
                    }
                if (hasImportedCustom) {
                    val customPreviewSpec = remember(homePrefs.clockFontCustomName) {
                        resolveClockFontSpec(context, ClockFontPreset.CUSTOM.id)
                    }
                    PickerOptionRow(
                        title = "Personalizzato (${homePrefs.clockFontCustomName ?: "font.ttf"})",
                        selected = homePrefs.clockFontPreset == ClockFontPreset.CUSTOM.id,
                        trailingContent = {
                            ClockTimeText(
                                hours = "12",
                                minutes = "39",
                                fontSpec = customPreviewSpec,
                                style = selectedClockStyle,
                                scale = 0.36f,
                            )
                        },
                        onClick = {
                            scope.launch {
                                prefsRepository.setClockFont(
                                    ClockFontPreset.CUSTOM.id,
                                    homePrefs.clockFontCustomName,
                                )
                            }
                            showClockFontDialog = false
                        },
                    )
                }
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.10f),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                Text(
                    text = "Importa .ttf / .otf",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            fontPickerLauncher.launch(
                                arrayOf("font/*", "application/octet-stream", "*/*"),
                            )
                        }
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun PickerOptionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    subtitle: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = Color.White,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.62f),
                )
            }
        }
        if (trailingContent != null) {
            trailingContent()
            Spacer(modifier = Modifier.width(12.dp))
        }
        Text(
            text = if (selected) "✓" else "",
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    )
}

@Composable
private fun SettingsToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsAction(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

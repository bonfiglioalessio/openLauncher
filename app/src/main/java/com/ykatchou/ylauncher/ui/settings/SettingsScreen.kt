package com.ykatchou.ylauncher.ui.settings

import android.app.Activity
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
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
import com.ykatchou.ylauncher.ui.home.EditFavoritesSheet
import com.ykatchou.ylauncher.util.openDefaultLauncherSettings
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
    var textScaleSlider by remember(homePrefs.textSizeScale) {
        mutableFloatStateOf(homePrefs.textSizeScale)
    }
    var isNotifAccessEnabled by remember {
        mutableStateOf(MediaNotificationListener.isEnabled(context))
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
            if (homePrefs.showMediaWidget && !isNotifAccessEnabled) {
                SettingsAction(
                    title = "Abilita accesso notifiche per il player",
                    subtitle = "Necessario per leggere Spotify e altri player attivi",
                    onClick = { MediaNotificationListener.openSettings(context) },
                )
            }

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
        Dialog(onDismissRequest = { showEditFavorites = false }) {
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

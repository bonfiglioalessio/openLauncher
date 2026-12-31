package io.github.bonfiglioalessio.openlauncher

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.bonfiglioalessio.openlauncher.data.model.StoredHomeWidget
import io.github.bonfiglioalessio.openlauncher.data.model.StoredOverlayWidget
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetOverlayHeight
import io.github.bonfiglioalessio.openlauncher.data.repository.AppRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.HomeFolderRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.HomeShortcutRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.RootUiPrefs
import io.github.bonfiglioalessio.openlauncher.data.widget.HomeWidgetHostManager
import io.github.bonfiglioalessio.openlauncher.data.widget.PendingWidgetOp
import io.github.bonfiglioalessio.openlauncher.data.widget.REQUEST_CONFIGURE_WIDGET
import io.github.bonfiglioalessio.openlauncher.data.widget.WidgetProviderItem
import io.github.bonfiglioalessio.openlauncher.data.widget.WidgetTarget
import io.github.bonfiglioalessio.openlauncher.data.widget.canStartAddOverlayWidget
import io.github.bonfiglioalessio.openlauncher.data.widget.canStartAddWidget
import io.github.bonfiglioalessio.openlauncher.ui.components.LocalAppLocale
import io.github.bonfiglioalessio.openlauncher.ui.home.HomeScreen
import io.github.bonfiglioalessio.openlauncher.data.model.WallpaperBlurMode
import io.github.bonfiglioalessio.openlauncher.ui.home.WallpaperBlurHost
import io.github.bonfiglioalessio.openlauncher.ui.home.resolveAllowHomeRotation
import io.github.bonfiglioalessio.openlauncher.ui.home.rotationLockIsEnforced
import io.github.bonfiglioalessio.openlauncher.ui.settings.SETTINGS_FOCUS_ARG
import io.github.bonfiglioalessio.openlauncher.ui.settings.SETTINGS_ROUTE
import io.github.bonfiglioalessio.openlauncher.ui.settings.Setting
import io.github.bonfiglioalessio.openlauncher.ui.settings.SettingsScreen
import io.github.bonfiglioalessio.openlauncher.ui.settings.openSettingsOn
import io.github.bonfiglioalessio.openlauncher.ui.settings.settingsRoute
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalWallpaperBlur
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalWallpaperColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalWallpaperBlurRequests
import io.github.bonfiglioalessio.openlauncher.ui.theme.OpenLauncherTheme
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperBlurRequests
import io.github.bonfiglioalessio.openlauncher.ui.theme.rememberWallpaperBlurState
import io.github.bonfiglioalessio.openlauncher.util.AppFontPreset
import io.github.bonfiglioalessio.openlauncher.util.AppLocale
import io.github.bonfiglioalessio.openlauncher.util.HomeIconTransitionHost
import io.github.bonfiglioalessio.openlauncher.util.LocalIconTransitionHost
import io.github.bonfiglioalessio.openlauncher.util.ShortcutConfigItem
import io.github.bonfiglioalessio.openlauncher.util.customAppFontVersion
import io.github.bonfiglioalessio.openlauncher.util.rememberEffectiveWallpaperDimPercent
import io.github.bonfiglioalessio.openlauncher.util.resolveAppFontFamily
import io.github.bonfiglioalessio.openlauncher.util.showToast
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import androidx.compose.foundation.isSystemInDarkTheme
import io.github.bonfiglioalessio.openlauncher.util.ThemeMode
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeDarkText
import io.github.bonfiglioalessio.openlauncher.util.rememberWallpaperLook
import io.github.bonfiglioalessio.openlauncher.util.shouldUseDarkHomeText
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

interface WidgetActionController {
    fun addWidget(item: WidgetProviderItem)
    fun addFolderWidget(folderId: Long, item: WidgetProviderItem)
    fun addOverlayWidget(item: WidgetProviderItem)
    fun reconfigureWidget(appWidgetId: Int)
}

val LocalWidgetActionController = staticCompositionLocalOf<WidgetActionController?> { null }

/** Opens an app's shortcut creation screen and puts the shortcut it returns on Home. */
fun interface ShortcutActionController {
    fun createShortcut(item: ShortcutConfigItem)
}

val LocalShortcutActionController = staticCompositionLocalOf<ShortcutActionController?> { null }

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var appRepository: AppRepository
    @Inject lateinit var prefsRepository: PrefsRepository
    @Inject lateinit var widgetHostManager: HomeWidgetHostManager
    @Inject lateinit var shortcutRepository: HomeShortcutRepository
    @Inject lateinit var homeFolderRepository: HomeFolderRepository

    companion object {
        const val EXTRA_OPEN_SETTINGS = "open_settings"
        const val EXTRA_OPEN_STANDBY_SETTINGS = "open_standby_settings"

        /** Set on the Home destination by Settings to have it show the Widgets page. */
        private const val OPEN_WIDGETS_PAGE_KEY = "open_widgets_page"

        private val _homePressed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val homePressed = _homePressed.asSharedFlow()

        // State, not an event: the request can arrive before the NavHost collects it.
        private val pendingStandbySettings = MutableStateFlow(false)
    }

    @Volatile
    private var currentWidgetCount: Int = 0

    @Volatile
    private var currentOverlayWidgetCount: Int = 0

    private lateinit var iconTransitionHost: HomeIconTransitionHost

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val pending = widgetHostManager.pendingOp as? PendingWidgetOp.AddBind ?: return@registerForActivityResult
        if (result.resultCode == RESULT_OK) {
            val boundId = result.data
                ?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pending.appWidgetId)
                ?: pending.appWidgetId
            proceedAfterBind(
                appWidgetId = boundId,
                pkg = pending.info.provider.packageName,
                userSerial = pending.userSerialNumber,
                target = pending.target,
            )
            if (widgetHostManager.pendingOp is PendingWidgetOp.AddBind) {
                widgetHostManager.consumePendingOp()
            }
        } else {
            widgetHostManager.consumePendingOp()
            widgetHostManager.deleteAppWidgetId(pending.appWidgetId)
        }
    }

    private val createShortcutLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode != RESULT_OK) return@registerForActivityResult
        val launcherApps = getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        val request = result.data?.let { data ->
            runCatching { launcherApps.getPinItemRequest(data) }.getOrNull()
        }
        if (request == null) {
            showToast(getString(R.string.shortcut_add_failed))
            return@registerForActivityResult
        }
        lifecycleScope.launch {
            val outcome = shortcutRepository.acceptPinRequest(request)
            pinResultMessage(this@MainActivity, outcome)?.let { showToast(it) }
        }
    }

    private fun startCreateShortcutFlow(item: ShortcutConfigItem) {
        val launcherApps = getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        val sender = runCatching { launcherApps.getShortcutConfigActivityIntent(item.activityInfo) }.getOrNull()
        if (sender == null) {
            showToast(getString(R.string.shortcut_add_failed))
            return
        }
        runCatching { createShortcutLauncher.launch(IntentSenderRequest.Builder(sender).build()) }
            .onFailure { showToast(getString(R.string.shortcut_add_failed)) }
    }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocale.wrap(base))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Start scanning installed apps in parallel with Compose initialization.
        lifecycleScope.launch(Dispatchers.IO) {
            appRepository.refreshAppsIfStale()
        }
        iconTransitionHost = HomeIconTransitionHost(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            val rootUiPrefs by prefsRepository.rootUiPrefs.collectAsState(initial = RootUiPrefs())
            val configuration = LocalConfiguration.current
            val allowRotation = resolveAllowHomeRotation(
                rootUiPrefs.allowHomeRotation,
                configuration.smallestScreenWidthDp,
            )
            val lockPortrait = rotationLockIsEnforced(configuration.smallestScreenWidthDp) && !allowRotation
            LaunchedEffect(lockPortrait, configuration.smallestScreenWidthDp) {
                requestedOrientation = if (lockPortrait) {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }
            SideEffect {
                currentWidgetCount = rootUiPrefs.homeWidgetCount
                currentOverlayWidgetCount = rootUiPrefs.overlayWidgetCount
            }
            val fontScale = rootUiPrefs.fontScale
            val appFontPreset = rootUiPrefs.appFontPreset
            val appFontVersion by customAppFontVersion.collectAsState()
            val appFontFamily = remember(appFontPreset, appFontVersion) {
                resolveAppFontFamily(applicationContext, appFontPreset)
            }
            val themeMode = rootUiPrefs.themeMode
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }
            val wallpaperDimPercent = rememberEffectiveWallpaperDimPercent(
                baseDimPercent = rootUiPrefs.wallpaperDimPercent,
                nightDimEnabled = rootUiPrefs.wallpaperNightDimEnabled,
                nightDimPercent = rootUiPrefs.wallpaperNightDimPercent,
                startMinutes = rootUiPrefs.wallpaperNightDimStartMinutes,
                endMinutes = rootUiPrefs.wallpaperNightDimEndMinutes,
            )
            val wallpaperLook = rememberWallpaperLook()
            val lightWallpaper = wallpaperLook.supportsDarkText
            val homeDarkText = shouldUseDarkHomeText(
                wallpaperSupportsDarkText = lightWallpaper,
                wallpaperDimPercent = wallpaperDimPercent,
            )
            val widgetController = remember(this) {
                object : WidgetActionController {
                    override fun addWidget(item: WidgetProviderItem) {
                        startAddWidgetFlow(item, WidgetTarget.HomeCarousel)
                    }

                    override fun addFolderWidget(folderId: Long, item: WidgetProviderItem) {
                        startAddWidgetFlow(item, WidgetTarget.Folder(folderId))
                    }

                    override fun addOverlayWidget(item: WidgetProviderItem) {
                        startAddWidgetFlow(
                            item,
                            WidgetTarget.Overlay(WidgetOverlayHeight.defaultForMinHeightDp(item.minHeightDp)),
                        )
                    }

                    override fun reconfigureWidget(appWidgetId: Int) {
                        startReconfigureWidgetFlow(appWidgetId)
                    }
                }
            }
            val shortcutController = remember(this) {
                ShortcutActionController { item -> startCreateShortcutFlow(item) }
            }
            val appLocale = remember { AppLocale.uiLocale(this) }
            val wallpaperBlur = rememberWallpaperBlurState(
                mode = rootUiPrefs.wallpaperBlurMode,
                level = rootUiPrefs.wallpaperBlurLevel,
            )
            val wallpaperBlurRequests = remember { WallpaperBlurRequests() }
            OpenLauncherTheme(
                darkTheme = darkTheme,
                dynamicColor = rootUiPrefs.dynamicColor,
                glassControls = rootUiPrefs.glassControls,
                lightWallpaper = homeDarkText,
                frostedHome = wallpaperBlur.mode == WallpaperBlurMode.ALWAYS,
                fontScale = fontScale,
                appFontFamily = appFontFamily,
            ) {
                CompositionLocalProvider(
                    LocalWidgetActionController provides widgetController,
                    LocalShortcutActionController provides shortcutController,
                    LocalHomeDarkText provides homeDarkText,
                    LocalWallpaperColor provides wallpaperLook.primaryColor,
                    LocalWallpaperBlur provides wallpaperBlur,
                    LocalWallpaperBlurRequests provides wallpaperBlurRequests,
                    LocalAppLocale provides appLocale,
                    LocalIconTransitionHost provides iconTransitionHost,
                ) {
                    val navController = rememberNavController()

                    LaunchedEffect(Unit) {
                        if (intent.getBooleanExtra(EXTRA_OPEN_STANDBY_SETTINGS, false)) {
                            intent.removeExtra(EXTRA_OPEN_STANDBY_SETTINGS)
                            navController.openSettingsOn(Setting.STANDBY_SCREENSAVER)
                        } else if (intent.getBooleanExtra(EXTRA_OPEN_SETTINGS, false)) {
                            intent.removeExtra(EXTRA_OPEN_SETTINGS)
                            navController.navigate(settingsRoute())
                        }
                        launch {
                            pendingStandbySettings.collect { pending ->
                                if (!pending) return@collect
                                pendingStandbySettings.value = false
                                navController.openSettingsOn(Setting.STANDBY_SCREENSAVER)
                            }
                        }
                        homePressed.collect {
                            if (navController.currentDestination?.route != "home") {
                                navController.popBackStack("home", inclusive = false)
                            }
                        }
                    }

                    WallpaperBlurHost(wallpaperBlurRequests)

                    NavHost(
                        navController = navController,
                        startDestination = "home",
                    ) {
                        composable("home") { entry ->
                            BackHandler { }
                            val openWidgetsPage by entry.savedStateHandle
                                .getStateFlow(OPEN_WIDGETS_PAGE_KEY, false)
                                .collectAsStateWithLifecycle()
                            HomeScreen(
                                onNavigateToSettings = { setting ->
                                    navController.navigate(settingsRoute(setting))
                                },
                                openWidgetsPage = openWidgetsPage,
                                onWidgetsPageOpened = {
                                    entry.savedStateHandle[OPEN_WIDGETS_PAGE_KEY] = false
                                },
                            )
                        }
                        composable(
                            route = SETTINGS_ROUTE,
                            arguments = listOf(
                                navArgument(SETTINGS_FOCUS_ARG) {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                },
                            ),
                        ) { entry ->
                            SettingsScreen(
                                // Home's wallpaper dim is not under Settings: the wallpaper itself counts.
                                lightWallpaper = lightWallpaper,
                                focusId = entry.arguments?.getString(SETTINGS_FOCUS_ARG),
                                onBack = { navController.popBackStack() },
                                onOpenWidgetsPage = {
                                    navController.getBackStackEntry("home")
                                        .savedStateHandle[OPEN_WIDGETS_PAGE_KEY] = true
                                    navController.popBackStack("home", inclusive = false)
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        widgetHostManager.startListening()
    }

    override fun onStop() {
        widgetHostManager.stopListening()
        super.onStop()
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_CONFIGURE_WIDGET) return
        val pending = widgetHostManager.pendingOp ?: return
        when (pending) {
            is PendingWidgetOp.AddConfigure -> {
                if (resultCode == RESULT_OK) {
                    persistBoundWidget(
                        appWidgetId = pending.appWidgetId,
                        pkg = pending.info.provider.packageName,
                        userSerial = pending.userSerialNumber,
                        target = pending.target,
                    )
                    widgetHostManager.consumePendingOp()
                } else {
                    widgetHostManager.consumePendingOp()
                    widgetHostManager.deleteAppWidgetId(pending.appWidgetId)
                }
            }
            is PendingWidgetOp.Reconfigure -> {
                widgetHostManager.consumePendingOp()
            }
            is PendingWidgetOp.AddBind -> {
                widgetHostManager.consumePendingOp()
                widgetHostManager.deleteAppWidgetId(pending.appWidgetId)
            }
        }
    }

    private fun startAddWidgetFlow(
        item: WidgetProviderItem,
        target: WidgetTarget,
    ) {
        val allowed = when (target) {
            WidgetTarget.HomeCarousel -> canStartAddWidget(widgetHostManager.pendingOp != null, currentWidgetCount)
            is WidgetTarget.Folder -> widgetHostManager.pendingOp == null
            is WidgetTarget.Overlay -> canStartAddOverlayWidget(
                widgetHostManager.pendingOp != null,
                currentOverlayWidgetCount,
            )
        }
        if (!allowed) return
        val id = widgetHostManager.allocateAppWidgetId()
        val info = item.providerInfo
        if (widgetHostManager.bindAppWidgetIdIfAllowed(id, info)) {
            proceedAfterBind(
                appWidgetId = id,
                pkg = item.provider.packageName,
                userSerial = item.userSerialNumber,
                target = target,
            )
        } else {
            widgetHostManager.setPendingOp(
                PendingWidgetOp.AddBind(
                    appWidgetId = id,
                    info = info,
                    userSerialNumber = item.userSerialNumber,
                    target = target,
                )
            )
            runCatching {
                bindWidgetLauncher.launch(widgetHostManager.createBindIntent(id, info))
            }.onFailure {
                widgetHostManager.consumePendingOp()
                widgetHostManager.deleteAppWidgetId(id)
            }
        }
    }

    private fun proceedAfterBind(
        appWidgetId: Int,
        pkg: String,
        userSerial: Long,
        target: WidgetTarget,
    ) {
        val boundInfo = widgetHostManager.getAppWidgetInfo(appWidgetId)
        if (boundInfo == null) {
            widgetHostManager.consumePendingOp()
            widgetHostManager.deleteAppWidgetId(appWidgetId)
            return
        }
        if (widgetHostManager.needsConfiguration(boundInfo)) {
            widgetHostManager.setPendingOp(
                PendingWidgetOp.AddConfigure(
                    appWidgetId = appWidgetId,
                    info = boundInfo,
                    userSerialNumber = userSerial,
                    target = target,
                )
            )
            val launched = widgetHostManager.startConfigureActivity(this, appWidgetId)
            if (!launched) {
                widgetHostManager.consumePendingOp()
                widgetHostManager.deleteAppWidgetId(appWidgetId)
            }
        } else {
            persistBoundWidget(
                appWidgetId = appWidgetId,
                pkg = pkg,
                userSerial = userSerial,
                target = target,
            )
        }
    }

    private fun startReconfigureWidgetFlow(appWidgetId: Int) {
        if (widgetHostManager.pendingOp != null) return
        val info = widgetHostManager.getAppWidgetInfo(appWidgetId) ?: return
        if (!widgetHostManager.isReconfigurable(info)) return
        widgetHostManager.setPendingOp(PendingWidgetOp.Reconfigure(appWidgetId))
        val launched = widgetHostManager.startConfigureActivity(this, appWidgetId)
        if (!launched) {
            widgetHostManager.consumePendingOp()
        }
    }

    private fun persistBoundWidget(
        appWidgetId: Int,
        pkg: String,
        userSerial: Long,
        target: WidgetTarget,
    ) {
        widgetHostManager.markPersisting(appWidgetId)
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val widget = StoredHomeWidget(
                    appWidgetId = appWidgetId,
                    packageName = pkg,
                    userSerialNumber = userSerial,
                )
                when (target) {
                    WidgetTarget.HomeCarousel -> {
                        prefsRepository.addHomeWidget(widget)
                    }
                    is WidgetTarget.Overlay -> {
                        prefsRepository.addOverlayWidget(
                            StoredOverlayWidget(
                                appWidgetId = appWidgetId,
                                packageName = pkg,
                                userSerialNumber = userSerial,
                                height = target.defaultHeight,
                            )
                        )
                    }
                    is WidgetTarget.Folder -> {
                        val res = homeFolderRepository.setFolderWidget(target.folderId, widget)
                        if (!res.applied) {
                            widgetHostManager.deleteAppWidgetId(appWidgetId)
                        } else if (res.previousWidgetId != null) {
                            widgetHostManager.deleteAppWidgetId(res.previousWidgetId)
                        }
                    }
                }
            } finally {
                withContext(NonCancellable) {
                    widgetHostManager.clearPersisting(appWidgetId)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_STANDBY_SETTINGS, false)) {
            intent.removeExtra(EXTRA_OPEN_STANDBY_SETTINGS)
            pendingStandbySettings.value = true
            return
        }
        if (::iconTransitionHost.isInitialized) {
            iconTransitionHost.onHomeIntent(intent)
        }
        _homePressed.tryEmit(Unit)
    }

    override fun onDestroy() {
        if (::iconTransitionHost.isInitialized) {
            iconTransitionHost.release()
        }
        super.onDestroy()
    }
}

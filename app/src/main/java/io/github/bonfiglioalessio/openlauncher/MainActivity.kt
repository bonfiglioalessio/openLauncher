package io.github.bonfiglioalessio.openlauncher

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.bonfiglioalessio.openlauncher.data.db.FavoriteDao
import io.github.bonfiglioalessio.openlauncher.data.model.StoredHomeWidget
import io.github.bonfiglioalessio.openlauncher.data.repository.AppRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.data.widget.HomeWidgetHostManager
import io.github.bonfiglioalessio.openlauncher.data.widget.PendingWidgetOp
import io.github.bonfiglioalessio.openlauncher.data.widget.REQUEST_CONFIGURE_WIDGET
import io.github.bonfiglioalessio.openlauncher.data.widget.WidgetProviderItem
import io.github.bonfiglioalessio.openlauncher.ui.home.HomeScreen
import io.github.bonfiglioalessio.openlauncher.ui.settings.SettingsScreen
import io.github.bonfiglioalessio.openlauncher.ui.theme.OpenLauncherTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

interface WidgetActionController {
    fun addWidget(item: WidgetProviderItem)
    fun reconfigureWidget(appWidgetId: Int)
}

val LocalWidgetActionController = staticCompositionLocalOf<WidgetActionController?> { null }

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var appRepository: AppRepository
    @Inject lateinit var prefsRepository: PrefsRepository
    @Inject lateinit var favoriteDao: FavoriteDao
    @Inject lateinit var widgetHostManager: HomeWidgetHostManager

    companion object {
        private val _homePressed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val homePressed = _homePressed.asSharedFlow()
    }

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val pending = widgetHostManager.consumePendingOp() as? PendingWidgetOp.AddBind ?: return@registerForActivityResult
        if (result.resultCode == RESULT_OK) {
            val boundId = result.data
                ?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pending.appWidgetId)
                ?: pending.appWidgetId
            proceedAfterBind(
                appWidgetId = boundId,
                pkg = pending.info.provider.packageName,
                userSerial = pending.userSerialNumber,
            )
        } else {
            widgetHostManager.deleteAppWidgetId(pending.appWidgetId)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            val fontScale by prefsRepository.textSizeScale.collectAsState(initial = 1f)
            val widgetController = remember(this) {
                object : WidgetActionController {
                    override fun addWidget(item: WidgetProviderItem) {
                        startAddWidgetFlow(item)
                    }

                    override fun reconfigureWidget(appWidgetId: Int) {
                        startReconfigureWidgetFlow(appWidgetId)
                    }
                }
            }
            OpenLauncherTheme(fontScale = fontScale) {
                CompositionLocalProvider(LocalWidgetActionController provides widgetController) {
                    val navController = rememberNavController()

                    LaunchedEffect(Unit) {
                        homePressed.collect {
                            if (navController.currentDestination?.route != "home") {
                                navController.popBackStack("home", inclusive = false)
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = "home",
                    ) {
                        composable("home") {
                            BackHandler { }
                            HomeScreen(
                                onNavigateToSettings = { navController.navigate("settings") },
                            )
                        }
                        composable("settings") {
                            SettingsScreen(
                                prefsRepository = prefsRepository,
                                favoriteDao = favoriteDao,
                                appRepository = appRepository,
                                widgetHostManager = widgetHostManager,
                                onBack = { navController.popBackStack() },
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
        val pending = widgetHostManager.consumePendingOp() ?: return
        when (pending) {
            is PendingWidgetOp.AddConfigure -> {
                if (resultCode == RESULT_OK) {
                    persistBoundWidget(
                        appWidgetId = pending.appWidgetId,
                        pkg = pending.info.provider.packageName,
                        userSerial = pending.userSerialNumber,
                    )
                } else {
                    widgetHostManager.deleteAppWidgetId(pending.appWidgetId)
                }
            }
            is PendingWidgetOp.Reconfigure -> Unit
            is PendingWidgetOp.AddBind -> widgetHostManager.deleteAppWidgetId(pending.appWidgetId)
        }
    }

    private fun startAddWidgetFlow(item: WidgetProviderItem) {
        val id = widgetHostManager.allocateAppWidgetId()
        val info = item.providerInfo
        if (widgetHostManager.bindAppWidgetIdIfAllowed(id, info)) {
            proceedAfterBind(
                appWidgetId = id,
                pkg = item.provider.packageName,
                userSerial = item.userSerialNumber,
            )
        } else {
            widgetHostManager.setPendingOp(
                PendingWidgetOp.AddBind(
                    appWidgetId = id,
                    info = info,
                    userSerialNumber = item.userSerialNumber,
                )
            )
            bindWidgetLauncher.launch(widgetHostManager.createBindIntent(id, info))
        }
    }

    private fun proceedAfterBind(
        appWidgetId: Int,
        pkg: String,
        userSerial: Long,
    ) {
        val boundInfo = widgetHostManager.getAppWidgetInfo(appWidgetId)
        if (boundInfo == null) {
            widgetHostManager.deleteAppWidgetId(appWidgetId)
            return
        }
        if (widgetHostManager.needsConfiguration(boundInfo)) {
            widgetHostManager.setPendingOp(
                PendingWidgetOp.AddConfigure(
                    appWidgetId = appWidgetId,
                    info = boundInfo,
                    userSerialNumber = userSerial,
                )
            )
            val launched = widgetHostManager.startConfigureActivity(this, appWidgetId)
            if (!launched) {
                widgetHostManager.consumePendingOp()
                widgetHostManager.deleteAppWidgetId(appWidgetId)
            }
        } else {
            persistBoundWidget(appWidgetId = appWidgetId, pkg = pkg, userSerial = userSerial)
        }
    }

    private fun startReconfigureWidgetFlow(appWidgetId: Int) {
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
    ) {
        lifecycleScope.launch(Dispatchers.IO) {
            prefsRepository.addHomeWidget(
                StoredHomeWidget(
                    appWidgetId = appWidgetId,
                    packageName = pkg,
                    userSerialNumber = userSerial,
                )
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        _homePressed.tryEmit(Unit)
    }
}

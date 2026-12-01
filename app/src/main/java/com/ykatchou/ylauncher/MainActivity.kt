package com.ykatchou.ylauncher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ykatchou.ylauncher.data.db.FavoriteDao
import com.ykatchou.ylauncher.data.repository.AppRepository
import com.ykatchou.ylauncher.data.repository.PrefsRepository
import com.ykatchou.ylauncher.ui.home.HomeScreen
import com.ykatchou.ylauncher.ui.settings.SettingsScreen
import com.ykatchou.ylauncher.ui.theme.YLauncherTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var appRepository: AppRepository
    @Inject lateinit var prefsRepository: PrefsRepository
    @Inject lateinit var favoriteDao: FavoriteDao

    companion object {
        private val _homePressed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val homePressed = _homePressed.asSharedFlow()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            val fontScale by prefsRepository.textSizeScale.collectAsState(initial = 1f)
            YLauncherTheme(fontScale = fontScale) {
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
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        _homePressed.tryEmit(Unit)
    }
}

package io.github.bonfiglioalessio.openlauncher.ui.settings

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeDarkText
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalSheetColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalWallpaperBlur
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperBlurRequest
import io.github.bonfiglioalessio.openlauncher.ui.theme.textPageVeil
import kotlinx.coroutines.delay

/** Lets the entered page lay out before scrolling it to the row Settings was opened on. */
private const val FOCUS_SCROLL_DELAY_MS = 150L

/** How long the row Settings scrolled to stays tinted. */
private const val HIGHLIGHT_MS = 1_400L

/**
 * The Settings screen. [focusId] is the [Setting.id] it was opened on: Settings then starts on
 * that row's page, scrolled to it, and Back leaves instead of going up to the hub.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    focusId: String? = null,
    lightWallpaper: Boolean = false,
    onOpenWidgetsPage: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val focusSetting = remember(focusId) { Setting.fromId(focusId) }
    val nav = rememberSaveable(focusId, saver = SettingsNavState.Saver) { SettingsNavState(focusSetting) }
    val focus = rememberSettingsFocus(focusSetting)
    val ui = rememberSettingsUi(viewModel, nav, onOpenWidgetsPage = onOpenWidgetsPage)
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current

    // Back leaves a search before it leaves the hub.
    val searching = nav.current == SettingsPage.HUB && searchQuery.isNotEmpty()
    val goBack: () -> Unit = {
        when {
            searching -> searchQuery = ""
            !nav.back() -> onBack()
        }
    }
    BackHandler(enabled = nav.canGoBack || searching, onBack = goBack)
    SettingsSystemBars()

    val currentPage = nav.current
    LaunchedEffect(focus, focus.target, currentPage) {
        if (focus.target?.page == currentPage) {
            delay(FOCUS_SCROLL_DELAY_MS)
            focus.showTarget()
        }
    }
    LaunchedEffect(focus, focus.highlighted) {
        if (focus.highlighted != null) {
            delay(HIGHLIGHT_MS)
            focus.clearHighlight()
        }
    }

    // Dark theme with the wallpaper blur on: the page sits on the blurred wallpaper, like Timeline
    // and the Hub, under a veil dark enough for its text. The light theme keeps its solid fill.
    val wallpaperBlur = LocalWallpaperBlur.current
    val frosted = wallpaperBlur.isOn && !LocalSheetColors.current.isLight
    if (frosted) {
        // Only while this screen is the one on show: on the way out the blur is Home's again.
        val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
        if (lifecycleState.isAtLeast(Lifecycle.State.STARTED)) {
            WallpaperBlurRequest(radiusPx = with(LocalDensity.current) { wallpaperBlur.radiusDp.dp.roundToPx() })
        }
    }
    val background = MaterialTheme.colorScheme.background
    val dimmestText = MaterialTheme.colorScheme.onSurfaceVariant
    val pageColor = remember(frosted, background, dimmestText, lightWallpaper) {
        if (frosted) textPageVeil(background, dimmestText, lightWallpaper) else background
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = pageColor,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                SettingsTopBar(
                    title = stringResource(currentPage.titleRes),
                    onBack = goBack,
                    modifier = Modifier.padding(start = 12.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
                )

                CompositionLocalProvider(LocalSettingsFocus provides focus) {
                    AnimatedContent(
                        targetState = currentPage,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        transitionSpec = {
                            val goingDeeper = targetState.depth > initialState.depth
                            val offsetSpec = tween<IntOffset>(durationMillis = 200)
                            val fadeSpec = tween<Float>(durationMillis = 200)
                            if (goingDeeper) {
                                (slideInHorizontally(offsetSpec) { it / 4 } + fadeIn(fadeSpec)) togetherWith
                                    (slideOutHorizontally(offsetSpec) { -it / 4 } + fadeOut(fadeSpec))
                            } else {
                                (slideInHorizontally(offsetSpec) { -it / 4 } + fadeIn(fadeSpec)) togetherWith
                                    (slideOutHorizontally(offsetSpec) { it / 4 } + fadeOut(fadeSpec))
                            }
                        },
                        label = "settings_page",
                    ) { page ->
                        when (page) {
                            // These two pin a preview above their rows, so they scroll by themselves.
                            SettingsPage.CLOCK -> ClockPage(ui)
                            SettingsPage.STANDBY -> StandbyPage(ui)
                            else -> Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                            ) {
                                when (page) {
                                    SettingsPage.HUB -> SettingsHubPage(
                                        ui = ui,
                                        query = searchQuery,
                                        onQueryChange = { searchQuery = it },
                                        onOpenSetting = { setting ->
                                            keyboard?.hide()
                                            focus.request(setting)
                                            nav.open(setting.page)
                                        },
                                    )
                                    SettingsPage.APPEARANCE -> AppearancePage(ui)
                                    SettingsPage.HOME -> HomePage(ui)
                                    SettingsPage.GESTURES -> GesturesPage(ui)
                                    SettingsPage.APP_LIST -> AppListPage(ui)
                                    SettingsPage.SEARCH -> SearchPage(ui)
                                    SettingsPage.NOTIFICATIONS -> NotificationsPage(ui)
                                    SettingsPage.SYSTEM_AND_BACKUP -> SystemAndBackupPage(ui)
                                    SettingsPage.CLOCK,
                                    SettingsPage.STANDBY,
                                    -> Unit
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    SettingsSheetsHost(ui)
}

/**
 * Shows the system bars while Settings is open, with icons that contrast with its themed
 * background; on leave, hands back Home's wallpaper-driven icon color.
 */
@Composable
private fun SettingsSystemBars() {
    val context = LocalContext.current
    val view = LocalView.current
    val lightSettingsBackground = LocalSheetColors.current.isLight
    val homeDarkText = LocalHomeDarkText.current
    DisposableEffect(lightSettingsBackground, homeDarkText) {
        val window = (context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.show(WindowInsetsCompat.Type.systemBars())
        controller?.isAppearanceLightStatusBars = lightSettingsBackground
        controller?.isAppearanceLightNavigationBars = lightSettingsBackground
        onDispose {
            controller?.isAppearanceLightStatusBars = homeDarkText
            controller?.isAppearanceLightNavigationBars = homeDarkText
        }
    }
}

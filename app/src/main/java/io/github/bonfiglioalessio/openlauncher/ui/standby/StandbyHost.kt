package io.github.bonfiglioalessio.openlauncher.ui.standby

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.bonfiglioalessio.openlauncher.data.calendar.CalendarRepository
import io.github.bonfiglioalessio.openlauncher.data.db.TodoTaskDao
import io.github.bonfiglioalessio.openlauncher.data.media.MediaPlaybackMonitor
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.RootUiPrefs
import io.github.bonfiglioalessio.openlauncher.ui.components.LocalAppLocale
import io.github.bonfiglioalessio.openlauncher.ui.theme.OpenLauncherTheme
import io.github.bonfiglioalessio.openlauncher.util.ScheduleTime
import io.github.bonfiglioalessio.openlauncher.util.customAppFontVersion
import io.github.bonfiglioalessio.openlauncher.util.resolveAppFontFamily
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private const val DAY_MS = 86_400_000L

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface StandbyEntryPoint {
    fun prefsRepository(): PrefsRepository
    fun calendarRepository(): CalendarRepository
    fun todoTaskDao(): TodoTaskDao
    fun mediaPlaybackMonitor(): MediaPlaybackMonitor
}

@Immutable
private data class StandbyData(
    val rootUiPrefs: RootUiPrefs,
    val homePrefs: HomePrefs,
    val todoTasks: List<TodoTask>,
)

/**
 * Feeds [StandbyScreen] with live data, for both the screen saver and the Settings preview.
 * [watchDeviceLock] runs only while the Timeline must disappear once the phone locks.
 */
@Composable
internal fun StandbyHost(
    uiLocale: Locale,
    isDeviceLocked: Boolean,
    isPreview: Boolean,
    onDismiss: () -> Unit,
    watchDeviceLock: suspend () -> Unit = {},
    onNightModeActiveChanged: (Boolean) -> Unit = {},
) {
    val appContext = LocalContext.current.applicationContext
    val entryPoint = remember(appContext) {
        EntryPointAccessors.fromApplication(appContext, StandbyEntryPoint::class.java)
    }
    val prefsRepository = remember(entryPoint) { entryPoint.prefsRepository() }
    val calendarRepository = remember(entryPoint) { entryPoint.calendarRepository() }
    val todoTaskDao = remember(entryPoint) { entryPoint.todoTaskDao() }
    val mediaPlaybackMonitor = remember(entryPoint) { entryPoint.mediaPlaybackMonitor() }

    val loaded by remember(prefsRepository, todoTaskDao) {
        combine(
            prefsRepository.rootUiPrefs,
            prefsRepository.homePrefs,
            todoTaskDao.observeAll(),
        ) { root, home, tasks -> StandbyData(root, home, tasks) }
    }.collectAsState(initial = null as StandbyData?)
    // Stay black until this loads: defaults would flash a Timeline the user chose to hide.
    val (rootUiPrefs, homePrefs, todoTasks) = loaded ?: return

    val weatherSnapshot by prefsRepository.weatherSnapshot.collectAsState(initial = null)
    val calendarEvents by calendarRepository.events.collectAsState()
    val mediaState by mediaPlaybackMonitor.playbackState.collectAsState()
    val appFontVersion by customAppFontVersion.collectAsState()
    val appFontFamily = remember(rootUiPrefs.appFontPreset, appFontVersion) {
        resolveAppFontFamily(appContext, rootUiPrefs.appFontPreset)
    }
    val scope = rememberCoroutineScope()
    val observerOwner = remember { Any() }

    if (homePrefs.standbyShowTimeline) {
        DisposableEffect(calendarRepository) {
            calendarRepository.acquireObserver(observerOwner)
            onDispose { calendarRepository.releaseObserver(observerOwner) }
        }
        LaunchedEffect(calendarRepository) {
            val todayStart = ScheduleTime.startOfDayMillis(System.currentTimeMillis())
            calendarRepository.ensureWindowCovers(todayStart, todayStart + 2 * DAY_MS)
        }
        if (homePrefs.standbyHideTimelineWhenLocked) {
            LaunchedEffect(Unit) { watchDeviceLock() }
        }
    }
    if (homePrefs.standbyShowMedia) {
        DisposableEffect(mediaPlaybackMonitor) {
            mediaPlaybackMonitor.acquire(observerOwner)
            onDispose { mediaPlaybackMonitor.release(observerOwner) }
        }
    }

    OpenLauncherTheme(
        darkTheme = true,
        dynamicColor = rootUiPrefs.dynamicColor,
        fontScale = rootUiPrefs.fontScale,
        appFontFamily = appFontFamily,
    ) {
        CompositionLocalProvider(LocalAppLocale provides uiLocale) {
            StandbyScreen(
                homePrefs = homePrefs,
                weatherSnapshot = weatherSnapshot,
                todoTasks = todoTasks,
                calendarEvents = calendarEvents,
                mediaState = mediaState,
                isDeviceLocked = isDeviceLocked,
                isPreview = isPreview,
                onDismiss = onDismiss,
                onToggleTask = { task ->
                    // Leaving StandBy right after the tap must not drop the change.
                    scope.launch {
                        withContext(NonCancellable) { todoTaskDao.setDone(task.id, !task.isDone) }
                    }
                },
                onMediaPrevious = mediaPlaybackMonitor::skipToPrevious,
                onMediaTogglePlayPause = mediaPlaybackMonitor::togglePlayPause,
                onMediaNext = mediaPlaybackMonitor::skipToNext,
                onMediaPause = mediaPlaybackMonitor::pause,
                onNightModeActiveChanged = onNightModeActiveChanged,
            )
        }
    }
}

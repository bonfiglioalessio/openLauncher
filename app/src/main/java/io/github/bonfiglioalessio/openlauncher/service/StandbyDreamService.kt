package io.github.bonfiglioalessio.openlauncher.service

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.service.dreams.DreamService
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import io.github.bonfiglioalessio.openlauncher.ui.standby.StandbyHost
import io.github.bonfiglioalessio.openlauncher.util.AppLocale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

/** Android locks a few seconds after the dream starts and sends no broadcast for it. */
private const val LOCK_CHECK_INTERVAL_MS = 1_000L
private const val LOCK_CHECK_COUNT = 60

private class DreamLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private var created = false
    private var destroyed = false

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    fun onCreate() {
        if (created || destroyed) return
        created = true
        savedStateRegistryController.performAttach()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    fun onStart() {
        if (destroyed) return
        if (!created) onCreate()
        if (lifecycleRegistry.currentState == Lifecycle.State.CREATED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        }
    }

    fun onResume() {
        if (destroyed) return
        if (!created) onCreate()
        if (lifecycleRegistry.currentState == Lifecycle.State.CREATED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        }
        if (lifecycleRegistry.currentState == Lifecycle.State.STARTED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
    }

    fun onPause() {
        if (destroyed) return
        if (lifecycleRegistry.currentState == Lifecycle.State.RESUMED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        }
    }

    fun onStop() {
        if (destroyed) return
        if (lifecycleRegistry.currentState == Lifecycle.State.RESUMED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        }
        if (lifecycleRegistry.currentState == Lifecycle.State.STARTED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
    }

    fun onDestroy() {
        if (destroyed || !created) return
        if (lifecycleRegistry.currentState == Lifecycle.State.RESUMED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        }
        if (lifecycleRegistry.currentState == Lifecycle.State.STARTED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        destroyed = true
    }
}

class StandbyDreamService : DreamService() {

    private val dreamLifecycleOwner = DreamLifecycleOwner()
    private val isDeviceLocked = MutableStateFlow(false)
    private var isAttached = false
    private var keyguardReceiverRegistered = false

    private val keyguardReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshKeyguardState()
        }
    }

    override fun onCreate() {
        super.onCreate()
        dreamLifecycleOwner.onCreate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isAttached = true
        isInteractive = true
        isFullscreen = true
        isScreenBright = true
        refreshKeyguardState()

        window?.let { dreamWindow ->
            dreamWindow.setBackgroundDrawable(ColorDrawable(AndroidColor.BLACK))
            WindowCompat.setDecorFitsSystemWindows(dreamWindow, false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                dreamWindow.attributes = dreamWindow.attributes.apply {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                @Suppress("DEPRECATION")
                dreamWindow.attributes = dreamWindow.attributes.apply {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            val insetsController = WindowCompat.getInsetsController(dreamWindow, dreamWindow.decorView)
            insetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
            dreamWindow.decorView.setViewTreeLifecycleOwner(dreamLifecycleOwner)
            dreamWindow.decorView.setViewTreeSavedStateRegistryOwner(dreamLifecycleOwner)
        }

        val wrappedContext = AppLocale.wrap(this)
        val uiLocale = AppLocale.uiLocale(this)
        val composeView = ComposeView(wrappedContext).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(dreamLifecycleOwner)
            setViewTreeSavedStateRegistryOwner(dreamLifecycleOwner)
            setContent {
                val deviceLocked by isDeviceLocked.collectAsState()
                StandbyHost(
                    uiLocale = uiLocale,
                    isDeviceLocked = deviceLocked,
                    isPreview = false,
                    onDismiss = {
                        runCatching { wakeUp() }.onFailure { finish() }
                    },
                    watchDeviceLock = ::watchDeviceLock,
                    onNightModeActiveChanged = { nightActive ->
                        if (isAttached) {
                            isScreenBright = !nightActive
                        }
                    },
                )
            }
        }

        setContentView(composeView)
        dreamLifecycleOwner.onStart()
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        refreshKeyguardState()
        registerKeyguardReceiver()
        dreamLifecycleOwner.onResume()
    }

    override fun onDreamingStopped() {
        unregisterKeyguardReceiver()
        dreamLifecycleOwner.onPause()
        dreamLifecycleOwner.onStop()
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        isAttached = false
        unregisterKeyguardReceiver()
        dreamLifecycleOwner.onDestroy()
        super.onDetachedFromWindow()
    }

    override fun onDestroy() {
        isAttached = false
        unregisterKeyguardReceiver()
        dreamLifecycleOwner.onDestroy()
        super.onDestroy()
    }

    /** Bounded to the first minute; ACTION_TIME_TICK covers longer lock timeouts. */
    private suspend fun watchDeviceLock() {
        repeat(LOCK_CHECK_COUNT) {
            refreshKeyguardState()
            if (isDeviceLocked.value) return
            delay(LOCK_CHECK_INTERVAL_MS)
        }
    }

    private fun refreshKeyguardState() {
        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        isDeviceLocked.value = keyguardManager?.isKeyguardLocked == true
    }

    private fun registerKeyguardReceiver() {
        if (keyguardReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_TIME_TICK)
        }
        ContextCompat.registerReceiver(
            this,
            keyguardReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        keyguardReceiverRegistered = true
    }

    private fun unregisterKeyguardReceiver() {
        if (!keyguardReceiverRegistered) return
        runCatching { unregisterReceiver(keyguardReceiver) }
        keyguardReceiverRegistered = false
    }
}

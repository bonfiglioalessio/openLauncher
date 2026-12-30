package io.github.bonfiglioalessio.openlauncher.data.widget

import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import java.time.Duration

/** Drives real touches through a Compose `verticalScroll` hosting widget views, as the Widgets overlay does. */
@RunWith(RobolectricTestRunner::class)
class WidgetScrollTapTest {
    private val overlayScroll = ScrollState(0)
    private val hosts = mutableListOf<OpenLauncherAppWidgetHostView>()
    private val lists = mutableListOf<ScrollView>()
    private var clicks = 0
    private var downAt = 0L
    private lateinit var activity: ComponentActivity

    @Test
    fun `stationary tap clicks the widget`() {
        setUpOverlay()
        drag(dx = 0f, dy = 0f)
        assertEquals(1, clicks)
    }

    @Test
    fun `vertical drag scrolls the overlay without clicking`() {
        setUpOverlay()
        drag(dx = 0f, dy = -150f)
        assertEquals(0, clicks)
        assertTrue(overlayScroll.value > 0)
    }

    @Test
    fun `sideways drag released on the widget does not click`() {
        setUpOverlay()
        drag(dx = 100f, dy = 0f)
        assertEquals(0, clicks)
    }

    @Test
    fun `flick delivered without MOVE does not click`() {
        setUpOverlay()
        send(MotionEvent.ACTION_DOWN, START_X, START_Y)
        send(MotionEvent.ACTION_UP, START_X, START_Y - 70f)
        idle(300)
        assertEquals(0, clicks)
    }

    @Test
    fun `drag past slop and back does not click`() {
        setUpOverlay()
        send(MotionEvent.ACTION_DOWN, START_X, START_Y)
        send(MotionEvent.ACTION_MOVE, START_X + 60f, START_Y)
        send(MotionEvent.ACTION_MOVE, START_X, START_Y)
        send(MotionEvent.ACTION_UP, START_X, START_Y)
        idle(300)
        assertEquals(0, clicks)
    }

    @Test
    fun `list inside a widget scrolls before the overlay`() {
        setUpOverlay(withList = true)
        drag(dx = 0f, dy = -60f)
        assertTrue(lists.any { it.scrollY > 0 })
        assertEquals(0, overlayScroll.value)
        assertEquals(0, clicks)
    }

    @Test
    fun `list at its edge hands the drag to the overlay`() {
        setUpOverlay(withList = true)
        lists.forEach { it.scrollTo(0, LIST_CONTENT_HEIGHT) }
        drag(dx = 0f, dy = -100f)
        assertTrue(overlayScroll.value > 0)
        assertEquals(0, clicks)
    }

    @Test
    fun `drag on a widget header above its list scrolls the overlay`() {
        setUpOverlay(withList = true)
        val headerTop = IntArray(2).also(hosts[1]::getLocationInWindow)[1]
        drag(dx = 0f, dy = -100f, y = headerTop + HEADER_HEIGHT / 2f)
        assertTrue(overlayScroll.value > 0)
        assertTrue(lists.all { it.scrollY == 0 })
    }

    @Test
    fun `disabled interactions ignore taps but keep the overlay scrollable`() {
        setUpOverlay(withList = true)
        hosts.forEach { it.interactionsEnabled = false }
        drag(dx = 0f, dy = 0f)
        assertEquals(0, clicks)
        drag(dx = 0f, dy = -100f)
        assertTrue(overlayScroll.value > 0)
        assertTrue(lists.all { it.scrollY == 0 })
    }

    private fun setUpOverlay(withList: Boolean = false) {
        activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent {
            Column(Modifier.fillMaxSize().verticalScroll(overlayScroll)) {
                repeat(8) {
                    AndroidView(
                        factory = { ctx ->
                            val host = OpenLauncherAppWidgetHostView(ctx).apply {
                                onLongPressWidget = {}
                                handOffScrollAtEdges = true
                            }
                            hosts += host
                            val target = View(ctx).apply { setOnClickListener { clicks++ } }
                            if (withList) {
                                target.minimumHeight = LIST_CONTENT_HEIGHT
                                val list = ScrollView(ctx).apply {
                                    addView(target, FrameLayout.LayoutParams(-1, LIST_CONTENT_HEIGHT))
                                }
                                lists += list
                                host.addView(
                                    LinearLayout(ctx).apply {
                                        orientation = LinearLayout.VERTICAL
                                        val header = View(ctx).apply { setOnClickListener { clicks++ } }
                                        addView(header, LinearLayout.LayoutParams(-1, HEADER_HEIGHT))
                                        addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
                                    },
                                    FrameLayout.LayoutParams(-1, -1),
                                )
                            } else {
                                host.addView(target, FrameLayout.LayoutParams(-1, -1))
                            }
                            FrameLayout(ctx).apply { addView(host, FrameLayout.LayoutParams(-1, -1)) }
                        },
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                    )
                }
            }
        }
        idle(200)
    }

    private fun drag(dx: Float, dy: Float, y: Float = START_Y, steps: Int = 10) {
        send(MotionEvent.ACTION_DOWN, START_X, y)
        for (i in 1..steps) send(MotionEvent.ACTION_MOVE, START_X + dx * i / steps, y + dy * i / steps)
        send(MotionEvent.ACTION_UP, START_X + dx, y + dy)
        idle(300)
    }

    private fun send(action: Int, x: Float, y: Float) {
        val now = SystemClock.uptimeMillis()
        if (action == MotionEvent.ACTION_DOWN) downAt = now
        val event = MotionEvent.obtain(downAt, now, action, x, y, 0)
        activity.dispatchTouchEvent(event)
        event.recycle()
        idle(16)
    }

    private fun idle(ms: Long) = Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))

    private companion object {
        const val START_X = 150f
        const val START_Y = 350f
        const val HEADER_HEIGHT = 60
        const val LIST_CONTENT_HEIGHT = 2000
    }
}

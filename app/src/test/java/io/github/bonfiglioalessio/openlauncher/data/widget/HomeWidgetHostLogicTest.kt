package io.github.bonfiglioalessio.openlauncher.data.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Looper
import android.os.Process
import android.util.SizeF
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_WIDGET_CORNER_RADIUS_DP
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_HOME_WIDGETS
import io.github.bonfiglioalessio.openlauncher.data.model.WIDGET_CORNER_RADIUS_AUTO
import io.github.bonfiglioalessio.openlauncher.data.model.clampWidgetCornerRadiusDp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
class HomeWidgetHostLogicTest {

    @Test
    fun `needsInitialConfiguration respects optional configuration flag on API 28+`() {
        assertFalse(needsInitialConfiguration(hasConfigureComponent = false, widgetFeatures = 0, sdkInt = 34))
        assertTrue(needsInitialConfiguration(hasConfigureComponent = true, widgetFeatures = 0, sdkInt = 34))
        assertFalse(
            needsInitialConfiguration(
                hasConfigureComponent = true,
                widgetFeatures = AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL,
                sdkInt = Build.VERSION_CODES.P,
            )
        )
        // Below API 28, widgetFeatures does not exist, so any configure component triggers config.
        assertTrue(
            needsInitialConfiguration(
                hasConfigureComponent = true,
                widgetFeatures = AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL,
                sdkInt = Build.VERSION_CODES.O_MR1,
            )
        )
    }

    @Test
    fun `isWidgetReconfigurable checks WIDGET_FEATURE_RECONFIGURABLE on API 28+`() {
        assertFalse(isWidgetReconfigurable(hasConfigureComponent = false, widgetFeatures = AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE, sdkInt = 34))
        assertFalse(isWidgetReconfigurable(hasConfigureComponent = true, widgetFeatures = 0, sdkInt = 34))
        assertTrue(
            isWidgetReconfigurable(
                hasConfigureComponent = true,
                widgetFeatures = AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE,
                sdkInt = Build.VERSION_CODES.P,
            )
        )
        assertTrue(
            isWidgetReconfigurable(
                hasConfigureComponent = true,
                widgetFeatures = 0,
                sdkInt = Build.VERSION_CODES.O_MR1,
            )
        )
    }

    @Test
    fun `estimateWidgetCellSpan maps dp sizes into 1 to 4 cells`() {
        assertEquals(1, estimateWidgetCellSpan(40))
        assertEquals(2, estimateWidgetCellSpan(110))
        assertEquals(3, estimateWidgetCellSpan(180))
        assertEquals(4, estimateWidgetCellSpan(250))
        assertEquals(4, estimateWidgetCellSpan(600))
    }

    @Test
    fun `shouldDisallowParentIntercept only steals vertical scroll inside scrollable widgets`() {
        assertFalse(shouldDisallowParentIntercept(dx = 2f, dy = 4f, touchSlop = 8f, hasScrollableChild = true))
        assertTrue(shouldDisallowParentIntercept(dx = 3f, dy = 18f, touchSlop = 8f, hasScrollableChild = true))
        assertFalse(shouldDisallowParentIntercept(dx = 24f, dy = 5f, touchSlop = 8f, hasScrollableChild = true))
        assertFalse(shouldDisallowParentIntercept(dx = 3f, dy = 18f, touchSlop = 8f, hasScrollableChild = false))
    }

    @Test
    fun `filterWidgetProviders excludes private profiles and filters by normalized app or widget label`() {
        val profile = Process.myUserHandle()
        val p1 = WidgetProviderItem(
            provider = ComponentName("com.weather", "com.weather.ForecastWidget"),
            profile = profile,
            userSerialNumber = 0L,
            isWorkProfile = false,
            appLabel = "Breezy Weather",
            widgetLabel = "4-Day Forecast",
            minWidthDp = 250,
            minHeightDp = 110,
            spanX = 4,
            spanY = 2,
            description = null,
            providerInfo = AppWidgetProviderInfo(),
        )
        val pWork = p1.copy(
            provider = ComponentName("com.calendar", "com.calendar.AgendaWidget"),
            userSerialNumber = 10L,
            isWorkProfile = true,
            appLabel = "Calendar",
            widgetLabel = "Agenda",
        )
        val pPrivate = p1.copy(
            provider = ComponentName("com.vault", "com.vault.SecretWidget"),
            userSerialNumber = 15L,
            isWorkProfile = false,
            appLabel = "Secret Vault",
            widgetLabel = "Notes",
        )

        val all = filterWidgetProviders(listOf(p1, pWork, pPrivate), "", setOf(15L))
        assertEquals(listOf(p1, pWork), all)

        val byApp = filterWidgetProviders(listOf(p1, pWork, pPrivate), "breezy", setOf(15L))
        assertEquals(listOf(p1), byApp)

        val byWidget = filterWidgetProviders(listOf(p1, pWork, pPrivate), "agenda", setOf(15L))
        assertEquals(listOf(pWork), byWidget)
    }

    @Test
    fun `detachFromParent allows safely moving a host view between parent containers`() {
        val context = RuntimeEnvironment.getApplication()
        val firstParent = FrameLayout(context)
        val secondParent = FrameLayout(context)
        val child = View(context)

        firstParent.addView(child)
        assertSame(firstParent, child.parent)

        detachFromParent(child)
        secondParent.addView(child)
        assertSame(secondParent, child.parent)
        assertEquals(0, firstParent.childCount)
    }

    @Test
    fun `persisting widget ids protect in-flight ids from orphan cleanup`() {
        val manager = HomeWidgetHostManager(RuntimeEnvironment.getApplication())
        assertFalse(manager.hasPersistingOps())
        assertTrue(manager.isProtectedFromOrphanCleanup(77) == false)

        manager.markPersisting(77)
        assertTrue(manager.hasPersistingOps())
        assertTrue(manager.isProtectedFromOrphanCleanup(77))

        manager.clearPersisting(77)
        assertFalse(manager.hasPersistingOps())
        assertFalse(manager.isProtectedFromOrphanCleanup(77))
    }

    @Test
    fun `releaseHostView detaches from AndroidViewHolder while preserving cached view`() {
        val context = RuntimeEnvironment.getApplication()
        val manager = HomeWidgetHostManager(context)
        val info = AppWidgetProviderInfo().apply {
            provider = ComponentName("com.clock", "com.clock.ClockWidget")
        }
        val parent = FrameLayout(context)
        val view = manager.getOrCreateHostView(55, info)
        parent.addView(view)
        assertSame(parent, view.parent)

        manager.releaseHostView(view)
        assertEquals(null, view.parent)
        assertSame(view, manager.getOrCreateHostView(55, info))
    }

    @Test
    fun `shouldApplyHostViewSize only triggers update when dimensions change`() {
        val manager = HomeWidgetHostManager(RuntimeEnvironment.getApplication())
        assertTrue(manager.shouldApplyHostViewSize(12, 320, 152))
        assertFalse(manager.shouldApplyHostViewSize(12, 320, 152))
        assertTrue(manager.shouldApplyHostViewSize(12, 320, 200))
        manager.clearAppliedSize(12)
        assertTrue(manager.shouldApplyHostViewSize(12, 320, 200))
    }

    @Test
    fun `canStartAddWidget enforces pendingOp exclusivity and MAX_HOME_WIDGETS cap`() {
        assertFalse(canStartAddWidget(hasPendingOp = true, currentWidgetCount = 0))
        assertFalse(canStartAddWidget(hasPendingOp = false, currentWidgetCount = MAX_HOME_WIDGETS))
        assertTrue(canStartAddWidget(hasPendingOp = false, currentWidgetCount = MAX_HOME_WIDGETS - 1))
    }

    @Test
    fun `getOrCreateHostView zeroes padding and releaseHostView clears longPress callback`() {
        val context = RuntimeEnvironment.getApplication()
        val manager = HomeWidgetHostManager(context)
        val info = AppWidgetProviderInfo().apply {
            provider = ComponentName("com.clock", "com.clock.ClockWidget")
        }

        val view = manager.getOrCreateHostView(91, info) as OpenLauncherAppWidgetHostView
        assertEquals(0, view.paddingLeft)
        assertEquals(0, view.paddingTop)
        assertEquals(0, view.paddingRight)
        assertEquals(0, view.paddingBottom)

        view.onLongPressWidget = {}
        manager.releaseHostView(view)
        assertNull(view.onLongPressWidget)
    }

    @Test
    fun `groupWidgetProvidersByApp groups by package and isolates Work Profile`() {
        val personal = Process.myUserHandle()
        val calMonth = WidgetProviderItem(
            provider = ComponentName("com.cal", "com.cal.Month"),
            profile = personal,
            userSerialNumber = 0L,
            isWorkProfile = false,
            appLabel = "Calendar",
            widgetLabel = "Month view",
            minWidthDp = 250,
            minHeightDp = 250,
            spanX = 4,
            spanY = 4,
            description = null,
            providerInfo = AppWidgetProviderInfo(),
        )
        val calSchedule = calMonth.copy(
            provider = ComponentName("com.cal", "com.cal.Schedule"),
            widgetLabel = "Schedule",
        )
        val calWork = calMonth.copy(
            userSerialNumber = 10L,
            isWorkProfile = true,
            widgetLabel = "Work schedule",
        )

        val groups = groupWidgetProvidersByApp(listOf(calMonth, calSchedule, calWork))
        assertEquals(2, groups.size)
        assertEquals(false, groups[0].isWorkProfile)
        assertEquals(listOf("Month view", "Schedule"), groups[0].widgets.map { it.widgetLabel })
        assertEquals(true, groups[1].isWorkProfile)
        assertEquals(listOf("Work schedule"), groups[1].widgets.map { it.widgetLabel })
    }

    @Test
    fun `buildOpenLauncherMonochromeColorMatrix desaturates and deepens darks with intact alpha`() {
        val values = buildOpenLauncherMonochromeColorMatrix().array
        assertEquals(20, values.size)
        // Alpha channel row [0, 0, 0, 1, 0] must remain untouched
        assertEquals(0f, values[15], 0.001f)
        assertEquals(0f, values[16], 0.001f)
        assertEquals(0f, values[17], 0.001f)
        assertEquals(1f, values[18], 0.001f)
        assertEquals(0f, values[19], 0.001f)
        // RGB channels share identical luminance weights (zero saturation) and negative shadow offset
        assertEquals(values[0], values[5], 0.001f)
        assertEquals(values[0], values[10], 0.001f)
        assertTrue(values[4] < 0f)
    }

    @Test
    fun `startListening and stopListening reference-count across overlapping activities`() {
        val manager = HomeWidgetHostManager(RuntimeEnvironment.getApplication())
        assertFalse(manager.isHostListening())

        manager.startListening()
        assertTrue(manager.isHostListening())

        manager.startListening()
        assertTrue(manager.isHostListening())

        manager.stopListening()
        assertTrue(manager.isHostListening())

        manager.stopListening()
        assertFalse(manager.isHostListening())

        // Extra stop does not underflow
        manager.stopListening()
        assertFalse(manager.isHostListening())
    }

    @Test
    fun `shouldApplyHostViewTheme deduplicates repeated theme state and triggers on toggle`() {
        val manager = HomeWidgetHostManager(RuntimeEnvironment.getApplication())
        assertTrue(manager.shouldApplyHostViewTheme(33, monochrome = true))
        assertFalse(manager.shouldApplyHostViewTheme(33, monochrome = true))
        assertTrue(manager.shouldApplyHostViewTheme(33, monochrome = false))
        assertFalse(manager.shouldApplyHostViewTheme(33, monochrome = false))
    }

    @Test
    fun `detachHostViewFromContainer and attachHostViewToContainer restore released host view`() {
        val context = RuntimeEnvironment.getApplication()
        val manager = HomeWidgetHostManager(context)
        val info = AppWidgetProviderInfo().apply {
            provider = ComponentName("com.clock", "com.clock.ClockWidget")
        }
        val container = FrameLayout(context)
        val hostView = manager.getOrCreateHostView(101, info, detachFromExistingParent = false) as OpenLauncherAppWidgetHostView
        hostView.onLongPressWidget = {}

        manager.attachHostViewToContainer(container, hostView)
        assertSame(container, hostView.parent)
        assertEquals(1, container.childCount)

        // Simulates Compose AndroidView onRelease on deactivation
        manager.detachHostViewFromContainer(container)
        assertNull(hostView.parent)
        assertEquals(0, container.childCount)
        assertNull(hostView.onLongPressWidget)

        // Simulates Compose AndroidView update() on reactivation (factory does not rerun)
        val cachedView = manager.getOrCreateHostView(101, info, detachFromExistingParent = false)
        assertSame(hostView, cachedView)
        manager.attachHostViewToContainer(container, cachedView)
        assertSame(container, hostView.parent)
        assertEquals(1, container.childCount)
    }

    @Test
    fun `detachHostViewFromContainer on old container preserves view already moved to new container`() {
        val context = RuntimeEnvironment.getApplication()
        val manager = HomeWidgetHostManager(context)
        val info = AppWidgetProviderInfo().apply {
            provider = ComponentName("com.clock", "com.clock.ClockWidget")
        }
        val oldContainer = FrameLayout(context)
        val newContainer = FrameLayout(context)
        val hostView = manager.getOrCreateHostView(102, info, detachFromExistingParent = false) as OpenLauncherAppWidgetHostView

        manager.attachHostViewToContainer(oldContainer, hostView)
        manager.attachHostViewToContainer(newContainer, hostView)
        var longPressCalls = 0
        hostView.onLongPressWidget = { longPressCalls += 1 }

        manager.detachHostViewFromContainer(oldContainer)

        assertSame(newContainer, hostView.parent)
        assertEquals(0, oldContainer.childCount)
        assertEquals(1, newContainer.childCount)
        hostView.onLongPressWidget?.invoke()
        assertEquals(1, longPressCalls)
    }

    @Test
    fun `attachHostViewToContainer is an idempotent no-op when already attached`() {
        val context = RuntimeEnvironment.getApplication()
        val manager = HomeWidgetHostManager(context)
        val info = AppWidgetProviderInfo().apply {
            provider = ComponentName("com.clock", "com.clock.ClockWidget")
        }
        val container = FrameLayout(context)
        val hostView = manager.getOrCreateHostView(103, info, detachFromExistingParent = false)

        manager.attachHostViewToContainer(container, hostView)
        manager.attachHostViewToContainer(container, hostView)

        assertSame(container, hostView.parent)
        assertEquals(1, container.childCount)
    }

    @Test
    fun `unhandled ACTION_DOWN on non-clickable window-attached host view does not fire phantom longPress`() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val hostView = OpenLauncherAppWidgetHostView(activity)
        activity.setContentView(hostView)
        hostView.layout(0, 0, 400, 300)
        var fired = false
        hostView.onLongPressWidget = { fired = true }

        val down = MotionEvent.obtain(0L, 0L, MotionEvent.ACTION_DOWN, 50f, 50f, 0)
        val handled = hostView.dispatchTouchEvent(down)
        down.recycle()
        assertFalse(handled)

        Shadows.shadowOf(Looper.getMainLooper()).idleFor(
            Duration.ofMillis(ViewConfiguration.getLongPressTimeout().toLong() + 200L)
        )
        assertFalse(fired)
    }

    @Test
    fun `horizontal rawX drag exceeding slop cancels pending longPress even if local x is unchanged`() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val hostView = OpenLauncherAppWidgetHostView(activity).apply {
            isClickable = true
        }
        activity.setContentView(hostView)
        hostView.layout(0, 0, 400, 300)
        var fired = false
        hostView.onLongPressWidget = { fired = true }

        val slop = ViewConfiguration.get(activity).scaledTouchSlop.toFloat()
        val down = MotionEvent.obtain(0L, 0L, MotionEvent.ACTION_DOWN, 100f, 100f, 0)
        assertTrue(hostView.dispatchTouchEvent(down))
        down.recycle()

        // rawX changes by (slop + 20f) while offsetLocation keeps local ev.x at 100f
        val shift = slop + 20f
        val move = MotionEvent.obtain(0L, 16L, MotionEvent.ACTION_MOVE, 100f + shift, 100f, 0)
        move.offsetLocation(-shift, 0f)
        hostView.dispatchTouchEvent(move)
        move.recycle()

        Shadows.shadowOf(Looper.getMainLooper()).idleFor(
            Duration.ofMillis(ViewConfiguration.getLongPressTimeout().toLong() + 200L)
        )
        assertFalse(fired)
    }

    @Test
    fun `stationary hold on clickable window-attached host view fires onLongPressWidget once`() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val hostView = OpenLauncherAppWidgetHostView(activity).apply {
            isClickable = true
        }
        activity.setContentView(hostView)
        hostView.layout(0, 0, 400, 300)
        var fireCount = 0
        hostView.onLongPressWidget = { fireCount += 1 }

        val down = MotionEvent.obtain(0L, 0L, MotionEvent.ACTION_DOWN, 100f, 100f, 0)
        assertTrue(hostView.dispatchTouchEvent(down))
        down.recycle()

        Shadows.shadowOf(Looper.getMainLooper()).idleFor(
            Duration.ofMillis(ViewConfiguration.getLongPressTimeout().toLong() + 200L)
        )
        assertEquals(1, fireCount)
    }

    @Test
    @Config(sdk = [35])
    fun `buildWidgetConfigureOptions returns null below API 34 and bundles start mode on API 34+`() {
        assertNull(buildWidgetConfigureOptions(sdkInt = Build.VERSION_CODES.TIRAMISU))
        assertTrue(buildWidgetConfigureOptions(sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE) != null)
        assertTrue(buildWidgetConfigureOptions(sdkInt = 36) != null)
    }

    @Test
    fun `buildWidgetSizeOptions populates bounds and includes SizeF list on API 31+`() {
        val legacy = buildWidgetSizeOptions(widthDp = 300, heightDp = 180, sdkInt = Build.VERSION_CODES.R)
        assertEquals(
            AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
            legacy.getInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY),
        )
        assertEquals(300, legacy.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH))
        assertEquals(180, legacy.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT))
        assertEquals(300, legacy.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH))
        assertEquals(180, legacy.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT))
        assertFalse(legacy.containsKey(AppWidgetManager.OPTION_APPWIDGET_SIZES))

        val modern = buildWidgetSizeOptions(widthDp = 0, heightDp = -10, sdkInt = Build.VERSION_CODES.S)
        assertEquals(1, modern.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH))
        assertEquals(1, modern.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT))
        @Suppress("DEPRECATION")
        val sizes = modern.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
        assertEquals(listOf(SizeF(1f, 1f)), sizes)
    }

    @Test
    fun `setAppWidget clears platform padding on host view`() {
        val context = RuntimeEnvironment.getApplication()
        val hostView = OpenLauncherAppWidgetHostView(context)
        hostView.setPadding(24, 16, 24, 16)

        hostView.setAppWidget(42, null)

        assertEquals(0, hostView.paddingLeft)
        assertEquals(0, hostView.paddingTop)
        assertEquals(0, hostView.paddingRight)
        assertEquals(0, hostView.paddingBottom)
    }

    @Test
    fun `clampWidgetCornerRadiusDp preserves Auto and clamps custom values`() {
        assertEquals(WIDGET_CORNER_RADIUS_AUTO, clampWidgetCornerRadiusDp(-1))
        assertEquals(WIDGET_CORNER_RADIUS_AUTO, clampWidgetCornerRadiusDp(-12))
        assertEquals(0, clampWidgetCornerRadiusDp(0))
        assertEquals(24, clampWidgetCornerRadiusDp(24))
        assertEquals(32, clampWidgetCornerRadiusDp(48))
    }

    @Test
    fun `resolveWidgetCornerRadius follows system radius in Auto and clamps custom dp`() {
        assertEquals(28, resolveWidgetCornerRadiusDp(WIDGET_CORNER_RADIUS_AUTO, systemRadiusPx = 56f, density = 2f))
        assertEquals(DEFAULT_WIDGET_CORNER_RADIUS_DP, resolveWidgetCornerRadiusDp(WIDGET_CORNER_RADIUS_AUTO, systemRadiusPx = null, density = 2f))
        assertEquals(16, resolveWidgetCornerRadiusDp(16, systemRadiusPx = 56f, density = 2f))

        assertEquals(56f, resolveWidgetCornerRadiusPx(WIDGET_CORNER_RADIUS_AUTO, systemRadiusPx = 56f, density = 2f), 0.01f)
        assertEquals(48f, resolveWidgetCornerRadiusPx(WIDGET_CORNER_RADIUS_AUTO, systemRadiusPx = null, density = 2f), 0.01f)
        assertEquals(0f, resolveWidgetCornerRadiusPx(0, systemRadiusPx = 56f, density = 2f), 0.01f)
        assertEquals(20f, resolveWidgetCornerRadiusPx(16, systemRadiusPx = 56f, density = 2f, maxRadiusPx = 20f), 0.01f)
    }

    @Test
    fun `findWidgetBackgroundView and computeWidgetRoundedRect handle inset background, single wrapper, siblings and empty host`() {
        val context = RuntimeEnvironment.getApplication()

        // 1. Padded parent containing android.R.id.background view -> returns inset rect
        val hostWithBg = OpenLauncherAppWidgetHostView(context)
        val insetBg = View(context).apply { id = android.R.id.background }
        hostWithBg.addView(insetBg)
        hostWithBg.layout(0, 0, 400, 200)
        insetBg.layout(16, 12, 384, 188)

        val bgView = findWidgetBackgroundView(hostWithBg)
        assertSame(insetBg, bgView)
        val insetRect = Rect()
        computeWidgetRoundedRect(hostWithBg, bgView, insetRect)
        assertEquals(Rect(16, 12, 384, 188), insetRect)

        // 2. Transparent wrapper descending to single visible child
        val hostWithWrapper = OpenLauncherAppWidgetHostView(context)
        val wrapper = FrameLayout(context)
        val innerCard = FrameLayout(context).apply { background = ColorDrawable(Color.DKGRAY) }
        wrapper.addView(innerCard)
        hostWithWrapper.addView(wrapper)
        hostWithWrapper.layout(0, 0, 400, 200)
        wrapper.layout(0, 0, 400, 200)
        innerCard.layout(20, 10, 380, 190)

        val foundCard = findWidgetBackgroundView(hostWithWrapper)
        assertSame(innerCard, foundCard)
        val cardRect = Rect()
        computeWidgetRoundedRect(hostWithWrapper, foundCard, cardRect)
        assertEquals(Rect(20, 10, 380, 190), cardRect)

        // 3. Multiple visible siblings inside host -> does not crop siblings, uses full host rect
        val hostWithSiblings = OpenLauncherAppWidgetHostView(context)
        val leftTile = View(context)
        val rightTile = View(context)
        hostWithSiblings.addView(leftTile)
        hostWithSiblings.addView(rightTile)
        hostWithSiblings.layout(0, 0, 400, 200)
        leftTile.layout(0, 0, 190, 200)
        rightTile.layout(210, 0, 400, 200)

        assertNull(findWidgetBackgroundView(hostWithSiblings))
        val siblingRect = Rect()
        computeWidgetRoundedRect(hostWithSiblings, null, siblingRect)
        assertEquals(Rect(0, 0, 400, 200), siblingRect)

        // 4. Empty host -> falls back to full host bounds
        val emptyHost = OpenLauncherAppWidgetHostView(context)
        emptyHost.layout(0, 0, 320, 160)
        assertNull(findWidgetBackgroundView(emptyHost))
        val emptyRect = Rect()
        computeWidgetRoundedRect(emptyHost, null, emptyRect)
        assertEquals(Rect(0, 0, 320, 160), emptyRect)
    }

    @Test
    @Config(sdk = [35])
    fun `OpenLauncherAppWidgetHostView setCornerRadiusDp toggles clipToOutline and rounded outline`() {
        val context = RuntimeEnvironment.getApplication()
        val hostView = OpenLauncherAppWidgetHostView(context)
        hostView.layout(0, 0, 400, 200)

        hostView.setCornerRadiusDp(18)
        assertTrue(hostView.clipToOutline)
        val outline = Outline()
        hostView.outlineProvider.getOutline(hostView, outline)
        val outRect = Rect()
        assertTrue(outline.getRect(outRect))
        assertEquals(Rect(0, 0, 400, 200), outRect)
        assertTrue(outline.radius > 0f)

        hostView.setCornerRadiusDp(0)
        assertFalse(hostView.clipToOutline)
    }

    @Test
    fun `shouldApplyHostViewCornerRadius deduplicates repeated values and detects changes`() {
        val manager = HomeWidgetHostManager(RuntimeEnvironment.getApplication())
        assertTrue(manager.shouldApplyHostViewCornerRadius(44, WIDGET_CORNER_RADIUS_AUTO))
        assertFalse(manager.shouldApplyHostViewCornerRadius(44, -99))
        assertTrue(manager.shouldApplyHostViewCornerRadius(44, 16))
        assertFalse(manager.shouldApplyHostViewCornerRadius(44, 16))
        assertTrue(manager.shouldApplyHostViewCornerRadius(44, 0))
    }
}

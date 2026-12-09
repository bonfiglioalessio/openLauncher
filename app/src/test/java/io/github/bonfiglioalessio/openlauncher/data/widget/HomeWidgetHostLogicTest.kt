package io.github.bonfiglioalessio.openlauncher.data.widget

import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.os.Build
import android.os.Process
import android.view.View
import android.widget.FrameLayout
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_HOME_WIDGETS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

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
    fun `buildOpenLauncherWidgetColorResources builds neutral palette gated by SDK`() {
        val preS = buildOpenLauncherWidgetColorResources(Build.VERSION_CODES.R)
        assertEquals(0, preS.size())

        val api31 = buildOpenLauncherWidgetColorResources(Build.VERSION_CODES.S)
        assertEquals(65, api31.size())
        assertEquals(0xFFFFFFFF.toInt(), api31.get(android.R.color.system_accent1_0))
        assertEquals(0xFF000000.toInt(), api31.get(android.R.color.system_neutral1_1000))

        val api34 = buildOpenLauncherWidgetColorResources(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        assertTrue(api34.size() > api31.size())
        assertEquals(0xFF141416.toInt(), api34.get(android.R.color.system_surface_dark))
        assertEquals(0xFFE8E8EC.toInt(), api34.get(android.R.color.system_primary_fixed))
        assertEquals(0xFF121214.toInt(), api34.get(android.R.color.system_on_primary_fixed))
    }

    @Test
    fun `shouldApplyHostViewTheme deduplicates repeated theme state and triggers on toggle`() {
        val manager = HomeWidgetHostManager(RuntimeEnvironment.getApplication())
        assertTrue(manager.shouldApplyHostViewTheme(33, monochrome = true))
        assertFalse(manager.shouldApplyHostViewTheme(33, monochrome = true))
        assertTrue(manager.shouldApplyHostViewTheme(33, monochrome = false))
        assertFalse(manager.shouldApplyHostViewTheme(33, monochrome = false))
    }
}

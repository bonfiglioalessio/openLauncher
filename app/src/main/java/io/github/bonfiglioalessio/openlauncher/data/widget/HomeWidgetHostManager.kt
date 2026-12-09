package io.github.bonfiglioalessio.openlauncher.data.widget

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.SizeF
import android.util.SparseIntArray
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_HOME_WIDGETS
import io.github.bonfiglioalessio.openlauncher.data.model.normalizeAppLabel
import io.github.bonfiglioalessio.openlauncher.data.repository.ProfileKind
import io.github.bonfiglioalessio.openlauncher.data.repository.resolveProfileKind
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt

const val OPEN_LAUNCHER_WIDGET_HOST_ID = 0x4F4C_5748
const val REQUEST_CONFIGURE_WIDGET = 9002

@Immutable
data class WidgetProviderItem(
    val provider: ComponentName,
    val profile: UserHandle,
    val userSerialNumber: Long,
    val isWorkProfile: Boolean,
    val appLabel: String,
    val widgetLabel: String,
    val minWidthDp: Int,
    val minHeightDp: Int,
    val spanX: Int,
    val spanY: Int,
    val description: String?,
    val providerInfo: AppWidgetProviderInfo,
)

@Immutable
data class WidgetProviderAppGroup(
    val appLabel: String,
    val packageName: String,
    val userSerialNumber: Long,
    val isWorkProfile: Boolean,
    val widgets: List<WidgetProviderItem>,
)

sealed interface PendingWidgetOp {
    val appWidgetId: Int

    data class AddBind(
        override val appWidgetId: Int,
        val info: AppWidgetProviderInfo,
        val userSerialNumber: Long,
    ) : PendingWidgetOp

    data class AddConfigure(
        override val appWidgetId: Int,
        val info: AppWidgetProviderInfo,
        val userSerialNumber: Long,
    ) : PendingWidgetOp

    data class Reconfigure(
        override val appWidgetId: Int,
    ) : PendingWidgetOp
}

internal fun needsInitialConfiguration(
    hasConfigureComponent: Boolean,
    widgetFeatures: Int,
    sdkInt: Int,
): Boolean {
    if (!hasConfigureComponent) return false
    if (sdkInt >= Build.VERSION_CODES.P) {
        return (widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL) == 0
    }
    return true
}

internal fun isWidgetReconfigurable(
    hasConfigureComponent: Boolean,
    widgetFeatures: Int,
    sdkInt: Int,
): Boolean {
    if (!hasConfigureComponent) return false
    if (sdkInt >= Build.VERSION_CODES.P) {
        return (widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0
    }
    return true
}

internal fun estimateWidgetCellSpan(minSizeDp: Int): Int {
    if (minSizeDp <= 0) return 1
    // Android launcher cell heuristic: (minSizeDp + 30) / 70
    return ((minSizeDp + 30) / 70).coerceIn(1, 4)
}

internal fun shouldDisallowParentIntercept(
    dx: Float,
    dy: Float,
    touchSlop: Float,
    hasScrollableChild: Boolean,
): Boolean {
    if (!hasScrollableChild) return false
    val absDx = abs(dx)
    val absDy = abs(dy)
    return absDy >= touchSlop && absDy > absDx
}

internal fun filterWidgetProviders(
    providers: List<WidgetProviderItem>,
    query: String,
    privateProfileSerials: Set<Long>,
): List<WidgetProviderItem> {
    val normalizedQuery = normalizeAppLabel(query.trim())
    return providers.filter { item ->
        if (item.userSerialNumber in privateProfileSerials) return@filter false
        if (normalizedQuery.isEmpty()) return@filter true
        normalizeAppLabel(item.appLabel).contains(normalizedQuery) ||
            normalizeAppLabel(item.widgetLabel).contains(normalizedQuery)
    }
}

internal fun canStartAddWidget(hasPendingOp: Boolean, currentWidgetCount: Int): Boolean =
    !hasPendingOp && currentWidgetCount < MAX_HOME_WIDGETS

internal fun buildOpenLauncherWidgetColorResources(
    sdkInt: Int = Build.VERSION.SDK_INT,
): SparseIntArray {
    val colors = SparseIntArray()
    if (sdkInt < Build.VERSION_CODES.S) return colors

    val neutralStops = intArrayOf(
        0xFFFFFFFF.toInt(),
        0xFFFBFBFB.toInt(),
        0xFFF3F3F4.toInt(),
        0xFFE5E5E7.toInt(),
        0xFFC9C9CD.toInt(),
        0xFFAEAEB4.toInt(),
        0xFF8E8E95.toInt(),
        0xFF717178.toInt(),
        0xFF56565C.toInt(),
        0xFF3E3E43.toInt(),
        0xFF28282C.toInt(),
        0xFF17171A.toInt(),
        0xFF000000.toInt(),
    )
    val tonalFamilies = arrayOf(
        intArrayOf(
            android.R.color.system_neutral1_0,
            android.R.color.system_neutral1_10,
            android.R.color.system_neutral1_50,
            android.R.color.system_neutral1_100,
            android.R.color.system_neutral1_200,
            android.R.color.system_neutral1_300,
            android.R.color.system_neutral1_400,
            android.R.color.system_neutral1_500,
            android.R.color.system_neutral1_600,
            android.R.color.system_neutral1_700,
            android.R.color.system_neutral1_800,
            android.R.color.system_neutral1_900,
            android.R.color.system_neutral1_1000,
        ),
        intArrayOf(
            android.R.color.system_neutral2_0,
            android.R.color.system_neutral2_10,
            android.R.color.system_neutral2_50,
            android.R.color.system_neutral2_100,
            android.R.color.system_neutral2_200,
            android.R.color.system_neutral2_300,
            android.R.color.system_neutral2_400,
            android.R.color.system_neutral2_500,
            android.R.color.system_neutral2_600,
            android.R.color.system_neutral2_700,
            android.R.color.system_neutral2_800,
            android.R.color.system_neutral2_900,
            android.R.color.system_neutral2_1000,
        ),
        intArrayOf(
            android.R.color.system_accent1_0,
            android.R.color.system_accent1_10,
            android.R.color.system_accent1_50,
            android.R.color.system_accent1_100,
            android.R.color.system_accent1_200,
            android.R.color.system_accent1_300,
            android.R.color.system_accent1_400,
            android.R.color.system_accent1_500,
            android.R.color.system_accent1_600,
            android.R.color.system_accent1_700,
            android.R.color.system_accent1_800,
            android.R.color.system_accent1_900,
            android.R.color.system_accent1_1000,
        ),
        intArrayOf(
            android.R.color.system_accent2_0,
            android.R.color.system_accent2_10,
            android.R.color.system_accent2_50,
            android.R.color.system_accent2_100,
            android.R.color.system_accent2_200,
            android.R.color.system_accent2_300,
            android.R.color.system_accent2_400,
            android.R.color.system_accent2_500,
            android.R.color.system_accent2_600,
            android.R.color.system_accent2_700,
            android.R.color.system_accent2_800,
            android.R.color.system_accent2_900,
            android.R.color.system_accent2_1000,
        ),
        intArrayOf(
            android.R.color.system_accent3_0,
            android.R.color.system_accent3_10,
            android.R.color.system_accent3_50,
            android.R.color.system_accent3_100,
            android.R.color.system_accent3_200,
            android.R.color.system_accent3_300,
            android.R.color.system_accent3_400,
            android.R.color.system_accent3_500,
            android.R.color.system_accent3_600,
            android.R.color.system_accent3_700,
            android.R.color.system_accent3_800,
            android.R.color.system_accent3_900,
            android.R.color.system_accent3_1000,
        ),
    )
    for (family in tonalFamilies) {
        for (i in family.indices) {
            colors.put(family[i], neutralStops[i])
        }
    }

    if (sdkInt < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return colors

    val semanticOverrides = arrayOf(
        // Dark surfaces & typography
        android.R.color.system_background_dark to 0xFF121214.toInt(),
        android.R.color.system_on_background_dark to 0xFFF4F4F5.toInt(),
        android.R.color.system_surface_dark to 0xFF141416.toInt(),
        android.R.color.system_surface_dim_dark to 0xFF101012.toInt(),
        android.R.color.system_surface_bright_dark to 0xFF2E2E33.toInt(),
        android.R.color.system_surface_container_lowest_dark to 0xFF0D0D0F.toInt(),
        android.R.color.system_surface_container_low_dark to 0xFF161619.toInt(),
        android.R.color.system_surface_container_dark to 0xFF1B1B1E.toInt(),
        android.R.color.system_surface_container_high_dark to 0xFF232327.toInt(),
        android.R.color.system_surface_container_highest_dark to 0xFF2C2C31.toInt(),
        android.R.color.system_surface_variant_dark to 0xFF27272B.toInt(),
        android.R.color.system_on_surface_dark to 0xFFF4F4F5.toInt(),
        android.R.color.system_on_surface_variant_dark to 0xFFA8A8B0.toInt(),
        android.R.color.system_outline_dark to 0xFF6E6E77.toInt(),
        android.R.color.system_outline_variant_dark to 0xFF2E2E34.toInt(),
        // Dark accents & controls
        android.R.color.system_primary_dark to 0xFFE8E8EC.toInt(),
        android.R.color.system_on_primary_dark to 0xFF121214.toInt(),
        android.R.color.system_primary_container_dark to 0xFF2E2E34.toInt(),
        android.R.color.system_on_primary_container_dark to 0xFFF4F4F5.toInt(),
        android.R.color.system_secondary_dark to 0xFFD4D4D8.toInt(),
        android.R.color.system_on_secondary_dark to 0xFF161619.toInt(),
        android.R.color.system_secondary_container_dark to 0xFF27272C.toInt(),
        android.R.color.system_on_secondary_container_dark to 0xFFE8E8EC.toInt(),
        android.R.color.system_tertiary_dark to 0xFFC4C4CC.toInt(),
        android.R.color.system_on_tertiary_dark to 0xFF161619.toInt(),
        android.R.color.system_tertiary_container_dark to 0xFF26262B.toInt(),
        android.R.color.system_on_tertiary_container_dark to 0xFFE4E4E8.toInt(),
        android.R.color.system_control_activated_dark to 0xFFE8E8EC.toInt(),
        android.R.color.system_control_normal_dark to 0xFFA8A8B0.toInt(),
        android.R.color.system_control_highlight_dark to 0x33FFFFFF,
        // Fixed accents (FABs & highlights)
        android.R.color.system_primary_fixed to 0xFFE8E8EC.toInt(),
        android.R.color.system_primary_fixed_dim to 0xFFD0D0D6.toInt(),
        android.R.color.system_on_primary_fixed to 0xFF121214.toInt(),
        android.R.color.system_on_primary_fixed_variant to 0xFF2C2C32.toInt(),
        android.R.color.system_secondary_fixed to 0xFFE0E0E5.toInt(),
        android.R.color.system_secondary_fixed_dim to 0xFFC6C6CE.toInt(),
        android.R.color.system_on_secondary_fixed to 0xFF141417.toInt(),
        android.R.color.system_on_secondary_fixed_variant to 0xFF323238.toInt(),
        android.R.color.system_tertiary_fixed to 0xFFE0E0E5.toInt(),
        android.R.color.system_tertiary_fixed_dim to 0xFFC6C6CE.toInt(),
        android.R.color.system_on_tertiary_fixed to 0xFF141417.toInt(),
        android.R.color.system_on_tertiary_fixed_variant to 0xFF323238.toInt(),
        // Light fallbacks for widgets that pin light mode
        android.R.color.system_background_light to 0xFFFAFAFA.toInt(),
        android.R.color.system_on_background_light to 0xFF18181B.toInt(),
        android.R.color.system_surface_light to 0xFFFAFAFA.toInt(),
        android.R.color.system_surface_dim_light to 0xFFEAEAEF.toInt(),
        android.R.color.system_surface_bright_light to 0xFFFFFFFF.toInt(),
        android.R.color.system_surface_container_lowest_light to 0xFFFFFFFF.toInt(),
        android.R.color.system_surface_container_low_light to 0xFFF4F4F5.toInt(),
        android.R.color.system_surface_container_light to 0xFFEAEAEF.toInt(),
        android.R.color.system_surface_container_high_light to 0xFFE4E4EA.toInt(),
        android.R.color.system_surface_container_highest_light to 0xFFE0E0E6.toInt(),
        android.R.color.system_surface_variant_light to 0xFFE4E4EA.toInt(),
        android.R.color.system_on_surface_light to 0xFF18181B.toInt(),
        android.R.color.system_on_surface_variant_light to 0xFF52525B.toInt(),
        android.R.color.system_outline_light to 0xFF71717A.toInt(),
        android.R.color.system_outline_variant_light to 0xFFD4D4D8.toInt(),
        android.R.color.system_primary_light to 0xFF27272A.toInt(),
        android.R.color.system_on_primary_light to 0xFFFFFFFF.toInt(),
        android.R.color.system_primary_container_light to 0xFFE4E4E7.toInt(),
        android.R.color.system_on_primary_container_light to 0xFF18181B.toInt(),
        android.R.color.system_secondary_light to 0xFF3F3F46.toInt(),
        android.R.color.system_on_secondary_light to 0xFFFFFFFF.toInt(),
        android.R.color.system_secondary_container_light to 0xFFEAEAEF.toInt(),
        android.R.color.system_on_secondary_container_light to 0xFF18181B.toInt(),
        android.R.color.system_tertiary_light to 0xFF52525B.toInt(),
        android.R.color.system_on_tertiary_light to 0xFFFFFFFF.toInt(),
        android.R.color.system_tertiary_container_light to 0xFFE4E4EA.toInt(),
        android.R.color.system_on_tertiary_container_light to 0xFF18181B.toInt(),
        android.R.color.system_control_activated_light to 0xFF27272A.toInt(),
        android.R.color.system_control_normal_light to 0xFF52525B.toInt(),
        android.R.color.system_control_highlight_light to 0x1F000000,
    )
    for ((resId, color) in semanticOverrides) {
        colors.put(resId, color)
    }
    return colors
}

internal fun groupWidgetProvidersByApp(
    providers: List<WidgetProviderItem>,
): List<WidgetProviderAppGroup> {
    if (providers.isEmpty()) return emptyList()
    val grouped = LinkedHashMap<Triple<String, Long, Boolean>, MutableList<WidgetProviderItem>>()
    for (item in providers) {
        val key = Triple(item.provider.packageName, item.userSerialNumber, item.isWorkProfile)
        grouped.getOrPut(key) { ArrayList() }.add(item)
    }
    return grouped.entries.map { (key, widgets) ->
        WidgetProviderAppGroup(
            appLabel = widgets.first().appLabel,
            packageName = key.first,
            userSerialNumber = key.second,
            isWorkProfile = key.third,
            widgets = widgets,
        )
    }
}

internal fun detachFromParent(view: View) {
    (view.parent as? ViewGroup)?.removeView(view)
}

private fun hasScrollableVerticalChild(view: View): Boolean {
    if (view.canScrollVertically(1) || view.canScrollVertically(-1)) return true
    if (view is ViewGroup) {
        for (i in 0 until view.childCount) {
            if (hasScrollableVerticalChild(view.getChildAt(i))) return true
        }
    }
    return false
}

class OpenLauncherAppWidgetHostView(context: Context) : AppWidgetHostView(context) {
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val longPressTimeoutMs = ViewConfiguration.getLongPressTimeout().toLong()
    private var downX = 0f
    private var downY = 0f
    private var hasScrollableChild = false
    private var gestureDecided = false
    private var longPressTriggered = false

    @Volatile
    var onLongPressWidget: (() -> Unit)? = null

    private val longPressRunnable = Runnable {
        longPressTriggered = true
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        onLongPressWidget?.invoke()
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                hasScrollableChild = hasScrollableVerticalChild(this)
                gestureDecided = false
                longPressTriggered = false
                removeCallbacks(longPressRunnable)
                if (onLongPressWidget != null) {
                    postDelayed(longPressRunnable, longPressTimeoutMs)
                }
                parent?.requestDisallowInterceptTouchEvent(false)
            }
            MotionEvent.ACTION_MOVE -> {
                if (longPressTriggered) return true
                val dx = ev.x - downX
                val dy = ev.y - downY
                if (maxOf(abs(dx), abs(dy)) >= touchSlop) {
                    removeCallbacks(longPressRunnable)
                    if (!gestureDecided) {
                        gestureDecided = true
                        if (shouldDisallowParentIntercept(dx, dy, touchSlop, hasScrollableChild)) {
                            parent?.requestDisallowInterceptTouchEvent(true)
                        }
                    }
                }
            }
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                val consumed = longPressTriggered
                longPressTriggered = false
                gestureDecided = false
                parent?.requestDisallowInterceptTouchEvent(false)
                if (consumed) return true
            }
        }
        return if (longPressTriggered) true else super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) {
            removeCallbacks(longPressRunnable)
            val consumed = longPressTriggered
            longPressTriggered = false
            if (consumed) return true
        }
        return if (longPressTriggered) true else super.onTouchEvent(ev)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(longPressRunnable)
        longPressTriggered = false
        super.onDetachedFromWindow()
    }
}

private class OpenLauncherAppWidgetHost(
    context: Context,
    hostId: Int,
) : AppWidgetHost(context, hostId) {
    override fun onCreateView(
        context: Context,
        appWidgetId: Int,
        appWidget: AppWidgetProviderInfo?,
    ): AppWidgetHostView = OpenLauncherAppWidgetHostView(context)
}

@Singleton
open class HomeWidgetHostManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val appWidgetManager: AppWidgetManager? by lazy {
        runCatching { AppWidgetManager.getInstance(context) }.getOrNull()
    }
    private val host: OpenLauncherAppWidgetHost by lazy {
        OpenLauncherAppWidgetHost(context.applicationContext, OPEN_LAUNCHER_WIDGET_HOST_ID)
    }
    private val userManager: UserManager? by lazy {
        context.getSystemService(Context.USER_SERVICE) as? UserManager
    }
    private val launcherApps: LauncherApps? by lazy {
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    }
    private val viewCache = ConcurrentHashMap<Int, AppWidgetHostView>()
    private val lastAppliedSizes = ConcurrentHashMap<Int, Pair<Int, Int>>()
    private val appliedMonochromeThemes = ConcurrentHashMap<Int, Boolean>()
    private val persistingWidgetIds: MutableSet<Int> = ConcurrentHashMap.newKeySet()
    private val monochromeColorResources: SparseIntArray by lazy {
        buildOpenLauncherWidgetColorResources()
    }

    @Volatile
    private var isListening = false

    @Volatile
    var pendingOp: PendingWidgetOp? = null
        private set

    open fun setPendingOp(op: PendingWidgetOp?) {
        pendingOp = op
    }

    open fun consumePendingOp(): PendingWidgetOp? {
        val current = pendingOp
        pendingOp = null
        return current
    }

    open fun markPersisting(appWidgetId: Int) {
        persistingWidgetIds.add(appWidgetId)
    }

    open fun clearPersisting(appWidgetId: Int) {
        persistingWidgetIds.remove(appWidgetId)
    }

    open fun hasPersistingOps(): Boolean = persistingWidgetIds.isNotEmpty()

    open fun isProtectedFromOrphanCleanup(appWidgetId: Int): Boolean =
        pendingOp?.appWidgetId == appWidgetId || appWidgetId in persistingWidgetIds

    open fun startListening() {
        if (isListening) return
        runCatching {
            host.startListening()
            isListening = true
        }
    }

    open fun stopListening() {
        if (!isListening) return
        runCatching {
            host.stopListening()
        }
        isListening = false
    }

    open fun allocateAppWidgetId(): Int = host.allocateAppWidgetId()

    open fun deleteAppWidgetId(appWidgetId: Int) {
        viewCache.remove(appWidgetId)
        lastAppliedSizes.remove(appWidgetId)
        appliedMonochromeThemes.remove(appWidgetId)
        persistingWidgetIds.remove(appWidgetId)
        runCatching { host.deleteAppWidgetId(appWidgetId) }
    }

    open fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? =
        runCatching { appWidgetManager?.getAppWidgetInfo(appWidgetId) }.getOrNull()

    open fun isReconfigurable(info: AppWidgetProviderInfo): Boolean {
        val features = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.widgetFeatures else 0
        return isWidgetReconfigurable(info.configure != null, features, Build.VERSION.SDK_INT)
    }

    open fun needsConfiguration(info: AppWidgetProviderInfo): Boolean {
        val features = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.widgetFeatures else 0
        return needsInitialConfiguration(info.configure != null, features, Build.VERSION.SDK_INT)
    }

    open fun bindAppWidgetIdIfAllowed(appWidgetId: Int, info: AppWidgetProviderInfo): Boolean {
        val mgr = appWidgetManager ?: return false
        return runCatching {
            mgr.bindAppWidgetIdIfAllowed(appWidgetId, info.profile, info.provider, null)
        }.getOrDefault(false)
    }

    open fun createBindIntent(appWidgetId: Int, info: AppWidgetProviderInfo): Intent =
        Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
        }

    open fun startConfigureActivity(activity: Activity, appWidgetId: Int): Boolean =
        runCatching {
            host.startAppWidgetConfigureActivityForResult(
                activity,
                appWidgetId,
                0,
                REQUEST_CONFIGURE_WIDGET,
                null,
            )
            true
        }.getOrDefault(false)

    open fun getOrCreateHostView(
        appWidgetId: Int,
        info: AppWidgetProviderInfo,
    ): AppWidgetHostView {
        val cached = viewCache[appWidgetId]
        val view = if (cached != null && cached.appWidgetInfo?.provider == info.provider) {
            cached
        } else {
            clearAppliedSize(appWidgetId)
            appliedMonochromeThemes.remove(appWidgetId)
            host.createView(context.applicationContext, appWidgetId, info).also { created ->
                created.setAppWidget(appWidgetId, info)
                created.setPadding(0, 0, 0, 0)
                viewCache[appWidgetId] = created
            }
        }
        detachFromParent(view)
        return view
    }

    open fun releaseHostView(view: AppWidgetHostView) {
        (view as? OpenLauncherAppWidgetHostView)?.onLongPressWidget = null
        detachFromParent(view)
    }

    open fun shouldApplyHostViewSize(appWidgetId: Int, widthDp: Int, heightDp: Int): Boolean {
        if (widthDp <= 0 || heightDp <= 0) return false
        val target = widthDp to heightDp
        val previous = lastAppliedSizes.put(appWidgetId, target)
        return previous != target
    }

    open fun clearAppliedSize(appWidgetId: Int) {
        lastAppliedSizes.remove(appWidgetId)
    }

    open fun shouldApplyHostViewTheme(appWidgetId: Int, monochrome: Boolean): Boolean {
        val previous = appliedMonochromeThemes.put(appWidgetId, monochrome)
        return previous != monochrome
    }

    open fun applyHostViewTheme(view: AppWidgetHostView, monochrome: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        if (!shouldApplyHostViewTheme(view.appWidgetId, monochrome)) return
        runCatching {
            if (monochrome) {
                view.setColorResources(monochromeColorResources)
            } else {
                view.resetColorResources()
            }
        }
    }

    open fun updateHostViewSize(view: AppWidgetHostView, widthDp: Int, heightDp: Int) {
        if (!shouldApplyHostViewSize(view.appWidgetId, widthDp, heightDp)) return
        val w = widthDp.toFloat()
        val h = heightDp.toFloat()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                view.updateAppWidgetSize(Bundle.EMPTY, listOf(SizeF(w, h)))
            } else {
                @Suppress("DEPRECATION")
                view.updateAppWidgetSize(null, widthDp, heightDp, widthDp, heightDp)
            }
        }
    }

    open fun deleteOrphanedHostIds(validStoredIds: Set<Int>) {
        val hostIds = runCatching { host.appWidgetIds }.getOrNull() ?: return
        for (id in hostIds) {
            if (id !in validStoredIds && !isProtectedFromOrphanCleanup(id)) {
                deleteAppWidgetId(id)
            }
        }
    }

    open suspend fun loadInstalledProviders(
        privateProfileSerials: Set<Long>,
        pausedProfileSerials: Set<Long>,
    ): List<WidgetProviderItem> = withContext(Dispatchers.IO) {
        val mgr = appWidgetManager ?: return@withContext emptyList()
        val um = userManager ?: return@withContext emptyList()
        val pm = context.packageManager
        val densityDpi = context.resources.displayMetrics.densityDpi.coerceAtLeast(160)
        val profiles = currentProfiles(um)
        val items = ArrayList<WidgetProviderItem>()

        for (profile in profiles) {
            val serial = runCatching { um.getSerialNumberForUser(profile) }.getOrDefault(-1L)
            if (serial < 0L || serial in privateProfileSerials || serial in pausedProfileSerials) continue
            val isPrimary = profile == Process.myUserHandle()
            val kind = resolveProfileKind(isPrimary, getUserType(profile))
            if (kind == ProfileKind.PRIVATE) continue
            val isWork = kind == ProfileKind.WORK

            val providers = runCatching { mgr.getInstalledProvidersForProfile(profile) }.getOrNull().orEmpty()
            for (info in providers) {
                val pkg = info.provider.packageName
                val appLabel = resolveAppLabel(pm, pkg)
                val widgetLabel = runCatching { info.loadLabel(pm) }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: appLabel
                val minWidthDp = pxToDp(info.minWidth, densityDpi)
                val minHeightDp = pxToDp(info.minHeight, densityDpi)
                val spanX = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellWidth > 0) {
                    info.targetCellWidth.coerceIn(1, 5)
                } else {
                    estimateWidgetCellSpan(minWidthDp)
                }
                val spanY = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellHeight > 0) {
                    info.targetCellHeight.coerceIn(1, 5)
                } else {
                    estimateWidgetCellSpan(minHeightDp)
                }
                val desc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching { info.loadDescription(context)?.toString()?.trim()?.takeIf { it.isNotEmpty() } }.getOrNull()
                } else {
                    null
                }
                items.add(
                    WidgetProviderItem(
                        provider = info.provider,
                        profile = profile,
                        userSerialNumber = serial,
                        isWorkProfile = isWork,
                        appLabel = appLabel,
                        widgetLabel = widgetLabel,
                        minWidthDp = minWidthDp,
                        minHeightDp = minHeightDp,
                        spanX = spanX,
                        spanY = spanY,
                        description = desc,
                        providerInfo = info,
                    )
                )
            }
        }

        items.sortedWith(
            compareBy<WidgetProviderItem> { normalizeAppLabel(it.appLabel) }
                .thenBy { it.isWorkProfile }
                .thenBy { normalizeAppLabel(it.widgetLabel) }
        )
    }

    open suspend fun loadPreviewBitmap(
        info: AppWidgetProviderInfo,
        maxWidthPx: Int,
        maxHeightPx: Int,
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        if (maxWidthPx <= 0 || maxHeightPx <= 0) return@withContext null
        val densityDpi = context.resources.displayMetrics.densityDpi
        val drawable: Drawable = runCatching {
            info.loadPreviewImage(context, densityDpi) ?: info.loadIcon(context, densityDpi)
        }.getOrNull() ?: return@withContext null

        runCatching {
            drawableToBoundedBitmap(drawable, maxWidthPx, maxHeightPx).asImageBitmap()
        }.getOrNull()
    }

    private fun currentProfiles(um: UserManager): List<UserHandle> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            val profiles = runCatching { launcherApps?.profiles }.getOrNull()
            if (!profiles.isNullOrEmpty()) return profiles
        }
        return um.userProfiles
    }

    private fun getUserType(profile: UserHandle): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return null
        return runCatching { launcherApps?.getLauncherUserInfo(profile)?.userType }.getOrNull()
    }

    private fun resolveAppLabel(pm: PackageManager, packageName: String): String =
        runCatching {
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString().takeIf { it.isNotBlank() } ?: packageName
        }.getOrDefault(packageName)

    private fun pxToDp(px: Int, densityDpi: Int): Int {
        if (px <= 0) return 0
        return (px * 160f / densityDpi).roundToInt()
    }

    private fun drawableToBoundedBitmap(
        drawable: Drawable,
        maxWidthPx: Int,
        maxHeightPx: Int,
    ): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            val scale = min(
                1f,
                min(maxWidthPx.toFloat() / src.width.coerceAtLeast(1), maxHeightPx.toFloat() / src.height.coerceAtLeast(1)),
            )
            val w = (src.width * scale).roundToInt().coerceAtLeast(1)
            val h = (src.height * scale).roundToInt().coerceAtLeast(1)
            return if (w == src.width && h == src.height) src else Bitmap.createScaledBitmap(src, w, h, true)
        }
        val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxWidthPx
        val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxHeightPx
        val scale = min(
            1f,
            min(maxWidthPx.toFloat() / intrinsicW, maxHeightPx.toFloat() / intrinsicH),
        )
        val outW = ceil((intrinsicW * scale).toDouble()).toInt().coerceIn(1, maxWidthPx)
        val outH = ceil((intrinsicH * scale).toDouble()).toInt().coerceIn(1, maxHeightPx)
        val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, outW, outH)
        drawable.draw(canvas)
        return bitmap
    }
}

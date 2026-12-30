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
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RenderEffect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.SizeF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.RemoteViews
import android.widget.StackView
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_WIDGET_CORNER_RADIUS_DP
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_HOME_WIDGETS
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_OVERLAY_WIDGETS
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_WIDGET_CORNER_RADIUS_DP
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_WIDGET_CORNER_RADIUS_DP
import io.github.bonfiglioalessio.openlauncher.data.model.WIDGET_CORNER_RADIUS_AUTO
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetOverlayHeight
import io.github.bonfiglioalessio.openlauncher.data.model.clampWidgetCornerRadiusDp
import io.github.bonfiglioalessio.openlauncher.data.model.normalizeAppLabel
import io.github.bonfiglioalessio.openlauncher.data.repository.ProfileKind
import io.github.bonfiglioalessio.openlauncher.data.repository.resolveProfileKind
import io.github.bonfiglioalessio.openlauncher.util.pendingIntentStartOptions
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

sealed interface WidgetTarget {
    data object HomeCarousel : WidgetTarget
    data class Folder(val folderId: Long) : WidgetTarget
    data class Overlay(val defaultHeight: WidgetOverlayHeight = WidgetOverlayHeight.MEDIUM) : WidgetTarget
}

sealed interface PendingWidgetOp {
    val appWidgetId: Int

    data class AddBind(
        override val appWidgetId: Int,
        val info: AppWidgetProviderInfo,
        val userSerialNumber: Long,
        val target: WidgetTarget = WidgetTarget.HomeCarousel,
    ) : PendingWidgetOp

    data class AddConfigure(
        override val appWidgetId: Int,
        val info: AppWidgetProviderInfo,
        val userSerialNumber: Long,
        val target: WidgetTarget = WidgetTarget.HomeCarousel,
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

internal fun canStartAddOverlayWidget(hasPendingOp: Boolean, currentOverlayWidgetCount: Int): Boolean =
    !hasPendingOp && currentOverlayWidgetCount < MAX_OVERLAY_WIDGETS

internal fun buildWidgetSizeOptions(
    widthDp: Int,
    heightDp: Int,
    sdkInt: Int = Build.VERSION.SDK_INT,
): Bundle {
    val w = widthDp.coerceAtLeast(1)
    val h = heightDp.coerceAtLeast(1)
    return Bundle().apply {
        putInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY, AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, w)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, h)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, w)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, h)
        if (sdkInt >= Build.VERSION_CODES.S) {
            putParcelableArrayList(
                AppWidgetManager.OPTION_APPWIDGET_SIZES,
                arrayListOf(SizeF(w.toFloat(), h.toFloat())),
            )
        }
    }
}

internal fun buildOpenLauncherMonochromeColorMatrix(): ColorMatrix {
    val sat = ColorMatrix().apply { setSaturation(0f) }
    val tone = ColorMatrix(
        floatArrayOf(
            1.12f, 0f, 0f, 0f, -18f,
            0f, 1.12f, 0f, 0f, -18f,
            0f, 0f, 1.12f, 0f, -18f,
            0f, 0f, 0f, 1f, 0f,
        )
    )
    sat.postConcat(tone)
    return sat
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

internal fun readSystemWidgetCornerRadiusPx(context: Context): Float? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    return runCatching {
        context.resources.getDimension(android.R.dimen.system_app_widget_background_radius)
    }.getOrNull()?.takeIf { it > 0f }
}

internal fun resolveWidgetCornerRadiusDp(
    configuredDp: Int,
    systemRadiusPx: Float?,
    density: Float,
): Int {
    val clampedConfigured = clampWidgetCornerRadiusDp(configuredDp)
    return if (clampedConfigured == WIDGET_CORNER_RADIUS_AUTO) {
        (systemRadiusPx?.takeIf { it > 0f }?.div(density.coerceAtLeast(0.5f))?.roundToInt()
            ?: DEFAULT_WIDGET_CORNER_RADIUS_DP)
            .coerceIn(MIN_WIDGET_CORNER_RADIUS_DP, MAX_WIDGET_CORNER_RADIUS_DP)
    } else {
        clampedConfigured.coerceIn(MIN_WIDGET_CORNER_RADIUS_DP, MAX_WIDGET_CORNER_RADIUS_DP)
    }
}

internal fun resolveWidgetCornerRadiusPx(
    configuredDp: Int,
    systemRadiusPx: Float?,
    density: Float,
    maxRadiusPx: Float = Float.MAX_VALUE,
): Float {
    val clampedConfigured = clampWidgetCornerRadiusDp(configuredDp)
    val safeDensity = density.coerceAtLeast(0.5f)
    val raw = if (clampedConfigured == WIDGET_CORNER_RADIUS_AUTO) {
        systemRadiusPx?.takeIf { it > 0f } ?: (DEFAULT_WIDGET_CORNER_RADIUS_DP * safeDensity)
    } else {
        clampedConfigured.coerceIn(MIN_WIDGET_CORNER_RADIUS_DP, MAX_WIDGET_CORNER_RADIUS_DP) * safeDensity
    }
    return raw.coerceIn(0f, maxRadiusPx.coerceAtLeast(0f))
}

internal fun findWidgetBackgroundView(hostView: ViewGroup): View? {
    val backgroundMatches = ArrayList<View>(2)
    collectVisibleViewsById(hostView, android.R.id.background, backgroundMatches)
    if (backgroundMatches.size == 1) {
        val candidate = backgroundMatches[0]
        if (candidate.width > 0 && candidate.height > 0 &&
            coversParentOrSingleVisibleChild(candidate)
        ) {
            return candidate
        }
    }

    var current: View = hostView
    while (current is ViewGroup && (current === hostView || current.background == null)) {
        var visibleCount = 0
        var singleVisibleChild: View? = null
        for (i in 0 until current.childCount) {
            val child = current.getChildAt(i)
            if (child.visibility == View.VISIBLE) {
                visibleCount += 1
                if (visibleCount == 1) {
                    singleVisibleChild = child
                } else {
                    break
                }
            }
        }
        if (visibleCount == 1 && singleVisibleChild != null) {
            current = singleVisibleChild
        } else {
            break
        }
    }
    return current.takeIf { it !== hostView && it.width > 0 && it.height > 0 }
}

private fun collectVisibleViewsById(group: ViewGroup, targetId: Int, out: MutableList<View>) {
    for (i in 0 until group.childCount) {
        val child = group.getChildAt(i)
        if (child.visibility != View.VISIBLE) continue
        if (child.id == targetId) {
            out.add(child)
        }
        if (child is ViewGroup) {
            collectVisibleViewsById(child, targetId, out)
        }
    }
}

private fun coversParentOrSingleVisibleChild(view: View): Boolean {
    val parent = view.parent as? ViewGroup ?: return true
    var visibleSiblings = 0
    for (i in 0 until parent.childCount) {
        if (parent.getChildAt(i).visibility == View.VISIBLE) {
            visibleSiblings += 1
            if (visibleSiblings > 1) break
        }
    }
    if (visibleSiblings <= 1) return true
    val availW = parent.width - parent.paddingLeft - parent.paddingRight
    val availH = parent.height - parent.paddingTop - parent.paddingBottom
    return view.width >= availW - 2 && view.height >= availH - 2
}

internal fun computeWidgetRoundedRect(hostView: ViewGroup, targetView: View?, outRect: Rect) {
    outRect.set(0, 0, hostView.width, hostView.height)
    if (targetView == null || targetView === hostView || targetView.width <= 0 || targetView.height <= 0) {
        return
    }
    var left = 0
    var top = 0
    var cursor: View? = targetView
    while (cursor != null && cursor !== hostView) {
        left += cursor.left
        top += cursor.top
        cursor = cursor.parent as? View
    }
    if (cursor !== hostView) return
    val clampedLeft = left.coerceIn(0, hostView.width)
    val clampedTop = top.coerceIn(0, hostView.height)
    val clampedRight = (left + targetView.width).coerceIn(0, hostView.width)
    val clampedBottom = (top + targetView.height).coerceIn(0, hostView.height)
    if (clampedRight > clampedLeft && clampedBottom > clampedTop) {
        outRect.set(clampedLeft, clampedTop, clampedRight, clampedBottom)
    }
}

/** True when [view] or a visible descendant under ([x], [y]), in [view]'s coordinates, matches [predicate]. */
internal fun anyViewUnder(view: View, x: Float, y: Float, predicate: (View) -> Boolean): Boolean {
    if (predicate(view)) return true
    if (view !is ViewGroup) return false
    for (i in 0 until view.childCount) {
        val child = view.getChildAt(i)
        if (child.visibility != View.VISIBLE) continue
        val childX = x + view.scrollX - child.left
        val childY = y + view.scrollY - child.top
        if (childX < 0f || childY < 0f || childX >= child.width || childY >= child.height) continue
        if (anyViewUnder(child, childX, childY, predicate)) return true
    }
    return false
}

class OpenLauncherAppWidgetHostView(context: Context) : AppWidgetHostView(context) {
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val longPressTimeoutMs = ViewConfiguration.getLongPressTimeout().toLong()
    private var downX = 0f
    private var downY = 0f
    private var downRawX = 0f
    private var downRawY = 0f
    private var gestureDecided = false
    private var movedBeyondSlop = false
    private var childOwnsDrag = false
    private var longPressTriggered = false

    @Volatile
    var onLongPressWidget: (() -> Unit)? = null

    /** When false, new touches fall through to the parent (which can still scroll) instead of the widget. */
    var interactionsEnabled: Boolean = true
        set(value) {
            field = value
            importantForAccessibility = if (value) {
                IMPORTANT_FOR_ACCESSIBILITY_AUTO
            } else {
                IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            }
        }

    /** When true, a widget list that is already at its edge lets the surrounding container scroll. */
    var handOffScrollAtEdges: Boolean = false

    private val enforcedRect = Rect()
    private var configuredCornerRadiusDp: Int = WIDGET_CORNER_RADIUS_AUTO
    private var enforcedCornerRadiusPx: Float = 0f
    private val cornerOutlineProvider = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            if (enforcedRect.isEmpty || enforcedCornerRadiusPx <= 0f) {
                outline.setEmpty()
                return
            }
            val maxRadius = min(enforcedRect.width(), enforcedRect.height()) / 2f
            outline.setRoundRect(enforcedRect, enforcedCornerRadiusPx.coerceAtMost(maxRadius))
        }
    }

    init {
        enforceRoundedCorners()
    }

    fun setCornerRadiusDp(radiusDp: Int) {
        configuredCornerRadiusDp = clampWidgetCornerRadiusDp(radiusDp)
        enforceRoundedCorners()
    }

    internal fun enforceRoundedCorners() {
        val radiusPx = resolveWidgetCornerRadiusPx(
            configuredDp = configuredCornerRadiusDp,
            systemRadiusPx = readSystemWidgetCornerRadiusPx(context),
            density = resources.displayMetrics.density,
        )
        if (radiusPx <= 0f) {
            enforcedCornerRadiusPx = 0f
            enforcedRect.setEmpty()
            clipToOutline = false
            outlineProvider = ViewOutlineProvider.BACKGROUND
            invalidateOutline()
            return
        }
        if (width <= 0 || height <= 0) {
            enforcedCornerRadiusPx = radiusPx
            return
        }
        val target = findWidgetBackgroundView(this)
        computeWidgetRoundedRect(this, target, enforcedRect)
        val maxRadius = min(enforcedRect.width(), enforcedRect.height()) / 2f
        enforcedCornerRadiusPx = radiusPx.coerceAtMost(maxRadius.coerceAtLeast(0f))
        outlineProvider = cornerOutlineProvider
        clipToOutline = enforcedCornerRadiusPx > 0f && !enforcedRect.isEmpty
        invalidateOutline()
    }

    private val longPressRunnable = Runnable {
        longPressTriggered = true
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        onLongPressWidget?.invoke()
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        // Only gate DOWN, so a gesture already in progress (e.g. the long press that disables
        // interactions) still receives its UP/CANCEL.
        if (!interactionsEnabled && ev.actionMasked == MotionEvent.ACTION_DOWN) return false
        val handled = super.dispatchTouchEvent(ev)
        if (ev.actionMasked == MotionEvent.ACTION_DOWN && !handled) {
            // When neither this view nor a child claims DOWN, Android stops delivering
            // MOVE/UP to us; cancel any pending callback so non-clickable taps/swipes never leak it.
            removeCallbacks(longPressRunnable)
        }
        return handled
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                downRawX = ev.rawX
                downRawY = ev.rawY
                gestureDecided = false
                movedBeyondSlop = false
                childOwnsDrag = false
                longPressTriggered = false
                removeCallbacks(longPressRunnable)
                if (onLongPressWidget != null) {
                    postDelayed(longPressRunnable, longPressTimeoutMs)
                }
                parent?.requestDisallowInterceptTouchEvent(false)
            }
            MotionEvent.ACTION_MOVE -> {
                if (longPressTriggered) return true
                trackMovement(ev)
                if (movedBeyondSlop && !gestureDecided && claimVerticalDrag(ev)) return true
            }
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                val consumed = longPressTriggered
                longPressTriggered = false
                trackMovement(ev)
                parent?.requestDisallowInterceptTouchEvent(false)
                if (consumed) return true
                // A drag nobody claimed (sideways, or a flick with no MOVE) must not end as a tap.
                if (movedBeyondSlop && !childOwnsDrag && !hasSelfDraggingChildUnderFinger()) return true
            }
        }
        return if (longPressTriggered) true else super.onInterceptTouchEvent(ev)
    }

    private fun trackMovement(ev: MotionEvent) {
        val maxMove = maxOf(
            abs(ev.rawX - downRawX),
            abs(ev.rawY - downRawY),
            abs(ev.x - downX),
            abs(ev.y - downY),
        )
        if (maxMove >= touchSlop) {
            movedBeyondSlop = true
            removeCallbacks(longPressRunnable)
        }
    }

    /**
     * Settles who owns a vertical drag. Returns true when this view must take it away from its
     * children, so the press is cancelled and the surrounding container is free to scroll.
     */
    private fun claimVerticalDrag(ev: MotionEvent): Boolean {
        val dx = ev.x - downX
        val dy = ev.y - downY
        if (abs(dy) < touchSlop || abs(dy) <= abs(dx)) return false
        gestureDecided = true
        val direction = if (dy < 0f) 1 else -1
        val hasScrollableChild = anyViewUnder(this, downX, downY) { view ->
            view.canScrollVertically(direction) ||
                (!handOffScrollAtEdges && view.canScrollVertically(-direction))
        }
        if (shouldDisallowParentIntercept(dx, dy, touchSlop, hasScrollableChild)) {
            childOwnsDrag = true
            parent?.requestDisallowInterceptTouchEvent(true)
            return false
        }
        return !hasSelfDraggingChildUnderFinger()
    }

    /** Children that handle drags themselves without reporting vertical scrollability. */
    private fun hasSelfDraggingChildUnderFinger(): Boolean = anyViewUnder(this, downX, downY) { view ->
        view is StackView || view.canScrollHorizontally(1) || view.canScrollHorizontally(-1)
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_MOVE -> trackMovement(ev)
            MotionEvent.ACTION_UP -> {
                trackMovement(ev)
                removeCallbacks(longPressRunnable)
                val consumed = longPressTriggered
                longPressTriggered = false
                if (consumed) return true
                if (movedBeyondSlop) {
                    isPressed = false
                    return true
                }
                performClick()
            }
            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                val consumed = longPressTriggered
                longPressTriggered = false
                if (consumed) return true
            }
        }
        return if (longPressTriggered) true else super.onTouchEvent(ev)
    }

    override fun setAppWidget(appWidgetId: Int, info: AppWidgetProviderInfo?) {
        super.setAppWidget(appWidgetId, info)
        setPadding(0, 0, 0, 0)
        enforceRoundedCorners()
    }

    override fun updateAppWidget(remoteViews: RemoteViews?) {
        super.updateAppWidget(remoteViews)
        enforceRoundedCorners()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        enforceRoundedCorners()
    }

    override fun performClick(): Boolean = super.performClick()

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
    private val appliedCornerRadii = ConcurrentHashMap<Int, Int>()
    private val persistingWidgetIds: MutableSet<Int> = ConcurrentHashMap.newKeySet()
    private val monochromeRenderEffect: RenderEffect? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            RenderEffect.createColorFilterEffect(
                ColorMatrixColorFilter(buildOpenLauncherMonochromeColorMatrix()),
            )
        } else {
            null
        }
    }

    private var activeListeningCount = 0

    internal fun isHostListening(): Boolean = activeListeningCount > 0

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

    @Synchronized
    open fun startListening() {
        activeListeningCount += 1
        if (activeListeningCount == 1) {
            runCatching {
                host.startListening()
            }.onFailure {
                activeListeningCount = 0
            }
        }
    }

    @Synchronized
    open fun stopListening() {
        if (activeListeningCount <= 0) return
        activeListeningCount -= 1
        if (activeListeningCount == 0) {
            runCatching {
                host.stopListening()
            }
        }
    }

    open fun allocateAppWidgetId(): Int = host.allocateAppWidgetId()

    open fun deleteAppWidgetId(appWidgetId: Int) {
        viewCache.remove(appWidgetId)
        lastAppliedSizes.remove(appWidgetId)
        appliedMonochromeThemes.remove(appWidgetId)
        appliedCornerRadii.remove(appWidgetId)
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
                pendingIntentStartOptions(),
            )
            true
        }.getOrDefault(false)

    open fun getOrCreateHostView(
        appWidgetId: Int,
        info: AppWidgetProviderInfo,
        detachFromExistingParent: Boolean = true,
    ): AppWidgetHostView {
        val cached = viewCache[appWidgetId]
        val view = if (cached != null && cached.appWidgetInfo?.provider == info.provider) {
            cached
        } else {
            clearAppliedSize(appWidgetId)
            appliedMonochromeThemes.remove(appWidgetId)
            appliedCornerRadii.remove(appWidgetId)
            host.createView(context.applicationContext, appWidgetId, info).also { created ->
                if (created.appWidgetId != appWidgetId) {
                    created.setAppWidget(appWidgetId, info)
                }
                created.setPadding(0, 0, 0, 0)
                viewCache[appWidgetId] = created
            }
        }
        if (detachFromExistingParent) {
            detachFromParent(view)
        }
        return view
    }

    open fun attachHostViewToContainer(container: ViewGroup, hostView: View) {
        if (hostView.parent !== container) {
            detachFromParent(hostView)
            container.removeAllViews()
            container.addView(
                hostView,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
        }
    }

    open fun detachHostViewFromContainer(container: ViewGroup) {
        for (i in 0 until container.childCount) {
            val child = container.getChildAt(i)
            if (child is OpenLauncherAppWidgetHostView) {
                child.onLongPressWidget = null
            }
        }
        container.removeAllViews()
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

    open fun shouldApplyHostViewCornerRadius(appWidgetId: Int, radiusDp: Int): Boolean {
        val clamped = clampWidgetCornerRadiusDp(radiusDp)
        val previous = appliedCornerRadii.put(appWidgetId, clamped)
        return previous != clamped
    }

    open fun applyHostViewCornerRadius(view: AppWidgetHostView, radiusDp: Int) {
        val clamped = clampWidgetCornerRadiusDp(radiusDp)
        if (!shouldApplyHostViewCornerRadius(view.appWidgetId, clamped)) return
        (view as? OpenLauncherAppWidgetHostView)?.setCornerRadiusDp(clamped)
    }

    open fun applyHostViewTheme(view: AppWidgetHostView, monochrome: Boolean) {
        if (!shouldApplyHostViewTheme(view.appWidgetId, monochrome)) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                view.setRenderEffect(if (monochrome) monochromeRenderEffect else null)
            } else {
                if (monochrome) {
                    view.setLayerType(
                        View.LAYER_TYPE_HARDWARE,
                        Paint().apply {
                            colorFilter = ColorMatrixColorFilter(buildOpenLauncherMonochromeColorMatrix())
                        },
                    )
                } else {
                    view.setLayerType(View.LAYER_TYPE_NONE, null)
                }
            }
        }
    }

    open fun updateHostViewSize(view: AppWidgetHostView, widthDp: Int, heightDp: Int) {
        if (!shouldApplyHostViewSize(view.appWidgetId, widthDp, heightDp)) return
        val mgr = appWidgetManager ?: return
        val options = buildWidgetSizeOptions(widthDp, heightDp)
        runCatching {
            val previous = mgr.getAppWidgetOptions(view.appWidgetId)
            @Suppress("DEPRECATION")
            val changed = previous == null || options.keySet().any { options.get(it) != previous.get(it) }
            if (changed) {
                mgr.updateAppWidgetOptions(view.appWidgetId, options)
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

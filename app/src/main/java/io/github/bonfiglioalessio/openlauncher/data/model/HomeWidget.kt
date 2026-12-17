package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable

const val MAX_HOME_WIDGETS = 8
const val WIDGET_CORNER_RADIUS_AUTO = -1
const val DEFAULT_WIDGET_CORNER_RADIUS_DP = 24
const val MIN_WIDGET_CORNER_RADIUS_DP = 0
const val MAX_WIDGET_CORNER_RADIUS_DP = 32

fun clampWidgetCornerRadiusDp(raw: Int): Int =
    if (raw < 0) WIDGET_CORNER_RADIUS_AUTO else raw.coerceIn(MIN_WIDGET_CORNER_RADIUS_DP, MAX_WIDGET_CORNER_RADIUS_DP)

enum class WidgetCarouselHeight(val id: String, val heightDp: Int) {
    COMPACT("compact", 128),
    MEDIUM("medium", 184),
    LARGE("large", 252);

    companion object {
        fun fromId(id: String?): WidgetCarouselHeight =
            entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

@Immutable
data class StoredHomeWidget(
    val appWidgetId: Int,
    val packageName: String,
    val userSerialNumber: Long,
)

fun parseStoredHomeWidgets(raw: String?): List<StoredHomeWidget> {
    if (raw.isNullOrBlank()) return emptyList()
    val seenIds = HashSet<Int>()
    val result = ArrayList<StoredHomeWidget>()
    for (token in raw.split('\n', ',')) {
        val trimmed = token.trim()
        if (trimmed.isEmpty()) continue
        val parts = trimmed.split('|')
        if (parts.size != 3) continue
        val widgetId = parts[0].trim().toIntOrNull() ?: continue
        val pkg = parts[1].trim()
        val userSerial = parts[2].trim().toLongOrNull() ?: continue
        if (widgetId <= 0 || pkg.isEmpty() || userSerial < 0L) continue
        if (!seenIds.add(widgetId)) continue
        result.add(
            StoredHomeWidget(
                appWidgetId = widgetId,
                packageName = pkg,
                userSerialNumber = userSerial,
            )
        )
        if (result.size >= MAX_HOME_WIDGETS) break
    }
    return result
}

fun serializeStoredHomeWidgets(widgets: List<StoredHomeWidget>): String {
    val seenIds = HashSet<Int>()
    return widgets.asSequence()
        .filter { it.appWidgetId > 0 && it.packageName.isNotBlank() && it.userSerialNumber >= 0L }
        .filter { seenIds.add(it.appWidgetId) }
        .take(MAX_HOME_WIDGETS)
        .joinToString("\n") { "${it.appWidgetId}|${it.packageName}|${it.userSerialNumber}" }
}

data class WidgetReconcileResult(
    val keptStored: List<StoredHomeWidget>,
    val activeWidgets: List<StoredHomeWidget>,
    val prunedIds: List<Int>,
)

/**
 * Reconciles persisted widget bindings against current profile states and system bindings.
 * Paused/locked Work Profile widgets stay in [WidgetReconcileResult.keptStored] and are only
 * hidden from [WidgetReconcileResult.activeWidgets] until the profile is unlocked.
 */
fun reconcileStoredWidgets(
    stored: List<StoredHomeWidget>,
    pausedProfileSerials: Set<Long>,
    privateProfileSerials: Set<Long>,
    isBound: (Int) -> Boolean,
): WidgetReconcileResult {
    val kept = ArrayList<StoredHomeWidget>(stored.size)
    val active = ArrayList<StoredHomeWidget>(stored.size)
    val pruned = ArrayList<Int>()
    for (entry in stored) {
        val id = entry.appWidgetId
        if (entry.userSerialNumber in privateProfileSerials) {
            pruned.add(id)
            continue
        }
        if (entry.userSerialNumber in pausedProfileSerials) {
            kept.add(entry)
            continue
        }
        if (isBound(id)) {
            kept.add(entry)
            active.add(entry)
        } else {
            pruned.add(id)
        }
    }
    return WidgetReconcileResult(
        keptStored = kept,
        activeWidgets = active,
        prunedIds = pruned,
    )
}

@Immutable
sealed interface CarouselSlot {
    @Immutable
    data object Glance : CarouselSlot

    @Immutable
    data class Widget(val appWidgetId: Int) : CarouselSlot
}

fun buildCarouselSlots(
    hasGlanceContent: Boolean,
    activeWidgetIds: List<Int>,
): List<CarouselSlot> {
    if (activeWidgetIds.isEmpty()) return emptyList()
    return buildList(activeWidgetIds.size + if (hasGlanceContent) 1 else 0) {
        if (hasGlanceContent) add(CarouselSlot.Glance)
        activeWidgetIds.forEach { add(CarouselSlot.Widget(it)) }
    }
}

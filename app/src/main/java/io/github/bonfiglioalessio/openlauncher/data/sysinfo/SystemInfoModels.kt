package io.github.bonfiglioalessio.openlauncher.data.sysinfo

import android.os.BatteryManager
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherTempUnit
import io.github.bonfiglioalessio.openlauncher.data.weather.usesFahrenheit
import java.util.Locale
import kotlin.math.roundToInt

enum class SystemInfoMetric(
    val id: String,
    @StringRes val labelRes: Int,
) {
    BATTERY("battery", R.string.system_info_metric_battery),
    RAM("ram", R.string.system_info_metric_ram),
    STORAGE("storage", R.string.system_info_metric_storage),
    TEMPERATURE("temperature", R.string.system_info_metric_temperature),
    UPTIME("uptime", R.string.system_info_metric_uptime),
    ;

    companion object {
        val DEFAULT_ENABLED: List<SystemInfoMetric> = entries
        const val STORAGE_NONE = "none"

        fun fromId(id: String?): SystemInfoMetric? {
            val clean = id?.trim() ?: return null
            return entries.firstOrNull { it.id == clean }
        }

        fun parseEnabled(raw: String?): List<SystemInfoMetric> {
            if (raw == null) return DEFAULT_ENABLED
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed == STORAGE_NONE) return emptyList()
            val selected = trimmed.split(',')
                .mapNotNull(::fromId)
                .toSet()
            return if (selected.isEmpty()) DEFAULT_ENABLED else entries.filter { it in selected }
        }

        fun encodeEnabled(metrics: Collection<SystemInfoMetric>): String {
            if (metrics.isEmpty()) return STORAGE_NONE
            val selected = metrics.toSet()
            return entries.filter { it in selected }.joinToString(",") { it.id }
        }

        fun normalizeEnabledForBackup(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed == STORAGE_NONE) return STORAGE_NONE
            val selected = trimmed.split(',')
                .mapNotNull(::fromId)
                .toSet()
            if (selected.isEmpty()) return null
            return entries.filter { it in selected }.joinToString(",") { it.id }
        }

        fun resolveActive(
            activeId: String?,
            enabled: List<SystemInfoMetric>,
        ): SystemInfoMetric? {
            if (enabled.isEmpty()) return null
            return fromId(activeId)?.takeIf { it in enabled } ?: enabled.first()
        }

        fun stepMetric(
            current: SystemInfoMetric?,
            enabled: List<SystemInfoMetric>,
            delta: Int,
        ): SystemInfoMetric? {
            if (enabled.isEmpty()) return null
            val currentIndex = current?.let { enabled.indexOf(it) } ?: -1
            if (currentIndex < 0) return enabled.first()
            val size = enabled.size
            val nextIndex = ((currentIndex + delta) % size + size) % size
            return enabled[nextIndex]
        }
    }
}

enum class BatteryHealthKind {
    GOOD,
    OVERHEAT,
    DEAD,
    OVER_VOLTAGE,
    COLD,
    UNKNOWN,
}

fun resolveBatteryHealth(extraHealth: Int): BatteryHealthKind = when (extraHealth) {
    BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealthKind.GOOD
    BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealthKind.OVERHEAT
    BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealthKind.DEAD
    BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealthKind.OVER_VOLTAGE
    BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealthKind.COLD
    else -> BatteryHealthKind.UNKNOWN
}

@Immutable
data class SystemInfoSnapshot(
    val batteryPercent: Int = -1,
    val isCharging: Boolean = false,
    val isBatteryFull: Boolean = false,
    val batteryTempDeciC: Int? = null,
    val batteryHealth: BatteryHealthKind = BatteryHealthKind.UNKNOWN,
    val chargeTimeRemainingMs: Long? = null,
    val ramTotalBytes: Long = 0L,
    val ramAvailableBytes: Long = 0L,
    val storageTotalBytes: Long = 0L,
    val storageAvailableBytes: Long = 0L,
    val uptimeMillis: Long = 0L,
) {
    val ramUsedBytes: Long
        get() = if (ramTotalBytes > 0L) {
            (ramTotalBytes - ramAvailableBytes).coerceIn(0L, ramTotalBytes)
        } else {
            0L
        }

    val ramUsedPercent: Int
        get() = computeUsagePercent(ramUsedBytes, ramTotalBytes)

    val storageUsedBytes: Long
        get() = if (storageTotalBytes > 0L) {
            (storageTotalBytes - storageAvailableBytes).coerceIn(0L, storageTotalBytes)
        } else {
            0L
        }

    val storageUsedPercent: Int
        get() = computeUsagePercent(storageUsedBytes, storageTotalBytes)
}

private fun computeUsagePercent(used: Long, total: Long): Int {
    if (total <= 0L) return -1
    return ((used.toDouble() / total.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
}

/**
 * Formats byte counts cleanly for display. Uses binary units (1024) for RAM and decimal
 * units (1000) for storage to match how Android reports both.
 */
fun formatReadableBytes(
    bytes: Long,
    binary: Boolean,
    locale: Locale,
): String {
    val safeBytes = bytes.coerceAtLeast(0L)
    val unit = if (binary) 1024.0 else 1000.0
    val mb = unit * unit
    val gb = mb * unit
    val tb = gb * unit
    return when {
        safeBytes >= tb -> formatScaledValue(safeBytes / tb, "TB", locale, allowOneDecimal = true)
        safeBytes >= gb -> formatScaledValue(
            safeBytes / gb,
            "GB",
            locale,
            allowOneDecimal = (safeBytes / gb) < 100.0,
        )
        safeBytes >= mb -> formatScaledValue(
            safeBytes / mb,
            "MB",
            locale,
            allowOneDecimal = (safeBytes / mb) < 100.0,
        )
        else -> {
            val kb = (safeBytes / unit).roundToInt()
            "$kb KB"
        }
    }
}

private fun formatScaledValue(
    value: Double,
    suffix: String,
    locale: Locale,
    allowOneDecimal: Boolean,
): String {
    if (!allowOneDecimal) {
        return "${value.roundToInt()} $suffix"
    }
    val roundedTenths = (value * 10.0).roundToInt() / 10.0
    return if (roundedTenths % 1.0 == 0.0) {
        "${roundedTenths.roundToInt()} $suffix"
    } else {
        "${String.format(locale, "%.1f", roundedTenths)} $suffix"
    }
}

fun formatBatteryTemperature(
    tempDeciC: Int,
    unit: WeatherTempUnit,
    locale: Locale,
    includeUnitSymbol: Boolean = true,
    oneDecimal: Boolean = false,
): String {
    val celsius = tempDeciC / 10.0
    val fahrenheit = usesFahrenheit(unit, locale)
    val value = if (fahrenheit) celsius * 9.0 / 5.0 + 32.0 else celsius
    val number = if (oneDecimal) {
        val roundedTenths = (value * 10.0).roundToInt() / 10.0
        if (roundedTenths % 1.0 == 0.0) {
            roundedTenths.roundToInt().toString()
        } else {
            String.format(locale, "%.1f", roundedTenths)
        }
    } else {
        value.roundToInt().toString()
    }
    return when {
        !includeUnitSymbol -> "$number°"
        fahrenheit -> "$number°F"
        else -> "$number°C"
    }
}

fun formatUptimeCompact(uptimeMillis: Long): String {
    val totalMinutes = (uptimeMillis.coerceAtLeast(0L) / 60_000L)
    val days = totalMinutes / (24L * 60L)
    val hours = (totalMinutes % (24L * 60L)) / 60L
    val minutes = totalMinutes % 60L
    return when {
        days > 0L && hours > 0L -> "${days}d ${hours}h"
        days > 0L -> "${days}d"
        hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
        hours > 0L -> "${hours}h"
        else -> "${minutes}m"
    }
}

fun formatDurationReadable(durationMillis: Long): String {
    val totalMinutes = (durationMillis.coerceAtLeast(0L) / 60_000L)
    val days = totalMinutes / (24L * 60L)
    val hours = (totalMinutes % (24L * 60L)) / 60L
    val minutes = totalMinutes % 60L
    return buildList {
        if (days > 0L) add("${days}d")
        if (hours > 0L) add("${hours}h")
        if (minutes > 0L || isEmpty()) add("${minutes}m")
    }.joinToString(" ")
}

fun formatHeaderMetricText(
    metric: SystemInfoMetric,
    snapshot: SystemInfoSnapshot,
    tempUnit: WeatherTempUnit,
    locale: Locale,
): String? = when (metric) {
    SystemInfoMetric.BATTERY -> snapshot.batteryPercent.takeIf { it >= 0 }?.let { "$it%" }
    SystemInfoMetric.RAM -> snapshot.ramUsedPercent.takeIf { it >= 0 }?.let { "$it%" }
    SystemInfoMetric.STORAGE -> snapshot.storageTotalBytes.takeIf { it > 0L }?.let {
        formatReadableBytes(snapshot.storageAvailableBytes, binary = false, locale = locale)
    }
    SystemInfoMetric.TEMPERATURE -> snapshot.batteryTempDeciC?.let {
        formatBatteryTemperature(
            tempDeciC = it,
            unit = tempUnit,
            locale = locale,
            includeUnitSymbol = true,
            oneDecimal = false,
        )
    }
    SystemInfoMetric.UPTIME -> formatUptimeCompact(snapshot.uptimeMillis)
}

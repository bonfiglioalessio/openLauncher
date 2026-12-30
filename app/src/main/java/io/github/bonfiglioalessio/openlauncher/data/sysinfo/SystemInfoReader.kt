package io.github.bonfiglioalessio.openlauncher.data.sysinfo

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock

private data class BatteryFields(
    val percent: Int = -1,
    val isCharging: Boolean = false,
    val isFull: Boolean = false,
    val tempDeciC: Int? = null,
    val health: BatteryHealthKind = BatteryHealthKind.UNKNOWN,
    val chargeTimeRemainingMs: Long? = null,
)

private data class RamFields(
    val totalBytes: Long = 0L,
    val availableBytes: Long = 0L,
)

private data class StorageFields(
    val totalBytes: Long = 0L,
    val availableBytes: Long = 0L,
)

/**
 * Reads an offline snapshot of battery, RAM, storage, and uptime using standard Android APIs
 * with zero extra permissions and zero background polling.
 */
fun readSystemInfoSnapshot(
    context: Context,
    batteryIntent: Intent? = null,
): SystemInfoSnapshot {
    val resolvedIntent = batteryIntent ?: runCatching {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }.getOrNull()
    val battery = readBatteryFields(context, resolvedIntent)
    val ram = readRamFields(context)
    val storage = readStorageFields()
    return SystemInfoSnapshot(
        batteryPercent = battery.percent,
        isCharging = battery.isCharging,
        isBatteryFull = battery.isFull,
        batteryTempDeciC = battery.tempDeciC,
        batteryHealth = battery.health,
        chargeTimeRemainingMs = battery.chargeTimeRemainingMs,
        ramTotalBytes = ram.totalBytes,
        ramAvailableBytes = ram.availableBytes,
        storageTotalBytes = storage.totalBytes,
        storageAvailableBytes = storage.availableBytes,
        uptimeMillis = SystemClock.elapsedRealtime(),
    )
}

/** Updates only the battery fields of [current] from an `ACTION_BATTERY_CHANGED` broadcast. */
fun updateSnapshotFromBatteryIntent(
    current: SystemInfoSnapshot,
    context: Context,
    intent: Intent,
): SystemInfoSnapshot {
    val battery = readBatteryFields(context, intent)
    return current.copy(
        batteryPercent = if (battery.percent >= 0) battery.percent else current.batteryPercent,
        isCharging = battery.isCharging,
        isBatteryFull = battery.isFull,
        batteryTempDeciC = battery.tempDeciC ?: current.batteryTempDeciC,
        batteryHealth = if (battery.health != BatteryHealthKind.UNKNOWN) {
            battery.health
        } else {
            current.batteryHealth
        },
        chargeTimeRemainingMs = battery.chargeTimeRemainingMs,
    )
}

/** Refreshes RAM, storage, and uptime on [current] without re-reading the sticky battery intent. */
fun refreshDynamicSystemMetrics(
    current: SystemInfoSnapshot,
    context: Context,
): SystemInfoSnapshot {
    val ram = readRamFields(context)
    val storage = readStorageFields()
    return current.copy(
        ramTotalBytes = if (ram.totalBytes > 0L) ram.totalBytes else current.ramTotalBytes,
        ramAvailableBytes = if (ram.totalBytes > 0L) ram.availableBytes else current.ramAvailableBytes,
        storageTotalBytes = if (storage.totalBytes > 0L) storage.totalBytes else current.storageTotalBytes,
        storageAvailableBytes = if (storage.totalBytes > 0L) {
            storage.availableBytes
        } else {
            current.storageAvailableBytes
        },
        uptimeMillis = SystemClock.elapsedRealtime(),
    )
}

private fun readBatteryFields(context: Context, intent: Intent?): BatteryFields {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    val percent = if (level >= 0 && scale > 0) {
        (level * 100) / scale
    } else {
        bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { it in 0..100 }
            ?: -1
    }
    val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING
    val isFull = status == BatteryManager.BATTERY_STATUS_FULL
    val tempDeciC = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        ?.takeIf { it > 0 }
    val health = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
        ?.let(::resolveBatteryHealth)
        ?: BatteryHealthKind.UNKNOWN
    val chargeTimeRemainingMs = if (isCharging && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && bm != null) {
        runCatching { bm.computeChargeTimeRemaining().takeIf { it > 0L } }.getOrNull()
    } else {
        null
    }
    return BatteryFields(
        percent = percent,
        isCharging = isCharging,
        isFull = isFull,
        tempDeciC = tempDeciC,
        health = health,
        chargeTimeRemainingMs = chargeTimeRemainingMs,
    )
}

private fun readRamFields(context: Context): RamFields {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        ?: return RamFields()
    val info = ActivityManager.MemoryInfo()
    return runCatching {
        am.getMemoryInfo(info)
        RamFields(
            totalBytes = info.totalMem.coerceAtLeast(0L),
            availableBytes = info.availMem.coerceAtLeast(0L),
        )
    }.getOrDefault(RamFields())
}

private fun readStorageFields(): StorageFields = runCatching {
    val stat = StatFs(Environment.getDataDirectory().path)
    StorageFields(
        totalBytes = stat.totalBytes.coerceAtLeast(0L),
        availableBytes = stat.availableBytes.coerceAtLeast(0L),
    )
}.getOrDefault(StorageFields())

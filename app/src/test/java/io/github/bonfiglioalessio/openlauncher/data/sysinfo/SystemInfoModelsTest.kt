package io.github.bonfiglioalessio.openlauncher.data.sysinfo

import android.os.BatteryManager
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherTempUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class SystemInfoModelsTest {

    @Test
    fun `parseEnabled handles null, none, duplicates, ordering, and invalid values`() {
        assertEquals(SystemInfoMetric.DEFAULT_ENABLED, SystemInfoMetric.parseEnabled(null))
        assertTrue(SystemInfoMetric.parseEnabled(SystemInfoMetric.STORAGE_NONE).isEmpty())
        assertTrue(SystemInfoMetric.parseEnabled("   ").isEmpty())
        assertEquals(
            listOf(SystemInfoMetric.BATTERY, SystemInfoMetric.STORAGE),
            SystemInfoMetric.parseEnabled("storage,battery,unknown,storage"),
        )
        assertEquals(
            SystemInfoMetric.DEFAULT_ENABLED,
            SystemInfoMetric.parseEnabled("bogus,invalid"),
        )
    }

    @Test
    fun `encodeEnabled and normalizeEnabledForBackup stay canonical`() {
        assertEquals(SystemInfoMetric.STORAGE_NONE, SystemInfoMetric.encodeEnabled(emptyList()))
        assertEquals(
            "battery,ram,uptime",
            SystemInfoMetric.encodeEnabled(
                listOf(SystemInfoMetric.UPTIME, SystemInfoMetric.RAM, SystemInfoMetric.BATTERY, SystemInfoMetric.RAM),
            ),
        )
        assertEquals(
            SystemInfoMetric.STORAGE_NONE,
            SystemInfoMetric.normalizeEnabledForBackup("none"),
        )
        assertEquals(
            "ram,storage",
            SystemInfoMetric.normalizeEnabledForBackup("storage,unknown,ram"),
        )
        assertNull(SystemInfoMetric.normalizeEnabledForBackup("unknown"))
        assertNull(SystemInfoMetric.normalizeEnabledForBackup(""))
    }

    @Test
    fun `resolveActive and stepMetric wrap cleanly over enabled metrics`() {
        val enabled = listOf(SystemInfoMetric.BATTERY, SystemInfoMetric.RAM, SystemInfoMetric.UPTIME)
        assertNull(SystemInfoMetric.resolveActive("battery", emptyList()))
        assertEquals(SystemInfoMetric.RAM, SystemInfoMetric.resolveActive("ram", enabled))
        assertEquals(SystemInfoMetric.BATTERY, SystemInfoMetric.resolveActive("storage", enabled))

        assertNull(SystemInfoMetric.stepMetric(SystemInfoMetric.BATTERY, emptyList(), 1))
        assertEquals(SystemInfoMetric.RAM, SystemInfoMetric.stepMetric(SystemInfoMetric.BATTERY, enabled, 1))
        assertEquals(SystemInfoMetric.BATTERY, SystemInfoMetric.stepMetric(SystemInfoMetric.UPTIME, enabled, 1))
        assertEquals(SystemInfoMetric.UPTIME, SystemInfoMetric.stepMetric(SystemInfoMetric.BATTERY, enabled, -1))
        assertEquals(
            SystemInfoMetric.BATTERY,
            SystemInfoMetric.stepMetric(SystemInfoMetric.STORAGE, enabled, 1),
        )
        val single = listOf(SystemInfoMetric.STORAGE)
        assertEquals(SystemInfoMetric.STORAGE, SystemInfoMetric.stepMetric(SystemInfoMetric.STORAGE, single, 1))
    }

    @Test
    fun `formatReadableBytes uses binary units for RAM and decimal units for storage`() {
        assertEquals("4.5 GB", formatReadableBytes((4.5 * 1024 * 1024 * 1024).toLong(), binary = true, Locale.US))
        assertEquals("8 GB", formatReadableBytes(8L * 1024L * 1024L * 1024L, binary = true, Locale.US))
        assertEquals("128 GB", formatReadableBytes(128_000_000_000L, binary = false, Locale.US))
        assertEquals("64.2 GB", formatReadableBytes(64_200_000_000L, binary = false, Locale.US))
        assertEquals("512 MB", formatReadableBytes(512L * 1024L * 1024L, binary = true, Locale.US))
        assertEquals("1.5 TB", formatReadableBytes(1_500_000_000_000L, binary = false, Locale.US))
        assertEquals("0 KB", formatReadableBytes(-100L, binary = true, Locale.US))
    }

    @Test
    fun `formatBatteryTemperature respects unit, locale, decimals, and symbol`() {
        assertEquals("32°C", formatBatteryTemperature(324, WeatherTempUnit.CELSIUS, Locale.US))
        assertEquals("32.4°C", formatBatteryTemperature(324, WeatherTempUnit.CELSIUS, Locale.US, oneDecimal = true))
        assertEquals("32°", formatBatteryTemperature(320, WeatherTempUnit.CELSIUS, Locale.ITALY, includeUnitSymbol = false))
        assertEquals("90°F", formatBatteryTemperature(320, WeatherTempUnit.FAHRENHEIT, Locale.ITALY))
        assertEquals("90°F", formatBatteryTemperature(320, WeatherTempUnit.AUTO, Locale.US))
        assertEquals("32°C", formatBatteryTemperature(320, WeatherTempUnit.AUTO, Locale.ITALY))
    }

    @Test
    fun `formatUptimeCompact and formatDurationReadable format ranges cleanly`() {
        val minute = 60_000L
        val hour = 60L * minute
        val day = 24L * hour
        assertEquals("0m", formatUptimeCompact(-5000L))
        assertEquals("42m", formatUptimeCompact(42 * minute))
        assertEquals("3h", formatUptimeCompact(3 * hour))
        assertEquals("3h 12m", formatUptimeCompact(3 * hour + 12 * minute))
        assertEquals("2d", formatUptimeCompact(2 * day + 10 * minute))
        assertEquals("2d 5h", formatUptimeCompact(2 * day + 5 * hour + 20 * minute))

        assertEquals("0m", formatDurationReadable(0L))
        assertEquals("2d 5h 20m", formatDurationReadable(2 * day + 5 * hour + 20 * minute))
        assertEquals("1h 15m", formatDurationReadable(1 * hour + 15 * minute))
    }

    @Test
    fun `formatHeaderMetricText handles all metrics and missing values`() {
        val empty = SystemInfoSnapshot()
        assertNull(formatHeaderMetricText(SystemInfoMetric.BATTERY, empty, WeatherTempUnit.CELSIUS, Locale.US))
        assertNull(formatHeaderMetricText(SystemInfoMetric.RAM, empty, WeatherTempUnit.CELSIUS, Locale.US))
        assertNull(formatHeaderMetricText(SystemInfoMetric.STORAGE, empty, WeatherTempUnit.CELSIUS, Locale.US))
        assertNull(formatHeaderMetricText(SystemInfoMetric.TEMPERATURE, empty, WeatherTempUnit.CELSIUS, Locale.US))
        assertEquals("0m", formatHeaderMetricText(SystemInfoMetric.UPTIME, empty, WeatherTempUnit.CELSIUS, Locale.US))

        val full = SystemInfoSnapshot(
            batteryPercent = 84,
            batteryTempDeciC = 316,
            ramTotalBytes = 8000L,
            ramAvailableBytes = 3200L,
            storageTotalBytes = 128_000_000_000L,
            storageAvailableBytes = 48_000_000_000L,
            uptimeMillis = 2L * 24L * 60L * 60_000L + 5L * 60L * 60_000L,
        )
        assertEquals("84%", formatHeaderMetricText(SystemInfoMetric.BATTERY, full, WeatherTempUnit.CELSIUS, Locale.US))
        assertEquals("60%", formatHeaderMetricText(SystemInfoMetric.RAM, full, WeatherTempUnit.CELSIUS, Locale.US))
        assertEquals("48 GB", formatHeaderMetricText(SystemInfoMetric.STORAGE, full, WeatherTempUnit.CELSIUS, Locale.US))
        assertEquals("32°C", formatHeaderMetricText(SystemInfoMetric.TEMPERATURE, full, WeatherTempUnit.CELSIUS, Locale.US))
        assertEquals("2d 5h", formatHeaderMetricText(SystemInfoMetric.UPTIME, full, WeatherTempUnit.CELSIUS, Locale.US))
    }

    @Test
    fun `resolveBatteryHealth maps BatteryManager constants`() {
        assertEquals(BatteryHealthKind.GOOD, resolveBatteryHealth(BatteryManager.BATTERY_HEALTH_GOOD))
        assertEquals(BatteryHealthKind.OVERHEAT, resolveBatteryHealth(BatteryManager.BATTERY_HEALTH_OVERHEAT))
        assertEquals(BatteryHealthKind.DEAD, resolveBatteryHealth(BatteryManager.BATTERY_HEALTH_DEAD))
        assertEquals(BatteryHealthKind.OVER_VOLTAGE, resolveBatteryHealth(BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE))
        assertEquals(BatteryHealthKind.COLD, resolveBatteryHealth(BatteryManager.BATTERY_HEALTH_COLD))
        assertEquals(BatteryHealthKind.UNKNOWN, resolveBatteryHealth(BatteryManager.BATTERY_HEALTH_UNKNOWN))
        assertEquals(BatteryHealthKind.UNKNOWN, resolveBatteryHealth(999))
    }
}

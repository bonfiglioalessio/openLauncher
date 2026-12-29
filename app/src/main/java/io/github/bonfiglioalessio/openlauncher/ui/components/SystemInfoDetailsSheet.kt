package io.github.bonfiglioalessio.openlauncher.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.BatteryHealthKind
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.SystemInfoMetric
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.SystemInfoSnapshot
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.formatBatteryTemperature
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.formatDurationReadable
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.formatReadableBytes
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherTempUnit
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk

@Composable
fun SystemInfoDetailsSheet(
    snapshot: SystemInfoSnapshot,
    tempUnit: WeatherTempUnit,
    onOpenBatterySettings: () -> Unit,
    onOpenStorageSettings: () -> Unit,
    onCustomizeMetrics: () -> Unit,
    onDismiss: () -> Unit,
) {
    val locale = rememberAppLocale()
    val batteryStatus = when {
        snapshot.isCharging -> stringResource(R.string.system_info_battery_charging)
        snapshot.isBatteryFull -> stringResource(R.string.system_info_battery_full)
        else -> stringResource(R.string.system_info_battery_discharging)
    }
    val batteryHealthLabel = when (snapshot.batteryHealth) {
        BatteryHealthKind.GOOD -> stringResource(R.string.system_info_battery_health_good)
        BatteryHealthKind.OVERHEAT -> stringResource(R.string.system_info_battery_health_overheat)
        BatteryHealthKind.DEAD -> stringResource(R.string.system_info_battery_health_dead)
        BatteryHealthKind.OVER_VOLTAGE -> stringResource(R.string.system_info_battery_health_over_voltage)
        BatteryHealthKind.COLD -> stringResource(R.string.system_info_battery_health_cold)
        BatteryHealthKind.UNKNOWN -> null
    }
    val chargeEtaLabel = snapshot.chargeTimeRemainingMs?.let { etaMs ->
        stringResource(R.string.system_info_charge_eta, formatDurationReadable(etaMs))
    }
    val batterySubtitle = buildList {
        add(batteryStatus)
        snapshot.batteryTempDeciC?.let { tempDeciC ->
            add(
                formatBatteryTemperature(
                    tempDeciC = tempDeciC,
                    unit = tempUnit,
                    locale = locale,
                    includeUnitSymbol = true,
                    oneDecimal = true,
                ),
            )
        }
        batteryHealthLabel?.let { add(it) }
        chargeEtaLabel?.let { add(it) }
    }.joinToString(" · ")

    Column(modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(SheetInk.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(
                        systemInfoMetricIconRes(SystemInfoMetric.BATTERY, isCharging = snapshot.isCharging),
                    ),
                    contentDescription = null,
                    tint = SheetInk,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.system_info_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = SheetInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = Build.MODEL.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = SheetInk.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (snapshot.batteryPercent >= 0) {
                SystemInfoBarRow(
                    iconRes = systemInfoMetricIconRes(SystemInfoMetric.BATTERY, isCharging = snapshot.isCharging),
                    label = stringResource(R.string.system_info_metric_battery),
                    value = "${snapshot.batteryPercent}%",
                    progress = (snapshot.batteryPercent / 100f).coerceIn(0f, 1f),
                    subtitle = batterySubtitle,
                )
            }
            if (snapshot.ramTotalBytes > 0L) {
                SystemInfoBarRow(
                    iconRes = systemInfoMetricIconRes(SystemInfoMetric.RAM),
                    label = stringResource(R.string.system_info_metric_ram),
                    value = "${snapshot.ramUsedPercent}%",
                    progress = (snapshot.ramUsedPercent / 100f).coerceIn(0f, 1f),
                    subtitle = stringResource(
                        R.string.system_info_memory_summary,
                        formatReadableBytes(snapshot.ramUsedBytes, binary = true, locale = locale),
                        formatReadableBytes(snapshot.ramTotalBytes, binary = true, locale = locale),
                        formatReadableBytes(snapshot.ramAvailableBytes, binary = true, locale = locale),
                    ),
                )
            }
            if (snapshot.storageTotalBytes > 0L) {
                SystemInfoBarRow(
                    iconRes = systemInfoMetricIconRes(SystemInfoMetric.STORAGE),
                    label = stringResource(R.string.system_info_metric_storage),
                    value = "${snapshot.storageUsedPercent}%",
                    progress = (snapshot.storageUsedPercent / 100f).coerceIn(0f, 1f),
                    subtitle = stringResource(
                        R.string.system_info_memory_summary,
                        formatReadableBytes(snapshot.storageUsedBytes, binary = false, locale = locale),
                        formatReadableBytes(snapshot.storageTotalBytes, binary = false, locale = locale),
                        formatReadableBytes(snapshot.storageAvailableBytes, binary = false, locale = locale),
                    ),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(systemInfoMetricIconRes(SystemInfoMetric.UPTIME)),
                    contentDescription = null,
                    tint = SheetInk.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.system_info_metric_uptime),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SheetInk,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formatDurationReadable(snapshot.uptimeMillis),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Medium,
                    color = SheetInk.copy(alpha = 0.82f),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = SheetInk.copy(alpha = 0.10f))
        Spacer(modifier = Modifier.height(4.dp))

        SystemInfoActionRow(
            iconRes = R.drawable.ic_sys_battery,
            label = stringResource(R.string.system_info_open_battery_settings),
            onClick = {
                onDismiss()
                onOpenBatterySettings()
            },
        )
        SystemInfoActionRow(
            iconRes = R.drawable.ic_sys_storage,
            label = stringResource(R.string.system_info_open_storage_settings),
            onClick = {
                onDismiss()
                onOpenStorageSettings()
            },
        )
        SystemInfoActionRow(
            iconRes = R.drawable.ic_settings,
            label = stringResource(R.string.system_info_customize_header),
            onClick = {
                onDismiss()
                onCustomizeMetrics()
            },
        )
    }
}

@Composable
private fun SystemInfoBarRow(
    iconRes: Int,
    label: String,
    value: String,
    progress: Float,
    subtitle: String,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = SheetInk.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = SheetInk,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = SheetInk,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(SheetInk.copy(alpha = 0.12f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(SheetInk.copy(alpha = 0.85f)),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = SheetInk.copy(alpha = 0.65f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SystemInfoActionRow(
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = SheetInk.copy(alpha = 0.9f),
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = SheetInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun HeaderSystemMetricsSheet(
    enabledMetrics: List<SystemInfoMetric>,
    onToggleMetric: (SystemInfoMetric, Boolean) -> Unit,
    description: String = stringResource(R.string.settings_clock_system_info_desc),
) {
    val enabledSet = enabledMetrics.toSet()
    Column(modifier = Modifier.padding(top = 6.dp, bottom = 12.dp)) {
        Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)) {
            Text(
                text = stringResource(R.string.settings_clock_system_info),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = SheetInk.copy(alpha = 0.68f),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        HorizontalDivider(color = SheetInk.copy(alpha = 0.10f))
        SystemInfoMetric.entries.forEach { metric ->
            val checked = metric in enabledSet
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleMetric(metric, !checked) }
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(systemInfoMetricIconRes(metric)),
                    contentDescription = null,
                    tint = SheetInk.copy(alpha = 0.88f),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = stringResource(metric.labelRes),
                    style = MaterialTheme.typography.bodyLarge,
                    color = SheetInk,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = checked,
                    onCheckedChange = { onToggleMetric(metric, it) },
                )
            }
        }
    }
}

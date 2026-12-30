package io.github.bonfiglioalessio.openlauncher.ui.components

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherSnapshot
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherTempUnit
import io.github.bonfiglioalessio.openlauncher.data.weather.formatWeatherTemperature
import io.github.bonfiglioalessio.openlauncher.data.weather.resolveWeatherConditionKind
import io.github.bonfiglioalessio.openlauncher.ui.settings.weatherTempUnitLabel
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk

@Composable
fun WeatherDetailsSheet(
    snapshot: WeatherSnapshot,
    tempUnit: WeatherTempUnit,
    nowMillis: Long,
    canOpenWeatherApp: Boolean,
    weatherAppLabel: String,
    onOpenWeatherApp: () -> Unit,
    onChooseWeatherApp: () -> Unit,
    onChooseTempUnit: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val locale = rememberAppLocale()
    val effectiveNowMillis = maxOf(nowMillis, System.currentTimeMillis())
    val conditionKind = resolveWeatherConditionKind(
        code = snapshot.conditionCode,
        nowSec = effectiveNowMillis / 1000L,
        sunRiseSec = snapshot.sunRiseSec,
        sunSetSec = snapshot.sunSetSec,
    )
    val tempFull = formatWeatherTemperature(
        tempKelvin = snapshot.tempKelvin,
        unit = tempUnit,
        locale = locale,
        includeUnitSymbol = true,
    )
    val title = if (snapshot.conditionLabel.isNotBlank()) {
        "$tempFull · ${snapshot.conditionLabel}"
    } else {
        tempFull
    }
    val updatedLabel = if ((effectiveNowMillis - snapshot.receivedAtMillis) < 60_000L) {
        stringResource(R.string.weather_updated_just_now)
    } else {
        val relative = DateUtils.getRelativeTimeSpanString(
            snapshot.receivedAtMillis,
            effectiveNowMillis,
            DateUtils.MINUTE_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE,
        ).toString()
        stringResource(R.string.weather_updated_ago, relative)
    }
    val subtitle = buildList {
        if (snapshot.location.isNotBlank()) add(snapshot.location)
        add(updatedLabel)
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
                    painter = painterResource(weatherConditionIconRes(conditionKind)),
                    contentDescription = null,
                    tint = SheetInk,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = SheetInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SheetInk.copy(alpha = 0.65f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (!canOpenWeatherApp) {
            Text(
                text = stringResource(R.string.weather_no_app_hint),
                style = MaterialTheme.typography.bodySmall,
                color = SheetInk.copy(alpha = 0.65f),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = SheetInk.copy(alpha = 0.10f))
        Spacer(modifier = Modifier.height(4.dp))

        if (canOpenWeatherApp) {
            WeatherDetailsRow(
                iconRes = R.drawable.ic_open_in_new,
                label = stringResource(R.string.weather_open_app_cd),
                onClick = {
                    onDismiss()
                    onOpenWeatherApp()
                },
            )
        }
        WeatherDetailsRow(
            iconRes = R.drawable.ic_apps,
            label = stringResource(R.string.settings_weather_app),
            subtitle = weatherAppLabel,
            onClick = {
                onDismiss()
                onChooseWeatherApp()
            },
        )
        WeatherDetailsRow(
            iconRes = R.drawable.ic_weather_clear_day,
            label = stringResource(R.string.settings_weather_unit),
            subtitle = weatherTempUnitLabel(tempUnit),
            onClick = {
                onDismiss()
                onChooseTempUnit()
            },
        )
        WeatherDetailsRow(
            iconRes = R.drawable.ic_settings,
            label = stringResource(R.string.weather_settings_action),
            onClick = {
                onDismiss()
                onOpenSettings()
            },
        )
    }
}

@Composable
private fun WeatherDetailsRow(
    iconRes: Int,
    label: String,
    subtitle: String? = null,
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = SheetInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SheetInk.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

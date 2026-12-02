package com.ykatchou.ylauncher.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ykatchou.ylauncher.ui.theme.HomeTextColor
import com.ykatchou.ylauncher.ui.theme.HomeTextColorDim
import com.ykatchou.ylauncher.ui.theme.WallpaperTextShadow
import com.ykatchou.ylauncher.util.ClockFontPreset
import com.ykatchou.ylauncher.util.resolveClockFontSpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ClockBatteryHeader(
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    clockFontPreset: String = ClockFontPreset.JOSEFIN_BOLD.id,
    clockFontCustomName: String? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var currentTimeMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var batteryPercent by remember { mutableIntStateOf(readBatteryPercent(context)) }

    DisposableEffect(context, lifecycleOwner) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_BATTERY_CHANGED -> {
                        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                        if (level >= 0 && scale > 0) {
                            batteryPercent = (level * 100) / scale
                        }
                    }
                    Intent.ACTION_TIME_TICK,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED,
                    -> {
                        currentTimeMs = System.currentTimeMillis()
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        var isRegistered = false

        fun register() {
            if (!isRegistered) {
                context.registerReceiver(receiver, filter)
                isRegistered = true
            }
            currentTimeMs = System.currentTimeMillis()
            batteryPercent = readBatteryPercent(context)
        }

        fun unregister() {
            if (isRegistered) {
                runCatching { context.unregisterReceiver(receiver) }
                isRegistered = false
            }
        }

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            register()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> register()
                Lifecycle.Event.ON_STOP -> unregister()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregister()
        }
    }

    val date = remember(currentTimeMs / 60_000L) { Date(currentTimeMs) }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEE d MMM", Locale.getDefault()) }
    val dateLabel = remember(date, batteryPercent) {
        val formattedDate = dateFormat.format(date).lowercase(Locale.getDefault()).replace(".", "")
        if (batteryPercent >= 0) "$formattedDate  $batteryPercent%" else formattedDate
    }

    val fontSpec = remember(clockFontPreset, clockFontCustomName) {
        resolveClockFontSpec(context, clockFontPreset)
    }
    val typography = MaterialTheme.typography
    val clockStyle = remember(typography, fontSpec) {
        typography.displayLarge.copy(
            fontFamily = fontSpec.fontFamily,
            fontWeight = fontSpec.fontWeight,
            shadow = WallpaperTextShadow,
        )
    }

    Column(modifier = modifier) {
        Text(
            text = timeFormat.format(date),
            style = clockStyle,
            color = HomeTextColor,
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClockClick,
            ),
        )
        Text(
            text = dateLabel,
            style = MaterialTheme.typography.labelLarge.copy(shadow = WallpaperTextShadow),
            color = HomeTextColorDim,
            modifier = Modifier
                .padding(top = 4.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDateClick,
                ),
        )
    }
}

private fun readBatteryPercent(context: Context): Int {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return -1
    val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    return if (pct in 0..100) pct else -1
}

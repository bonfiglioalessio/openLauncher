package com.ykatchou.ylauncher.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ykatchou.ylauncher.ui.theme.HomeTextColor
import com.ykatchou.ylauncher.ui.theme.WallpaperTextShadow
import com.ykatchou.ylauncher.util.ClockFontPreset
import com.ykatchou.ylauncher.util.ClockFontSpec
import com.ykatchou.ylauncher.util.ClockStyle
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
    clockStyle: String = ClockStyle.OUTLINE.id,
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
    val locale = Locale.getDefault()
    val hoursFormat = remember(locale) { SimpleDateFormat("HH", locale) }
    val minutesFormat = remember(locale) { SimpleDateFormat("mm", locale) }
    val dateFormat = remember(locale) { SimpleDateFormat("EEE d MMM", locale) }
    val dateAnnotated = remember(date, batteryPercent, locale) {
        val rawDate = dateFormat.format(date)
            .lowercase(locale)
            .replace(".", "")
            .replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
            }
        buildAnnotatedString {
            append(rawDate)
            if (batteryPercent >= 0) {
                withStyle(SpanStyle(color = HomeTextColor.copy(alpha = 0.50f))) {
                    append("  ·  ")
                }
                withStyle(SpanStyle(color = HomeTextColor.copy(alpha = 0.90f))) {
                    append("$batteryPercent%")
                }
            }
        }
    }

    val fontSpec = remember(clockFontPreset, clockFontCustomName) {
        resolveClockFontSpec(context, clockFontPreset)
    }
    val resolvedStyle = remember(clockStyle) { ClockStyle.fromId(clockStyle) }

    Column(modifier = modifier) {
        ClockTimeText(
            hours = hoursFormat.format(date),
            minutes = minutesFormat.format(date),
            fontSpec = fontSpec,
            style = resolvedStyle,
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClockClick,
            ),
        )
        Text(
            text = dateAnnotated,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.15).sp,
                fontFeatureSettings = "tnum",
                shadow = WallpaperTextShadow,
            ),
            color = HomeTextColor,
            modifier = Modifier
                .padding(top = 8.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDateClick,
                ),
        )
    }
}

@Composable
fun ClockTimeText(
    hours: String,
    minutes: String,
    fontSpec: ClockFontSpec,
    style: ClockStyle,
    scale: Float = 1f,
    modifier: Modifier = Modifier,
) {
    val baseStyle = MaterialTheme.typography.displayLarge
    when (style) {
        ClockStyle.CLASSIC,
        ClockStyle.MINIMAL,
        -> {
            val isMinimal = style == ClockStyle.MINIMAL
            val fontSizeSp = (if (isMinimal) 64f else 62f) * scale
            val lineHeightSp = (if (isMinimal) 66f else 64f) * scale
            val letterSpacingSp = (if (isMinimal) -0.5f else -1.2f) * scale
            val weight = if (isMinimal) FontWeight.Light else fontSpec.fontWeight
            val colonAlpha = if (isMinimal) 0.50f else 0.62f

            val textStyle = remember(baseStyle, fontSpec, weight, fontSizeSp, lineHeightSp, letterSpacingSp) {
                baseStyle.copy(
                    fontFamily = fontSpec.fontFamily,
                    fontWeight = weight,
                    fontSize = fontSizeSp.sp,
                    lineHeight = lineHeightSp.sp,
                    letterSpacing = letterSpacingSp.sp,
                    fontFeatureSettings = "tnum",
                    shadow = WallpaperTextShadow,
                )
            }
            val timeAnnotated = remember(hours, minutes, colonAlpha) {
                buildAnnotatedString {
                    append(hours)
                    withStyle(SpanStyle(color = HomeTextColor.copy(alpha = colonAlpha))) {
                        append(":")
                    }
                    append(minutes)
                }
            }
            Text(
                text = timeAnnotated,
                style = textStyle,
                color = HomeTextColor,
                modifier = modifier,
            )
        }

        ClockStyle.OUTLINE -> {
            val density = LocalDensity.current
            val strokePx = with(density) { (1.75f * scale).dp.toPx().coerceAtLeast(1f) }
            val outlineStyle = remember(baseStyle, fontSpec, strokePx, scale) {
                baseStyle.copy(
                    fontFamily = fontSpec.fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (64f * scale).sp,
                    lineHeight = (66f * scale).sp,
                    letterSpacing = (0.5f * scale).sp,
                    fontFeatureSettings = "tnum",
                    drawStyle = Stroke(width = strokePx, join = StrokeJoin.Round),
                )
            }
            val timeText = remember(hours, minutes) { "$hours:$minutes" }
            Box(modifier = modifier) {
                Text(
                    text = timeText,
                    style = outlineStyle,
                    color = Color.Black.copy(alpha = 0.38f),
                    modifier = Modifier.offset(y = (1f * scale).dp),
                )
                Text(
                    text = timeText,
                    style = outlineStyle,
                    color = HomeTextColor,
                )
            }
        }

        ClockStyle.STACKED -> {
            val lineSize = (58f * scale).sp
            val lineHeight = (54f * scale).sp
            val tracking = (-1.5f * scale).sp
            val hourStyle = remember(baseStyle, fontSpec, lineSize, lineHeight, tracking) {
                baseStyle.copy(
                    fontFamily = fontSpec.fontFamily,
                    fontWeight = fontSpec.fontWeight,
                    fontSize = lineSize,
                    lineHeight = lineHeight,
                    letterSpacing = tracking,
                    fontFeatureSettings = "tnum",
                    shadow = WallpaperTextShadow,
                )
            }
            val minStyle = remember(baseStyle, fontSpec, lineSize, lineHeight, tracking) {
                baseStyle.copy(
                    fontFamily = fontSpec.fontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = lineSize,
                    lineHeight = lineHeight,
                    letterSpacing = tracking,
                    fontFeatureSettings = "tnum",
                    shadow = WallpaperTextShadow,
                )
            }
            Column(modifier = modifier) {
                Text(text = hours, style = hourStyle, color = HomeTextColor)
                Text(text = minutes, style = minStyle, color = HomeTextColor.copy(alpha = 0.85f))
            }
        }
    }
}

private fun readBatteryPercent(context: Context): Int {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return -1
    val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    return if (pct in 0..100) pct else -1
}

package io.github.bonfiglioalessio.openlauncher.ui.components

import android.content.Context
import android.content.pm.LauncherApps
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.notification.formatNotificationBadge
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColorDim
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperTextShadow
import io.github.bonfiglioalessio.openlauncher.util.AppIconCache

val LocalIconPackKey = compositionLocalOf<String?> { null }

@Composable
fun AppIcon(
    app: AppInfo,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val sizePx = with(density) { size.roundToPx() }
    val densityDpi = context.resources.displayMetrics.densityDpi
    val iconPackKey = LocalIconPackKey.current

    val launcherApps = remember(context) {
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    }
    var iconBitmap by remember(app.appKey, sizePx, iconPackKey) {
        mutableStateOf(AppIconCache.getIfCached(app.packageName, app.userSerialNumber, sizePx))
    }
    if (iconBitmap == null) {
        LaunchedEffect(app.appKey, sizePx, iconPackKey) {
            iconBitmap = AppIconCache.loadIcon(
                launcherApps = launcherApps,
                packageName = app.packageName,
                activityClassName = app.activityClassName,
                userHandle = app.userHandle,
                userSerialNumber = app.userSerialNumber,
                sizePx = sizePx,
                densityDpi = densityDpi,
                packageManager = context.packageManager,
                appLabel = app.appLabel,
            )
        }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = iconBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                modifier = Modifier.size(size),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppRow(
    app: AppInfo,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    subtitle: String? = null,
    notificationCount: Int = 0,
    iconSize: Dp = 32.dp,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val rippleIndication = remember { ripple(color = HomeTextColor.copy(alpha = 0.2f)) }
    val typography = MaterialTheme.typography
    val labelStyle = remember(typography) {
        typography.bodyLarge.copy(shadow = WallpaperTextShadow)
    }
    val subtitleStyle = remember(typography) {
        typography.bodySmall.copy(shadow = WallpaperTextShadow)
    }
    val badgeStyle = remember(typography) {
        typography.labelSmall.copy(
            fontSize = 10.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum",
        )
    }
    val badgeLabel = formatNotificationBadge(notificationCount)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                interactionSource = interactionSource,
                indication = rippleIndication,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.Center) {
            AppIcon(app = app, size = iconSize)
            if (badgeLabel != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 5.dp, y = (-4).dp)
                        .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                        .background(
                            color = HomeTextColor,
                            shape = CircleShape,
                        )
                        .border(
                            width = 1.5.dp,
                            color = Color(0xE60D0D10),
                            shape = CircleShape,
                        )
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeLabel,
                        style = badgeStyle,
                        color = Color(0xFF0D0D10),
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(18.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.appLabel,
                style = labelStyle,
                color = HomeTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = subtitleStyle,
                    color = HomeTextColorDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

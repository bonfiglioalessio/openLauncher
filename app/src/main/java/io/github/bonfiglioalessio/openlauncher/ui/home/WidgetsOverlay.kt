package io.github.bonfiglioalessio.openlauncher.ui.home

import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_OVERLAY_WIDGETS
import io.github.bonfiglioalessio.openlauncher.data.model.StoredOverlayWidget
import io.github.bonfiglioalessio.openlauncher.data.model.WIDGET_CORNER_RADIUS_AUTO
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetOverlayHeight
import io.github.bonfiglioalessio.openlauncher.data.widget.HomeWidgetHostManager
import io.github.bonfiglioalessio.openlauncher.data.widget.OpenLauncherAppWidgetHostView
import io.github.bonfiglioalessio.openlauncher.ui.components.OverlayHeader
import io.github.bonfiglioalessio.openlauncher.ui.components.OverlayHeaderIconAction
import io.github.bonfiglioalessio.openlauncher.ui.components.OverlayHeaderTextAction
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberOverlayHeaderHorizontalPadding
import io.github.bonfiglioalessio.openlauncher.ui.components.overlayTopFade
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColorDim
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalWallpaperBlur
import io.github.bonfiglioalessio.openlauncher.ui.theme.homeControlSurface
import io.github.bonfiglioalessio.openlauncher.ui.theme.pageControlFill
import io.github.bonfiglioalessio.openlauncher.ui.theme.pageScrimAlpha
import kotlin.math.roundToInt

@Composable
fun WidgetsOverlay(
    widgets: List<ResolvedOverlayWidget>,
    hostManager: HomeWidgetHostManager?,
    monochromeTheme: Boolean,
    cornerRadiusDp: Int = WIDGET_CORNER_RADIUS_AUTO,
    onOpenWidgetPicker: () -> Unit,
    onReorder: (List<StoredOverlayWidget>) -> Unit,
    onHeightChange: (appWidgetId: Int, height: WidgetOverlayHeight) -> Unit,
    onReconfigure: (appWidgetId: Int) -> Unit,
    onRemove: (appWidgetId: Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editMode by remember { mutableStateOf(false) }
    val canAddMore = widgets.size < MAX_OVERLAY_WIDGETS

    BackHandler {
        if (editMode) {
            editMode = false
        } else {
            onClose()
        }
    }

    val context = LocalContext.current
    val density = LocalDensity.current
    val headerPad = rememberOverlayHeaderHorizontalPadding()
    val horizontalPad = rememberOverlayHorizontalPadding()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = pageScrimAlpha(0.78f, LocalWallpaperBlur.current.isOn)))
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
            .navigationBarsPadding(),
    ) {
        OverlayHeader(
            title = stringResource(R.string.chip_widgets),
            onBack = onClose,
            modifier = Modifier.padding(horizontal = headerPad),
            count = widgets.size,
        ) {
            if (widgets.isNotEmpty()) {
                OverlayHeaderTextAction(
                    text = stringResource(
                        if (editMode) R.string.widgets_overlay_done else R.string.widgets_overlay_edit,
                    ),
                    onClick = { editMode = !editMode },
                )
            }
            if (hostManager != null && canAddMore) {
                OverlayHeaderIconAction(
                    icon = R.drawable.ic_add,
                    contentDescription = stringResource(R.string.edit_widgets_add),
                    onClick = onOpenWidgetPicker,
                )
            }
        }

        if (widgets.isEmpty() || hostManager == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad)
                    .padding(top = 40.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_widgets),
                    contentDescription = null,
                    tint = HomeTextColorDim,
                    modifier = Modifier.size(32.dp),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.widgets_overlay_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = HomeTextColor,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.widgets_overlay_empty_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HomeTextColorDim,
                )
                if (hostManager != null) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier
                            .homeControlSurface(
                                fill = pageControlFill(Color.White.copy(alpha = 0.14f)),
                                rim = Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable(role = Role.Button, onClick = onOpenWidgetPicker)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = null,
                            tint = HomeTextColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.edit_widgets_add),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = HomeTextColor,
                        )
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.height(12.dp))
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .overlayTopFade(scrollState)
                    .verticalScroll(scrollState)
                    // Inside the scroll, so the edit frame can extend past the widget into the margin.
                    .padding(horizontal = horizontalPad)
                    .padding(top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                widgets.forEachIndexed { index, widget ->
                    val appWidgetId = widget.stored.appWidgetId
                    key(appWidgetId) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (editMode) Modifier.widgetEditFrame() else Modifier),
                        ) {
                            if (editMode) {
                                val label = remember(appWidgetId, widget.info) {
                                    runCatching { widget.info.loadLabel(context.packageManager) }
                                        .getOrNull()
                                        ?.takeIf { it.isNotBlank() }
                                        ?: widget.stored.packageName
                                }
                                OverlayWidgetEditBar(
                                    label = label,
                                    selectedHeight = widget.stored.height,
                                    canMoveUp = index > 0,
                                    canMoveDown = index < widgets.lastIndex,
                                    isReconfigurable = widget.isReconfigurable,
                                    onMoveUp = {
                                        val next = widgets.map { it.stored }.toMutableList()
                                        val moved = next.removeAt(index)
                                        next.add(index - 1, moved)
                                        onReorder(next)
                                    },
                                    onMoveDown = {
                                        val next = widgets.map { it.stored }.toMutableList()
                                        val moved = next.removeAt(index)
                                        next.add(index + 1, moved)
                                        onReorder(next)
                                    },
                                    onHeightChange = { preset -> onHeightChange(appWidgetId, preset) },
                                    onReconfigure = { onReconfigure(appWidgetId) },
                                    onRemove = { onRemove(appWidgetId) },
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            var widthDp by remember(appWidgetId) { mutableIntStateOf(0) }
                            val heightDp = widget.stored.height.heightDp
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(heightDp.dp)
                                    .onSizeChanged { size ->
                                        val wDp = with(density) { size.width.toDp().value.roundToInt() }
                                        if (wDp > 0 && wDp != widthDp) {
                                            widthDp = wDp
                                        }
                                    },
                            ) {
                                val syncHostView: (FrameLayout) -> Unit = { container ->
                                    val hostView = hostManager.getOrCreateHostView(
                                        appWidgetId = appWidgetId,
                                        info = widget.info,
                                        detachFromExistingParent = false,
                                    )
                                    hostManager.attachHostViewToContainer(container, hostView)
                                    (hostView as? OpenLauncherAppWidgetHostView)?.apply {
                                        onLongPressWidget = { editMode = true }
                                        interactionsEnabled = !editMode
                                        handOffScrollAtEdges = true
                                    }
                                    hostManager.applyHostViewTheme(hostView, monochromeTheme)
                                    hostManager.applyHostViewCornerRadius(hostView, cornerRadiusDp)
                                    if (widthDp > 0) {
                                        hostManager.updateHostViewSize(
                                            view = hostView,
                                            widthDp = widthDp,
                                            heightDp = heightDp,
                                        )
                                    }
                                }
                                AndroidView(
                                    factory = { ctx -> FrameLayout(ctx).also(syncHostView) },
                                    update = syncHostView,
                                    onReset = { container ->
                                        hostManager.detachHostViewFromContainer(container)
                                    },
                                    onRelease = { container ->
                                        hostManager.detachHostViewFromContainer(container)
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val EditFrameOutset = 10.dp

/**
 * One outline around the edit controls and their widget. It is drawn into the side margin rather
 * than padding the content, so entering edit mode never changes the widget's width.
 */
private fun Modifier.widgetEditFrame(): Modifier = drawBehind {
    val outset = EditFrameOutset.toPx()
    drawRoundRect(
        color = HomeTextColor.copy(alpha = 0.35f),
        topLeft = Offset(-outset, 0f),
        size = Size(size.width + outset * 2, size.height),
        cornerRadius = CornerRadius(24.dp.toPx()),
        style = Stroke(width = 1.dp.toPx()),
    )
}.padding(vertical = EditFrameOutset)

@Composable
private fun OverlayWidgetEditBar(
    label: String,
    selectedHeight: WidgetOverlayHeight,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    isReconfigurable: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onHeightChange: (WidgetOverlayHeight) -> Unit,
    onReconfigure: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = HomeTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onMoveUp,
                enabled = canMoveUp,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = stringResource(R.string.widgets_overlay_move_up),
                    tint = HomeTextColor.copy(alpha = if (canMoveUp) 0.9f else 0.3f),
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer { rotationZ = 90f },
                )
            }
            IconButton(
                onClick = onMoveDown,
                enabled = canMoveDown,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = stringResource(R.string.widgets_overlay_move_down),
                    tint = HomeTextColor.copy(alpha = if (canMoveDown) 0.9f else 0.3f),
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer { rotationZ = -90f },
                )
            }
            if (isReconfigurable) {
                IconButton(
                    onClick = onReconfigure,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings),
                        contentDescription = stringResource(R.string.edit_widgets_reconfigure_cd),
                        tint = HomeTextColor.copy(alpha = 0.9f),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = stringResource(R.string.action_remove),
                    tint = HomeTextColor.copy(alpha = 0.9f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            WidgetOverlayHeight.entries.forEach { preset ->
                val isSelected = preset == selectedHeight
                val chipShape = RoundedCornerShape(8.dp)
                Text(
                    text = stringResource(overlayWidgetHeightLabelRes(preset)),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) HomeTextColor else HomeTextColorDim,
                    modifier = Modifier
                        .clip(chipShape)
                        .background(
                            if (isSelected) Color.White.copy(alpha = 0.22f)
                            else Color.White.copy(alpha = 0.06f),
                        )
                        .border(
                            1.dp,
                            Color.White.copy(alpha = if (isSelected) 0.4f else 0.12f),
                            chipShape,
                        )
                        .clickable(role = Role.Button) { onHeightChange(preset) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

private fun overlayWidgetHeightLabelRes(preset: WidgetOverlayHeight): Int = when (preset) {
    WidgetOverlayHeight.COMPACT -> R.string.widget_height_compact
    WidgetOverlayHeight.MEDIUM -> R.string.widget_height_medium
    WidgetOverlayHeight.LARGE -> R.string.widget_height_large
    WidgetOverlayHeight.EXTRA_LARGE -> R.string.widget_height_extra_large
}

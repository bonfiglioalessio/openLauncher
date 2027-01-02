package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Drives a drag-to-reorder interaction started from a dedicated handle inside a [LazyColumn]
 * item. Item order changes optimistically as the dragged item's midpoint crosses a neighbor's
 * midpoint; [onMove] is expected to mutate the backing list in place (e.g. removeAt/add on a
 * SnapshotStateList).
 *
 * [canAcceptDrop] marks pairs where the target (e.g. a folder) can absorb the dragged item.
 * Only the middle half of such a target merges: while the dragged item's midpoint is there,
 * [hoveredDropTargetIndex] reports it for highlighting and releasing fires [onDropOnTarget].
 * Carrying the item on into the far quarter reorders past the target, so it stays possible to
 * place items above or below it.
 */
class DragDropListState(
    private val listState: LazyListState,
    private val scope: CoroutineScope,
    private val canAcceptDrop: (from: Int, target: Int) -> Boolean = { _, _ -> false },
    private val canMoveTo: (index: Int) -> Boolean = { true },
    private val onMove: (from: Int, to: Int) -> Unit,
    private val onDropOnTarget: (from: Int, target: Int) -> Unit = { _, _ -> },
) {
    var draggingItemIndex by mutableStateOf<Int?>(null)
        private set

    var hoveredDropTargetIndex by mutableStateOf<Int?>(null)
        private set

    private var draggingItemDraggedDelta by mutableFloatStateOf(0f)
    private var draggingItemInitialOffset by mutableIntStateOf(0)

    private val draggingItemOffset: Float
        get() = draggingItemLayoutInfo?.let { item ->
            draggingItemInitialOffset + draggingItemDraggedDelta - item.offset
        } ?: 0f

    private val draggingItemLayoutInfo
        get() = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == draggingItemIndex }

    private var previousIndexOfDraggedItem by mutableStateOf<Int?>(null)
    private val previousItemOffset = Animatable(0f)

    fun onDragStart(index: Int) {
        val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: return
        draggingItemIndex = index
        draggingItemInitialOffset = item.offset
    }

    fun onDragInterrupted() {
        val index = draggingItemIndex
        val dropTarget = hoveredDropTargetIndex
        if (index != null && dropTarget != null) {
            onDropOnTarget(index, dropTarget)
        } else if (index != null) {
            previousIndexOfDraggedItem = index
            val startOffset = draggingItemOffset
            scope.launch {
                previousItemOffset.snapTo(startOffset)
                previousItemOffset.animateTo(0f, tween(300))
                previousIndexOfDraggedItem = null
            }
        }
        draggingItemDraggedDelta = 0f
        draggingItemIndex = null
        draggingItemInitialOffset = 0
        hoveredDropTargetIndex = null
    }

    fun onDrag(deltaY: Float) {
        draggingItemDraggedDelta += deltaY

        val draggingItem = draggingItemLayoutInfo ?: return
        val startOffset = draggingItem.offset + draggingItemOffset
        val endOffset = startOffset + draggingItem.size
        val middleOffset = startOffset + (endOffset - startOffset) / 2f

        val targetItem = listState.layoutInfo.visibleItemsInfo.find { item ->
            middleOffset.toInt() in item.offset..(item.offset + item.size) &&
                draggingItem.index != item.index
        }

        if (targetItem == null) {
            hoveredDropTargetIndex = null
            return
        }

        if (!canMoveTo(targetItem.index)) {
            hoveredDropTargetIndex = null
            return
        }
        if (canAcceptDrop(draggingItem.index, targetItem.index)) {
            val mergeMargin = targetItem.size / 4f
            val mergeStart = targetItem.offset + mergeMargin
            val mergeEnd = targetItem.offset + targetItem.size - mergeMargin
            if (middleOffset in mergeStart..mergeEnd) {
                hoveredDropTargetIndex = targetItem.index
                return
            }
            val isPastTarget = if (draggingItem.index < targetItem.index) {
                middleOffset > mergeEnd
            } else {
                middleOffset < mergeStart
            }
            if (!isPastTarget) {
                hoveredDropTargetIndex = null
                return
            }
        }

        hoveredDropTargetIndex = null
        keepScrollPosition(draggingItem.index, targetItem.index)
        onMove(draggingItem.index, targetItem.index)
        draggingItemIndex = targetItem.index
    }

    // LazyColumn anchors its scroll to the first visible item's key, so moving that item would
    // drag the viewport along with it and push the dragged row off screen.
    private fun keepScrollPosition(from: Int, to: Int) {
        val firstIndex = listState.firstVisibleItemIndex
        if (from == firstIndex || to == firstIndex) {
            listState.requestScrollToItem(firstIndex, listState.firstVisibleItemScrollOffset)
        }
    }

    fun offsetForItem(index: Int): IntOffset = when (index) {
        draggingItemIndex -> IntOffset(0, draggingItemOffset.toInt())
        previousIndexOfDraggedItem -> IntOffset(0, previousItemOffset.value.toInt())
        else -> IntOffset.Zero
    }
}

@Composable
fun rememberDragDropListState(
    listState: LazyListState,
    canAcceptDrop: (from: Int, target: Int) -> Boolean = { _, _ -> false },
    canMoveTo: (index: Int) -> Boolean = { true },
    onDropOnTarget: (from: Int, target: Int) -> Unit = { _, _ -> },
    onMove: (from: Int, to: Int) -> Unit,
): DragDropListState {
    val scope = rememberCoroutineScope()
    val currentCanAcceptDrop by rememberUpdatedState(canAcceptDrop)
    val currentCanMoveTo by rememberUpdatedState(canMoveTo)
    val currentOnDropOnTarget by rememberUpdatedState(onDropOnTarget)
    val currentOnMove by rememberUpdatedState(onMove)
    return remember(listState) {
        DragDropListState(
            listState = listState,
            scope = scope,
            canAcceptDrop = { from, target -> currentCanAcceptDrop(from, target) },
            canMoveTo = { index -> currentCanMoveTo(index) },
            onMove = { from, to -> currentOnMove(from, to) },
            onDropOnTarget = { from, target -> currentOnDropOnTarget(from, target) },
        )
    }
}

/**
 * Attach to a small drag-handle icon inside an item; [index] is that item's current position.
 *
 * Keyed only on [dragDropListState] (not [index]): the dragged item's own index keeps changing
 * mid-gesture as it swaps past neighbors, and keying on it would cancel/restart the active
 * gesture-detector coroutine on every swap, stalling the drag until the finger lifts and
 * re-touches. [rememberUpdatedState] keeps [onDragStart] reading the latest index without
 * needing to restart the gesture.
 */
@Composable
fun Modifier.dragHandle(dragDropListState: DragDropListState, index: Int): Modifier {
    val currentIndex = rememberUpdatedState(index)
    return this.pointerInput(dragDropListState) {
        detectDragGestures(
            onDragStart = { dragDropListState.onDragStart(currentIndex.value) },
            onDrag = { change, dragAmount ->
                change.consume()
                dragDropListState.onDrag(dragAmount.y)
            },
            onDragEnd = { dragDropListState.onDragInterrupted() },
            onDragCancel = { dragDropListState.onDragInterrupted() },
        )
    }
}

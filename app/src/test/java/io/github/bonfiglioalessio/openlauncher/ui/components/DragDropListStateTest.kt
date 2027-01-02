package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.ui.unit.IntOffset
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DragDropListStateTest {

    @Test
    fun `dropping item onto folder target skips settle animation on vacated index`() = runTest {
        val item0 = mockk<LazyListItemInfo> {
            every { index } returns 0
            every { offset } returns 0
            every { size } returns 100
        }
        val item1 = mockk<LazyListItemInfo> {
            every { index } returns 1
            every { offset } returns 100
            every { size } returns 100
        }
        val layoutInfo = mockk<LazyListLayoutInfo> {
            every { visibleItemsInfo } returns listOf(item0, item1)
        }
        val listState = mockk<LazyListState> {
            every { this@mockk.layoutInfo } returns layoutInfo
        }

        val drops = mutableListOf<Pair<Int, Int>>()
        val moves = mutableListOf<Pair<Int, Int>>()
        val state = DragDropListState(
            listState = listState,
            scope = this,
            canAcceptDrop = { _, target -> target == 1 },
            onMove = { from, to -> moves.add(from to to) },
            onDropOnTarget = { from, target -> drops.add(from to target) },
        )

        state.onDragStart(0)
        state.onDrag(110f)
        assertEquals(1, state.hoveredDropTargetIndex)

        state.onDragInterrupted()
        runCurrent()

        assertEquals(listOf(0 to 1), drops)
        assertEquals(emptyList<Pair<Int, Int>>(), moves)
        assertEquals(IntOffset.Zero, state.offsetForItem(0))
    }

    @Test
    fun `dragging up past a folder at the top reorders instead of merging`() = runTest {
        val moves = mutableListOf<Pair<Int, Int>>()
        val drops = mutableListOf<Pair<Int, Int>>()
        val state = folderListState(folderIndex = 0, moves = moves, drops = drops)

        state.onDragStart(1)
        state.onDrag(-100f)
        assertEquals(0, state.hoveredDropTargetIndex)

        state.onDrag(-30f)
        assertEquals(null, state.hoveredDropTargetIndex)
        assertEquals(listOf(1 to 0), moves)

        state.onDragInterrupted()
        runCurrent()
        assertEquals(emptyList<Pair<Int, Int>>(), drops)
    }

    @Test
    fun `dragging down past a folder at the bottom reorders instead of merging`() = runTest {
        val moves = mutableListOf<Pair<Int, Int>>()
        val state = folderListState(folderIndex = 1, moves = moves)

        state.onDragStart(0)
        state.onDrag(30f)
        assertEquals(null, state.hoveredDropTargetIndex)
        assertEquals(emptyList<Pair<Int, Int>>(), moves)

        state.onDrag(100f)
        assertEquals(listOf(0 to 1), moves)
    }

    private fun TestScope.folderListState(
        folderIndex: Int,
        moves: MutableList<Pair<Int, Int>>,
        drops: MutableList<Pair<Int, Int>> = mutableListOf(),
    ): DragDropListState {
        val items = List(2) { position ->
            mockk<LazyListItemInfo> {
                every { index } returns position
                every { offset } returns position * 100
                every { size } returns 100
            }
        }
        val layoutInfo = mockk<LazyListLayoutInfo> {
            every { visibleItemsInfo } returns items
        }
        val listState = mockk<LazyListState> {
            every { this@mockk.layoutInfo } returns layoutInfo
            every { firstVisibleItemIndex } returns 0
            every { firstVisibleItemScrollOffset } returns 0
            every { requestScrollToItem(any(), any()) } returns Unit
        }
        return DragDropListState(
            listState = listState,
            // The settle animation after a reorder needs a frame clock.
            scope = CoroutineScope(backgroundScope.coroutineContext + BroadcastFrameClock()),
            canAcceptDrop = { _, target -> target == folderIndex },
            onMove = { from, to -> moves.add(from to to) },
            onDropOnTarget = { from, target -> drops.add(from to target) },
        )
    }
}


package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.unit.IntOffset
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
            canAcceptDrop = { it == 1 },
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
}

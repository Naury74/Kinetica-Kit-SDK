package com.naury.kinetica.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LoadMoreTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `끝까지 남은 수로 끝을 판단하고 배치 전에는 부르지 않는다`() {
        val view = IntSize(100, 100)
        assertThat(nearEnd(IntSize.Zero, 0, null, 5)).isFalse()
        assertThat(nearEnd(view, 0, null, 5)).isTrue()
        assertThat(nearEnd(view, 20, 14, 5)).isTrue()
        assertThat(nearEnd(view, 20, 13, 5)).isFalse()
        assertThat(nearEnd(view, 20, 19, -3)).isTrue()
    }

    /** 한 번에 [page]개씩, [pages]쪽까지 주는 가짜 서버. 동시에 몇 번 불렸는지도 센다. */
    private class FakeSource(val page: Int, val pages: Int) {
        val items = mutableStateListOf<Int>()
        var calls = 0
        var inFlight = 0
        var maxInFlight = 0
        var failNext = false

        suspend fun load(): Boolean {
            calls++
            inFlight++
            maxInFlight = maxOf(maxInFlight, inFlight)
            try {
                kotlinx.coroutines.yield()
                if (failNext) {
                    failNext = false
                    error("네트워크")
                }
                val start = items.size
                items.addAll(start until start + page)
                return items.size < page * pages
            } finally {
                inFlight--
            }
        }
    }

    @Test
    fun `화면이 덜 차면 찰 때까지 이어 부르고 한 번에 하나만 부른다`() {
        val source = FakeSource(page = 3, pages = 10)
        compose.setContent {
            val list = rememberLazyListState()
            val more = rememberKLoadMoreState(list, threshold = 2) { source.load() }
            LazyColumn(Modifier.size(200.dp, 400.dp), state = list) {
                items(source.items, key = { it }) { BasicText("행 $it", Modifier.height(50.dp)) }
                kLoadMoreFooter(more)
            }
        }
        compose.waitForIdle()
        // 400dp에 50dp 행이 8개 보이고 끝에서 2개 이하가 남지 않을 만큼 채운다.
        assertThat(source.items.size).isAtLeast(9)
        assertThat(source.items.size).isLessThan(30)
        assertThat(source.maxInFlight).isEqualTo(1)
        val before = source.calls
        compose.waitForIdle()
        assertThat(source.calls).isEqualTo(before)
    }

    @Test
    fun `끝까지 스크롤하면 다음 쪽을 부르고 끝이면 끝 문구를 보인다`() {
        val source = FakeSource(page = 10, pages = 2)
        compose.setContent {
            val list = rememberLazyListState()
            val more = rememberKLoadMoreState(list) { source.load() }
            LazyColumn(Modifier.size(200.dp, 400.dp).testTag("list"), state = list) {
                items(source.items, key = { it }) { BasicText("행 $it", Modifier.height(100.dp)) }
                kLoadMoreFooter(more)
            }
        }
        compose.waitForIdle()
        assertThat(source.items).hasSize(10)
        compose.onNodeWithTag("list").performScrollToIndex(source.items.size)
        compose.waitForIdle()
        assertThat(source.items).hasSize(20)
        compose.onNodeWithTag("list").performScrollToIndex(source.items.size)
        compose.onNodeWithText("You've reached the end").assertExists()
        assertThat(source.calls).isEqualTo(2)
    }

    @Test
    fun `실패하면 다시 시도 버튼을 보이고 누르면 다시 부른다`() {
        val source = FakeSource(page = 20, pages = 2).apply { failNext = true }
        lateinit var state: KLoadMoreState
        compose.setContent {
            val list = rememberLazyListState()
            state = rememberKLoadMoreState(list) { source.load() }
            LazyColumn(Modifier.size(200.dp, 400.dp), state = list) {
                items(source.items, key = { it }) { BasicText("행 $it", Modifier.height(50.dp)) }
                kLoadMoreFooter(state)
            }
        }
        compose.waitForIdle()
        assertThat(state.status).isEqualTo(KLoadMoreStatus.Error)
        assertThat(state.error).hasMessageThat().isEqualTo("네트워크")
        compose.onNodeWithText("Couldn't load more").assertExists()
        // 실패 상태에서는 저절로 다시 부르지 않는다.
        assertThat(source.calls).isEqualTo(1)
        compose.onNodeWithText("Try again").performClick()
        compose.waitForIdle()
        assertThat(source.items).hasSize(20)
        assertThat(state.status).isEqualTo(KLoadMoreStatus.Idle)
    }

    @Test
    fun `불러오는 중에 여러 번 불러도 한 번만 부르고 초기화하면 다시 부른다`() {
        val gate = CompletableDeferred<Unit>()
        var calls = 0
        lateinit var state: KLoadMoreState
        compose.setContent {
            val list = rememberLazyListState()
            state = rememberKLoadMoreState(list) {
                calls++
                gate.await()
                false
            }
            LazyColumn(Modifier.size(200.dp, 400.dp), state = list) { kLoadMoreFooter(state, showEnd = false) }
        }
        compose.waitForIdle()
        compose.runOnIdle {
            assertThat(state.isLoading).isTrue()
            repeat(5) { state.loadMore() }
            state.retry()
        }
        assertThat(calls).isEqualTo(1)
        gate.complete(Unit)
        compose.waitForIdle()
        assertThat(state.isEndReached).isTrue()
        compose.onNodeWithText("You've reached the end").assertDoesNotExist()
        compose.runOnIdle { state.reset() }
        compose.waitForIdle()
        assertThat(calls).isEqualTo(2)
    }

    @Test
    fun `격자와 엇갈린 격자에서도 끝 바닥글이 한 줄을 차지하고 이어 부른다`() {
        val grid = FakeSource(page = 4, pages = 3)
        val staggered = FakeSource(page = 4, pages = 3)
        compose.setContent {
            Row {
                val gridState = rememberLazyGridState()
                val gridMore = rememberKLoadMoreState(gridState, threshold = 1) { grid.load() }
                LazyVerticalGrid(GridCells.Fixed(2), Modifier.size(200.dp, 400.dp), gridState) {
                    items(grid.items, key = { it }) { BasicText("칸 $it", Modifier.height(60.dp)) }
                    kLoadMoreFooter(gridMore, Modifier.testTag("grid-footer"))
                }
                val stagState = rememberLazyStaggeredGridState()
                val stagMore = rememberKLoadMoreState(stagState, threshold = 1) { staggered.load() }
                LazyVerticalStaggeredGrid(StaggeredGridCells.Fixed(2), Modifier.size(200.dp, 400.dp), stagState) {
                    items(staggered.items, key = { it }) { BasicText("판 $it", Modifier.height((40 + it % 3 * 30).dp)) }
                    kLoadMoreFooter(stagMore, Modifier.testTag("stag-footer"))
                }
            }
        }
        compose.waitForIdle()
        assertThat(grid.items.size).isAtLeast(12)
        assertThat(staggered.items.size).isAtLeast(8)
        assertThat(grid.maxInFlight).isEqualTo(1)
        compose.onNodeWithTag("grid-footer").assertExists()
    }

    @Test
    fun `회전 뒤에도 끝에 닿은 목록은 다시 부르지 않는다`() {
        val restore = StateRestorationTester(compose)
        var calls = 0
        lateinit var state: KLoadMoreState
        restore.setContent {
            val list = rememberLazyListState()
            state = rememberKLoadMoreState(list) {
                calls++
                false
            }
            LazyColumn(Modifier.size(200.dp, 400.dp), state = list) { kLoadMoreFooter(state) }
        }
        compose.waitForIdle()
        assertThat(state.isEndReached).isTrue()
        assertThat(calls).isEqualTo(1)
        restore.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertThat(state.isEndReached).isTrue()
        assertThat(calls).isEqualTo(1)
    }

    @Test
    fun `회전 때 불러오는 중이었으면 되살린 뒤 다시 부른다`() {
        val restore = StateRestorationTester(compose)
        val gate = CompletableDeferred<Unit>()
        var calls = 0
        lateinit var state: KLoadMoreState
        restore.setContent {
            val list = rememberLazyListState()
            state = rememberKLoadMoreState(list) {
                calls++
                if (calls == 1) gate.await()
                false
            }
            LazyColumn(Modifier.size(200.dp, 400.dp), state = list) { kLoadMoreFooter(state) }
        }
        compose.waitForIdle()
        assertThat(state.isLoading).isTrue()
        restore.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertThat(calls).isEqualTo(2)
        assertThat(state.isEndReached).isTrue()
    }

    @Test
    fun `초기화 뒤 취소를 무시하고 끝난 옛 불러오기는 상태를 덮어쓰지 않는다`() {
        val oldGate = CompletableDeferred<Unit>()
        val newGate = CompletableDeferred<Unit>()
        var calls = 0
        lateinit var state: KLoadMoreState
        compose.setContent {
            val list = rememberLazyListState()
            state = rememberKLoadMoreState(list) {
                calls++
                if (calls == 1) {
                    withContext(NonCancellable) { oldGate.await() }
                    false
                } else {
                    newGate.await()
                    true
                }
            }
            LazyColumn(Modifier.size(200.dp, 400.dp), state = list) { kLoadMoreFooter(state) }
        }
        compose.waitForIdle()
        compose.runOnIdle { state.reset() }
        compose.waitForIdle()
        assertThat(calls).isEqualTo(2)
        oldGate.complete(Unit)
        compose.waitForIdle()
        // 옛 작업은 끝이라고 했지만 지금 작업은 아직 불러오는 중이다.
        assertThat(state.status).isEqualTo(KLoadMoreStatus.Loading)
        newGate.complete(Unit)
        compose.waitForIdle()
        assertThat(state.isEndReached).isFalse()
    }

    @Test
    fun `곧바로 끝나는 불러오기도 결과를 남긴다`() {
        lateinit var state: KLoadMoreState
        compose.setContent {
            val list = rememberLazyListState()
            state = rememberKLoadMoreState(list) { false }
            LazyColumn(Modifier.size(200.dp, 400.dp), state = list) { kLoadMoreFooter(state) }
        }
        compose.waitForIdle()
        assertThat(state.isEndReached).isTrue()
    }
}

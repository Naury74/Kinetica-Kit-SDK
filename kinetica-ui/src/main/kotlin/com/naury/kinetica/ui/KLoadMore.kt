package com.naury.kinetica.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.unit.IntSize
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/** 목록 끝 자동 불러오기의 상태 */
public enum class KLoadMoreStatus {
    /** 쉬는 중. 끝에 가까워지면 불러온다. */
    Idle,

    /** 불러오는 중. 이때는 다시 부르지 않는다. */
    Loading,

    /** 마지막 불러오기가 예외로 끝났다. [KLoadMoreState.retry]를 부를 때까지 자동으로 다시 부르지 않는다. */
    Error,

    /** 불러오기가 더 없다고 알렸다. [KLoadMoreState.reset]을 부를 때까지 부르지 않는다. */
    EndReached,
}

/**
 * 목록 끝 자동 불러오기 상태. [rememberKLoadMoreState]로 만들고, 목록 끝에 `kLoadMoreFooter(state)`를 둔다.
 *
 * 한 번에 하나만 불러오므로 스크롤이 끝을 여러 번 건드려도, 버튼을 여러 번 눌러도 겹쳐 부르지 않는다.
 * 불러온 뒤에도 화면이 덜 차 끝이 계속 보이면 다음 쪽을 이어서 부른다. 그래서 첫 쪽도 이것으로 불러올 수 있다.
 * 다음 쪽 판단은 새 항목이 배치된 뒤에 하므로, 더 있다고 했는데 목록이 그대로면 사용자가 스크롤할 때까지 다시 부르지 않는다.
 * 화면 회전과 프로세스 종료 뒤에는 끝에 닿았는지만 되살린다. 불러오는 중이었거나 실패했으면 쉬는 상태로 돌아가 다시 부른다.
 */
@Stable
public class KLoadMoreState internal constructor(private val scope: CoroutineScope, endReached: Boolean = false) {
    internal var loader: suspend () -> Boolean = { false }
    internal var layout: () -> Any? = { null }

    // 불러오기를 마친 때의 배치 결과. 새 항목이 배치되기 전의 낡은 결과로 끝을 다시 재지 않도록, 이것과 다른 배치에서만 이어 부른다.
    internal var finishedLayout: Any? = null
    private var job: Job? = null

    /** 지금 상태 */
    public var status: KLoadMoreStatus by mutableStateOf(if (endReached) KLoadMoreStatus.EndReached else KLoadMoreStatus.Idle)
        private set

    /** [status]가 [KLoadMoreStatus.Error]일 때 마지막 예외. 그 밖에는 null이다. */
    public var error: Throwable? by mutableStateOf(null)
        private set

    /** 불러오는 중이면 true */
    public val isLoading: Boolean get() = status == KLoadMoreStatus.Loading

    /** 더 불러올 것이 없으면 true */
    public val isEndReached: Boolean get() = status == KLoadMoreStatus.EndReached

    /** 쉬는 중일 때만 바로 불러온다. 불러오는 중, 실패, 끝 상태에서는 아무것도 하지 않는다. */
    public fun loadMore() {
        if (status == KLoadMoreStatus.Idle) start()
    }

    /** 실패 상태에서 다시 불러온다. 그 밖의 상태에서는 아무것도 하지 않는다. */
    public fun retry() {
        if (status == KLoadMoreStatus.Error) start()
    }

    /**
     * 불러오는 중이면 취소하고 쉬는 상태로 돌린다. 당겨서 새로 고침으로 목록을 처음부터 다시 받을 때 부른다.
     * 취소를 무시하고 끝까지 간 불러오기의 결과는 버린다.
     */
    public fun reset() {
        job?.cancel()
        job = null
        error = null
        finishedLayout = null
        status = KLoadMoreStatus.Idle
    }

    private fun start() {
        status = KLoadMoreStatus.Loading
        error = null
        // 시작하기 전에 job에 넣어야, 곧바로 끝나는 불러오기도 자기가 지금 작업인지 알 수 있다.
        val mine = scope.launch(start = CoroutineStart.LAZY) {
            val result = runCatching { loader() }
            val failure = result.exceptionOrNull()
            if (failure is CancellationException) throw failure
            // reset() 뒤에도 취소를 무시하고 끝까지 간 불러오기가 새 상태를 덮어쓰지 않게 한다.
            ensureActive()
            if (job !== coroutineContext[Job]) return@launch
            if (failure != null) {
                error = failure
                status = KLoadMoreStatus.Error
                return@launch
            }
            finishedLayout = layout()
            status = if (result.getOrDefault(false)) KLoadMoreStatus.Idle else KLoadMoreStatus.EndReached
        }
        job = mine
        mine.start()
    }

    internal companion object {
        /** 끝에 닿았는지만 저장한다. 불러오는 중이나 실패는 되살린 뒤 쉬는 상태로 시작해 다시 부르게 한다. */
        fun saver(scope: CoroutineScope): Saver<KLoadMoreState, Boolean> =
            Saver(save = { it.isEndReached }, restore = { KLoadMoreState(scope, endReached = it) })
    }
}

/**
 * `LazyColumn`이나 `LazyRow` 끝에서 [threshold]개 이하가 남으면 [onLoadMore]를 부르는 상태를 만든다.
 *
 * ```kotlin
 * val list = rememberLazyListState()
 * val more = rememberKLoadMoreState(list) { repository.nextPage().also { items += it.items }.hasMore }
 * LazyColumn(state = list) {
 *     items(items, key = { it.id }) { Row(it) }
 *     kLoadMoreFooter(more)
 * }
 * ```
 *
 * @param threshold 마지막으로 보이는 항목 뒤에 남은 항목이 이 수 이하면 부른다. 바닥글 한 칸도 센다. 음수면 0으로 본다.
 * @param onLoadMore 다음 쪽을 불러와 목록에 더한다. 더 있으면 true, 끝이면 false를 돌려준다. 예외를 던지면 실패 상태가 된다.
 *   늘 가장 최근에 넘긴 함수를 부른다.
 */
@Composable
public fun rememberKLoadMoreState(
    listState: LazyListState,
    threshold: Int = DEFAULT_THRESHOLD,
    onLoadMore: suspend () -> Boolean,
): KLoadMoreState = rememberLoadMore(listState, onLoadMore, { listState.layoutInfo }) {
    val info = listState.layoutInfo
    nearEnd(info.viewportSize, info.totalItemsCount, info.visibleItemsInfo.lastOrNull()?.index, threshold)
}

/** `LazyVerticalGrid`, `LazyHorizontalGrid`용. 그 밖에는 `LazyListState`를 받는 쪽과 같다. */
@Composable
public fun rememberKLoadMoreState(
    gridState: LazyGridState,
    threshold: Int = DEFAULT_THRESHOLD,
    onLoadMore: suspend () -> Boolean,
): KLoadMoreState = rememberLoadMore(gridState, onLoadMore, { gridState.layoutInfo }) {
    val info = gridState.layoutInfo
    nearEnd(info.viewportSize, info.totalItemsCount, info.visibleItemsInfo.lastOrNull()?.index, threshold)
}

/** `LazyVerticalStaggeredGrid`용. 칸 높이가 달라 보이는 항목 순서가 섞이므로 보이는 것 중 가장 뒤 항목으로 잰다. */
@Composable
public fun rememberKLoadMoreState(
    staggeredGridState: LazyStaggeredGridState,
    threshold: Int = DEFAULT_THRESHOLD,
    onLoadMore: suspend () -> Boolean,
): KLoadMoreState = rememberLoadMore(staggeredGridState, onLoadMore, { staggeredGridState.layoutInfo }) {
    val info = staggeredGridState.layoutInfo
    nearEnd(info.viewportSize, info.totalItemsCount, info.visibleItemsInfo.maxOfOrNull { it.index }, threshold)
}

@Composable
private fun rememberLoadMore(key: Any, onLoadMore: suspend () -> Boolean, layout: () -> Any, isNearEnd: () -> Boolean): KLoadMoreState {
    val scope = rememberCoroutineScope()
    val state = rememberSaveable(key, saver = KLoadMoreState.saver(scope)) { KLoadMoreState(scope) }
    val latest by rememberUpdatedState(onLoadMore)
    state.loader = { latest() }
    state.layout = layout
    val near by rememberUpdatedState(isNearEnd)
    LaunchedEffect(state) {
        snapshotFlow { state.status == KLoadMoreStatus.Idle && layout() !== state.finishedLayout && near() }
            .collect { if (it) state.loadMore() }
    }
    return state
}

/** 배치 전(뷰포트 0)에는 아직 끝인지 모르므로 부르지 않는다. 항목이 없으면 끝에 닿은 것으로 본다. */
internal fun nearEnd(viewport: IntSize, total: Int, lastVisible: Int?, threshold: Int): Boolean {
    if (viewport.width <= 0 && viewport.height <= 0) return false
    if (total == 0) return true
    val last = lastVisible ?: return false
    return total - 1 - last <= threshold.coerceAtLeast(0)
}

private const val DEFAULT_THRESHOLD = 5

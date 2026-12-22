package com.naury.kinetica.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.lazy.grid.LazyGridLayoutInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.floor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 격자 칸 번호와 항목 번호, 묶음 번호의 대응. 머리글과 격자 앞뒤 칸은 항목 번호가 -1이다.
 * [leading]은 묶음 앞에 놓는 칸 수(격자 앞 칸이 있으면 1)다.
 */
internal class MediaGridLayout<T>(sections: List<KMediaSection<T>>, titles: List<String?>, leading: Int = 0) {
    val items: List<T>
    val gridToItem: IntArray

    /** 칸마다 속한 묶음 번호. 격자 앞뒤 칸은 -1이다. */
    val gridToSection: IntArray

    /** 묶음마다 머리글 칸 번호. 머리글이 없거나 빈 묶음이면 -1이다. */
    val headerOf: IntArray

    init {
        val flat = ArrayList<T>()
        val map = ArrayList<Int>()
        val owner = ArrayList<Int>()
        val headers = IntArray(sections.size) { -1 }
        repeat(leading) {
            map += -1
            owner += -1
        }
        sections.forEachIndexed { index, section ->
            if (section.items.isEmpty()) return@forEachIndexed
            if (titles[index] != null) {
                headers[index] = map.size
                map += -1
                owner += index
            }
            section.items.forEach {
                map += flat.size
                owner += index
                flat += it
            }
        }
        items = flat
        gridToItem = map.toIntArray()
        gridToSection = owner.toIntArray()
        headerOf = headers
    }

    /** [section] 뒤에서 처음 나오는 머리글의 칸 번호. 없으면 -1이다. */
    fun nextHeader(section: Int): Int {
        for (s in section + 1 until headerOf.size) if (headerOf[s] >= 0) return headerOf[s]
        return -1
    }
}

/**
 * 길게 눌러 끄는 동안의 범위 고르기. 누른 칸이 골라져 있지 않았으면 범위를 고르고, 골라져 있었으면 범위를 푼다.
 * 범위에서 빠진 칸은 끌기 전 상태로 돌린다. 새로 들어온 칸은 누른 칸에서 먼 쪽 순서로 바꿔 고른 순서 번호가 끄는 방향을 따른다.
 */
internal class MediaDragSelect<T>(
    val layout: MediaGridLayout<T>,
    private val isSelected: (T) -> Boolean,
    private val setSelected: (T, Boolean) -> Unit,
    private val onStart: () -> Unit = {},
) {
    private var anchor = -1
    private var current = -1
    private var mode = true
    private val originals = HashMap<Int, Boolean>()

    val active: Boolean get() = anchor >= 0

    fun start(item: Int) {
        anchor = item
        current = item
        mode = !isSelected(layout.items[item])
        originals.clear()
        onStart()
        apply(item)
    }

    fun moveTo(item: Int) {
        if (!active || item == current || item !in layout.items.indices) return
        val old = span(anchor, current)
        val new = span(anchor, item)
        current = item
        for (i in old) {
            if (i !in new) {
                val original = originals[i]
                if (original != null && original != mode) setSelected(layout.items[i], original)
            }
        }
        val added = if (item >= anchor) new else new.reversed()
        for (i in added) if (i !in old) apply(i)
    }

    fun end() {
        anchor = -1
        current = -1
        originals.clear()
    }

    private fun apply(i: Int) {
        val original = originals.getOrPut(i) { isSelected(layout.items[i]) }
        if (original != mode) setSelected(layout.items[i], mode)
    }

    private fun span(a: Int, b: Int): IntProgression = if (a <= b) a..b else b..a
}

/**
 * 격자 위에서 길게 누른 채 끄는 손가락을 [drag]에 넘긴다. 칸의 누르기 처리보다 먼저 보도록 Initial 단계에서 본다.
 * 길게 누르기 전에 손가락이 움직이면 손대지 않아 격자 스크롤이 그대로 동작하고, 길게 누른 뒤부터는 사건을 소비해 스크롤과 칸 누르기를 막는다.
 */
internal fun Modifier.mediaDragSelect(
    drag: MediaDragSelect<*>,
    state: LazyGridState,
    contentPadding: PaddingValues,
    spacing: Dp,
    rtl: Boolean,
): Modifier = pointerInput(drag, state, contentPadding, spacing, rtl) {
    val direction = if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val startPad = contentPadding.calculateStartPadding(direction).toPx()
    // 반투명 상단 바처럼 위아래 여백을 덮는 영역 뒤에서는 손가락이 격자에 닿지 않으므로 저절로 스크롤하는 띠는 여백 안쪽에서 잰다.
    val topPad = contentPadding.calculateTopPadding().toPx()
    val bottomPad = contentPadding.calculateBottomPadding().toPx()
    val gap = spacing.toPx()
    val hit = { position: Offset ->
        state.layoutInfo.mediaCellAt(position, startPad, gap, rtl, size.width)
            ?.let { drag.layout.gridToItem.getOrNull(it) }
            ?.takeIf { it >= 0 }
    }
    coroutineScope {
        val scroller = EdgeScroller(this, state, AUTO_SCROLL_EDGE.toPx(), AUTO_SCROLL_SPEED.toPx(), topPad) {
            (size.height - bottomPad).coerceAtLeast(topPad)
        }
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (!awaitStillLongPress(down.id, down.position)) return@awaitEachGesture
            val anchor = hit(down.position) ?: return@awaitEachGesture
            drag.start(anchor)
            try {
                var dragging = true
                while (dragging) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    change?.consume()
                    val position = change?.takeIf { it.pressed }?.position
                    dragging = position != null
                    if (position != null) {
                        hit(position)?.let(drag::moveTo)
                        scroller.follow(position.y) { hit(position)?.let(drag::moveTo) }
                    }
                }
            } finally {
                scroller.stop()
                drag.end()
            }
        }
    }
}

/** 손가락이 길게 누르는 시간 동안 움직이지 않고 혼자 눌려 있었는지. 사건은 소비하지 않는다. */
private suspend fun AwaitPointerEventScope.awaitStillLongPress(id: PointerId, start: Offset): Boolean {
    val ended = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
        var gone = false
        while (!gone) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == id }
            gone = change == null ||
                !change.pressed ||
                event.changes.size > 1 ||
                (change.position - start).getDistance() > viewConfiguration.touchSlop
        }
        true
    }
    return ended == null
}

/**
 * 끄는 손가락이 격자 위아래 끝 가까이 있으면 프레임마다 스크롤한다. 프레임 고리는 끝 가까이 있을 때만 돌려
 * 가만히 누르고 있을 때 화면을 계속 깨우지 않는다.
 */
private class EdgeScroller(
    private val scope: CoroutineScope,
    private val state: LazyGridState,
    private val edge: Float,
    private val maxSpeed: Float,
    private val top: Float,
    private val bottom: () -> Float,
) {
    private var job: Job? = null
    private var y = 0f

    fun follow(pointerY: Float, onScrolled: () -> Unit) {
        y = pointerY
        if (autoScrollSpeed(y - top, bottom() - top, edge, maxSpeed) == 0f) {
            stop()
            return
        }
        if (job?.isActive == true) return
        job = scope.launch {
            var last = 0L
            while (isActive) {
                val now = withFrameNanos { it }
                val dt = if (last == 0L) 0f else (now - last) / NANOS_PER_SECOND
                last = now
                val speed = autoScrollSpeed(y - top, bottom() - top, edge, maxSpeed)
                if (speed != 0f && dt > 0f) {
                    state.scrollBy(speed * dt)
                    onScrolled()
                }
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }
}

/**
 * 손가락 아래의 격자 칸 번호. 머리글은 건너뛰고, 줄 끝이 비어 있으면 그 줄 마지막 칸을 고른다.
 * 열은 칸 폭으로 직접 셈해 오른쪽에서 왼쪽으로 놓는 언어에서도 맞는다.
 */
internal fun LazyGridLayoutInfo.mediaCellAt(position: Offset, startPad: Float, spacing: Float, rtl: Boolean, width: Int): Int? {
    val y = position.y + viewportStartOffset
    val cells = visibleItemsInfo.filter { it.contentType == MEDIA_CELL_TYPE }
    val row = cells.firstOrNull { y >= it.offset.y && y < it.offset.y + it.size.height + spacing }
        ?: cells.lastOrNull { y >= it.offset.y }
        ?: return null
    val logicalX = if (rtl) width - position.x else position.x
    val column = floor((logicalX - startPad) / (row.size.width + spacing)).toInt().coerceAtLeast(0)
    val inRow = cells.filter { it.row == row.row }
    return (inRow.firstOrNull { it.column == column } ?: inRow.filter { it.column <= column }.maxByOrNull { it.column })?.index
}

/** 위아래 끝 [edge] 안으로 들어간 만큼 빨라지는 스크롤 속도(px/초). 위로는 음수다. */
internal fun autoScrollSpeed(y: Float, height: Float, edge: Float, maxSpeed: Float): Float = when {
    y < edge -> -maxSpeed * ((edge - y) / edge).coerceIn(0f, 1f)
    y > height - edge -> maxSpeed * ((y - (height - edge)) / edge).coerceIn(0f, 1f)
    else -> 0f
}

internal const val MEDIA_HEADER_TYPE = "kinetica-media-header"
internal const val MEDIA_CELL_TYPE = "kinetica-media-cell"
internal const val MEDIA_EXTRA_TYPE = "kinetica-media-extra"
private val AUTO_SCROLL_EDGE = 64.dp
private val AUTO_SCROLL_SPEED = 900.dp
private const val NANOS_PER_SECOND = 1_000_000_000f

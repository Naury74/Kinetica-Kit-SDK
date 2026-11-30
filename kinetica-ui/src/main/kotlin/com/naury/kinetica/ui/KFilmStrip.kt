package com.naury.kinetica.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 크게 보는 화면 아래에 두는 가로 썸네일 줄. 지금 보는 항목을 테두리로 강조하고, 고른 항목에는 순서 번호를 붙인다.
 * 썸네일을 누르면 [onIndexClick]으로 그 항목을 알리고, [currentIndex]가 바뀌면 그 항목이 줄 가운데에 오도록 저절로 스크롤한다.
 * '애니메이션 삭제'가 켜져 있으면 움직임 없이 바로 옮긴다. 오른쪽에서 왼쪽으로 쓰는 언어에서는 첫 항목이 오른쪽에 온다.
 *
 * TalkBack은 항목마다 [contentDescription] 뒤에 '12개 중 3번째', 지금 보는 항목이면 그 사실, 골랐으면 '선택됨, 2번째'를 읽는다.
 *
 * ```kotlin
 * KFilmStrip(
 *     count = photos.size,
 *     currentIndex = pager.currentPage,
 *     onIndexClick = { scope.launch { pager.animateScrollToPage(it) } },
 *     selectionOrder = { selection.orderOf(photos[it].id) },
 *     key = { photos[it].id },
 * ) { index ->
 *     Image(photos[index].thumb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
 * }
 * ```
 *
 * @param count 항목 수. 0 이하면 아무것도 그리지 않는다.
 * @param currentIndex 지금 보는 항목 번호(0부터). 0..[count]-1 밖이면 강조하지 않고 스크롤하지 않는다.
 * @param onIndexClick 썸네일을 눌렀을 때. 누른 항목 번호를 받는다.
 * @param key 항목 키. null이면 번호를 키로 쓴다. 문자열이나 숫자처럼 Bundle에 담을 수 있는 값이어야 한다.
 * @param contentDescription 항목 이름. TalkBack이 위치 앞에 읽는다.
 * @param selectionOrder 고른 순서(1부터). null이면 고르지 않은 항목이다.
 * @param isSelected 골랐는지. 기본은 [selectionOrder]가 null이 아니면 고른 것이다. 순서 없이 고르는 화면에서는 이것만 주면 체크 표시를 그린다.
 * @param itemSize 썸네일 한 변. 누르기 쉽게 48dp 이상을 권한다.
 * @param spacing 썸네일 사이 간격
 * @param shape 썸네일 모양
 * @param highlightColor 지금 보는 항목의 테두리 색. [Color.Unspecified]면 강조색을 쓴다.
 * @param thumbnail 썸네일. 칸을 꽉 채워 그린다.
 */
@Suppress("LongParameterList", "LongMethod") // 줄과 항목의 모양, 상태를 한곳에서 받는다.
@Composable
public fun KFilmStrip(
    count: Int,
    currentIndex: Int,
    onIndexClick: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    key: ((index: Int) -> Any)? = null,
    contentDescription: (index: Int) -> String = { "" },
    selectionOrder: (index: Int) -> Int? = { null },
    isSelected: (index: Int) -> Boolean = { selectionOrder(it) != null },
    itemSize: Dp = 48.dp,
    spacing: Dp = 4.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
    shape: Shape = RoundedCornerShape(8.dp),
    highlightColor: Color = Color.Unspecified,
    thumbnail: @Composable BoxScope.(index: Int) -> Unit,
) {
    val total = count.coerceAtLeast(0)
    val still = reducedMotion()
    LaunchedEffect(currentIndex, total, state) {
        if (currentIndex in 0 until total) state.centerOn(currentIndex, animate = !still)
    }
    val ring = if (highlightColor.isSpecified) highlightColor else KineticaTheme.colors.accent
    val currentLabel = stringResource(R.string.kinetica_ui_film_current)
    val jumpLabel = stringResource(R.string.kinetica_ui_film_jump)
    LazyRow(
        modifier,
        state = state,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(total, key = key) { index ->
            val current = index == currentIndex
            val selected = isSelected(index)
            val order = selectionOrder(index)?.takeIf { it > 0 }
            val position = stringResource(R.string.kinetica_ui_film_position, index + 1, total)
            val selection = when {
                order != null && selected -> stringResource(R.string.kinetica_ui_selection_on_order, order)
                selected -> stringResource(R.string.kinetica_ui_selection_on)
                else -> null
            }
            val description = contentDescription(index)
            val dim by animateFloatAsState(
                if (current) 1f else IDLE_ALPHA,
                if (still) snap() else tween(FADE_MS),
                label = "film-strip-alpha",
            )
            Box(
                Modifier
                    .size(itemSize)
                    .graphicsLayer { alpha = dim }
                    .clip(shape)
                    .then(if (current) Modifier.border(RING, ring, shape) else Modifier)
                    .kClickable(shape, onClickLabel = jumpLabel, role = Role.Button) { onIndexClick(index) }
                    .semantics {
                        if (description.isNotBlank()) this.contentDescription = description
                        stateDescription = listOfNotNull(position, currentLabel.takeIf { current }, selection).joinToString(", ")
                    },
            ) {
                Box(Modifier.fillMaxSize().clearAndSetSemantics { }) { thumbnail(index) }
                if (selected) {
                    val badge = Modifier.align(Alignment.TopEnd).padding(BADGE_PAD).clearAndSetSemantics { }
                    if (order != null) {
                        KSelectionBadge(order, badge, size = BADGE)
                    } else {
                        KSelectionBadge(selected = true, modifier = badge, size = BADGE)
                    }
                }
            }
        }
    }
}

/** [index] 항목이 줄 가운데에 오게 스크롤한다. 보이지 않는 항목이면 먼저 그 항목으로 건너뛴 뒤 맞춘다. */
private suspend fun LazyListState.centerOn(index: Int, animate: Boolean) {
    if (layoutInfo.visibleItemsInfo.none { it.index == index }) scrollToItem(index)
    val info = layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == index } ?: return
    val center = (info.viewportStartOffset + info.viewportEndOffset) / 2f
    val delta = item.offset + item.size / 2f - center
    if (delta == 0f) return
    if (animate) animateScrollBy(delta) else scrollBy(delta)
}

private val RING = 2.dp
private val BADGE = 16.dp
private val BADGE_PAD = 3.dp
private const val IDLE_ALPHA = 0.72f
private const val FADE_MS = 160

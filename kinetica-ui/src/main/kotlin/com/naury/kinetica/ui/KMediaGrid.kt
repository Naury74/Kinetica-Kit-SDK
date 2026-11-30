package com.naury.kinetica.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.ZoneId

/**
 * 날짜 머리글로 나눈 사진 격자. 갤러리와 사진 고르기 화면의 본문으로 쓴다. 칸은 [cell]에서 보통 [KMediaGridCell]로 그린다.
 *
 * 열 수는 받은 폭에서 [minCellWidth] 칸이 들어가는 만큼이고 [minColumns]~[maxColumns] 안으로 맞춘다.
 * 폰 세로에서는 3열, 펼친 폴더블과 태블릿에서는 더 많은 열이 되고, 접고 펴거나 창 크기가 바뀌면 바로 다시 나눈다.
 * [stickyHeaders]가 true면 스크롤할 때 지금 묶음의 머리글이 위에 붙어 있다.
 *
 * [isSelected]와 [onSelectedChange]를 함께 주면 고르기가 켜진다. 칸을 길게 누른 채 끌면 누른 칸부터 손가락 아래 칸까지를
 * 한꺼번에 고르고(누른 칸을 이미 골랐으면 한꺼번에 푼다), 끌다 되돌아오면 지나쳤던 칸은 원래대로 돌린다. 격자 위아래 끝으로 끌면
 * 저절로 스크롤된다. 머리글에는 그 묶음을 모두 고르고 푸는 표시가 붙는다. 다 채워서 더 고를 수 없을 때는 [onSelectedChange]에서
 * 무시하면 된다. 끌어 고르기는 길게 누르기를 쓰므로 그때는 칸에 길게 누르기 동작을 주지 않는다.
 *
 * ```kotlin
 * val selection = rememberKMediaSelectionState<Long>(limit = 10)
 * KMediaGrid(
 *     KMediaSection.byDay(photos) { it.takenMillis },
 *     key = { it.id },
 *     isSelected = { selection.isSelected(it.id) },
 *     onSelectedChange = { photo, on -> selection.setSelected(photo.id, on) },
 * ) { photo ->
 *     KMediaGridCell(
 *         { selection.toggle(photo.id) },
 *         photo.label,
 *         selected = selection.isSelected(photo.id),
 *         order = selection.orderOf(photo.id),
 *     ) {
 *         Image(photo.thumb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
 *     }
 * }
 * ```
 *
 * @param sections 보일 묶음. 빈 묶음은 머리글도 그리지 않는다.
 * @param key 항목 키. 모든 묶음을 통틀어 항목마다 달라야 하고, 문자열이나 숫자처럼 Bundle에 담을 수 있는 값이어야 한다.
 * @param minCellWidth 칸 최소 폭. 0 이하면 [IllegalArgumentException]을 던진다.
 * @param minColumns 가장 적은 열 수. 1보다 작으면 [IllegalArgumentException]을 던진다.
 * @param maxColumns 가장 많은 열 수. [minColumns]보다 작으면 [IllegalArgumentException]을 던진다.
 * @param spacing 칸 사이 간격
 * @param stickyHeaders 머리글을 위에 붙여 둘지
 * @param zone 날짜 머리글을 만들 때 쓰는 시간대
 * @param headerColor 머리글 바탕색. [Color.Unspecified]면 표면 바탕색을 쓰고, 글래스처럼 바탕이 투명하면 표면에 맞춘 불투명에 가까운 색을 쓴다.
 * @param isSelected 항목을 골랐는지. [onSelectedChange]와 함께 주어야 고르기가 켜진다.
 * @param onSelectedChange 끌어 고르기나 머리글 표시로 항목의 선택이 바뀌어야 할 때. 한 번 끌기에서 여러 번 불린다.
 * @param header 머리글을 직접 그릴 때. 묶음과 만든 제목 글을 받는다. null이면 기본 머리글을 쓴다.
 * @param cell 항목 칸
 */
@Suppress("LongParameterList", "LongMethod") // 격자와 머리글, 고르기 설정을 한곳에서 받는다.
@Composable
public fun <T> KMediaGrid(
    sections: List<KMediaSection<T>>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    state: LazyGridState = rememberLazyGridState(),
    minCellWidth: Dp = 96.dp,
    minColumns: Int = 3,
    maxColumns: Int = 8,
    spacing: Dp = 2.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    stickyHeaders: Boolean = true,
    zone: ZoneId = ZoneId.systemDefault(),
    headerColor: Color = Color.Unspecified,
    isSelected: ((T) -> Boolean)? = null,
    onSelectedChange: ((T, Boolean) -> Unit)? = null,
    header: (@Composable (section: KMediaSection<T>, title: String) -> Unit)? = null,
    cell: @Composable (item: T) -> Unit,
) {
    checkGridArgs(minCellWidth, minColumns, maxColumns)
    val titles = rememberSectionTitles(sections, zone)
    val layout = remember(sections, titles) { MediaGridLayout(sections, titles) }
    val currentIsSelected by rememberUpdatedState(isSelected)
    val currentOnChange by rememberUpdatedState(onSelectedChange)
    val selecting = isSelected != null && onSelectedChange != null
    val rtl = LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val haptic = kHapticFeedback()
    val drag = remember(layout, haptic) {
        MediaDragSelect(
            layout,
            isSelected = { item -> currentIsSelected?.invoke(item) == true },
            setSelected = { item, on -> currentOnChange?.invoke(item, on) },
            onStart = { haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
        )
    }
    val surface = KineticaTheme.surface
    val headerFill = when {
        headerColor.isSpecified -> headerColor
        surface.background.alpha >= 1f -> surface.background
        surface.isDark -> Color(HEADER_DARK)
        else -> Color(HEADER_LIGHT)
    }
    LazyVerticalGrid(
        columns = remember(minCellWidth, minColumns, maxColumns) { MediaGridCells(minCellWidth, minColumns, maxColumns) },
        modifier = modifier.then(
            if (selecting) Modifier.mediaDragSelect(drag, state, contentPadding, spacing, rtl) else Modifier,
        ),
        state = state,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(spacing),
        horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
        sections.forEachIndexed { index, section ->
            if (section.items.isEmpty()) return@forEachIndexed
            val title = titles[index]
            if (title != null) {
                val headerKey = HEADER_KEY + section.key
                val content: @Composable () -> Unit = {
                    if (header != null) {
                        header(section, title)
                    } else {
                        val selection = if (selecting) MediaSelection(currentIsSelected, currentOnChange) else null
                        MediaGridHeader(title, headerFill, section.items, selection)
                    }
                }
                if (stickyHeaders) {
                    stickyHeader(key = headerKey, contentType = MEDIA_HEADER_TYPE) { content() }
                } else {
                    item(key = headerKey, span = { GridItemSpan(maxLineSpan) }, contentType = MEDIA_HEADER_TYPE) { content() }
                }
            }
            items(section.items.size, key = { key(section.items[it]) }, contentType = { MEDIA_CELL_TYPE }) { i ->
                cell(section.items[i])
            }
        }
    }
}

@Composable
private fun <T> rememberSectionTitles(sections: List<KMediaSection<T>>, zone: ZoneId): List<String?> {
    val locale = LocalConfiguration.current.locales[0]
    val today = stringResource(R.string.kinetica_ui_media_today)
    val yesterday = stringResource(R.string.kinetica_ui_media_yesterday)
    return remember(sections, zone, locale, today, yesterday) {
        val now = System.currentTimeMillis()
        sections.map { section ->
            section.title ?: section.dateMillis?.let { mediaDateTitle(it, section.dateUnit, now, zone, locale, today, yesterday) }
        }
    }
}

/** 머리글의 모두 고르기가 쓰는 선택 읽기와 바꾸기 */
private class MediaSelection<T>(private val read: ((T) -> Boolean)?, private val write: ((T, Boolean) -> Unit)?) {
    fun allSelected(items: List<T>): Boolean = items.all { read?.invoke(it) == true }

    /** 모두 골라져 있으면 모두 풀고, 아니면 고르지 않은 항목만 순서대로 고른다. */
    fun toggleAll(items: List<T>) {
        val all = allSelected(items)
        items.forEach { item -> if ((read?.invoke(item) == true) == all) write?.invoke(item, !all) }
    }
}

@Composable
private fun <T> MediaGridHeader(title: String, fill: Color, items: List<T>, selection: MediaSelection<T>?) {
    val surface = KineticaTheme.surface
    val selectAllName = stringResource(R.string.kinetica_ui_media_select_section, title)
    Row(
        Modifier
            .fillMaxWidth()
            .background(fill)
            .padding(start = HEADER_PAD_H, end = if (selection != null) 0.dp else HEADER_PAD_H)
            .padding(vertical = if (selection != null) 0.dp else HEADER_PAD_V),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ThemedText(
            title,
            Modifier.weight(1f).semantics { heading() },
            style = TextStyle(color = surface.contentColor, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
        if (selection != null) {
            KSelectionBadge(
                selected = selection.allSelected(items),
                modifier = Modifier.semantics { contentDescription = selectAllName },
                onClick = { selection.toggleAll(items) },
                size = HEADER_BADGE,
            )
        }
    }
}

private fun checkGridArgs(minCellWidth: Dp, minColumns: Int, maxColumns: Int) {
    require(minCellWidth > 0.dp) { "minCellWidth는 0보다 커야 합니다." }
    require(minColumns >= 1) { "minColumns는 1 이상이어야 합니다." }
    require(maxColumns >= minColumns) { "maxColumns는 minColumns 이상이어야 합니다." }
}

/** 받은 폭에서 열 수를 정하고, 남는 화소는 앞 열부터 하나씩 나눠 칸 폭을 고르게 한다. */
private class MediaGridCells(private val minCell: Dp, private val minColumns: Int, private val maxColumns: Int) : GridCells {
    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> {
        val count = mediaColumns(availableSize, minCell.roundToPx(), spacing, minColumns, maxColumns)
        val grid = (availableSize - spacing * (count - 1)).coerceAtLeast(0)
        val slot = grid / count
        val rest = grid % count
        return List(count) { slot + if (it < rest) 1 else 0 }
    }

    override fun equals(other: Any?): Boolean = other is MediaGridCells &&
        minCell == other.minCell && minColumns == other.minColumns && maxColumns == other.maxColumns

    override fun hashCode(): Int = (minCell.hashCode() * HASH + minColumns) * HASH + maxColumns
}

/** 폭 [available](px)에 [minCell] 칸과 [spacing] 간격으로 들어가는 열 수. [minColumns]~[maxColumns] 안이다. */
internal fun mediaColumns(available: Int, minCell: Int, spacing: Int, minColumns: Int, maxColumns: Int): Int =
    ((available + spacing) / (minCell + spacing).coerceAtLeast(1)).coerceIn(minColumns, maxColumns)

private val HEADER_PAD_H = 12.dp
private val HEADER_PAD_V = 12.dp
private val HEADER_BADGE = 22.dp
private const val HEADER_KEY = "kinetica-media-header:"
private const val HEADER_DARK = 0xF2121214
private const val HEADER_LIGHT = 0xF5FFFFFF
private const val HASH = 31

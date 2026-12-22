package com.naury.kinetica.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridLayoutInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.ZoneId
import kotlinx.coroutines.delay

/**
 * 날짜 머리글로 나눈 사진 격자. 갤러리와 사진 고르기 화면의 본문으로 쓴다. 칸은 [cell]에서 보통 [KMediaGridCell]로 그린다.
 *
 * 열 수는 받은 폭에서 [minCellWidth] 칸이 들어가는 만큼이고 [minColumns]~[maxColumns] 안으로 맞춘다.
 * 폰 세로에서는 3열, 펼친 폴더블과 태블릿에서는 더 많은 열이 되고, 접고 펴거나 창 크기가 바뀌면 바로 다시 나눈다.
 *
 * [stickySectionHeaders]가 true면 스크롤하는 동안 지금 묶음의 머리글이 [contentPadding]의 위 여백 바로 아래에 붙어 있고,
 * 다음 묶음 머리글이 올라오면 밀려 올라간다. 반투명 상단 바 뒤로 격자가 지나가도록 위 여백을 준 화면에서도 머리글이 바에 가려지지 않는다.
 *
 * [header]와 [footer]는 모든 열을 차지하는 칸으로 첫 묶음 앞과 마지막 묶음 뒤에 놓인다. 최근 앨범 줄이나 더 불러오는 표시에 쓴다.
 *
 * [isSelected]와 [onSelectedChange]를 함께 주면 고르기가 켜진다. 칸을 길게 누른 채 끌면 누른 칸부터 손가락 아래 칸까지를
 * 한꺼번에 고르고(누른 칸을 이미 골랐으면 한꺼번에 푼다), 끌다 되돌아오면 지나쳤던 칸은 원래대로 돌린다. 격자 위아래 끝으로 끌면
 * 저절로 스크롤된다. 다 채워서 더 고를 수 없을 때는 [onSelectedChange]에서 무시하면 된다.
 * 끌어 고르기는 길게 누르기를 쓰므로 그때는 칸에 길게 누르기 동작을 주지 않고, 크게 보기는 [KMediaGridCell]의 accessory로 단다.
 *
 * [sectionSelectAll]이 true면 머리글에 그 묶음을 모두 고르고 푸는 표시가 붙는다. 모두 고르기는 고르지 않은 항목을 앞에서부터
 * [selectionCapacity]만큼만 고르고, 다 고르지 못했으면 [onSelectAllLimited]를 부른다. 그 콜백이 null이면 TalkBack에
 * 고른 수와 더 고를 수 없다는 사실을 알린다.
 *
 * ```kotlin
 * val selection = rememberKMediaSelectionState<Long>(limit = 10)
 * KMediaGrid(
 *     KMediaSection.byDay(photos) { it.takenMillis },
 *     key = { it.id },
 *     contentPadding = PaddingValues(top = topBarHeight),
 *     isSelected = { selection.isSelected(it.id) },
 *     onSelectedChange = { photo, on -> selection.setSelected(photo.id, on) },
 *     selectionCapacity = { selection.remaining },
 *     header = { RecentAlbums() },
 * ) { photo ->
 *     KMediaGridCell(
 *         { selection.toggle(photo.id) },
 *         photo.label,
 *         selected = selection.isSelected(photo.id),
 *         order = selection.orderOf(photo.id),
 *         onAccessoryClick = { viewer.open(photo) },
 *         accessoryLabel = "크게 보기",
 *         accessory = { Icon(KIcons.Image, null) },
 *     ) {
 *         Image(photo.thumb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
 *     }
 * }
 * ```
 *
 * @param sections 보일 묶음. 빈 묶음은 머리글도 그리지 않는다.
 * @param key 항목 키. 모든 묶음을 통틀어 항목마다 달라야 하고, 문자열이나 숫자처럼 Bundle에 담을 수 있는 값이어야 한다.
 * @param modifier 격자를 감싼 틀에 붙는다. 붙어 있는 머리글도 이 틀 안에 그린다.
 * @param minCellWidth 칸 최소 폭. 0 이하면 [IllegalArgumentException]을 던진다.
 * @param minColumns 가장 적은 열 수. 1보다 작으면 [IllegalArgumentException]을 던진다.
 * @param maxColumns 가장 많은 열 수. [minColumns]보다 작으면 [IllegalArgumentException]을 던진다.
 * @param spacing 칸 사이 간격
 * @param stickySectionHeaders 묶음 머리글을 위 여백 아래에 붙여 둘지
 * @param zone 날짜 머리글을 만들 때 쓰는 시간대
 * @param sectionHeaderColor 묶음 머리글 바탕색. 바탕은 [contentPadding]의 좌우 여백까지 격자 전체 폭에 깔리고 머리글 내용만 여백 안쪽에 놓인다.
 *   [Color.Unspecified]면 표면 바탕색을 쓰고, 글래스처럼 바탕이 투명하면 표면에 맞춘 불투명에 가까운 색을 쓴다.
 * @param isSelected 항목을 골랐는지. [onSelectedChange]와 함께 주어야 고르기가 켜진다.
 * @param onSelectedChange 끌어 고르기나 머리글 표시로 항목의 선택이 바뀌어야 할 때. 한 번 끌기에서 여러 번 불린다.
 * @param sectionHeader 묶음 머리글을 직접 그릴 때. 묶음과 만든 제목 글을 받는다. null이면 기본 머리글을 쓴다.
 *   바탕은 [sectionHeaderColor]로 Kinetica가 깔고 좌우 여백도 맞추므로 글자와 단추만 그리면 된다. 붙은 자리와 원래 자리에
 *   두 번 구성되므로 안의 상태는 호스트가 들고 있어야 한다.
 * @param sectionSelectAll 고르기가 켜졌을 때 기본 머리글에 모두 고르기 표시를 붙일지. [sectionHeader]를 주면 쓰지 않는다.
 * @param selectionCapacity 지금 더 고를 수 있는 수. 머리글의 모두 고르기가 이만큼만 고른다. 0 이하면 하나도 고르지 않는다.
 * @param onSelectAllLimited 모두 고르기가 [selectionCapacity]에 막혀 묶음을 다 고르지 못했을 때. 새로 고른 수와 못 고른 수를 받는다.
 * @param header 첫 묶음 앞에 모든 열을 차지하는 칸. null이면 두지 않는다.
 * @param footer 마지막 묶음 뒤에 모든 열을 차지하는 칸. null이면 두지 않는다.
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
    stickySectionHeaders: Boolean = true,
    zone: ZoneId = ZoneId.systemDefault(),
    sectionHeaderColor: Color = Color.Unspecified,
    isSelected: ((T) -> Boolean)? = null,
    onSelectedChange: ((T, Boolean) -> Unit)? = null,
    sectionHeader: (@Composable (section: KMediaSection<T>, title: String) -> Unit)? = null,
    sectionSelectAll: Boolean = true,
    selectionCapacity: () -> Int = { Int.MAX_VALUE },
    onSelectAllLimited: ((selected: Int, skipped: Int) -> Unit)? = null,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    cell: @Composable (item: T) -> Unit,
) {
    checkGridArgs(minCellWidth, minColumns, maxColumns)
    val titles = rememberSectionTitles(sections, zone)
    val leading = if (header != null) 1 else 0
    val layout = remember(sections, titles, leading) { MediaGridLayout(sections, titles, leading) }
    val currentIsSelected by rememberUpdatedState(isSelected)
    val currentOnChange by rememberUpdatedState(onSelectedChange)
    val selecting = isSelected != null && onSelectedChange != null
    val direction = LocalLayoutDirection.current
    val rtl = direction == LayoutDirection.Rtl
    val haptic = kHapticFeedback()
    val drag = remember(layout, haptic) {
        MediaDragSelect(
            layout,
            isSelected = { item -> currentIsSelected?.invoke(item) == true },
            setSelected = { item, on -> currentOnChange?.invoke(item, on) },
            onStart = { haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
        )
    }
    val headerFill = headerFill(sectionHeaderColor)
    val padStart = contentPadding.calculateStartPadding(direction)
    val padEnd = contentPadding.calculateEndPadding(direction)
    val notice = remember { mutableStateOf<String?>(null) }
    val selectAll = rememberSelectAll<T>(
        enabled = selecting && sectionSelectAll,
        read = { item -> currentIsSelected?.invoke(item) == true },
        write = { item, on -> currentOnChange?.invoke(item, on) },
        capacity = selectionCapacity,
        onLimited = onSelectAllLimited,
        notice = notice,
    )
    val pinned by remember(state, layout, stickySectionHeaders) {
        derivedStateOf { if (stickySectionHeaders) state.layoutInfo.pinnedSection(layout) else -1 }
    }
    val headerContent: @Composable (Int) -> Unit = { index ->
        val section = sections[index]
        val title = titles[index].orEmpty()
        if (sectionHeader != null) {
            sectionHeader(section, title)
        } else {
            MediaGridHeader(title, section.items, selectAll)
        }
    }
    Box(modifier) {
        LazyVerticalGrid(
            columns = remember(minCellWidth, minColumns, maxColumns) { MediaGridCells(minCellWidth, minColumns, maxColumns) },
            modifier = Modifier
                .fillMaxSize()
                .then(if (selecting) Modifier.mediaDragSelect(drag, state, contentPadding, spacing, rtl) else Modifier),
            state = state,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(spacing),
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            if (header != null) {
                item(key = TOP_KEY, span = { GridItemSpan(maxLineSpan) }, contentType = MEDIA_EXTRA_TYPE) { header() }
            }
            sections.forEachIndexed { index, section ->
                if (section.items.isEmpty()) return@forEachIndexed
                if (titles[index] != null) {
                    item(key = HEADER_KEY + section.key, span = { GridItemSpan(maxLineSpan) }, contentType = MEDIA_HEADER_TYPE) {
                        // 붙은 머리글이 같은 묶음을 그리는 동안에는 이쪽을 숨긴다. 위 여백 쪽으로 밀려 올라간 머리글이
                        // 반투명 상단 바 너머로 붙은 머리글 바로 위에 겹쳐 보이고, TalkBack도 두 번 읽기 때문이다.
                        SectionHeaderFrame(
                            headerFill,
                            padStart,
                            padEnd,
                            bleed = true,
                            Modifier
                                .graphicsLayer { alpha = if (pinned == index) 0f else 1f }
                                .then(if (pinned == index) Modifier.clearAndSetSemantics { } else Modifier),
                        ) { headerContent(index) }
                    }
                }
                items(section.items.size, key = { key(section.items[it]) }, contentType = { MEDIA_CELL_TYPE }) { i ->
                    cell(section.items[i])
                }
            }
            if (footer != null) {
                item(key = BOTTOM_KEY, span = { GridItemSpan(maxLineSpan) }, contentType = MEDIA_EXTRA_TYPE) { footer() }
            }
        }
        val section = pinned
        if (section >= 0) {
            PinnedHeader(
                state,
                layout,
                section,
                Modifier.padding(top = contentPadding.calculateTopPadding()),
            ) { SectionHeaderFrame(headerFill, padStart, padEnd, bleed = false) { headerContent(section) } }
        }
        SelectionNotice(notice)
    }
}

/** 머리글 바탕색. 표면 바탕이 투명하면 표면에 맞춘 불투명에 가까운 색을 쓴다. */
@Composable
private fun headerFill(color: Color): Color {
    val surface = KineticaTheme.surface
    return when {
        color.isSpecified -> color
        surface.background.alpha >= 1f -> surface.background
        surface.isDark -> Color(HEADER_DARK)
        else -> Color(HEADER_LIGHT)
    }
}

/**
 * 묶음 머리글 틀. 바탕은 격자 전체 폭에 깔고 내용은 [start], [end] 여백 안에 둔다. 격자 칸은 이미 좌우 여백만큼 안쪽에
 * 놓이므로, 칸 안에서는 [bleed]로 그만큼 양옆으로 넓혀 그린다. 그러지 않으면 여백 띠로 아래 사진이 비쳐 보인다.
 */
@Composable
private fun SectionHeaderFrame(
    fill: Color,
    start: Dp,
    end: Dp,
    bleed: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .then(if (bleed) Modifier.bleedHorizontally(start, end) else Modifier)
            .fillMaxWidth()
            .background(fill)
            .padding(start = start, end = end),
    ) { content() }
}

/** 받은 폭보다 시작 쪽 [start], 끝 쪽 [end]만큼 넓게 재고 그만큼 바깥으로 놓는다. 부모에게 알리는 크기는 그대로다. */
private fun Modifier.bleedHorizontally(start: Dp, end: Dp): Modifier = layout { measurable, constraints ->
    val s = start.roundToPx()
    val extra = s + end.roundToPx()
    val wide = if (constraints.hasBoundedWidth) {
        constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra)
    } else {
        constraints
    }
    val placeable = measurable.measure(wide)
    val width = (placeable.width - extra).coerceIn(constraints.minWidth, constraints.maxWidth)
    layout(width, placeable.height) { placeable.placeRelative(-s, 0) }
}

/**
 * 위 여백 아래에 붙은 머리글. 다음 묶음 머리글이 올라오면 그만큼 밀려 올라가고, 위 여백 쪽으로 나간 부분은 잘린다.
 * 밀어 올리는 거리는 배치 단계에서만 읽어 스크롤할 때 다시 구성하지 않는다.
 */
@Composable
private fun PinnedHeader(
    state: LazyGridState,
    layout: MediaGridLayout<*>,
    section: Int,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .fillMaxWidth()
            .clipToBounds()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    placeable.place(0, state.layoutInfo.pinnedPush(layout, section, placeable.height))
                }
            },
    ) { content() }
}

/** 모두 고르기가 막혔을 때 TalkBack에 알리는 보이지 않는 요소. 같은 말을 다시 알릴 수 있게 잠시 뒤 지운다. */
@Composable
private fun SelectionNotice(notice: MutableState<String?>) {
    val text = notice.value ?: return
    LaunchedEffect(text) {
        delay(NOTICE_MS)
        notice.value = null
    }
    Box(
        Modifier.size(1.dp).clearAndSetSemantics {
            contentDescription = text
            liveRegion = LiveRegionMode.Polite
        },
    )
}

/**
 * 위 여백 바로 아래 선에 걸친 묶음 번호. 그 묶음 머리글이 아직 제자리에 보이거나, 머리글이 없는 묶음이거나,
 * 격자 앞뒤 칸이 그 선에 걸쳐 있으면 -1이다. 칸 위치는 위 여백 아래를 0으로 잰다.
 */
internal fun LazyGridLayoutInfo.pinnedSection(layout: MediaGridLayout<*>): Int {
    val first = visibleItemsInfo.firstOrNull { it.offset.y + it.size.height > 0 } ?: return -1
    val section = layout.gridToSection.getOrNull(first.index) ?: -1
    val header = if (section >= 0) layout.headerOf[section] else -1
    return when {
        header < 0 -> -1
        first.index == header && first.offset.y >= 0 -> -1
        else -> section
    }
}

/** 다음 묶음 머리글이 붙은 머리글 [height](px) 안으로 올라온 만큼 밀어 올릴 거리(px, 0 이하). */
internal fun LazyGridLayoutInfo.pinnedPush(layout: MediaGridLayout<*>, section: Int, height: Int): Int {
    val next = layout.nextHeader(section)
    if (next < 0) return 0
    val item = visibleItemsInfo.firstOrNull { it.index == next } ?: return 0
    return (item.offset.y - height).coerceAtMost(0)
}

@Composable
private fun <T> rememberSelectAll(
    enabled: Boolean,
    read: (T) -> Boolean,
    write: (T, Boolean) -> Unit,
    capacity: () -> Int,
    onLimited: ((selected: Int, skipped: Int) -> Unit)?,
    notice: MutableState<String?>,
): MediaSelection<T>? {
    val currentRead by rememberUpdatedState(read)
    val currentWrite by rememberUpdatedState(write)
    val currentCapacity by rememberUpdatedState(capacity)
    val currentOnLimited by rememberUpdatedState(onLimited)
    val resources = LocalResources.current
    if (!enabled) return null
    return remember(resources, notice) {
        MediaSelection(
            read = { currentRead(it) },
            write = { item, on -> currentWrite(item, on) },
            capacity = { currentCapacity() },
            onLimited = { selected, skipped ->
                val limited = currentOnLimited
                if (limited != null) {
                    limited(selected, skipped)
                } else {
                    notice.value = if (selected > 0) {
                        resources.getString(R.string.kinetica_ui_media_select_capped, selected)
                    } else {
                        resources.getString(R.string.kinetica_ui_media_select_full)
                    }
                }
            },
        )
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
private class MediaSelection<T>(
    private val read: (T) -> Boolean,
    private val write: (T, Boolean) -> Unit,
    private val capacity: () -> Int,
    private val onLimited: (selected: Int, skipped: Int) -> Unit,
) {
    fun allSelected(items: List<T>): Boolean = items.all(read)

    /** 모두 골라져 있으면 모두 풀고, 아니면 고르지 않은 항목을 앞에서부터 더 고를 수 있는 만큼만 고른다. */
    fun toggleAll(items: List<T>) {
        if (allSelected(items)) {
            items.forEach { if (read(it)) write(it, false) }
            return
        }
        val missing = items.filterNot(read)
        val picked = missing.take(capacity().coerceAtLeast(0))
        picked.forEach { write(it, true) }
        if (picked.size < missing.size) onLimited(picked.size, missing.size - picked.size)
    }
}

@Composable
private fun <T> MediaGridHeader(title: String, items: List<T>, selection: MediaSelection<T>?) {
    val surface = KineticaTheme.surface
    val selectAllName = stringResource(R.string.kinetica_ui_media_select_section, title)
    Row(
        Modifier
            .fillMaxWidth()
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
private const val TOP_KEY = "kinetica-media-grid-top"
private const val BOTTOM_KEY = "kinetica-media-grid-bottom"
private const val NOTICE_MS = 2_000L
private const val HEADER_DARK = 0xF2121214
private const val HEADER_LIGHT = 0xF5FFFFFF
private const val HASH = 31

package com.naury.kinetica.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/** [KEmojiPicker]의 기본값 */
public object KEmojiPickerDefaults {
    /** 격자 칸 최소 크기. 폭에 맞춰 칸 수를 정하고 남는 폭은 칸에 나눈다. */
    public val CellSize: Dp = 46.dp

    /** 최근 목록 최대 개수 */
    public const val MAX_RECENT: Int = 32
}

/**
 * 이모지 선택판. 위에서부터 검색창, 분류 탭, 이모지 격자다. 격자를 스크롤하면 보이는 분류의 탭이 따라 고르고, 탭을 누르면 그 분류로 옮긴다.
 * 고른 이모지는 [onSelect]로 넘기고 [KEmojiPickerState.recent] 맨 앞에 넣는다. 최근 목록이 있으면 '최근' 탭이 맨 앞에 생긴다.
 *
 * 손과 사람 이모지는 칸 아래 끝에 작은 삼각형이 있고, 길게 누르면 피부색 6가지를 고르는 판이 뜬다. 고른 피부색은
 * [KEmojiPickerState.skinTone]이 되어 다음부터 그냥 눌러도 그 색으로 고른다. TalkBack은 칸마다 이모지 이름을 읽고,
 * 피부색은 길게 누르기 동작('피부색 선택')으로 고른다. 분류 탭이 화면 폭에 다 들어가지 않으면 탭 줄을 가로로 스크롤한다.
 *
 * 이름은 화면 언어를 따른다. 한국어와 영어는 내장 이름, 일본어, 중국어(간체, 번체), 독일어, 스페인어, 프랑스어, 포르투갈어(브라질),
 * 러시아어, 인도네시아어, 태국어, 베트남어는 유니코드 CLDR 짧은 이름이고 그 밖의 언어는 영어다. 검색은 화면 언어 이름과 영어 이름을 함께 본다.
 *
 * 선택판을 시트처럼 열고 닫는 자리에 두면 [rememberKEmojiPickerState]는 닫을 때 사라지므로, 최근 목록과 피부색을 지키려면
 * [KEmojiPickerState]를 ViewModel 같은 곳에 만들어 [state]로 넘긴다.
 *
 * 격자라서 높이가 정해진 자리에 넣어야 한다. 바텀 시트 안이면 `Modifier.height(360.dp)`처럼 높이를 준다.
 *
 * ```kotlin
 * val draft = rememberTextFieldState()
 * KEmojiPicker(onSelect = { draft.edit { insert(selection.start, it) } }, Modifier.fillMaxWidth().height(320.dp))
 * ```
 *
 * @param searchable false면 검색창을 두지 않는다.
 * @param cellSize 격자 칸 최소 크기. 0 이하면 [IllegalArgumentException]을 던진다.
 * @param filter 보여 줄 이모지를 고른다. false를 돌려준 이모지는 분류, 검색 결과, 최근 목록 어디에도 나오지 않고,
 * 남은 이모지가 없는 분류는 탭과 머리글을 두지 않는다. 깃발을 빼려면 `{ it.category != KEmojiCategory.Flags }`처럼 쓴다.
 * null이면 모두 보여 준다.
 */
@Composable
public fun KEmojiPicker(
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    state: KEmojiPickerState = rememberKEmojiPickerState(),
    searchable: Boolean = true,
    cellSize: Dp = KEmojiPickerDefaults.CellSize,
    surface: SurfaceStyle = KineticaTheme.surface,
    filter: ((KEmoji) -> Boolean)? = null,
) {
    require(cellSize > 0.dp) { "cellSize는 0보다 커야 합니다." }
    val names = rememberKEmojiNames()
    val query = state.query
    val recent = state.recent.toList()
    val sections = remember(recent, query, names, filter) { emojiSections(recent, query, names, filter) }
    val pick by rememberUpdatedState(onSelect)
    val choose: (String) -> Unit = { emoji ->
        state.record(emoji)
        pick(emoji)
    }
    Column(modifier) {
        if (searchable) {
            KSearchBar(
                query,
                { state.query = it },
                onSearch = {},
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                placeholder = stringResource(R.string.kinetica_ui_emoji_search),
                surface = surface,
                showCancel = false,
            )
        }
        if (query.isBlank()) EmojiTabs(sections, state, surface)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (sections.cells.isEmpty()) {
                ThemedText(
                    stringResource(R.string.kinetica_ui_emoji_no_results),
                    Modifier.align(Alignment.Center).padding(16.dp),
                    style = TextStyle(color = surface.muted(MUTED_ALPHA), fontSize = 15.sp, textAlign = TextAlign.Center),
                )
            } else {
                EmojiGrid(sections, state, EmojiCellLook(cellSize, names, surface, choose))
            }
        }
    }
}

/** 격자에 놓는 한 칸. 분류 머리글이거나 이모지다. */
internal sealed interface EmojiItem

internal class EmojiHeader(val category: KEmojiCategory) : EmojiItem

/** [text]는 실제로 넣을 글자(최근 목록이면 피부색을 입힌 글자)이고 [emoji]는 이름과 피부색 정보를 가진 표의 항목이다. */
internal class EmojiCell(val text: String, val emoji: KEmoji?, val category: KEmojiCategory) : EmojiItem

/** 격자 칸 목록과 분류마다 머리글이 놓인 자리 */
internal class EmojiSections(val cells: List<EmojiItem>, val headers: List<Pair<KEmojiCategory, Int>>)

/**
 * 최근 목록과 검색어로 격자 칸을 만든다. 검색어가 있으면 머리글 없이 결과만 둔다.
 * [filter]가 거른 이모지는 빼고, 빈 분류는 머리글도 두지 않는다. 표에 없는 최근 글자는 거를 수 없으므로 그대로 둔다.
 */
internal fun emojiSections(
    recent: List<String>,
    query: String,
    names: KEmojiNames? = null,
    filter: ((KEmoji) -> Boolean)? = null,
): EmojiSections {
    val shown: (KEmoji) -> Boolean = filter ?: { true }
    if (query.isNotBlank()) {
        val found = KEmojis.search(query, names).filter(shown)
        return EmojiSections(found.map { EmojiCell(it.value, it, it.category) }, emptyList())
    }
    val cells = ArrayList<EmojiItem>(KEmojis.all.size + recent.size + KEmojiCategory.entries.size)
    val headers = ArrayList<Pair<KEmojiCategory, Int>>()
    fun section(category: KEmojiCategory, items: List<EmojiCell>) {
        if (items.isEmpty()) return
        headers += category to cells.size
        cells += EmojiHeader(category)
        cells += items
    }
    val recentCells = recent.mapNotNull { text ->
        val emoji = KEmojis.find(text)
        if (emoji != null && !shown(emoji)) null else EmojiCell(text, emoji, KEmojiCategory.Recent)
    }
    section(KEmojiCategory.Recent, recentCells)
    val byCategory = KEmojis.all.filter(shown).groupBy { it.category }
    KEmojiCategory.entries.forEach { category ->
        byCategory[category]?.let { list -> section(category, list.map { EmojiCell(it.value, it, category) }) }
    }
    return EmojiSections(cells, headers)
}

/** 격자 위치 [firstVisible]에서 보이는 분류. 그 위치보다 앞에 있는 마지막 머리글의 분류다. */
internal fun visibleCategory(headers: List<Pair<KEmojiCategory, Int>>, firstVisible: Int): KEmojiCategory? =
    headers.lastOrNull { it.second <= firstVisible }?.first ?: headers.firstOrNull()?.first

/** 칸을 그리는 고정 값 */
private class EmojiCellLook(val size: Dp, val names: KEmojiNames, val surface: SurfaceStyle, val choose: (String) -> Unit)

@Composable
private fun EmojiTabs(sections: EmojiSections, state: KEmojiPickerState, surface: SurfaceStyle) {
    val scope = rememberCoroutineScope()
    val headers = sections.headers
    val current by remember(headers) { derivedStateOf { visibleCategory(headers, state.grid.firstVisibleItemIndex) } }
    val index = headers.indexOfFirst { it.first == current }.coerceAtLeast(0)
    val still = reducedMotion()
    val position by animateFloatAsState(
        index.toFloat(),
        if (still) snap() else spring(dampingRatio = TAB_DAMPING, stiffness = TAB_STIFFNESS),
        label = "emoji-tab",
    )
    val accent = KineticaTheme.colors.accent
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val count = headers.size.coerceAtLeast(1)
    val scroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // 좁은 화면에서 탭을 폭에 나누면 누르는 자리가 48dp보다 작아지므로, 그때는 탭을 48dp로 두고 줄을 가로로 스크롤한다.
        val tabWidth = maxOf(maxWidth / count, TAB_MIN_WIDTH)
        val tabPx = with(LocalDensity.current) { tabWidth.roundToPx() }
        LaunchedEffect(index, tabPx) {
            val viewport = scroll.viewportSize
            if (viewport <= 0 || scroll.maxValue == 0) return@LaunchedEffect
            // 가로 스크롤 값은 RTL에서도 시작 쪽부터 잰다.
            val target = (tabPx * index - (viewport - tabPx) / 2).coerceIn(0, scroll.maxValue)
            if (still) scroll.scrollTo(target) else scroll.animateScrollTo(target)
        }
        Row(
            Modifier
                .horizontalScroll(scroll)
                .width(tabWidth * count)
                .height(TAB_HEIGHT)
                .drawBehind {
                    val width = size.width / count
                    val line = INDICATOR.toPx()
                    val inset = width * INDICATOR_INSET
                    val start = if (rtl) size.width - width * (position + 1) else width * position
                    drawRoundRect(
                        accent,
                        Offset(start + inset, size.height - line),
                        Size(width - inset * 2, line),
                        CornerRadius(line / 2),
                    )
                },
        ) {
            headers.forEachIndexed { i, (category, at) ->
                EmojiTab(category, i == index, tabWidth, surface) { scope.launch { state.grid.scrollToItem(at) } }
            }
        }
    }
}

@Composable
private fun EmojiTab(category: KEmojiCategory, selected: Boolean, width: Dp, surface: SurfaceStyle, onClick: () -> Unit) {
    val label = categoryLabel(category)
    Box(
        Modifier
            .width(width)
            .height(TAB_HEIGHT)
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Tab
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        ThemedText(
            categoryGlyph(category),
            // 색 이모지는 글자 색을 무시하므로 흐리게 할 때는 층 투명도를 쓴다.
            Modifier.graphicsLayer { alpha = if (selected) 1f else TAB_IDLE_ALPHA },
            style = TextStyle(fontSize = 20.sp, textAlign = TextAlign.Center, color = surface.contentColor),
        )
    }
}

@Composable
private fun EmojiGrid(sections: EmojiSections, state: KEmojiPickerState, look: EmojiCellLook) {
    val cells = sections.cells
    LazyVerticalGrid(
        GridCells.Adaptive(look.size),
        Modifier.fillMaxWidth(),
        state.grid,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
    ) {
        items(
            cells.size,
            key = { i ->
                when (val item = cells[i]) {
                    is EmojiHeader -> "h:${item.category}"
                    is EmojiCell -> "${item.category}:${item.text}"
                }
            },
            span = { i -> if (cells[i] is EmojiHeader) GridItemSpan(maxLineSpan) else GridItemSpan(1) },
            contentType = { i -> if (cells[i] is EmojiHeader) HEADER_TYPE else CELL_TYPE },
        ) { i ->
            when (val item = cells[i]) {
                is EmojiHeader -> EmojiHeaderRow(item.category, look.surface)
                is EmojiCell -> EmojiCellBox(item, state, look)
            }
        }
    }
}

@Composable
private fun EmojiHeaderRow(category: KEmojiCategory, surface: SurfaceStyle) {
    ThemedText(
        categoryLabel(category),
        Modifier.fillMaxWidth().padding(start = 8.dp, top = 12.dp, bottom = 6.dp).semantics { heading() },
        style = TextStyle(color = surface.muted(MUTED_ALPHA), fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
        maxLines = 1,
    )
}

@Composable
private fun EmojiCellBox(cell: EmojiCell, state: KEmojiPickerState, look: EmojiCellLook) {
    val emoji = cell.emoji?.takeIf { it.supportsSkinTone && cell.category != KEmojiCategory.Recent }
    val tones = emoji != null
    val shown = emoji?.withSkinTone(state.skinTone) ?: cell.text
    val name = cell.emoji?.let { look.names[it] } ?: cell.text
    val toneLabel = stringResource(R.string.kinetica_ui_emoji_skin_tone)
    val haptic = kHapticFeedback()
    val mark = look.surface.muted(MUTED_ALPHA)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val shape = RoundedCornerShape(CELL_RADIUS)
    val openTones = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        state.toneTarget = emoji
    }
    Box(
        Modifier
            .size(look.size)
            .clip(shape)
            // 길게 누르기 동작 자체에 '피부색 선택' 이름을 붙인다. 같은 일을 하는 사용자 정의 동작을 따로 두면 TalkBack 메뉴에 두 번 나온다.
            .kCombinedClickable(shape, onLongClickLabel = if (tones) toneLabel else null, onLongClick = if (tones) openTones else null) {
                look.choose(shown)
            }
            .clearAndSetSemantics {
                contentDescription = name
                role = Role.Button
            }
            .toneMark(tones, mark, rtl),
        contentAlignment = Alignment.Center,
    ) {
        ThemedText(
            shown,
            style = TextStyle(fontSize = EMOJI_SIZE, textAlign = TextAlign.Center),
            maxLines = 1,
        )
        if (emoji != null) {
            SkinTonePopup(emoji, state.toneTarget == emoji, state, look)
            // 칸이 스크롤로 구성에서 빠지면 판도 함께 사라지므로, 대상을 비워 칸이 돌아왔을 때 판이 다시 뜨지 않게 한다.
            DisposableEffect(emoji) {
                onDispose { if (state.toneTarget == emoji) state.toneTarget = null }
            }
        }
    }
}

/** 피부색을 고를 수 있는 칸은 아래 끝 모서리에 작은 삼각형을 그린다. */
private fun Modifier.toneMark(show: Boolean, color: Color, rtl: Boolean): Modifier = if (!show) {
    this
} else {
    drawWithContent {
        drawContent()
        val s = TONE_MARK.toPx()
        val inset = TONE_MARK_INSET.toPx()
        val corner = if (rtl) inset else size.width - inset
        val inner = if (rtl) corner + s else corner - s
        val bottom = size.height - inset
        val path = Path().apply {
            moveTo(corner, bottom - s)
            lineTo(corner, bottom)
            lineTo(inner, bottom)
            close()
        }
        drawPath(path, color)
    }
}

/** 칸 위아래에 뜨는 피부색 6가지 판. 고르면 그 피부색을 기본으로 삼고 바로 고른다. [visible]이 false가 되면 닫히는 애니메이션 뒤 사라진다. */
@Composable
private fun SkinTonePopup(emoji: KEmoji, visible: Boolean, state: KEmojiPickerState, look: EmojiCellLook) {
    val anchor = remember { PopupAnchor() }
    val frame = remember(state) { AnchoredFrame(focusable = true, onDismiss = { state.toneTarget = null }) }
    val shape = RoundedCornerShape(CELL_RADIUS)
    val toneNames = KEmojiSkinTone.entries.map { skinToneLabel(it) }
    AnchoredPopup(visible, anchor, frame) { transition, geometry ->
        PopupPanel(transition, geometry, look.surface) {
            Row(Modifier.padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                KEmojiSkinTone.entries.forEachIndexed { i, tone ->
                    val text = emoji.withSkinTone(tone)
                    val label = "${look.names[emoji]}, ${toneNames[i]}"
                    Box(
                        Modifier
                            .size(look.size)
                            .clip(shape)
                            .kClickable(shape) {
                                state.skinTone = tone
                                state.toneTarget = null
                                look.choose(text)
                            }
                            .clearAndSetSemantics {
                                contentDescription = label
                                role = Role.Button
                                selected = tone == state.skinTone
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        ThemedText(text, style = TextStyle(fontSize = EMOJI_SIZE, textAlign = TextAlign.Center), maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun categoryLabel(category: KEmojiCategory): String = stringResource(
    when (category) {
        KEmojiCategory.Recent -> R.string.kinetica_ui_emoji_recent
        KEmojiCategory.People -> R.string.kinetica_ui_emoji_people
        KEmojiCategory.Nature -> R.string.kinetica_ui_emoji_nature
        KEmojiCategory.Food -> R.string.kinetica_ui_emoji_food
        KEmojiCategory.Activity -> R.string.kinetica_ui_emoji_activity
        KEmojiCategory.Travel -> R.string.kinetica_ui_emoji_travel
        KEmojiCategory.Objects -> R.string.kinetica_ui_emoji_objects
        KEmojiCategory.Symbols -> R.string.kinetica_ui_emoji_symbols
        KEmojiCategory.Flags -> R.string.kinetica_ui_emoji_flags
    },
)

@Composable
private fun skinToneLabel(tone: KEmojiSkinTone): String = stringResource(
    when (tone) {
        KEmojiSkinTone.Default -> R.string.kinetica_ui_emoji_tone_default
        KEmojiSkinTone.Light -> R.string.kinetica_ui_emoji_tone_light
        KEmojiSkinTone.MediumLight -> R.string.kinetica_ui_emoji_tone_medium_light
        KEmojiSkinTone.Medium -> R.string.kinetica_ui_emoji_tone_medium
        KEmojiSkinTone.MediumDark -> R.string.kinetica_ui_emoji_tone_medium_dark
        KEmojiSkinTone.Dark -> R.string.kinetica_ui_emoji_tone_dark
    },
)

/** 탭에 그리는 대표 이모지 */
private fun categoryGlyph(category: KEmojiCategory): String = when (category) {
    KEmojiCategory.Recent -> "🕘"
    KEmojiCategory.People -> "😀"
    KEmojiCategory.Nature -> "🐻"
    KEmojiCategory.Food -> "🍔"
    KEmojiCategory.Activity -> "⚽"
    KEmojiCategory.Travel -> "🚗"
    KEmojiCategory.Objects -> "💡"
    KEmojiCategory.Symbols -> "❤️"
    KEmojiCategory.Flags -> "🏁"
}

private val TAB_HEIGHT = 44.dp
private val TAB_MIN_WIDTH = 48.dp
private val INDICATOR = 3.dp
private val CELL_RADIUS = 12.dp
private val TONE_MARK = 5.dp
private val TONE_MARK_INSET = 4.dp
private val EMOJI_SIZE = 28.sp
private const val INDICATOR_INSET = 0.22f
private const val TAB_IDLE_ALPHA = 0.45f
private const val TAB_DAMPING = 0.8f
private const val TAB_STIFFNESS = 600f
private const val MUTED_ALPHA = 0.6f
private const val HEADER_TYPE = 0
private const val CELL_TYPE = 1

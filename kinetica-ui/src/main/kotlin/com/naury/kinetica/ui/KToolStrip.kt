package com.naury.kinetica.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * [KToolStrip]에 놓는 도구 하나. 아이콘은 [icon]과 [painter] 중 하나를 준다. 둘 다 있으면 [painter]를 쓴다.
 *
 * @property key 도구를 가리키는 값. 문자열이나 enum처럼 `equals`로 견줄 수 있는 값이면 된다. 한 줄 안에서 겹치면 안 되고,
 *   [KToolStrip]의 `selectedKey`와 `==`로 견준다.
 * @property label 아이콘 아래 이름. TalkBack이 버튼 이름으로 읽는다.
 * @property enabled `false`면 누를 수 없고 흐리게 그린다.
 * @property badge 아이콘 모서리에 붙일 개수. `null`이거나 0 이하면 붙이지 않는다.
 * @property dot `true`면 숫자 없이 작은 점 배지를 붙인다. [badge]보다 우선한다.
 * @property tint 이 도구만의 아이콘과 이름 색. 삭제처럼 경고색이 필요한 도구에 준다. 열린 도구는 선택 색이 우선한다.
 * @throws IllegalArgumentException [icon]과 [painter]가 모두 `null`일 때
 */
@Immutable
public data class KToolItem(
    val key: Any,
    val label: String,
    val icon: ImageVector? = null,
    val painter: Painter? = null,
    val enabled: Boolean = true,
    val badge: Int? = null,
    val dot: Boolean = false,
    val tint: Color = Color.Unspecified,
) {
    init {
        require(icon != null || painter != null) { "icon이나 painter 중 하나는 있어야 합니다." }
    }
}

/** [KToolStrip]이 도구를 늘어놓는 방식 */
public enum class KToolStripLayout {
    /** 창 폭이 600dp 이상이고 줄 자체의 폭도 480dp 이상이면 [Wrap], 아니면 [Scroll]이다. 폴더블을 펴고 접으면 따라 바뀐다. */
    Auto,

    /** 한 줄로 늘어놓고 가로로 스크롤한다. 가려진 쪽 끝을 흐리고 작은 화살표를 띄운다. */
    Scroll,

    /** 같은 폭 칸을 늘어놓고, 넘치면 다음 줄로 넘긴다. 칸 폭이 같아 격자처럼 보인다. 칸 폭과 줄당 칸 수는 [KToolStrip]이 정한다. */
    Wrap,
}

/** [KToolStrip]의 도구가 줄 폭보다 좁을 때 남는 자리를 나누는 방식. 넘쳐서 스크롤할 때는 늘 시작 쪽부터 붙여 놓는다. */
public enum class KToolStripArrangement {
    /** 시작 쪽부터 도구 간격만 두고 붙여 놓는다. */
    Start,

    /** 도구 간격만 두고 묶어서 가운데에 놓는다. */
    Center,

    /** 남는 자리를 도구 사이와 양 끝에 고르게 나눈다. 간격은 도구 간격보다 좁아지지 않는다. */
    Spread,
}

/**
 * 사진이나 영상 편집기 아래에 놓는 도구 줄. 도구마다 아이콘이 위, 이름이 아래인 버튼이고, 누르면 그 도구를 연다.
 *
 * 좁은 화면에서는 한 줄로 가로 스크롤한다. 화면 밖에 도구가 더 있는 쪽은 끝을 흐리고 작은 화살표를 띄우며, 화살표를 누르면
 * 보이는 폭의 80%만큼 넘긴다. RTL에서는 시작과 끝, 화살표 방향이 함께 바뀐다. 넓은 화면에서는 [layout]에 따라 여러 줄로 늘어놓는다.
 *
 * 도구는 탭이 아니라 도구를 여는 버튼이므로 TalkBack은 '버튼'으로 읽고, 지금 열린 도구([selectedKey])에는 '선택됨'을 붙인다.
 *
 * ```kotlin
 * KToolStrip(
 *     items = listOf(
 *         KToolItem("crop", "자르기", KIcons.Crop),
 *         KToolItem("rotate", "회전", KIcons.Rotate),
 *         KToolItem("delete", "삭제", KIcons.Trash, tint = KineticaTheme.colors.destructive),
 *     ),
 *     selectedKey = openTool,
 *     onItemClick = { openTool = it.key },
 * )
 * ```
 *
 * @param items 도구 목록. 같은 `key`가 둘 이상이면 [IllegalArgumentException]을 던진다.
 * @param onItemClick 도구를 눌렀을 때. 누를 수 없는 도구로는 부르지 않는다.
 * @param selectedKey 지금 열린 도구의 `key`. `null`이면 열린 도구가 없다.
 * @param selectedColor 열린 도구의 아이콘과 이름 색. 같은 색을 옅게 바탕에도 깐다. 지정하지 않으면 강조색이다.
 * @param contentPadding 줄 양 끝 여백. 스크롤할 때는 내용 안쪽 여백이라 스크롤하면 함께 밀려 나간다.
 * @param itemSpacing 도구 사이 간격. [KToolStripLayout.Wrap]에서는 줄 사이 간격이기도 하다.
 * @param surface 가장자리 화살표 바탕의 표면 스타일
 * @param arrangement 도구가 줄 폭보다 좁을 때 남는 자리를 나누는 방식. [KToolStripLayout.Wrap]에서는 줄마다 따로 적용한다.
 * @param columns [KToolStripLayout.Wrap]에서 한 줄에 놓을 칸 수. 주면 줄 폭을 칸 수로 나눠 칸 폭을 정하고 [cellWidth]는 보지 않는다.
 *   넓은 화면의 옆 패널처럼 격자 칸 수를 고정할 때 쓴다. 1 미만이면 [IllegalArgumentException]을 던진다. 스크롤할 때는 보지 않는다.
 * @param cellWidth [KToolStripLayout.Wrap]에서 [columns]가 `null`일 때 칸 하나의 폭. 0dp 이하이면 [IllegalArgumentException]을 던진다.
 * @param labelMaxLines 도구 이름이 차지할 수 있는 줄 수. 독일어나 러시아어처럼 번역이 길어 잘릴 때 2를 준다. 1과 2 사이로 맞춘다.
 *   한 줄에 놓인 도구는 이름 줄 수와 상관없이 높이가 같다.
 */
@Composable
public fun KToolStrip(
    items: List<KToolItem>,
    onItemClick: (KToolItem) -> Unit,
    modifier: Modifier = Modifier,
    selectedKey: Any? = null,
    layout: KToolStripLayout = KToolStripLayout.Auto,
    selectedColor: Color = Color.Unspecified,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp),
    itemSpacing: Dp = 4.dp,
    surface: SurfaceStyle = KineticaTheme.surface,
    arrangement: KToolStripArrangement = KToolStripArrangement.Start,
    columns: Int? = null,
    cellWidth: Dp = WRAP_CELL_WIDTH,
    labelMaxLines: Int = 1,
) {
    require(columns == null || columns >= 1) { "columns는 1 이상이어야 합니다." }
    require(cellWidth > 0.dp) { "cellWidth는 0dp보다 커야 합니다." }
    require(items.mapTo(HashSet()) { it.key }.size == items.size) { "items의 key가 겹치면 안 됩니다." }
    val accent = if (selectedColor.isSpecified) selectedColor else KineticaTheme.colors.accent
    val window = rememberKWindowLayout()
    BoxWithConstraints(modifier.fillMaxWidth().semantics { isTraversalGroup = true }) {
        val wrap = when (layout) {
            KToolStripLayout.Scroll -> false
            KToolStripLayout.Wrap -> true
            KToolStripLayout.Auto -> !window.isCompact && maxWidth >= AUTO_WRAP_MIN_WIDTH
        }
        val tools = ToolRow(items, selectedKey, accent, onItemClick, labelMaxLines.coerceIn(1, MAX_LABEL_LINES))
        val spacing = toolArrangement(arrangement, itemSpacing)
        if (wrap) {
            WrappedTools(tools, contentPadding, spacing, itemSpacing, WrapCells(columns, cellWidth))
        } else {
            ScrollingTools(tools, contentPadding, spacing, surface, maxWidth)
        }
    }
}

/** 두 배치 방식이 함께 쓰는 도구 목록과 선택 상태 */
private class ToolRow(
    val items: List<KToolItem>,
    val selectedKey: Any?,
    val accent: Color,
    val onItemClick: (KToolItem) -> Unit,
    val labelMaxLines: Int,
)

/** 줄 바꿈 배치의 칸 크기 선택. [columns]가 있으면 그쪽이 우선한다. */
private class WrapCells(val columns: Int?, val cellWidth: Dp)

private fun toolArrangement(arrangement: KToolStripArrangement, itemSpacing: Dp): Arrangement.Horizontal = when (arrangement) {
    KToolStripArrangement.Start -> Arrangement.spacedBy(itemSpacing)
    KToolStripArrangement.Center -> Arrangement.spacedBy(itemSpacing, Alignment.CenterHorizontally)
    KToolStripArrangement.Spread -> SpreadArrangement(itemSpacing)
}

/**
 * 남는 자리를 도구 사이와 양 끝에 고르게 나누는 배치. 고르게 나눈 간격이 [minGap]보다 좁으면 [minGap]으로 묶어 가운데에 둔다.
 * `spacing`을 [minGap]으로 알려 줘서 줄 바꿈 배치가 이 간격으로 줄을 나눈다.
 */
private class SpreadArrangement(private val minGap: Dp) : Arrangement.Horizontal {
    override val spacing: Dp get() = minGap

    override fun Density.arrange(totalSize: Int, sizes: IntArray, layoutDirection: LayoutDirection, outPositions: IntArray) {
        // 양 끝까지 n+1칸으로 나눈 간격이 최소 간격보다 좁으면 최소 간격으로 묶어 가운데에 둔다. 넘칠 때는 시작 쪽부터 놓인다.
        val evenGap = (totalSize - sizes.sum()).toFloat() / (sizes.size + 1)
        val arrangement = if (sizes.isNotEmpty() && evenGap >= minGap.toPx()) {
            Arrangement.SpaceEvenly
        } else {
            Arrangement.spacedBy(minGap, Alignment.CenterHorizontally)
        }
        with(arrangement) { arrange(totalSize, sizes, layoutDirection, outPositions) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WrappedTools(tools: ToolRow, contentPadding: PaddingValues, spacing: Arrangement.Horizontal, rowGap: Dp, cells: WrapCells) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(contentPadding)) {
        val columns = cells.columns
        val cell = if (columns == null) cells.cellWidth else ((maxWidth - spacing.spacing * (columns - 1)) / columns).coerceAtLeast(1.dp)
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = spacing,
            verticalArrangement = Arrangement.spacedBy(rowGap),
            maxItemsInEachRow = columns ?: Int.MAX_VALUE,
        ) {
            tools.items.forEach { ToolButton(tools, it, Modifier.width(cell).fillMaxRowHeight()) }
        }
    }
}

@Composable
private fun ScrollingTools(
    tools: ToolRow,
    contentPadding: PaddingValues,
    spacing: Arrangement.Horizontal,
    surface: SurfaceStyle,
    width: Dp,
) {
    val scroll = rememberScrollState()
    var viewport by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val still = isReducedMotion()
    val canBack by remember(scroll) { derivedStateOf { scroll.value > 0 } }
    val canForward by remember(scroll) { derivedStateOf { scroll.value < scroll.maxValue } }
    val page = { forward: Boolean ->
        val distance = (viewport * PAGE_FRACTION).coerceAtLeast(1f) * if (forward) 1f else -1f
        scope.launch { if (still) scroll.scrollBy(distance) else scroll.animateScrollBy(distance) }
        Unit
    }
    Box(Modifier.fillMaxWidth().onSizeChanged { viewport = it.width }) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalFadingEdges(scroll, FADE_WIDTH)
                .horizontalScroll(scroll)
                // 다 들어갈 때 남는 자리를 나눌 수 있게 줄을 보이는 폭 이상으로 늘인다. 높이는 가장 큰 도구에 맞춰 모두 같게 한다.
                .widthIn(min = width)
                .height(IntrinsicSize.Max)
                .padding(contentPadding),
            horizontalArrangement = spacing,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tools.items.forEach { ToolButton(tools, it, Modifier.fillMaxHeight()) }
        }
        EdgeArrow(canBack, forward = false, surface, still, Modifier.align(Alignment.CenterStart)) { page(false) }
        EdgeArrow(canForward, forward = true, surface, still, Modifier.align(Alignment.CenterEnd)) { page(true) }
    }
}

@Composable
private fun ToolButton(tools: ToolRow, item: KToolItem, modifier: Modifier) {
    val selected = item.key == tools.selectedKey
    val painter = item.painter ?: rememberVectorPainter(requireNotNull(item.icon))
    LabeledIconButton(
        icon = painter,
        label = item.label,
        onClick = { tools.onItemClick(item) },
        modifier = modifier,
        tint = if (selected) tools.accent else item.tint,
        enabled = item.enabled,
        iconSize = KMetrics.ButtonIcon,
        shape = shapeFor { KShapeToken.Medium },
        selected = selected,
        selectedFill = tools.accent.copy(alpha = SELECTED_FILL_ALPHA),
        iconModifier = Modifier.kBadge(item.badge, item.dot),
        labelMaxLines = tools.labelMaxLines,
    )
}

/** 가려진 쪽 끝의 작은 화살표. 누르면 그쪽으로 한 쪽 넘긴다. 갈매기 아이콘이 RTL에서 저절로 뒤집혀 늘 바깥을 가리킨다. */
@Composable
private fun EdgeArrow(visible: Boolean, forward: Boolean, surface: SurfaceStyle, still: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val duration = if (still) 0 else ARROW_FADE_MS
    AnimatedVisibility(visible, modifier, enter = fadeIn(tween(duration)), exit = fadeOut(tween(duration))) {
        val ink = LocalKineticaContentColor.current
        val label = stringResource(if (forward) R.string.kinetica_ui_tools_next else R.string.kinetica_ui_tools_previous)
        Box(
            Modifier
                .size(ARROW_TOUCH, KMetrics.Touch)
                .semantics { contentDescription = label }
                .clickable(null, KIndication(CircleShape, ink), role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(ARROW_DISC).kSurface(surface, CircleShape), contentAlignment = Alignment.Center) {
                Image(
                    rememberVectorPainter(if (forward) KIcons.ChevronForward else KIcons.ChevronBack),
                    null,
                    Modifier.size(ARROW_ICON),
                    colorFilter = ColorFilter.tint(ink),
                )
            }
        }
    }
}

private val AUTO_WRAP_MIN_WIDTH = 480.dp
private val WRAP_CELL_WIDTH = 72.dp
private val FADE_WIDTH = 40.dp
private val ARROW_TOUCH = 36.dp
private val ARROW_DISC = 24.dp
private val ARROW_ICON = 16.dp
private const val ARROW_FADE_MS = 150
private const val SELECTED_FILL_ALPHA = 0.12f
private const val MAX_LABEL_LINES = 2

// 한 쪽을 넘겨도 앞쪽 끝 도구가 조금 남아 어디서 이어지는지 보이게 한다.
private const val PAGE_FRACTION = 0.8f

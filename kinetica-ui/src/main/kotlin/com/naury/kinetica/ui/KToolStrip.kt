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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * [KToolStrip]에 놓는 도구 하나. 아이콘은 [icon]과 [painter] 중 하나를 준다. 둘 다 있으면 [painter]를 쓴다.
 *
 * @property key 도구를 가리키는 값. 한 줄 안에서 겹치면 안 되고, [KToolStrip]의 `selectedKey`와 견준다.
 * @property label 아이콘 아래 이름. TalkBack이 버튼 이름으로 읽는다.
 * @property enabled `false`면 누를 수 없고 흐리게 그린다.
 * @property badge 아이콘 모서리에 붙일 개수. `null`이거나 0 이하면 붙이지 않는다.
 * @property dot `true`면 숫자 없이 작은 점 배지를 붙인다. [badge]보다 우선한다.
 * @property tint 이 도구만의 아이콘과 이름 색. 삭제처럼 경고색이 필요한 도구에 준다. 열린 도구는 선택 색이 우선한다.
 * @throws IllegalArgumentException [icon]과 [painter]가 모두 `null`일 때
 */
@Immutable
public data class KToolItem(
    val key: String,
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

    /** 같은 폭 칸을 가운데 정렬로 늘어놓고, 넘치면 다음 줄로 넘긴다. 칸 폭이 같아 격자처럼 보인다. */
    Wrap,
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
 * @param itemSpacing 도구 사이 간격
 * @param surface 가장자리 화살표 바탕의 표면 스타일
 */
@Composable
public fun KToolStrip(
    items: List<KToolItem>,
    onItemClick: (KToolItem) -> Unit,
    modifier: Modifier = Modifier,
    selectedKey: String? = null,
    layout: KToolStripLayout = KToolStripLayout.Auto,
    selectedColor: Color = Color.Unspecified,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp),
    itemSpacing: Dp = 4.dp,
    surface: SurfaceStyle = KineticaTheme.surface,
) {
    require(items.mapTo(HashSet()) { it.key }.size == items.size) { "items의 key가 겹치면 안 됩니다." }
    val accent = if (selectedColor.isSpecified) selectedColor else KineticaTheme.colors.accent
    val window = rememberKWindowLayout()
    BoxWithConstraints(modifier.fillMaxWidth().semantics { isTraversalGroup = true }) {
        val wrap = when (layout) {
            KToolStripLayout.Scroll -> false
            KToolStripLayout.Wrap -> true
            KToolStripLayout.Auto -> !window.isCompact && maxWidth >= AUTO_WRAP_MIN_WIDTH
        }
        val tools = ToolRow(items, selectedKey, accent, onItemClick)
        if (wrap) WrappedTools(tools, contentPadding, itemSpacing) else ScrollingTools(tools, contentPadding, itemSpacing, surface)
    }
}

/** 두 배치 방식이 함께 쓰는 도구 목록과 선택 상태 */
private class ToolRow(val items: List<KToolItem>, val selectedKey: String?, val accent: Color, val onItemClick: (KToolItem) -> Unit)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WrappedTools(tools: ToolRow, contentPadding: PaddingValues, itemSpacing: Dp) {
    FlowRow(
        Modifier.fillMaxWidth().padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(itemSpacing, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(itemSpacing),
    ) {
        tools.items.forEach { ToolButton(tools, it, Modifier.width(WRAP_CELL_WIDTH)) }
    }
}

@Composable
private fun ScrollingTools(tools: ToolRow, contentPadding: PaddingValues, itemSpacing: Dp, surface: SurfaceStyle) {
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
                .padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(itemSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tools.items.forEach { ToolButton(tools, it, Modifier) }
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

// 한 쪽을 넘겨도 앞쪽 끝 도구가 조금 남아 어디서 이어지는지 보이게 한다.
private const val PAGE_FRACTION = 0.8f

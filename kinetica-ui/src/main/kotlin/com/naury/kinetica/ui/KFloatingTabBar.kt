// 파일 이름은 대표 컴포저블을 따른다. 함께 쓰는 상태 클래스가 하나뿐이라 detekt가 그 이름을 요구한다.
@file:Suppress("MatchingDeclarationName")

package com.naury.kinetica.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * [KFloatingTabBar]가 접혔는지와 스크롤 연결. 목록에 [nestedScrollConnection]을 붙이면 아래로 스크롤할 때 접히고 위로 스크롤하면 펼쳐진다.
 * 접힘 여부는 화면 회전 뒤에도 유지된다([rememberKFloatingTabBarState]).
 */
@Stable
public class KFloatingTabBarState internal constructor(initiallyCollapsed: Boolean) {
    /** 탭 바가 선택한 탭 아이콘만 보이는 작은 캡슐로 접혔는지 */
    public var isCollapsed: Boolean by mutableStateOf(initiallyCollapsed)
        private set

    // 0이면 펼쳐져 있고 1이면 다 접혔다. 레이아웃과 그리기 단계에서만 읽는다.
    internal val progress = Animatable(if (initiallyCollapsed) 1f else 0f)
    internal var thresholdPx = 0f
    private var travel = 0f

    /** 탭 바를 펼친다. */
    public fun expand() {
        isCollapsed = false
        travel = 0f
    }

    /** 탭 바를 접는다. */
    public fun collapse() {
        isCollapsed = true
        travel = 0f
    }

    /**
     * 스크롤 목록에 `Modifier.nestedScroll(…)`로 붙이는 연결. 스크롤을 소비하지 않고 지켜보기만 한다.
     * 같은 방향으로 32dp 넘게 스크롤하면 접거나 펼치고, 목록 맨 위에서 더 당기면 펼친다.
     */
    public val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            val dy = consumed.y
            if (dy == 0f) {
                if (available.y > 0f && isCollapsed) expand()
                return Offset.Zero
            }
            if (sign(dy) != sign(travel)) travel = 0f
            travel += dy
            if (travel < -thresholdPx && !isCollapsed) {
                collapse()
            } else if (travel > thresholdPx && isCollapsed) {
                expand()
            }
            return Offset.Zero
        }
    }

    internal companion object {
        val Saver: Saver<KFloatingTabBarState, Boolean> = Saver(save = { it.isCollapsed }, restore = { KFloatingTabBarState(it) })
    }
}

/** 펼친 상태로 시작하는 [KFloatingTabBarState]를 만든다. 접힘 여부는 화면 회전과 프로세스 재시작 뒤에도 유지된다. */
@Composable
public fun rememberKFloatingTabBarState(initiallyCollapsed: Boolean = false): KFloatingTabBarState =
    rememberSaveable(saver = KFloatingTabBarState.Saver) { KFloatingTabBarState(initiallyCollapsed) }

/**
 * 화면 아래에 떠 있다가 스크롤하면 줄어드는 탭 바. 목록을 아래로 스크롤하면 시작 쪽의 작은 캡슐로 줄어들어
 * 선택한 탭 아이콘만 보이고, 위로 스크롤하거나 캡슐을 누르면 다시 펼쳐진다. [accessory]가 있으면 펼친 동안에는 탭 바 위에 붙어 있다가,
 * 접히면 캡슐 옆으로 내려와 한 줄이 된다. [KineticaScaffold]의 `bottomBar`에 넣으면 뒤로 지나가는 내용을 블러로 비춘다.
 *
 * 접힌 동안에도 TalkBack에서는 캡슐의 사용자 지정 동작으로 모든 탭에 바로 갈 수 있다. 접혀도 차지하는 높이는 그대로라
 * `KineticaScaffold`가 넘기는 아래쪽 여백이 바뀌지 않는다. '애니메이션 삭제' 설정이 켜져 있으면 움직임 없이 바로 바뀐다.
 *
 * ```kotlin
 * val bar = rememberKFloatingTabBarState()
 * KineticaScaffold(bottomBar = { KFloatingTabBar(tabs, tab, { tab = it }, state = bar, accessory = { NowPlaying() }) }) { padding ->
 *     LazyColumn(Modifier.nestedScroll(bar.nestedScrollConnection), contentPadding = padding) { … }
 * }
 * ```
 *
 * @param tabs 탭 목록. 비어 있으면 [IllegalArgumentException]을 던진다.
 * @param selectedIndex 선택된 탭의 위치(0부터). 접힌 캡슐은 이 탭의 아이콘을 보여 준다.
 * @param accessory 탭 바에 붙여 함께 움직일 내용. 캡슐 안에 그리며, 펼친 동안 높이는 56dp다.
 *   접히면 캡슐과 같은 높이로 줄어든다. [KMiniPlayerBar]를 넣으면 누를 때 이 자리에서 전체 화면 플레이어로 커진다.
 * @param lens true면 펼친 탭 바의 선택 인디케이터를 손가락으로 끌어 옮길 수 있다. 끄는 동안 인디케이터가 유리 렌즈로 부풀어 아래 탭을
 *   확대하고, 떼면 가장 가까운 탭에 붙어 그 탭을 고른다. 렌즈 확대는 Android 13(API 33)부터이고, 그 아래에서는 반투명 방울만 부푼다.
 *   탭을 누르거나 TalkBack으로 고르는 방법은 그대로다.
 */
@Composable
public fun KFloatingTabBar(
    tabs: List<KTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    state: KFloatingTabBarState = rememberKFloatingTabBarState(),
    surface: SurfaceStyle = KineticaTheme.surface,
    accessory: (@Composable () -> Unit)? = null,
    lens: Boolean = false,
) {
    require(tabs.isNotEmpty()) { "tabs가 비어 있으면 안 됩니다." }
    val density = LocalDensity.current
    state.thresholdPx = with(density) { COLLAPSE_DISTANCE.toPx() }
    val still = reducedMotion()
    LaunchedEffect(state, state.isCollapsed, still) {
        val target = if (state.isCollapsed) 1f else 0f
        if (still) state.progress.snapTo(target) else state.progress.animateTo(target, spring(COLLAPSE_DAMPING, Spring.StiffnessMediumLow))
    }
    val grow = density.fontScale.coerceIn(1f, MAX_GROW)
    val compact = compactHeight()
    val geometry = remember { FloatingGeometry() }
    val bar = shapeFor { tabBar }
    val tabLens = rememberTabLens(lens && !state.isCollapsed, tabs.size, geometry, onSelect)
    Layout(
        content = {
            Box(Modifier.layoutId(BAR_ID).then(tabLens.parts.outer).kSurface(surface, bar).clip(bar)) {
                ExpandedTabs(TabRow(tabs, selectedIndex, onSelect), state, surface, geometry, tabLens)
                CollapsedCapsule(tabs, selectedIndex, onSelect, state, surface)
            }
            if (accessory != null) {
                Box(
                    Modifier.layoutId(ACCESSORY_ID).kSurface(surface, bar).clip(bar),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    CompositionLocalProvider(LocalKineticaContentColor provides surface.contentColor, content = accessory)
                }
            }
        },
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = if (compact) COMPACT_BAR_MARGIN else 12.dp)
            .widthIn(max = FLOATING_MAX_WIDTH)
            .fillMaxWidth(),
    ) { measurables, constraints ->
        val p = state.progress.value
        val w = constraints.maxWidth
        val bar = ((if (compact) COMPACT_BAR_HEIGHT else BAR_HEIGHT) * grow).roundToPx()
        val small = (COLLAPSED_SIZE * grow).roundToPx()
        val gap = ITEM_GAP.roundToPx()
        val accessoryMeasurable = measurables.firstOrNull { it.layoutId == ACCESSORY_ID }
        val acc = if (accessoryMeasurable != null) (ACCESSORY_HEIGHT * grow).roundToPx() else 0
        val total = if (accessoryMeasurable != null) acc + gap + bar else bar
        geometry.fullWidth = w
        geometry.fullHeight = bar
        val barW = lerp(w.toFloat(), small.toFloat(), p).roundToInt()
        val barH = lerp(bar.toFloat(), small.toFloat(), p).roundToInt()
        val barPlaceable = measurables.first { it.layoutId == BAR_ID }.measure(Constraints.fixed(barW, barH))
        val accW = lerp(w.toFloat(), (w - small - gap).toFloat(), p).roundToInt().coerceAtLeast(0)
        val accPlaceable = accessoryMeasurable?.measure(Constraints.fixed(accW, lerp(acc.toFloat(), small.toFloat(), p).roundToInt()))
        layout(w, total) {
            barPlaceable.placeRelative(0, total - barH)
            accPlaceable?.placeRelative(
                lerp(0f, (small + gap).toFloat(), p).roundToInt(),
                lerp(0f, (total - small).toFloat(), p).roundToInt(),
            )
        }
    }
}

/** 1.0.0-alpha05까지의 시그니처. 컴파일된 호출자를 위해 남긴다. */
@Deprecated("바이너리 호환용", level = DeprecationLevel.HIDDEN)
@Composable
public fun KFloatingTabBar(
    tabs: List<KTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    state: KFloatingTabBarState = rememberKFloatingTabBarState(),
    surface: SurfaceStyle = KineticaTheme.surface,
    accessory: (@Composable () -> Unit)? = null,
) {
    KFloatingTabBar(tabs, selectedIndex, onSelect, modifier, state, surface, accessory, lens = false)
}

/**
 * 펼친 탭 줄을 측정할 크기(px). 바깥 레이아웃이 매번 정하고, 탭 줄은 탭 바가 줄어드는 동안에도 이 크기로 측정해 글자가 다시 줄 바꿈되지 않게 한다.
 * [rowWidth]는 안쪽 여백을 뺀 탭 줄 폭으로, 인디케이터가 칸을 나누는 기준이다.
 */
private class FloatingGeometry {
    var fullWidth = 0
    var fullHeight = 0
    var rowWidth by mutableIntStateOf(0)
}

/** 탭 목록, 선택된 위치, 고를 때 부를 함수. */
private class TabRow(val tabs: List<KTab>, val selectedIndex: Int, val onSelect: (Int) -> Unit)

/** 선택 인디케이터와 그것을 끌어 옮기는 렌즈. */
private class TabLens(val indicator: LiquidIndicator, val parts: IndicatorLensParts)

/** 선택 인디케이터를 만들고, [on]이면 그것을 끌어 옮기는 렌즈를 붙인다. */
@Composable
private fun rememberTabLens(on: Boolean, count: Int, geometry: FloatingGeometry, onSelect: (Int) -> Unit): TabLens {
    val indicator = remember { LiquidIndicator() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val parts = rememberIndicatorLens(on, indicator, TAB_INSET, { equalCells(count, geometry.rowWidth.toFloat(), rtl) }, onSelect)
    return TabLens(indicator, parts)
}

/** [count]개 칸을 [width]에 같은 폭으로 나눈 칸 끝 배열(물리 좌표 px). RTL이면 0번 칸이 오른쪽 끝이다. */
private fun equalCells(count: Int, width: Float, rtl: Boolean): FloatArray {
    val cell = width / count
    return FloatArray(count * 2) {
        val index = it / 2
        val left = cell * (if (rtl) count - 1 - index else index)
        if (it % 2 == 0) left else left + cell
    }
}

@Composable
private fun ExpandedTabs(row: TabRow, state: KFloatingTabBarState, surface: SurfaceStyle, geometry: FloatingGeometry, lens: TabLens) {
    val tabs = row.tabs
    val selectedIndex = row.selectedIndex
    val indicator = lens.indicator
    val width = geometry.rowWidth
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val motion = KineticaTheme.design.motion
    // 고른 탭이 범위 밖이면(-1이나 줄어든 목록) 인디케이터를 막대 밖으로 옮기지 않고 아래에서 숨긴다.
    val shown = selectedIndex in tabs.indices
    LaunchedEffect(selectedIndex, width, tabs.size, rtl, lens.parts.drops) {
        if (shown) indicator.moveTo(selectedIndex, tabs.size, width.toFloat(), rtl, motion)
    }
    val look = tabBarLook(surface, TAB_INSET)
    Row(
        Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(
                    Constraints.fixed(geometry.fullWidth.coerceAtLeast(0), geometry.fullHeight.coerceAtLeast(0)),
                )
                layout(constraints.maxWidth, constraints.maxHeight) {
                    placeable.placeRelative(0, (constraints.maxHeight - placeable.height) / 2)
                }
            }
            .graphicsLayer { alpha = (1f - state.progress.value * 2f).coerceIn(0f, 1f) }
            .padding(TAB_INSET)
            .onSizeChanged { geometry.rowWidth = it.width }
            .then(lens.parts.inner)
            .drawBehind {
                val left = indicator.left.value
                val right = indicator.right.value
                if (right > left && shown) drawBarIndicator(look, left, right, 1f - lens.parts.clear())
            }
            .then(if (state.isCollapsed) Modifier.clearAndSetSemantics { } else Modifier.selectableGroup()),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        tabs.forEachIndexed { index, tab ->
            FloatingTabItem(tab, index == selectedIndex, look, enabled = !state.isCollapsed, Modifier.weight(1f)) { row.onSelect(index) }
        }
    }
}

@Composable
private fun FloatingTabItem(tab: KTab, selected: Boolean, look: TabBarLook, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) FLOATING_PRESSED_SCALE else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "floating-tab",
    )
    val color = look.tabColor(selected, FLOATING_UNSELECTED_ALPHA)
    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .selectable(
                selected,
                interactionSource = interaction,
                indication = SelectionIndication(look.cell),
                enabled = enabled,
                role = Role.Tab,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) { TabContent(tab, color, selected, compactHeight()) }
}

/** 접힌 캡슐. 선택한 탭의 아이콘(없으면 이름 첫 글자)을 보여 주고, 누르면 펼친다. TalkBack에는 탭마다 이동 동작을 준다. */
@Composable
private fun CollapsedCapsule(
    tabs: List<KTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    state: KFloatingTabBarState,
    surface: SurfaceStyle,
) {
    val tab = tabs.getOrNull(selectedIndex) ?: tabs.first()
    val collapsedLabel = stringResource(R.string.kinetica_ui_tabbar_collapsed)
    val expandLabel = stringResource(R.string.kinetica_ui_tabbar_expand)
    val actions = tabs.mapIndexed { index, item ->
        CustomAccessibilityAction(stringResource(R.string.kinetica_ui_tabbar_go_to, item.label)) {
            onSelect(index)
            true
        }
    }
    val collapsed = state.isCollapsed
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                val shown = (state.progress.value * 2f - 1f).coerceIn(0f, 1f)
                alpha = shown
                scaleX = lerp(CAPSULE_START_SCALE, 1f, shown)
                scaleY = scaleX
            }
            .then(
                if (collapsed) {
                    Modifier
                        .kClickable(CircleShape, onClickLabel = expandLabel) { state.expand() }
                        .clearAndSetSemantics {
                            role = Role.Button
                            contentDescription = tab.label
                            stateDescription = collapsedLabel
                            onClick(expandLabel) {
                                state.expand()
                                true
                            }
                            customActions = actions.kFitted()
                        }
                } else {
                    Modifier.clearAndSetSemantics { }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        val icon = tab.iconPainter()
        if (icon != null) {
            Image(
                icon,
                contentDescription = null,
                Modifier.size(24.dp),
                colorFilter = ColorFilter.tint(surface.contentColor),
            )
        } else {
            ThemedText(
                tab.label.take(1),
                style = TextStyle(color = surface.contentColor, fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
            )
        }
    }
}

private const val BAR_ID = "bar"
private const val ACCESSORY_ID = "accessory"
private val BAR_HEIGHT = 64.dp
private val COLLAPSED_SIZE = 56.dp
private val ACCESSORY_HEIGHT = 56.dp
private val ITEM_GAP = 8.dp
private val TAB_INSET = 6.dp
private val FLOATING_MAX_WIDTH = 560.dp
private val COLLAPSE_DISTANCE = 32.dp
private const val MAX_GROW = 1.35f
private const val COLLAPSE_DAMPING = 0.82f
private const val CAPSULE_START_SCALE = 0.6f
private const val FLOATING_UNSELECTED_ALPHA = 0.55f
private const val FLOATING_PRESSED_SCALE = 0.9f

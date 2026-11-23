package com.naury.kinetica.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * [KTabBar], [KFloatingTabBar], [KTopTabs]의 탭 항목. [icon]과 [painter]가 모두 없으면 텍스트만 표시한다.
 *
 * @property painter `painterResource`로 읽은 drawable 같은 아이콘. [icon]보다 우선하며 탭 글자 색으로 칠한다.
 * @property badge 탭에 붙일 배지 숫자. null이거나 0 이하면 배지가 없다. 아이콘이 있으면 아이콘 모서리에, 없으면 이름 옆에 붙는다.
 * @property dot true면 숫자 없이 작은 점 배지를 붙인다. [badge]보다 우선한다.
 */
@Immutable
public data class KTab(
    val label: String,
    val icon: ImageVector? = null,
    val badge: Int? = null,
    val dot: Boolean = false,
    val painter: Painter? = null,
)

/** 탭 아이콘. [KTab.painter]가 있으면 그것을, 없으면 [KTab.icon]을 그린다. */
@Composable
internal fun KTab.iconPainter(): Painter? = painter ?: icon?.let { rememberVectorPainter(it) }

/**
 * 화면 아래에 떠 있는 탭 바. 선택한 탭의 인디케이터가 이동할 때 앞쪽 가장자리가 먼저 가고 뒤쪽이 따라와,
 * 액체처럼 늘어났다 줄어든다. 탭을 누르면 살짝 작아졌다가 돌아온다. [KineticaScaffold]의 `bottomBar`에 넣어 쓴다.
 * 폭은 최대 560dp이고, 더 넓은 화면에서는 가운데에 놓인다.
 *
 * @param tabs 탭 목록. 비어 있으면 [IllegalArgumentException]을 던진다.
 * @param selectedIndex 선택된 탭의 위치(0부터)
 */
@Composable
public fun KTabBar(
    tabs: List<KTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    surface: SurfaceStyle = KineticaTheme.surface,
) {
    require(tabs.isNotEmpty()) { "tabs가 비어 있으면 안 됩니다." }
    var width by remember { mutableIntStateOf(0) }
    val indicator = remember { LiquidIndicator() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val design = KineticaTheme.design
    // 고른 탭이 범위 밖이면(-1이나 줄어든 목록) 인디케이터를 막대 밖으로 옮기지 않고 아래에서 숨긴다.
    val shown = selectedIndex in tabs.indices
    LaunchedEffect(selectedIndex, width, tabs.size, rtl) {
        if (shown) indicator.moveTo(selectedIndex, tabs.size, width.toFloat(), rtl, design.motion)
    }
    val compact = compactHeight()
    val look = tabBarLook(surface, TAB_INSET)
    Box(
        modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = if (compact) COMPACT_BAR_MARGIN else 12.dp)
            // 태블릿처럼 넓은 화면에서 탭 사이가 너무 벌어지지 않게 폭을 제한한다.
            .widthIn(max = TAB_BAR_MAX_WIDTH)
            .fillMaxWidth()
            .height(design.density.height(if (compact) COMPACT_BAR_HEIGHT else TAB_BAR_HEIGHT))
            .kSurface(surface, look.bar)
            .padding(TAB_INSET),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged { width = it.width }
                .drawBehind {
                    val left = indicator.left.value
                    val right = indicator.right.value
                    if (right > left && shown) drawBarIndicator(look, left, right)
                },
        )
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly) {
            tabs.forEachIndexed { index, tab ->
                TabItem(tab, index == selectedIndex, look, Modifier.weight(1f)) { onSelect(index) }
            }
        }
    }
}

/**
 * 탭 바 모양과 색. [bar]는 바 모양, [cell]은 인디케이터와 눌림 표시 모양, [idle]과 [active]는 고르지 않은 탭과 고른 탭 글자 색이다.
 */
internal class TabBarLook(val bar: Shape, val cell: Shape, val style: KTabIndicator, val idle: Color, val active: Color, val accent: Color)

/** 디자인 언어에 맞춘 탭 바 모양과 색. [inset]은 바 안쪽 여백이다. */
@Composable
internal fun tabBarLook(surface: SurfaceStyle, inset: Dp): TabBarLook {
    val design = KineticaTheme.design
    val shapes = design.shapes
    val accent = KineticaTheme.colors.accent
    val active = when (design.indicator) {
        KTabIndicator.Filled, KTabIndicator.Underline -> buttonInk(KVariant.Text, KTone.Accent, ToneColors(accent, accent), surface)
        else -> surface.contentColor
    }
    return TabBarLook(
        shapes.shape(shapes.tabBar),
        shapes.inner(shapes.tabBar, inset),
        design.indicator,
        surface.contentColor,
        active,
        accent,
    )
}

/** 탭 바 인디케이터. 채운 모양은 강조색을 옅게, 밑줄 모양은 칸 아래 가운데에 짧은 선을 긋는다. [level](0..1)만큼의 진하기로 그린다. */
internal fun DrawScope.drawBarIndicator(look: TabBarLook, left: Float, right: Float, level: Float = 1f) {
    when (look.style) {
        KTabIndicator.Underline -> {
            val w = BAR_UNDERLINE_WIDTH.toPx().coerceAtMost(right - left)
            val h = BAR_UNDERLINE_HEIGHT.toPx()
            val color = look.accent.copy(alpha = look.accent.alpha * level)
            drawRoundRect(color, Offset((left + right - w) / 2, size.height - h), Size(w, h), CornerRadius(h / 2))
        }

        KTabIndicator.Filled -> drawShape(
            look.cell,
            look.accent.copy(alpha = FILLED_ALPHA * level),
            Offset(left, 0f),
            Size(right - left, size.height),
        )

        else -> drawShape(look.cell, look.idle.copy(alpha = INDICATOR_ALPHA * level), Offset(left, 0f), Size(right - left, size.height))
    }
}

/** 탭 글자 색 */
internal fun TabBarLook.tabColor(selected: Boolean, idleAlpha: Float): Color = if (selected) active else idle.copy(alpha = idleAlpha)

@Composable
private fun TabItem(tab: KTab, selected: Boolean, ink: TabBarLook, modifier: Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) PRESSED_SCALE else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tab",
    )
    val color = ink.tabColor(selected, UNSELECTED_ALPHA)
    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .selectable(selected, interaction, SelectionIndication(ink.cell), role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { TabContent(tab, color, selected, compactHeight()) }
}

/** 가로 화면처럼 세로가 낮은 창인지. 이때 탭 바는 낮아지고 아이콘과 이름을 옆으로 놓는다. */
@Composable
internal fun compactHeight(): Boolean = LocalConfiguration.current.screenHeightDp < COMPACT_HEIGHT_DP

/** 탭 하나의 아이콘과 이름. 보통은 위아래로, [compact]면 가로 화면에 맞게 옆으로 놓는다. */
@Composable
internal fun TabContent(tab: KTab, color: Color, selected: Boolean, compact: Boolean) {
    val icon = tab.iconPainter()
    val design = KineticaTheme.design
    val weight = if (selected) design.labelWeight else design.idleWeight
    if (compact && icon != null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                icon,
                contentDescription = null,
                Modifier.size(COMPACT_TAB_ICON).kBadge(tab.badge, tab.dot),
                colorFilter = ColorFilter.tint(color),
            )
            Spacer(Modifier.width(COMPACT_TAB_GAP))
            ThemedText(tab.label, style = TextStyle(color = color, fontSize = 13.sp, fontWeight = weight), maxLines = 1)
        }
        return
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        icon?.let {
            Image(
                it,
                contentDescription = null,
                Modifier.size(TAB_ICON).kBadge(tab.badge, tab.dot),
                colorFilter = ColorFilter.tint(color),
            )
            Spacer(Modifier.height(KMetrics.TabIconGap))
        }
        if (icon == null && (tab.dot || (tab.badge ?: 0) > 0)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ThemedText(tab.label, style = TextStyle(color = color, fontSize = 11.sp, fontWeight = weight), maxLines = 1)
                KBadge(tab.badge, Modifier.padding(start = 4.dp), dot = tab.dot)
            }
        } else {
            ThemedText(tab.label, style = TextStyle(color = color, fontSize = 11.sp, fontWeight = weight), maxLines = 1)
        }
    }
}

/** [KToastHost]에 토스트를 띄우는 상태. 여러 개를 요청하면 한 번에 하나씩 순서대로 보여 준다. */
@Stable
public class KToastState {
    internal var message by mutableStateOf<String?>(null)
    internal var tone by mutableStateOf(KTone.Neutral)
    private val queue = Mutex()

    /**
     * [text]를 [durationMs](ms) 동안 보여 주고, 토스트가 사라질 때까지 일시 중단한다. 앞선 토스트가 있으면 그 뒤에 보여 준다.
     *
     * @param tone 토스트의 색 역할. [KTone.Neutral]이 아니면 글자 앞에 상태 아이콘([KStatusIcon])을 단다. [KTone.Positive]는 성공,
     *   [KTone.Destructive]는 오류, [KTone.Accent]는 정보 아이콘이다. 오류는 TalkBack이 읽던 것을 끊고 바로 읽는다.
     *   종류, 위치, 쌓기, 로딩에서 결과로 바뀌는 토스트가 필요하면 [KToaster]를 쓴다.
     */
    public suspend fun show(text: String, durationMs: Long = DEFAULT_TOAST_MS, tone: KTone = KTone.Neutral) {
        queue.withLock {
            this.tone = tone
            message = text
            delay(durationMs)
            message = null
            delay(TOAST_GAP_MS)
        }
    }
}

@Composable
public fun rememberKToastState(): KToastState = remember { KToastState() }

/**
 * 화면 위쪽에서 미끄러져 내려오는 토스트. 컴포지션 어디에 두어도 되고, [KToastState.show]로 띄운다. TalkBack이 내용을 읽어 준다.
 * 상태 표시줄과 화면 컷아웃 아래에 뜬다. [KineticaScaffold] 밖에서는 내용 크기의 팝업 창에 띄우므로 뒤 화면의 터치를 막지 않는다.
 *
 * @param modifier 토스트 말풍선에 적용한다.
 */
@Composable
public fun KToastHost(state: KToastState, modifier: Modifier = Modifier, surface: SurfaceStyle = KineticaTheme.surface) {
    var last by remember { mutableStateOf("") }
    state.message?.let { last = it }
    val status = state.tone.asStatus()
    // KineticaScaffold에 상단 바가 있으면 바 제목을 가리지 않게 바 아래에 띄운다. 바 높이에 상태 표시줄이 이미 들어 있다.
    val topBar = LocalKineticaHost.current?.topBarPx ?: 0
    val insets = if (topBar > 0) {
        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).add(WindowInsets(top = topBar))
    } else {
        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    }
    KOverlay(state.message != null, OverlayKind.Top, insets) { transition ->
        val progress by transition.animateFloat(
            transitionSpec = {
                if (targetState) spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow) else tween(TOAST_OUT_MS)
            },
            label = "glass-toast",
        ) { if (it) 1f else 0f }
        Box(
            Modifier
                .padding(top = 8.dp)
                .then(modifier)
                .graphicsLayer {
                    translationY = -(size.height + TOAST_TRAVEL.toPx()) * (1f - progress)
                    // 내려오는 동안 가로로 살짝 좁았다가 원래 너비로 돌아온다.
                    scaleX = TOAST_START_SCALE + (1f - TOAST_START_SCALE) * progress
                    alpha = progress.coerceIn(0f, 1f)
                }
                .kSurface(surface, shapeFor { toast })
                .semantics(mergeDescendants = true) {
                    kPart = KParts.TOAST
                    liveRegion = if (status == KStatus.Error) LiveRegionMode.Assertive else LiveRegionMode.Polite
                }
                .padding(horizontal = 22.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (status != KStatus.Neutral) {
                    KStatusIcon(status, Modifier.padding(end = TOAST_ICON_GAP), statusLabel(status), TOAST_ICON, surface = surface)
                }
                ThemedText(last, style = TextStyle(color = surface.contentColor, fontSize = 14.sp, fontWeight = FontWeight.Medium))
            }
        }
    }
}

private val TAB_BAR_HEIGHT = 64.dp
private val TAB_BAR_MAX_WIDTH = 560.dp
private val TAB_INSET = 6.dp
private val TAB_ICON = 22.dp
private val COMPACT_TAB_ICON = 20.dp
private val COMPACT_TAB_GAP = 6.dp
internal val COMPACT_BAR_HEIGHT = 48.dp
internal val COMPACT_BAR_MARGIN = 6.dp
private const val COMPACT_HEIGHT_DP = 480
private const val INDICATOR_ALPHA = 0.12f
private const val FILLED_ALPHA = 0.18f
private val BAR_UNDERLINE_WIDTH = 20.dp
private val BAR_UNDERLINE_HEIGHT = 3.dp
private const val UNSELECTED_ALPHA = 0.55f
private const val PRESSED_SCALE = 0.9f
private const val DEFAULT_TOAST_MS = 2_200L
private const val TOAST_GAP_MS = 250L
private const val TOAST_OUT_MS = 200
private val TOAST_TRAVEL = 24.dp
private val TOAST_ICON = 18.dp
private val TOAST_ICON_GAP = 8.dp
private const val TOAST_START_SCALE = 0.9f

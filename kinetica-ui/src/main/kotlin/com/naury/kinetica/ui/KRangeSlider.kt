package com.naury.kinetica.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 손잡이 두 개로 구간을 고르는 슬라이더로, [KSlider]와 같은 모양이다. 두 손잡이는 서로를 넘지 않는다.
 * 손잡이를 잡거나 키보드 포커스를 주면 손잡이가 커지고 위에 값 말풍선이 뜬다. 말풍선은 슬라이더 영역 위로 약 24dp 넘쳐 그려지므로
 * 위쪽에 그만큼 여백을 둔다. 가로로 움직이기 시작해야 드래그로 보므로 세로 스크롤 목록 안에서도 스크롤을 막지 않는다.
 * 트랙을 탭하면 더 가까운 손잡이가 그 값으로 이동한다. 두 손잡이가 겹쳐 있으면 드래그 방향으로 손잡이를 고른다.
 *
 * TalkBack과 키보드에서는 손잡이마다 따로 포커스를 받고, 방향키나 값 설정 동작으로 그 손잡이만 움직인다.
 * [resetValue]를 주면 트랙을 두 번 탭하거나 손잡이의 '초기화' 동작으로 그 구간에 돌아간다. 배지, 위 줄 이름, 렌즈 손잡이는
 * [KSlider]와 같은 이름의 인자로 켠다.
 *
 * ```kotlin
 * var price by remember { mutableStateOf(20f..80f) }
 * KRangeSlider(price, { price = it }, valueRange = 0f..100f, steps = 19, valueLabel = { "${it.roundToInt()}만 원" })
 * ```
 *
 * @param range 고른 구간. [valueRange] 밖은 가까운 끝으로 맞춰 그린다.
 * @param onRangeChange 새 구간을 받는다. 시작은 언제나 끝보다 크지 않다.
 * @param valueRange 값 범위. 끝이 시작보다 크지 않으면 [IllegalArgumentException]을 던진다.
 * @param steps 양 끝 사이의 눈금 수. 0이면 연속 값이고, 1 이상이면 눈금 위치에만 멈춘다. 음수면 [IllegalArgumentException]을 던진다.
 * @param enabled `false`면 터치, 키보드, TalkBack으로 값을 바꿀 수 없고 채워진 구간을 흐리게 그린다.
 * @param onRangeChangeFinished 손을 떼거나 키보드, TalkBack으로 값을 바꾼 뒤 한 번 호출된다.
 * @param valueLabel 말풍선과 TalkBack이 읽는 값 문구. 기본값은 기기 언어 형식에 소수 둘째 자리까지다.
 * @param accent 채워진 구간과 말풍선의 색. 기본값은 [KineticaTheme]의 `accent`다.
 * @param thumb 손잡이 모양. 기본값은 [KineticaDesign.controls]의 [KineticaControls.sliderThumb]다. 트랙은 기본 모양을 쓴다.
 * @param minRange 두 손잡이 사이에 늘 남길 최소 간격으로, [valueRange]와 같은 값 단위다. 끌기, 탭, 키보드, TalkBack 값 설정 모두
 *   이 간격 안으로는 들어가지 못하고 그 자리에서 멈춘다. [steps]가 있으면 눈금 칸 수로 올림한다. 예를 들어 눈금 간격이 5일 때
 *   7을 주면 10으로 본다. 범위 전체보다 크면 범위 전체로 줄이므로 두 손잡이는 양 끝에 고정된다. 음수거나 NaN이면
 *   [IllegalArgumentException]을 던진다. 주어진 [range]가 이미 이 간격보다 좁으면 그대로 그리고, 손잡이를 움직일 때 간격을 맞춘다.
 *   움직인 손잡이를 간격만큼 물리고, 범위 끝에 막혀 물릴 수 없으면 반대쪽 손잡이를 민다.
 * @param startLabel TalkBack이 시작 손잡이를 부르는 이름. null이면 '최솟값'이고, [label]이 있으면 '[label], 최솟값'으로 읽는다.
 * @param endLabel TalkBack이 끝 손잡이를 부르는 이름. null이면 '최댓값'이고, [label]이 있으면 '[label], 최댓값'으로 읽는다.
 * @param label 슬라이더 이름. 손잡이 이름을 따로 주지 않으면 그 앞에 붙여 읽는다. [badgePosition]이
 *   [KSliderBadgePosition.Top]이면 트랙 위 시작 쪽에도 보여 준다.
 * @param resetValue 트랙을 두 번 탭하거나 TalkBack의 '초기화' 동작을 고르면 돌아갈 구간. [KSlider]의 `resetValue`처럼
 *   [valueRange] 밖의 끝은 가까운 끝으로 맞추고, 눈금과 [minRange]도 맞춘다. 끝이 시작보다 작으면 시작에 붙인다.
 *   null이거나 유한하지 않은 끝이 있으면 초기화가 없다.
 * @param valueBadge 늘 보이는 값 배지. 지금 구간을 받는다. 배지가 있으면 잡을 때 뜨는 말풍선은 그리지 않는다.
 *   TalkBack은 배지를 읽지 않고 손잡이의 값을 읽는다.
 * @param badgePosition [valueBadge]를 둘 자리. [KSliderBadgePosition.AboveThumb]이면 두 손잡이 가운데 위를 따라 움직인다.
 *   [KSliderBadgePosition.Top]이면 [label]도 함께 보인다.
 * @param inactiveTrackColor 채워지지 않은 트랙 색. [Color.Unspecified]면 [surface]에 맞춘 옅은 색이다.
 * @param excludeSystemGestures `true`면 슬라이더 영역을 시스템 제스처에서 빼서, 화면 가장자리에서 끌어도 뒤로 가기가 되지 않는다.
 *   Android 10(API 29) 미만에서는 아무 일도 하지 않는다.
 * @param labelTextStyle [KSliderBadgePosition.Top] 줄에 보이는 [label] 글자 스타일. [KSlider]와 같이 기본 스타일 위에 덮어쓴다.
 * @param labelSpacing [KSliderBadgePosition.Top] 줄과 트랙 줄 사이 간격. 음수면 [IllegalArgumentException]을 던진다.
 * @param lens true면 잡은 손잡이가(키보드 초점을 받은 손잡이도) 유리 렌즈로 부풀어 아래 트랙을 확대하고 굴절시킨다. 이때 손잡이는
 *   [thumb]와 상관없이 캡슐로 그리고, 잡을 때 뜨는 말풍선은 그리지 않는다. 렌즈 확대는 Android 13(API 33)부터이고, 그 아래에서는
 *   반투명 방울만 부푼다.
 * @param lensKeepsThumb [lens]일 때 쉬는 손잡이를 캡슐 대신 [thumb] 모양 그대로 둔다. 잡는 동안에는 그 손잡이가 옅어지며 렌즈가 그 자리를 맡는다.
 */
@Composable
public fun KRangeSlider(
    range: ClosedFloatingPointRange<Float>,
    onRangeChange: (ClosedFloatingPointRange<Float>) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    onRangeChangeFinished: (() -> Unit)? = null,
    valueLabel: (Float) -> String = DefaultValueLabel,
    accent: Color = KineticaTheme.colors.accent,
    surface: SurfaceStyle = KineticaTheme.surface,
    thumb: KSliderThumb = KineticaTheme.design.controls.sliderThumb,
    minRange: Float = 0f,
    startLabel: String? = null,
    endLabel: String? = null,
    label: String? = null,
    resetValue: ClosedFloatingPointRange<Float>? = null,
    valueBadge: (@Composable (range: ClosedFloatingPointRange<Float>) -> Unit)? = null,
    badgePosition: KSliderBadgePosition = KSliderBadgePosition.AboveThumb,
    inactiveTrackColor: Color = Color.Unspecified,
    excludeSystemGestures: Boolean = false,
    labelTextStyle: TextStyle? = null,
    labelSpacing: Dp = 4.dp,
    lens: Boolean = false,
    lensKeepsThumb: Boolean = false,
) {
    require(steps >= 0) { "steps는 0 이상이어야 합니다." }
    require(valueRange.endInclusive > valueRange.start) { "valueRange의 끝이 시작보다 커야 합니다." }
    require(minRange >= 0f) { "minRange는 0 이상이어야 합니다." }
    require(labelSpacing.value >= 0f) { "labelSpacing은 0 이상이어야 합니다." }
    val model = RangeModel(valueRange, steps, minRange)
    val start = range.start.coerceIn(valueRange)
    val end = range.endInclusive.coerceIn(valueRange).coerceAtLeast(start)
    val latestRange by rememberUpdatedState(start..end)
    val latestChange by rememberUpdatedState(onRangeChange)
    val latestFinished by rememberUpdatedState(onRangeChangeFinished)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()
    val thumbs = remember { RangeThumbs() }
    val move: (Boolean, Float) -> Unit = { isStart, value ->
        val current = latestRange
        val next = model.moved(current, isStart, value)
        thumbs.startOnTop = isStart
        if (next != current) latestChange(next)
    }
    val finish: () -> Unit = { latestFinished?.invoke() }
    val reset = resetValue?.let(model::resetRange)?.let { target -> resetAction(target, { latestRange }, { latestChange(it) }, finish) }
    val fill = if (enabled) accent else surface.contentColor.copy(alpha = DISABLED_ALPHA)
    val startFraction = model.fraction(start)
    val endFraction = model.fraction(end)
    val paint = sliderPaint(fill, surface, inactiveTrackColor)
    val look = ThumbLook(thumb, paint, lens, lensKeepsThumb, bubble = valueBadge == null && !lens)
    val resetLabel = stringResource(R.string.kinetica_ui_slider_reset)
    val thumbSpec = ThumbShared(model, enabled, rtl, valueLabel, look, reset?.let { ThumbReset(resetLabel, it) })
    // 제스처 입력은 다시 시작하지 않고, 누를 때마다 지금의 범위, 눈금, 방향을 읽는다.
    val gesture = rememberUpdatedState(RangeGesture(rtl, { latestRange }, model, move, finish, reset))
    val startName = thumbName(label, startLabel, R.string.kinetica_ui_range_slider_start)
    val endName = thumbName(label, endLabel, R.string.kinetica_ui_range_slider_end)
    val core = Modifier
        .height(SLIDER_HEIGHT)
        .rangeInput(enabled, excludeSystemGestures, gesture, thumbs, scope)
        .then(if (lens) Modifier.rangeLens(rtl, thumbs, startFraction, endFraction) else Modifier)
        .drawBehind {
            val grab = maxOf(thumbs.start.value, thumbs.end.value)
            drawRangeTrack(RangeLook(startFraction, endFraction, grab, rtl), fill, paint.track)
        }
    val badge: (@Composable () -> Unit)? = valueBadge?.let { { it(start..end) } }
    val header = if (badgePosition == KSliderBadgePosition.Top) label else null
    SliderFrame(
        modifier,
        core,
        SliderDecor(badge, badgePosition, header, surface, labelTextStyle, labelSpacing),
        track = { trackModifier ->
            Layout(
                content = {
                    RangeThumb(startName, start, thumbs.start, thumbSpec, scope, { move(true, it) }, finish)
                    RangeThumb(endName, end, thumbs.end, thumbSpec, scope, { move(false, it) }, finish)
                },
                modifier = trackModifier,
                measurePolicy = thumbPlacement(startFraction, endFraction, rtl, thumbs),
            )
        },
    ) { (startFraction + endFraction) / 2 }
}

/** 1.0.0-alpha06까지의 시그니처. 컴파일된 호출자를 위해 남긴다. */
@Deprecated("바이너리 호환용", level = DeprecationLevel.HIDDEN)
@Composable
public fun KRangeSlider(
    range: ClosedFloatingPointRange<Float>,
    onRangeChange: (ClosedFloatingPointRange<Float>) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    onRangeChangeFinished: (() -> Unit)? = null,
    valueLabel: (Float) -> String = DefaultValueLabel,
    accent: Color = KineticaTheme.colors.accent,
    surface: SurfaceStyle = KineticaTheme.surface,
    thumb: KSliderThumb = KineticaTheme.design.controls.sliderThumb,
) {
    KRangeSlider(range, onRangeChange, modifier, valueRange, steps, enabled, onRangeChangeFinished, valueLabel, accent, surface, thumb, 0f)
}

/** [target] 구간으로 돌아가고 끝을 알리는 초기화 동작. 늘 `true`를 돌려준다. */
private fun resetAction(
    target: ClosedFloatingPointRange<Float>,
    current: () -> ClosedFloatingPointRange<Float>,
    change: (ClosedFloatingPointRange<Float>) -> Unit,
    finish: () -> Unit,
): () -> Boolean = {
    if (target != current()) change(target)
    finish()
    true
}

/** 시스템 제스처 빼기와 터치 입력. 비활성이면 터치를 받지 않는다. */
private fun Modifier.rangeInput(
    enabled: Boolean,
    excludeSystemGestures: Boolean,
    gesture: State<RangeGesture>,
    thumbs: RangeThumbs,
    scope: CoroutineScope,
): Modifier = this
    .then(if (excludeSystemGestures) Modifier.systemGestureExclusion() else Modifier)
    .then(if (enabled) Modifier.rangeGesture(gesture, thumbs, scope) else Modifier)

/** 손잡이 이름. 따로 준 이름이 있으면 그대로, 없으면 기본 이름 앞에 슬라이더 이름을 붙인다. */
@Composable
private fun thumbName(label: String?, custom: String?, fallback: Int): String {
    if (custom != null) return custom
    val base = stringResource(fallback)
    return if (label != null) stringResource(R.string.kinetica_ui_range_slider_thumb, label, base) else base
}

/** 잡은 손잡이 자리에 렌즈를 띄운다. 두 손잡이 가운데 더 많이 잡힌 쪽을 따른다. 잡은 정도는 그리기 단계에서만 읽는다. */
@Composable
private fun Modifier.rangeLens(rtl: Boolean, thumbs: RangeThumbs, startFraction: Float, endFraction: Float): Modifier {
    val inset = with(LocalDensity.current) { THUMB_WIDTH.toPx() / 2 }
    return lens(
        progress = { maxOf(thumbs.start.value, thumbs.end.value) },
        center = { size ->
            val fraction = if (thumbs.start.value >= thumbs.end.value) startFraction else endFraction
            val along = inset + (size.width - inset * 2) * fraction
            Offset(if (rtl) size.width - along else along, size.height / 2)
        },
        lensSize = { Size(KLensDefaults.Size.width.toPx(), KLensDefaults.Size.height.toPx()) },
        optics = SliderOptics,
    )
}

/** 두 손잡이를 값 위치에 놓는다. 마지막으로 움직인 손잡이를 위에 놓아 겹쳤을 때 그 손잡이를 다시 잡을 수 있게 한다. */
private fun thumbPlacement(startFraction: Float, endFraction: Float, rtl: Boolean, thumbs: RangeThumbs) =
    MeasurePolicy { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val thumbWidth = THUMB_TOUCH.roundToPx()
        val inset = THUMB_WIDTH.toPx() / 2
        val usable = width - inset * 2
        val placeables = measurables.map { it.measure(Constraints.fixed(thumbWidth, height)) }
        layout(width, height) {
            listOf(startFraction, endFraction).forEachIndexed { index, fraction ->
                val center = inset + usable * fraction
                val x = if (rtl) width - center else center
                val onTop = (index == 0) == thumbs.startOnTop
                placeables[index].place((x - thumbWidth / 2f).roundToInt(), 0, zIndex = if (onTop) 1f else 0f)
            }
        }
    }

/** 값과 비율(0..1) 사이의 변환, 눈금 맞춤, 두 손잡이 사이 최소 간격. */
internal class RangeModel(val valueRange: ClosedFloatingPointRange<Float>, val steps: Int, minRange: Float = 0f) {
    private val span = valueRange.endInclusive - valueRange.start
    private val stepValue = if (steps > 0) span / (steps + 1) else 0f

    // 부동소수 계산으로 눈금 값이 조금 어긋나도 같은 눈금으로 본다.
    private val tolerance = span * TOLERANCE

    /** 값 단위의 최소 간격. 눈금이 있으면 칸 수로 올리고, 범위 전체를 넘지 않는다. */
    val gap: Float = when {
        minRange <= 0f -> 0f
        steps == 0 -> minRange.coerceAtMost(span)
        else -> (ceil(minRange / stepValue - TOLERANCE) * stepValue).coerceAtMost(span)
    }

    /**
     * [current]에서 한 손잡이를 [value]로 옮긴 구간. 손잡이는 서로를 넘지 않고 [gap]보다 가까워지지 않는다.
     * [current]가 이미 [gap]보다 좁고 움직인 손잡이가 범위 끝에 막히면 반대쪽 손잡이를 밀어 간격을 맞춘다.
     */
    fun moved(current: ClosedFloatingPointRange<Float>, isStart: Boolean, value: Float): ClosedFloatingPointRange<Float> {
        val snapped = snap(value)
        if (gap == 0f) {
            return if (isStart) {
                snapped.coerceAtMost(current.endInclusive)..current.endInclusive
            } else {
                current.start..snapped.coerceAtLeast(current.start)
            }
        }
        val low = valueRange.start
        val high = valueRange.endInclusive
        return if (isStart) {
            val limit = (current.endInclusive - gap).coerceAtLeast(low)
            val start = if (snapped > limit + tolerance) floorStep(limit) else snapped
            val end = if (current.endInclusive - start < gap - tolerance) ceilStep(start + gap).coerceAtMost(high) else current.endInclusive
            start..end
        } else {
            val limit = (current.start + gap).coerceAtMost(high)
            val end = if (snapped < limit - tolerance) ceilStep(limit) else snapped
            val start = if (end - current.start < gap - tolerance) floorStep(end - gap).coerceAtLeast(low) else current.start
            start..end
        }
    }

    /** 초기화로 돌아갈 구간. 범위, 눈금, 최소 간격에 맞추고, 유한하지 않은 끝이 있으면 `null`이다. */
    fun resetRange(target: ClosedFloatingPointRange<Float>): ClosedFloatingPointRange<Float>? {
        if (!target.start.isFinite() || !target.endInclusive.isFinite()) return null
        var start = snap(target.start)
        var end = snap(target.endInclusive).coerceAtLeast(start)
        if (end - start < gap - tolerance) {
            end = ceilStep(start + gap).coerceAtMost(valueRange.endInclusive)
            start = floorStep(end - gap).coerceAtLeast(valueRange.start)
        }
        return start..end
    }

    private fun floorStep(value: Float): Float {
        if (steps == 0) return value
        val near = snap(value)
        return if (near <= value + tolerance) near else snap(value - stepValue)
    }

    private fun ceilStep(value: Float): Float {
        if (steps == 0) return value
        val near = snap(value)
        return if (near >= value - tolerance) near else snap(value + stepValue)
    }

    // 키보드 방향키 한 번에 움직이는 비율. 눈금이 있으면 한 칸, 없으면 범위의 5%.
    val keyFraction: Float = if (steps > 0) 1f / (steps + 1) else KEY_FRACTION

    fun fraction(value: Float): Float = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    fun valueAt(fraction: Float): Float = snap(valueRange.start + fraction.coerceIn(0f, 1f) * span)

    fun snap(value: Float): Float {
        // 눈금이 없으면 비율로 돌려 계산하지 않아야 준 값이 부동소수 오차 없이 그대로 남는다.
        if (steps == 0) return value.coerceIn(valueRange)
        val snapped = (fraction(value) * (steps + 1)).roundToInt().toFloat() / (steps + 1)
        return valueRange.start + snapped * span
    }
}

/** 두 손잡이의 잡은 정도(0..1)와 겹쳤을 때 위에 놓을 손잡이. */
@Stable
private class RangeThumbs {
    val start = Animatable(0f)
    val end = Animatable(0f)
    var startOnTop by mutableStateOf(false)
}

/** 손잡이를 그리는 법. [bubble]이 false면 잡을 때 값 말풍선을 그리지 않는다. */
private class ThumbLook(val style: KSliderThumb, val paint: ThumbPaint, val lens: Boolean, val keepThumb: Boolean, val bubble: Boolean)

/** 두 손잡이가 함께 쓰는 값. [reset]은 초기화할 구간이 있을 때만 있다. */
private class ThumbShared(
    val model: RangeModel,
    val enabled: Boolean,
    val rtl: Boolean,
    val valueLabel: (Float) -> String,
    val look: ThumbLook,
    val reset: ThumbReset?,
)

/** TalkBack '초기화' 동작의 이름과 할 일. */
private class ThumbReset(val label: String, val action: () -> Boolean)

private fun Modifier.rangeThumbSemantics(
    name: String,
    value: Float,
    label: String,
    shared: ThumbShared,
    onSet: (Float) -> Unit,
): Modifier = semantics {
    val model = shared.model
    contentDescription = name
    stateDescription = label
    progressBarRangeInfo = ProgressBarRangeInfo(value, model.valueRange, model.steps)
    if (!shared.enabled) disabled()
    setProgress { target ->
        if (!shared.enabled) return@setProgress false
        onSet(target.coerceIn(model.valueRange))
        true
    }
    val reset = shared.reset
    if (shared.enabled && reset != null) customActions = listOf(CustomAccessibilityAction(reset.label, reset.action))
}

/** 손잡이 하나를 그린다. 렌즈는 부모가 그리므로, 렌즈일 때는 잡는 만큼 손잡이를 옅게 해 렌즈가 그 자리를 맡게 한다. */
private fun DrawScope.drawRangeThumb(look: ThumbLook, grab: Float) {
    val center = Offset(size.width / 2, size.height / 2)
    val rest = 1f - grab.coerceIn(0f, 1f)
    if (look.lens && look.keepThumb) {
        drawSliderThumb(look.style, center, 0f, look.paint, rest)
    } else if (look.lens) {
        val knob = if (look.paint.dark) Color(LENS_DARK_KNOB) else Color.White
        drawLensKnob(center, Size(KLensDefaults.ThumbSize.width.toPx(), KLensDefaults.ThumbSize.height.toPx()), rest, knob)
    } else {
        drawSliderThumb(look.style, center, grab, look.paint)
    }
}

@Composable
private fun RangeThumb(
    name: String,
    value: Float,
    grab: Animatable<Float, AnimationVector1D>,
    shared: ThumbShared,
    scope: CoroutineScope,
    onValue: (Float) -> Unit,
    onFinished: () -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val label = shared.valueLabel(value)
    val model = shared.model
    Box(
        Modifier
            .rangeThumbSemantics(name, value, label, shared) {
                onValue(it)
                onFinished()
            }
            .onFocusChanged { focus -> scope.launch { grab.animateTo(if (focus.isFocused) 1f else 0f, GrabSpring) } }
            .focusable(shared.enabled)
            .onKeyEvent { event ->
                val delta = if (shared.enabled && event.type == KeyEventType.KeyDown) rangeKeyStep(event.key, shared.rtl) else null
                if (delta != null) {
                    onValue(model.valueAt(model.fraction(value) + delta * model.keyFraction))
                    onFinished()
                }
                delta != null
            }
            .drawWithCache {
                val text = if (shared.look.bubble) {
                    measurer.measure(
                        label,
                        TextStyle(color = Color.White, fontSize = BUBBLE_TEXT, fontWeight = FontWeight.SemiBold).withContentDirection(),
                    )
                } else {
                    null
                }
                onDrawBehind {
                    val amount = grab.value
                    drawRangeThumb(shared.look, amount)
                    if (amount > 0f && text != null) drawBubble(amount, shared.look.paint.accent, text)
                }
            },
    )
}

/** 손잡이 위에 값 말풍선을 그린다. 잡은 정도만큼 손잡이 쪽에서 커지며 나타난다. */
private fun DrawScope.drawBubble(grab: Float, color: Color, text: TextLayoutResult) {
    val width = text.size.width + BUBBLE_PAD_X.toPx() * 2
    val height = text.size.height + BUBBLE_PAD_Y.toPx() * 2
    val thumbTop = (size.height - THUMB_HEIGHT.toPx() * (1f + THUMB_GROW * grab)) / 2
    val anchor = Offset(size.width / 2, thumbTop - BUBBLE_GAP.toPx())
    val topLeft = Offset(anchor.x - width / 2, anchor.y - height)
    scale(grab, anchor) {
        drawRoundRect(color, topLeft, Size(width, height), CornerRadius(height / 2), alpha = grab)
        drawText(text, topLeft = topLeft + Offset(BUBBLE_PAD_X.toPx(), BUBBLE_PAD_Y.toPx()), alpha = grab)
    }
}

/**
 * 트랙 탭과 드래그. 가로로 터치 슬롭을 넘어야 드래그로 보고, 세로로 먼저 움직이면 부모 스크롤에 넘긴다.
 * [current]는 지금 구간을, [move]는 (시작 손잡이인지, 새 값)을 받는다.
 */
private class RangeGesture(
    val rtl: Boolean,
    val current: () -> ClosedFloatingPointRange<Float>,
    val model: RangeModel,
    val move: (Boolean, Float) -> Unit,
    val finish: () -> Unit,
    val reset: (() -> Boolean)?,
) {
    /** [fraction] 위치에서 잡을 손잡이가 시작 손잡이인지. 두 손잡이가 겹치면 [forward](값이 커지는 쪽) 드래그는 끝 손잡이를 잡는다. */
    fun pickStart(fraction: Float, forward: Boolean?): Boolean {
        val range = current()
        val toStart = abs(fraction - model.fraction(range.start))
        val toEnd = abs(fraction - model.fraction(range.endInclusive))
        return if (abs(toStart - toEnd) <
            TIE
        ) {
            forward == false || (forward == null && fraction < model.fraction(range.start))
        } else {
            toStart < toEnd
        }
    }
}

private fun Modifier.rangeGesture(latest: State<RangeGesture>, thumbs: RangeThumbs, scope: CoroutineScope): Modifier =
    pointerInput(latest) {
        // 앞 탭을 뗀 시각과 자리. 다음 탭이 시간과 거리 안에 들어오면 두 번 탭이다.
        var lastTapUp = Long.MIN_VALUE
        var lastTapAt = Offset.Zero
        awaitEachGesture {
            val down = awaitFirstDown()
            val gesture = latest.value
            val width = size.width.toFloat()
            val inset = THUMB_WIDTH.toPx() / 2
            val usable = (width - inset * 2).coerceAtLeast(1f)
            fun fractionAt(x: Float): Float = (((if (gesture.rtl) width - x else x) - inset) / usable).coerceIn(0f, 1f)
            var overSlop = 0f
            val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                change.consume()
                overSlop = over
            }
            if (drag == null) {
                // 움직이지 않고 뗐으면 탭이다. 세로 스크롤이 가져갔으면(소비됨) 아무것도 하지 않는다.
                val up = currentEvent.changes.firstOrNull { it.id == down.id }
                if (up != null && !up.pressed && !up.isConsumed) {
                    val second = lastTapUp != Long.MIN_VALUE &&
                        down.uptimeMillis - lastTapUp <= viewConfiguration.doubleTapTimeoutMillis &&
                        (up.position - lastTapAt).getDistance() <= DOUBLE_TAP_SLOP.toPx()
                    if (second && gesture.reset?.invoke() == true) {
                        lastTapUp = Long.MIN_VALUE
                    } else {
                        val fraction = fractionAt(up.position.x)
                        gesture.move(gesture.pickStart(fraction, null), gesture.model.valueAt(fraction))
                        gesture.finish()
                        lastTapUp = up.uptimeMillis
                        lastTapAt = up.position
                    }
                }
                return@awaitEachGesture
            }
            lastTapUp = Long.MIN_VALUE
            val isStart = gesture.pickStart(fractionAt(down.position.x), (overSlop > 0f) != gesture.rtl)
            val grab = if (isStart) thumbs.start else thumbs.end
            scope.launch { grab.animateTo(1f, GrabSpring) }
            // 끄는 중에 비활성이 되거나 화면에서 빠지면 이 블록이 취소된다. 그때도 말풍선과 굵은 트랙을 풀고 끝을 알린다.
            try {
                gesture.move(isStart, gesture.model.valueAt(fractionAt(drag.position.x)))
                horizontalDrag(drag.id) { change ->
                    gesture.move(isStart, gesture.model.valueAt(fractionAt(change.position.x)))
                    change.consume()
                }
            } finally {
                scope.launch { grab.animateTo(0f, GrabSpring) }
                gesture.finish()
            }
        }
    }

/** 방향키를 값 변화 방향(+1 증가, -1 감소)으로 바꾼다. RTL에서는 좌우가 뒤집힌다. 슬라이더 키가 아니면 `null`. */
private fun rangeKeyStep(key: Key, rtl: Boolean): Int? = when (key) {
    Key.DirectionRight -> if (rtl) -1 else 1
    Key.DirectionLeft -> if (rtl) 1 else -1
    Key.DirectionUp -> 1
    Key.DirectionDown -> -1
    else -> null
}

/** 그리기에 쓰는 트랙 상태. 두 손잡이의 비율, 잡은 정도(0..1), RTL 여부를 담는다. */
private class RangeLook(val from: Float, val to: Float, val grab: Float, val rtl: Boolean)

private fun DrawScope.drawRangeTrack(look: RangeLook, active: Color, track: Color) {
    val inset = THUMB_WIDTH.toPx() / 2
    val trackHeight = TRACK_HEIGHT.toPx() * (1f + TRACK_GROW * look.grab)
    val top = (size.height - trackHeight) / 2
    val radius = CornerRadius(trackHeight / 2)
    drawRoundRect(track, Offset(0f, top), Size(size.width, trackHeight), radius)
    val usable = size.width - inset * 2
    val a = inset + usable * look.from
    val b = inset + usable * look.to
    val left = if (look.rtl) size.width - b else a
    // 두 손잡이가 겹쳐도 채워진 구간이 손잡이 밑에 보이도록 트랙 높이만큼은 남긴다.
    val width = (b - a).coerceAtLeast(trackHeight)
    drawRoundRect(active, Offset(left - (width - (b - a)) / 2, top), Size(width, trackHeight), radius)
}

private val DefaultValueLabel: (Float) -> String = { value ->
    NumberFormat.getNumberInstance().apply { maximumFractionDigits = 2 }.format(value)
}
private val GrabSpring = spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy)

private val SLIDER_HEIGHT = 44.dp
private val TRACK_HEIGHT = 6.dp
private const val TRACK_GROW = 1f
private val THUMB_WIDTH = 36.dp
private val THUMB_HEIGHT = 24.dp
private val THUMB_TOUCH = 48.dp
private const val THUMB_GROW = 0.25f
private val BUBBLE_TEXT = 13.sp
private val BUBBLE_PAD_X = 10.dp
private val BUBBLE_PAD_Y = 4.dp
private val BUBBLE_GAP = 6.dp
private const val KEY_FRACTION = 0.05f
private const val TIE = 0.001f
private const val TOLERANCE = 1e-5f
private const val DISABLED_ALPHA = 0.3f
private val DOUBLE_TAP_SLOP = 48.dp

package com.naury.kinetica.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.MutatorMutex
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.LayoutCoordinates
import kotlin.coroutines.coroutineContext
import kotlin.math.pow
import kotlinx.coroutines.Job

/**
 * [KZoomCanvas]의 확대와 이동 상태. 좌표는 두 가지다.
 *
 * - 내용 좌표: 확대하기 전 내용 레이아웃의 왼쪽 위를 원점으로 한 px. 편집할 항목의 자리는 이 좌표로 둔다.
 * - 화면 좌표: [KZoomCanvas] 자신의 왼쪽 위를 원점으로 한 px. 손가락 위치와 고정 덮개 층이 이 좌표다.
 *
 * [scale]은 내용을 화면에 꼭 맞춘 크기를 1로 본 배율이고, 실제 화면 px 대 내용 px 비율은 [canvasScale]이다.
 * 화면 크기가 바뀌어도(접기와 펴기, 회전) [scale]과 화면 가운데에 보이던 내용 지점을 지키므로 보던 곳이 그대로 남는다.
 *
 * @param minScale 가장 작은 배율. 0보다 커야 하며 아니면 [IllegalArgumentException]을 던진다. 1보다 작으면 맞춘 크기보다 작게 줄일 수 있다.
 * @param maxScale 가장 큰 배율. [minScale]보다 작으면 [IllegalArgumentException]을 던진다.
 * @param initialScale 처음 배율. 범위 밖이면 범위 안으로 맞춘다.
 */
@Stable
public class KZoomCanvasState(public val minScale: Float = 1f, public val maxScale: Float = DEFAULT_MAX_ZOOM, initialScale: Float = 1f) {
    init {
        require(minScale > 0f && minScale.isFinite()) { "minScale은 0보다 큰 유한한 값이어야 합니다: $minScale" }
        require(maxScale >= minScale && maxScale.isFinite()) { "maxScale은 minScale 이상이어야 합니다: $maxScale < $minScale" }
    }

    /** 맞춘 크기를 1로 본 배율. [minScale]..[maxScale] 안이다. */
    public var scale: Float by mutableFloatStateOf(initialScale.coerceIn(minScale, maxScale))
        private set

    /** 화면 가운데에 오는 내용 지점(내용 px). 지정되지 않으면 내용 가운데다. */
    internal var center by mutableStateOf(Offset.Unspecified)

    internal val resolvedCenter: Offset
        get() = if (center.isSpecified) center else Offset(contentSize.width / 2f, contentSize.height / 2f)

    /** [KZoomCanvas]의 크기(px). 배치되기 전에는 [Size.Zero]다. */
    public var viewportSize: Size by mutableStateOf(Size.Zero)
        internal set

    /** 확대하기 전 내용 크기(px). 배치되기 전에는 [Size.Zero]다. */
    public var contentSize: Size by mutableStateOf(Size.Zero)
        internal set

    /** 손가락으로 확대하거나 옮기는 중인지. */
    public var isTransforming: Boolean by mutableStateOf(false)
        internal set

    /** 안쪽 편집 제스처가 손을 잡고 있는지. true인 동안 [KZoomCanvas]는 옮기거나 확대하지 않는다. */
    public val isChildGestureActive: Boolean get() = childGestures.active

    /** [scale]이 맞춘 크기보다 큰지. */
    public val isZoomed: Boolean get() = scale > 1f + ZOOMED_EPSILON

    /** 내용을 여백 안에 꼭 맞추는 화면 px 대 내용 px 비율. 크기를 모르면 1이다. */
    public val fitScale: Float
        get() = zoomFitScale(contentSize, viewportSize, fitPadding)

    /** 화면 px 대 내용 px 비율. [fitScale]과 [scale]의 곱이다. 확대된 층 안에서 화면 크기를 지키려면 dp 값을 이것으로 나눈다. */
    public val canvasScale: Float get() = fitScale * scale

    /** 내용 왼쪽 위가 놓이는 화면 좌표(px). */
    public val offset: Offset get() = zoomOffset(viewportSize, resolvedCenter, canvasScale)

    internal var fitPadding by mutableFloatStateOf(0f)
    internal var reducedMotion = false

    /** 안쪽 제스처 목록. 시작한 제스처마다 표를 주어 그 제스처만 놓거나 모두 취소한다. */
    internal val childGestures = ChildGestures { stopAnimation() }

    /** 확대되는 내용 층의 좌표. 안쪽 요소가 화면에 보이는 영역을 자기 좌표로 바꾸는 데 쓴다. */
    internal var contentLayout: LayoutCoordinates? = null
    private val mutex = MutatorMutex()
    private var animation: Job? = null

    /** 내용 좌표 [point]를 화면 좌표로 바꾼다. */
    public fun contentToScreen(point: Offset): Offset = point * canvasScale + offset

    /** 화면 좌표 [point]를 내용 좌표로 바꾼다. */
    public fun screenToContent(point: Offset): Offset = (point - offset) / canvasScale

    /** 내용 좌표 사각형 [rect]를 화면 좌표로 바꾼다. */
    public fun contentToScreen(rect: Rect): Rect = Rect(contentToScreen(rect.topLeft), contentToScreen(rect.bottomRight))

    /** 화면 좌표 사각형 [rect]를 내용 좌표로 바꾼다. */
    public fun screenToContent(rect: Rect): Rect = Rect(screenToContent(rect.topLeft), screenToContent(rect.bottomRight))

    /**
     * 안쪽 편집 제스처가 손을 잡았다고 알린다. [childGestureEnded]를 부를 때까지 캔버스는 옮기거나 확대하지 않는다.
     * 횟수를 세므로 시작한 만큼 끝을 불러야 한다. [KTransformBox]와 [KQuadEditor]는 끄는 동안 저절로 부른다.
     *
     * [KZoomCanvas]의 `pinchTakesOver`가 켜져 있으면 안쪽 제스처 도중 다른 손가락이 안쪽 요소가 받지 않은 곳에 닿을 때
     * 캔버스가 손을 넘겨받아 확대한다. 이때 [onCancel]을 부르고 잡은 손을 모두 놓은 것으로 치므로, 안쪽 요소는 그 제스처를
     * 끝내고 남은 이벤트를 소비하지 않아야 한다. 그 뒤 [childGestureEnded]는 불러도 되고 부르지 않아도 된다.
     *
     * @param onCancel 캔버스가 손을 넘겨받을 때 메인 스레드에서 한 번 불린다.
     */
    public fun childGestureStarted(onCancel: (() -> Unit)? = null) {
        childGestures.begin(onCancel)
    }

    /** [childGestureStarted]로 잡은 손을 놓는다. 잡은 것보다 많이 불러도 0 아래로 내려가지 않는다. */
    public fun childGestureEnded() {
        childGestures.endLast()
    }

    /**
     * 바로 [scale]배로 바꾼다. [contentCenter](내용 좌표)가 화면 가운데에 오고, 지정하지 않으면 지금 가운데를 지킨다.
     * 배율은 범위 안으로, 가운데는 내용이 화면을 벗어나지 않게 맞춘다. 돌던 애니메이션은 멈춘다.
     */
    public fun snapTo(scale: Float, contentCenter: Offset = Offset.Unspecified) {
        stopAnimation()
        val s = scale.coerceIn(minScale, maxScale)
        this.scale = s
        center = clampCenter(s, if (contentCenter.isSpecified) contentCenter else resolvedCenter)
    }

    /** [snapTo]와 같되 애니메이션으로 옮긴다. '애니메이션 삭제'면 바로 바뀐다. 손가락이 닿으면 멈추고 [kotlinx.coroutines.CancellationException]을 던진다. */
    public suspend fun animateTo(scale: Float, contentCenter: Offset = Offset.Unspecified) {
        val s = scale.coerceIn(minScale, maxScale)
        val target = clampCenter(s, if (contentCenter.isSpecified) contentCenter else resolvedCenter)
        animateInternal(s, target)
    }

    /** 화면 좌표 [screenFocus] 아래 내용 지점을 그 자리에 둔 채 [scale]배로 애니메이션한다. */
    public suspend fun animateScaleAround(scale: Float, screenFocus: Offset) {
        val s = scale.coerceIn(minScale, maxScale)
        animateInternal(s, clampCenter(s, centerKeeping(screenToContent(screenFocus), screenFocus, s)))
    }

    /** 맞춘 크기와 가운데로 애니메이션한다. */
    public suspend fun animateToFit() {
        val s = 1f.coerceIn(minScale, maxScale)
        animateInternal(s, clampCenter(s, Offset(contentSize.width / 2f, contentSize.height / 2f)))
    }

    /**
     * 화면 좌표로 [delta]만큼 옮긴다. 가장자리에서 더 갈 수 없는 만큼은 버린다.
     * @return 실제로 옮긴 화면 px
     */
    public fun panBy(delta: Offset): Offset {
        stopAnimation()
        val before = offset
        val s = canvasScale
        if (s <= 0f) return Offset.Zero
        center = clampCenter(scale, resolvedCenter - delta / s)
        return offset - before
    }

    /**
     * 화면 좌표 [screenFocus] 아래 내용 지점을 지키며 [zoom]배 더 확대하고 [pan]만큼 옮긴다. 두 손가락 제스처 한 번분이다.
     * [screenFocus]는 옮긴 뒤 손가락 가운데다.
     */
    public fun transformBy(screenFocus: Offset, zoom: Float, pan: Offset = Offset.Zero) {
        stopAnimation()
        val anchor = screenToContent(screenFocus - pan)
        val s = (scale * zoom).coerceIn(minScale, maxScale)
        scale = s
        center = clampCenter(s, centerKeeping(anchor, screenFocus, s))
    }

    internal fun stopAnimation() {
        animation?.cancel()
        animation = null
    }

    private suspend fun animateInternal(targetScale: Float, targetCenter: Offset) {
        mutex.mutate {
            animation?.cancel()
            animation = coroutineContext[Job]
            val fromScale = scale
            val fromCenter = resolvedCenter
            if (reducedMotion) {
                scale = targetScale
                center = targetCenter
                return@mutate
            }
            animate(0f, 1f, animationSpec = spring(dampingRatio = SETTLE_DAMPING, stiffness = Spring.StiffnessMediumLow)) { t, _ ->
                // 배율은 비율로 보간해야 확대와 축소가 같은 빠르기로 느껴진다.
                val s = fromScale * (targetScale / fromScale).pow(t)
                scale = s
                center = fromCenter + (targetCenter - fromCenter) * t
            }
            scale = targetScale
            center = targetCenter
        }
    }

    internal companion object {
        val Saver = listSaver<KZoomCanvasState, Float>(
            save = { listOf(it.minScale, it.maxScale, it.scale, it.center.xOrNaN(), it.center.yOrNaN()) },
            restore = { saved ->
                KZoomCanvasState(saved[0], saved[1], saved[2]).also { state ->
                    val x = saved[SAVED_CENTER_X]
                    val y = saved[SAVED_CENTER_Y]
                    if (!x.isNaN() && !y.isNaN()) state.center = Offset(x, y)
                }
            },
        )
    }
}

/** 안쪽 제스처 하나. 취소될 때 부를 콜백을 갖는다. */
internal class ChildGesture(val onCancel: (() -> Unit)?)

/** 손을 잡은 안쪽 제스처들. 수는 상태로 두어 캔버스 손 처리가 바로 읽는다. */
internal class ChildGestures(private val onBegin: () -> Unit) {
    private val list = mutableListOf<ChildGesture>()
    private var count by mutableIntStateOf(0)

    val active: Boolean get() = count > 0

    fun begin(onCancel: (() -> Unit)?): ChildGesture {
        val token = ChildGesture(onCancel)
        list += token
        count = list.size
        onBegin()
        return token
    }

    /** [token] 제스처의 손을 놓는다. 이미 취소되어 놓은 제스처면 아무것도 하지 않는다. */
    fun end(token: ChildGesture) {
        list.remove(token)
        count = list.size
    }

    fun endLast() {
        list.lastOrNull()?.let(::end)
    }

    /** 캔버스가 손을 넘겨받는다. 잡고 있던 제스처에 모두 취소를 알리고 놓는다. */
    fun cancelAll() {
        val cancelled = list.toList()
        list.clear()
        count = 0
        cancelled.forEach { it.onCancel?.invoke() }
    }
}

/**
 * 화면 회전과 프로세스 재생성에도 배율과 보던 곳을 지키는 [KZoomCanvasState].
 * 인자가 바뀌면 새 상태를 만든다. 인자 조건은 [KZoomCanvasState]와 같다.
 */
@Composable
public fun rememberKZoomCanvasState(minScale: Float = 1f, maxScale: Float = DEFAULT_MAX_ZOOM): KZoomCanvasState =
    rememberSaveable(minScale, maxScale, saver = KZoomCanvasState.Saver) { KZoomCanvasState(minScale, maxScale) }

private fun Offset.xOrNaN(): Float = if (isSpecified) x else Float.NaN

private fun Offset.yOrNaN(): Float = if (isSpecified) y else Float.NaN

private const val DEFAULT_MAX_ZOOM = 8f
private const val ZOOMED_EPSILON = 0.01f
private const val SETTLE_DAMPING = 0.85f
private const val SAVED_CENTER_X = 3
private const val SAVED_CENTER_Y = 4

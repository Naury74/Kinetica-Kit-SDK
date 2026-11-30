package com.naury.kinetica.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 편집 화면을 두 손가락으로 확대하고 옮기는 캔버스. 내용은 [contentSize] 크기로 배치한 뒤 [contentPadding] 여백 안에 꼭 맞춰 그리고,
 * 그 위에서 [KZoomCanvasState.minScale]..[KZoomCanvasState.maxScale]배로 확대한다. 두 번 탭하면 [doubleTapScale]배로 확대하거나 맞춘 크기로 돌아온다.
 * 확대했을 때는 한 손가락으로 옮기고, 맞춘 크기에서 한 손가락으로 끌면 소비하지 않아 바깥 스크롤이 받는다.
 *
 * 안쪽 편집 제스처에 손을 양보한다. 안쪽 요소가 누름이나 이동을 소비했거나 [KZoomCanvasState.childGestureStarted]로 손을 잡았으면
 * 그 제스처가 끝날 때까지 옮기지도 확대하지도 않는다. [KTransformBox]와 [KQuadEditor]는 둘 다 저절로 한다.
 * 다만 [pinchTakesOver]가 켜져 있으면, 안쪽 제스처 도중 안쪽 요소가 받지 않은 곳에 두 번째 손가락이 닿는 순간 캔버스가 손을 넘겨받아
 * 확대하고 안쪽 제스처에는 취소를 알린다.
 *
 * [overlay]는 확대되지 않는 고정 층이다. 돋보기나 배지처럼 화면 크기를 지켜야 하는 것을 두고, 자리는
 * [KZoomCanvasState.contentToScreen]으로 내용 좌표에서 바꿔 잡는다. 내용 층 안에서는 [KZoomCanvasState.canvasScale]로 dp 값을 나눠 화면 크기를 지킨다.
 *
 * 키보드는 +, - 키로 확대와 축소, 0 키로 맞춘 크기, 방향키로 확대한 화면을 옮긴다. TalkBack은 같은 일을 사용자 정의 동작으로 한다.
 * 크기는 바깥에서 정해야 한다. 너비나 높이가 무한하면 그 축은 내용 크기를 쓴다.
 *
 * ```kotlin
 * val zoom = rememberKZoomCanvasState(maxScale = 6f)
 * KZoomCanvas(zoom, Modifier.fillMaxSize(), contentSize = DpSize(360.dp, 480.dp), onTap = { selected = null }) {
 *     Image(photo, null, Modifier.fillMaxSize())
 *     KTransformBox(sticker, { sticker = it }, "스티커", Modifier.fillMaxSize()) { Sticker() }
 * }
 * ```
 *
 * @param contentSize 확대하기 전 내용 크기. 지정하지 않으면 캔버스 크기와 같다.
 * @param contentPadding 맞춘 크기일 때 내용 둘레 여백. 가장자리 손잡이를 잡을 자리다. 음수면 0으로 본다.
 * @param enabled false면 손, 키보드, TalkBack으로 확대하거나 옮길 수 없다. 안쪽 내용의 입력은 그대로 받는다.
 * @param doubleTapScale 두 번 탭했을 때의 배율. null이면 두 번 탭으로 확대하지 않는다. 범위 밖이면 범위 안으로 맞춘다.
 * @param onTap 빈 곳을 탭하면 내용 좌표(px)로 바로 불린다. 두 번 탭의 첫 탭에도 불리므로 선택 풀기처럼 두 번 불려도 괜찮은 일에 쓴다.
 * @param onSingleTap 두 번 탭이 아닌 한 번 탭일 때만 내용 좌표(px)로 불린다. 두 번 탭인지 기다려야 하므로 손을 떼고
 *   두 번 탭 대기 시간이 지난 뒤에 불린다. [doubleTapScale]이 null이면 기다리지 않고 바로 불린다.
 * @param onLongPress 빈 곳을 움직이지 않고 길게 누르면 누른 자리의 내용 좌표(px)로 불린다. 그 뒤 손을 떼도 탭으로 치지 않는다.
 * @param singleFingerPan false면 확대했을 때도 한 손가락 끌기로 옮기지 않는다. 글자나 스티커 도구처럼 한 손가락을 다른 일에 쓸 때 끈다.
 *   두 손가락 확대와 이동은 그대로다.
 * @param pinchTakesOver true면 안쪽 제스처 도중 닿은 두 번째 손가락에 캔버스가 손을 넘겨받아 확대한다. false면 안쪽 제스처가 끝날 때까지 기다린다.
 * @param contentDescription TalkBack이 읽는 이름. null이면 기본 이름("편집 화면")이다.
 * @param overlay 확대되지 않는 고정 층. 캔버스와 같은 크기다.
 * @param content 확대되는 내용 층. [contentSize] 크기의 [BoxScope]다.
 */
@Composable
public fun KZoomCanvas(
    state: KZoomCanvasState,
    modifier: Modifier = Modifier,
    contentSize: DpSize = DpSize.Unspecified,
    contentPadding: Dp = 0.dp,
    enabled: Boolean = true,
    doubleTapScale: Float? = DEFAULT_DOUBLE_TAP_SCALE,
    onTap: ((Offset) -> Unit)? = null,
    onSingleTap: ((Offset) -> Unit)? = null,
    onLongPress: ((Offset) -> Unit)? = null,
    singleFingerPan: Boolean = true,
    pinchTakesOver: Boolean = true,
    contentDescription: String? = null,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    state.reducedMotion = isReducedMotion()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val step = with(density) { KEY_PAN_STEP.toPx() }
    val latest = rememberUpdatedState(ZoomCanvasConfig(doubleTapScale, onTap, onSingleTap, onLongPress, singleFingerPan, pinchTakesOver))
    Box(
        modifier
            .clipToBounds()
            .zoomCanvasSemantics(state, enabled, contentDescription, step)
            .focusable(enabled)
            .onKeyEvent { event -> enabled && event.type == KeyEventType.KeyDown && zoomCanvasKey(state, scope, event.key, step) }
            .then(if (enabled) Modifier.pointerInput(state) { zoomCanvasGestures(state, scope) { latest.value } } else Modifier),
    ) {
        CompositionLocalProvider(LocalZoomCanvasState provides state) {
            Box(Modifier.zoomLayer(state, contentSize, contentPadding).onPlaced { state.contentLayout = it }, content = content)
        }
        Box(Modifier.matchParentSize(), content = overlay)
    }
}

/** 감싼 [KZoomCanvas]의 상태. [KTransformBox]가 화면 크기를 지키고 손을 잡았다고 알리는 데 쓴다. */
internal val LocalZoomCanvasState = staticCompositionLocalOf<KZoomCanvasState?> { null }

private class ZoomCanvasConfig(
    val doubleTapScale: Float?,
    val onTap: ((Offset) -> Unit)?,
    val onSingleTap: ((Offset) -> Unit)?,
    val onLongPress: ((Offset) -> Unit)?,
    val singleFingerPan: Boolean,
    val pinchTakesOver: Boolean,
)

/** 내용을 [contentSize]로 재고 캔버스 크기를 차지하며, 배율과 이동은 그리기 층에서만 바꿔 손가락을 따라가는 동안 다시 배치하지 않는다. */
private fun Modifier.zoomLayer(state: KZoomCanvasState, contentSize: DpSize, padding: Dp): Modifier = layout { measurable, constraints ->
    val inner = measurable.measure(
        if (contentSize.isSpecified) {
            Constraints.fixed(contentSize.width.roundToPx().coerceAtLeast(0), contentSize.height.roundToPx().coerceAtLeast(0))
        } else {
            Constraints.fixed(
                if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth,
                if (constraints.hasBoundedHeight) constraints.maxHeight else constraints.minHeight,
            )
        },
    )
    val width = if (constraints.hasBoundedWidth) constraints.maxWidth else inner.width
    val height = if (constraints.hasBoundedHeight) constraints.maxHeight else inner.height
    val viewport = Size(width.toFloat(), height.toFloat())
    val content = Size(inner.width.toFloat(), inner.height.toFloat())
    val pad = padding.coerceAtLeast(0.dp).toPx()
    if (state.viewportSize != viewport) state.viewportSize = viewport
    if (state.contentSize != content) state.contentSize = content
    if (state.fitPadding != pad) state.fitPadding = pad
    state.clampToBounds()
    layout(width, height) {
        // 레이아웃 방향과 상관없이 내용 좌표 원점은 왼쪽 위다.
        inner.placeWithLayer(0, 0) {
            transformOrigin = TransformOrigin(0f, 0f)
            val s = state.canvasScale
            val o = state.offset
            scaleX = s
            scaleY = s
            translationX = o.x
            translationY = o.y
        }
    }
}

@Composable
private fun Modifier.zoomCanvasSemantics(state: KZoomCanvasState, enabled: Boolean, name: String?, step: Float): Modifier {
    val label = name ?: stringResource(R.string.kinetica_ui_zoom_canvas)
    // 구성 단계에서 읽어야 배율이 바뀔 때 동작 목록도 다시 만든다. 반올림한 값만 보므로 손가락을 따라가는 동안 자주 다시 구성하지 않는다.
    val percent by remember(state) { derivedStateOf { (state.scale * PERCENT).roundToInt() } }
    val canZoomIn = remember(state) { derivedStateOf { state.scale < state.maxScale - SCALE_EPSILON } }.value
    val canZoomOut = remember(state) { derivedStateOf { state.scale > state.minScale + SCALE_EPSILON } }.value
    val zoomed = remember(state) { derivedStateOf { state.isZoomed } }.value
    val described = stringResource(R.string.kinetica_ui_zoom_canvas_state, percent)
    val labels = ZoomActionLabels(
        zoomIn = stringResource(R.string.kinetica_ui_crop_zoom_in),
        zoomOut = stringResource(R.string.kinetica_ui_crop_zoom_out),
        fit = stringResource(R.string.kinetica_ui_zoom_canvas_fit),
        pans = listOf(
            stringResource(R.string.kinetica_ui_zoom_canvas_pan_up),
            stringResource(R.string.kinetica_ui_zoom_canvas_pan_down),
            stringResource(R.string.kinetica_ui_zoom_canvas_pan_left),
            stringResource(R.string.kinetica_ui_zoom_canvas_pan_right),
        ),
    )
    return semantics {
        contentDescription = label
        stateDescription = described
        if (enabled) {
            val actions = buildList {
                if (canZoomIn) add(CustomAccessibilityAction(labels.zoomIn) { zoomStep(state, KEY_ZOOM) })
                if (canZoomOut) add(CustomAccessibilityAction(labels.zoomOut) { zoomStep(state, 1f / KEY_ZOOM) })
                if (percent != PERCENT_FIT) add(CustomAccessibilityAction(labels.fit) { zoomFit(state) })
                if (zoomed) {
                    labels.pans.forEachIndexed { i, text ->
                        add(CustomAccessibilityAction(text) { state.panBy(PAN_DIRECTIONS[i] * step) != Offset.Zero })
                    }
                }
            }
            customActions = actions.kFitted()
        }
    }
}

private class ZoomActionLabels(val zoomIn: String, val zoomOut: String, val fit: String, val pans: List<String>)

/** 화면 가운데를 지키며 [factor]배 더 확대한다. 키보드와 TalkBack은 바로 바꿔 결과를 곧장 읽게 한다. */
private fun zoomStep(state: KZoomCanvasState, factor: Float): Boolean {
    val v = state.viewportSize
    state.transformBy(Offset(v.width / 2f, v.height / 2f), factor)
    return true
}

private fun zoomFit(state: KZoomCanvasState): Boolean {
    state.snapTo(1f, Offset(state.contentSize.width / 2f, state.contentSize.height / 2f))
    return true
}

private fun zoomCanvasKey(state: KZoomCanvasState, scope: CoroutineScope, key: Key, step: Float): Boolean {
    val v = state.viewportSize
    val middle = Offset(v.width / 2f, v.height / 2f)
    return when (key) {
        Key.Plus, Key.Equals, Key.NumPadAdd -> true.also { scope.launch { state.animateScaleAround(state.scale * KEY_ZOOM, middle) } }

        Key.Minus, Key.NumPadSubtract -> true.also { scope.launch { state.animateScaleAround(state.scale / KEY_ZOOM, middle) } }

        Key.Zero, Key.NumPad0 -> true.also { scope.launch { state.animateToFit() } }

        else -> {
            val index = PAN_KEYS.indexOf(key)
            index >= 0 && state.panBy(PAN_DIRECTIONS[index] * step) != Offset.Zero
        }
    }
}

private suspend fun PointerInputScope.zoomCanvasGestures(state: KZoomCanvasState, scope: CoroutineScope, config: () -> ZoomCanvasConfig) {
    val taps = TapTracker(scope, viewConfiguration.doubleTapTimeoutMillis) { config().onSingleTap }
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        // 앞 탭의 한 번 탭 알림은 이 누름이 두 번 탭이 되는지 본 뒤에 정한다.
        val held = taps.hold()
        val c = config()
        val route = CanvasRoute(state, viewConfiguration.touchSlop, c.singleFingerPan, c.pinchTakesOver)
        if (down.isConsumed || state.isChildGestureActive) route.yieldToChild()
        val end = followGesture(state, route, down, c.onLongPress)
        state.isTransforming = false
        val up = end.up
        val tapped = up != null && !end.longPressed && route.isTap(up, down, viewConfiguration.longPressTimeoutMillis)
        if (!tapped || up == null) {
            taps.release(held)
            taps.reset()
        } else {
            up.consume()
            settleTap(state, scope, taps, c, TapEnd(down, up, held, DOUBLE_TAP_REACH.toPx()))
        }
    }
}

/** 제스처 끝. 처음 누른 손가락을 뗀 변화와 길게 누르기를 알렸는지. */
private class GestureEnd(val up: PointerInputChange?, val longPressed: Boolean)

/** 손가락이 모두 떨어질 때까지 이벤트를 [route]에 넘긴다. 움직이지 않고 오래 누르면 [onLongPress]를 한 번 부른다. */
private suspend fun AwaitPointerEventScope.followGesture(
    state: KZoomCanvasState,
    route: CanvasRoute,
    down: PointerInputChange,
    onLongPress: ((Offset) -> Unit)?,
): GestureEnd {
    val longPressAt = down.uptimeMillis + viewConfiguration.longPressTimeoutMillis
    var now = down.uptimeMillis
    var longPressed = false
    var up: PointerInputChange? = null
    var pressing = true
    while (pressing) {
        val waitLong = onLongPress != null && !longPressed && route.mayLongPress
        val event = if (waitLong) withTimeoutOrNull((longPressAt - now).coerceAtLeast(0L)) { awaitPointerEvent() } else awaitPointerEvent()
        if (event == null) {
            longPressed = true
            route.yieldAll()
            onLongPress?.invoke(state.screenToContent(down.position))
        } else {
            now = event.changes.firstOrNull()?.uptimeMillis ?: now
            route.handle(event)
            pressing = event.changes.any { it.pressed }
            if (!pressing) up = event.changes.firstOrNull { it.id == down.id }
        }
    }
    return GestureEnd(up, longPressed)
}

/** 탭 하나의 누름, 뗌, 붙들어 둔 앞 탭, 두 번 탭으로 볼 거리(px). */
private class TapEnd(val down: PointerInputChange, val up: PointerInputChange, val held: Offset?, val reach: Float)

/** 탭이 두 번 탭이면 확대하거나 맞추고, 아니면 탭을 알리고 한 번 탭 알림을 예약한다. */
private fun settleTap(state: KZoomCanvasState, scope: CoroutineScope, taps: TapTracker, c: ZoomCanvasConfig, tap: TapEnd) {
    val scale = c.doubleTapScale
    if (scale != null && taps.isDouble(tap.down, tap.reach)) {
        taps.reset()
        scope.launch {
            if (state.isZoomed) state.animateToFit() else state.animateScaleAround(scale, tap.up.position)
        }
        return
    }
    taps.release(tap.held)
    val point = state.screenToContent(tap.up.position)
    taps.record(tap.up, point, waitForDouble = scale != null)
    c.onTap?.invoke(point)
}

/** 한 번 탭과 두 번 탭을 가른다. 한 번 탭 알림은 두 번 탭 대기 시간이 지나야 보낸다. */
private class TapTracker(private val scope: CoroutineScope, private val timeout: Long, private val callback: () -> ((Offset) -> Unit)?) {
    private var lastAt = Long.MIN_VALUE
    private var lastPosition = Offset.Zero
    private var pending: Job? = null
    private var pendingPoint: Offset? = null

    /** 기다리던 한 번 탭 알림을 붙든다. 이 누름이 끝날 때 [release]로 보내거나, 두 번 탭이면 버린다. */
    fun hold(): Offset? {
        val point = pendingPoint ?: return null
        pending?.cancel()
        pending = null
        pendingPoint = null
        return point
    }

    fun release(point: Offset?) {
        if (point != null) callback()?.invoke(point)
    }

    fun reset() {
        lastAt = Long.MIN_VALUE
    }

    fun isDouble(down: PointerInputChange, reach: Float): Boolean =
        lastAt != Long.MIN_VALUE && (down.position - lastPosition).getDistance() < reach && down.uptimeMillis - lastAt <= timeout

    fun record(up: PointerInputChange, point: Offset, waitForDouble: Boolean) {
        lastAt = up.uptimeMillis
        lastPosition = up.position
        val single = callback() ?: return
        if (!waitForDouble) {
            single(point)
            return
        }
        pendingPoint = point
        pending = scope.launch {
            delay(timeout)
            pendingPoint = null
            pending = null
            callback()?.invoke(point)
        }
    }
}

/** 제스처 하나 동안 캔버스가 손을 맡을지, 안쪽이나 바깥 스크롤에 넘길지 정한다. */
private class CanvasRoute(
    private val state: KZoomCanvasState,
    private val slop: Float,
    private val singleFingerPan: Boolean,
    private val takeOver: Boolean,
) {
    var yielded = false
        private set
    var moved = false
        private set
    private var toChild = false
    private var tookOver = false
    private var pastSlop = false
    private var multiTouch = false
    private var travel = Offset.Zero

    /** 길게 누르기를 셀 수 있는지. 손을 넘겼거나 움직였거나 두 손가락이면 세지 않는다. */
    val mayLongPress: Boolean get() = !yielded && !moved && !multiTouch

    /** [up]이 손을 넘기지도 움직이지도 않고 [timeout] 안에 뗀 탭인지. */
    fun isTap(up: PointerInputChange, down: PointerInputChange, timeout: Long): Boolean =
        !yielded && !moved && !up.isConsumed && up.uptimeMillis - down.uptimeMillis < timeout

    fun yieldToChild() {
        yielded = true
        toChild = true
    }

    fun yieldAll() {
        yielded = true
        toChild = false
        state.isTransforming = false
    }

    fun handle(event: PointerEvent) {
        val pressed = event.changes.count { it.pressed }
        if (pressed >= 2) multiTouch = true
        if (yielded) {
            if (!(toChild && takeOver && secondFingerFree(event, pressed))) return
            // 안쪽 제스처 도중 안쪽 요소가 받지 않은 손가락이 닿았다. 캔버스가 넘겨받아 확대한다.
            state.childGestures.cancelAll()
            yielded = false
            toChild = false
            tookOver = true
        } else if (!tookOver && (event.changes.any { it.isConsumed } || state.isChildGestureActive)) {
            yieldToChild()
            state.isTransforming = false
            return
        }
        if (pressed >= 2) {
            pastSlop = true
            moved = true
            state.transformBy(event.calculateCentroid(useCurrent = true), event.calculateZoom(), event.calculatePan())
            event.changes.forEach { it.consume() }
            state.isTransforming = true
        } else if (pressed == 1) {
            pan(event.changes.first { it.pressed })
        }
    }

    private fun secondFingerFree(event: PointerEvent, pressed: Int): Boolean =
        pressed >= 2 && event.changes.any { it.changedToDownIgnoreConsumed() && !it.isConsumed }

    private fun pan(change: PointerInputChange) {
        val delta = change.positionChange()
        if (!pastSlop) {
            travel += delta
            if (travel.getDistance() <= slop) return
            pastSlop = true
            moved = true
            // 옮길 자리가 없으면 바깥 스크롤이 이 끌기를 받게 손을 놓는다.
            if (singleFingerPan && !state.canPan(travel)) {
                yielded = true
                return
            }
        }
        if (!singleFingerPan) return
        state.panBy(delta)
        change.consume()
        state.isTransforming = true
    }
}

private const val PERCENT = 100f
private const val PERCENT_FIT = 100
private const val SCALE_EPSILON = 0.001f
private const val KEY_ZOOM = 1.25f
private const val DEFAULT_DOUBLE_TAP_SCALE = 2.5f
private val KEY_PAN_STEP = 48.dp
private val DOUBLE_TAP_REACH = 48.dp
private val PAN_KEYS = listOf(Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight)

/** 위, 아래, 왼쪽, 오른쪽을 보려면 내용은 반대로 움직인다. */
private val PAN_DIRECTIONS = listOf(Offset(0f, 1f), Offset(0f, -1f), Offset(1f, 0f), Offset(-1f, 0f))

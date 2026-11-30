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
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.layout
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
import kotlinx.coroutines.launch

/**
 * 편집 화면을 두 손가락으로 확대하고 옮기는 캔버스. 내용은 [contentSize] 크기로 배치한 뒤 [contentPadding] 여백 안에 꼭 맞춰 그리고,
 * 그 위에서 [KZoomCanvasState.minScale]..[KZoomCanvasState.maxScale]배로 확대한다. 두 번 탭하면 [doubleTapScale]배로 확대하거나 맞춘 크기로 돌아온다.
 * 확대했을 때는 한 손가락으로 옮기고, 맞춘 크기에서 한 손가락으로 끌면 소비하지 않아 바깥 스크롤이 받는다.
 *
 * 안쪽 편집 제스처에 손을 양보한다. 안쪽 요소가 누름이나 이동을 소비했거나 [KZoomCanvasState.childGestureStarted]로 손을 잡았으면
 * 그 제스처가 끝날 때까지 옮기지도 확대하지도 않는다. [KTransformBox]는 둘 다 저절로 한다.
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
 * @param onTap 빈 곳을 탭하면 내용 좌표(px)로 불린다. 선택을 푸는 데 쓴다. 두 번 탭의 첫 탭에도 불린다.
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
    contentDescription: String? = null,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    state.reducedMotion = isReducedMotion()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val step = with(density) { KEY_PAN_STEP.toPx() }
    val latest = rememberUpdatedState(ZoomCanvasConfig(doubleTapScale, onTap))
    Box(
        modifier
            .clipToBounds()
            .zoomCanvasSemantics(state, enabled, contentDescription, step)
            .focusable(enabled)
            .onKeyEvent { event -> enabled && event.type == KeyEventType.KeyDown && zoomCanvasKey(state, scope, event.key, step) }
            .then(if (enabled) Modifier.pointerInput(state) { zoomCanvasGestures(state, scope) { latest.value } } else Modifier),
    ) {
        CompositionLocalProvider(LocalZoomCanvasState provides state) {
            Box(Modifier.zoomLayer(state, contentSize, contentPadding), content = content)
        }
        Box(Modifier.matchParentSize(), content = overlay)
    }
}

/** 감싼 [KZoomCanvas]의 상태. [KTransformBox]가 화면 크기를 지키고 손을 잡았다고 알리는 데 쓴다. */
internal val LocalZoomCanvasState = staticCompositionLocalOf<KZoomCanvasState?> { null }

private class ZoomCanvasConfig(val doubleTapScale: Float?, val onTap: ((Offset) -> Unit)?)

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
    var lastTapAt = Long.MIN_VALUE
    var lastTapPosition = Offset.Zero
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val route = CanvasRoute(state, viewConfiguration.touchSlop)
        route.yielded = down.isConsumed || state.isChildGestureActive
        var event: PointerEvent
        do {
            event = awaitPointerEvent()
            route.handle(event)
        } while (event.changes.any { it.pressed })
        state.isTransforming = false
        val up = event.changes.firstOrNull { it.id == down.id }
        val tapped = up != null && !route.yielded && !route.moved && !up.isConsumed &&
            up.uptimeMillis - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis
        if (!tapped) {
            lastTapAt = Long.MIN_VALUE
            return@awaitEachGesture
        }
        up.consume()
        val c = config()
        val near = (down.position - lastTapPosition).getDistance() < DOUBLE_TAP_REACH.toPx()
        val isDouble = lastTapAt != Long.MIN_VALUE && near && down.uptimeMillis - lastTapAt <= viewConfiguration.doubleTapTimeoutMillis
        if (isDouble && c.doubleTapScale != null) {
            lastTapAt = Long.MIN_VALUE
            scope.launch {
                if (state.isZoomed) state.animateToFit() else state.animateScaleAround(c.doubleTapScale, up.position)
            }
        } else {
            lastTapAt = up.uptimeMillis
            lastTapPosition = up.position
            c.onTap?.invoke(state.screenToContent(up.position))
        }
    }
}

/** 제스처 하나 동안 캔버스가 손을 맡을지, 안쪽이나 바깥 스크롤에 넘길지 정한다. */
private class CanvasRoute(private val state: KZoomCanvasState, private val slop: Float) {
    var yielded = false
    var moved = false
        private set
    private var pastSlop = false
    private var travel = Offset.Zero

    fun handle(event: PointerEvent) {
        if (yielded) return
        if (event.changes.any { it.isConsumed } || state.isChildGestureActive) {
            yielded = true
            state.isTransforming = false
            return
        }
        val pressed = event.changes.count { it.pressed }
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

    private fun pan(change: PointerInputChange) {
        val delta = change.positionChange()
        if (!pastSlop) {
            travel += delta
            if (travel.getDistance() <= slop) return
            pastSlop = true
            moved = true
            // 옮길 자리가 없으면 바깥 스크롤이 이 끌기를 받게 손을 놓는다.
            if (!state.canPan(travel)) {
                yielded = true
                return
            }
        }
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

package com.naury.kinetica.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.layout.LayoutCoordinates
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** [KTransformBox]의 최신 값과 콜백. 끄는 도중에도 호스트가 다시 구성하기 전에 다음 이벤트가 새 값에서 이어지도록 값을 바로 바꿔 둔다. */
internal class TransformBoxModel {
    var transform by mutableStateOf(KTransform())
    var onTransform: (KTransform) -> Unit = {}
    var onFinished: (() -> Unit)? = null
    var onSelect: (() -> Unit)? = null
    var onTap: (() -> Unit)? = null
    var onDoubleTap: (() -> Unit)? = null
    var selected = false
    var minScale = DEFAULT_MIN_SCALE
    var maxScale = DEFAULT_MAX_SCALE
    var pinchScale = true
    var pinchRotate = true
    var snapRotation = true
    var canvas: KZoomCanvasState? = null
    var fixedCanvasScale = Float.NaN
    var haptics: HapticFeedback? = null
    var deleteAction: (() -> Unit)? = null
    var duplicateAction: (() -> Unit)? = null

    /** 몸체 둘레로 손을 더 받는 폭. 화면 px다. */
    var hitSlop = 0f

    /** 손잡이를 둘 영역을 보이는 영역에서 줄이는 양. 화면 px로 left, top, right, bottom이다. */
    var handleInsets = Rect.Zero

    /** [content]를 본래 크기로 잰 크기(px). 배치되기 전에는 [Size.Zero]다. */
    var itemSize = Size.Zero

    /** 상자 자신의 크기(px). */
    var boxSize = Size.Zero

    /** 부모 좌표 공간. [KTransform.offset]이 이 좌표다. */
    var root: LayoutCoordinates? = null

    /** 끄는 손잡이. 화면에 그 손잡이를 강조한다. */
    var active by mutableStateOf<HandleSpot?>(null)

    /** 화면 px 대 이 상자 px 비율. 손잡이와 선을 이 값으로 나눠 확대해도 화면 크기를 지킨다. */
    val canvasScale: Float
        get() = (if (fixedCanvasScale.isNaN()) canvas?.canvasScale ?: 1f else fixedCanvasScale).coerceAtLeast(MIN_CANVAS_SCALE)

    /** 몸체 둘레로 넓히는 폭. 이 상자 px다. */
    fun slopPx(): Int = (hitSlop / canvasScale).roundToInt().coerceAtLeast(0)

    fun update(next: KTransform) {
        val t = KTransform(
            if (next.offset.isFiniteOffset()) next.offset else transform.offset,
            (if (next.scaleX.isFinite()) next.scaleX else transform.scaleX).coerceIn(minScale, maxScale),
            (if (next.scaleY.isFinite()) next.scaleY else transform.scaleY).coerceIn(minScale, maxScale),
            transformDegrees(next.rotation),
        )
        if (t == transform) return
        transform = t
        onTransform(t)
    }

    /** [t]를 가로세로 비율을 지킨 채 [factor]배 한다. 한 축이 범위 끝에 닿으면 두 축 모두 거기서 멈춘다. */
    fun scaledBy(t: KTransform, factor: Float): KTransform {
        if (!factor.isFinite() || factor <= 0f) return t
        val low = maxOf(minScale / t.scaleX, minScale / t.scaleY)
        val high = minOf(maxScale / t.scaleX, maxScale / t.scaleY)
        val k = if (low <= high) factor.coerceIn(low, high) else factor
        return t.withAxisScale(t.scaleX * k, t.scaleY * k)
    }

    /** 제스처를 시작한다. 캔버스 안이면 손을 잡고, 캔버스가 넘겨받으면 [TransformGesture.cancelled]가 켜진다. */
    fun began(): TransformGesture {
        val gesture = TransformGesture(canvas)
        gesture.child = gesture.canvas?.childGestures?.begin { gesture.cancelled = true }
        if (!selected) onSelect?.invoke()
        return gesture
    }

    fun ended(gesture: TransformGesture, changed: Boolean) {
        gesture.child?.let { gesture.canvas?.childGestures?.end(it) }
        active = null
        if (changed) onFinished?.invoke()
    }

    /** [coords] 안 [local] 지점의 부모 좌표. 떼어진 노드면 null이다. */
    fun toRoot(coords: LayoutCoordinates?, local: Offset): Offset? {
        val r = root ?: return null
        if (coords == null || !coords.isAttached || !r.isAttached) return null
        return r.localPositionOf(coords, local)
    }

    /** 손잡이를 둘 수 있는 영역. 이 상자 좌표이고, 캔버스 안이면 화면에 보이는 부분만이다. 모르면 null이다. */
    fun handleRegion(): Rect? {
        val c = canvas
        if (c != null && fixedCanvasScale.isNaN()) return c.visibleRectIn(root, handleInsets)
        if (boxSize.isEmpty()) return null
        val s = canvasScale
        val i = handleInsets
        val r = Rect(i.left / s, i.top / s, boxSize.width - i.right / s, boxSize.height - i.bottom / s)
        return r.takeIf { it.width > 0f && it.height > 0f }
    }

    /** 키보드와 TalkBack 한 걸음. [screenStep]은 화면 px다. */
    fun nudge(direction: Offset, screenStep: Float): Boolean {
        update(transform.copy(offset = transform.offset + direction * (screenStep / canvasScale)))
        onFinished?.invoke()
        return true
    }

    fun scaleStep(factor: Float): Boolean {
        update(scaledBy(transform, factor))
        onFinished?.invoke()
        return true
    }

    /** 한 축만 [factor]배 한다. 가운데는 그대로 둔다. */
    fun axisStep(horizontal: Boolean, factor: Float): Boolean {
        val t = transform
        update(if (horizontal) t.withAxisScale(t.scaleX * factor, t.scaleY) else t.withAxisScale(t.scaleX, t.scaleY * factor))
        onFinished?.invoke()
        return true
    }

    fun rotateStep(degrees: Float): Boolean {
        update(transform.copy(rotation = transform.rotation + degrees))
        onFinished?.invoke()
        return true
    }

    /** 두 손가락이 [a0], [b0]에서 [a1], [b1]로 갔을 때(부모 좌표) 그 가운데를 축으로 옮기고, 켜져 있으면 키우고 돌린다. */
    fun pinch(a0: Offset, b0: Offset, a1: Offset, b1: Offset) {
        val c0 = (a0 + b0) / 2f
        val c1 = (a1 + b1) / 2f
        val d0 = (b0 - a0).getDistance()
        val d1 = (b1 - a1).getDistance()
        val t = transform
        val zoom = if (pinchScale && d0 > MIN_PINCH_SPAN) d1 / d0 else 1f
        val scaled = scaledBy(t, zoom)
        val k = scaled.scaleX / t.scaleX
        val turn = if (pinchRotate && d0 > MIN_PINCH_SPAN && d1 > MIN_PINCH_SPAN) degreesOf(b1 - a1) - degreesOf(b0 - a0) else 0f
        val spin = transformDegrees(turn)
        update(KTransform(c1 + rotate(t.offset - c0, spin) * k, scaled.scaleX, scaled.scaleY, t.rotation + spin))
    }

    /**
     * 손잡이를 [dir] 쪽(항목 안 좌표, 축마다 -1, 0, 1)으로 끌어 맞은편 변이나 꼭짓점을 제자리에 둔 채 늘인다.
     * [grab]은 잡은 순간 손잡이 본래 자리에서 손가락을 뺀 값이라, 손잡이가 보이는 영역 안으로 당겨져 있어도 튀지 않는다.
     */
    fun stretch(from: KTransform, dir: Offset, finger: Offset, grab: Offset) {
        val item = itemSize
        if (item.width <= 0f || item.height <= 0f) return
        val w0 = item.width * from.scaleX
        val h0 = item.height * from.scaleY
        val anchor = from.offset + rotate(Offset(-dir.x * w0 / 2f, -dir.y * h0 / 2f), from.rotation)
        val v = rotate(finger + grab - anchor, -from.rotation)
        val sx = if (dir.x != 0f) (dir.x * v.x / item.width).coerceIn(minScale, maxScale) else from.scaleX
        val sy = if (dir.y != 0f) (dir.y * v.y / item.height).coerceIn(minScale, maxScale) else from.scaleY
        val center = anchor + rotate(Offset(dir.x * item.width * sx / 2f, dir.y * item.height * sy / 2f), from.rotation)
        update(KTransform(center, sx, sy, from.rotation))
    }

    /** [dir] 쪽 손잡이의 본래 자리(부모 좌표). */
    fun handlePoint(from: KTransform, dir: Offset): Offset {
        val half = Offset(dir.x * itemSize.width * from.scaleX / 2f, dir.y * itemSize.height * from.scaleY / 2f)
        return from.offset + rotate(half, from.rotation)
    }
}

/** 제스처 하나. 캔버스가 손을 넘겨받으면 [cancelled]가 켜진다. */
internal class TransformGesture(val canvas: KZoomCanvasState?) {
    var child: ChildGesture? = null
    var cancelled = false
}

/** 손잡이 자리. 시작과 끝은 레이아웃 방향을 따른다. 변 손잡이는 [KResizeMode.Free]에서만 둔다. */
internal enum class HandleSpot { EdgeTop, EdgeBottom, EdgeStart, EdgeEnd, Delete, Rotate, Resize, Duplicate }

internal val HandleSpot.isEdge: Boolean
    get() = this == HandleSpot.EdgeTop || this == HandleSpot.EdgeBottom || this == HandleSpot.EdgeStart || this == HandleSpot.EdgeEnd

/** 몸체 탭과 두 번 탭을 가른다. 두 번 탭 콜백이 있으면 탭 알림은 두 번 탭 대기 시간이 지난 뒤에 보낸다. */
private class BodyTaps(private val scope: CoroutineScope, private val timeout: Long) {
    private var lastAt = Long.MIN_VALUE
    private var pending: Job? = null
    private var held: (() -> Unit)? = null

    /** 새 누름이 두 번 탭일 수 있으면 기다리던 탭 알림을 붙든다. */
    fun hold(downAt: Long): Boolean {
        val near = lastAt != Long.MIN_VALUE && downAt - lastAt <= timeout
        if (near) {
            pending?.cancel()
            pending = null
        } else {
            lastAt = Long.MIN_VALUE
        }
        return near
    }

    fun flush() {
        held?.invoke()
        held = null
    }

    fun tapped(model: TransformBoxModel, wasSelected: Boolean, candidate: Boolean, upAt: Long) {
        val double = model.onDoubleTap
        if (candidate && double != null) {
            held = null
            lastAt = Long.MIN_VALUE
            double()
            return
        }
        flush()
        val single: (() -> Unit)? = if (wasSelected) ({ model.onTap?.invoke() }) else null
        if (double == null) {
            single?.invoke()
            return
        }
        lastAt = upAt
        held = single
        pending = scope.launch {
            delay(timeout)
            pending = null
            flush()
        }
    }
}

/** 몸체: 한 손가락은 옮기기, 두 손가락은 크기와 회전. 선택되지 않았으면 누르는 순간 선택을 알린다. 움직이지 않고 떼면 탭이다. */
internal suspend fun PointerInputScope.transformBodyGestures(model: TransformBoxModel, coords: () -> LayoutCoordinates?, pinch: Boolean) {
    coroutineScope {
        val taps = BodyTaps(this, viewConfiguration.doubleTapTimeoutMillis)
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            down.consume()
            val candidate = taps.hold(down.uptimeMillis)
            val wasSelected = model.selected
            val gesture = model.began()
            val drag = BodyDrag(model, coords, pinch, viewConfiguration.touchSlop)
            var upAt = Long.MIN_VALUE
            var active = true
            try {
                while (active) {
                    val event = awaitPointerEvent()
                    val pressed = event.changes.filter { it.pressed }.sortedBy { it.id.value }
                    active = !gesture.cancelled && pressed.isNotEmpty()
                    if (active) {
                        drag.step(event, pressed)
                    } else if (!gesture.cancelled) {
                        upAt = event.changes.firstOrNull { it.id == down.id }?.uptimeMillis ?: Long.MIN_VALUE
                    }
                }
            } finally {
                model.ended(gesture, drag.changed)
            }
            // 캔버스가 넘겨받았으면 남은 손가락은 캔버스가 쓰고, awaitEachGesture가 모두 뗄 때까지 기다린다.
            val quick = upAt != Long.MIN_VALUE && upAt - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis
            if (quick && drag.isTap) taps.tapped(model, wasSelected, candidate, upAt) else taps.flush()
        }
    }
}

/** 몸체 끌기 한 번의 상태. 손가락 하나는 끌기 문턱을 넘은 뒤부터 옮기고, 두 손가락은 켜져 있으면 크기와 회전을 바꾼다. */
private class BodyDrag(
    private val model: TransformBoxModel,
    private val coords: () -> LayoutCoordinates?,
    private val pinch: Boolean,
    private val slop: Float,
) {
    var changed = false
        private set
    private var dragging = false
    private var multi = false
    private var travel = Offset.Zero

    /** 움직이지 않고 한 손가락으로만 눌렀다 뗐는지. */
    val isTap: Boolean get() = !dragging && !multi

    fun step(event: PointerEvent, pressed: List<PointerInputChange>) {
        if (pressed.size >= 2) multi = true
        val c = coords()
        if (pinch && pressed.size >= 2) {
            dragging = true
            changed = pinchStep(model, c, pressed[0], pressed[1]) || changed
            event.changes.forEach { it.consume() }
            return
        }
        val first = pressed[0]
        val delta = rootDelta(model, c, first)
        if (dragging) {
            model.update(model.transform.copy(offset = model.transform.offset + delta))
        } else {
            travel += delta
            dragging = travel.getDistance() * model.canvasScale > slop
            if (dragging) model.update(model.transform.copy(offset = model.transform.offset + travel))
        }
        changed = changed || dragging
        // 두 손가락을 쓰지 않으면 다른 손가락은 그대로 두어 캔버스가 넘겨받아 확대할 수 있게 한다.
        if (pinch) event.changes.forEach { it.consume() } else first.consume()
    }
}

private fun pinchStep(model: TransformBoxModel, c: LayoutCoordinates?, a: PointerInputChange, b: PointerInputChange): Boolean {
    val a0 = model.toRoot(c, a.previousPosition) ?: return false
    val b0 = model.toRoot(c, b.previousPosition) ?: return false
    val a1 = model.toRoot(c, a.position) ?: return false
    val b1 = model.toRoot(c, b.position) ?: return false
    model.pinch(a0, b0, a1, b1)
    return true
}

/** 지난 이벤트부터 손가락이 부모 좌표로 움직인 거리. 상자가 손가락을 따라 움직여도 두 위치를 같은 좌표계로 바꿔 빼므로 어긋나지 않는다. */
private fun rootDelta(model: TransformBoxModel, c: LayoutCoordinates?, change: PointerInputChange): Offset {
    val now = model.toRoot(c, change.position) ?: return Offset.Zero
    val before = model.toRoot(c, change.previousPosition) ?: return Offset.Zero
    return now - before
}

/**
 * 크기, 변, 회전 손잡이. 비율을 지키는 크기 손잡이는 가운데에서 손가락까지 거리의 비율로 키우고, [KResizeMode.Free]의 크기와 변 손잡이는
 * 맞은편을 제자리에 둔 채 늘이며, 회전 손잡이는 가운데를 도는 각도만큼 돌린다. [dir]은 손잡이 쪽 방향(항목 안 좌표)이다.
 */
internal suspend fun PointerInputScope.transformHandleGestures(
    model: TransformBoxModel,
    spot: HandleSpot,
    dir: Offset,
    free: Boolean,
    coords: () -> LayoutCoordinates?,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        down.consume()
        val start = model.toRoot(coords(), down.position) ?: return@awaitEachGesture
        val gesture = model.began()
        model.active = spot
        val drag = HandleDrag(model, spot, dir, free, start)
        var active = true
        try {
            while (active) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                active = !gesture.cancelled && change != null && change.pressed
                if (active && change != null) {
                    model.toRoot(coords(), change.position)?.let(drag::moveTo)
                    change.consume()
                }
            }
        } finally {
            model.ended(gesture, drag.changed)
        }
    }
}

/** 손잡이 끌기 한 번. 잡은 순간의 변환을 기준으로 손가락 자리(부모 좌표)마다 새 변환을 만든다. */
private class HandleDrag(
    private val model: TransformBoxModel,
    private val spot: HandleSpot,
    private val dir: Offset,
    free: Boolean,
    start: Offset,
) {
    private val from = model.transform
    private val reach = (start - from.offset).getDistance().coerceAtLeast(MIN_PINCH_SPAN)
    private val startAngle = degreesOf(start - from.offset)
    private val grab = model.handlePoint(from, dir) - start
    private val stretch = spot.isEdge || (free && spot == HandleSpot.Resize)
    private var snapped: Float? = null
    var changed = false
        private set

    fun moveTo(p: Offset) {
        changed = true
        when {
            stretch -> model.stretch(from, dir, p, grab)

            spot == HandleSpot.Resize -> model.update(model.scaledBy(from, (p - from.offset).getDistance() / reach))

            else -> {
                val raw = from.rotation + transformDegrees(degreesOf(p - from.offset) - startAngle)
                val snap = if (model.snapRotation) snapTarget(raw) else null
                if (snap != null && snap != snapped) model.haptics?.performHapticFeedback(HapticFeedbackType.SegmentTick)
                snapped = snap
                model.update(model.transform.copy(rotation = snap ?: raw))
            }
        }
    }
}

/** 지우기와 복제 손잡이. 누른 채 손잡이 밖으로 나가거나 캔버스가 넘겨받으면 취소한다. */
internal suspend fun PointerInputScope.transformTapGestures(model: TransformBoxModel, onTap: () -> Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        down.consume()
        val gesture = TransformGesture(model.canvas)
        gesture.child = gesture.canvas?.childGestures?.begin { gesture.cancelled = true }
        try {
            val up = waitForUpOrCancellation()
            if (up != null && !gesture.cancelled) {
                up.consume()
                onTap()
            }
        } finally {
            gesture.child?.let { gesture.canvas?.childGestures?.end(it) }
        }
    }
}

/** [raw]가 90도 배수에 가까우면 그 각도. 아니면 null이다. */
internal fun snapTarget(raw: Float): Float? {
    val nearest = (raw / QUARTER_TURN).roundToInt() * QUARTER_TURN
    return if (abs(transformDegrees(raw - nearest)) <= SNAP_DEGREES) transformDegrees(nearest) else null
}

private fun degreesOf(v: Offset): Float = Math.toDegrees(atan2(v.y, v.x).toDouble()).toFloat()

internal fun rotate(v: Offset, degrees: Float): Offset {
    val r = Math.toRadians(degrees.toDouble())
    val c = cos(r).toFloat()
    val s = sin(r).toFloat()
    return Offset(v.x * c - v.y * s, v.x * s + v.y * c)
}

private fun Offset.isFiniteOffset(): Boolean = x.isFinite() && y.isFinite()

internal const val DEFAULT_MIN_SCALE = 0.1f
internal const val DEFAULT_MAX_SCALE = 10f
private const val MIN_CANVAS_SCALE = 0.01f
private const val MIN_PINCH_SPAN = 1f
private const val QUARTER_TURN = 90f
private const val SNAP_DEGREES = 4f

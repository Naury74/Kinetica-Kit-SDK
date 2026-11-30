package com.naury.kinetica.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.layout.LayoutCoordinates
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** [KTransformBox]의 최신 값과 콜백. 끄는 도중에도 호스트가 다시 구성하기 전에 다음 이벤트가 새 값에서 이어지도록 값을 바로 바꿔 둔다. */
internal class TransformBoxModel {
    var transform by mutableStateOf(KTransform())
    var onTransform: (KTransform) -> Unit = {}
    var onFinished: (() -> Unit)? = null
    var onSelect: (() -> Unit)? = null
    var selected = false
    var minScale = DEFAULT_MIN_SCALE
    var maxScale = DEFAULT_MAX_SCALE
    var snapRotation = true
    var canvas: KZoomCanvasState? = null
    var fixedCanvasScale = Float.NaN
    var haptics: HapticFeedback? = null
    var deleteAction: (() -> Unit)? = null
    var duplicateAction: (() -> Unit)? = null

    /** 부모 좌표 공간. [KTransform.offset]이 이 좌표다. */
    var root: LayoutCoordinates? = null

    /** 끄는 손잡이. 화면에 그 손잡이를 강조한다. */
    var active by mutableStateOf<HandleSpot?>(null)

    /** 화면 px 대 이 상자 px 비율. 손잡이와 선을 이 값으로 나눠 확대해도 화면 크기를 지킨다. */
    val canvasScale: Float
        get() = (if (fixedCanvasScale.isNaN()) canvas?.canvasScale ?: 1f else fixedCanvasScale).coerceAtLeast(MIN_CANVAS_SCALE)

    fun update(next: KTransform) {
        val t = KTransform(
            if (next.offset.isFiniteOffset()) next.offset else transform.offset,
            (if (next.scale.isFinite()) next.scale else transform.scale).coerceIn(minScale, maxScale),
            transformDegrees(next.rotation),
        )
        if (t == transform) return
        transform = t
        onTransform(t)
    }

    fun began() {
        canvas?.childGestureStarted()
        if (!selected) onSelect?.invoke()
    }

    fun ended(changed: Boolean) {
        canvas?.childGestureEnded()
        active = null
        if (changed) onFinished?.invoke()
    }

    /** [coords] 안 [local] 지점의 부모 좌표. 떼어진 노드면 null이다. */
    fun toRoot(coords: LayoutCoordinates?, local: Offset): Offset? {
        val r = root ?: return null
        if (coords == null || !coords.isAttached || !r.isAttached) return null
        return r.localPositionOf(coords, local)
    }

    /** 키보드와 TalkBack 한 걸음. [screenStep]은 화면 px다. */
    fun nudge(direction: Offset, screenStep: Float): Boolean {
        update(transform.copy(offset = transform.offset + direction * (screenStep / canvasScale)))
        onFinished?.invoke()
        return true
    }

    fun scaleStep(factor: Float): Boolean {
        update(transform.copy(scale = transform.scale * factor))
        onFinished?.invoke()
        return true
    }

    fun rotateStep(degrees: Float): Boolean {
        update(transform.copy(rotation = transform.rotation + degrees))
        onFinished?.invoke()
        return true
    }

    /** 두 손가락이 [a0], [b0]에서 [a1], [b1]로 갔을 때(부모 좌표) 그 가운데를 축으로 옮기고 키우고 돌린다. */
    fun pinch(a0: Offset, b0: Offset, a1: Offset, b1: Offset) {
        val c0 = (a0 + b0) / 2f
        val c1 = (a1 + b1) / 2f
        val d0 = (b0 - a0).getDistance()
        val d1 = (b1 - a1).getDistance()
        val t = transform
        val zoom = if (d0 > MIN_PINCH_SPAN) d1 / d0 else 1f
        val s = (t.scale * zoom).coerceIn(minScale, maxScale)
        val k = s / t.scale
        val turn = if (d0 > MIN_PINCH_SPAN && d1 > MIN_PINCH_SPAN) degreesOf(b1 - a1) - degreesOf(b0 - a0) else 0f
        val spin = transformDegrees(turn)
        update(KTransform(c1 + rotate(t.offset - c0, spin) * k, s, t.rotation + spin))
    }
}

/** 손잡이 자리. 시작과 끝은 레이아웃 방향을 따른다. */
internal enum class HandleSpot { Delete, Rotate, Resize, Duplicate }

/** 몸체: 한 손가락은 옮기기, 두 손가락은 크기와 회전. 선택되지 않았으면 누르는 순간 선택을 알린다. */
internal suspend fun PointerInputScope.transformBodyGestures(model: TransformBoxModel, coords: () -> LayoutCoordinates?, pinch: Boolean) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        down.consume()
        model.began()
        var changed = false
        var dragging = false
        var travel = Offset.Zero
        try {
            while (true) {
                val event = awaitPointerEvent()
                val pressed = event.changes.filter { it.pressed }.sortedBy { it.id.value }
                if (pressed.isEmpty()) break
                val c = coords()
                if (pinch && pressed.size >= 2) {
                    dragging = true
                    changed = pinchStep(model, c, pressed[0], pressed[1]) || changed
                } else {
                    val delta = rootDelta(model, c, pressed[0])
                    if (!dragging) {
                        travel += delta
                        dragging = travel.getDistance() * model.canvasScale > viewConfiguration.touchSlop
                        if (dragging) model.update(model.transform.copy(offset = model.transform.offset + travel))
                    } else {
                        model.update(model.transform.copy(offset = model.transform.offset + delta))
                    }
                    changed = changed || dragging
                }
                event.changes.forEach { it.consume() }
            }
        } finally {
            model.ended(changed)
        }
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

/** 크기와 회전 손잡이. 가운데에서 손가락까지 거리의 비율로 키우고, 가운데를 도는 각도만큼 돌린다. */
internal suspend fun PointerInputScope.transformHandleGestures(
    model: TransformBoxModel,
    spot: HandleSpot,
    coords: () -> LayoutCoordinates?,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        down.consume()
        val start = model.toRoot(coords(), down.position) ?: return@awaitEachGesture
        model.began()
        model.active = spot
        val from = model.transform
        val reach = (start - from.offset).getDistance().coerceAtLeast(MIN_PINCH_SPAN)
        val startAngle = degreesOf(start - from.offset)
        var changed = false
        var snapped: Float? = null
        try {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null || !change.pressed) break
                val p = model.toRoot(coords(), change.position)
                if (p != null) {
                    if (spot == HandleSpot.Resize) {
                        model.update(model.transform.copy(scale = from.scale * (p - from.offset).getDistance() / reach))
                    } else {
                        val raw = from.rotation + transformDegrees(degreesOf(p - from.offset) - startAngle)
                        val snap = if (model.snapRotation) snapTarget(raw) else null
                        if (snap != null && snap != snapped) model.haptics?.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        snapped = snap
                        model.update(model.transform.copy(rotation = snap ?: raw))
                    }
                    changed = true
                }
                change.consume()
            }
        } finally {
            model.ended(changed)
        }
    }
}

/** 지우기와 복제 손잡이. 누른 채 손잡이 밖으로 나가면 취소한다. */
internal suspend fun PointerInputScope.transformTapGestures(model: TransformBoxModel, onTap: () -> Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        down.consume()
        model.canvas?.childGestureStarted()
        try {
            val up = waitForUpOrCancellation()
            if (up != null) {
                up.consume()
                onTap()
            }
        } finally {
            model.canvas?.childGestureEnded()
        }
    }
}

/** [raw]가 90도 배수에 가까우면 그 각도. 아니면 null이다. */
internal fun snapTarget(raw: Float): Float? {
    val nearest = (raw / QUARTER_TURN).roundToInt() * QUARTER_TURN
    return if (abs(transformDegrees(raw - nearest)) <= SNAP_DEGREES) transformDegrees(nearest) else null
}

private fun degreesOf(v: Offset): Float = Math.toDegrees(atan2(v.y, v.x).toDouble()).toFloat()

private fun rotate(v: Offset, degrees: Float): Offset {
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

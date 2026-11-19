package com.naury.kinetica.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.drag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 손잡이를 잡으면 틀 크기를, 그 밖을 잡으면 이미지 이동과 확대를 다룬다. 손길이 어떻게 끝나든(탭, 다른 손길, [enabled]가 꺼지거나
 * 키가 바뀌어 이 코루틴이 취소돼도) 끄는 표시를 끄고 상자를 원본 안으로 맞춘 뒤 틀을 화면에 맞춘다.
 */
internal suspend fun PointerInputScope.cropPointer(state: KCropState, view: CropViewport, scope: CoroutineScope) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        // 놓은 뒤 움직이던 애니메이션은 그 자리에서 멈추고 이어 잡는다. 멈춘 정착은 이번 손길 끝에서 다시 한다.
        view.job?.cancel(CropGrabbed())
        val place = view.placement(state.box)
        val frame = view.frame(state.box, place)
        val handle = hitHandle(frame, down.position, view.touch)
        try {
            if (handle != null) {
                resizeFrame(state, view, down, CropGrab(handle, place, frame))
            } else {
                // 커지던 틀을 멈춘 채 두면 확대해도 화면 배율이 그대로라, 커지기를 이어 가며 이미지를 다룬다.
                if (view.held != null) releaseFrame(state, view, scope)
                moveImage(state, view, down)
            }
        } finally {
            view.dragging = false
            if (handle != null) {
                state.commit(state.box)
                releaseFrame(state, view, scope)
            } else {
                settleBox(state, view, scope)
            }
        }
    }
}

private class CropGrab(val handle: CropHandle, val place: CropPlacement, val frame: Rect)

private suspend fun AwaitPointerEventScope.resizeFrame(state: KCropState, view: CropViewport, down: PointerInputChange, grab: CropGrab) {
    down.consume()
    view.held = grab.place
    view.dragging = true
    val start = state.box
    val axes = state.axes
    val ratio = state.ratio
    val scale = grab.place.scale
    val limits = CropDragLimits(view.area, ratio, max(view.minFrame, state.minSide * scale))
    fun boxOf(r: Rect): CropBox {
        val c = start.center + axes.inverse((r.center - grab.frame.center) / scale)
        return CropBox(c.x, c.y, r.width / scale, r.height / scale)
    }
    var total = Offset.Zero
    drag(down.id) { change ->
        total += change.positionChange()
        change.consume()
        val candidate = cropDragFrame(grab.frame, grab.handle, total, limits)
        val next = coveredFrame(grab.frame, candidate) { cropCovers(boxOf(it), axes, state.image) }
        state.show(boxOf(next))
        view.held = CropPlacement(scale, next.center)
    }
}

/** [from]에서 [to]로 가는 길에서 [covers]를 지키는 가장 먼 틀. [from]부터 어긋나 있으면 [to]를 그대로 쓴다. */
internal fun coveredFrame(from: Rect, to: Rect, covers: (Rect) -> Boolean): Rect {
    if (covers(to) || !covers(from)) return to
    var lo = 0f
    var hi = 1f
    repeat(COVER_SEARCH_STEPS) {
        val mid = (lo + hi) / 2
        if (covers(lerpRect(from, to, mid))) lo = mid else hi = mid
    }
    return lerpRect(from, to, lo)
}

/** 이미지를 옮기고 확대한다. 마지막 손가락을 떼거나 다른 손길이 가져가면 끝난다. */
private suspend fun AwaitPointerEventScope.moveImage(state: KCropState, view: CropViewport, down: PointerInputChange) {
    val pinch = CropPinch(state.box, viewConfiguration.touchSlop)
    do {
        val event = awaitPointerEvent()
        if (event.changes.any { it.isConsumed && it.id != down.id }) break
        if (pinch.follow(event, state, view)) view.dragging = true
    } while (event.changes.any { it.pressed })
}

/** 한 번의 이동·확대 손길. 터치 슬롭을 넘은 뒤부터 [raw] 상자를 바꾸고, 원본 밖으로 나간 만큼은 고무줄처럼 덜 보여 준다. */
private class CropPinch(var raw: CropBox, val slop: Float) {
    var moving = false
    private var pan = Offset.Zero
    private var zoomed = 1f

    /** 이벤트 하나를 반영하고 이번에 움직이기 시작했으면 true를 돌려준다. */
    fun follow(event: PointerEvent, state: KCropState, view: CropViewport): Boolean {
        val zoom = event.calculateZoom()
        val move = event.calculatePan()
        var started = false
        if (!moving) {
            pan += move
            zoomed *= zoom
            moving = pan.getDistance() > slop || abs(1f - zoomed) * event.calculateCentroidSize(useCurrent = false) > slop
            started = moving
        }
        // 마지막 손가락을 뗀 이벤트에는 중심이 없다.
        val focal = event.calculateCentroid(useCurrent = true)
        if (!moving || !focal.isSpecified) return started
        val place = view.placement(state.box)
        raw = transformedBox(raw, state.axes, place, CropMotion(focal, move, zoom), state.minSide)
        state.show(rubberBox(raw, state.axes, state.image))
        event.changes.forEach { if (it.positionChanged()) it.consume() }
        return started
    }
}

/** 한 프레임의 손가락 움직임. [focal]은 화면 좌표의 두 손가락 가운데, [pan]은 이동, [zoom]은 확대 배율이다. */
internal class CropMotion(val focal: Offset, val pan: Offset, val zoom: Float)

/**
 * [motion]만큼 이미지를 옮기고 확대한 상자. 확대하면 상자가 그만큼 작아지고, [motion]의 focal 아래 원본 점은 그 자리에 남는다.
 * 상자 짧은 변이 [minSide]보다 작아지도록은 확대하지 않는다.
 */
internal fun transformedBox(box: CropBox, axes: CropAxes, place: CropPlacement, motion: CropMotion, minSide: Float): CropBox {
    val side = min(box.width, box.height)
    val zoom = if (motion.zoom > 1f) min(motion.zoom, max(1f, side / minSide)) else motion.zoom
    val s = place.scale
    val toFocal = motion.focal - place.center
    val anchor = box.center + axes.inverse(toFocal / s)
    val next = s * zoom
    val c = anchor - axes.inverse(toFocal / next) - axes.inverse(motion.pan / next)
    return CropBox(c.x, c.y, box.width / zoom, box.height / zoom)
}

/** 틀을 놓은 뒤 화면에 맞게 다시 커지게 한다. 다른 손길로 멈추면 그 자리 배치를 남겨 이어 잡는다. */
internal fun releaseFrame(state: KCropState, view: CropViewport, scope: CoroutineScope) {
    val from = view.held ?: return
    view.job?.cancel()
    if (view.reduced || !scope.isActive) {
        view.held = null
        return
    }
    view.job = scope.launch {
        animate(0f, 1f, animationSpec = spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)) { t, _ ->
            val to = view.fit(state.box)
            view.held = CropPlacement(from.scale + (to.scale - from.scale) * t, from.center + (to.center - from.center) * t)
        }
        view.held = null
    }
}

/**
 * 끄는 동안 원본 밖으로 나간 상자를 손을 뗀 뒤 안으로 되돌린다. 틀이 고정돼 있었으면 이어서 화면에 맞춘다.
 * 탭처럼 상자가 이미 원본 안이면 맞추지 않아 미세 회전 전 상자를 지우지 않는다.
 */
internal fun settleBox(state: KCropState, view: CropViewport, scope: CoroutineScope) {
    view.job?.cancel()
    val from = state.box
    val to = cropFitInside(from, state.axes, state.image)
    if (from == to) {
        releaseFrame(state, view, scope)
        return
    }
    if (view.reduced || !scope.isActive) {
        state.commit(to)
        releaseFrame(state, view, scope)
        return
    }
    val job = scope.launch {
        animate(0f, 1f, animationSpec = spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)) { t, _ ->
            state.show(lerpBox(from, to, t))
        }
        state.commit(to)
        view.job = null
        releaseFrame(state, view, scope)
    }
    // 화면이 사라져 범위가 닫히며 멈춰도 상태는 남으므로 목표로 맞춰 둔다. 다시 잡아 멈춘 것은 그 손길 끝에서 다시 정착한다.
    job.invokeOnCompletion { cause -> if (cause != null && cause !is CropGrabbed) state.commit(to) }
    view.job = job
}

/** 손으로 다시 잡아 멈춘 애니메이션. 이렇게 멈춘 정착은 목표로 건너뛰지 않는다. */
private class CropGrabbed : CancellationException("다시 잡음")

internal fun lerpBox(from: CropBox, to: CropBox, t: Float): CropBox = CropBox(
    from.cx + (to.cx - from.cx) * t,
    from.cy + (to.cy - from.cy) * t,
    from.width + (to.width - from.width) * t,
    from.height + (to.height - from.height) * t,
)

/** 끄는 동안 보일 상자. 원본 밖으로 나간 만큼을 [CROP_RUBBER]배로 줄여 고무줄처럼 버티게 한다. */
internal fun rubberBox(raw: CropBox, axes: CropAxes, image: Size): CropBox = lerpBox(cropFitInside(raw, axes, image), raw, CROP_RUBBER)

internal const val CROP_RUBBER = 0.35f
private const val COVER_SEARCH_STEPS = 14

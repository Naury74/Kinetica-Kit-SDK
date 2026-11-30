package com.naury.kinetica.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified

/** [content]를 [viewport] 안 [padding] 여백 안쪽에 꼭 맞추는 비율. 크기를 모르면 1이다. */
internal fun zoomFitScale(content: Size, viewport: Size, padding: Float): Float {
    val w = viewport.width - padding * 2
    val h = viewport.height - padding * 2
    if (content.isEmpty() || w <= 0f || h <= 0f) return 1f
    return minOf(w / content.width, h / content.height)
}

/** 내용 지점 [center]가 화면 가운데에 오도록 [total]배로 그릴 때 내용 왼쪽 위의 화면 좌표. */
internal fun zoomOffset(viewport: Size, center: Offset, total: Float): Offset =
    Offset(viewport.width / 2f - center.x * total, viewport.height / 2f - center.y * total)

/** 확대한 내용이 화면보다 크면 가장자리가 여백 안쪽까지만 들어오게, 작으면 그 축 가운데에 두도록 [c]를 맞춘다. */
internal fun KZoomCanvasState.clampCenter(s: Float, c: Offset): Offset {
    val total = zoomFitScale(contentSize, viewportSize, fitPadding) * s
    if (total <= 0f) return c
    return Offset(
        clampAxis(c.x, contentSize.width, viewportSize.width, total, fitPadding),
        clampAxis(c.y, contentSize.height, viewportSize.height, total, fitPadding),
    )
}

/** [anchor](내용 좌표)가 화면 [screen] 자리에 오게 하는 [s]배일 때의 가운데. */
internal fun KZoomCanvasState.centerKeeping(anchor: Offset, screen: Offset, s: Float): Offset {
    val total = fitScale * s
    val vc = Offset(viewportSize.width / 2f, viewportSize.height / 2f)
    return anchor - (screen - vc) / total
}

/** 화면 좌표 [delta]만큼 옮길 자리가 남아 있는지. */
internal fun KZoomCanvasState.canPan(delta: Offset): Boolean {
    val s = canvasScale
    if (s <= 0f) return false
    val next = clampCenter(scale, resolvedCenter - delta / s)
    return (next - resolvedCenter).getDistance() * s > PAN_EPSILON
}

/** 화면 크기가 바뀐 뒤 가운데가 범위를 벗어났으면 맞춘다. */
internal fun KZoomCanvasState.clampToBounds() {
    val c = center
    if (!c.isSpecified) return
    val clamped = clampCenter(scale, c)
    if (clamped != c) center = clamped
}

private fun clampAxis(c: Float, content: Float, viewport: Float, total: Float, padding: Float): Float {
    val scaled = content * total
    if (scaled + padding * 2 <= viewport + AXIS_EPSILON) return content / 2f
    // 내용 왼쪽 위가 놓일 수 있는 화면 자리는 viewport - padding - scaled 부터 padding 까지다.
    val offset = (viewport / 2f - c * total).coerceIn(viewport - padding - scaled, padding)
    return (viewport / 2f - offset) / total
}

private const val PAN_EPSILON = 0.5f
private const val AXIS_EPSILON = 0.5f

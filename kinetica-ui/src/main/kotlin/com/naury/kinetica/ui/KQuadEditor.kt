package com.naury.kinetica.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * 찍은 문서의 네 꼭짓점을 손으로 맞추는 편집기. [image]를 가운데 맞춰 그리고 그 위에 [quad]를 테두리와 손잡이로 보여 준다.
 * 손잡이를 끄는 동안 손가락 위에 돋보기를 띄워 꼭짓점 아래를 확대해 보여 준다. 꼭짓점은 이미지 밖으로 나가지 않고, 볼록한 사각형을
 * 꼬이거나 오목하게 만드는 움직임은 받지 않는다. 처음 받은 [quad]가 이미 꼬였거나 오목하면 바로잡을 수 있도록 어떤 움직임이든 받고,
 * 볼록해진 뒤부터 다시 막는다. 손잡이 자리는 시스템 제스처에서 빼서 화면 가장자리에서 끌어도 뒤로 가기가 되지 않는다.
 *
 * [KZoomCanvas] 안에 두면 캔버스 배율을 읽어 손잡이, 선 굵기, 잡는 자리, 돋보기를 확대와 상관없이 화면에서 같은 크기로 지키고,
 * 돋보기는 화면에 보이는 곳 안에 띄운다. 꼭짓점을 끄는 동안 캔버스가 옮기거나 확대하지 않게 손을 잡고, 캔버스가 두 번째 손가락으로
 * 넘겨받으면 끌기를 끝낸다.
 *
 * 꼭짓점마다 따로 초점을 받으므로 키보드는 Tab으로 꼭짓점을 고르고 방향키로 옮기며, TalkBack은 꼭짓점마다 옮기기 동작을 쓴다.
 *
 * @param image 찍은 사진. 본래 크기 비율대로 가운데 맞춰 그린다. 본래 크기가 없으면 편집기 전체에 늘여 그린다.
 * @param quad 꼭짓점. [image]를 0..1로 정규화한 좌표다.
 * @param onQuadChange 끄는 동안과 키보드, TalkBack으로 옮길 때마다 새 꼭짓점을 받는다.
 * @param onQuadChangeFinished 손을 떼거나 키보드, TalkBack으로 한 번 옮긴 뒤 불린다.
 * @param enabled false면 손잡이를 옮길 수 없다.
 * @param color 테두리와 손잡이 색
 * @param magnifier false면 돋보기를 띄우지 않는다.
 * @param contentPadding 이미지 둘레 여백. 가장자리 꼭짓점 손잡이를 잡을 자리다. 음수면 0으로 본다.
 */
@Composable
public fun KQuadEditor(
    image: Painter,
    quad: KQuad,
    onQuadChange: (KQuad) -> Unit,
    modifier: Modifier = Modifier,
    onQuadChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
    color: Color = KineticaTheme.colors.accent,
    magnifier: Boolean = true,
    contentPadding: Dp = 24.dp,
) {
    val density = LocalDensity.current
    val editor = remember { QuadEditorModel() }
    editor.quad = quad
    editor.onChange = onQuadChange
    editor.onFinished = onQuadChangeFinished
    editor.padding = with(density) { contentPadding.coerceAtLeast(0.dp).toPx() }
    editor.intrinsic = image.intrinsicSize
    editor.canvas = LocalZoomCanvasState.current
    val latestImage by rememberUpdatedState(image)
    val look = QuadLook(color, magnifier)
    Box(
        modifier
            .onSizeChanged { editor.size = Size(it.width.toFloat(), it.height.toFloat()) }
            .onPlaced { editor.coords = it }
            .then(if (enabled) Modifier.pointerInput(editor) { quadGestures(editor, HANDLE_REACH.toPx()) } else Modifier)
            .drawBehind { drawQuadEditor(editor, latestImage, look) },
        // 꼭짓점은 화면 좌표로 그리므로 RTL에서도 초점 자리를 뒤집지 않는다.
        contentAlignment = AbsoluteAlignment.TopLeft,
    ) {
        val names = cornerNames()
        val moves = moveLabels()
        for (index in 0 until CORNERS) {
            CornerHandle(editor, index, names[index], moves, enabled)
        }
    }
}

/** 꼭짓점 하나의 초점 자리. 그림은 편집기가 그리고, 이 상자는 키보드 초점, TalkBack 동작, 시스템 제스처 제외만 맡는다. */
@Composable
private fun CornerHandle(editor: QuadEditorModel, index: Int, name: String, moves: List<String>, enabled: Boolean) {
    val point = editor.quad.corners[index]
    val state = "${(point.x * PERCENT).roundToInt()}%, ${(point.y * PERCENT).roundToInt()}%"
    Box(
        Modifier
            .absoluteOffset {
                val p = mapNormalized(editor.quad.corners[index], editor.content())
                val reach = HANDLE_REACH.toPx() / editor.canvasScale
                IntOffset((p.x - reach).roundToInt(), (p.y - reach).roundToInt())
            }
            .layout { measurable, _ ->
                val side = (HANDLE_REACH.toPx() * 2f / editor.canvasScale).roundToInt().coerceAtLeast(1)
                val placeable = measurable.measure(Constraints.fixed(side, side))
                layout(side, side) { placeable.place(0, 0) }
            }
            .systemGestureExclusion()
            // focusable을 clearAndSetSemantics 뒤에 두면 포커스 요청 동작까지 지워진다.
            .focusable(enabled)
            .onKeyEvent { event ->
                val direction = if (enabled && event.type == KeyEventType.KeyDown) quadKey(event.key) else null
                direction != null && editor.nudge(index, direction)
            }
            .clearAndSetSemantics {
                contentDescription = name
                stateDescription = state
                if (enabled) {
                    customActions = moves.mapIndexed { i, label ->
                        CustomAccessibilityAction(label) { editor.nudge(index, KEY_DIRECTIONS[i]) }
                    }
                }
            },
    )
}

@Composable
private fun cornerNames(): List<String> = listOf(
    stringResource(R.string.kinetica_ui_quad_top_left),
    stringResource(R.string.kinetica_ui_quad_top_right),
    stringResource(R.string.kinetica_ui_quad_bottom_right),
    stringResource(R.string.kinetica_ui_quad_bottom_left),
)

@Composable
private fun moveLabels(): List<String> = listOf(
    stringResource(R.string.kinetica_ui_crop_move_up),
    stringResource(R.string.kinetica_ui_crop_move_down),
    stringResource(R.string.kinetica_ui_crop_move_left),
    stringResource(R.string.kinetica_ui_crop_move_right),
)

private fun quadKey(key: Key): Offset? = when (key) {
    Key.DirectionUp -> KEY_DIRECTIONS[0]
    Key.DirectionDown -> KEY_DIRECTIONS[1]
    Key.DirectionLeft -> KEY_DIRECTIONS[2]
    Key.DirectionRight -> KEY_DIRECTIONS[CORNER_RIGHT]
    else -> null
}

/** 편집기의 배치와 끄는 상태. 구성할 때마다 최신 꼭짓점과 콜백을 받는다. */
internal class QuadEditorModel {
    var quad: KQuad by mutableStateOf(KQuad.Full)
    var size by mutableStateOf(Size.Zero)
    var intrinsic: Size = Size.Unspecified
    var padding = 0f
    var onChange: (KQuad) -> Unit = {}
    var onFinished: (() -> Unit)? = null
    var canvas: KZoomCanvasState? = null
    var coords: LayoutCoordinates? = null

    /** 화면 px 대 편집기 px 비율. 캔버스 밖이면 1이다. */
    val canvasScale: Float get() = (canvas?.canvasScale ?: 1f).coerceAtLeast(MIN_CANVAS_SCALE)

    /** 끄는 꼭짓점 번호와 손가락 위치. 끌지 않으면 null이다. */
    var active by mutableStateOf<Int?>(null)
    var finger by mutableStateOf(Offset.Zero)

    /** 이미지가 그려지는 영역. 본래 비율대로 여백 안에 가운데 맞춘다. */
    fun content(): Rect {
        val area = Size((size.width - padding * 2).coerceAtLeast(1f), (size.height - padding * 2).coerceAtLeast(1f))
        val aspect = if (intrinsic.isSpecified && intrinsic.height > 0f) intrinsic.width / intrinsic.height else area.width / area.height
        val inner = scannerContentRect(area, aspect, KScannerScale.Fit)
        return inner.translate(padding, padding)
    }

    /**
     * [index] 꼭짓점을 정규화 좌표 [point]로 옮긴다. 볼록한 사각형이 꼬이거나 오목해지면 받지 않고 false를 돌려준다.
     * 지금 사각형이 이미 볼록하지 않으면 사용자가 바로잡을 수 있게 어떤 움직임이든 받는다.
     */
    fun move(index: Int, point: Offset): Boolean {
        val next = quad.withCorner(index, Offset(point.x.coerceIn(0f, 1f), point.y.coerceIn(0f, 1f)))
        if (next == quad) return false
        if (quad.isConvex && !next.isConvex) return false
        quad = next
        onChange(next)
        return true
    }

    fun nudge(index: Int, direction: Offset): Boolean {
        val moved = move(index, quad.corners[index] + direction * QUAD_KEY_STEP)
        if (moved) onFinished?.invoke()
        return true
    }

    fun nearest(position: Offset, reach: Float): Int? {
        val content = content()
        return quad.corners
            .mapIndexed { i, p -> i to (mapNormalized(p, content) - position).getDistance() }
            .filter { it.second <= reach }
            .minByOrNull { it.second }
            ?.first
    }
}

private suspend fun PointerInputScope.quadGestures(editor: QuadEditorModel, reach: Float) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val index = editor.nearest(down.position, reach / editor.canvasScale) ?: return@awaitEachGesture
        down.consume()
        val content = editor.content()
        // 손가락과 꼭짓점 사이 간격을 지켜 잡은 자리에서 꼭짓점이 튀지 않게 한다.
        val grabOffset = mapNormalized(editor.quad.corners[index], content) - down.position
        editor.active = index
        editor.finger = down.position
        val canvas = editor.canvas
        var cancelled = false
        val claim = canvas?.childGestures?.begin { cancelled = true }
        // enabled가 꺼지거나 편집기가 바뀌어 끄는 도중 취소돼도 돋보기를 닫고 끝을 알린다.
        try {
            var active = true
            while (active) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                active = !cancelled && change != null && change.pressed
                if (!active || change == null) continue
                if (change.positionChanged()) {
                    editor.finger = change.position
                    val target = change.position + grabOffset
                    editor.move(index, Offset((target.x - content.left) / content.width, (target.y - content.top) / content.height))
                }
                change.consume()
            }
        } finally {
            if (claim != null) canvas?.childGestures?.end(claim)
            editor.active = null
            editor.onFinished?.invoke()
        }
    }
}

private class QuadLook(val color: Color, val magnifier: Boolean)

/** 돋보기가 볼 곳. 사각형 꼭짓점(편집기 좌표), 끄는 꼭짓점, 손가락 위치, 돋보기를 띄울 수 있는 보이는 영역. */
private class LoupeSpot(val points: List<Offset>, val focus: Offset, val finger: Offset, val visible: Rect)

private fun DrawScope.drawQuadEditor(editor: QuadEditorModel, image: Painter, look: QuadLook) {
    val unit = 1f / editor.canvasScale
    val content = editor.content()
    drawImageIn(image, content)
    val points = editor.quad.corners.map { mapNormalized(it, content) }
    val outline = quadPath(points)
    // 사각형 밖 이미지를 어둡게 덮어 남길 부분이 드러나게 한다.
    clipPath(outline, ClipOp.Difference) { drawRect(Color.Black.copy(alpha = OUTSIDE_DIM), content.topLeft, content.size) }
    drawPath(outline, look.color, style = Stroke(EDGE_LINE.toPx() * unit, join = StrokeJoin.Round))
    points.forEachIndexed { i, p -> drawKnob(p, look.color, editor.active == i, unit) }
    val active = editor.active
    if (look.magnifier && active != null) {
        val bounds = Rect(Offset.Zero, size)
        val visible = editor.canvas?.visibleRectIn(editor.coords)?.intersect(bounds)?.takeIf { !it.isEmpty } ?: bounds
        drawLoupe(image, content, LoupeSpot(points, points[active], editor.finger, visible), look.color, unit)
    }
}

private fun DrawScope.drawImageIn(image: Painter, content: Rect) {
    translate(content.left, content.top) { with(image) { draw(content.size) } }
}

private fun quadPath(points: List<Offset>): Path = Path().apply {
    moveTo(points[0].x, points[0].y)
    for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
    close()
}

private fun DrawScope.drawKnob(center: Offset, color: Color, active: Boolean, unit: Float) {
    val r = (if (active) KNOB_ACTIVE else KNOB).toPx() * unit
    drawCircle(Color.White, r, center)
    drawCircle(color, r - KNOB_RING.toPx() * unit, center)
}

/**
 * 손가락 위에 띄우는 돋보기. 꼭짓점 아래를 [LOUPE_ZOOM]배로 확대하고 가운데에 십자선을 긋는다. 위쪽에 자리가 없으면 아래에 띄운다.
 * 길이는 [unit](캔버스 배율의 역수)을 곱해 화면에서 같은 크기로 보인다.
 */
private fun DrawScope.drawLoupe(image: Painter, content: Rect, spot: LoupeSpot, color: Color, unit: Float) {
    val points = spot.points
    val finger = spot.finger
    val area = spot.visible
    val radius = LOUPE_RADIUS.toPx() * unit
    val lift = LOUPE_LIFT.toPx() * unit
    val above = finger.y - lift
    val x = if (area.width > radius * 2) finger.x.coerceIn(area.left + radius, area.right - radius) else finger.x
    val center = Offset(x, if (above - radius >= area.top) above else finger.y + lift)
    val focus = spot.focus
    val circle = Path().apply { addOval(Rect(center, radius)) }
    clipPath(circle) {
        drawCircle(Color.Black, radius, center)
        withTransform({
            translate(center.x - focus.x * LOUPE_ZOOM, center.y - focus.y * LOUPE_ZOOM)
            scale(LOUPE_ZOOM, LOUPE_ZOOM, Offset.Zero)
        }) {
            drawImageIn(image, content)
            drawPath(quadPath(points), color, style = Stroke(EDGE_LINE.toPx() * unit / LOUPE_ZOOM))
        }
        val arm = CROSS_ARM.toPx() * unit
        val line = CROSS_LINE.toPx() * unit
        drawLine(color, Offset(center.x - arm, center.y), Offset(center.x + arm, center.y), line)
        drawLine(color, Offset(center.x, center.y - arm), Offset(center.x, center.y + arm), line)
    }
    drawCircle(Color.White, radius, center, style = Stroke(LOUPE_RING.toPx() * unit))
}

private const val CORNERS = 4
private const val CORNER_RIGHT = 3
private const val PERCENT = 100f
private const val QUAD_KEY_STEP = 0.01f
private const val OUTSIDE_DIM = 0.45f
private const val LOUPE_ZOOM = 2f
private const val MIN_CANVAS_SCALE = 0.01f
private val KEY_DIRECTIONS = listOf(Offset(0f, -1f), Offset(0f, 1f), Offset(-1f, 0f), Offset(1f, 0f))
private val HANDLE_REACH = 24.dp
private val EDGE_LINE = 2.dp
private val KNOB = 9.dp
private val KNOB_ACTIVE = 12.dp
private val KNOB_RING = 2.5.dp
private val LOUPE_RADIUS = 52.dp
private val LOUPE_LIFT = 84.dp
private val LOUPE_RING = 3.dp
private val CROSS_ARM = 10.dp
private val CROSS_LINE = 1.5.dp

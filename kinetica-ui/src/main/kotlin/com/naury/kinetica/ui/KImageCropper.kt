package com.naury.kinetica.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job

/**
 * 이미지 자르기 화면. 틀의 꼭짓점과 변 손잡이를 끌어 영역을 바꾸고, 틀 안이나 밖을 끌어 이미지를 옮기며, 두 손가락으로 확대한다.
 * 이미지는 늘 틀을 다 덮는다. 끄는 동안에는 고무줄처럼 조금 넘어가다 손을 떼면 용수철처럼 돌아오고, 틀 크기를 바꾼 뒤에는 틀이 다시
 * 화면에 꽉 차게 커진다('애니메이션 삭제'면 바로 바뀐다). 끄는 동안 3분할 격자가 진해지고 틀 밖은 어둡게 덮는다.
 * 틀 양옆 손잡이 자리는 시스템 제스처에서 빼서, 화면 가장자리 손잡이를 끌어도 뒤로 가기가 먼저 반응하지 않는다.
 *
 * 비율, 90° 회전, 미세 회전, 뒤집기는 [state]로 바꾸거나 [KCropControls]를 함께 둔다. 키보드 방향키로 영역을 옮기고 +, - 키로 확대·축소하며,
 * TalkBack은 같은 일을 사용자 정의 동작으로 한다. 결과는 [KCropState.result]이고 비트맵은 [cropTo]로 자른다.
 *
 * ```kotlin
 * val crop = rememberKCropState(IntSize(photo.width, photo.height))
 * KImageCropper(crop, photo, Modifier.fillMaxWidth().weight(1f))
 * KCropControls(crop)
 * ```
 *
 * @param image 그릴 이미지. [KCropState.imageSize] 크기로 늘여 그리므로 비율이 같아야 한다.
 * @param enabled false면 손, 키보드, TalkBack으로 바꿀 수 없다. 틀은 그대로 그린다.
 * @param guidelines false면 3분할 격자를 그리지 않는다.
 * @param frameColor 틀, 손잡이, 격자 색
 * @param scrimColor 틀 밖을 덮는 색
 * @param contentPadding 틀이 화면에 꽉 찰 때 가장자리와 띄우는 간격. 손잡이를 잡을 자리다. 음수면 0으로 본다.
 * @param contentDescription TalkBack이 읽는 이름. null이면 기본 이름("자르기 영역")이다.
 */
@Composable
public fun KImageCropper(
    state: KCropState,
    image: Painter,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    guidelines: Boolean = true,
    frameColor: Color = Color.White,
    scrimColor: Color = Color.Black.copy(alpha = SCRIM_ALPHA),
    contentPadding: Dp = 24.dp,
    contentDescription: String? = null,
) {
    val density = LocalDensity.current
    val view = remember(state) { CropViewport() }
    view.padding = with(density) { contentPadding.coerceAtLeast(0.dp).toPx() }
    view.touch = with(density) { HANDLE_TOUCH.toPx() }
    view.minFrame = with(density) { MIN_FRAME.toPx() }
    view.reduced = isReducedMotion()
    val scope = rememberCoroutineScope()
    val grid by animateFloatAsState(
        if (view.dragging) 1f else GRID_IDLE_ALPHA,
        if (view.reduced) spring(stiffness = Spring.StiffnessHigh) else spring(),
        label = "crop-grid",
    )
    val look = CropLook(frameColor, scrimColor, guidelines)
    Box(
        modifier
            .clipToBounds()
            .onSizeChanged { view.size = Size(it.width.toFloat(), it.height.toFloat()) }
            .cropSemantics(state, enabled, contentDescription)
            .focusable(enabled)
            .onKeyEvent { event -> enabled && event.type == KeyEventType.KeyDown && cropKey(state, event.key) }
            .then(if (enabled) Modifier.cropGestures(state, view, scope) else Modifier)
            .drawBehind { drawCropper(state, view, image, look, grid) },
    ) {
        // 손잡이 자리만 시스템 제스처에서 뺀다. 자리를 offset 람다로 놓아 틀이 움직이면 제외 영역도 따라 다시 잡힌다.
        for (handle in EXCLUDED_HANDLES) {
            Box(
                Modifier
                    .offset { handleSpot(state, view, handle) }
                    .size(HANDLE_TOUCH * 2)
                    .systemGestureExclusion(),
            )
        }
    }
}

/**
 * [ImageBitmap]을 받는 [KImageCropper]. [KCropState.imageSize]는 보통 비트맵 크기와 같게 만든다.
 */
@Composable
public fun KImageCropper(
    state: KCropState,
    image: ImageBitmap,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    guidelines: Boolean = true,
    frameColor: Color = Color.White,
    scrimColor: Color = Color.Black.copy(alpha = SCRIM_ALPHA),
    contentPadding: Dp = 24.dp,
    contentDescription: String? = null,
) {
    val painter = remember(image) { BitmapPainter(image) }
    KImageCropper(state, painter, modifier, enabled, guidelines, frameColor, scrimColor, contentPadding, contentDescription)
}

/** 화면 배율과 틀 중심. */
internal class CropPlacement(val scale: Float, val center: Offset)

/** 자르기 화면의 배치. 평소에는 상자를 화면에 맞추고, 틀을 끄는 동안과 놓은 뒤 커지는 동안에는 [held]를 쓴다. */
internal class CropViewport {
    var size by mutableStateOf(Size.Zero)
    var held by mutableStateOf<CropPlacement?>(null)
    var dragging by mutableStateOf(false)
    var padding = 0f
    var touch = 0f
    var minFrame = 0f
    var reduced = false
    var job: Job? = null

    val area: Rect get() = Rect(
        padding,
        padding,
        (size.width - padding).coerceAtLeast(padding),
        (size.height - padding).coerceAtLeast(padding),
    )

    fun fit(box: CropBox): CropPlacement {
        val a = area
        val scale = min(a.width / box.width, a.height / box.height).coerceAtLeast(MIN_SCALE)
        return CropPlacement(scale, a.center)
    }

    fun placement(box: CropBox): CropPlacement = held ?: fit(box)

    fun frame(box: CropBox, place: CropPlacement): Rect =
        Rect(center = place.center, radius = 0f).inflateTo(box.width * place.scale, box.height * place.scale)
}

private fun Rect.inflateTo(width: Float, height: Float): Rect =
    Rect(center.x - width / 2, center.y - height / 2, center.x + width / 2, center.y + height / 2)

private class CropLook(val frame: Color, val scrim: Color, val guidelines: Boolean)

private fun DrawScope.drawCropper(state: KCropState, view: CropViewport, image: Painter, look: CropLook, grid: Float) {
    val box = state.box
    val place = view.placement(box)
    val affine = cropAffine(box, state.axes, place.scale, place.center)
    val matrix = Matrix().apply {
        values[Matrix.ScaleX] = affine.a
        values[Matrix.SkewX] = affine.b
        values[Matrix.TranslateX] = affine.tx
        values[Matrix.SkewY] = affine.c
        values[Matrix.ScaleY] = affine.d
        values[Matrix.TranslateY] = affine.ty
    }
    withTransform({ transform(matrix) }) { with(image) { draw(state.image) } }
    val frame = view.frame(box, place)
    clipRect(frame.left, frame.top, frame.right, frame.bottom, ClipOp.Difference) { drawRect(look.scrim) }
    drawRect(look.frame, frame.topLeft, frame.size, style = Stroke(FRAME_LINE.toPx()))
    if (look.guidelines) drawThirds(frame, look.frame.copy(alpha = look.frame.alpha * GRID_ALPHA * grid))
    drawHandles(frame, look.frame)
}

private fun DrawScope.drawThirds(frame: Rect, color: Color) {
    val line = GRID_LINE.toPx()
    for (i in 1..2) {
        val x = frame.left + frame.width * i / THIRDS
        val y = frame.top + frame.height * i / THIRDS
        drawLine(color, Offset(x, frame.top), Offset(x, frame.bottom), line)
        drawLine(color, Offset(frame.left, y), Offset(frame.right, y), line)
    }
}

/** 꼭짓점은 ㄱ자 꺾쇠로, 변 가운데는 짧은 막대로 그린다. */
private fun DrawScope.drawHandles(frame: Rect, color: Color) {
    val t = HANDLE_LINE.toPx()
    val arm = min(CORNER_ARM.toPx(), min(frame.width, frame.height) / 2)
    val bar = min(EDGE_BAR.toPx(), min(frame.width, frame.height) / 2)
    val r = CornerRadius(t / 2)
    for (handle in CropHandle.entries) {
        val p = handlePoint(frame, handle)
        val ox = if (handle.dx == 1) -arm + t / 2 else -t / 2
        val oy = if (handle.dy == 1) -arm + t / 2 else -t / 2
        when {
            handle.dx != 0 && handle.dy != 0 -> {
                drawRoundRect(color, Offset(p.x + ox, p.y - t / 2), Size(arm, t), r)
                drawRoundRect(color, Offset(p.x - t / 2, p.y + oy), Size(t, arm), r)
            }

            handle.dx != 0 -> drawRoundRect(color, Offset(p.x - t / 2, p.y - bar / 2), Size(t, bar), r)

            else -> drawRoundRect(color, Offset(p.x - bar / 2, p.y - t / 2), Size(bar, t), r)
        }
    }
}

internal fun handlePoint(frame: Rect, handle: CropHandle): Offset = Offset(
    when (handle.dx) {
        -1 -> frame.left
        1 -> frame.right
        else -> frame.center.x
    },
    when (handle.dy) {
        -1 -> frame.top
        1 -> frame.bottom
        else -> frame.center.y
    },
)

/** [point]에서 [touch] 안에 있는 손잡이. 꼭짓점을 변보다 먼저 본다. */
internal fun hitHandle(frame: Rect, point: Offset, touch: Float): CropHandle? {
    val corners = CropHandle.entries.filter { it.dx != 0 && it.dy != 0 }
    corners.firstOrNull { (handlePoint(frame, it) - point).getDistance() <= touch * CORNER_REACH }?.let { return it }
    val nearX = point.x in frame.left..frame.right
    val nearY = point.y in frame.top..frame.bottom
    return when {
        nearY && kotlin.math.abs(point.x - frame.left) <= touch -> CropHandle.Left
        nearY && kotlin.math.abs(point.x - frame.right) <= touch -> CropHandle.Right
        nearX && kotlin.math.abs(point.y - frame.top) <= touch -> CropHandle.Top
        nearX && kotlin.math.abs(point.y - frame.bottom) <= touch -> CropHandle.Bottom
        else -> null
    }
}

private fun handleSpot(state: KCropState, view: CropViewport, handle: CropHandle): IntOffset {
    val box = state.box
    val p = handlePoint(view.frame(box, view.placement(box)), handle)
    return IntOffset((p.x - view.touch).roundToInt(), (p.y - view.touch).roundToInt())
}

@Composable
private fun Modifier.cropSemantics(state: KCropState, enabled: Boolean, label: String?): Modifier {
    val name = label ?: stringResource(R.string.kinetica_ui_crop)
    val r = state.result
    val base = stringResource(
        R.string.kinetica_ui_crop_state,
        r.outputWidth.roundToInt(),
        r.outputHeight.roundToInt(),
        r.rotation.roundToInt(),
    )
    val flippedText = stringResource(R.string.kinetica_ui_crop_flipped)
    val status = if (r.flipped) "$base, $flippedText" else base
    val actions = cropActions(state)
    return semantics {
        contentDescription = name
        stateDescription = status
        if (enabled) customActions = actions
    }
}

/** TalkBack 사용자 정의 동작. 방향키·+/- 키와 같은 일에 90° 돌리기, 뒤집기, 초기화를 더한다. */
@Composable
private fun cropActions(state: KCropState): List<CustomAccessibilityAction> {
    fun action(label: String, block: () -> Unit) = CustomAccessibilityAction(label) {
        block()
        true
    }
    return listOf(
        action(stringResource(R.string.kinetica_ui_crop_move_up)) { state.nudge(Offset(0f, -1f)) },
        action(stringResource(R.string.kinetica_ui_crop_move_down)) { state.nudge(Offset(0f, 1f)) },
        action(stringResource(R.string.kinetica_ui_crop_move_left)) { state.nudge(Offset(-1f, 0f)) },
        action(stringResource(R.string.kinetica_ui_crop_move_right)) { state.nudge(Offset(1f, 0f)) },
        action(stringResource(R.string.kinetica_ui_crop_zoom_in)) { state.resizeBy(1f / CROP_ZOOM_STEP) },
        action(stringResource(R.string.kinetica_ui_crop_zoom_out)) { state.resizeBy(CROP_ZOOM_STEP) },
        action(stringResource(R.string.kinetica_ui_crop_rotate)) { state.rotateQuarter() },
        action(stringResource(R.string.kinetica_ui_crop_flip)) { state.flip() },
        action(stringResource(R.string.kinetica_ui_crop_reset)) { state.reset() },
    )
}

/** 방향키는 영역을 옮기고 +, - 키는 확대·축소한다. 화면 기준 방향이라 RTL에서도 뒤집지 않는다. */
private fun cropKey(state: KCropState, key: Key): Boolean {
    when (key) {
        Key.DirectionUp -> state.nudge(Offset(0f, -1f))
        Key.DirectionDown -> state.nudge(Offset(0f, 1f))
        Key.DirectionLeft -> state.nudge(Offset(-1f, 0f))
        Key.DirectionRight -> state.nudge(Offset(1f, 0f))
        Key.Plus, Key.Equals, Key.NumPadAdd -> state.resizeBy(1f / CROP_ZOOM_STEP)
        Key.Minus, Key.NumPadSubtract -> state.resizeBy(CROP_ZOOM_STEP)
        else -> return false
    }
    return true
}

private fun Modifier.cropGestures(state: KCropState, view: CropViewport, scope: CoroutineScope): Modifier =
    pointerInput(state, view) { cropPointer(state, view, scope) }

internal const val CROP_ZOOM_STEP = 1.1f
private const val SCRIM_ALPHA = 0.6f
private const val GRID_IDLE_ALPHA = 0.35f
private const val GRID_ALPHA = 0.7f
private const val THIRDS = 3
private const val MIN_SCALE = 1e-4f
private const val CORNER_REACH = 1.2f
private val HANDLE_TOUCH = 24.dp
private val MIN_FRAME = 64.dp
private val FRAME_LINE = 1.dp
private val GRID_LINE = 0.75.dp
private val HANDLE_LINE = 3.dp
private val CORNER_ARM = 22.dp
private val EDGE_BAR = 20.dp
private val EXCLUDED_HANDLES = listOf(
    CropHandle.TopLeft,
    CropHandle.Left,
    CropHandle.BottomLeft,
    CropHandle.TopRight,
    CropHandle.Right,
    CropHandle.BottomRight,
)

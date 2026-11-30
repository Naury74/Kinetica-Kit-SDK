package com.naury.kinetica.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** 손잡이 그림. */
internal class HandleIcons(val delete: Painter, val duplicate: Painter, val rotate: Painter, val deleteTint: Color)

@Composable
internal fun rememberHandleIcons(): HandleIcons = HandleIcons(
    rememberVectorPainter(KIcons.Close),
    rememberVectorPainter(KIcons.Copy),
    rememberVectorPainter(KIcons.Rotate),
    KineticaTheme.colors.destructive,
)

/** 흰 원 위에 아이콘을 그린다. 모든 길이를 [canvasScale]로 나눠 바깥 확대와 상관없이 화면에서 같은 크기로 보인다. */
internal fun DrawScope.drawHandle(spot: HandleSpot, active: Boolean, color: Color, icons: HandleIcons, canvasScale: Float) {
    val unit = 1f / canvasScale
    val r = (if (active) KNOB_ACTIVE else KNOB).toPx() * unit
    val c = center
    drawCircle(Color.Black.copy(alpha = SHADOW_ALPHA), r + SHADOW_GROW.toPx() * unit, c + Offset(0f, SHADOW_DROP.toPx() * unit))
    drawCircle(Color.White, r, c)
    if (active) drawCircle(color, r, c, style = Stroke(RING.toPx() * unit))
    val icon = ICON.toPx() * unit
    when (spot) {
        HandleSpot.Delete -> drawIcon(icons.delete, icon, icons.deleteTint)
        HandleSpot.Duplicate -> drawIcon(icons.duplicate, icon, INK)
        HandleSpot.Rotate -> drawIcon(icons.rotate, icon, INK)
        HandleSpot.Resize -> drawResizeArrow(icon, unit)
    }
}

private fun DrawScope.drawIcon(painter: Painter, size: Float, tint: Color) {
    translate(center.x - size / 2f, center.y - size / 2f) {
        with(painter) { draw(Size(size, size), colorFilter = ColorFilter.tint(tint)) }
    }
}

/** 몸체 가운데에서 바깥쪽 대각선으로 늘이는 양쪽 화살표. 손잡이는 끝 쪽 아래에 있으므로 RTL이면 좌우를 뒤집는다. */
private fun DrawScope.drawResizeArrow(size: Float, unit: Float) {
    val flip = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
    val a = size * ARROW_REACH
    val head = size * ARROW_HEAD
    val stroke = ICON_LINE.toPx() * unit
    val from = center + Offset(-a * flip, -a)
    val to = center + Offset(a * flip, a)
    drawLine(INK, from, to, stroke, StrokeCap.Round)
    drawLine(INK, from, from + Offset(head * flip, 0f), stroke, StrokeCap.Round)
    drawLine(INK, from, from + Offset(0f, head), stroke, StrokeCap.Round)
    drawLine(INK, to, to - Offset(head * flip, 0f), stroke, StrokeCap.Round)
    drawLine(INK, to, to - Offset(0f, head), stroke, StrokeCap.Round)
}

/** TalkBack이 읽는 상태와 동작 이름. [sizes]는 크게와 작게, [turns]는 왼쪽과 오른쪽, [edits]는 복제와 지우기 순서다. */
internal class TransformLabels(
    val state: String,
    val moves: List<String>,
    private val sizes: List<String>,
    private val turns: List<String>,
    private val edits: List<String>,
    val select: String,
) {
    val bigger: String get() = sizes[0]
    val smaller: String get() = sizes[1]
    val rotateLeft: String get() = turns[0]
    val rotateRight: String get() = turns[1]
    val duplicate: String get() = edits[0]
    val delete: String get() = edits[1]
}

@Composable
internal fun transformLabels(transform: KTransform, rotateStep: Float): TransformLabels {
    val step = rotateStep.roundToInt()
    return TransformLabels(
        state = stringResource(
            R.string.kinetica_ui_transform_state,
            (transform.scale * PERCENT).roundToInt(),
            transform.rotation.roundToInt(),
        ),
        moves = listOf(
            stringResource(R.string.kinetica_ui_crop_move_up),
            stringResource(R.string.kinetica_ui_crop_move_down),
            stringResource(R.string.kinetica_ui_crop_move_left),
            stringResource(R.string.kinetica_ui_crop_move_right),
        ),
        sizes = listOf(stringResource(R.string.kinetica_ui_transform_bigger), stringResource(R.string.kinetica_ui_transform_smaller)),
        turns = listOf(
            stringResource(R.string.kinetica_ui_transform_rotate_left, step),
            stringResource(R.string.kinetica_ui_transform_rotate_right, step),
        ),
        edits = listOf(stringResource(R.string.kinetica_ui_transform_duplicate), stringResource(R.string.kinetica_ui_transform_delete)),
        select = stringResource(R.string.kinetica_ui_transform_select),
    )
}

private const val PERCENT = 100f
private const val SHADOW_ALPHA = 0.22f
private const val ARROW_REACH = 0.32f
private const val ARROW_HEAD = 0.3f
private val INK = Color(0xFF1F1F24)
private val KNOB = 13.dp
private val KNOB_ACTIVE = 15.dp
private val SHADOW_GROW = 1.dp
private val SHADOW_DROP = 1.dp
private val RING = 2.dp
private val ICON = 16.dp
private val ICON_LINE = 1.8.dp

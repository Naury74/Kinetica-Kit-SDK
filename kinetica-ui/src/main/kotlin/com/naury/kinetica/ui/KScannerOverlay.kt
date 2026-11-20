package com.naury.kinetica.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/**
 * 사각형 네 꼭짓점. 순서는 왼쪽 위, 오른쪽 위, 오른쪽 아래, 왼쪽 아래이고 좌표는 쓰는 곳이 정한다
 * ([KScannerOverlay]와 [KQuadEditor]는 0..1로 정규화한 이미지 좌표).
 */
@Immutable
public class KQuad(
    public val topLeft: Offset,
    public val topRight: Offset,
    public val bottomRight: Offset,
    public val bottomLeft: Offset,
) {
    /** 네 꼭짓점을 [topLeft]부터 시계 방향 순서로 */
    public val corners: List<Offset> get() = listOf(topLeft, topRight, bottomRight, bottomLeft)

    /** [index](0..3) 꼭짓점을 [point]로 바꾼 사각형. 범위 밖이면 [IndexOutOfBoundsException]을 던진다. */
    public fun withCorner(index: Int, point: Offset): KQuad = when (index) {
        0 -> KQuad(point, topRight, bottomRight, bottomLeft)
        1 -> KQuad(topLeft, point, bottomRight, bottomLeft)
        2 -> KQuad(topLeft, topRight, point, bottomLeft)
        CORNER_LAST -> KQuad(topLeft, topRight, bottomRight, point)
        else -> throw IndexOutOfBoundsException("꼭짓점 번호는 0..3이어야 합니다: $index")
    }

    /** 네 꼭짓점이 볼록 사각형을 이루는지. 변이 꼬이거나 오목하면 false다. */
    public val isConvex: Boolean
        get() {
            val c = corners
            var sign = 0f
            for (i in c.indices) {
                val a = c[i]
                val b = c[(i + 1) % c.size]
                val d = c[(i + 2) % c.size]
                val cross = (b.x - a.x) * (d.y - b.y) - (b.y - a.y) * (d.x - b.x)
                if (abs(cross) < CONVEX_EPSILON) return false
                if (sign == 0f) {
                    sign = cross
                } else if (sign * cross < 0f) {
                    return false
                }
            }
            return true
        }

    override fun equals(other: Any?): Boolean = other is KQuad &&
        other.topLeft == topLeft &&
        other.topRight == topRight &&
        other.bottomRight == bottomRight &&
        other.bottomLeft == bottomLeft

    override fun hashCode(): Int =
        ((topLeft.hashCode() * 31 + topRight.hashCode()) * 31 + bottomRight.hashCode()) * 31 + bottomLeft.hashCode()

    override fun toString(): String = "KQuad($topLeft, $topRight, $bottomRight, $bottomLeft)"

    public companion object {
        /** 정규화 좌표 전체(0,0)~(1,1) */
        public val Full: KQuad = KQuad(Offset(0f, 0f), Offset(1f, 0f), Offset(1f, 1f), Offset(0f, 1f))
    }
}

/** [KScannerOverlay]가 카메라 프레임을 화면에 맞추는 방식. 카메라 미리보기와 같은 값을 줘야 테두리가 문서에 겹친다. */
public enum class KScannerScale {
    /** 프레임 전체가 보이게 가운데 맞춘다. 남는 쪽은 빈다. */
    Fit,

    /** 화면을 꽉 채우고 넘치는 쪽을 자른다. CameraX `PreviewView`의 기본(FILL_CENTER)과 같다. */
    Fill,
}

/**
 * 카메라 미리보기 위에 얹어 찾은 문서를 표시하는 덮개. 카메라와 인식은 하지 않고, 호스트가 넘긴 네 꼭짓점을 반투명 채움, 테두리,
 * 꼭짓점 점으로 그린다. 꼭짓점이 바뀌면 [smoothingMillis] 동안 부드럽게 따라가고, [locked]가 되면 틀이 한 번 착 붙으며 테두리가
 * [lockedColor]로 바뀐다. 자동 촬영까지의 [progress]는 채움을 진하게 해서 보여 준다.
 *
 * 그림만 그리므로 터치는 아래로 그대로 지나가고, TalkBack에서도 숨긴다. 안내 문구, 셔터, 플래시 연출은 호스트가 따로 둔다.
 * '애니메이션 삭제'면 따라가기, 붙기, 색 바뀜이 모두 바로 바뀐다.
 *
 * ```kotlin
 * Box {
 *     CameraPreview(Modifier.matchParentSize())
 *     KScannerOverlay(detected?.quad, frameAspect = 3f / 4f, Modifier.matchParentSize(), locked = stable, progress = countdown)
 * }
 * ```
 *
 * @param quad 문서 네 꼭짓점. 카메라 프레임을 0..1로 정규화한 좌표다. null이면 아무것도 그리지 않는다(사라질 때는 짧게 흐려진다).
 * @param frameAspect 카메라 프레임 가로/세로. 미리보기를 세로로 돌려 보여 주면 돌린 뒤의 비율이다. 0 이하이거나 유한하지 않으면
 *   덮개 비율로 본다.
 * @param scale 미리보기를 화면에 맞추는 방식
 * @param locked 꼭짓점이 안정됐는지. false에서 true가 되는 순간 틀이 붙는 애니메이션을 한다.
 * @param progress 자동 촬영까지의 진행(0..1). 범위 밖이면 가까운 끝으로, NaN은 0으로 본다.
 * @param smoothingMillis 새 꼭짓점을 따라가는 데 걸리는 시간(밀리초). 0 이하면 바로 옮긴다. 호스트가 이미 부드럽게 했으면 0을 준다.
 * @param color 찾는 중의 테두리, 채움, 점 색
 * @param lockedColor [locked]일 때의 색
 * @param strokeWidth 테두리 굵기
 * @param dotRadius 꼭짓점 점 반지름. 0이면 점을 그리지 않는다.
 * @param fillAlpha [progress]가 0일 때 채움 불투명도(0..1). 1이 되면 0.5까지 진해진다(이 값이 0.5보다 크면 그대로).
 * @param guide true면 [quad]가 null일 때 화면 가운데 네 모서리 꺾쇠를 그려 문서를 둘 자리를 알린다.
 */
@Composable
public fun KScannerOverlay(
    quad: KQuad?,
    frameAspect: Float,
    modifier: Modifier = Modifier,
    scale: KScannerScale = KScannerScale.Fill,
    locked: Boolean = false,
    progress: Float = 0f,
    smoothingMillis: Long = 80L,
    color: Color = KineticaTheme.colors.accent,
    lockedColor: Color = KineticaTheme.colors.positive,
    strokeWidth: Dp = 3.dp,
    dotRadius: Dp = 5.dp,
    fillAlpha: Float = 0.2f,
    guide: Boolean = false,
) {
    val reduced = isReducedMotion()
    val motion = rememberScannerMotion(quad, locked, smoothingMillis, reduced)
    val tint by animateColorAsState(if (locked) lockedColor else color, if (reduced) snap() else tween(COLOR_MS), label = "scanner-color")
    val level = if (progress.isNaN()) 0f else progress.coerceIn(0f, 1f)
    val look = ScannerLook(strokeWidth, dotRadius, fillAlpha.coerceIn(0f, 1f), level)
    Spacer(
        modifier
            .clearAndSetSemantics { }
            .drawBehind {
                val content = scannerContentRect(size, frameAspect, scale)
                val shown = motion.follower.shown
                val alpha = motion.alpha.value
                if (shown != null && alpha > 0f) {
                    drawQuad(shown, content, tint.copy(alpha = tint.alpha * alpha), look, motion.pop.value)
                } else if (guide && quad == null) {
                    drawGuide(content, color)
                }
            },
    )
}

/** 덮개의 움직임: 꼭짓점 따라가기, 나타나고 사라지기, 붙기. */
private class ScannerMotion(visible: Boolean) {
    val follower = QuadFollower()
    val alpha = Animatable(if (visible) 1f else 0f)
    val pop = Animatable(1f)
}

@Composable
private fun rememberScannerMotion(quad: KQuad?, locked: Boolean, smoothingMillis: Long, reduced: Boolean): ScannerMotion {
    val motion = remember { ScannerMotion(quad != null) }
    LaunchedEffect(quad, smoothingMillis, reduced) {
        val alpha = motion.alpha
        if (quad == null) {
            if (reduced) alpha.snapTo(0f) else alpha.animateTo(0f, tween(FADE_MS))
            return@LaunchedEffect
        }
        val follower = motion.follower
        val wasHidden = follower.shown == null || alpha.value == 0f
        alpha.snapTo(1f)
        if (wasHidden || reduced || smoothingMillis <= 0) follower.shown = quad else follower.chase(quad, smoothingMillis)
    }
    LaunchedEffect(locked, reduced) {
        if (locked && !reduced) {
            motion.pop.snapTo(LOCK_POP)
            motion.pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
        } else {
            motion.pop.snapTo(1f)
        }
    }
    return motion
}

/** 지금 그리는 꼭짓점. 새 꼭짓점으로 프레임마다 다가간다. */
private class QuadFollower {
    var shown by mutableStateOf<KQuad?>(null)

    suspend fun chase(target: KQuad, smoothingMillis: Long) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val from = shown ?: target
            val next = followQuad(from, target, (now - last) / NANOS_PER_MILLI, smoothingMillis)
            last = now
            shown = next
            if (next == target) break
        }
    }
}

/**
 * [shown]에서 [target]으로 [dtMillis]만큼 다가간 꼭짓점. 지수적으로 다가가 [smoothingMillis]가 지나면 거의 닿고,
 * 남은 거리가 아주 작으면 [target]에 붙는다. [smoothingMillis]가 0 이하면 바로 [target]이다.
 */
internal fun followQuad(shown: KQuad, target: KQuad, dtMillis: Float, smoothingMillis: Long): KQuad {
    if (smoothingMillis <= 0) return target
    val t = 1f - exp(-dtMillis.coerceAtLeast(0f) * FOLLOW_RATE / smoothingMillis)
    val next = KQuad(
        lerpOffset(shown.topLeft, target.topLeft, t),
        lerpOffset(shown.topRight, target.topRight, t),
        lerpOffset(shown.bottomRight, target.bottomRight, t),
        lerpOffset(shown.bottomLeft, target.bottomLeft, t),
    )
    val gap = next.corners.zip(target.corners).maxOf { (a, b) -> (a - b).getDistance() }
    return if (gap < SNAP_DISTANCE) target else next
}

private fun lerpOffset(a: Offset, b: Offset, t: Float): Offset = a + (b - a) * t

/**
 * [view] 크기 덮개에서 가로/세로가 [aspect]인 카메라 프레임이 차지하는 영역. [KScannerScale.Fill]이면 덮개를 넘칠 수 있다.
 * [aspect]가 0 이하이거나 유한하지 않으면 덮개 전체다.
 */
internal fun scannerContentRect(view: Size, aspect: Float, scale: KScannerScale): Rect {
    val usable = aspect.isFinite() && aspect > 0f
    if (!usable || view.minDimension <= 0f) return Rect(Offset.Zero, view)
    val wide = view.width / view.height > aspect
    // Fit은 덮개 안에 다 들게, Fill은 덮개를 다 덮게 한 변을 맞춘다.
    val matchWidth = if (scale == KScannerScale.Fit) !wide else wide
    val w = if (matchWidth) view.width else view.height * aspect
    val h = if (matchWidth) view.width / aspect else view.height
    return Rect(Offset((view.width - w) / 2, (view.height - h) / 2), Size(w, h))
}

/** 정규화 좌표 [p]를 [content] 안 화면 좌표로 */
internal fun mapNormalized(p: Offset, content: Rect): Offset =
    Offset(content.left + p.x * content.width, content.top + p.y * content.height)

private class ScannerLook(val stroke: Dp, val dot: Dp, val fill: Float, val progress: Float)

private fun DrawScope.drawQuad(quad: KQuad, content: Rect, color: Color, look: ScannerLook, pop: Float) {
    val points = quad.corners.map { mapNormalized(it, content) }
    val path = Path().apply {
        moveTo(points[0].x, points[0].y)
        for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
        close()
    }
    val pivot = Offset(points.sumOf { it.x.toDouble() }.toFloat() / points.size, points.sumOf { it.y.toDouble() }.toFloat() / points.size)
    scale(pop, pivot) {
        val fill = look.fill + (FILL_FULL_ALPHA - look.fill).coerceAtLeast(0f) * look.progress
        drawPath(path, color.copy(alpha = color.alpha * fill))
        drawPath(path, color, style = Stroke(look.stroke.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round))
        val r = look.dot.toPx()
        if (r > 0f) points.forEach { drawCircle(color, r, it) }
    }
}

/** 문서를 둘 자리를 알리는 네 모서리 꺾쇠. 프레임 가운데 A4 세로 비율 영역에 그린다. */
private fun DrawScope.drawGuide(content: Rect, color: Color) {
    val visible = Rect(max(content.left, 0f), max(content.top, 0f), min(content.right, size.width), min(content.bottom, size.height))
    val w = min(visible.width * GUIDE_WIDTH, visible.height * GUIDE_WIDTH / PAPER_RATIO)
    val h = w * PAPER_RATIO
    val box = Rect(visible.center.x - w / 2, visible.center.y - h / 2, visible.center.x + w / 2, visible.center.y + h / 2)
    val arm = min(GUIDE_ARM.toPx(), w / 2)
    val stroke = Stroke(GUIDE_LINE.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val ink = color.copy(alpha = color.alpha * GUIDE_ALPHA)
    for ((corner, dx, dy) in listOf(
        Triple(box.topLeft, 1f, 1f),
        Triple(box.topRight, -1f, 1f),
        Triple(box.bottomRight, -1f, -1f),
        Triple(box.bottomLeft, 1f, -1f),
    )) {
        val path = Path().apply {
            moveTo(corner.x + dx * arm, corner.y)
            lineTo(corner.x, corner.y)
            lineTo(corner.x, corner.y + dy * arm)
        }
        drawPath(path, ink, style = stroke)
    }
}

private const val FILL_FULL_ALPHA = 0.5f

private const val CORNER_LAST = 3
private const val CONVEX_EPSILON = 1e-9f
private const val FADE_MS = 160
private const val COLOR_MS = 180
private const val LOCK_POP = 1.05f
private const val NANOS_PER_MILLI = 1_000_000f
private const val FOLLOW_RATE = 3f
private const val SNAP_DISTANCE = 5e-4f
private const val GUIDE_WIDTH = 0.72f
private const val PAPER_RATIO = 1.414f
private const val GUIDE_ALPHA = 0.85f
private val GUIDE_ARM = 28.dp
private val GUIDE_LINE = 4.dp

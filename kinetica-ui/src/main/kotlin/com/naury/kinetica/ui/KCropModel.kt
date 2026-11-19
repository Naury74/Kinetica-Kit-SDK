package com.naury.kinetica.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * [KImageCropper]의 자르기 결과. 원본 이미지를 이 순서로 바꾼 것이 결과 이미지다.
 *
 * 1. [rect]의 중심을 축으로 원본을 시계 방향으로 [quarterTurns] × 90° 돌린다.
 * 2. [flipped]면 좌우로 뒤집는다.
 * 3. 화면 기준 시계 방향으로 [angle]만큼 더 돌린다.
 * 4. 가운데에서 [outputWidth] × [outputHeight]만큼 잘라 낸다.
 *
 * [angle]이 0이면 [rect]가 원본에서 잘라 낼 영역 그대로다. [angle]이 0이 아니면 실제 영역은 [rect]를 그 중심에서 돌린 사각형이다.
 * 비트맵은 [cropTo]로 자르거나, [mapToOutput]과 같은 변환을 호스트가 직접 적용해도 된다.
 *
 * @property rect 원본 픽셀 좌표의 자를 영역(미세 회전 전). 가로세로는 원본 축을 따른다.
 * @property imageSize 원본 크기(px). 두 변 모두 1 이상이어야 한다.
 * @property quarterTurns 시계 방향 90° 회전 수(0..3).
 * @property angle 미세 회전(도, 시계 방향이 양수). -45..45 안이어야 한다.
 * @property flipped 좌우 뒤집기 여부
 * @throws IllegalArgumentException [imageSize]가 비었거나 [quarterTurns]가 0..3 밖이거나 [angle]이 -45..45 밖이거나 유한하지 않을 때,
 *   또는 [rect]가 비었을 때
 */
@Immutable
public class KCropResult(
    public val rect: Rect,
    public val imageSize: IntSize,
    public val quarterTurns: Int = 0,
    public val angle: Float = 0f,
    public val flipped: Boolean = false,
) {
    init {
        require(imageSize.width > 0 && imageSize.height > 0) { "imageSize는 두 변 모두 1 이상이어야 합니다." }
        require(quarterTurns in 0..LAST_QUARTER) { "quarterTurns는 0..3이어야 합니다." }
        require(angle.isFinite() && abs(angle) <= MAX_CROP_ANGLE) { "angle은 -45..45 안이어야 합니다." }
        require(rect.width > 0f && rect.height > 0f) { "rect가 비었습니다." }
    }

    /** 원본 크기로 나눈 [rect](0..1). 원본 해상도가 다른 비트맵에 같은 자르기를 적용할 때 쓴다. */
    public val normalizedRect: Rect
        get() = Rect(
            rect.left / imageSize.width,
            rect.top / imageSize.height,
            rect.right / imageSize.width,
            rect.bottom / imageSize.height,
        )

    /** 결과 이미지 가로(원본 픽셀 배율). 90°나 270° 돌렸으면 [rect]의 세로다. */
    public val outputWidth: Float get() = if (quarterTurns % 2 == 1) rect.height else rect.width

    /** 결과 이미지 세로(원본 픽셀 배율). */
    public val outputHeight: Float get() = if (quarterTurns % 2 == 1) rect.width else rect.height

    /** 모든 회전을 더한 각도(도). [flipped]면 뒤집은 뒤의 회전이라 원본 기준 방향과 다르다. */
    public val rotation: Float get() = quarterTurns * QUARTER_DEGREES + angle

    /** 원본 픽셀 좌표 [point]를 결과 이미지 픽셀 좌표로 바꾼다. 결과 밖이면 0..[outputWidth] 범위를 벗어난 값이 나온다. */
    public fun mapToOutput(point: Offset): Offset {
        val axes = cropAxes(quarterTurns, flipped, angle)
        return axes.apply(point - rect.center) + Offset(outputWidth / 2, outputHeight / 2)
    }

    override fun equals(other: Any?): Boolean = other is KCropResult &&
        other.rect == rect &&
        other.imageSize == imageSize &&
        other.quarterTurns == quarterTurns &&
        other.angle == angle &&
        other.flipped == flipped

    override fun hashCode(): Int {
        var h = rect.hashCode()
        h = 31 * h + imageSize.hashCode()
        h = 31 * h + quarterTurns
        h = 31 * h + angle.hashCode()
        return 31 * h + flipped.hashCode()
    }

    override fun toString(): String =
        "KCropResult(rect=$rect, imageSize=$imageSize, quarterTurns=$quarterTurns, angle=$angle, flipped=$flipped)"

    public companion object {
        /**
         * 정규화 좌표(0..1)의 [normalized]로 결과를 만든다. 서버에 저장한 자르기를 다른 해상도 원본에 되살릴 때 쓴다.
         *
         * @throws IllegalArgumentException [KCropResult] 생성자와 같은 조건일 때
         */
        public fun fromNormalized(
            normalized: Rect,
            imageSize: IntSize,
            quarterTurns: Int = 0,
            angle: Float = 0f,
            flipped: Boolean = false,
        ): KCropResult = KCropResult(
            Rect(
                normalized.left * imageSize.width,
                normalized.top * imageSize.height,
                normalized.right * imageSize.width,
                normalized.bottom * imageSize.height,
            ),
            imageSize,
            quarterTurns,
            angle,
            flipped,
        )
    }
}

/**
 * [KImageCropper]의 비율 고정. [Free]는 고정하지 않고, [Original]은 원본(90° 돌렸으면 돌린 원본) 비율을 따르며,
 * [ratio]는 결과 이미지 가로:세로를 고정한다.
 */
@Immutable
public class KCropAspect private constructor(public val width: Int, public val height: Int, private val kind: Int) {
    /** 비율을 고정하지 않는지 */
    public val isFree: Boolean get() = kind == KIND_FREE

    /** 원본 비율을 따르는지 */
    public val isOriginal: Boolean get() = kind == KIND_ORIGINAL

    /** 90° 돌렸을 때의 짝. 가로:세로를 바꾼 비율이고, [Free]와 [Original]은 그대로다. */
    public fun turned(): KCropAspect = if (kind == KIND_RATIO) KCropAspect(height, width, KIND_RATIO) else this

    /** 결과 가로/세로 비율. 고정하지 않으면 null이다. */
    internal fun ratioFor(imageSize: IntSize, quarterTurns: Int): Float? = when (kind) {
        KIND_FREE -> null

        KIND_ORIGINAL -> if (quarterTurns % 2 == 1) {
            imageSize.height.toFloat() / imageSize.width
        } else {
            imageSize.width.toFloat() / imageSize.height
        }

        else -> width.toFloat() / height
    }

    internal val code: Int get() = kind

    override fun equals(other: Any?): Boolean = other is KCropAspect && other.kind == kind && other.width == width && other.height == height

    override fun hashCode(): Int = (kind * 31 + width) * 31 + height

    override fun toString(): String = when (kind) {
        KIND_FREE -> "KCropAspect.Free"
        KIND_ORIGINAL -> "KCropAspect.Original"
        else -> "KCropAspect($width:$height)"
    }

    public companion object {
        /** 비율을 고정하지 않는다. */
        public val Free: KCropAspect = KCropAspect(0, 0, KIND_FREE)

        /** 원본 비율. */
        public val Original: KCropAspect = KCropAspect(0, 0, KIND_ORIGINAL)

        /**
         * 결과 가로:세로를 [width]:[height]로 고정한다. 약분해 두므로 `ratio(2, 2)`는 `ratio(1, 1)`과 같고 [KCropAspect.width]는 1이다.
         *
         * @throws IllegalArgumentException 두 값 중 하나라도 1보다 작을 때
         */
        public fun ratio(width: Int, height: Int): KCropAspect {
            require(width >= 1 && height >= 1) { "width와 height는 1 이상이어야 합니다." }
            val g = gcd(width, height)
            return KCropAspect(width / g, height / g, KIND_RATIO)
        }

        /** 자유, 원본, 1:1, 4:3, 3:4, 16:9, 9:16. [KCropControls]의 기본 목록이다. */
        @Suppress("MagicNumber")
        public val Defaults: List<KCropAspect> = listOf(
            Free,
            Original,
            ratio(1, 1),
            ratio(4, 3),
            ratio(3, 4),
            ratio(16, 9),
            ratio(9, 16),
        )

        internal fun restore(width: Int, height: Int, code: Int): KCropAspect = when (code) {
            KIND_FREE -> Free
            KIND_ORIGINAL -> Original
            else -> ratio(width.coerceAtLeast(1), height.coerceAtLeast(1))
        }

        private tailrec fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)

        private const val KIND_FREE = 0
        private const val KIND_ORIGINAL = 1
        private const val KIND_RATIO = 2
    }
}

/**
 * 자를 영역. 중심([cx], [cy])은 원본 픽셀 좌표이고, [width]와 [height]는 결과 이미지(화면) 축을 따른 크기다.
 * 화면 좌표와의 관계는 `화면 = 틀 중심 + 배율 × 축(원본 − 중심)`이다.
 */
internal data class CropBox(val cx: Float, val cy: Float, val width: Float, val height: Float) {
    val center: Offset get() = Offset(cx, cy)

    /** 모든 값이 유한하고 크기가 0보다 큰지. 아니면 상태에 넣지 않는다. */
    val isUsable: Boolean get() = cx.isFinite() && cy.isFinite() && width.isFinite() && height.isFinite() && width > 0f && height > 0f

    fun scaled(k: Float): CropBox = copy(width = width * k, height = height * k)

    fun movedTo(center: Offset): CropBox = copy(cx = center.x, cy = center.y)
}

/** 원본 축을 화면 축으로 바꾸는 직교 행렬 `[a b; c d]`. 역행렬은 전치다. */
internal class CropAxes(val a: Float, val b: Float, val c: Float, val d: Float) {
    fun apply(v: Offset): Offset = Offset(a * v.x + b * v.y, c * v.x + d * v.y)

    fun inverse(v: Offset): Offset = Offset(a * v.x + c * v.y, b * v.x + d * v.y)

    /** 화면 축 크기 [w]×[h] 상자를 원본 축으로 돌렸을 때 감싸는 상자의 반쪽 크기 */
    fun halfExtents(w: Float, h: Float): Offset = Offset((abs(a) * w + abs(c) * h) / 2, (abs(b) * w + abs(d) * h) / 2)
}

/** 화면 = R([angle]) · 뒤집기 · R90^[quarterTurns]. 각도는 화면(y 아래) 기준 시계 방향이다. */
internal fun cropAxes(quarterTurns: Int, flipped: Boolean, angle: Float): CropAxes {
    // R90^q의 [a b; c d]
    val q = when (Math.floorMod(quarterTurns, QUARTERS)) {
        0 -> QUARTER_0
        1 -> QUARTER_1
        2 -> QUARTER_2
        else -> QUARTER_3
    }
    val qa = q[0]
    val qb = q[1]
    val qc = q[2]
    val qd = q[QUARTERS - 1]
    val fa = if (flipped) -qa else qa
    val fb = if (flipped) -qb else qb
    val rad = Math.toRadians(angle.toDouble())
    val cs = cos(rad).toFloat()
    val sn = sin(rad).toFloat()
    return CropAxes(cs * fa - sn * qc, cs * fb - sn * qd, sn * fa + cs * qc, sn * fb + cs * qd)
}

/** [box]가 [image] 안에 다 들어가는지. 돌린 상자의 네 꼭짓점이 모두 안에 있을 때와 같다. */
internal fun cropCovers(box: CropBox, axes: CropAxes, image: Size): Boolean {
    val e = axes.halfExtents(box.width, box.height)
    val eps = COVER_EPSILON * max(image.width, image.height)
    return box.cx - e.x >= -eps &&
        box.cx + e.x <= image.width + eps &&
        box.cy - e.y >= -eps &&
        box.cy + e.y <= image.height + eps
}

/** [box]를 비율을 지킨 채 [image] 안에 들도록 줄이고 옮긴다. 이미 들어 있으면 그대로다. */
internal fun cropFitInside(box: CropBox, axes: CropAxes, image: Size): CropBox {
    val e = axes.halfExtents(box.width, box.height)
    val k = min(1f, min(if (e.x > 0f) image.width / 2 / e.x else 1f, if (e.y > 0f) image.height / 2 / e.y else 1f))
    // 줄인 상자를 다시 재면 float 반올림으로 원본을 한 ulp 넘을 수 있어, 줄일 때는 아주 조금 더 줄인다.
    val sized = if (k < 1f) box.scaled(k * (1f - FIT_MARGIN)) else box
    val half = axes.halfExtents(sized.width, sized.height)
    return sized.copy(
        cx = sized.cx.coerceIn(half.x, max(half.x, image.width - half.x)),
        cy = sized.cy.coerceIn(half.y, max(half.y, image.height - half.y)),
    )
}

/** 결과 비율을 [ratio]로 바꾼 상자. 넓이를 지킨 뒤 원본 안에 들도록 줄인다. */
internal fun cropWithRatio(box: CropBox, ratio: Float, axes: CropAxes, image: Size): CropBox {
    val area = box.width * box.height
    val h = kotlin.math.sqrt(area / ratio)
    return cropFitInside(box.copy(width = h * ratio, height = h), axes, image)
}

/** 원본 전체를 덮는 가장 큰 상자. 비율이 정해졌으면 그 비율로, 원본 가운데에 놓는다. */
internal fun cropFullBox(image: Size, axes: CropAxes, quarterTurns: Int, ratio: Float?): CropBox {
    val odd = quarterTurns % 2 == 1
    val w = if (odd) image.height else image.width
    val h = if (odd) image.width else image.height
    val base = CropBox(image.width / 2, image.height / 2, w, h)
    return if (ratio == null) cropFitInside(base, axes, image) else cropWithRatio(base, ratio, axes, image)
}

/** [box]의 미세 회전 전 원본 영역. */
internal fun cropFootprint(box: CropBox, quarterTurns: Int): Rect {
    val odd = quarterTurns % 2 == 1
    val w = if (odd) box.height else box.width
    val h = if (odd) box.width else box.height
    return Rect(box.cx - w / 2, box.cy - h / 2, box.cx + w / 2, box.cy + h / 2)
}

/** 원본에서 화면으로 가는 아핀 변환 `x' = a·x + b·y + tx`, `y' = c·x + d·y + ty`. */
internal class CropAffine(val a: Float, val b: Float, val c: Float, val d: Float, val tx: Float, val ty: Float) {
    fun map(p: Offset): Offset = Offset(a * p.x + b * p.y + tx, c * p.x + d * p.y + ty)
}

/** [box] 중심이 화면 [center]에, 원본 1px이 화면 [scale]px이 되게 놓는 변환. */
internal fun cropAffine(box: CropBox, axes: CropAxes, scale: Float, center: Offset): CropAffine {
    val a = axes.a * scale
    val b = axes.b * scale
    val c = axes.c * scale
    val d = axes.d * scale
    return CropAffine(a, b, c, d, center.x - (a * box.cx + b * box.cy), center.y - (c * box.cx + d * box.cy))
}

/** 화면 틀 손잡이. [dx], [dy]는 움직이는 변(-1 왼쪽·위, 1 오른쪽·아래, 0 그대로)이다. */
internal enum class CropHandle(val dx: Int, val dy: Int) {
    TopLeft(-1, -1),
    Top(0, -1),
    TopRight(1, -1),
    Right(1, 0),
    BottomRight(1, 1),
    Bottom(0, 1),
    BottomLeft(-1, 1),
    Left(-1, 0),
}

/** 틀을 끌 때 지킬 것. [bounds] 안에 머물고, 두 변 모두 [minSide] 이상이며, [ratio]가 있으면 결과 가로/세로를 그 값으로 고정한다. */
internal class CropDragLimits(val bounds: Rect, val ratio: Float?, val minSide: Float)

/** [start] 틀의 [handle]을 [delta]만큼 끈 새 틀(화면 좌표). 비율을 고정하면 반대편 꼭짓점이나 변을 고정한 채 그 비율을 지킨다. */
internal fun cropDragFrame(start: Rect, handle: CropHandle, delta: Offset, limits: CropDragLimits): Rect {
    val ratio = limits.ratio
    if (ratio != null) return lockedDrag(start, handle, delta, limits, ratio)
    val bounds = limits.bounds
    val minSide = limits.minSide
    val left = if (handle.dx == -1) (start.left + delta.x).coerceIn(bounds.left, start.right - minSide) else start.left
    val right = if (handle.dx == 1) (start.right + delta.x).coerceIn(start.left + minSide, bounds.right) else start.right
    val top = if (handle.dy == -1) (start.top + delta.y).coerceIn(bounds.top, start.bottom - minSide) else start.top
    val bottom = if (handle.dy == 1) (start.bottom + delta.y).coerceIn(start.top + minSide, bounds.bottom) else start.bottom
    return Rect(min(left, right), min(top, bottom), max(left, right), max(top, bottom))
}

private fun lockedDrag(start: Rect, handle: CropHandle, delta: Offset, limits: CropDragLimits, ratio: Float): Rect {
    val bounds = limits.bounds
    val anchorX = anchorOf(handle.dx, start.left, start.right)
    val anchorY = anchorOf(handle.dy, start.top, start.bottom)
    val maxW = room(handle.dx, anchorX, start.center.x, bounds.left, bounds.right)
    val maxH = room(handle.dy, anchorY, start.center.y, bounds.top, bounds.bottom)
    val pulledW = start.width + delta.x * handle.dx
    val pulledH = start.height + delta.y * handle.dy
    val wanted = when {
        handle.dx == 0 -> pulledH * ratio
        handle.dy == 0 -> pulledW
        else -> max(pulledW, pulledH * ratio)
    }
    val most = min(maxW, maxH * ratio)
    val w = wanted.coerceAtMost(most).coerceAtLeast(min(max(limits.minSide, limits.minSide * ratio), most))
    val h = w / ratio
    val left = startAlong(handle.dx, anchorX, start.center.x, w)
    val top = startAlong(handle.dy, anchorY, start.center.y, h)
    return Rect(left, top, left + w, top + h)
}

/** 움직이는 변 반대쪽(고정되는 쪽) 좌표. 변을 끌지 않는 축이면 쓰지 않는다. */
private fun anchorOf(direction: Int, low: Float, high: Float): Float = if (direction == 1) low else high

/** 한 축에서 늘어날 수 있는 길이. 끌지 않는 축은 가운데를 축으로 늘어나므로 양쪽 여유 중 작은 쪽의 두 배다. */
private fun room(direction: Int, anchor: Float, center: Float, low: Float, high: Float): Float = when (direction) {
    1 -> high - anchor
    -1 -> anchor - low
    else -> 2 * min(center - low, high - center)
}

/** 한 축에서 길이 [length]인 틀의 시작 좌표 */
private fun startAlong(direction: Int, anchor: Float, center: Float, length: Float): Float = when (direction) {
    1 -> anchor
    -1 -> anchor - length
    else -> center - length / 2
}

/** 두 사각형 사이 [t] 지점 */
internal fun lerpRect(from: Rect, to: Rect, t: Float): Rect = Rect(
    from.left + (to.left - from.left) * t,
    from.top + (to.top - from.top) * t,
    from.right + (to.right - from.right) * t,
    from.bottom + (to.bottom - from.bottom) * t,
)

internal const val MAX_CROP_ANGLE = 45f
internal const val QUARTER_DEGREES = 90
private const val QUARTERS = 4
private const val LAST_QUARTER = 3
private const val COVER_EPSILON = 1e-4f
private const val FIT_MARGIN = 1e-6f
private val QUARTER_0 = floatArrayOf(1f, 0f, 0f, 1f)
private val QUARTER_1 = floatArrayOf(0f, -1f, 1f, 0f)
private val QUARTER_2 = floatArrayOf(-1f, 0f, 0f, -1f)
private val QUARTER_3 = floatArrayOf(0f, 1f, -1f, 0f)

package com.naury.kinetica.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntSize
import kotlin.math.max
import kotlin.math.min

/**
 * [KImageCropper]의 자르기 상태. [rememberKCropState]로 만들면 회전, 접기·펴기, 프로세스 재시작 뒤에도 남는다.
 * 화면 크기와 상관없이 원본 좌표로 기억하므로 창 크기가 바뀌어도 같은 영역이 그대로 보인다.
 *
 * @param imageSize 원본 크기(px). 두 변 모두 1 이상이어야 하며, 아니면 [IllegalArgumentException]을 던진다.
 * @param initialAspect 처음 비율 고정
 * @param initial 되살릴 결과. [imageSize]가 다르면 정규화 좌표로 옮겨 쓴다. null이면 원본 전체다.
 */
@Stable
public class KCropState(public val imageSize: IntSize, initialAspect: KCropAspect = KCropAspect.Free, initial: KCropResult? = null) {
    init {
        require(imageSize.width > 0 && imageSize.height > 0) { "imageSize는 두 변 모두 1 이상이어야 합니다." }
    }

    internal val image: Size = Size(imageSize.width.toFloat(), imageSize.height.toFloat())

    /** 시계 방향 90° 회전 수(0..3) */
    public var quarterTurns: Int by mutableIntStateOf(0)
        private set

    /** 좌우 뒤집기 여부 */
    public var flipped: Boolean by mutableStateOf(false)
        private set

    private var angleValue by mutableFloatStateOf(0f)
    private var aspectValue by mutableStateOf(initialAspect)

    /** 미세 회전(도, -45..45, 시계 방향이 양수). 바꾸려면 [setAngle]을 쓴다. */
    public val angle: Float get() = angleValue

    /** 비율 고정. 바꾸려면 [setAspect]를 쓴다. */
    public val aspect: KCropAspect get() = aspectValue

    internal var box: CropBox by mutableStateOf(CropBox(image.width / 2, image.height / 2, image.width, image.height))

    // 미세 회전을 시작하기 전 상자. 각도를 되돌리면 줄어든 상자가 다시 커지도록 이 상자에서 매번 다시 맞춘다.
    internal var straightenBase: CropBox? = null
        private set

    init {
        if (initial == null) reset() else restore(initial)
    }

    internal val axes: CropAxes get() = cropAxes(quarterTurns, flipped, angle)

    internal val ratio: Float? get() = aspect.ratioFor(imageSize, quarterTurns)

    /** 지금 자르기 결과 */
    public val result: KCropResult
        get() = KCropResult(cropFootprint(box, quarterTurns), imageSize, quarterTurns, angle, flipped)

    /** [result]의 영역을 원본 크기로 나눈 정규화 좌표(0..1) */
    public val normalizedRect: Rect get() = result.normalizedRect

    /** [reset]한 상태(지금 비율 고정의 가장 큰 영역, 회전·뒤집기 없음)에서 달라졌는지 */
    public val isChanged: Boolean
        get() = quarterTurns != 0 || flipped || angle != 0f || box != cropFullBox(image, axes, 0, ratio)

    /** 비율 고정을 바꾼다. 고정하면 지금 영역의 넓이를 지킨 채 그 비율로 바꾸고 원본 안으로 줄인다. */
    public fun setAspect(aspect: KCropAspect) {
        aspectValue = aspect
        straightenBase = null
        val r = ratio ?: return
        box = cropWithRatio(box, r, axes, image)
    }

    /** 90° 돌린다. 영역은 그대로 함께 돌고, 비율 고정은 가로세로를 바꾼다. */
    public fun rotateQuarter(clockwise: Boolean = false) {
        // 뒤집힌 상태에서는 화면 회전 방향이 원본 기준과 반대다.
        val step = if (clockwise != flipped) 1 else -1
        quarterTurns = Math.floorMod(quarterTurns + step, QUARTER_COUNT)
        aspectValue = aspect.turned()
        box = cropFitInside(box.copy(width = box.height, height = box.width), axes, image)
        straightenBase = null
    }

    /** 화면 기준으로 좌우를 뒤집는다. 미세 회전도 거울처럼 반대가 된다. */
    public fun flip() {
        flipped = !flipped
        angleValue = -angle
        // 뒤집기와 각도 부호를 함께 바꾸면 축은 행 부호만 바뀌어 원본 안 영역이 그대로다. 그래서 미세 회전 전 상자도 그대로 남겨
        // 뒤집은 뒤 각도를 되돌려도 확대가 풀린다.
        box = cropFitInside(box, axes, image)
    }

    /**
     * 미세 회전을 [degrees]로 바꾼다. 틀은 화면에서 그대로 두고 이미지만 돌리며, 이미지가 틀을 다 덮도록 필요한 만큼 확대한다.
     * 각도를 되돌리면 확대도 돌아간다. -45..45 밖이면 가까운 끝으로, 유한하지 않으면 무시한다.
     */
    public fun setAngle(degrees: Float) {
        if (!degrees.isFinite()) return
        val base = straightenBase ?: box.also { straightenBase = it }
        angleValue = degrees.coerceIn(-MAX_CROP_ANGLE, MAX_CROP_ANGLE)
        box = cropFitInside(base, axes, image)
    }

    /** 원본 전체, 회전·뒤집기 없음으로 되돌린다. 비율 고정은 남기고, 고정했으면 그 비율의 가장 큰 영역이 된다. */
    public fun reset() {
        quarterTurns = 0
        flipped = false
        angleValue = 0f
        straightenBase = null
        box = cropFullBox(image, axes, 0, ratio)
    }

    /** [result]로 되살린다. 원본 크기가 다르면 정규화 좌표로 옮긴다. 영역이 원본을 벗어나면 안으로 맞춘다. */
    public fun restore(result: KCropResult) {
        val scaled = if (result.imageSize == imageSize) {
            result.rect
        } else {
            val n = result.normalizedRect
            Rect(n.left * image.width, n.top * image.height, n.right * image.width, n.bottom * image.height)
        }
        quarterTurns = result.quarterTurns
        flipped = result.flipped
        angleValue = result.angle
        straightenBase = null
        val odd = quarterTurns % 2 == 1
        val restored = CropBox(
            scaled.center.x,
            scaled.center.y,
            if (odd) scaled.height else scaled.width,
            if (odd) scaled.width else scaled.height,
        )
        box = cropFitInside(restored, axes, image)
    }

    /** 원본에서 가장 작게 자를 수 있는 변 길이(px). 확대 한도를 정한다. */
    internal val minSide: Float get() = max(1f, min(image.width, image.height) / MAX_ZOOM)

    /** 화면 기준 [direction]으로 영역을 지금 크기의 [CROP_KEY_STEP]만큼 옮긴다. */
    internal fun nudge(direction: Offset) {
        val step = min(box.width, box.height) * CROP_KEY_STEP
        val moved = box.center + axes.inverse(direction * step)
        commit(box.movedTo(moved))
    }

    /** 영역을 [factor]배로 키운다(1보다 작으면 줄인다). 화면에서는 이미지가 그만큼 작아(커져) 보인다. */
    internal fun resizeBy(factor: Float) {
        val limit = minSide / min(box.width, box.height)
        commit(box.scaled(max(factor, limit)))
    }

    /** 손으로 바꾼 상자를 원본 안으로 맞춰 둔다. */
    internal fun commit(next: CropBox) {
        if (!next.isUsable) return
        straightenBase = null
        box = cropFitInside(next, axes, image)
    }

    /** 끄는 동안 원본 밖으로 나간 상자도 그대로 보여 준다. 손을 떼면 [commit]으로 되돌린다. */
    internal fun show(next: CropBox) {
        if (!next.isUsable) return
        straightenBase = null
        box = next
    }

    internal fun restoreAspect(code: Int, width: Int, height: Int) {
        aspectValue = KCropAspect.restore(width, height, code)
    }

    internal fun restoreRaw(quarter: Int, flip: Boolean, degrees: Float, saved: CropBox, base: CropBox?) {
        quarterTurns = quarter
        flipped = flip
        angleValue = degrees
        box = saved
        straightenBase = base?.takeIf { it.isUsable }
    }
}

private val CropStateSaver = Saver<KCropState, ArrayList<Float>>(
    save = { s ->
        arrayListOf(
            s.imageSize.width.toFloat(), s.imageSize.height.toFloat(),
            s.quarterTurns.toFloat(), if (s.flipped) 1f else 0f, s.angle,
            s.box.cx, s.box.cy, s.box.width, s.box.height,
            s.aspect.code.toFloat(), s.aspect.width.toFloat(), s.aspect.height.toFloat(),
        ).apply {
            s.straightenBase?.let { addAll(listOf(it.cx, it.cy, it.width, it.height)) }
        }
    },
    restore = { v ->
        KCropState(IntSize(v[0].toInt(), v[1].toInt())).apply {
            restoreAspect(v[SAVED_ASPECT].toInt(), v[SAVED_ASPECT + 1].toInt(), v[SAVED_ASPECT + 2].toInt())
            restoreRaw(
                v[2].toInt(),
                v[SAVED_FLIP] != 0f,
                v[SAVED_FLIP + 1],
                CropBox(v[SAVED_BOX], v[SAVED_BOX + 1], v[SAVED_BOX + 2], v[SAVED_BOX + SAVED_BOX_LAST]),
                if (v.size >= SAVED_BASE + SAVED_BOX_LAST + 1) {
                    CropBox(v[SAVED_BASE], v[SAVED_BASE + 1], v[SAVED_BASE + 2], v[SAVED_BASE + SAVED_BOX_LAST])
                } else {
                    null
                },
            )
        }
    },
)

/**
 * [KCropState]를 만들어 기억한다. 회전, 접기·펴기, 프로세스 재시작 뒤에도 남는다. [imageSize]가 바뀌면 새로 만든다.
 *
 * @param imageSize 원본 크기(px). 두 변 모두 1 이상이어야 하며, 아니면 [IllegalArgumentException]을 던진다.
 * @param initialAspect 처음 비율 고정
 * @param initial 되살릴 결과. null이면 원본 전체다.
 */
@Composable
public fun rememberKCropState(
    imageSize: IntSize,
    initialAspect: KCropAspect = KCropAspect.Free,
    initial: KCropResult? = null,
): KCropState = rememberSaveable(imageSize, saver = CropStateSaver) { KCropState(imageSize, initialAspect, initial) }

private const val QUARTER_COUNT = 4
private const val MAX_ZOOM = 10f
private const val CROP_KEY_STEP = 0.05f
private const val SAVED_FLIP = 3
private const val SAVED_BOX = 5
private const val SAVED_BOX_LAST = 3
private const val SAVED_ASPECT = 9
private const val SAVED_BASE = 12

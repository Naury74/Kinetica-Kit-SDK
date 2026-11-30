package com.naury.kinetica.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * 편집 항목(스티커, 글자, 이미지 층) 하나의 자리, 크기, 회전. [KTransformBox]가 그리고 바꾼다.
 *
 * 가로와 세로 배율을 따로 가질 수 있다. 보통은 두 배율이 같고, [KResizeMode.Free]로 한 축만 늘이면 달라진다.
 *
 * @param offset 항목 가운데가 놓이는 자리. [KTransformBox] 왼쪽 위를 원점으로 한 px이고, [KZoomCanvas] 안이면 내용 좌표다.
 * @param scaleX 항목 본래 너비에 곱하는 배율. 0보다 커야 한다.
 * @param scaleY 항목 본래 높이에 곱하는 배율. 0보다 커야 한다.
 * @param rotation 가운데를 축으로 시계 방향으로 돌린 각도(도).
 */
@Immutable
public class KTransform(public val offset: Offset, public val scaleX: Float, public val scaleY: Float, public val rotation: Float) {
    /**
     * 가로와 세로를 같은 배율로 키운 변환.
     *
     * @param scale 항목 본래 크기에 곱하는 배율. 0보다 커야 한다.
     */
    public constructor(offset: Offset = Offset.Zero, scale: Float = 1f, rotation: Float = 0f) : this(offset, scale, scale, rotation)

    /**
     * 대표 배율. 두 축이 같으면 그 배율이고, 다르면 두 배율의 기하 평균이라 넓이가 같은 정사각형의 배율이 된다.
     * [copy]로 이 값을 바꾸면 가로세로 비율을 지킨 채 두 축을 함께 키운다.
     */
    public val scale: Float
        get() = if (scaleX == scaleY) scaleX else sqrt(abs(scaleX * scaleY))

    /** 가로와 세로 배율이 같은지. */
    public val isUniform: Boolean get() = scaleX == scaleY

    /** 일부 값만 바꾼 사본. [scale]을 바꾸면 가로세로 비율을 지킨 채 두 축을 같은 비율로 바꾼다. */
    public fun copy(offset: Offset = this.offset, scale: Float = this.scale, rotation: Float = this.rotation): KTransform {
        val now = this.scale
        val k = if (now != 0f && now.isFinite()) scale / now else 1f
        return if (isUniform) KTransform(offset, scale, scale, rotation) else KTransform(offset, scaleX * k, scaleY * k, rotation)
    }

    /** 가로와 세로 배율을 따로 바꾼 사본. */
    public fun withAxisScale(scaleX: Float, scaleY: Float): KTransform = KTransform(offset, scaleX, scaleY, rotation)

    /**
     * 항목 안 좌표를 부모 좌표로 바꾸는 행렬. 항목 안 좌표는 본래 크기 [itemSize](px)의 왼쪽 위가 원점이다.
     * 내보낼 때 같은 변환으로 그리거나, 항목 안 한 점이 화면 어디에 있는지 찾는 데 쓴다.
     */
    public fun toMatrix(itemSize: Size): Matrix = Matrix().apply {
        translate(offset.x, offset.y)
        rotateZ(rotation)
        scale(scaleX, scaleY)
        translate(-itemSize.width / 2f, -itemSize.height / 2f)
    }

    override fun equals(other: Any?): Boolean = other is KTransform &&
        other.offset == offset &&
        other.scaleX == scaleX &&
        other.scaleY == scaleY &&
        other.rotation == rotation

    override fun hashCode(): Int = ((offset.hashCode() * 31 + scaleX.hashCode()) * 31 + scaleY.hashCode()) * 31 + rotation.hashCode()

    override fun toString(): String = if (isUniform) {
        "KTransform(offset=$offset, scale=$scaleX, rotation=$rotation)"
    } else {
        "KTransform(offset=$offset, scaleX=$scaleX, scaleY=$scaleY, rotation=$rotation)"
    }

    public companion object {
        /** `rememberSaveable(stateSaver = KTransform.Saver)`로 화면 회전과 프로세스 재생성 뒤에도 값을 지킨다. */
        public val Saver: Saver<KTransform, Any> = listSaver(
            save = { listOf(it.offset.x, it.offset.y, it.scaleX, it.scaleY, it.rotation) },
            restore = { KTransform(Offset(it[0], it[1]), it[2], it[SAVED_SCALE_Y], it[SAVED_ROTATION]) },
        )
    }
}

/** 항목 변환 상자의 크기 바꾸기 방식. */
public enum class KResizeMode {
    /** 가로세로 비율을 지킨다. 크기 손잡이는 가운데를 축으로 키운다. */
    Uniform,

    /**
     * 가로와 세로를 따로 바꾼다. 네 변 가운데에 손잡이가 더 생기고, 변 손잡이는 그 축만, 크기 손잡이는 두 축을 함께 늘이며
     * 맞은편 변이나 꼭짓점은 제자리에 둔다. 두 손가락과 키보드의 크게, 작게는 비율을 지킨다.
     */
    Free,
}

/** 각도를 -180 이상 180 미만으로 맞춘다. */
internal fun transformDegrees(degrees: Float): Float {
    if (!degrees.isFinite()) return 0f
    val r = (degrees + HALF_TURN) % FULL_TURN
    return (if (r < 0f) r + FULL_TURN else r) - HALF_TURN
}

private const val HALF_TURN = 180f
private const val FULL_TURN = 360f
private const val SAVED_SCALE_Y = 3
private const val SAVED_ROTATION = 4

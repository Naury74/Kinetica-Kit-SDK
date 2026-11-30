package com.naury.kinetica.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix

/**
 * 편집 항목(스티커, 글자, 이미지 층) 하나의 자리, 크기, 회전. [KTransformBox]가 그리고 바꾼다.
 *
 * @param offset 항목 가운데가 놓이는 자리. [KTransformBox] 왼쪽 위를 원점으로 한 px이고, [KZoomCanvas] 안이면 내용 좌표다.
 * @param scale 항목 본래 크기에 곱하는 배율. 0보다 커야 한다.
 * @param rotation 가운데를 축으로 시계 방향으로 돌린 각도(도).
 */
@Immutable
public class KTransform(public val offset: Offset = Offset.Zero, public val scale: Float = 1f, public val rotation: Float = 0f) {
    /** 일부 값만 바꾼 사본 */
    public fun copy(offset: Offset = this.offset, scale: Float = this.scale, rotation: Float = this.rotation): KTransform =
        KTransform(offset, scale, rotation)

    /**
     * 항목 안 좌표를 부모 좌표로 바꾸는 행렬. 항목 안 좌표는 본래 크기 [itemSize](px)의 왼쪽 위가 원점이다.
     * 내보낼 때 같은 변환으로 그리거나, 항목 안 한 점이 화면 어디에 있는지 찾는 데 쓴다.
     */
    public fun toMatrix(itemSize: Size): Matrix = Matrix().apply {
        translate(offset.x, offset.y)
        rotateZ(rotation)
        scale(scale, scale)
        translate(-itemSize.width / 2f, -itemSize.height / 2f)
    }

    override fun equals(other: Any?): Boolean =
        other is KTransform && other.offset == offset && other.scale == scale && other.rotation == rotation

    override fun hashCode(): Int = (offset.hashCode() * 31 + scale.hashCode()) * 31 + rotation.hashCode()

    override fun toString(): String = "KTransform(offset=$offset, scale=$scale, rotation=$rotation)"

    public companion object {
        /** `rememberSaveable(stateSaver = KTransform.Saver)`로 화면 회전과 프로세스 재생성 뒤에도 값을 지킨다. */
        public val Saver: Saver<KTransform, Any> = listSaver(
            save = { listOf(it.offset.x, it.offset.y, it.scale, it.rotation) },
            restore = { KTransform(Offset(it[0], it[1]), it[2], it[SAVED_ROTATION]) },
        )
    }
}

/** 각도를 -180 이상 180 미만으로 맞춘다. */
internal fun transformDegrees(degrees: Float): Float {
    if (!degrees.isFinite()) return 0f
    val r = (degrees + HALF_TURN) % FULL_TURN
    return (if (r < 0f) r + FULL_TURN else r) - HALF_TURN
}

private const val HALF_TURN = 180f
private const val FULL_TURN = 360f
private const val SAVED_ROTATION = 3

package com.naury.kinetica.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.floor

/**
 * [result]대로 이 비트맵을 잘라 새 비트맵을 만든다. 회전, 뒤집기, 미세 회전을 모두 적용하고 픽셀은 이중 선형으로 섞는다.
 * 원본이 크면 시간이 걸리니 메인 스레드 밖에서 부른다.
 *
 * 이 비트맵 가로가 [KCropResult.imageSize]와 다르면(미리 보기는 작은 판으로, 저장은 원본으로 할 때) 그 배율대로 늘려 자르므로
 * 결과 크기도 같은 배율로 커진다. 가로세로 비율은 [KCropResult.imageSize]와 같아야 한다.
 *
 * @return 가로 `outputWidth × 배율`, 세로 `outputHeight × 배율`(안쪽으로 내림, 최소 1px)인 새 비트맵. 원본 밖 픽셀은 투명하다.
 */
public fun ImageBitmap.cropTo(result: KCropResult): ImageBitmap {
    val source = asAndroidBitmap()
    val k = source.width.toFloat() / result.imageSize.width
    // 올리면 영역이 원본 가장자리에 붙었을 때 반 픽셀씩 원본 밖을 집어 가장자리가 반투명해진다.
    val outW = inwardPixels(result.outputWidth * k)
    val outH = inwardPixels(result.outputHeight * k)
    // 하드웨어 비트맵은 Canvas에 그릴 수 없어서 소프트웨어 형식으로 만든다.
    val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    Canvas(output).drawBitmap(source.softwareCopy(), cropMatrix(result, k, outW, outH), Paint(Paint.FILTER_BITMAP_FLAG))
    return output.asImageBitmap()
}

/** 픽셀 수로 안쪽 내림. 399.9999처럼 float 오차로 모자란 값은 400으로 본다. */
internal fun inwardPixels(length: Float): Int = floor(length + PIXEL_SLACK).toInt().coerceAtLeast(1)

/** 원본(배율 [k]) 픽셀을 [outW] × [outH] 결과 픽셀로 옮기는 행렬. */
internal fun cropMatrix(result: KCropResult, k: Float, outW: Int, outH: Int): Matrix {
    val axes = cropAxes(result.quarterTurns, result.flipped, result.angle)
    val c = result.rect.center * k
    val tx = outW / 2f - (axes.a * c.x + axes.b * c.y)
    val ty = outH / 2f - (axes.c * c.x + axes.d * c.y)
    return Matrix().apply { setValues(floatArrayOf(axes.a, axes.b, tx, axes.c, axes.d, ty, 0f, 0f, 1f)) }
}

private fun Bitmap.softwareCopy(): Bitmap = if (config == Bitmap.Config.HARDWARE) copy(Bitmap.Config.ARGB_8888, false) else this

private const val PIXEL_SLACK = 1e-3f

package com.naury.kinetica.render

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.exifinterface.media.ExifInterface
import com.naury.kinetica.core.scene.NodeContent
import com.naury.kinetica.core.scene.SceneDocument
import java.io.IOException
import kotlin.math.sqrt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 이미지 노드의 URI를 읽는 기본 구현. `content://`와 `android.resource://`만 열고, 웹이나 파일 같은 다른 scheme은 열지 않는다(docs 14).
 *
 * 디코딩 전에 크기를 먼저 읽고 [maxPixels] 안으로 줄여서 디코딩한다. EXIF 회전·뒤집기 정보를 반영한다.
 * 권한이 없거나, 열 수 없거나, 이미지가 아니거나, ContentProvider가 예외를 던지거나, 메모리가 모자라면 `null`을 돌려준다.
 * 코루틴 취소는 그대로 전한다. 입출력은 [ioDispatcher]에서 실행한다.
 *
 * @param maxPixels 디코딩한 이미지의 최대 픽셀 수(기본 4MP)
 */
public class ContentImageLoader(
    context: Context,
    private val maxPixels: Int = DEFAULT_MAX_PIXELS,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val resolver: ContentResolver = context.applicationContext.contentResolver

    init {
        require(maxPixels > 0) { "maxPixels는 0보다 커야 합니다." }
    }

    public suspend fun load(uri: String): ImageBitmap? = withContext(ioDispatcher) {
        val parsed = Uri.parse(uri)
        if (parsed.scheme !in ALLOWED_SCHEMES) return@withContext null
        decodeSafely(parsed)
    }

    // 다른 앱의 ContentProvider는 IllegalStateException, UnsupportedOperationException, NullPointerException 등 무엇이든 던질 수 있다.
    // 이미지 하나를 못 읽었다고 호스트 앱이 죽으면 안 되므로 취소만 빼고 모두 실패(null)로 본다. 큰 그림의 메모리 부족도 같다.
    @Suppress("TooGenericExceptionCaught")
    private fun decodeSafely(uri: Uri): ImageBitmap? = try {
        decode(uri)?.asImageBitmap()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: IOException) {
        null
    } catch (_: RuntimeException) {
        null
    } catch (_: OutOfMemoryError) {
        null
    }

    private fun decode(uri: Uri): Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
            val scale = scaleFor(info.size.width, info.size.height)
            if (scale <
                1.0
            ) {
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1),
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            null
        } else {
            var sample = 1
            while (bounds.outWidth.toLong() * bounds.outHeight / (sample.toLong() * sample) > maxPixels) sample *= 2
            val bitmap = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }
            bitmap?.let { applyExif(uri, it) }
        }
    }

    // BitmapFactory는 EXIF 방향을 무시하므로 직접 돌린다. 방향을 읽지 못하면 그대로 둔다.
    private fun applyExif(uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = resolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
        val matrix = exifMatrix(orientation) ?: return bitmap
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also { if (it !== bitmap) bitmap.recycle() }
    }

    private fun scaleFor(width: Int, height: Int): Double {
        val pixels = width.toLong() * height
        return if (pixels <= maxPixels) 1.0 else sqrt(maxPixels.toDouble() / pixels)
    }

    public companion object {
        /** EXIF 방향 값을 그 방향을 바로 세우는 행렬로 바꾼다. 바꿀 필요가 없으면 `null`. */
        internal fun exifMatrix(orientation: Int): Matrix? {
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)

                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(HALF_TURN)

                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)

                ExifInterface.ORIENTATION_TRANSPOSE -> matrix.apply {
                    setRotate(QUARTER_TURN)
                    postScale(-1f, 1f)
                }

                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(QUARTER_TURN)

                ExifInterface.ORIENTATION_TRANSVERSE -> matrix.apply {
                    setRotate(-QUARTER_TURN)
                    postScale(-1f, 1f)
                }

                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-QUARTER_TURN)

                else -> return null
            }
            return matrix
        }

        private const val QUARTER_TURN = 90f
        private const val HALF_TURN = 180f
        public const val DEFAULT_MAX_PIXELS: Int = 4_000_000

        /** [rememberSceneImages]가 한 문서의 이미지를 담아 두는 총 바이트의 기본값. 64 MiB다. */
        public const val DEFAULT_MAX_TOTAL_BYTES: Long = 67_108_864L
        private val ALLOWED_SCHEMES = setOf(ContentResolver.SCHEME_CONTENT, ContentResolver.SCHEME_ANDROID_RESOURCE)
    }
}

/**
 * [document]의 이미지 노드 URI를 [loader]로 읽어 그리기에 쓸 [SceneImageProvider]를 돌려준다. 백그라운드에서 읽고,
 * 읽기가 끝난 이미지부터 다시 그린다. 읽지 못한 이미지는 플레이스홀더로 남는다. 한 번 읽은 이미지는 이 컴포지션에 있는 동안 다시 읽지 않는다.
 * 담아 두는 이미지는 모두 합해 [ContentImageLoader.DEFAULT_MAX_TOTAL_BYTES]를 넘지 않는다.
 */
@Composable
public fun rememberSceneImages(document: SceneDocument, loader: ContentImageLoader? = null): SceneImageProvider =
    rememberSceneImages(document, loader, ContentImageLoader.DEFAULT_MAX_TOTAL_BYTES)

/**
 * [rememberSceneImages]와 같지만 담아 두는 이미지의 총 바이트를 [maxTotalBytes]로 정한다.
 *
 * - 쿼리(`?`)와 프래그먼트(`#`)만 다른 URI는 같은 이미지로 보고 한 번만 읽는다.
 * - 문서가 바뀌면 새 문서에 없는 이미지는 버린다.
 * - 새 이미지를 더하면 [maxTotalBytes]를 넘을 때 그 이미지는 읽지 않고 플레이스홀더로 둔다.
 *
 * @param maxTotalBytes 담아 둘 이미지의 총 바이트(ARGB 4바이트 기준). 0보다 커야 한다.
 * @throws IllegalArgumentException [maxTotalBytes]가 0 이하인 경우
 */
@Composable
public fun rememberSceneImages(document: SceneDocument, loader: ContentImageLoader?, maxTotalBytes: Long): SceneImageProvider {
    require(maxTotalBytes > 0) { "maxTotalBytes는 0보다 커야 합니다: $maxTotalBytes" }
    val context = LocalContext.current
    val actualLoader = remember(loader, context) { loader ?: ContentImageLoader(context) }
    val images = remember(actualLoader) { mutableStateMapOf<String, ImageBitmap>() }
    val skipped = remember(actualLoader) { HashSet<String>() }
    val wanted = remember(document) {
        document.nodes.values.mapNotNull { (it.content as? NodeContent.Image)?.uri }.associateBy(::imageKey)
    }
    LaunchedEffect(wanted, actualLoader, maxTotalBytes) {
        (images.keys - wanted.keys).forEach(images::remove)
        skipped.retainAll(wanted.keys)
        var total = images.values.sumOf(::imageBytes)
        wanted.forEach { (key, uri) ->
            if (key in images || key in skipped) return@forEach
            val image = actualLoader.load(uri)
            val bytes = image?.let(::imageBytes)
            if (image == null || bytes == null || total + bytes > maxTotalBytes) {
                skipped += key
            } else {
                images[key] = image
                total += bytes
            }
        }
    }
    return remember(images) { SceneImageProvider { uri -> images[imageKey(uri)] } }
}

/** 같은 그림을 가리키는 URI를 하나로 묶는 키. 쿼리와 프래그먼트를 뗀다. */
internal fun imageKey(uri: String): String = uri.substringBefore('#').substringBefore('?')

internal fun imageBytes(image: ImageBitmap): Long = image.width.toLong() * image.height * BYTES_PER_PIXEL

private const val BYTES_PER_PIXEL = 4L

package com.naury.kinetica.export

import android.app.ActivityManager
import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.naury.kinetica.core.geometry.Mat3
import com.naury.kinetica.core.scene.NodeContent
import com.naury.kinetica.core.scene.SceneDocument
import com.naury.kinetica.core.scene.SceneGraph
import com.naury.kinetica.motion.TimelineEvaluator
import com.naury.kinetica.render.ContentImageLoader
import com.naury.kinetica.render.SceneFonts
import com.naury.kinetica.render.SceneImageProvider
import com.naury.kinetica.render.drawScene
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * 장면을 PNG로 내보낸다(docs 13). 화면과 같은 [drawScene]으로 그리므로 미리보기와 결과가 같다.
 *
 * 크기 상한과 남은 메모리(Android 8.0 이상은 시스템 메모리, 미리 읽은 이미지 포함)를 먼저 확인한 뒤, 그리기는 [renderDispatcher]에서, 파일 쓰기는 [ioDispatcher]에서 실행한다.
 * 색 공간은 sRGB이고, 알파는 premultiplied가 아닌 PNG 표준을 따른다. 출력 위치는 호스트가 정하며, 공유 기능은 제공하지 않는다.
 *
 * @param images 이미지 노드에 쓸 이미지. `null`이면 내보내기 전에 문서의 `content://` 이미지를 [ContentImageLoader]로 읽는다.
 * @param fonts 텍스트 노드의 글꼴 이름을 실제 글꼴로 바꾼다. 화면에 제공한 [com.naury.kinetica.render.LocalSceneFonts]와 같은 값을 넘긴다.
 */
public class PngExporter(
    context: Context,
    private val images: SceneImageProvider? = null,
    private val fonts: SceneFonts = SceneFonts.Default,
    private val renderDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val fontResolver = createFontFamilyResolver(context.applicationContext)
    private val loader = ContentImageLoader(context, ioDispatcher = ioDispatcher)
    private val activityManager = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager

    /** [output]에 PNG를 쓴다. [output]은 닫지 않는다. */
    public suspend fun export(document: SceneDocument, request: ExportRequest, output: OutputStream): ExportResult {
        val bitmap = when (val rendered = render(document, request)) {
            is Rendered.Image -> rendered.bitmap
            is Rendered.Failed -> return ExportResult.Failure(rendered.error)
        }
        return try {
            withContext(ioDispatcher) {
                val written = bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, output)
                if (written) ExportResult.Success(bitmap.width, bitmap.height) else ExportResult.Failure(ExportError.EncoderFailure)
            }
        } catch (_: IOException) {
            ExportResult.Failure(ExportError.WriteFailed)
        } finally {
            bitmap.recycle()
        }
    }

    /**
     * [target] 파일로 내보낸다. 같은 폴더의 숨김 임시 파일에 먼저 쓴 뒤 이름을 바꾸므로, 실패하거나 취소되면 임시 파일만 지워지고
     * 기존 [target]은 그대로 남는다.
     */
    public suspend fun exportToFile(document: SceneDocument, request: ExportRequest, target: File): ExportResult {
        val temp = File(target.parentFile, ".${target.name}.partial")
        var published = false
        return try {
            val result = withContext(ioDispatcher) { FileOutputStream(temp).use { stream -> export(document, request, stream) } }
            if (result is ExportResult.Success) {
                withContext(ioDispatcher) { if (!temp.renameTo(target)) throw IOException("rename") }
                published = true
            }
            result
        } catch (_: IOException) {
            ExportResult.Failure(ExportError.WriteFailed)
        } finally {
            if (!published) temp.delete()
        }
    }

    /** 호스트가 받은 [uri](예: SAF 문서)에 쓴다. 실패하면 일부만 쓰였을 수 있으므로 정리는 호스트가 한다. */
    public suspend fun exportToUri(document: SceneDocument, request: ExportRequest, resolver: ContentResolver, uri: Uri): ExportResult =
        try {
            withContext(ioDispatcher) {
                val stream = resolver.openOutputStream(uri, "wt") ?: throw IOException("openOutputStream")
                stream.use { export(document, request, it) }
            }
        } catch (_: IOException) {
            ExportResult.Failure(ExportError.WriteFailed)
        } catch (_: SecurityException) {
            ExportResult.Failure(ExportError.WriteFailed)
        }

    /** 그리는 도중에는 입출력을 하지 않도록, 호스트가 이미지를 주지 않았으면 문서의 이미지를 미리 읽어 둔다. 읽은 총량을 함께 돌려준다. */
    private suspend fun imagesFor(document: SceneDocument): Pair<SceneImageProvider, Long> {
        images?.let { return it to 0L }
        val uris = document.nodes.values.mapNotNull { (it.content as? NodeContent.Image)?.uri }.toSet()
        val loaded = HashMap<String, ImageBitmap>()
        var total = 0L
        // 이미지가 많아도 메모리를 다 쓰지 않게 총량 상한을 넘는 이미지는 읽지 않고 빈자리로 그린다.
        for (uri in uris) {
            val image = loader.load(uri)
            val bytes = image?.let { it.width.toLong() * it.height * BYTES_PER_PIXEL } ?: 0L
            if (image != null && total + bytes <= ContentImageLoader.DEFAULT_MAX_TOTAL_BYTES) {
                loaded[uri] = image
                total += bytes
            }
        }
        return SceneImageProvider { loaded[it] } to total
    }

    private suspend fun render(document: SceneDocument, request: ExportRequest): Rendered {
        val artboard = document.artboard
        // 크기가 0이거나 유한하지 않은 artboard는 높이를 계산할 수 없다. 이미지를 읽기 전에 거절한다.
        if (!artboard.width.isPositiveFinite() || !artboard.height.isPositiveFinite()) {
            return Rendered.Failed(ExportError.InvalidSize)
        }
        val (provider, imageBytes) = imagesFor(document)
        return draw(document, request, provider, imageBytes)
    }

    private suspend fun draw(document: SceneDocument, request: ExportRequest, images: SceneImageProvider, imageBytes: Long): Rendered =
        withContext(renderDispatcher) {
            val artboard = document.artboard
            val width = request.widthPx
            val aspect = artboard.height / artboard.width
            val mockup = request.mockup?.let { MockupLayout(it, width, aspect) }
            val height = mockup?.height ?: heightFor(width, aspect)
            val pixels = width.toLong() * height
            when {
                width <= 0 || height <= 0 -> return@withContext Rendered.Failed(ExportError.InvalidSize)

                pixels > request.maxPixels -> return@withContext Rendered.Failed(ExportError.DimensionsExceeded)

                pixels * BYTES_PER_PIXEL + imageBytes > availableMemory() -> return@withContext Rendered.Failed(
                    ExportError.OutOfMemoryPrevented,
                )
            }
            val timeline = document.timelines.firstOrNull()
            val evaluated = if (timeline == null) document else TimelineEvaluator.evaluate(document, timeline, request.timeMs)
            val scene = if (request.transparentBackground) evaluated.copy(artboard = artboard.copy(background = null)) else evaluated
            val image = ImageBitmap(width, height)
            ensureActive()
            val density = Density(1f)
            val measurer = TextMeasurer(fontResolver, density, LayoutDirection.Ltr)
            CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(image), Size(width.toFloat(), height.toFloat())) {
                if (mockup == null) {
                    if (!request.transparentBackground && artboard.background == null) drawRect(Color.White)
                    drawScene(SceneGraph(scene), Mat3.scale(width / artboard.width, height / artboard.height), measurer, images, fonts)
                } else {
                    drawMockup(mockup, scene, measurer, images)
                }
            }
            ensureActive()
            Rendered.Image(image.asAndroidBitmap())
        }

    /** 기기 프레임을 그리고, 화면 영역으로 클리핑해 장면을 그린다. */
    private fun DrawScope.drawMockup(mockup: MockupLayout, scene: SceneDocument, measurer: TextMeasurer, images: SceneImageProvider) {
        with(mockup) { drawBehindScreen() }
        val screen = mockup.screen
        clipPath(Path().apply { addRoundRect(screen) }) {
            if (scene.artboard.background ==
                null
            ) {
                drawRect(Color.White, topLeft = Offset(screen.left, screen.top), size = mockup.screenSize)
            }
            val toScreen = Mat3.translation(screen.left.toDouble(), screen.top.toDouble()) *
                Mat3.scale(screen.width / scene.artboard.width, screen.height / scene.artboard.height)
            drawScene(SceneGraph(scene), toScreen, measurer, images, fonts)
        }
        with(mockup) { drawOverScreen() }
    }

    // Android 8.0부터 비트맵 픽셀은 Java heap이 아니라 네이티브 메모리에 있으므로, 시스템이 저메모리 상태에 들어가기 전까지 남은 양
    // (availMem - threshold)을 쓴다. 그보다 낮은 버전이거나 시스템 값을 얻지 못하면 Java heap 여유를 쓴다.
    // 아주 긴 artboard는 Int를 넘을 수 있으므로 반올림 전에 막는다. 0이면 InvalidSize가 된다.
    private fun heightFor(width: Int, aspect: Double): Int = (width * aspect).let { if (it < Int.MAX_VALUE) it.roundToInt() else 0 }

    private fun Double.isPositiveFinite(): Boolean = this > 0.0 && isFinite()

    private fun availableMemory(): Long {
        val runtime = Runtime.getRuntime()
        val javaHeap = runtime.maxMemory() - (runtime.totalMemory() - runtime.freeMemory())
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return javaHeap
        val info = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(info) ?: return javaHeap
        return if (info.availMem > 0) info.availMem - info.threshold else javaHeap
    }

    private sealed interface Rendered {
        class Image(val bitmap: Bitmap) : Rendered

        class Failed(val error: ExportError) : Rendered
    }

    private companion object {
        const val PNG_QUALITY = 100
        const val BYTES_PER_PIXEL = 4L
    }
}

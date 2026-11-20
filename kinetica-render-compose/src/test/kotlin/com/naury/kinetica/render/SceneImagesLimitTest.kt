package com.naury.kinetica.render

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.naury.kinetica.core.geometry.Size
import com.naury.kinetica.core.scene.Artboard
import com.naury.kinetica.core.scene.NodeContent
import com.naury.kinetica.core.scene.NodeId
import com.naury.kinetica.core.scene.SceneDocument
import com.naury.kinetica.core.scene.SceneNode
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode

/** 다른 앱의 ContentProvider 예외와 이미지 메모리 누적이 앱을 죽이지 않는지 확인한다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SceneImagesLimitTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    private fun png(width: Int, height: Int): ByteArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFF4466FF.toInt()) }
        return ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    }

    private fun scene(vararg uris: String) = SceneDocument(
        documentId = "images",
        artboard = Artboard(100.0, 100.0),
        nodes = uris.mapIndexed { index, uri -> SceneNode(NodeId("i$index"), NodeContent.Image(Size(10.0, 10.0), uri)) }
            .associateBy { it.id },
        rootOrder = uris.indices.map { NodeId("i$it") },
    )

    @Test
    fun `ContentProvider가 IOException 밖의 예외를 던져도 null로 돌려준다`() = runBlocking<Unit> {
        val resolver = shadowOf(context.contentResolver)
        resolver.registerInputStreamSupplier(Uri.parse("content://other/state")) { throw IllegalStateException("provider") }
        resolver.registerInputStreamSupplier(Uri.parse("content://other/unsupported")) { throw UnsupportedOperationException() }
        resolver.registerInputStreamSupplier(Uri.parse("content://other/npe")) { throw NullPointerException() }
        val loader = ContentImageLoader(context, ioDispatcher = Dispatchers.Unconfined)

        assertThat(loader.load("content://other/state")).isNull()
        assertThat(loader.load("content://other/unsupported")).isNull()
        assertThat(loader.load("content://other/npe")).isNull()
    }

    @Test
    fun `쿼리만 다른 URI는 한 번만 읽고 총량을 넘는 이미지는 읽지 않는다`() {
        val reads = AtomicInteger()
        val small = png(20, 20)
        val resolver = shadowOf(context.contentResolver)
        listOf("content://test/a?v=1", "content://test/a?v=2", "content://test/a#x").forEach { uri ->
            resolver.registerInputStreamSupplier(Uri.parse(uri)) {
                reads.incrementAndGet()
                small.inputStream()
            }
        }
        val large = png(40, 40)
        resolver.registerInputStreamSupplier(Uri.parse("content://test/b")) { large.inputStream() }
        val loader = ContentImageLoader(context, ioDispatcher = Dispatchers.Unconfined)
        var provider: SceneImageProvider? = null

        compose.setContent {
            provider = rememberSceneImages(
                scene("content://test/a?v=1", "content://test/a?v=2", "content://test/a#x", "content://test/b"),
                loader,
                maxTotalBytes = 20L * 20 * 4 + 100,
            )
        }
        compose.waitForIdle()

        assertThat(provider!!.image("content://test/a?v=2")).isNotNull()
        assertThat(provider!!.image("content://test/b")).isNull()
        // 디코더가 크기를 먼저 읽느라 같은 URI를 두 번 열 수는 있지만, 쿼리만 다른 URI를 따로 읽지는 않는다.
        assertThat(reads.get()).isAtMost(2)
    }

    @Test
    fun `쿼리와 프래그먼트를 뗀 키로 묶는다`() {
        assertThat(imageKey("content://x/a?w=1#f")).isEqualTo("content://x/a")
        assertThat(imageKey("android.resource://pkg/drawable/a")).isEqualTo("android.resource://pkg/drawable/a")
    }
}

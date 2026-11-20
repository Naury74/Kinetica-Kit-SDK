package com.naury.kinetica.export

import android.app.ActivityManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.naury.kinetica.core.scene.Artboard
import com.naury.kinetica.core.scene.SceneDocument
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode

/** 크기를 알 수 없는 문서와 시스템 메모리가 모자란 경우 예외 대신 실패 결과를 돌려주는지 확인한다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PngExporterLimitsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun export(document: SceneDocument, request: ExportRequest): ExportResult = runBlocking {
        PngExporter(context, renderDispatcher = Dispatchers.Unconfined, ioDispatcher = Dispatchers.Unconfined)
            .export(document, request, ByteArrayOutputStream())
    }

    @Test
    fun `크기가 0인 artboard는 예외 없이 InvalidSize로 실패한다`() {
        val empty = SceneDocument.empty(Artboard(0.0, 0.0))

        assertThat(export(empty, ExportRequest(widthPx = 100))).isEqualTo(ExportResult.Failure(ExportError.InvalidSize))
        assertThat(
            export(empty, ExportRequest(widthPx = 100, mockup = MockupFrame())),
        ).isEqualTo(ExportResult.Failure(ExportError.InvalidSize))
    }

    @Test
    fun `시스템 메모리가 모자라면 Java heap이 남아 있어도 만들기 전에 실패한다`() {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        shadowOf(manager).setMemoryInfo(
            ActivityManager.MemoryInfo().apply {
                availMem = 2_000_000L
                threshold = 1_000_000L
            },
        )

        val result = export(SceneDocument.empty(Artboard(100.0, 100.0)), ExportRequest(widthPx = 1_000))

        assertThat(result).isEqualTo(ExportResult.Failure(ExportError.OutOfMemoryPrevented))
    }
}

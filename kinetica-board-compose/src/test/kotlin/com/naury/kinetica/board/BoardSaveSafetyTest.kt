package com.naury.kinetica.board

import com.google.common.truth.Truth.assertThat
import com.naury.kinetica.serialization.DecodeResult
import com.naury.kinetica.serialization.SceneCodec
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** 손상된 저장본과 저장 실패가 앱 시작이나 화면 전환에서 앱을 죽이지 않는지 확인한다. */
@RunWith(RobolectricTestRunner::class)
class BoardSaveSafetyTest {
    private val catalog = listOf(
        BoardWidget("sales", "매출", widthDp = 200f, heightDp = 100f),
        BoardWidget("orders", "주문", widthDp = 120f, heightDp = 80f),
        BoardWidget("memo", "메모", multiple = true, placedByDefault = false),
    )

    @Test
    fun `저장본 묶음에 형식이 틀린 위젯 id가 있으면 그 위젯만 버리고 연다`() {
        val state = KineticaBoardState.create(catalog)
        state.stack("sales", "orders")!!
        val original = state.toJson()
        val corrupted = original.replace("\\\"id\\\":\\\"orders\\\"", "\\\"id\\\":\\\"bad id/..\\\"")

        val reopened = KineticaBoardState.create(catalog, saved = corrupted)

        assertThat(corrupted).isNotEqualTo(original)
        assertThat(reopened.placedKeys).contains("sales")
    }

    @Test
    fun `저장 한도를 넘거나 저장소가 예외를 던져도 저장만 건너뛴다`() {
        val codec = SceneCodec()
        val start = KineticaBoardState.create(catalog)
        val document = (codec.decode(start.toJson()) as DecodeResult.Success).document
        val used = document.extensions.entries.sumOf { (key, value) -> key.toByteArray().size + value.toByteArray().size }
        val blobKey = "host.blob"
        val saved = codec.encode(document.copy(extensions = document.extensions + (blobKey to "x".repeat(262_144 - used - blobKey.length))))
        val saves = mutableListOf<String>()
        val storage = object : BoardStorage {
            override fun load(): String = saved

            override fun save(json: String) {
                saves += json
            }
        }
        val holder = BoardStateHolder(KineticaBoardState.create(catalog, saved = storage.load()), storage)
        // 여러 개 놓는 위젯을 더하면 저장할 번호 기록이 늘어 확장 데이터 한도를 넘는다.
        holder.state.addItem("memo")
        val throwing = BoardStateHolder(
            KineticaBoardState.create(catalog),
            object : BoardStorage {
                override fun load(): String? = null

                override fun save(json: String): Unit = error("disk")
            },
        )
        throwing.state.add("memo")

        assertThat(holder.save()).isFalse()
        assertThat(saves).isEmpty()
        assertThat(throwing.save()).isFalse()
    }
}

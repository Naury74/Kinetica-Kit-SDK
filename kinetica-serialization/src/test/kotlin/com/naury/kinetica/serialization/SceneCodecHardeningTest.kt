package com.naury.kinetica.serialization

import com.google.common.truth.Truth.assertThat
import com.naury.kinetica.core.geometry.Size
import com.naury.kinetica.core.scene.InstanceOf
import com.naury.kinetica.core.scene.NodeContent
import com.naury.kinetica.core.scene.SceneDocument
import com.naury.kinetica.core.scene.SceneLimits
import com.naury.kinetica.core.scene.SceneNode
import com.naury.kinetica.core.scene.ViolationCode
import com.naury.kinetica.core.testing.TestScenes
import com.naury.kinetica.core.testing.TestScenes.id
import com.naury.kinetica.core.testing.TestScenes.rect
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.junit.Test

/** 서버에서 온 문서가 메모리를 다 쓰거나 예외로 앱을 죽이지 못하는지 확인한다. */
class SceneCodecHardeningTest {
    private fun frame(id: String, children: List<String>, parent: String? = null, component: String? = null, main: String? = null) =
        SceneNode(
            id(id),
            NodeContent.Frame(Size(100.0, 100.0), children.map(::id)),
            parentId = parent?.let(::id),
            component = component,
            instanceOf = main?.let { InstanceOf(id(it)) },
        )

    private fun invalidCodes(result: DecodeResult) = ((result as DecodeResult.Failure).error as SceneLoadError.Invalid).violations.map {
        it.code
    }

    @Test
    fun `작은 원소가 아주 많은 JSON은 트리를 만들기 전에 거절한다`() {
        val zeros = List(2_000) { "0" }.joinToString(",")
        val text = "{\"schemaVersion\":1,\"extra\":[$zeros]}"

        val result = SceneCodec(
            SceneLimits.Default,
            SceneCodec.DEFAULT_MAX_JSON_BYTES,
            SceneMigrations.None,
            maxJsonTokens = 1_000,
        ).decode(text)

        assertThat(((result as DecodeResult.Failure).error as SceneLoadError.Malformed).path).isEqualTo("$")
    }

    @Test
    fun `기본 코덱도 바이트 한도 안의 수백만 원소 배열을 거절한다`() {
        val text = buildString {
            append("{\"schemaVersion\":1,\"extra\":[")
            repeat(1_500_000) { append(if (it == 0) "0" else ",0") }
            append("]}")
        }

        assertThat(SceneCodec().decode(text)).isInstanceOf(DecodeResult.Failure::class.java)
    }

    @Test
    fun `노드 수가 한도에 가까운 정상 문서는 기본 값 개수 한도 안에 든다`() {
        val nodes = (0 until 9_000).map { rect("r$it") }
        val document = TestScenes.document(nodes)
        val codec = SceneCodec()

        val text = codec.encode(document)

        assertThat(jsonShape(text).tokens).isLessThan(SceneCodec.DEFAULT_MAX_JSON_TOKENS.toLong())
        assertThat(codec.decode(text)).isInstanceOf(DecodeResult.Success::class.java)
    }

    @Test
    fun `서로를 품는 컴포넌트 문서는 펼치지 않고 실패 결과로 돌려준다`() {
        val aKids = (0 until 50).map { "ab$it" }
        val bKids = (0 until 50).map { "ba$it" }
        val document = TestScenes.document(
            listOf(frame("a", aKids, component = "A"), frame("b", bKids, component = "B")) +
                aKids.map { frame(it, emptyList(), parent = "a", main = "b") } +
                bKids.map { frame(it, emptyList(), parent = "b", main = "a") },
        )
        val codec = SceneCodec()

        assertThat(invalidCodes(codec.decode(codec.encode(document)))).containsExactly(ViolationCode.TooManyNodes)
    }

    @Test
    fun `인스턴스를 펼치면 노드 한도를 넘는 문서는 실패 결과다`() {
        val kids = (0 until 40).map { "k$it" }
        val uses = (0 until 40).map { "u$it" }
        val document = TestScenes.document(
            listOf(frame("main", kids, component = "Card")) + kids.map { rect(it, parent = "main") } +
                uses.map { frame(it, emptyList(), main = "main") },
        )
        val codec = SceneCodec(SceneLimits(maxNodes = 500))

        assertThat(invalidCodes(codec.decode(SceneCodec().encode(document)))).containsExactly(ViolationCode.TooManyNodes)
    }

    @Test
    fun `읽는 도중 예상 밖의 예외가 나도 던지지 않고 실패 결과를 돌려준다`() {
        val json = SceneCodec().encode(TestScenes.sample())
        val root = kotlinx.serialization.json.Json.parseToJsonElement(json) as JsonObject
        // 마이그레이션이 돌려준 트리에서 schemaVersion 말고 다른 값을 꺼내면 예외가 나게 한다.
        val exploding = object : AbstractMap<String, JsonElement>() {
            override val entries: Set<Map.Entry<String, JsonElement>> get() = error("망가진 트리")

            override fun get(key: String): JsonElement? = if (key == "schemaVersion") root[key] else error("망가진 트리")

            override fun containsKey(key: String): Boolean = key == "schemaVersion"
        }
        val migrations = SceneMigrations(mapOf(0 to SceneMigration { JsonObject(exploding) }))
        val codec = SceneCodec(SceneLimits.Default, SceneCodec.DEFAULT_MAX_JSON_BYTES, migrations)
        val old = json.replaceFirst("\"schemaVersion\":1", "\"schemaVersion\":0")

        assertThat(codec.decode(old)).isInstanceOf(DecodeResult.Failure::class.java)
    }

    @Test
    fun `원격 코덱은 기기 안의 사진과 파일 URI를 막고 허용한 authority만 받는다`() {
        fun image(uri: String) = TestScenes.document(listOf(SceneNode(id("img"), NodeContent.Image(Size(10.0, 10.0), uri))))
        val local = SceneCodec()
        val remote = SceneCodec.remote()
        val allowing = SceneCodec.remote(contentAuthorities = setOf("com.example.app.images"))

        val photo = local.encode(image("content://media/external/images/media/1"))
        val ownProvider = local.encode(image("content://com.example.app.images/banner/1"))
        val spoofed = local.encode(image("content://com.example.app.images@media/external/1"))
        val resource = local.encode(image("android.resource://com.example.app/drawable/banner"))

        assertThat(local.decode(photo)).isInstanceOf(DecodeResult.Success::class.java)
        assertThat(invalidCodes(remote.decode(photo))).containsExactly(ViolationCode.InvalidUri)
        assertThat(invalidCodes(remote.decode(ownProvider))).containsExactly(ViolationCode.InvalidUri)
        assertThat(allowing.decode(ownProvider)).isInstanceOf(DecodeResult.Success::class.java)
        assertThat(invalidCodes(allowing.decode(photo))).containsExactly(ViolationCode.InvalidUri)
        assertThat(invalidCodes(allowing.decode(spoofed))).containsExactly(ViolationCode.InvalidUri)
        assertThat(remote.decode(resource)).isInstanceOf(DecodeResult.Success::class.java)
    }

    @Test
    fun `원격 코덱은 인스턴스 오버라이드의 이미지 URI도 막는다`() {
        val main = SceneNode(id("card"), NodeContent.Frame(Size(10.0, 10.0), listOf(id("pic"))), component = "Card")
        val pic =
            SceneNode(id("pic"), NodeContent.Image(Size(10.0, 10.0), "android.resource://com.example/drawable/a"), parentId = id("card"))
        val use = SceneNode(
            id("use"),
            NodeContent.Frame(Size(10.0, 10.0)),
            instanceOf = InstanceOf(
                id("card"),
                mapOf(id("pic") to com.naury.kinetica.core.scene.Override(imageUri = "content://media/external/1")),
            ),
        )
        val text = SceneCodec().encode(TestScenes.document(listOf(main, pic, use)))

        assertThat(invalidCodes(SceneCodec.remote().decode(text))).contains(ViolationCode.InvalidUri)
    }

    @Test
    fun `번들은 장면을 다시 문자열로 만들지 않고 읽으며 전체 값 개수 한도를 지킨다`() {
        val codec = SceneCodec(SceneLimits.Default, SceneCodec.DEFAULT_MAX_JSON_BYTES, SceneMigrations.None, maxJsonTokens = 1_000)
        val bundles = SceneBundleCodec(codec)
        val zeros = List(2_000) { "0" }.joinToString(",")
        val text = "{\"bundleVersion\":1,\"scenes\":{\"home\":{\"schemaVersion\":1,\"extra\":[$zeros]}}}"
        val home = TestScenes.sample()

        assertThat(bundles.decode(text.toByteArray())).isInstanceOf(BundleDecodeResult.Failure::class.java)
        val ok = bundles.decode(bundles.encode(mapOf("home" to home)).toByteArray()) as BundleDecodeResult.Success
        assertThat(ok.scenes.getValue("home")).isEqualTo(DecodeResult.Success(home))
        val notObject = bundles.decode("{\"bundleVersion\":1,\"scenes\":{\"home\":[1]}}".toByteArray()) as BundleDecodeResult.Success
        assertThat(notObject.scenes.getValue("home")).isInstanceOf(DecodeResult.Failure::class.java)
    }

    @Test
    fun `원격 코덱도 이미지 없는 보통 문서는 그대로 읽는다`() {
        val document: SceneDocument = TestScenes.sample()

        assertThat(SceneCodec.remote().decode(SceneCodec().encode(document))).isEqualTo(DecodeResult.Success(document))
    }
}

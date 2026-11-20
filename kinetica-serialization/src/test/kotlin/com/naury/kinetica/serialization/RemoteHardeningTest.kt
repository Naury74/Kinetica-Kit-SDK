package com.naury.kinetica.serialization

import com.google.common.truth.Truth.assertThat
import com.naury.kinetica.core.geometry.Transform2D
import com.naury.kinetica.core.scene.SceneDocument
import com.naury.kinetica.core.testing.TestScenes
import com.naury.kinetica.core.testing.TestScenes.id
import java.security.KeyPair
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** 서버 응답과 호스트 콜백이 이상해도 로더가 앱을 죽이거나 캐시를 망가뜨리지 않는지 확인한다. */
class RemoteHardeningTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val codec = SceneCodec()
    private val bundles = SceneBundleCodec()
    private val first = TestScenes.sample()
    private val second = first.copy(
        nodes = first.nodes + (id("a") to first.nodes.getValue(id("a")).copy(transform = Transform2D(translationX = 9.0))),
    )

    private fun body(document: SceneDocument, etag: String? = null) = SceneFetch.Body(codec.encode(document).toByteArray(), etag)

    private fun bundle(scenes: Map<String, SceneDocument>, etag: String? = null) =
        SceneFetch.Body(bundles.encode(scenes).toByteArray(), etag)

    private fun keys(): KeyPair = java.security.KeyPairGenerator.getInstance("EC").apply { initialize(256) }.generateKeyPair()

    private fun sign(pair: KeyPair, bytes: ByteArray) = java.security.Signature.getInstance("SHA256withECDSA").run {
        initSign(pair.private)
        update(bytes)
        sign()
    }

    @Test
    fun `검사기나 accept가 예외를 던지면 확인 실패와 거절로 처리한다`() = runTest {
        val throwingVerifier = RemoteSceneLoader({ body(second) }, fallback = first, verifier = { _, _ -> error("키 저장소 오류") })
        val throwingAccept = RemoteSceneLoader({ body(second) }, fallback = first, accept = { error("호스트 버그") })

        assertThat(throwingVerifier.refresh()).isEqualTo(RemoteSceneState.Ready(first, SceneOrigin.Fallback, RemoteSceneError.Unverified))
        assertThat(throwingAccept.refresh()).isEqualTo(RemoteSceneState.Ready(first, SceneOrigin.Fallback, RemoteSceneError.Rejected))
    }

    @Test
    fun `문서가 직접 넣은 ETag와 제어 문자가 든 ETag는 캐시에 남지 않고 다음 요청에 보내지 않는다`() = runTest {
        val files = FileSceneRepository(folder.root, ioDispatcher = StandardTestDispatcher(testScheduler))
        val poisonedCache = RemoteSceneCache(files, "home")
        val brokenCache = RemoteSceneCache(files, "promo")
        val poisoned = second.copy(extensions = mapOf("kinetica.remote.etag" to "attacker-chosen"))
        val sent = mutableListOf<String?>()
        fun restart(cache: RemoteSceneCache) = RemoteSceneLoader({ etag ->
            sent += etag
            SceneFetch.NotModified
        }, cache)

        val state = RemoteSceneLoader({ body(poisoned) }, poisonedCache).refresh() as RemoteSceneState.Ready
        val headerBreaking = RemoteSceneLoader({ body(second, "v1\r\nX: y") }, brokenCache).refresh()
        restart(poisonedCache).refresh()
        restart(brokenCache).refresh()

        assertThat(state.document.extensions).doesNotContainKey("kinetica.remote.etag")
        assertThat(headerBreaking).isEqualTo(RemoteSceneState.Ready(second, SceneOrigin.Network))
        assertThat(sent).containsExactly(null, null)
    }

    @Test
    fun `서명에 화면 id와 유효 기간을 묶으면 다른 화면의 응답이나 만료된 응답을 거절한다`() {
        val pair = keys()
        val bytes = codec.encode(first).toByteArray()
        val period = SignedPeriod(issuedAtEpochMs = 1_000_000L, expiresAtEpochMs = 2_000_000L)
        var now = 1_500_000L
        val verifier = SceneVerifier.boundSignature(pair.public, "home", clock = { now })
        fun bodyFor(sceneId: String, signedPeriod: SignedPeriod?) =
            SceneFetch.Body(bytes, null, sign(pair, SceneVerifier.boundMessage(sceneId, period, bytes)), signedPeriod)

        assertThat(verifier.verify(bodyFor("home", period))).isTrue()
        assertThat(verifier.verify(bodyFor("promo", period))).isFalse()
        assertThat(verifier.verify(bodyFor("home", null))).isFalse()
        assertThat(verifier.verify(bodyFor("home", period.copy(expiresAtEpochMs = 3_000_000L)))).isFalse()
        // 본문만 서명한 응답은 묶인 검사를 통과하지 못한다.
        assertThat(verifier.verify(SceneFetch.Body(bytes, signature = sign(pair, bytes)))).isFalse()
        now = 2_000_001L
        assertThat(verifier.verify(bodyFor("home", period))).isFalse()
        // 기존 검사기는 새 함수에서도 그대로 동작한다.
        assertThat(SceneVerifier.signature(pair.public).verify(SceneFetch.Body(bytes, signature = sign(pair, bytes)))).isTrue()
    }

    @Test
    fun `묶은 서명을 쓰는 로더는 유효한 응답만 받는다`() = runTest {
        val pair = keys()
        val bytes = codec.encode(second).toByteArray()
        val period = SignedPeriod(0L, Long.MAX_VALUE)
        val good = SceneFetch.Body(bytes, null, sign(pair, SceneVerifier.boundMessage("home", period, bytes)), period)
        val responses = ArrayDeque(listOf(SceneFetch.Body(bytes, signature = sign(pair, bytes)), good))
        val loader =
            RemoteSceneLoader({ responses.removeFirst() }, fallback = first, verifier = SceneVerifier.boundSignature(pair.public, "home"))

        assertThat(loader.refresh()).isEqualTo(RemoteSceneState.Ready(first, SceneOrigin.Fallback, RemoteSceneError.Unverified))
        assertThat(loader.refresh()).isEqualTo(RemoteSceneState.Ready(second, SceneOrigin.Network))
    }

    @Test
    fun `번들 캐시 이름이 화면 id와 겹치지 않아 bundle과 meta라는 화면도 다시 켠 뒤 꺼낸다`() = runTest {
        val cache = RemoteSceneCache(FileSceneRepository(folder.root, ioDispatcher = StandardTestDispatcher(testScheduler)), "shop")
        RemoteSceneBundleLoader({ bundle(mapOf("bundle" to first, "meta" to second), "v1") }, cache).refresh()
        var sent: String? = null
        val restarted = RemoteSceneBundleLoader({ etag ->
            sent = etag
            SceneFetch.NotModified
        }, cache)

        restarted.refresh()

        assertThat(restarted.state("bundle").first()).isEqualTo(RemoteSceneState.Ready(first, SceneOrigin.Cache))
        assertThat(restarted.state("meta").first()).isEqualTo(RemoteSceneState.Ready(second, SceneOrigin.Cache))
        assertThat(sent).isEqualTo("v1")
    }

    @Test
    fun `깨지거나 거절된 화면이 있으면 ETag를 저장하지도 보내지도 않는다`() = runTest {
        val cache = RemoteSceneCache(FileSceneRepository(folder.root, ioDispatcher = StandardTestDispatcher(testScheduler)), "shop")
        val homeJson = codec.encode(first)
        val broken = "{\"bundleVersion\":1,\"scenes\":{\"home\":$homeJson,\"promo\":{\"schemaVersion\":\"x\"}}}"
        val sent = mutableListOf<String?>()
        val loader = RemoteSceneBundleLoader({ etag ->
            sent += etag
            SceneFetch.Body(broken.toByteArray(), "v1")
        }, cache, settings = RemoteBundleSettings(minRefreshIntervalMs = 0))

        loader.refresh()
        loader.refresh()
        var restartedSent: String? = "unset"
        RemoteSceneBundleLoader({ etag ->
            restartedSent = etag
            SceneFetch.NotModified
        }, cache).refresh()

        assertThat(sent).containsExactly(null, null).inOrder()
        assertThat(restartedSent).isNull()
    }

    @Test
    fun `번들에 없는 화면은 받은 뒤 NotInBundle로 실패한다`() = runTest {
        val loader = RemoteSceneBundleLoader({ bundle(mapOf("home" to first)) })

        assertThat(loader.state("promo").first()).isEqualTo(RemoteSceneState.Loading)
        loader.refresh()

        assertThat(loader.state("promo").first()).isEqualTo(RemoteSceneState.Failed(RemoteSceneError.NotInBundle))
        assertThat(loader.state("home").first()).isEqualTo(RemoteSceneState.Ready(first, SceneOrigin.Network))
    }

    @Test
    fun `긴 캐시 이름은 줄여 저장하고 다시 꺼낸다`() = runTest {
        val repository = FileSceneRepository(folder.root, ioDispatcher = StandardTestDispatcher(testScheduler))
        val cache = RemoteSceneCache(repository, "p".repeat(120))
        val sceneId = "s".repeat(60)
        RemoteSceneBundleLoader({ bundle(mapOf(sceneId to first), "v1") }, cache).refresh()

        val restarted = RemoteSceneBundleLoader({ SceneFetch.Failed }, cache)
        restarted.refresh()

        assertThat((restarted.state(sceneId).first() as RemoteSceneState.Ready).origin).isEqualTo(SceneOrigin.Cache)
        assertThat(repository.list().all { it.length <= 128 }).isTrue()
    }

    @Test
    fun `한 화면의 accept 예외는 다른 화면에 퍼지지 않는다`() = runTest {
        val loader = RemoteSceneBundleLoader(
            { bundle(mapOf("home" to first, "promo" to second)) },
            accept = { sceneId, _ -> if (sceneId == "promo") error("호스트 버그") else true },
        )

        loader.refresh()

        assertThat(loader.state("home").first()).isEqualTo(RemoteSceneState.Ready(first, SceneOrigin.Network))
        assertThat(loader.state("promo").first()).isEqualTo(RemoteSceneState.Failed(RemoteSceneError.Rejected))
    }

    @Test
    fun `같은 id를 동시에 저장해도 서로의 임시 파일을 덮어쓰지 않는다`() = runBlocking {
        val repository = FileSceneRepository(folder.root, ioDispatcher = Dispatchers.IO)

        val results = (0 until 32).map { index ->
            async(Dispatchers.IO) { repository.save("home", if (index % 2 == 0) first else second) }
        }.awaitAll()

        assertThat(results.toSet()).containsExactly(SaveResult.Saved)
        assertThat(repository.load("home")).isInstanceOf(LoadResult.Loaded::class.java)
        assertThat(folder.root.list()!!.filter { it.endsWith(".partial") }).isEmpty()
    }
}

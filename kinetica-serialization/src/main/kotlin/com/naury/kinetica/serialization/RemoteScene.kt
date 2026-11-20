package com.naury.kinetica.serialization

import com.naury.kinetica.core.scene.SceneDocument
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * 서버에서 장면 JSON을 받아 오는 호스트 구현. SDK는 HTTP 클라이언트를 정하지 않으므로 호스트가 OkHttp나 Ktor 같은 클라이언트로 구현한다.
 *
 * @param etag 지난번 응답의 ETag. 내용이 그대로면 서버는 [SceneFetch.NotModified]를 돌려줄 수 있다.
 */
public fun interface SceneFetcher {
    public suspend fun fetch(etag: String?): SceneFetch
}

/** [SceneFetcher]의 결과. */
public sealed interface SceneFetch {
    /**
     * 받은 UTF-8 JSON 본문과 다음 요청에 보낼 ETag.
     *
     * @param signature 서버가 본문에 붙인 서명. 응답 헤더 등에서 꺼낸 바이트이며 [SceneVerifier]가 확인한다.
     */
    public class Body(public val bytes: ByteArray, public val etag: String? = null, public val signature: ByteArray? = null) : SceneFetch {
        /** 서버가 서명에 함께 넣은 발급 시각과 만료 시각. [SceneVerifier.boundSignature]가 확인한다. 없으면 `null`이다. */
        public var signedPeriod: SignedPeriod? = null
            private set

        /**
         * 서명 범위에 화면 id와 유효 기간을 넣는 서버가 쓴다. [signedPeriod]는 응답 헤더 등에서 꺼낸 값이다.
         */
        public constructor(bytes: ByteArray, etag: String?, signature: ByteArray?, signedPeriod: SignedPeriod?) :
            this(bytes, etag, signature) {
            this.signedPeriod = signedPeriod
        }
    }

    /** 지난번과 내용이 같다. 현재 문서를 그대로 쓴다. */
    public data object NotModified : SceneFetch

    /** 네트워크 또는 서버 오류. 원인은 호스트가 기록하고, SDK는 현재 문서를 유지한다. */
    public data object Failed : SceneFetch
}

/**
 * 받은 본문이 신뢰할 수 있는 서버에서 왔는지 확인한다. `false`를 돌려주면 본문을 파싱하지 않고 버린다.
 * 앱 저장소의 캐시는 이미 확인을 거친 본문이므로 다시 확인하지 않는다.
 */
public fun interface SceneVerifier {
    public fun verify(bytes: ByteArray, signature: ByteArray?): Boolean

    /**
     * 받은 응답 전체를 확인한다. 로더는 이 함수를 부른다. 기본 구현은 [verify]에 본문과 서명만 넘기므로 기존 구현은 그대로 동작한다.
     * 서명 범위에 화면 id나 유효 기간을 넣으려면 이 함수를 구현하거나 [boundSignature]를 쓴다.
     */
    public fun verify(body: SceneFetch.Body): Boolean = verify(body.bytes, body.signature)

    public companion object {
        /**
         * 서명이 본문만이 아니라 화면 id와 유효 기간까지 덮게 한다. 오래된 응답을 다시 보내거나(재전송) 다른 화면의 응답으로 바꿔치기하는 것을 막는다.
         * 서버는 다음 바이트열에 서명하고, 서명과 [SignedPeriod]를 함께 내려준다.
         *
         * ```
         * "kinetica-scene-v1\n" + sceneId + "\n" + issuedAtEpochMs + "\n" + expiresAtEpochMs + "\n" + 본문 바이트
         * ```
         *
         * [SceneFetch.Body.signedPeriod]가 없거나, 지금 시각이 발급 시각보다 [maxClockSkewMs] 넘게 이르거나 만료 시각을 지났으면 거절한다.
         * 만료 전의 같은 응답을 다시 보내는 것까지 막지는 못하므로 유효 기간은 짧게 둔다.
         *
         * @param sceneId 이 검사기가 받을 화면 id. 서버와 정한 값이며, 번들이면 번들 이름을 쓴다.
         * @param clock 현재 시각(epoch ms)을 돌려주는 함수
         */
        @JvmStatic
        @JvmOverloads
        public fun boundSignature(
            publicKey: java.security.PublicKey,
            sceneId: String,
            algorithm: String = "SHA256withECDSA",
            maxClockSkewMs: Long = DEFAULT_CLOCK_SKEW_MS,
            clock: () -> Long = System::currentTimeMillis,
        ): SceneVerifier = BoundSignatureVerifier(publicKey, sceneId, algorithm, maxClockSkewMs, clock)

        /** [boundSignature]가 서명하는 바이트열. 서버 쪽 서명 코드를 시험할 때 쓴다. */
        @JvmStatic
        public fun boundMessage(sceneId: String, period: SignedPeriod, bytes: ByteArray): ByteArray =
            "$BOUND_PREFIX$sceneId\n${period.issuedAtEpochMs}\n${period.expiresAtEpochMs}\n".toByteArray(Charsets.UTF_8) + bytes

        /**
         * [publicKey]로 [SceneFetch.Body.signature]를 확인한다. 서명이 없거나 형식이 잘못되었으면 `false`를 돌려준다.
         *
         * @param algorithm `java.security.Signature` 알고리즘 이름. 기본값은 `SHA256withECDSA`이고, RSA 키라면 `SHA256withRSA`를 쓴다.
         */
        @JvmStatic
        @JvmOverloads
        public fun signature(publicKey: java.security.PublicKey, algorithm: String = "SHA256withECDSA"): SceneVerifier =
            SceneVerifier { bytes, signature ->
                signature != null && runCatching {
                    java.security.Signature.getInstance(algorithm).run {
                        initVerify(publicKey)
                        update(bytes)
                        verify(signature)
                    }
                }.getOrDefault(false)
            }

        /**
         * 공개 키를 교체하는 기간에 쓴다. [publicKeys] 중 하나라도 서명과 맞으면 통과시킨다.
         * 새 키로 서명하기 전에 새 키를 추가한 앱을 먼저 배포하고, 사용자가 모두 업데이트한 뒤 이전 키를 뺀다. 빈 목록이면 모든 본문을 거절한다.
         */
        @JvmStatic
        @JvmOverloads
        public fun anyOf(publicKeys: List<java.security.PublicKey>, algorithm: String = "SHA256withECDSA"): SceneVerifier {
            val verifiers = publicKeys.map { signature(it, algorithm) }
            return SceneVerifier { bytes, signature -> verifiers.any { it.verify(bytes, signature) } }
        }
    }
}

/**
 * 서명에 함께 넣은 유효 기간. 서버가 응답 헤더 등으로 내려준다([SceneVerifier.boundSignature]).
 *
 * @property issuedAtEpochMs 발급 시각(epoch ms)
 * @property expiresAtEpochMs 만료 시각(epoch ms). [issuedAtEpochMs]보다 늦어야 한다.
 */
public data class SignedPeriod(val issuedAtEpochMs: Long, val expiresAtEpochMs: Long)

private const val DEFAULT_CLOCK_SKEW_MS = 300_000L
private const val BOUND_PREFIX = "kinetica-scene-v1\n"

private class BoundSignatureVerifier(
    private val publicKey: java.security.PublicKey,
    private val sceneId: String,
    private val algorithm: String,
    private val maxClockSkewMs: Long,
    private val clock: () -> Long,
) : SceneVerifier {
    // 유효 기간 없이 본문만 확인하는 경로로는 통과시키지 않는다.
    override fun verify(bytes: ByteArray, signature: ByteArray?): Boolean = false

    override fun verify(body: SceneFetch.Body): Boolean {
        val period = body.signedPeriod ?: return false
        val signature = body.signature ?: return false
        val now = clock()
        val inPeriod = period.expiresAtEpochMs > period.issuedAtEpochMs &&
            now >= period.issuedAtEpochMs - maxClockSkewMs && now < period.expiresAtEpochMs
        if (!inPeriod) return false
        return SceneVerifier.signature(publicKey, algorithm).verify(SceneVerifier.boundMessage(this.sceneId, period, body.bytes), signature)
    }
}

/**
 * 받은 문서를 캐시할 저장소와 문서 id. [id]는 [com.naury.kinetica.core.scene.NodeId]와 같은 규칙을 따르며 화면마다 달라야 한다.
 * 같은 저장소를 쓰는 로더끼리 [id]가 겹치면 서로의 캐시를 덮어쓰므로 id를 꼭 정해 넘긴다.
 */
public data class RemoteSceneCache(val repository: SceneRepository, val id: String = DEFAULT_ID) {
    /** 기본 id(`remote-scene`)를 쓴다. 로더가 둘 이상이면 캐시가 섞이므로 id를 받는 생성자를 쓴다. */
    @Deprecated("로더마다 다른 id를 넘기세요. 기본 id는 다른 로더의 캐시와 섞입니다.", ReplaceWith("RemoteSceneCache(repository, id)"))
    public constructor(repository: SceneRepository) : this(repository, DEFAULT_ID)

    private companion object {
        const val DEFAULT_ID = "remote-scene"
    }
}

/** 현재 보여 주는 문서의 출처. */
public enum class SceneOrigin {
    /** 호스트가 앱에 넣어 둔 기본 문서. */
    Fallback,

    /** 지난번에 받아 캐시해 둔 문서. */
    Cache,

    /** 이번에 서버에서 받은 문서. */
    Network,
}

/** [RemoteSceneLoader]의 상태. */
public sealed interface RemoteSceneState {
    /** 아직 보여 줄 문서가 없다. 캐시도 기본 문서도 없이 첫 요청을 기다리는 중이다. */
    public data object Loading : RemoteSceneState

    /**
     * 보여 줄 문서가 있다. [lastError]는 마지막 새로 고침이 실패한 이유이며, 실패해도 이전 문서를 유지한다.
     */
    public data class Ready(val document: SceneDocument, val origin: SceneOrigin, val lastError: RemoteSceneError? = null) :
        RemoteSceneState

    /** 보여 줄 문서가 없고 서버에서 받는 것도 실패했다. */
    public data class Failed(val error: RemoteSceneError) : RemoteSceneState
}

/** 새로 고침이 실패한 이유. 사용자 입력 텍스트는 담지 않는다. */
public sealed interface RemoteSceneError {
    public data object Network : RemoteSceneError

    /** JSON이 형식, 크기, 검증 중 하나를 통과하지 못했다. */
    public data class Invalid(val error: SceneLoadError) : RemoteSceneError

    /** 문서 자체는 올바르지만, 필요한 HostSlot이나 액션이 있는지 보는 호스트의 `accept` 검사를 통과하지 못했다. */
    public data object Rejected : RemoteSceneError

    /** [SceneVerifier]가 서명을 확인하지 못했다. */
    public data object Unverified : RemoteSceneError

    /**
     * 번들을 받았지만 그 안에 요청한 화면이 없다. 캐시나 기본 문서도 없는 화면이 [RemoteSceneState.Failed]로 이 값을 갖는다.
     * 1.0.0-alpha08에서 더했으므로, 이 계층을 `when`으로 빠짐없이 나누는 코드는 이 갈래나 `else`를 더해야 한다.
     */
    public data object NotInBundle : RemoteSceneError
}

/**
 * 서버 주도 UI 로더. 서버가 내려준 장면 문서를 받아 검증한 뒤 재생기에 넘길 상태로 만든다.
 *
 * - 처음 [refresh]할 때 [cache]의 문서를 먼저 보여 주고 이어서 서버에 요청한다. 캐시가 없으면 [fallback]을 보여 준다.
 * - 받은 본문은 [verifier]가 있으면 서명부터 확인하고, [codec]의 크기 제한과 검증을 거친다. 마지막으로 [accept]가 `false`를 돌려주면 쓰지 않는다.
 *   어느 단계에서 실패해도 현재 문서는 유지한다.
 *   [verifier]나 [accept]가 예외를 던지면 각각 확인 실패와 거절로 본다.
 * - [codec]의 기본값은 [SceneCodec.remote]다. 기기 안의 사진이나 파일을 가리키는 이미지 URI(`content`, `file`)를 막는다.
 * - 받은 문서는 ETag와 함께 [cache]에 저장한다. 제어 문자나 공백이 든 ETag는 저장하지도 보내지도 않는다. 그래서 앱을 다시 실행해도 내용이 그대로면 서버가 본문을 다시 보낼 필요가 없다.
 *   캐시 저장소가 실패하거나 예외를 던지면 캐시 없이 계속한다.
 * - 문서 안의 액션, 데이터 키, HostSlot 키는 이름일 뿐이며 SDK가 코드를 실행하지 않는다. 어떻게 처리할지는 호스트의 `onAction`과 `slots`가 정한다.
 *
 * [refresh]는 동시에 여러 번 호출해도 순서대로 실행한다. 어느 스레드에서 호출해도 되며, 서명 확인과 JSON 파싱은 [Dispatchers.Default]에서 한다.
 * [SceneFetcher]와 캐시 저장소가 쓰는 스레드는 각 구현이 정한다.
 */
public class RemoteSceneLoader(
    private val fetcher: SceneFetcher,
    private val cache: RemoteSceneCache? = null,
    private val fallback: SceneDocument? = null,
    private val codec: SceneCodec = SceneCodec.remote(),
    private val verifier: SceneVerifier? = null,
    private val accept: (SceneDocument) -> Boolean = { true },
) {
    private val mutable = MutableStateFlow<RemoteSceneState>(
        fallback?.let { RemoteSceneState.Ready(it, SceneOrigin.Fallback) } ?: RemoteSceneState.Loading,
    )
    private val lock = Mutex()
    private var etag: String? = null
    private var cacheRead = false

    public val state: StateFlow<RemoteSceneState> = mutable.asStateFlow()

    /** 서버에서 문서를 다시 받고, 끝난 뒤의 상태를 돌려준다. [fetcher]가 던진 예외는 네트워크 실패로 처리한다. */
    public suspend fun refresh(): RemoteSceneState = lock.withLock {
        // 캐시를 읽다가 취소되면(화면을 떠나면) 다음 refresh에서 다시 읽는다.
        if (!cacheRead) {
            readCache()
            cacheRead = true
        }
        when (val fetched = fetchSafely()) {
            is SceneFetch.Body -> receive(fetched)
            SceneFetch.NotModified -> clearError()
            SceneFetch.Failed -> fail(RemoteSceneError.Network)
        }
        mutable.value
    }

    // 호스트 구현이 어떤 예외를 던질지 알 수 없다. 화면을 유지하는 게 우선이라 취소를 뺀 모든 예외를 네트워크 실패로 본다.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun fetchSafely(): SceneFetch = try {
        fetcher.fetch(etag)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        SceneFetch.Failed
    }

    private suspend fun readCache() {
        val repository = cache?.repository ?: return
        val stored = (cacheCall { repository.load(cache.id) } as? LoadResult.Loaded)?.document ?: return
        val loaded = stored.copy(extensions = stored.extensions - ETAG_KEY)
        if (!acceptSafely(accept, loaded)) return
        etag = stored.extensions[ETAG_KEY]?.takeIf(::isSafeEtag)
        mutable.value = RemoteSceneState.Ready(loaded, SceneOrigin.Cache)
    }

    private suspend fun receive(body: SceneFetch.Body) {
        // 재생기는 메인 스레드에서 refresh를 호출하는데, 본문이 크면 서명 확인과 파싱이 오래 걸리므로 다른 스레드로 넘긴다.
        val (verified, decodedResult) = withContext(Dispatchers.Default) {
            val ok = verifySafely(verifier, body)
            ok to if (ok) codec.decode(body.bytes) else null
        }
        if (!verified) return fail(RemoteSceneError.Unverified)
        val decodedDocument = when (val decoded = requireNotNull(decodedResult)) {
            is DecodeResult.Success -> decoded.document
            is DecodeResult.Failure -> return fail(RemoteSceneError.Invalid(decoded.error))
        }
        // 서버 문서가 ETag 키를 직접 넣으면 캐시에 엉뚱한 ETag가 남는다. 받은 값은 버리고 응답 헤더의 ETag만 쓴다.
        val document = decodedDocument.withoutEtag()
        if (!acceptSafely(accept, document)) return fail(RemoteSceneError.Rejected)
        val safeEtag = body.etag?.takeIf(::isSafeEtag)
        etag = safeEtag
        mutable.value = RemoteSceneState.Ready(document, SceneOrigin.Network)
        // ETag는 캐시하는 문서의 extensions에만 넣어 함께 저장하고, 화면에 넘기는 문서에는 넣지 않는다.
        val cached = safeEtag?.let { document.copy(extensions = document.extensions + (ETAG_KEY to it)) } ?: document
        cache?.let { (repository, id) -> cacheCall { repository.save(id, cached) } }
    }

    private fun clearError() {
        val current = mutable.value
        if (current is RemoteSceneState.Ready) mutable.value = current.copy(lastError = null)
    }

    private fun fail(error: RemoteSceneError) {
        mutable.value = when (val current = mutable.value) {
            is RemoteSceneState.Ready -> current.copy(lastError = error)
            else -> RemoteSceneState.Failed(error)
        }
    }

    private fun SceneDocument.withoutEtag(): SceneDocument = if (ETAG_KEY in extensions) copy(extensions = extensions - ETAG_KEY) else this
}

internal const val ETAG_KEY = "kinetica.remote.etag"
private const val MAX_ETAG_LENGTH = 512
private const val FIRST_VISIBLE_ASCII = 0x21
private const val LAST_VISIBLE_ASCII = 0x7E

/** HTTP 헤더에 그대로 넣어도 되는 ETag인지 본다. 제어 문자나 공백, ASCII 밖의 문자가 있으면 헤더를 만드는 클라이언트가 예외를 던질 수 있다. */
internal fun isSafeEtag(value: String): Boolean =
    value.length in 1..MAX_ETAG_LENGTH && value.all { it.code in FIRST_VISIBLE_ASCII..LAST_VISIBLE_ASCII }

/** 호스트 검사기가 던진 예외는 확인 실패로 본다. 닫힌 쪽으로 실패해야 서명 없는 본문이 통과하지 않는다. */
@Suppress("TooGenericExceptionCaught")
internal fun verifySafely(verifier: SceneVerifier?, body: SceneFetch.Body): Boolean = try {
    verifier?.verify(body) != false
} catch (_: RuntimeException) {
    false
}

/** 호스트의 accept가 던진 예외는 거절로 본다. */
@Suppress("TooGenericExceptionCaught")
internal inline fun acceptSafely(check: () -> Boolean): Boolean = try {
    check()
} catch (_: RuntimeException) {
    false
}

internal fun acceptSafely(accept: (SceneDocument) -> Boolean, document: SceneDocument): Boolean = acceptSafely { accept(document) }

/**
 * 호스트가 구현한 저장소가 던진 예외를 캐시 없음으로 바꾼다. 캐시는 없어도 화면을 그릴 수 있으므로 저장소 오류로 새로 고침이 실패하면 안 된다.
 * 취소는 그대로 던진다.
 */
@Suppress("TooGenericExceptionCaught")
internal suspend fun <T> cacheCall(block: suspend () -> T): T? = try {
    block()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    null
}

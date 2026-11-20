package com.naury.kinetica.serialization

import com.naury.kinetica.core.scene.Artboard
import com.naury.kinetica.core.scene.NodeId
import com.naury.kinetica.core.scene.SceneDocument
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.completeWith
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

/**
 * [RemoteSceneBundleLoader] 설정.
 *
 * @param codec 번들을 읽는 코덱. 기본값은 [SceneCodec.remote]로 장면을 읽어 기기 안의 이미지 URI를 막는다.
 * @param verifier 있으면 서명이 맞는 번들만 읽는다.
 * @param minRefreshIntervalMs 마지막 요청 뒤 이 시간(ms)이 지나기 전에 호출한 `refresh()`는 서버에 요청하지 않고 현재 상태를 돌려준다.
 *   `refresh(force = true)`는 항상 요청한다.
 */
public data class RemoteBundleSettings @JvmOverloads constructor(
    val codec: SceneBundleCodec = SceneBundleCodec(SceneCodec.remote()),
    val verifier: SceneVerifier? = null,
    val minRefreshIntervalMs: Long = 2_000L,
)

/**
 * 서버가 [SceneBundleCodec] 형식으로 여러 화면을 한 번에 내려줄 때 쓴다. 화면마다 [RemoteSceneLoader]와 같은 규칙을 적용한다.
 *
 * - 처음 [refresh]할 때 화면마다 캐시를 먼저 읽고, 캐시가 없으면 [fallback]에서 같은 id의 문서를 보여 준다.
 * - 받은 번들에서 올바르고 [accept]를 통과한 화면만 교체한다. 깨졌거나 거절된 화면은 이전 문서를 유지하고 실패 이유만 남긴다.
 *   번들에 없는 화면은 건드리지 않는다. 문서가 하나도 없는데 번들에도 없는 화면은 [RemoteSceneError.NotInBundle]로 실패한다.
 * - 서명([RemoteBundleSettings.verifier])과 ETag는 번들 전체에 하나씩이며, ETag는 캐시에 함께 저장한다. 캐시한 화면 중 하나라도
 *   읽지 못했거나 받은 번들에서 깨졌거나 거절된 화면이 있으면 ETag를 저장하지도 보내지도 않고 다음에 번들 전체를 다시 받는다.
 * - 여러 화면이 함께 열려 [refresh]가 동시에 호출되면 진행 중인 요청 하나의 결과를 같이 기다린다.
 *   마지막 요청이 [RemoteBundleSettings.minRefreshIntervalMs] 안에 끝났다면 다시 요청하지 않는다.
 *
 * @param cache [RemoteSceneCache.id]를 접두사로 화면마다 `"<접두사>.s.<화면 id>"`, 목록은 `"<접두사>.meta"` 이름으로 저장한다.
 *   이름이 128자를 넘으면 해시로 줄인다. 1.0.0-alpha07까지 쓰던 `"<접두사>-<화면 id>"` 캐시는 읽지 않으며, 처음 한 번 번들 전체를 다시 받는다.
 */
public class RemoteSceneBundleLoader(
    private val fetcher: SceneFetcher,
    private val cache: RemoteSceneCache? = null,
    private val fallback: Map<String, SceneDocument> = emptyMap(),
    private val settings: RemoteBundleSettings = RemoteBundleSettings(),
    private val accept: (sceneId: String, document: SceneDocument) -> Boolean = { _, _ -> true },
) {
    private var lastFetchNanos: Long? = null
    private val mutable =
        MutableStateFlow(fallback.mapValues { (_, document) -> RemoteSceneState.Ready(document, SceneOrigin.Fallback) as RemoteSceneState })
    private val failure = MutableStateFlow<RemoteSceneError?>(null)

    // 번들 내용을 한 번이라도 알게 되면(받았거나 서버가 304로 캐시가 최신이라고 답하면) 없는 화면을 더 기다리지 않는다.
    private val received = MutableStateFlow(false)
    private val lock = Mutex()
    private var inFlight: CompletableDeferred<Map<String, RemoteSceneState>>? = null
    private var etag: String? = null
    private var cacheRead = false

    /** 화면 id별 상태. 아직 보여 줄 문서가 없는 화면은 맵에 들어 있지 않다. */
    public val states: StateFlow<Map<String, RemoteSceneState>> = mutable.asStateFlow()

    /**
     * 화면 하나의 상태. 아직 문서가 없는 화면은 요청 중이면 [RemoteSceneState.Loading], 마지막 요청이 실패했으면 [RemoteSceneState.Failed]다.
     */
    public fun state(sceneId: String): Flow<RemoteSceneState> = combine(states, failure, received) { all, error, seen ->
        all[sceneId]
            ?: error?.let(RemoteSceneState::Failed)
            ?: if (seen) RemoteSceneState.Failed(RemoteSceneError.NotInBundle) else RemoteSceneState.Loading
    }.distinctUntilChanged()

    /**
     * 서버에서 번들을 다시 받는다. 다른 [refresh]가 진행 중이면 그 결과를 같이 기다린다.
     * 요청을 시작한 호출이 취소되면(그 화면을 떠나면) 기다리던 호출이 이어서 다시 요청한다.
     */
    @JvmOverloads
    public suspend fun refresh(force: Boolean = false): Map<String, RemoteSceneState> {
        while (true) {
            val (job, owner) = lock.withLock {
                val recent = lastFetchNanos?.let { System.nanoTime() - it < settings.minRefreshIntervalMs * NANOS_PER_MS } == true
                when {
                    inFlight != null -> checkNotNull(inFlight) to false
                    recent && !force -> return mutable.value
                    else -> CompletableDeferred<Map<String, RemoteSceneState>>().also { inFlight = it } to true
                }
            }
            if (owner) return fetchAsOwner(job)
            val outcome = runCatching { job.await() }
            // 이 호출이 취소되었으면 그대로 던진다. 요청한 쪽만 취소된 것이면 이 호출은 아직 결과가 필요하므로 다시 요청한다.
            currentCoroutineContext().ensureActive()
            if (outcome.exceptionOrNull() !is CancellationException) return outcome.getOrThrow()
        }
    }

    private suspend fun fetchAsOwner(job: CompletableDeferred<Map<String, RemoteSceneState>>): Map<String, RemoteSceneState> {
        val result = runCatching { fetchAndApply() }
        val cancelled = result.exceptionOrNull() is CancellationException
        // 취소된 코루틴에서도 진행 중 표시를 반드시 지워야 다음 refresh가 끝나지 않는 요청을 기다리지 않는다.
        withContext(NonCancellable) {
            lock.withLock {
                inFlight = null
                // 취소된 요청은 끝난 요청이 아니므로 짧은 간격 제한에 넣지 않는다.
                if (!cancelled) lastFetchNanos = System.nanoTime()
            }
        }
        // 실패나 취소까지 포함해, 기다리던 다른 호출도 똑같은 결과를 받게 한다.
        job.completeWith(result)
        return result.getOrThrow()
    }

    private suspend fun fetchAndApply(): Map<String, RemoteSceneState> {
        // 캐시를 읽다가 취소되면 다음 refresh에서 다시 읽는다.
        if (!cacheRead) {
            readCache()
            cacheRead = true
        }
        when (val fetched = fetchSafely()) {
            is SceneFetch.Body -> receive(fetched)

            SceneFetch.NotModified -> {
                failure.value = null
                if (etag != null) received.value = true
                update { it.clearError() }
            }

            SceneFetch.Failed -> failAll(RemoteSceneError.Network)
        }
        return mutable.value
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
        val meta = (cacheCall { repository.load(metaId()) } as? LoadResult.Loaded)?.document
        // extensions 값은 문자열로만 저장되므로 화면 id 목록은 JSON 배열 문자열로 넣어 둔다.
        val ids = meta?.extensions?.get(IDS_KEY)?.let { raw ->
            runCatching { Json.parseToJsonElement(raw).jsonArray.mapNotNull { it.jsonPrimitive.contentOrNull } }.getOrNull()
        }.orEmpty()
        val loaded = ids.mapNotNull { id ->
            (cacheCall { repository.load(sceneCacheId(id)) } as? LoadResult.Loaded)?.document
                ?.takeIf { document -> acceptSafely { accept(id, document) } }
                ?.let { id to it }
        }
        // 캐시한 화면 중 하나라도 읽지 못했으면 ETag를 보내지 않는다. 보내면 서버가 304로 답해 그 화면을 다시 받을 수 없다.
        if (loaded.isNotEmpty() && loaded.size == ids.size) etag = meta?.extensions?.get(ETAG_KEY)?.takeIf(::isSafeEtag)
        mutable.value = mutable.value + loaded.associate { (id, document) -> id to RemoteSceneState.Ready(document, SceneOrigin.Cache) }
    }

    private suspend fun receive(body: SceneFetch.Body) {
        // 서명 확인과 파싱은 메인 스레드를 막지 않도록 다른 스레드에서 한다.
        val (verified, decodedResult) = withContext(Dispatchers.Default) {
            val ok = verifySafely(settings.verifier, body)
            ok to if (ok) settings.codec.decode(body.bytes) else null
        }
        if (!verified) return failAll(RemoteSceneError.Unverified)
        val decoded = when (val result = requireNotNull(decodedResult)) {
            is BundleDecodeResult.Success -> result.scenes
            is BundleDecodeResult.Failure -> return failAll(RemoteSceneError.Invalid(result.error))
        }
        val accepted = mutableMapOf<String, SceneDocument>()
        update { states ->
            states + decoded.mapValues { (id, result) ->
                val document = (result as? DecodeResult.Success)?.document
                val error = when {
                    result is DecodeResult.Failure -> RemoteSceneError.Invalid(result.error)
                    document != null && !acceptSafely { accept(id, document) } -> RemoteSceneError.Rejected
                    else -> null
                }
                if (error == null && document != null) {
                    accepted[id] = document
                    RemoteSceneState.Ready(document, SceneOrigin.Network)
                } else {
                    states[id].withError(error ?: RemoteSceneError.Rejected)
                }
            }
        }
        failure.value = null
        received.value = true
        // 깨졌거나 거절된 화면이 있으면 ETag를 버린다. 남겨 두면 서버가 304로 답해 고친 화면을 영영 받지 못한다.
        etag = body.etag?.takeIf { isSafeEtag(it) && accepted.size == decoded.size }
        saveCache(accepted)
    }

    private suspend fun saveCache(accepted: Map<String, SceneDocument>) {
        val repository = cache?.repository ?: return
        accepted.forEach { (id, document) -> cacheCall { repository.save(sceneCacheId(id), document) } }
        val ids = (mutable.value.filterValues { it is RemoteSceneState.Ready && it.origin != SceneOrigin.Fallback }.keys).sorted()
        val extensions = buildMap {
            put(IDS_KEY, JsonArray(ids.map(::JsonPrimitive)).toString())
            etag?.let { put(ETAG_KEY, it) }
        }
        cacheCall {
            repository.save(metaId(), SceneDocument(documentId = metaId(), artboard = Artboard(1.0, 1.0), extensions = extensions))
        }
    }

    private fun failAll(error: RemoteSceneError) {
        failure.value = error
        update { states -> states.mapValues { (_, state) -> state.withError(error) } }
    }

    private fun update(change: (Map<String, RemoteSceneState>) -> Map<String, RemoteSceneState>) {
        mutable.value = change(mutable.value)
    }

    private fun RemoteSceneState?.withError(error: RemoteSceneError): RemoteSceneState = when (this) {
        is RemoteSceneState.Ready -> copy(lastError = error)
        else -> RemoteSceneState.Failed(error)
    }

    private fun Map<String, RemoteSceneState>.clearError() = mapValues { (_, state) ->
        (state as? RemoteSceneState.Ready)?.copy(lastError = null)
            ?: state
    }

    private fun metaId() = cacheName("${cache?.id ?: DEFAULT_PREFIX}.meta")

    // 화면 이름은 모두 `.s.`로 이어지므로 목록 이름(`.meta`)과 겹치지 않는다.
    private fun sceneCacheId(sceneId: String) = cacheName("${cache?.id ?: DEFAULT_PREFIX}.s.$sceneId")

    private companion object {
        const val DEFAULT_PREFIX = "remote-bundle"
        const val NANOS_PER_MS = 1_000_000L
        const val IDS_KEY = "kinetica.remote.ids"
    }
}

private const val HASHED_PREFIX = "kinetica.bundle.h."

// 저장소 id는 128자까지라 넘으면 저장이 조용히 실패한다. 긴 이름은 SHA-256으로 줄인다.
private fun cacheName(name: String): String = if (NodeId.isValid(name)) {
    name
} else {
    val digest = java.security.MessageDigest.getInstance("SHA-256").digest(name.toByteArray(Charsets.UTF_8))
    HASHED_PREFIX + digest.joinToString("") { "%02x".format(it) }
}

package com.naury.kinetica.serialization

import com.naury.kinetica.core.scene.Components
import com.naury.kinetica.core.scene.Layouts
import com.naury.kinetica.core.scene.NodeContent
import com.naury.kinetica.core.scene.SceneDocument
import com.naury.kinetica.core.scene.SceneLimits
import com.naury.kinetica.core.scene.SceneValidator
import com.naury.kinetica.core.scene.SceneViolation
import com.naury.kinetica.core.scene.Tokens
import com.naury.kinetica.core.scene.ViolationCode
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/**
 * 장면 문서를 UTF-8 JSON으로 직렬화하고 역직렬화한다.
 *
 * 읽을 때는 외부 입력을 신뢰하지 않는다. 크기와 값 개수 제한, JSON 문법, 스키마 버전과 마이그레이션, 필드 타입과 유한한 숫자,
 * [SceneValidator] 순서로 확인하고 모두 통과해야 문서를 돌려준다. 실패하면 예외를 던지지 않고 [DecodeResult.Failure]를 돌려준다.
 * 검증 뒤 컴포넌트 인스턴스를 펼치거나 레이아웃을 계산하다 난 예외도 실패 결과가 된다.
 *
 * 모르는 필드는 무시하고 버린다. 다른 버전과 주고받으면서 보존해야 하는 값은 문서의 `extensions`에 넣는다.
 *
 * 서버에서 받은 문서는 [remote]로 만든 코덱으로 읽는다. 기기 안의 사진이나 파일을 가리키는 이미지 URI를 막는다.
 */
public class SceneCodec {
    private val limits: SceneLimits

    /** 읽을 수 있는 JSON의 최대 크기(UTF-8 바이트). */
    public val maxJsonBytes: Int

    /**
     * 읽을 수 있는 JSON 값의 최대 개수. 배열과 객체의 원소 수를 모두 더한 값이며, 파서가 트리를 만들기 전에 센다.
     * 작은 원소 수백만 개로 된 입력이 바이트 한도 안에서 메모리를 크게 쓰는 것을 막는다.
     */
    public val maxJsonTokens: Int
    private val migrations: SceneMigrations
    private val imagePolicy: RemoteImagePolicy?
    private val validator: SceneValidator

    /**
     * @param maxJsonBytes 읽을 수 있는 JSON의 최대 크기(UTF-8 바이트). 기본값은 10 MiB다.
     * @param migrations 이전 스키마 버전을 현재 버전으로 올리는 마이그레이션 단계
     * @throws IllegalArgumentException [maxJsonBytes]가 0 이하인 경우
     */
    @JvmOverloads
    public constructor(
        limits: SceneLimits = SceneLimits.Default,
        maxJsonBytes: Int = DEFAULT_MAX_JSON_BYTES,
        migrations: SceneMigrations = SceneMigrations.None,
    ) : this(limits, maxJsonBytes, migrations, DEFAULT_MAX_JSON_TOKENS, null)

    /**
     * @param maxJsonTokens JSON 값의 최대 개수([SceneCodec.maxJsonTokens]). 다른 생성자는 [DEFAULT_MAX_JSON_TOKENS]를 쓴다.
     * @throws IllegalArgumentException [maxJsonBytes]나 [maxJsonTokens]가 0 이하인 경우
     */
    public constructor(limits: SceneLimits, maxJsonBytes: Int, migrations: SceneMigrations, maxJsonTokens: Int) :
        this(limits, maxJsonBytes, migrations, maxJsonTokens, null)

    internal constructor(
        limits: SceneLimits,
        maxJsonBytes: Int,
        migrations: SceneMigrations,
        maxJsonTokens: Int,
        imagePolicy: RemoteImagePolicy?,
    ) {
        require(maxJsonBytes > 0) { "maxJsonBytes는 0보다 커야 합니다: $maxJsonBytes" }
        require(maxJsonTokens > 0) { "maxJsonTokens는 0보다 커야 합니다: $maxJsonTokens" }
        this.limits = limits
        this.maxJsonBytes = maxJsonBytes
        this.maxJsonTokens = maxJsonTokens
        this.migrations = migrations
        this.imagePolicy = imagePolicy
        validator = SceneValidator(limits)
    }

    private val json = Json

    /**
     * 문서를 한 줄짜리 JSON으로 쓴다. 같은 문서는 항상 같은 문자열이 된다.
     * [decode]가 거부할 문서는 쓰지 않는다. 서버가 코드로 만든 문서를 모든 기기가 거부하는 일을 쓰는 쪽에서 미리 막기 위해서다.
     *
     * @throws IllegalArgumentException 문서가 [validate]를 통과하지 못한 경우. 메시지에 위반 코드와 노드 id가 들어 있다.
     */
    public fun encode(document: SceneDocument): String = encodeElement(document).toString()

    internal fun encodeElement(document: SceneDocument): JsonObject {
        val violations = validate(document)
        require(violations.isEmpty()) {
            "검증을 통과하지 못한 문서는 쓸 수 없습니다: " +
                violations.take(MAX_REPORTED).joinToString { "${it.code}(${it.nodeId?.value ?: "-"})" }
        }
        return SceneJsonWriter.write(document)
    }

    /** [decode]와 같은 기준으로 문서를 검증한다. 빈 목록이면 문제없이 쓰고 읽을 수 있다. */
    public fun validate(document: SceneDocument): List<SceneViolation> = validator.validate(document) + imageViolations(document)

    public fun decode(bytes: ByteArray): DecodeResult {
        if (bytes.size > maxJsonBytes) return DecodeResult.Failure(SceneLoadError.TooLarge(bytes.size.toLong(), maxJsonBytes))
        return guarded { decodeTree(parse(bytes.toString(Charsets.UTF_8))) }
    }

    public fun decode(text: String): DecodeResult {
        val bytes = utf8Size(text)
        if (bytes > maxJsonBytes) return DecodeResult.Failure(SceneLoadError.TooLarge(bytes, maxJsonBytes))
        return guarded { decodeTree(parse(text)) }
    }

    /** 이미 파싱한 객체를 읽는다. 번들이 장면마다 문자열로 다시 만들지 않고 읽는 데 쓴다. 크기와 값 개수는 부르는 쪽이 확인한다. */
    internal fun decodeElement(root: JsonObject): DecodeResult = guarded { decodeTree(root) }

    private fun decodeTree(root: JsonObject): DecodeResult {
        val document = SceneJsonReader(limits).read(upgrade(root))
        val violations = validate(document)
        if (violations.isNotEmpty()) return DecodeResult.Failure(SceneLoadError.Invalid(violations))
        // 다른 도구가 만든 문서도 자동 레이아웃을 적용한 상태로 연다. 레이아웃이 계산한 값도 다시 검증한다.
        val synced = Components.sync(Tokens.resolve(document), limits.maxNodes)
            ?: return DecodeResult.Failure(SceneLoadError.Invalid(listOf(EXPANSION_VIOLATION)))
        val laidOut = Layouts.apply(synced)
        val finalViolations = if (laidOut === document) violations else validate(laidOut)
        return if (finalViolations.isEmpty()) {
            DecodeResult.Success(
                laidOut,
            )
        } else {
            DecodeResult.Failure(SceneLoadError.Invalid(finalViolations))
        }
    }

    // 외부 문서가 레이아웃 계산이나 인스턴스 펼치기에서 예상 밖의 예외를 일으켜도 호스트 앱을 죽이지 않고 실패 결과로 돌려준다.
    @Suppress("TooGenericExceptionCaught")
    private inline fun guarded(block: () -> DecodeResult): DecodeResult = try {
        block()
    } catch (failure: LoadFailure) {
        DecodeResult.Failure(failure.error)
    } catch (_: RuntimeException) {
        DecodeResult.Failure(SceneLoadError.Malformed("$", "문서를 처리하는 중 오류가 났습니다."))
    } catch (_: StackOverflowError) {
        DecodeResult.Failure(SceneLoadError.Malformed("$", "문서 구조가 너무 깊습니다."))
    }

    private fun imageViolations(document: SceneDocument): List<SceneViolation> {
        val policy = imagePolicy ?: return emptyList()
        return document.nodes.values.mapNotNull { node ->
            val uris = listOfNotNull((node.content as? NodeContent.Image)?.uri) +
                node.instanceOf?.overrides?.values?.mapNotNull { it.imageUri }.orEmpty()
            if (uris.all(policy::allows)) null else SceneViolation(ViolationCode.InvalidUri, "원격 문서가 쓸 수 없는 이미지 URI입니다.", node.id)
        }
    }

    private fun parse(text: String): JsonObject {
        // kotlinx JSON 파서는 중첩마다 재귀하고 원소마다 객체를 만든다. 지나치게 깊거나 원소가 많은 입력은 트리를 만들기 전에 걸러 낸다.
        val shape = jsonShape(text)
        if (shape.depth > MAX_JSON_DEPTH) fail("$", "JSON 중첩이 $MAX_JSON_DEPTH 단계를 넘습니다.")
        if (shape.tokens > maxJsonTokens) fail("$", "JSON 값이 최대 $maxJsonTokens 개를 넘습니다.")
        val root = try {
            json.parseToJsonElement(text)
        } catch (error: SerializationException) {
            fail("$", "JSON 문법 오류(${error::class.simpleName})")
        }
        return root as? JsonObject ?: fail("$", "최상위 값은 객체여야 합니다.")
    }

    private fun upgrade(root: JsonObject): JsonObject {
        val version = (root[SCHEMA_VERSION_KEY] as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull
            ?: fail(SCHEMA_VERSION_KEY, "정수여야 합니다.")
        val current = SceneDocument.CURRENT_SCHEMA_VERSION
        if (version > current) throw LoadFailure(SceneLoadError.UnsupportedSchema(version))
        val migrated = migrate(root, version, current) ?: throw LoadFailure(SceneLoadError.UnsupportedSchema(version))
        val upgraded = (migrated[SCHEMA_VERSION_KEY] as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull
        if (upgraded != current) fail(SCHEMA_VERSION_KEY, "마이그레이션 뒤 schemaVersion이 $current 이 아닙니다.")
        return migrated
    }

    // 호스트가 만든 마이그레이션이 서버에서 온 예상 밖의 트리를 받고 예외를 던져도, decode는 예외 대신 실패 결과를 돌려준다.
    @Suppress("TooGenericExceptionCaught")
    private fun migrate(root: JsonObject, version: Int, current: Int): JsonObject? = try {
        migrations.upgrade(root, from = version, to = current)
    } catch (_: RuntimeException) {
        fail(SCHEMA_VERSION_KEY, "마이그레이션에 실패했습니다.")
    }

    public companion object {
        private const val MAX_REPORTED = 5
        private val EXPANSION_VIOLATION =
            SceneViolation(ViolationCode.TooManyNodes, "컴포넌트 인스턴스를 펼치면 노드 수가 한도를 넘거나 컴포넌트가 서로를 품습니다.")

        public const val DEFAULT_MAX_JSON_BYTES: Int = 10_485_760

        /** [maxJsonTokens]의 기본값. 기본 한도([SceneLimits.Default])를 거의 채운 문서도 들어가는 크기다. */
        public const val DEFAULT_MAX_JSON_TOKENS: Int = 1_000_000

        /** [remote]가 쓰는 JSON 최대 크기의 기본값. 2 MiB다. */
        public const val DEFAULT_REMOTE_MAX_JSON_BYTES: Int = 2_097_152

        /** [remote]가 쓰는 JSON 값 최대 개수의 기본값. */
        public const val DEFAULT_REMOTE_MAX_JSON_TOKENS: Int = 250_000

        /** 허용하는 JSON 최대 중첩 깊이. 스키마 버전 1 문서는 7단계면 충분하고, 나머지 여유는 extensions 데이터를 위한 것이다. */
        public const val MAX_JSON_DEPTH: Int = 64
        internal const val SCHEMA_VERSION_KEY = "schemaVersion"

        /**
         * 서버에서 받은 문서를 읽는 코덱. [RemoteSceneLoader]와 [RemoteBundleSettings]의 기본값이다.
         *
         * 이미지 URI에서 기기 안의 콘텐츠를 가리키는 `content`와 `file`(그리고 `jar`, `zip`)을 막는다. 서버 문서가 사진 보관함
         * (`content://media/...`) 같은 기기 콘텐츠를 화면에 띄우지 못하게 하기 위해서다. 앱 리소스(`android.resource`)는 [limits]대로 쓴다.
         * 앱 자신의 ContentProvider처럼 꼭 필요한 곳은 [contentAuthorities]에 authority를 넣으면 그 `content://` URI만 허용한다.
         * 이때도 [limits]의 `allowedImageUriSchemes`에 `content`가 있어야 한다.
         *
         * @param maxJsonBytes JSON 최대 크기(UTF-8 바이트). 기본값은 2 MiB다.
         * @param contentAuthorities 허용할 `content://` URI의 authority. 대소문자를 구분하지 않는다.
         * @param maxJsonTokens JSON 값의 최대 개수
         * @throws IllegalArgumentException 한도 값이 0 이하인 경우
         */
        @JvmStatic
        @JvmOverloads
        public fun remote(
            limits: SceneLimits = SceneLimits.Default,
            maxJsonBytes: Int = DEFAULT_REMOTE_MAX_JSON_BYTES,
            contentAuthorities: Set<String> = emptySet(),
            migrations: SceneMigrations = SceneMigrations.None,
            maxJsonTokens: Int = DEFAULT_REMOTE_MAX_JSON_TOKENS,
        ): SceneCodec {
            val policy = RemoteImagePolicy(contentAuthorities.mapTo(HashSet()) { it.lowercase() })
            return SceneCodec(limits, maxJsonBytes, migrations, maxJsonTokens, policy)
        }
    }
}

/** 원격 문서가 쓸 수 있는 이미지 URI. 기기 안을 가리키는 scheme은 막고, `content`는 허용한 authority만 통과시킨다. */
internal class RemoteImagePolicy(private val contentAuthorities: Set<String>) {
    fun allows(uri: String): Boolean = when (uri.substringBefore(':', "").lowercase()) {
        "content" -> contentAuthority(uri)?.let { it in contentAuthorities } == true
        in LOCAL_SCHEMES -> false
        else -> true
    }

    // URI 파서마다 해석이 다를 수 있는 사용자 정보(`@`), 포트, 인코딩, 역슬래시가 붙은 authority는 받지 않는다.
    private fun contentAuthority(uri: String): String? {
        val rest = uri.substringAfter(':')
        if (!rest.startsWith("//")) return null
        val authority = rest.removePrefix("//").substringBefore('/').substringBefore('?').substringBefore('#')
        return authority.lowercase().takeIf { it.isNotEmpty() && it.none { char -> char in AMBIGUOUS } }
    }

    private companion object {
        val LOCAL_SCHEMES = setOf("file", "jar", "zip")
        const val AMBIGUOUS = "@:%\\"
    }
}

public sealed interface DecodeResult {
    public data class Success(val document: SceneDocument) : DecodeResult

    public data class Failure(val error: SceneLoadError) : DecodeResult
}

/** 문서를 읽지 못한 이유. 사용자 콘텐츠는 담지 않으므로 로그에 남겨도 된다. */
public sealed interface SceneLoadError {
    /** 입력이 [maxBytes]를 넘어 내용을 해석하지 않았다. */
    public data class TooLarge(val bytes: Long, val maxBytes: Int) : SceneLoadError

    /** JSON 문법이나 필드 타입이 잘못되었다. [path]는 `nodes[3].transform.x` 같은 위치다. */
    public data class Malformed(val path: String, val reason: String) : SceneLoadError

    /** 이 SDK가 지원하지 않는 스키마 버전이다. */
    public data class UnsupportedSchema(val schemaVersion: Int) : SceneLoadError

    /** 형식은 맞지만 문서 규칙을 어겼다. */
    public data class Invalid(val violations: List<SceneViolation>) : SceneLoadError
}

private const val ONE_BYTE_LIMIT = 0x80
private const val TWO_BYTE_LIMIT = 0x800
private const val THREE_BYTES = 3L
private const val FOUR_BYTES = 4L

private fun utf8Size(text: String): Long {
    var bytes = 0L
    var index = 0
    while (index < text.length) {
        val char = text[index]
        bytes += when {
            char.code < ONE_BYTE_LIMIT -> 1L

            char.code < TWO_BYTE_LIMIT -> 2L

            char.isHighSurrogate() && index + 1 < text.length && text[index + 1].isLowSurrogate() -> {
                index++
                FOUR_BYTES
            }

            else -> THREE_BYTES
        }
        index++
    }
    return bytes
}

/** [jsonShape]의 결과. [tokens]는 여는 괄호와 쉼표 수에 1을 더한 값으로, 실제 원소 수보다 작지 않다. */
internal class JsonShape(val depth: Int, val tokens: Long)

/** 문자열 리터럴 안은 건너뛰면서 괄호 중첩의 최대 깊이와 값 개수를 잰다. 재귀하지 않는다. */
internal fun jsonShape(text: String): JsonShape {
    var depth = 0
    var deepest = 0
    var tokens = 1L
    var inString = false
    var escaped = false
    for (char in text) {
        when {
            escaped -> escaped = false

            inString && char == '\\' -> escaped = true

            char == '"' -> inString = !inString

            inString -> Unit

            char == '{' || char == '[' -> {
                depth++
                tokens++
                if (depth > deepest) deepest = depth
            }

            char == ',' -> tokens++

            char == '}' || char == ']' -> depth--
        }
    }
    return JsonShape(deepest, tokens)
}

/** 괄호 중첩의 최대 깊이. */
internal fun nestingDepth(text: String): Int = jsonShape(text).depth

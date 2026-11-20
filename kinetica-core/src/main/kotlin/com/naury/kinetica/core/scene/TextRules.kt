package com.naury.kinetica.core.scene

private const val ONE_BYTE_LIMIT = 0x80
private const val TWO_BYTE_LIMIT = 0x800
private const val SURROGATE_PAIR_BYTES = 4
private const val THREE_BYTES = 3

/** 짝이 맞지 않는 surrogate가 없는지 확인한다. */
internal fun isWellFormedUtf16(text: String): Boolean {
    var index = 0
    while (index < text.length) {
        val char = text[index]
        when {
            char.isHighSurrogate() -> {
                if (index + 1 >= text.length || !text[index + 1].isLowSurrogate()) return false
                index += 2
            }

            char.isLowSurrogate() -> return false

            else -> index++
        }
    }
    return true
}

/** 올바른 UTF-16 문자열을 UTF-8로 바꿨을 때의 바이트 수. 새 배열을 만들지 않는다. */
internal fun utf8Length(text: String): Int {
    var bytes = 0
    var index = 0
    while (index < text.length) {
        val char = text[index]
        when {
            char.code < ONE_BYTE_LIMIT -> bytes += 1

            char.code < TWO_BYTE_LIMIT -> bytes += 2

            char.isHighSurrogate() && index + 1 < text.length && text[index + 1].isLowSurrogate() -> {
                bytes += SURROGATE_PAIR_BYTES
                index++
            }

            else -> bytes += THREE_BYTES
        }
        index++
    }
    return bytes
}

private val uriPattern = Regex("([A-Za-z][A-Za-z0-9+.-]*):(.+)")
private val traversalPattern = Regex("(^|[/\\\\])\\.\\.([/\\\\]|$)")
private val percentByte = Regex("%([0-9A-Fa-f]{2})")
private const val MAX_DECODE_PASSES = 4
private const val HEX_RADIX = 16

/** scheme이 허용 목록에 있고 제어 문자, 공백, 상위 경로 이동(`..`)이 없는 URI인지 확인한다. */
internal fun isAllowedImageUri(uri: String, limits: SceneLimits): Boolean {
    if (uri.length > limits.maxUriLength || uri.any { it.isWhitespace() || it.isISOControl() }) return false
    val match = uriPattern.matchEntire(uri) ?: return false
    val scheme = match.groupValues[1].lowercase()
    val rest = match.groupValues[2]
    return scheme in limits.allowedImageUriSchemes && !hasTraversal(rest)
}

/**
 * 퍼센트 인코딩을 여러 번 풀어 가며 `..` 경로 조각을 찾는다. `%252e%252e`처럼 두 번 인코딩해도 받는 쪽이 두 번 풀면 상위 경로가 되기 때문이다.
 * 정해진 횟수만큼 풀어도 아직 인코딩이 남아 있으면 의심스러운 입력으로 보고 `true`다.
 */
private fun hasTraversal(path: String): Boolean {
    var current = path
    repeat(MAX_DECODE_PASSES) {
        if (traversalPattern.containsMatchIn(current)) return true
        val decoded = percentByte.replace(current) { it.groupValues[1].toInt(HEX_RADIX).toChar().toString() }
        if (decoded == current) return false
        current = decoded
    }
    return traversalPattern.containsMatchIn(current) || percentByte.containsMatchIn(current)
}

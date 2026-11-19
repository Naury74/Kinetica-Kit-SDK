package com.naury.kinetica.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * 국가와 국내 번호로 이루어진 전화번호. [KPhoneInput]의 값이다.
 *
 * [digits]는 사용자가 친 국내 번호 숫자 그대로이고, 한국 `010…`처럼 국내 접두("0")를 포함할 수 있다. [e164]는 접두를 빼고 국가 번호를 붙인 값이다.
 * 번호가 실제로 개통된 것인지는 알 수 없고, [isPossible]은 자릿수만 본다.
 *
 * ```kotlin
 * var phone by rememberSaveable(stateSaver = KPhoneNumber.Saver) { mutableStateOf(KPhoneNumber.empty()) }
 * KPhoneInput(phone, { phone = it })
 * sendCode(phone.e164) // "+821012345678"
 * ```
 */
@Immutable
public class KPhoneNumber(
    /** 번호의 국가 */
    public val country: KPhoneCountry,
    digits: String,
) {
    /** 국내 번호 숫자. 아랍-인도 숫자 같은 다른 문자 체계의 숫자는 `0`~`9`로 바꾸고, 숫자가 아닌 글자는 빼고 받는다. */
    public val digits: String = asciiDigits(digits)

    /** 국내 접두를 뺀 번호(국제 번호에서 국가 번호 뒤에 오는 부분) */
    public val nationalNumber: String get() = PhoneFormatter.split(country.format, digits).national

    /** `+국가번호국내번호` 꼴의 E.164 값. 숫자가 없으면 빈 문자열이다. */
    public val e164: String get() = if (nationalNumber.isEmpty()) "" else "+${country.dialCode}$nationalNumber"

    /** 국내 서식으로 묶은 번호(예: `010-1234-5678`). 입력란에 보이는 글과 같다. */
    public val formatted: String get() = PhoneFormatter.format(country.format, digits)

    /** 국가 번호를 붙인 국제 서식(예: `+82 10-1234-5678`). 숫자가 없으면 빈 문자열이다. */
    public val international: String
        get() = if (nationalNumber.isEmpty()) "" else "+${country.dialCode} ${PhoneFormatter.format(country.format, nationalNumber, true)}"

    /** 접두를 뺀 자릿수가 그 나라 번호 길이 범위 안이면 true */
    public val isPossible: Boolean get() = nationalNumber.length in country.format.minDigits..country.format.maxDigits

    /** 숫자가 하나도 없으면 true */
    public val isEmpty: Boolean get() = digits.isEmpty()

    /** 국가나 숫자를 바꾼 복사본 */
    public fun copy(country: KPhoneCountry = this.country, digits: String = this.digits): KPhoneNumber = KPhoneNumber(country, digits)

    override fun equals(other: Any?): Boolean = other is KPhoneNumber && other.country == country && other.digits == digits

    override fun hashCode(): Int = 31 * country.hashCode() + digits.hashCode()

    override fun toString(): String = "KPhoneNumber(${country.regionCode}, $digits)"

    public companion object {
        /** [country]의 빈 번호. 기본값은 기기 지역의 국가다. */
        public fun empty(country: KPhoneCountry = KPhoneCountries.forDevice()): KPhoneNumber = KPhoneNumber(country, "")

        /**
         * 글을 전화번호로 읽는다. `+82 10-1234-5678`, `+1 (415) 555-0100`, `0082 10 1234 5678`처럼 `+`나 `00`으로 시작하면
         * 국가 번호를 찾아 그 나라 번호로 읽고, 국내 접두를 붙여 보이는 나라(한국, 일본, 영국 등)는 접두를 되살린다.
         * 그 밖에는 [defaultCountry]의 국내 번호로 읽는다. 다른 문자 체계의 숫자는 `0`~`9`로 읽고, 숫자가 아닌 글자는 버린다. 국가 번호를 찾지 못하면 숫자를 [defaultCountry]의 번호로 둔다.
         */
        public fun parse(text: String, defaultCountry: KPhoneCountry = KPhoneCountries.forDevice()): KPhoneNumber {
            val trimmed = text.trim()
            val numeric = asciiDigits(trimmed)
            val international = trimmed.startsWith("+") || trimmed.startsWith("00")
            if (!international) return KPhoneNumber(defaultCountry, numeric)
            val rest = if (trimmed.startsWith("+")) numeric else numeric.drop(2)
            val (length, country) = (MAX_DIAL_LENGTH downTo 1).firstNotNullOfOrNull { length ->
                if (rest.length < length) null else KPhoneCountries.forDialCode(rest.take(length), defaultCountry)?.let { length to it }
            } ?: return KPhoneNumber(defaultCountry, rest)
            val national = rest.drop(length)
            val format = country.format
            val withTrunk = if (format.trunkMode == TrunkMode.Keep && national.isNotEmpty()) format.trunk + national else national
            return KPhoneNumber(country, withTrunk)
        }

        /** [KPhoneNumber]를 `rememberSaveable`에 저장한다. 지역 코드와 숫자만 남긴다. */
        public val Saver: Saver<KPhoneNumber, String> = Saver(
            save = { "${it.country.regionCode}:${it.digits}" },
            restore = { saved ->
                val country = KPhoneCountries.forRegion(saved.substringBefore(':')) ?: KPhoneCountries.forDevice()
                KPhoneNumber(country, saved.substringAfter(':'))
            },
        )
    }
}

internal const val MAX_DIAL_LENGTH = 3
private const val DECIMAL = 10

/** 숫자만 남기고 `0`~`9`로 바꾼다. 아랍어나 페르시아어 키보드는 `٠`~`٩`, `۰`~`۹`를 보낸다. */
internal fun asciiDigits(text: CharSequence): String = buildString(text.length) {
    for (char in text) {
        val digit = Character.digit(char, DECIMAL)
        if (digit >= 0) append('0' + digit)
    }
}

/** 국내 번호를 접두와 나머지로 나누고 자리 묶음 서식을 입힌다. */
internal object PhoneFormatter {
    /** 접두를 뺀 숫자와, 보일 때 앞에 둘 접두와 띄어쓰기 */
    class Parts(val trunk: String, val separated: Boolean, val national: String)

    fun split(format: PhoneFormat, digits: String): Parts {
        val trunk = format.trunk
        if (trunk.isEmpty() || !digits.startsWith(trunk)) return Parts("", false, digits)
        return when (format.trunkMode) {
            TrunkMode.Keep -> Parts(trunk, false, digits.drop(trunk.length))

            TrunkMode.Separate -> Parts(trunk, true, digits.drop(trunk.length))

            TrunkMode.WhenLong ->
                if (digits.length > format.maxDigits) Parts(trunk, true, digits.drop(trunk.length)) else Parts("", false, digits)
        }
    }

    /**
     * [digits]를 서식대로 묶는다. 결과에는 [digits]의 숫자가 순서대로 모두 들어 있고, 그 사이에 묶음 글자만 끼어든다.
     *
     * @param nationalOnly true면 [digits]를 접두를 뺀 번호로 보고 접두를 찾지 않는다.
     */
    fun format(format: PhoneFormat, digits: String, nationalOnly: Boolean = false): String {
        if (digits.isEmpty()) return ""
        val parts = if (nationalOnly) Parts("", false, digits) else split(format, digits)
        val body = patternFor(format, parts.national)?.let { apply(it, parts.national) } ?: parts.national
        return when {
            parts.trunk.isEmpty() -> body
            parts.separated && body.isNotEmpty() -> "${parts.trunk} $body"
            else -> parts.trunk + body
        }
    }

    /** 앞자리가 맞는 서식 중 자리가 모자라지 않는 첫 서식. 앞자리를 정한 서식을 먼저 본다. 맞는 것이 없으면 묶지 않는다. */
    private fun patternFor(format: PhoneFormat, national: String): String? {
        if (national.isEmpty()) return null
        val (prefixed, plain) = format.patterns.partition { ':' in it }
        val candidates = prefixed.filter { pattern -> pattern.substringBefore(':').split('/').any(national::startsWith) } + plain
        return candidates.map { it.substringAfter(':') }.firstOrNull { pattern -> pattern.count { it == '#' } >= national.length }
    }

    /** 숫자 자리에 숫자를 채운다. 묶음 글자는 그 뒤에 숫자가 이어질 때만 넣어, 끝에 하이픈이 매달리지 않는다. */
    private fun apply(pattern: String, national: String): String = buildString {
        var next = 0
        val pending = StringBuilder()
        for (symbol in pattern) {
            if (next == national.length) break
            if (symbol == '#') {
                append(pending)
                pending.clear()
                append(national[next++])
            } else {
                pending.append(symbol)
            }
        }
    }
}

/** 숫자만 든 값을 국가 서식으로 보이게 한다. 보이는 글에는 원래 숫자가 순서대로 다 들어 있으므로 숫자 개수로 위치를 맞춘다. */
internal class PhoneVisualTransformation(private val format: PhoneFormat) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val shown = PhoneFormatter.format(format, raw)
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 0) return 0
                var seen = 0
                shown.forEachIndexed { index, char ->
                    if (char.isDigit() && ++seen == offset) return index + 1
                }
                return shown.length
            }

            override fun transformedToOriginal(offset: Int): Int =
                shown.take(offset.coerceIn(0, shown.length)).count { it.isDigit() }.coerceAtMost(raw.length)
        }
        return TransformedText(AnnotatedString(shown), mapping)
    }

    override fun equals(other: Any?): Boolean = other is PhoneVisualTransformation && other.format === format

    override fun hashCode(): Int = System.identityHashCode(format)
}

package com.naury.kinetica.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.text.ParsePosition
import java.util.Locale

/**
 * 입력란 값 하나를 검사하는 규칙. [KFormState]에 필드를 등록할 때 붙인다.
 *
 * 값이 맞으면 null을, 틀리면 입력란 아래에 보일 오류 문구를 돌려준다. 구성(composition) 중에도 불리므로 빨리 끝나야 하고
 * 상태를 바꾸면 안 된다. 서버에 물어봐야 하는 검사는 [KFormAsyncRule]로 만든다.
 *
 * ```kotlin
 * val noSpaces = KFormRule { value, _ -> if (' ' in value) "띄어쓰기 없이 입력하세요" else null }
 * ```
 */
public fun interface KFormRule {
    /**
     * @param value 지금 입력란 값. 앞뒤 공백을 자르지 않은 그대로다.
     * @param context 다른 필드 값과 기본 오류 문구를 읽는 곳
     * @return 오류 문구. 맞으면 null
     */
    public fun validate(value: String, context: KFormRuleContext): String?
}

/**
 * 서버 확인처럼 시간이 걸리는 규칙. 같은 필드의 [KFormRule]이 모두 통과한 값만 검사한다.
 *
 * 입력이 멈추고 [rememberKFormState]의 `asyncDelayMillis`가 지나면 부르고, 그 사이 값이 또 바뀌면 진행 중인 검사를 취소한다.
 * 제출할 때 아직 검사하지 않은 값이면 그 자리에서 불러 끝날 때까지 기다린다. 예외를 던지면 그 값은 확인하지 못한 것으로 보고
 * 제출을 막지 않는다(서버가 제출을 받을 때 다시 검사한다고 본다). 취소 예외는 그대로 전한다.
 */
public fun interface KFormAsyncRule {
    /** @return 오류 문구. 맞으면 null */
    public suspend fun validate(value: String, context: KFormRuleContext): String?
}

/** 규칙이 검사하는 동안 읽는 폼 정보 */
public interface KFormRuleContext {
    /** 규칙이 문구를 따로 받지 않았을 때 쓰는 기본 오류 문구 */
    public val messages: KFormMessages

    /** 숫자를 읽고 쓸 때 쓰는 언어. 기기 첫 번째 언어다. */
    public val locale: Locale

    /** [name] 필드의 지금 값. 등록하지 않은 이름이면 빈 문자열이다. */
    public fun valueOf(name: String): String
}

/**
 * [KFormRules]가 쓰는 기본 오류 문구. [KFormDefaults.messages]가 기기 언어의 문자열 리소스로 만들고, 호스트는 일부만 바꿔 쓴다.
 * `%1$d`, `%1$s`, `%2$s` 자리에는 길이나 숫자 범위를 넣는다.
 *
 * ```kotlin
 * val messages = KFormDefaults.messages { required = "채워 주세요" }
 * ```
 */
@Immutable
public class KFormMessages
@Suppress("LongParameterList") // 규칙마다 문구가 하나씩 있다.
internal constructor(
    /** 비어 있을 때 */
    public val required: String,
    /** 짧을 때. `%1$d`는 최소 글자 수 */
    public val minLength: String,
    /** 길 때. `%1$d`는 최대 글자 수 */
    public val maxLength: String,
    /** 정규식과 맞지 않을 때 */
    public val pattern: String,
    /** 이메일 주소 형식이 아닐 때 */
    public val email: String,
    /** 숫자가 아닐 때 */
    public val number: String,
    /** 최솟값보다 작을 때. `%1$s`는 최솟값 */
    public val numberMin: String,
    /** 최댓값보다 클 때. `%1$s`는 최댓값 */
    public val numberMax: String,
    /** 범위를 벗어났을 때. `%1$s`는 최솟값, `%2$s`는 최댓값 */
    public val numberRange: String,
    /** 다른 필드와 값이 다를 때 */
    public val sameAs: String,
    /** 전화번호로 읽을 수 없을 때 */
    public val phone: String,
) {
    /** [edit]에서 바꾼 문구만 다르고 나머지는 이 객체의 값을 그대로 쓴 복사본 */
    public fun copy(edit: Builder.() -> Unit): KFormMessages = Builder(this).apply(edit).build()

    /** 문구를 하나씩 바꾸는 곳. [KFormDefaults.messages]와 [copy]의 블록에서 받는다. 바꾸지 않은 문구는 원래 값이다. */
    public class Builder internal constructor(from: KFormMessages) {
        /** 비어 있을 때 */
        public var required: String = from.required

        /** 짧을 때. `%1$d`는 최소 글자 수 */
        public var minLength: String = from.minLength

        /** 길 때. `%1$d`는 최대 글자 수 */
        public var maxLength: String = from.maxLength

        /** 정규식과 맞지 않을 때 */
        public var pattern: String = from.pattern

        /** 이메일 주소 형식이 아닐 때 */
        public var email: String = from.email

        /** 숫자가 아닐 때 */
        public var number: String = from.number

        /** 최솟값보다 작을 때. `%1$s`는 최솟값 */
        public var numberMin: String = from.numberMin

        /** 최댓값보다 클 때. `%1$s`는 최댓값 */
        public var numberMax: String = from.numberMax

        /** 범위를 벗어났을 때. `%1$s`는 최솟값, `%2$s`는 최댓값 */
        public var numberRange: String = from.numberRange

        /** 다른 필드와 값이 다를 때 */
        public var sameAs: String = from.sameAs

        /** 전화번호로 읽을 수 없을 때 */
        public var phone: String = from.phone

        internal fun build(): KFormMessages =
            KFormMessages(required, minLength, maxLength, pattern, email, number, numberMin, numberMax, numberRange, sameAs, phone)
    }
}

/** 폼 검증의 기본값 */
public object KFormDefaults {
    /** 기기 언어의 기본 오류 문구. [edit]에서 일부 문구만 바꿀 수 있다. 언어가 바뀌면 다시 만든다. */
    @Composable
    public fun messages(edit: KFormMessages.Builder.() -> Unit = {}): KFormMessages {
        // 언어 설정이 바뀌면 문구를 다시 읽도록 구성 설정을 읽어 둔다.
        LocalConfiguration.current
        return messages(LocalContext.current, edit)
    }

    /** [context] 언어의 기본 오류 문구. 구성 밖(뷰 모델, 단위 테스트)에서 쓴다. [edit]에서 일부 문구만 바꿀 수 있다. */
    public fun messages(context: Context, edit: KFormMessages.Builder.() -> Unit = {}): KFormMessages = KFormMessages(
        required = context.getString(R.string.kinetica_ui_form_required),
        minLength = context.getString(R.string.kinetica_ui_form_min_length),
        maxLength = context.getString(R.string.kinetica_ui_form_max_length),
        pattern = context.getString(R.string.kinetica_ui_form_pattern),
        email = context.getString(R.string.kinetica_ui_form_email),
        number = context.getString(R.string.kinetica_ui_form_number),
        numberMin = context.getString(R.string.kinetica_ui_form_number_min),
        numberMax = context.getString(R.string.kinetica_ui_form_number_max),
        numberRange = context.getString(R.string.kinetica_ui_form_number_range),
        sameAs = context.getString(R.string.kinetica_ui_form_same_as),
        phone = context.getString(R.string.kinetica_ui_form_phone),
    ).copy(edit)

    /** 입력이 멈춘 뒤 [KFormAsyncRule]을 부르기까지 기다리는 시간(밀리초) */
    public val AsyncDelayMillis: Long get() = ASYNC_DELAY_MILLIS
}

private const val ASYNC_DELAY_MILLIS = 400L

/**
 * 자주 쓰는 규칙. [required]를 뺀 규칙은 빈 값을 통과시키므로, 선택 입력란에도 그대로 붙일 수 있다.
 * 모든 규칙의 `message`는 기본 문구 대신 쓸 오류 문구이고, null이면 [KFormMessages]의 문구를 쓴다.
 *
 * ```kotlin
 * field("email", KFormRules.required(), KFormRules.email())
 * field("age", KFormRules.numberRange(min = 14.0, max = 120.0))
 * field("confirm", KFormRules.required(), KFormRules.sameAs("password", "비밀번호가 다릅니다"))
 * ```
 */
public object KFormRules {
    /** 공백만 있어도 비어 있는 것으로 본다. */
    public fun required(message: String? = null): KFormRule = KFormRule { value, context ->
        if (value.isBlank()) message ?: context.messages.required else null
    }

    /**
     * 글자 수가 [min]보다 적으면 틀린다. 글자 수는 유니코드 코드 포인트로 세므로 이모지 하나는 한 글자다.
     * [min]이 1보다 작으면 [IllegalArgumentException]을 던진다.
     */
    public fun minLength(min: Int, message: String? = null): KFormRule {
        require(min >= 1) { "min은 1 이상이어야 합니다." }
        return KFormRule { value, context ->
            if (value.isNotEmpty() && value.codePointLength() < min) {
                message ?: context.messages.minLength.format(context.locale, min)
            } else {
                null
            }
        }
    }

    /** 글자 수가 [max]보다 많으면 틀린다. [max]가 1보다 작으면 [IllegalArgumentException]을 던진다. */
    public fun maxLength(max: Int, message: String? = null): KFormRule {
        require(max >= 1) { "max는 1 이상이어야 합니다." }
        return KFormRule { value, context ->
            if (value.codePointLength() > max) message ?: context.messages.maxLength.format(context.locale, max) else null
        }
    }

    /** 값 전체가 [regex]와 맞아야 한다. 일부만 맞으면 틀린다. */
    public fun pattern(regex: Regex, message: String? = null): KFormRule = KFormRule { value, context ->
        if (value.isNotEmpty() && !regex.matches(value)) message ?: context.messages.pattern else null
    }

    /** `이름@도메인.최상위` 꼴인지 본다. 앞뒤 공백은 잘라서 본다. 실제로 받을 수 있는 주소인지는 알 수 없다. */
    public fun email(message: String? = null): KFormRule = KFormRule { value, context ->
        val trimmed = value.trim()
        if (trimmed.isNotEmpty() && !EmailRegex.matches(trimmed)) message ?: context.messages.email else null
    }

    /**
     * 숫자로 읽히고 [min] 이상 [max] 이하여야 한다. 숫자는 기기 언어의 형식(천 단위 구분 기호, 소수점)으로도, `1234.5`처럼 그대로도 읽는다.
     * 앞의 부호, 숫자, 소수점, 천 단위 구분 기호 말고 다른 글자가 있으면(`1e5`, `12f`, `NaN`, `Infinity` 등) 숫자로 보지 않는다.
     * 둘 다 null이면 숫자인지만 본다. [min]이 [max]보다 크면 [IllegalArgumentException]을 던진다.
     */
    public fun numberRange(min: Double? = null, max: Double? = null, message: String? = null): KFormRule {
        require(min == null || max == null || min <= max) { "min은 max보다 클 수 없습니다." }
        return KFormRule { value, context ->
            if (value.isBlank()) return@KFormRule null
            val number = parseNumber(value.trim(), context.locale) ?: return@KFormRule message ?: context.messages.number
            val inRange = (min == null || number >= min) && (max == null || number <= max)
            if (inRange) return@KFormRule null
            message ?: rangeMessage(min, max, context)
        }
    }

    /** [otherField] 필드와 값이 같아야 한다. 비밀번호 확인란에 쓴다. 이 값이 비어 있으면 검사하지 않는다. */
    public fun sameAs(otherField: String, message: String? = null): KFormRule = KFormRule { value, context ->
        if (value.isNotEmpty() && value != context.valueOf(otherField)) message ?: context.messages.sameAs else null
    }

    /**
     * 전화번호로 읽히고 그 나라 번호 길이에 맞아야 한다. `+82 10-1234-5678` 같은 국제 형식은 국가 번호로, 그 밖에는 기기 지역의 번호로 읽는다.
     * [KPhoneInput]의 [KPhoneNumber.e164]를 폼 값으로 넣으면 그대로 검사된다.
     */
    public fun phone(message: String? = null): KFormRule = KFormRule { value, context ->
        if (value.isNotBlank() && !KPhoneNumber.parse(value).isPossible) message ?: context.messages.phone else null
    }

    /** [predicate]가 false를 돌려주면 [message]를 보인다. 빈 값도 [predicate]에 넘긴다. */
    public fun check(message: String, predicate: (String) -> Boolean): KFormRule = KFormRule { value, _ ->
        if (predicate(value)) null else message
    }
}

private val EmailRegex = Regex(
    "^(?!\\.)(?!.*\\.\\.)[A-Za-z0-9._%+'-]+(?<!\\.)@(?:[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?\\.)+[A-Za-z]{2,}$",
)

private const val MAX_FRACTION_DIGITS = 6

private fun String.codePointLength(): Int = codePointCount(0, length)

/**
 * 기기 언어의 형식으로 먼저 읽고, 안 되면 `1234.5` 꼴로 읽는다. 끝까지 읽히지 않거나 유한한 값이 아니면 null이다.
 * `toDoubleOrNull`은 지수, 16진수, `f`/`d` 꼬리, `NaN`까지 받으므로 먼저 글자를 거른다.
 */
internal fun parseNumber(text: String, locale: Locale): Double? {
    if (!looksLikePlainNumber(text, DecimalFormatSymbols.getInstance(locale))) return null
    val position = ParsePosition(0)
    val parsed = NumberFormat.getNumberInstance(locale).parse(text, position)
    val number = if (parsed != null && position.index == text.length) parsed.toDouble() else text.toDoubleOrNull()
    return number?.takeIf { it.isFinite() }
}

/** 앞에 부호 하나가 올 수 있고, 그 뒤는 숫자와 소수점, 천 단위 구분 기호뿐이며 숫자가 하나 이상 있으면 true */
private fun looksLikePlainNumber(text: String, symbols: DecimalFormatSymbols): Boolean {
    val body = if (text.firstOrNull()?.let { it == '-' || it == '+' || it == symbols.minusSign } == true) text.drop(1) else text
    if (body.none(Char::isDigit)) return false
    return body.all { it.isDigit() || it == '.' || it == symbols.decimalSeparator || it == symbols.groupingSeparator }
}

/** 범위 밖일 때의 기본 문구. 양쪽 끝이 다 있으면 범위를, 한쪽만 있으면 그쪽 한계를 말한다. */
private fun rangeMessage(min: Double?, max: Double?, context: KFormRuleContext): String {
    val messages = context.messages
    val locale = context.locale
    return when {
        min != null && max != null -> messages.numberRange.format(locale, formatNumber(min, locale), formatNumber(max, locale))
        min != null -> messages.numberMin.format(locale, formatNumber(min, locale))
        max != null -> messages.numberMax.format(locale, formatNumber(max, locale))
        else -> messages.number
    }
}

private fun formatNumber(value: Double, locale: Locale): String =
    NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = MAX_FRACTION_DIGITS }.format(value)

package com.naury.kinetica.ui

import android.text.format.DateFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * [skeleton]에 맞는 기기 언어의 형식 패턴을 [DateTimeFormatter]로 만든다.
 * [DateFormat.getBestDateTimePattern]은 ICU 패턴을 돌려주므로 [javaTimePattern]으로 java.time이 읽는 글자로 바꾼 뒤 넘긴다.
 */
internal fun bestDateTimeFormatter(locale: Locale, skeleton: String): DateTimeFormatter =
    DateTimeFormatter.ofPattern(bestJavaTimePattern(locale, skeleton), locale)

/** [DateFormat.getBestDateTimePattern] 결과를 [javaTimePattern]으로 바꾼 패턴 */
internal fun bestJavaTimePattern(locale: Locale, skeleton: String): String =
    javaTimePattern(DateFormat.getBestDateTimePattern(locale, skeleton))

/**
 * ICU 형식 패턴을 java.time [DateTimeFormatter.ofPattern]이 받는 패턴으로 바꾼다.
 *
 * 대만 중국어의 12시간제처럼 ICU는 'B'(아침, 오후 같은 때 구분)를 쓰는데, java.time은 JDK 16부터 이 글자를 알아서
 * Android 13 이하에서는 [IllegalArgumentException]이 난다. 'B'와 'b'는 오전, 오후 'a' 하나로, 다른 달력의 연도 글자 'U'와 'r'은
 * 'y'로 바꾸고, 옛 java.time이 두 글자 이상을 거부하는 'a'는 한 글자로 줄인다. 작은따옴표로 감싼 글은 그대로 둔다.
 */
internal fun javaTimePattern(pattern: String): String = QUOTED_OR_LETTERS.replace(pattern) { match ->
    val part = match.value
    when (part.first()) {
        '\'' -> part
        'B', 'b', 'a' -> "a"
        'U', 'r' -> "y".repeat(part.length)
        else -> part
    }
}

/** 작은따옴표로 감싼 글(''은 따옴표 한 글자) 또는 같은 패턴 글자가 이어진 묶음. 'a', 'B', 'b'는 섞여 이어져도 한 묶음이다. */
private val QUOTED_OR_LETTERS = Regex("""'(?:[^']|'')*'?|[Bba]+|U+|r+""")

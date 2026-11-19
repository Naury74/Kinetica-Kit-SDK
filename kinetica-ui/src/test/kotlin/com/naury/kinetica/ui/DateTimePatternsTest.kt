package com.naury.kinetica.ui

import android.os.Build
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.Locale
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * ICU 형식 패턴을 java.time으로 넘기는 곳의 회귀 시험. 대만 중국어 12시간제는 ICU가 "Bh:mm"을 돌려주는데,
 * Android 13 이하의 java.time은 'B'를 몰라 [IllegalArgumentException]을 던진다.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 33])
class DateTimePatternsTest {
    private val locales = listOf(Locale.TAIWAN, Locale.forLanguageTag("zh-Hant-TW"), Locale.KOREA, Locale.forLanguageTag("ar"), Locale.US)
    private val timeSkeletons = listOf("hm", "Hm", "ha", "H", "hma")
    private val dateSkeletons = listOf("MMMMdEEEE", "yMMMMdEEEE", "yMMMM", "y", "LLLL", "d")

    @Test
    fun `ICU 전용 글자는 java_time 글자로 바꾸고 따옴표 안 글은 그대로 둔다`() {
        assertThat(javaTimePattern("Bh:mm")).isEqualTo("ah:mm")
        assertThat(javaTimePattern("h:mm BBBB")).isEqualTo("h:mm a")
        assertThat(javaTimePattern("bh:mm")).isEqualTo("ah:mm")
        assertThat(javaTimePattern("aaaah:mm")).isEqualTo("ah:mm")
        assertThat(javaTimePattern("U年MMMd日")).isEqualTo("y年MMMd日")
        assertThat(javaTimePattern("r年")).isEqualTo("y年")
        assertThat(javaTimePattern("h 'Bob''s' a")).isEqualTo("h 'Bob''s' a")
        assertThat(javaTimePattern("HH:mm")).isEqualTo("HH:mm")
    }

    @Test
    fun `여러 언어의 시각과 날짜 패턴에 java_time이 모르는 글자가 남지 않는다`() {
        for (locale in locales) {
            for (skeleton in timeSkeletons + dateSkeletons) {
                val pattern = bestJavaTimePattern(locale, skeleton)
                assertThat(pattern.unquoted().toSet().intersect("BbUr".toSet())).isEmpty()
                // 옛 java.time(Android 8~13)은 'a'를 두 글자 이상 받지 않는다.
                assertThat(pattern.unquoted()).doesNotContain("aa")
                bestDateTimeFormatter(locale, skeleton)
            }
        }
    }

    @Test
    fun `대만 중국어 12시간제 시각은 오전 오후로 적는다`() {
        // Robolectric은 API 26에서 getBestDateTimePattern이 스켈레톤을 그대로 돌려주므로 실제 ICU 결과는 새 판에서만 본다.
        // Robolectric의 ICU 자료는 이 패턴에 'B'를 쓰지 않으므로, 'B'를 바꾸는 것은 위 javaTimePattern 시험이 맡는다.
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        val afternoon = LocalTime.of(14, 5)
        val text = bestDateTimeFormatter(Locale.TAIWAN, "hm").format(afternoon)
        assertThat(text).contains("2:05")
        assertThat(text).contains("下午")
        assertThat(bestDateTimeFormatter(Locale.TAIWAN, "Hm").format(afternoon)).contains("14:05")
    }

    @Test
    fun `채팅 시각 글은 언어와 12시간 24시간 설정 모두에서 만들어진다`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val millis = ZonedDateTime.of(2024, 3, 5, 14, 5, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli()
        for (setting in listOf("12", "24")) {
            Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, setting)
            for (locale in locales) {
                val text = chatTimeText(millis, ZoneOffset.UTC, locale, context)
                assertThat(text).isNotEmpty()
            }
        }
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, "24")
        assertThat(chatTimeText(millis, ZoneOffset.UTC, Locale.TAIWAN, context)).contains("14:05")
        Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, "12")
        assertThat(chatTimeText(millis, ZoneOffset.UTC, Locale.TAIWAN, context)).contains("下午")
    }

    @Test
    fun `날짜 패턴도 여러 언어에서 형식을 만든다`() {
        val day = LocalDate.of(2024, 3, 5)
        for (locale in locales) {
            for (skeleton in dateSkeletons) {
                assertThat(bestDateTimeFormatter(locale, skeleton).format(day)).isNotEmpty()
            }
        }
    }

    @Test
    fun `오전 오후 위치는 B 패턴에서도 읽는다`() {
        assertThat(amPmComesFirst(javaTimePattern("Bh:mm"))).isTrue()
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        assertThat(amPmComesFirst(bestJavaTimePattern(Locale.TAIWAN, "hm"))).isTrue()
        assertThat(amPmComesFirst(bestJavaTimePattern(Locale.US, "hm"))).isFalse()
    }

    /** 작은따옴표로 감싼 글을 뺀 패턴 글자 */
    private fun String.unquoted(): String = split('\'').filterIndexed { i, _ -> i % 2 == 0 }.joinToString("")
}

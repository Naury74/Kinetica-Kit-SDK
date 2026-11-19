package com.naury.kinetica.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import com.google.common.truth.Truth.assertThat
import java.util.Locale
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PhoneInputTest {
    @get:Rule
    val compose = createComposeRule()

    private fun country(code: String) = checkNotNull(KPhoneCountries.forRegion(code))

    @Test
    fun `국가 표는 지역 코드와 국가 번호와 국기와 이름을 준다`() {
        val kr = country("kr")
        assertThat(kr.dialCode).isEqualTo("82")
        assertThat(kr.flag).isEqualTo("🇰🇷")
        assertThat(kr.displayName(Locale.ENGLISH)).isEqualTo("South Korea")
        assertThat(KPhoneCountries.all.size).isAtLeast(200)
        assertThat(KPhoneCountries.all.map { it.regionCode }).containsNoDuplicates()
        assertThat(KPhoneCountries.forDialCode("1")?.regionCode).isEqualTo("US")
        assertThat(KPhoneCountries.forDialCode("1", country("CA"))?.regionCode).isEqualTo("CA")
        assertThat(KPhoneCountries.forDialCode("44")?.regionCode).isEqualTo("GB")
        assertThat(KPhoneCountries.forLocale(Locale.JAPAN).regionCode).isEqualTo("JP")
        assertThat(KPhoneCountries.forLocale(Locale.ENGLISH).regionCode).isEqualTo("US")
    }

    @Test
    fun `나라마다 자리 묶음 서식으로 보이고 E164로 바꾼다`() {
        val cases = listOf(
            Triple("KR", "01012345678", "010-1234-5678" to "+821012345678"),
            Triple("KR", "0212345678", "02-1234-5678" to "+82212345678"),
            Triple("US", "4155550100", "(415) 555-0100" to "+14155550100"),
            Triple("US", "14155550100", "1 (415) 555-0100" to "+14155550100"),
            Triple("JP", "09012345678", "090-1234-5678" to "+819012345678"),
            Triple("GB", "07700900123", "07700 900123" to "+447700900123"),
            Triple("FR", "0612345678", "06 12 34 56 78" to "+33612345678"),
            Triple("DE", "015123456789", "0151 23456789" to "+4915123456789"),
            Triple("IT", "0612345678", "06 12345678" to "+390612345678"),
            Triple("BR", "11912345678", "(11) 91234-5678" to "+5511912345678"),
            Triple("RU", "9123456789", "(912) 345-67-89" to "+79123456789"),
            Triple("RU", "89123456789", "8 (912) 345-67-89" to "+79123456789"),
            Triple("KE", "0712345678", "0 712345678" to "+254712345678"),
        )
        for ((region, digits, expected) in cases) {
            val number = KPhoneNumber(country(region), digits)
            assertThat(number.formatted).isEqualTo(expected.first)
            assertThat(number.e164).isEqualTo(expected.second)
            assertThat(number.isPossible).isTrue()
        }
        assertThat(KPhoneNumber(country("KR"), "01012345678").international).isEqualTo("+82 10-1234-5678")
    }

    @Test
    fun `입력 중인 번호는 끝에 묶음 글자를 매달지 않는다`() {
        val kr = country("KR")
        assertThat(KPhoneNumber(kr, "010").formatted).isEqualTo("010")
        assertThat(KPhoneNumber(kr, "0101").formatted).isEqualTo("010-1")
        assertThat(KPhoneNumber(country("US"), "415").formatted).isEqualTo("(415")
        assertThat(KPhoneNumber(country("US"), "4155").formatted).isEqualTo("(415) 5")
        assertThat(KPhoneNumber(kr, "0101").isPossible).isFalse()
        assertThat(KPhoneNumber(kr, "").e164).isEmpty()
    }

    @Test
    fun `국제 형식 글을 읽어 국가와 국내 접두를 되살린다`() {
        val us = country("US")
        val kr = KPhoneNumber.parse("+82 10-1234-5678", us)
        assertThat(kr.country.regionCode).isEqualTo("KR")
        assertThat(kr.digits).isEqualTo("01012345678")
        val gb = KPhoneNumber.parse("0044 7700 900123", us)
        assertThat(gb.country.regionCode).isEqualTo("GB")
        assertThat(gb.digits).isEqualTo("07700900123")
        val us2 = KPhoneNumber.parse("+1 (415) 555-0100", country("KR"))
        assertThat(us2.country.regionCode).isEqualTo("US")
        assertThat(us2.e164).isEqualTo("+14155550100")
        assertThat(KPhoneNumber.parse("+1 604 555 0100", country("CA")).country.regionCode).isEqualTo("CA")
        assertThat(KPhoneNumber.parse("010-1234-5678", country("KR")).e164).isEqualTo("+821012345678")
        assertThat(KPhoneNumber.parse("+999 123", us).country).isEqualTo(us)
    }

    @Test
    fun `붙여 넣은 국제 번호는 국가를 바꾸고 자릿수는 그 나라 최대에서 자른다`() {
        val us = KPhoneNumber.empty(country("US"))
        val pasted = phoneInput(us, "+82 10 1234 5678").number
        assertThat(pasted.country.regionCode).isEqualTo("KR")
        assertThat(pasted.e164).isEqualTo("+821012345678")
        assertThat(phoneInput(us, "415-555-0100-999").number.digits).isEqualTo("41555501009")
    }

    @Test
    fun `보이는 서식과 커서 위치가 숫자 기준으로 맞는다`() {
        val transformed = PhoneVisualTransformation(country("KR").format).filter(AnnotatedString("01012345678"))
        assertThat(transformed.text.text).isEqualTo("010-1234-5678")
        val mapping = transformed.offsetMapping
        assertThat(mapping.originalToTransformed(0)).isEqualTo(0)
        assertThat(mapping.originalToTransformed(3)).isEqualTo(3)
        assertThat(mapping.originalToTransformed(4)).isEqualTo(5)
        assertThat(mapping.originalToTransformed(11)).isEqualTo(13)
        assertThat(mapping.transformedToOriginal(4)).isEqualTo(3)
        assertThat(mapping.transformedToOriginal(13)).isEqualTo(11)
        for (offset in 0..11) assertThat(mapping.transformedToOriginal(mapping.originalToTransformed(offset))).isEqualTo(offset)
    }

    @Test
    fun `국가 검색은 이름과 영어 이름과 코드와 번호로 찾는다`() {
        val kr = country("KR")
        assertThat(countryMatches(kr, "korea", Locale.ENGLISH)).isTrue()
        assertThat(countryMatches(kr, "대한", Locale.KOREAN)).isTrue()
        assertThat(countryMatches(kr, "Korea", Locale.KOREAN)).isTrue()
        assertThat(countryMatches(kr, "+82", Locale.ENGLISH)).isTrue()
        assertThat(countryMatches(kr, "kr", Locale.ENGLISH)).isTrue()
        assertThat(countryMatches(kr, "japan", Locale.ENGLISH)).isFalse()
    }

    @Test
    fun `입력란은 서식대로 보이고 국가 버튼으로 시트를 열어 고른다`() {
        var phone by mutableStateOf(KPhoneNumber.empty(country("KR")))
        compose.setContent { KPhoneInput(phone, { phone = it }) }
        compose.onNode(hasSetTextAction()).performTextInput("01012345678")
        compose.waitForIdle()
        assertThat(phone.e164).isEqualTo("+821012345678")
        val shown = compose.onNode(hasSetTextAction()).fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        assertThat(shown).isEqualTo("010-1234-5678")
        compose.onNodeWithContentDescription("South Korea, +82").performClick()
        compose.waitForIdle()
        compose.onAllNodes(hasSetTextAction())[1].performTextInput("Japan")
        compose.waitForIdle()
        compose.onNode(hasText("Japan") and hasClickAction() and !hasSetTextAction()).performClick()
        compose.waitForIdle()
        assertThat(phone.country.regionCode).isEqualTo("JP")
        assertThat(phone.digits).isEqualTo("01012345678")
        compose.onNodeWithContentDescription("Japan, +81").assertExists()
    }

    @Test
    fun `저장했다 되살린다`() {
        val saved = with(KPhoneNumber.Saver) {
            androidx.compose.runtime.saveable.SaverScope { true }.save(KPhoneNumber(country("GB"), "07700900123"))
        }
        assertThat(KPhoneNumber.Saver.restore(checkNotNull(saved))).isEqualTo(KPhoneNumber(country("GB"), "07700900123"))
    }

    @Test
    fun `숫자 뒤에 친 더하기는 무시하고 빈 칸에 친 더하기는 국가 번호를 다 칠 때까지 들고 있다`() {
        val kr = KPhoneNumber(country("KR"), "010")
        val typedAfter = phoneInput(kr, "010+")
        assertThat(typedAfter.number).isEqualTo(kr)
        assertThat(typedAfter.pending).isNull()
        assertThat(phoneInput(kr, "01+0").number).isEqualTo(kr)
        val us = KPhoneNumber.empty(country("US"))
        assertThat(phoneInput(us, "+").pending).isEmpty()
        assertThat(phoneInput(us, "+8").pending).isEqualTo("8")
        val dialed = phoneInput(us, "+82")
        assertThat(dialed.pending).isNull()
        assertThat(dialed.number.country.regionCode).isEqualTo("KR")
        assertThat(dialed.number.isEmpty).isTrue()
        // 국가 번호를 고르기 전에 지운 더하기는 그냥 국내 번호 숫자가 된다.
        assertThat(phoneInput(us, "8").number.digits).isEqualTo("8")
        // 전체를 골라 더하기를 치면 기존 숫자는 비운다.
        assertThat(phoneInput(KPhoneNumber(country("US"), "4155"), "+").number.isEmpty).isTrue()
    }

    @Test
    fun `손으로 친 국제 번호로 국가를 바꾼다`() {
        var phone by mutableStateOf(KPhoneNumber.empty(country("US")))
        compose.setContent { KPhoneInput(phone, { phone = it }) }
        val field = compose.onNode(hasSetTextAction())
        field.performTextInput("+")
        compose.waitForIdle()
        assertThat(field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text).isEqualTo("+")
        field.performTextInput("8")
        compose.waitForIdle()
        assertThat(phone.country.regionCode).isEqualTo("US")
        field.performTextInput("2")
        compose.waitForIdle()
        assertThat(phone.country.regionCode).isEqualTo("KR")
        field.performTextInput("1012345678")
        compose.waitForIdle()
        assertThat(phone.e164).isEqualTo("+821012345678")
        field.performTextInput("+")
        compose.waitForIdle()
        assertThat(phone.e164).isEqualTo("+821012345678")
        compose.onNodeWithContentDescription("South Korea, +82").assertExists()
    }

    @Test
    fun `아랍-인도 숫자로 친 번호도 받는다`() {
        val kr = KPhoneNumber.empty(country("KR"))
        assertThat(phoneInput(kr, "٠١٠١٢٣٤٥٦٧٨").number.e164).isEqualTo("+821012345678")
        assertThat(phoneInput(kr, "۰۱۰۱۲۳۴۵۶۷۸").number.digits).isEqualTo("01012345678")
        assertThat(KPhoneNumber.parse("+٨٢ ١٠ ١٢٣٤ ٥٦٧٨", country("US")).e164).isEqualTo("+821012345678")
        assertThat(KPhoneNumber(country("KR"), "٠١٠").digits).isEqualTo("010")
        assertThat(countryMatches(country("KR"), "+٨٢", Locale.ENGLISH)).isTrue()
    }

    @Test
    fun `짧은 유선 번호와 아르헨티나 휴대폰과 베이징 번호를 맞게 다룬다`() {
        assertThat(KPhoneNumber(country("DE"), "03012345").isPossible).isTrue()
        assertThat(KPhoneNumber(country("DE"), "0331123").isPossible).isTrue()
        assertThat(KPhoneNumber(country("AT"), "0512345").isPossible).isTrue()
        val ar = KPhoneNumber.parse("+54 9 11 1234-5678", country("US"))
        assertThat(ar.country.regionCode).isEqualTo("AR")
        assertThat(ar.isPossible).isTrue()
        assertThat(ar.e164).isEqualTo("+5491112345678")
        assertThat(ar.formatted).isEqualTo("9 11 1234-5678")
        assertThat(KPhoneNumber(country("AR"), "1112345678").formatted).isEqualTo("11 1234-5678")
        val beijing = KPhoneNumber(country("CN"), "01012345678")
        assertThat(beijing.formatted).isEqualTo("0 10 1234 5678")
        assertThat(beijing.e164).isEqualTo("+861012345678")
        assertThat(KPhoneNumber(country("CN"), "13812345678").formatted).isEqualTo("138 1234 5678")
    }

    @Test
    fun `국가 버튼은 입력란 편집 노드 밖에 있고 RTL에서도 번호는 LTR로 놓인다`() {
        var phone by mutableStateOf(KPhoneNumber(country("US"), "4155550100"))
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { KPhoneInput(phone, { phone = it }) }
        }
        compose.onNode(hasContentDescription("United States, +1") and hasClickAction()).assertExists()
        compose.onNode(hasContentDescription("United States, +1") and hasAnyAncestor(hasSetTextAction())).assertDoesNotExist()
        val results = mutableListOf<TextLayoutResult>()
        compose.onNode(hasSetTextAction()).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        assertThat(results.single().layoutInput.style.textDirection).isEqualTo(TextDirection.Ltr)
        compose.onNode(hasSetTextAction()).performTextReplacement("")
        compose.waitForIdle()
        assertThat(phone.isEmpty).isTrue()
    }
}

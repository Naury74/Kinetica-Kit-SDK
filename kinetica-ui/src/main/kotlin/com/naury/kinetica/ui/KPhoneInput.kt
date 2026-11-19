package com.naury.kinetica.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.Collator
import java.util.Locale

/**
 * 국가 선택이 붙은 전화번호 입력란. 앞쪽의 국기와 국가 번호를 누르면 검색할 수 있는 국가 목록 시트가 열린다.
 * 입력한 숫자는 고른 나라의 자리 묶음 서식(한국 `010-1234-5678`, 미국 `(415) 555-0100` 등)으로 보이고, 값에는 숫자만 들어간다.
 * 서식이 없는 나라는 숫자를 묶지 않는다.
 *
 * `+82 10-1234-5678`처럼 `+`가 든 글을 붙여 넣거나 자동 채우기로 받으면 국가 번호를 읽어 국가까지 바꾼다. 자릿수는 그 나라 최대 길이에서 멈춘다.
 * 모양, 라벨, 오류, 지우기 버튼은 [KTextField]와 같다. TalkBack은 국가 버튼을 '국가 이름, +국가 번호'로 읽는다.
 *
 * ```kotlin
 * var phone by rememberSaveable(stateSaver = KPhoneNumber.Saver) { mutableStateOf(KPhoneNumber.empty()) }
 * KPhoneInput(phone, { phone = it }, error = if (phone.isPossible || phone.isEmpty) null else "번호를 확인하세요")
 * ```
 *
 * @param value 지금 번호. 처음 값은 `KPhoneNumber.empty()`(기기 지역의 국가)나 `KPhoneNumber.parse("+82…")`로 만든다.
 * @param onValueChange 숫자나 국가가 바뀐 번호를 받는다.
 * @param label 입력란 이름. 기본값은 '전화번호'다.
 * @param error 오류 문구. null이면 오류가 없는 상태다.
 * @param supportingText 입력란 아래 도움말. 오류가 있으면 오류 문구가 대신 보인다.
 * @param enabled false면 입력도 국가 선택도 받지 않고 흐리게 그린다.
 * @param countries 시트에 보일 국가. 비어 있으면 [IllegalArgumentException]을 던진다. [value]의 국가가 없어도 그대로 보인다.
 * @param imeAction 키보드 동작 키
 * @param keyboardActions 동작 키를 눌렀을 때 할 일
 */
@Composable
public fun KPhoneInput(
    value: KPhoneNumber,
    onValueChange: (KPhoneNumber) -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.kinetica_ui_phone_label),
    error: String? = null,
    supportingText: String? = null,
    enabled: Boolean = true,
    countries: List<KPhoneCountry> = KPhoneCountries.all,
    imeAction: ImeAction = ImeAction.Done,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    variant: KTextFieldVariant = KTextFieldVariant.Surface,
    surface: SurfaceStyle = KineticaTheme.surface,
) {
    require(countries.isNotEmpty()) { "countries가 비어 있으면 안 됩니다." }
    var picking by rememberSaveable { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales.get(0) ?: Locale.ROOT
    val transformation = remember(value.country) { PhoneVisualTransformation(value.country.format) }
    KTextField(
        value = value.digits,
        onValueChange = { raw -> onValueChange(phoneInput(value, raw)) },
        label = label,
        modifier = modifier,
        error = error,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = imeAction, autoCorrectEnabled = false),
        visualTransformation = transformation,
        keyboardActions = keyboardActions,
        enabled = enabled,
        surface = surface,
        supportingText = supportingText,
        leadingIcon = { CountryButton(value.country, locale, enabled) { picking = true } },
        variant = variant,
    )
    CountrySheet(picking, value.country, countries, locale, surface, onDismiss = { picking = false }) { country ->
        picking = false
        if (country != value.country) onValueChange(value.copy(country = country, digits = value.digits.take(maxInput(country))))
    }
}

/** 입력란에서 받은 글을 번호로 바꾼다. `+`가 있으면 국제 번호로 읽고, 아니면 숫자만 남겨 그 나라 최대 길이에서 자른다. */
internal fun phoneInput(current: KPhoneNumber, raw: String): KPhoneNumber {
    val plus = raw.indexOf('+')
    if (plus >= 0) {
        val parsed = KPhoneNumber.parse(raw.substring(plus), current.country)
        return parsed.copy(digits = parsed.digits.take(maxInput(parsed.country)))
    }
    return current.copy(digits = raw.filter { it in '0'..'9' }.take(maxInput(current.country)))
}

/** 국내 접두까지 친 경우를 생각한 최대 입력 자릿수 */
private fun maxInput(country: KPhoneCountry): Int = country.format.maxDigits + country.format.trunk.length

@Composable
private fun CountryButton(country: KPhoneCountry, locale: Locale, enabled: Boolean, onClick: () -> Unit) {
    val name = country.displayName(locale)
    val description = stringResource(R.string.kinetica_ui_phone_country_button, name, country.dialCode)
    val changeLabel = stringResource(R.string.kinetica_ui_phone_change_country)
    val ink = LocalKineticaContentColor.current
    Row(
        Modifier
            .heightIn(min = 40.dp)
            .kClickable(RoundedCornerShape(10.dp), enabled = enabled, onClickLabel = changeLabel, onClick = onClick)
            .clearAndSetSemantics { contentDescription = description }
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ThemedText(country.flag, style = TextStyle(fontSize = 20.sp))
        ThemedText("+${country.dialCode}", style = TextStyle(color = ink, fontSize = 16.sp, fontWeight = FontWeight.Medium))
        Glyph(KGlyphs.ChevronDown, ink, size = 14.dp)
    }
}

/** 국가 목록 시트. 고른 국가를 맨 위에 두고 나머지는 기기 언어의 이름순으로 늘어놓는다. */
@Composable
@Suppress("LongParameterList") // 시트 하나를 그리는 데 필요한 값을 그대로 받는다.
private fun CountrySheet(
    visible: Boolean,
    selected: KPhoneCountry,
    countries: List<KPhoneCountry>,
    locale: Locale,
    surface: SurfaceStyle,
    onDismiss: () -> Unit,
    onSelect: (KPhoneCountry) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val sorted = remember(countries, locale) {
        val collator = Collator.getInstance(locale)
        countries.sortedWith { a, b -> collator.compare(a.displayName(locale), b.displayName(locale)) }
    }
    val shown = remember(sorted, query, selected) {
        val matches = sorted.filter { countryMatches(it, query, locale) }
        if (query.isBlank()) listOf(selected) + matches.filter { it != selected } else matches
    }
    val title = stringResource(R.string.kinetica_ui_phone_country_title)
    KSheet(visible, onDismiss, surface = surface.forPopup(), title = title, onDismissed = { query = "" }) {
        KSearchBar(
            query,
            { query = it },
            {},
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = stringResource(R.string.kinetica_ui_phone_search),
            showCancel = false,
        )
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            items(shown, key = { it.regionCode }) { country ->
                val chosen = country == selected
                KListItem(
                    country.displayName(locale),
                    Modifier.semantics { this.selected = chosen },
                    leading = KListLeading.Custom { ThemedText(country.flag, style = TextStyle(fontSize = 24.sp)) },
                    trailing = KListTrailing.Value(
                        "+${country.dialCode}",
                        if (chosen) KineticaTheme.colors.accent else Color.Unspecified,
                    ),
                    onClick = { onSelect(country) },
                )
            }
        }
    }
}

/** 기기 언어 이름, 영어 이름, 지역 코드, 국가 번호 중 하나라도 맞으면 true */
internal fun countryMatches(country: KPhoneCountry, query: String, locale: Locale): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true
    val digits = q.removePrefix("+")
    if (digits.isNotEmpty() && digits.all { it in '0'..'9' }) return country.dialCode.startsWith(digits)
    return country.displayName(locale).contains(q, ignoreCase = true) ||
        country.displayName(Locale.ENGLISH).contains(q, ignoreCase = true) ||
        country.regionCode.equals(q, ignoreCase = true)
}

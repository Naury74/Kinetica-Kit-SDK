package com.naury.kinetica.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.sp
import java.text.Collator
import java.util.Locale

/**
 * 국가 선택이 붙은 전화번호 입력란. 앞쪽의 국기와 국가 번호를 누르면 검색할 수 있는 국가 목록 시트가 열린다.
 * 입력한 숫자는 고른 나라의 자리 묶음 서식(한국 `010-1234-5678`, 미국 `(415) 555-0100` 등)으로 보이고, 값에는 숫자만 들어간다.
 * 서식이 없는 나라는 숫자를 묶지 않는다.
 *
 * `+82 10-1234-5678`처럼 `+`가 든 글을 붙여 넣거나 자동 채우기로 받으면 국가 번호를 읽어 국가까지 바꾼다. 빈 입력란에 `+`와 국가 번호를 직접 쳐도
 * 국가 번호를 다 친 순간 국가가 바뀐다. 숫자 뒤에 친 `+`는 무시한다. 자릿수는 그 나라 최대 길이에서 멈춘다.
 * 아랍-인도 숫자처럼 다른 문자 체계의 숫자는 `0`~`9`로 바꿔 받고, 번호는 RTL 화면에서도 왼쪽에서 오른쪽으로 보인다.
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
    // `+` 뒤에 국가 번호를 다 칠 때까지는 값에 넣을 수 없으므로 입력란 안에만 들고 있는다.
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    val dialing = pending?.takeIf { value.isEmpty }
    val locale = LocalConfiguration.current.locales.get(0) ?: Locale.ROOT
    val formatted = remember(value.country) { PhoneVisualTransformation(value.country.format) }
    val anchor = remember { CountryAnchor() }
    // 국가 버튼을 입력란 장식 안에 두면 입력란 편집 노드의 자식이 되어 TalkBack이 버튼에 따로 머물지 못한다.
    // 장식에는 같은 크기의 빈 자리만 두고, 버튼은 형제로 그 자리 위에 올린다.
    Box(modifier.onGloballyPositioned { anchor.box = it }.semantics { isTraversalGroup = true }) {
        CompositionLocalProvider(LocalFieldLtrInput provides true) {
            KTextField(
                value = if (dialing != null) "+$dialing" else value.digits,
                onValueChange = { raw ->
                    val edit = phoneInput(value, raw)
                    pending = edit.pending
                    if (edit.number != value) onValueChange(edit.number)
                },
                label = label,
                error = error,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = imeAction, autoCorrectEnabled = false),
                visualTransformation = if (dialing != null) VisualTransformation.None else formatted,
                keyboardActions = keyboardActions,
                enabled = enabled,
                surface = surface,
                supportingText = supportingText,
                leadingIcon = { CountrySlot(anchor) },
                variant = variant,
            )
        }
        CountryButton(
            value.country,
            locale,
            enabled,
            surface.muted(COUNTRY_INK_ALPHA),
            Modifier.align(AbsoluteAlignment.TopLeft).overSlot(anchor, enabled),
        ) { picking = true }
    }
    CountrySheet(picking, value.country, countries, locale, surface, onDismiss = { picking = false }) { country ->
        picking = false
        pending = null
        if (country != value.country) onValueChange(value.copy(country = country, digits = value.digits.take(maxInput(country))))
    }
}

/** 장식 안 빈 자리와 그 위에 올릴 국가 버튼의 위치. 둘이 배치될 때마다 버튼 위치를 다시 잰다. */
private class CountryAnchor {
    var size by mutableStateOf(IntSize.Zero)
    var position by mutableStateOf<IntOffset?>(null)
        private set
    var box: LayoutCoordinates? = null
        set(value) {
            field = value
            update()
        }
    var slot: LayoutCoordinates? = null
        set(value) {
            field = value
            update()
        }

    private fun update() {
        val parent = box?.takeIf { it.isAttached } ?: return
        val child = slot?.takeIf { it.isAttached } ?: return
        position = parent.localPositionOf(child, Offset.Zero).round()
    }
}

/** 입력란 장식 안에서 국가 버튼 크기만큼 자리를 비워 둔다. */
@Composable
private fun CountrySlot(anchor: CountryAnchor) {
    val size = anchor.size
    val density = LocalDensity.current
    Spacer(
        Modifier
            .size(with(density) { size.width.toDp() }, with(density) { size.height.toDp() })
            .onGloballyPositioned { anchor.slot = it },
    )
}

/** 국가 버튼을 빈 자리 위에 놓는다. 자리를 재기 전에는 엉뚱한 곳에 한 프레임 보이지 않게 숨기고, 입력란보다 먼저 읽힌다. */
private fun Modifier.overSlot(anchor: CountryAnchor, enabled: Boolean): Modifier = this
    .absoluteOffset { anchor.position ?: IntOffset.Zero }
    .onSizeChanged { anchor.size = it }
    .graphicsLayer {
        alpha = when {
            anchor.position == null -> 0f
            enabled -> 1f
            else -> COUNTRY_DISABLED_ALPHA
        }
    }
    .semantics { traversalIndex = -1f }

/** 입력란 한 번의 변경 결과. [pending]이 null이 아니면 `+` 뒤에 국가 번호를 치는 중이고, 그 숫자를 담는다. */
internal class PhoneEdit(val number: KPhoneNumber, val pending: String?)

/**
 * 입력란에서 받은 글을 번호로 바꾼다. 맨 앞의 `+`는 국제 번호의 시작으로 보고, 국가 번호를 다 칠 때까지 [PhoneEdit.pending]으로 들고 있다가
 * 국가를 바꾼다. 숫자 뒤에 친 `+`는 무시한다. 그 밖에는 숫자만 남겨 그 나라 최대 길이에서 자른다.
 */
internal fun phoneInput(current: KPhoneNumber, raw: String): PhoneEdit {
    val plus = raw.indexOf('+')
    if (plus < 0 || asciiDigits(raw.substring(0, plus)).isNotEmpty()) {
        return PhoneEdit(current.copy(digits = asciiDigits(raw).take(maxInput(current.country))), null)
    }
    val rest = asciiDigits(raw.substring(plus))
    // 국가 번호는 서로 다른 번호의 앞부분이 되지 않으므로, 앞에서부터 맞는 번호가 하나라도 있으면 국가 번호를 다 친 것이다.
    val known = (1..minOf(MAX_DIAL_LENGTH, rest.length)).any { KPhoneCountries.forDialCode(rest.take(it)) != null }
    if (!known && rest.length < MAX_DIAL_LENGTH) return PhoneEdit(current.copy(digits = ""), rest)
    val parsed = KPhoneNumber.parse("+$rest", current.country)
    return PhoneEdit(parsed.copy(digits = parsed.digits.take(maxInput(parsed.country))), null)
}

/** 국내 접두까지 친 경우를 생각한 최대 입력 자릿수 */
private fun maxInput(country: KPhoneCountry): Int = country.format.maxDigits + country.format.trunk.length

private const val COUNTRY_INK_ALPHA = 0.6f
private const val DECIMAL = 10
private const val COUNTRY_DISABLED_ALPHA = 0.5f

@Composable
private fun CountryButton(country: KPhoneCountry, locale: Locale, enabled: Boolean, ink: Color, modifier: Modifier, onClick: () -> Unit) {
    val name = country.displayName(locale)
    val description = stringResource(R.string.kinetica_ui_phone_country_button, name, country.dialCode)
    val changeLabel = stringResource(R.string.kinetica_ui_phone_change_country)
    Row(
        modifier
            .heightIn(min = 40.dp)
            .kClickable(RoundedCornerShape(10.dp), enabled = enabled, onClickLabel = changeLabel, onClick = onClick)
            .clearAndSetSemantics { contentDescription = description }
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ThemedText(country.flag, style = TextStyle(fontSize = 20.sp))
        ThemedText(
            "+${country.dialCode}",
            style = TextStyle(color = ink, fontSize = 16.sp, fontWeight = FontWeight.Medium, textDirection = TextDirection.Ltr),
        )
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
    if (digits.isNotEmpty() && digits.all { Character.digit(it, DECIMAL) >= 0 }) return country.dialCode.startsWith(asciiDigits(digits))
    return country.displayName(locale).contains(q, ignoreCase = true) ||
        country.displayName(Locale.ENGLISH).contains(q, ignoreCase = true) ||
        country.regionCode.equals(q, ignoreCase = true)
}

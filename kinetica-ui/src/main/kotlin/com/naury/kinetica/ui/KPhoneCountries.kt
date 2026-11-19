package com.naury.kinetica.ui

import androidx.compose.runtime.Immutable
import java.util.Locale

/**
 * 전화번호의 국가(지역). [KPhoneCountries]에서 얻는다. 같은 [regionCode]면 같은 국가다.
 *
 * 주요 국가 40여 곳은 국내 번호를 자리 묶음 서식(예: 한국 `010-1234-5678`)으로 보이고, 나머지는 숫자를 묶지 않는다.
 */
@Immutable
public class KPhoneCountry internal constructor(
    /** ISO 3166-1 두 글자 지역 코드. 대문자다(예: "KR"). */
    public val regionCode: String,
    /** `+` 없는 국가 번호(예: "82"). 미국과 캐나다처럼 여러 지역이 같은 번호를 쓰기도 한다. */
    public val dialCode: String,
    internal val format: PhoneFormat,
) {
    /** 국기 이모지. 지역 표시 기호 두 개로 만들고, 글꼴에 국기가 없으면 두 글자로 보인다. */
    public val flag: String
        get() = buildString {
            regionCode.forEach { appendCodePoint(REGIONAL_INDICATOR_A + (it - 'A')) }
        }

    /** [locale] 언어로 쓴 국가 이름(`java.util.Locale` 표시 이름). 이름이 없으면 [regionCode]다. */
    public fun displayName(locale: Locale = Locale.getDefault()): String =
        Locale.Builder().setRegion(regionCode).build().getDisplayCountry(locale).ifEmpty { regionCode }

    override fun equals(other: Any?): Boolean = other is KPhoneCountry && other.regionCode == regionCode

    override fun hashCode(): Int = regionCode.hashCode()

    override fun toString(): String = "KPhoneCountry($regionCode, +$dialCode)"
}

/** 전화번호 국가 목록. 라이브러리 안에 든 표를 쓰므로 통신사 번호 대역까지는 알지 못한다. */
public object KPhoneCountries {
    /** 국가 번호가 있는 모든 지역. 지역 코드 순이다. */
    public val all: List<KPhoneCountry> by lazy { buildCountries() }

    private val byRegion: Map<String, KPhoneCountry> by lazy { all.associateBy { it.regionCode } }

    /** [regionCode] 국가. 대소문자를 가리지 않고, 모르는 코드면 null이다. */
    public fun forRegion(regionCode: String): KPhoneCountry? = byRegion[regionCode.uppercase(Locale.ROOT)]

    /**
     * [dialCode]를 쓰는 대표 국가. 여러 지역이 같은 번호를 쓰면 [preferred]가 그중 하나일 때 그것을, 아니면 대표 지역(+1은 미국, +7은 러시아,
     * +44는 영국)을 돌려준다. 모르는 번호면 null이다.
     */
    public fun forDialCode(dialCode: String, preferred: KPhoneCountry? = null): KPhoneCountry? {
        if (preferred != null && preferred.dialCode == dialCode) return preferred
        val matches = all.filter { it.dialCode == dialCode }
        return matches.firstOrNull { it.regionCode in MAIN_REGIONS } ?: matches.firstOrNull()
    }

    /** 기기 지역([Locale.getDefault]의 나라)의 국가. 지역이 없거나 모르면 미국이다. */
    public fun forDevice(): KPhoneCountry = forLocale(Locale.getDefault())

    /** [locale]의 나라. 나라가 없거나 모르면 미국이다. */
    public fun forLocale(locale: Locale): KPhoneCountry = forRegion(locale.country) ?: checkNotNull(forRegion("US"))
}

/**
 * 국내 번호 서식.
 *
 * @property trunk 국내에서 걸 때만 앞에 붙이는 접두(대개 "0"). 국제 번호에서는 뺀다.
 * @property trunkMode 사용자가 접두를 쳤을 때 다루는 방법
 * @property minDigits 접두를 뺀 국내 번호의 최소 자릿수
 * @property maxDigits 접두를 뺀 국내 번호의 최대 자릿수
 * @property patterns `#`이 숫자 한 자리인 자리 묶음. `2:#-####-####`처럼 앞에 숫자와 `:`을 붙이면 그 숫자로 시작하는 번호에만 쓴다.
 *   `13/14:…`처럼 `/`로 나눈 앞자리는 그중 하나로 시작하면 쓴다.
 */
@Immutable
internal class PhoneFormat(val trunk: String, val trunkMode: TrunkMode, val minDigits: Int, val maxDigits: Int, val patterns: List<String>)

/** 국내 접두를 다루는 방법 */
internal enum class TrunkMode {
    /** 접두를 서식에 붙여 보인다(한국 `010-…`). */
    Keep,

    /** 접두를 공백으로 띄워 보인다. 국내 번호가 접두 숫자로 시작하지 않는 나라다(미국 `1 (415) …`). */
    Separate,

    /** 국내 번호가 접두 숫자로 시작할 수 있어, 최대 자릿수를 넘을 때만 접두로 본다(러시아 `8 …`). */
    WhenLong,
}

private const val REGIONAL_INDICATOR_A = 0x1F1E6
private const val E164_MAX = 15
private const val DEFAULT_MIN = 4

private val MAIN_REGIONS = setOf("US", "RU", "GB", "AU", "RE", "GP", "NO", "FI", "MA", "CW", "IT")

private fun buildCountries(): List<KPhoneCountry> {
    val formats = FORMAT_TABLE.trim().lines().associate { line ->
        val columns = line.trim().split('|')
        val (min, max, patterns) = columns.drop(2)
        columns[0] to parseFormat(columns[1], min.toInt(), max.toInt(), patterns.split(','))
    }
    return DIAL_TABLE.trim().split(Regex("\\s+")).map { entry ->
        val region = entry.substring(0, 2)
        val dial = entry.substring(2)
        val format = formats[region] ?: defaultFormat(dial)
        KPhoneCountry(region, dial, format)
    }.sortedBy { it.regionCode }
}

private fun parseFormat(trunk: String, min: Int, max: Int, patterns: List<String>): PhoneFormat {
    val mode = when (trunk.lastOrNull()) {
        's' -> TrunkMode.Separate
        'l' -> TrunkMode.WhenLong
        else -> TrunkMode.Keep
    }
    return PhoneFormat(trunk.filter(Char::isDigit), mode, min, max, patterns)
}

/** 표에 없는 나라. 대부분 "0"을 국내 접두로 쓰고 국내 번호는 0으로 시작하지 않으므로 그렇게 본다. 북미 번호 계획은 "1"이다. */
private fun defaultFormat(dial: String): PhoneFormat =
    PhoneFormat(if (dial == "1") "1" else "0", TrunkMode.Separate, DEFAULT_MIN, E164_MAX - dial.length, emptyList())

/**
 * 서식이 있는 나라. `지역|접두와 방식|최소|최대|자리 묶음들`.
 * 접두 방식은 끝 글자로 정한다. 없으면 붙여 보이고, `s`는 띄워 보이고, `l`은 너무 길 때만 접두로 본다.
 */
private const val FORMAT_TABLE = """
KR|0|8|10|2:#-###-####,2:#-####-####,##-###-####,##-####-####
US|1s|10|10|(###) ###-####
CA|1s|10|10|(###) ###-####
JP|0|9|10|3:#-####-####,6:#-####-####,##-###-####,##-####-####
CN|0s|9|11|10:## #### ####,13/14/15/16/17/18/19:### #### ####,## ########,### ########
TW|0|8|9|9:### ### ###,2:# #### ####,# ### ####
HK||8|8|#### ####
MO||8|8|#### ####
SG||8|8|#### ####
IN|0s|10|10|##### #####
ID|0|9|12|###-####-#####
TH|0|8|9|2:# ### ####,## ### ####
VN|0|9|10|### ### ###,## #### ####
PH|0|10|10|### ### ####
MY|0|9|10|##-### ####,##-#### ####
AU|0|9|9|4:### ### ###,# #### ####
NZ|0|8|10|2:## ### ####,2:## #### ####,# ### ####
GB|0|10|10|7:#### ######,20:## #### ####,#### ######
IE|0|9|9|8:## ### ####,# ### ####
DE|0|5|13|1:### ########,## ########
AT|0|4|13|### #######,### ########
CH|0|9|9|## ### ## ##
FR|0|9|9|# ## ## ## ##
BE|0|8|9|4:### ## ## ##,# ### ## ##
NL|0|9|9|6:# ########,## #######
ES||9|9|### ## ## ##
PT||9|9|### ### ###
IT||6|11|3:### ### ####,## ########
SE|0|7|9|7:##-### ## ##,#-### ### ##
NO||8|8|### ## ###
DK||8|8|## ## ## ##
FI|0|5|10|## ### ####
PL||9|9|### ### ###
CZ||9|9|### ### ###
GR||10|10|### ### ####
RU|8l|10|10|(###) ###-##-##
KZ|8l|10|10|(###) ###-##-##
UA|0|9|9|## ### ## ##
TR|0|10|10|### ### ## ##
IL|0|8|9|5:##-###-####,#-###-####
AE|0|8|9|5:## ### ####,# ### ####
SA|0|9|9|5:## ### ####,# ### ####
EG|0|9|10|1:## #### ####,# #### ####
ZA|0|9|9|## ### ####
NG|0|10|10|### ### ####
BR|0s|10|11|(##) ####-####,(##) #####-####
MX||10|10|## #### ####
AR|0s|10|11|9:# ## ####-####,## ####-####
CL||9|9|# #### ####
CO||10|10|### ### ####
"""

/** 지역 코드 두 글자 뒤에 국가 번호. ITU-T E.164 배정을 따른다. */
private const val DIAL_TABLE = """
AD376 AE971 AF93 AG1 AI1 AL355 AM374 AO244 AR54 AS1 AT43 AU61 AW297 AX358 AZ994 BA387 BB1 BD880 BE32 BF226 BG359 BH973 BI257
BJ229 BL590 BM1 BN673 BO591 BQ599 BR55 BS1 BT975 BW267 BY375 BZ501 CA1 CC61 CD243 CF236 CG242 CH41 CI225 CK682 CL56 CM237 CN86
CO57 CR506 CU53 CV238 CW599 CX61 CY357 CZ420 DE49 DJ253 DK45 DM1 DO1 DZ213 EC593 EE372 EG20 EH212 ER291 ES34 ET251 FI358 FJ679
FK500 FM691 FO298 FR33 GA241 GB44 GD1 GE995 GF594 GG44 GH233 GI350 GL299 GM220 GN224 GP590 GQ240 GR30 GT502 GU1 GW245 GY592 HK852
HN504 HR385 HT509 HU36 ID62 IE353 IL972 IM44 IN91 IO246 IQ964 IR98 IS354 IT39 JE44 JM1 JO962 JP81 KE254 KG996 KH855 KI686 KM269
KN1 KP850 KR82 KW965 KY1 KZ7 LA856 LB961 LC1 LI423 LK94 LR231 LS266 LT370 LU352 LV371 LY218 MA212 MC377 MD373 ME382 MF590 MG261
MH692 MK389 ML223 MM95 MN976 MO853 MP1 MQ596 MR222 MS1 MT356 MU230 MV960 MW265 MX52 MY60 MZ258 NA264 NC687 NE227 NF672 NG234 NI505
NL31 NO47 NP977 NR674 NU683 NZ64 OM968 PA507 PE51 PF689 PG675 PH63 PK92 PL48 PM508 PR1 PS970 PT351 PW680 PY595 QA974 RE262 RO40
RS381 RU7 RW250 SA966 SB677 SC248 SD249 SE46 SG65 SH290 SI386 SJ47 SK421 SL232 SM378 SN221 SO252 SR597 SS211 ST239 SV503 SX1 SY963
SZ268 TC1 TD235 TG228 TH66 TJ992 TK690 TL670 TM993 TN216 TO676 TR90 TT1 TV688 TW886 TZ255 UA380 UG256 US1 UY598 UZ998 VA39 VC1 VE58
VG1 VI1 VN84 VU678 WF681 WS685 XK383 YE967 YT262 ZA27 ZM260 ZW263
"""

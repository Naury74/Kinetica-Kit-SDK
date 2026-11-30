// 화면 모양 값(간격·크기·색)은 그 자리에서 읽는 편이 낫다.
@file:Suppress("MagicNumber")

package com.naury.kinetica.showcase

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import com.naury.kinetica.ui.KButton
import com.naury.kinetica.ui.KButtonSize
import com.naury.kinetica.ui.KIcons
import com.naury.kinetica.ui.KRangeSlider
import com.naury.kinetica.ui.KTextArea
import com.naury.kinetica.ui.KTextField
import com.naury.kinetica.ui.KVariant
import com.naury.kinetica.ui.KineticaTheme
import com.naury.kinetica.ui.LocalKineticaContentColor
import java.util.Locale
import kotlin.math.roundToInt

private const val DEMO_SOURCE = "FieldOptionDemos.kt"

/** 라벨 없는 입력란과 최소 간격이 있는 구간 슬라이더. 입력 탭의 폼 데모 뒤에 놓는다. */
internal fun LazyListScope.fieldOptionDemos() {
    item { BareFieldCard() }
    item { MinRangeCard() }
}

@Composable
private fun BareFieldCard() {
    var memo by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("배경") }
    var caption by rememberSaveable { mutableStateOf("") }
    val captionLinks = Regex("https?://").findAll(caption).count()
    val trimmed = name.trim()
    val duplicated = trimmed in LAYER_NAMES && trimmed != "배경"
    val empty = trimmed.isEmpty()
    val problem = when {
        empty -> "이름을 비워 둘 수 없어요"
        duplicated -> "'$trimmed' 레이어가 이미 있어요"
        else -> null
    }
    DemoCard(
        DEMO_SOURCE,
        "라벨 없는 입력란",
        "label 없이 placeholder만 주면 안내 글이 비어 있는 동안 늘 보이고 글자는 세로 가운데에 놓입니다. " +
            "아래 레이어 이름 칸은 isError만 켜고, 오류 문구와 이름 제안은 화면이 직접 그립니다. 다른 레이어 이름인 '그림자'나 '글자'를 넣어 보세요. " +
            "여러 줄 입력란인 KTextArea도 같은 규칙이라 사진 설명 칸은 라벨 없이 쓰고, 링크를 둘 넘게 붙이면 isError만 켭니다.",
    ) {
        KTextField(memo, { memo = it }, placeholder = "메모 검색", modifier = Modifier.fillMaxWidth())
        KTextField(
            name,
            { name = it },
            placeholder = "레이어 이름",
            modifier = Modifier.fillMaxWidth(),
            isError = problem != null,
        )
        if (problem != null) {
            val danger = KineticaTheme.colors.destructive
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Image(rememberVectorPainter(KIcons.Info), null, Modifier.size(18.dp), colorFilter = ColorFilter.tint(danger))
                Label(problem, 13, modifier = Modifier.weight(1f), color = danger)
                KButton("${suggest(trimmed)} 쓰기", { name = suggest(trimmed) }, variant = KVariant.Text, size = KButtonSize.Small)
            }
        } else {
            Label("쓸 수 있는 이름이에요", 13, color = LocalKineticaContentColor.current.copy(alpha = 0.7f))
        }
        KTextArea(
            caption,
            { caption = it },
            placeholder = "사진 설명",
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            maxLines = 4,
            isError = captionLinks > MAX_CAPTION_LINKS,
        )
        if (captionLinks > MAX_CAPTION_LINKS) {
            Label("링크는 ${MAX_CAPTION_LINKS}개까지 붙일 수 있어요", 13, color = KineticaTheme.colors.destructive)
        }
    }
}

private const val MAX_CAPTION_LINKS = 2

/** 겹치지 않는 새 레이어 이름. 비어 있으면 '레이어'에서 시작한다. */
private fun suggest(base: String): String {
    val stem = base.ifEmpty { "레이어" }
    return generateSequence(2) { it + 1 }.map { "$stem $it" }.first { it !in LAYER_NAMES }
}

@Composable
private fun MinRangeCard() {
    var start by rememberSaveable { mutableFloatStateOf(12f) }
    var end by rememberSaveable { mutableFloatStateOf(20f) }
    var price by rememberSaveable { mutableStateOf(listOf(3f, 8f)) }
    DemoCard(
        DEMO_SOURCE,
        "최소 간격이 있는 구간",
        "minRange를 주면 두 손잡이가 그 간격 안으로 다가오지 못합니다. 위는 영상 구간을 3초보다 짧게 자를 수 없고, " +
            "아래는 눈금이 1만 원 단위라 1.5만 원 간격을 두 칸으로 올려 지킵니다. 끝에 막히면 반대쪽 손잡이를 밀어냅니다.",
    ) {
        Label("자를 구간 ${seconds(start)}부터 ${seconds(end)}까지, ${seconds(end - start)}", 14)
        KRangeSlider(
            start..end,
            {
                start = it.start
                end = it.endInclusive
            },
            Modifier.fillMaxWidth(),
            valueRange = 0f..30f,
            valueLabel = ::seconds,
            minRange = 3f,
        )
        Label("가격 ${price[0].roundToInt()}만 원부터 ${price[1].roundToInt()}만 원까지", 14)
        KRangeSlider(
            price[0]..price[1],
            { price = listOf(it.start, it.endInclusive) },
            Modifier.fillMaxWidth(),
            valueRange = 0f..10f,
            steps = 9,
            valueLabel = { "${it.roundToInt()}만 원" },
            minRange = 1.5f,
        )
    }
}

private fun seconds(value: Float): String = String.format(Locale.KOREA, "%.1f초", value)

private val LAYER_NAMES = setOf("배경", "그림자", "글자", "글자 2", "스티커")

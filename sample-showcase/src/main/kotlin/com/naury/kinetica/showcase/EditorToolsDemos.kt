// 화면 모양 값(간격·크기·색)은 그 자리에서 읽는 편이 낫다.
@file:Suppress("MagicNumber")

package com.naury.kinetica.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.naury.kinetica.ui.KButton
import com.naury.kinetica.ui.KButtonSize
import com.naury.kinetica.ui.KIcons
import com.naury.kinetica.ui.KPermissionPrompt
import com.naury.kinetica.ui.KPermissionStatus
import com.naury.kinetica.ui.KSegmentedControl
import com.naury.kinetica.ui.KToolItem
import com.naury.kinetica.ui.KToolStrip
import com.naury.kinetica.ui.KToolStripArrangement
import com.naury.kinetica.ui.KToolStripLayout
import com.naury.kinetica.ui.KVariant
import com.naury.kinetica.ui.KineticaTheme

private const val DEMO_SOURCE = "EditorToolsDemos.kt"

// 배치 고르기의 마지막 칸은 칸 수를 정한 격자다.
private const val GRID_CHOICE = 3
private const val GRID_COLUMNS = 4

/** 편집기 도구 줄. 미디어 탭의 편집 데모 뒤에 놓는다. */
internal fun LazyListScope.toolStripDemos() {
    item { ToolStripCard() }
}

/** 권한 안내 화면. 피드백 탭의 빈 화면 데모 뒤에 놓는다. */
internal fun LazyListScope.permissionPromptDemos() {
    item { PermissionPromptCard() }
}

@Composable
private fun ToolStripCard() {
    var open by rememberSaveable { mutableStateOf<Any?>("adjust") }
    var layout by rememberSaveable { mutableIntStateOf(0) }
    var spread by rememberSaveable { mutableIntStateOf(0) }
    val destructive = KineticaTheme.colors.destructive
    val tools = listOf(
        KToolItem("crop", "자르기", KIcons.Crop),
        KToolItem("rotate", "회전", KIcons.Rotate),
        KToolItem("flip", "뒤집기", KIcons.Flip),
        KToolItem("adjust", "밝기와 색 보정", KIcons.Sun),
        KToolItem("filter", "필터", KIcons.Filter, dot = true),
        KToolItem("text", "글자", KIcons.Edit),
        KToolItem("sticker", "스티커", KIcons.Star, badge = 3),
        KToolItem("compare", "비교", KIcons.Compare, enabled = false),
        KToolItem("frame", "틀", KIcons.Grid),
        KToolItem("delete", "삭제", KIcons.Trash, tint = destructive),
    )
    val label = tools.firstOrNull { it.key == open }?.label
    DemoCard(
        DEMO_SOURCE,
        "편집기 도구 줄",
        "좁은 화면에서는 한 줄로 스크롤하고, 가려진 쪽 끝이 흐려지며 작은 화살표가 뜹니다. 화살표를 누르면 한 쪽 넘어갑니다. " +
            "펼친 폴더블이나 태블릿에서는 여러 줄로 늘어놓고, 옆 패널처럼 칸 수를 정한 격자로도 놓을 수 있습니다. " +
            "긴 이름은 두 줄까지 보이고 같은 줄 도구 높이는 같습니다. 도구는 버튼이라 TalkBack은 열린 도구에 '선택됨'을 붙여 읽습니다.",
    ) {
        KSegmentedControl(listOf("자동", "스크롤", "여러 줄", "4칸 격자"), layout, { layout = it }, Modifier.fillMaxWidth())
        KSegmentedControl(listOf("시작", "가운데", "고르게"), spread, { spread = it }, Modifier.fillMaxWidth())
        Box(
            Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(innerShape)
                .background(Brush.linearGradient(listOf(Color(0xFFFFB88C), Color(0xFFDE6262)))),
            contentAlignment = Alignment.Center,
        ) {
            Label(label?.let { "$it 도구가 열려 있어요" } ?: "도구를 골라 보세요", 15, FontWeight.SemiBold, color = Color.White)
        }
        KToolStrip(
            tools,
            onItemClick = { open = if (open == it.key) null else it.key },
            selectedKey = open,
            layout = if (layout == GRID_CHOICE) KToolStripLayout.Wrap else KToolStripLayout.entries[layout],
            arrangement = KToolStripArrangement.entries[spread],
            columns = if (layout == GRID_CHOICE) GRID_COLUMNS else null,
            labelMaxLines = 2,
        )
    }
}

@Composable
private fun PermissionPromptCard() {
    var status by rememberSaveable { mutableStateOf(KPermissionStatus.NotRequested) }
    var picked by rememberSaveable { mutableIntStateOf(0) }
    var compact by rememberSaveable { mutableStateOf(false) }
    val choices = listOf(
        KPermissionStatus.NotRequested,
        KPermissionStatus.Denied,
        KPermissionStatus.PermanentlyDenied,
        KPermissionStatus.Partial,
    )
    DemoCard(
        DEMO_SOURCE,
        "권한 안내",
        "빈 화면 위에 권한 상태에 맞는 문구와 버튼을 얹습니다. 더 묻지 못하는 상태에서는 이 앱의 설정 화면을 엽니다. " +
            "여기서는 권한을 실제로 요청하지 않고, 요청 버튼을 누르면 다음 상태로 넘어갑니다. " +
            "작게를 고르면 가로 화면의 낮은 시트에 맞게 그림을 빼고 버튼을 나란히 놓습니다.",
    ) {
        KSegmentedControl(listOf("처음", "거절", "차단", "일부"), picked, {
            picked = it
            status = choices[it]
        }, Modifier.fillMaxWidth())
        KSegmentedControl(listOf("보통", "작게"), if (compact) 1 else 0, { compact = it == 1 }, Modifier.fillMaxWidth())
        if (status == KPermissionStatus.Granted) {
            Label("사진을 모두 볼 수 있어요", 15, FontWeight.SemiBold, Modifier.align(Alignment.CenterHorizontally))
            KButton(
                "처음부터 다시",
                { status = choices[picked] },
                Modifier.align(Alignment.CenterHorizontally),
                variant = KVariant.Tonal,
                size = KButtonSize.Small,
            )
        }
        KPermissionPrompt(
            status = status,
            onRequest = {
                status = when (status) {
                    KPermissionStatus.NotRequested -> KPermissionStatus.Denied
                    KPermissionStatus.Denied -> KPermissionStatus.PermanentlyDenied
                    else -> KPermissionStatus.Granted
                }
            },
            modifier = Modifier.align(Alignment.CenterHorizontally),
            title = photoTitle(status),
            message = photoMessage(status),
            alternativeLabel = "사진 하나만 고르기",
            onAlternative = { status = KPermissionStatus.Partial },
            compact = compact,
        )
    }
}

private fun photoTitle(status: KPermissionStatus): String = when (status) {
    KPermissionStatus.PermanentlyDenied -> "설정에서 사진 접근을 켜 주세요"
    KPermissionStatus.Partial -> "고른 사진만 보여요"
    KPermissionStatus.Denied -> "사진을 보려면 접근을 허용해 주세요"
    else -> "앨범의 사진으로 바로 꾸며 보세요"
}

private fun photoMessage(status: KPermissionStatus): String = when (status) {
    KPermissionStatus.PermanentlyDenied -> "앱이 더는 물어볼 수 없어요. 설정의 권한에서 사진을 허용하면 바로 돌아와요."
    KPermissionStatus.Partial -> "다른 사진도 쓰려면 더 허용하거나 설정에서 바꿀 수 있어요."
    KPermissionStatus.Denied -> "사진은 편집할 때만 읽고 어디에도 올리지 않아요."
    else -> "편집할 사진을 고르려면 사진 접근이 필요해요."
}

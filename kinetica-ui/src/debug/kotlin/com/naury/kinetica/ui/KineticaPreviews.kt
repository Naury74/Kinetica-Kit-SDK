// 미리보기 함수는 Android Studio만 부르고, 예시 값은 화면을 채우는 숫자일 뿐이다.
@file:Suppress("MagicNumber", "UnusedPrivateMember")

package com.naury.kinetica.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

// Android Studio 미리보기에서 키트가 어떻게 보이는지 확인하는 화면. debug 소스셋이라 배포하는 release AAR에는 들어가지 않는다.

@Composable
private fun PreviewFrame(dark: Boolean = false, content: @Composable () -> Unit) {
    KineticaTheme(surface = KAdaptiveSurfaces.Liquid, darkTheme = dark) {
        KineticaScaffold(
            background = {
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF5B8CFF), Color(0xFFFF7AB6)))))
            },
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
        }
    }
}

@Preview(name = "버튼", widthDp = 360, heightDp = 260)
@Composable
private fun ButtonsPreview() = PreviewFrame {
    KButton("저장", {})
    KButton("나중에", {}, variant = KVariant.Tonal)
    KButton("삭제", {}, variant = KVariant.Outlined, tone = KTone.Destructive)
    KButton("글래스", {}, variant = KVariant.Glass)
}

@Preview(name = "카드와 목록", widthDp = 360, heightDp = 300)
@Composable
private fun CardPreview() = PreviewFrame {
    KCard(Modifier.fillMaxWidth()) {
        BasicText("글래스 카드", style = KineticaTheme.typography.title.copy(color = KineticaTheme.surface.contentColor))
        BasicText("미리보기에서는 블러 대신 반투명 색으로 칠합니다.", style = KineticaTheme.typography.supporting)
    }
    KListItem("알림", supporting = "새 메시지 3개", leading = KListLeading.Icon(KIcons.Settings))
}

@Preview(name = "슬라이더와 탭 바", widthDp = 360, heightDp = 220)
@Composable
private fun ControlsPreview() = PreviewFrame {
    KSlider(0.4f, {})
    KTabBar(listOf(KTab("홈", KIcons.Home), KTab("검색", KIcons.Search), KTab("설정", KIcons.Settings)), 0, {})
}

@Preview(name = "차트", widthDp = 360, heightDp = 240)
@Composable
private fun ChartPreview() = PreviewFrame {
    KBarChart(listOf(3f, 5f, 2f, 6f, 4f), Modifier.fillMaxWidth().height(160.dp), labels = listOf("월", "화", "수", "목", "금"))
}

@Preview(name = "어두운 단색 표면", widthDp = 360, heightDp = 200)
@Composable
private fun DarkSolidPreview() = KineticaTheme(surface = KAdaptiveSurfaces.Clean, darkTheme = true) {
    KineticaScaffold {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KButton("확인", {})
            KSwitchRowPreview()
        }
    }
}

@Composable
private fun KSwitchRowPreview() {
    KListItem("와이파이", trailing = KListTrailing.Switch(checked = true, onCheckedChange = {}))
}

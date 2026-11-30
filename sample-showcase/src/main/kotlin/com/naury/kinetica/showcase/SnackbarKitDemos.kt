// 화면 모양 값(간격·크기·색)은 그 자리에서 읽는 편이 낫다.
@file:Suppress("MagicNumber")

package com.naury.kinetica.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.naury.kinetica.ui.KMaterialSnackbarHost
import com.naury.kinetica.ui.KSnackbarHost
import com.naury.kinetica.ui.KSnackbarResult
import com.naury.kinetica.ui.KToolItem
import com.naury.kinetica.ui.KToolStrip
import com.naury.kinetica.ui.KToolStripLayout
import com.naury.kinetica.ui.KVariant
import com.naury.kinetica.ui.LocalKineticaContentColor
import com.naury.kinetica.ui.rememberKSnackbarState
import kotlinx.coroutines.launch

private const val DEMO_SOURCE = "SnackbarKitDemos.kt"

/** 영역 안 스낵바와 Material 스낵바 연결. 피드백 탭의 스낵바 데모 뒤에 놓는다. */
internal fun LazyListScope.snackbarKitDemos() {
    item { InlineSnackbarCard() }
    item { MaterialSnackbarCard() }
}

@Composable
private fun InlineSnackbarCard() {
    val snackbar = rememberKSnackbarState()
    val scope = rememberCoroutineScope()
    var layers by rememberSaveable { mutableIntStateOf(3) }
    var result by rememberSaveable { mutableStateOf<String?>(null) }
    val tools = listOf(
        KToolItem("delete", "지우기", KIcons.Trash, enabled = layers > 0),
        KToolItem("copy", "복제", KIcons.Copy, enabled = layers in 1 until MAX_LAYERS),
        KToolItem("crop", "자르기", KIcons.Crop),
        KToolItem("rotate", "회전", KIcons.Rotate),
    )
    DemoCard(
        DEMO_SOURCE,
        "영역 안 스낵바",
        "inline을 켜면 스낵바가 화면 맨 아래가 아니라 감싼 영역의 아래쪽에 뜹니다. 편집기라면 캔버스 아래, 도구 패널 바로 위입니다. " +
            "솟아오르는 동안에도 영역 밖으로 그리지 않아 패널을 덮지 않습니다. 여기서는 fillWidth로 영역 폭을 채우고 actionColor로 되돌리기 버튼에 색을 줬습니다.",
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(innerShape)
                .background(Brush.linearGradient(listOf(Color(0xFF355C7D), Color(0xFF6C5B7B), Color(0xFFC06C84)))),
        ) {
            Label(
                if (layers == 0) "레이어가 없어요" else "레이어 ${layers}개",
                16,
                FontWeight.SemiBold,
                Modifier.align(Alignment.Center),
                color = Color.White,
            )
            val host = Modifier.matchParentSize()
            KSnackbarHost(snackbar, host, bottomOffset = 12.dp, inline = true, fillWidth = true, actionColor = Color(0xFFFFD36E))
        }
        KToolStrip(
            tools,
            onItemClick = { tool ->
                when (tool.key) {
                    "delete" -> {
                        layers--
                        scope.launch {
                            val picked = snackbar.show("레이어를 지웠어요", "되돌리기")
                            if (picked == KSnackbarResult.Action) layers++
                            result = if (picked == KSnackbarResult.Action) "되돌렸어요" else "그대로 두었어요"
                        }
                    }

                    "copy" -> {
                        layers++
                        scope.launch { snackbar.show("레이어를 복제했어요") }
                    }

                    else -> scope.launch { snackbar.show("${tool.label} 도구는 이 예에서 쓰지 않아요") }
                }
            },
            layout = KToolStripLayout.Scroll,
        )
        result?.let { Label("마지막 지우기: $it", 13, color = LocalKineticaContentColor.current.copy(alpha = 0.7f)) }
    }
}

@Composable
private fun MaterialSnackbarCard() {
    val hostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var result by rememberSaveable { mutableStateOf<String?>(null) }
    DemoCard(
        DEMO_SOURCE,
        "Material 스낵바 연결",
        "Material 3 SnackbarHostState를 그대로 쓰는 앱은 SnackbarHost 자리에 KMaterialSnackbarHost를 둡니다. " +
            "showSnackbar가 돌려주는 SnackbarResult도 그대로 받습니다.",
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(innerShape)
                .background(LocalKineticaContentColor.current.copy(alpha = 0.06f)),
        ) {
            Label(
                "Scaffold 본문 자리",
                14,
                modifier = Modifier.align(Alignment.Center),
                color = LocalKineticaContentColor.current.copy(alpha = 0.6f),
            )
            KMaterialSnackbarHost(hostState, Modifier.matchParentSize(), bottomOffset = 12.dp, inline = true)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KButton("보관하기", {
                scope.launch {
                    val picked = hostState.showSnackbar("메일을 보관했어요", actionLabel = "되돌리기", duration = SnackbarDuration.Short)
                    result = describe(picked)
                }
            }, variant = KVariant.Tonal, size = KButtonSize.Small)
            KButton("닫을 때까지 보이기", {
                scope.launch {
                    val picked = hostState.showSnackbar("연결이 끊겼어요", actionLabel = "다시 연결", duration = SnackbarDuration.Indefinite)
                    result = describe(picked)
                }
            }, variant = KVariant.Tonal, size = KButtonSize.Small)
            KButton("앱에서 닫기", { hostState.currentSnackbarData?.dismiss() }, variant = KVariant.Text, size = KButtonSize.Small)
        }
        Label(result ?: "아직 받은 결과가 없어요", 13, color = LocalKineticaContentColor.current.copy(alpha = 0.7f))
    }
}

private fun describe(result: SnackbarResult): String = when (result) {
    SnackbarResult.ActionPerformed -> "ActionPerformed: 동작 버튼을 눌렀어요"
    SnackbarResult.Dismissed -> "Dismissed: 시간이 지나거나 닫았어요"
}

private const val MAX_LAYERS = 9

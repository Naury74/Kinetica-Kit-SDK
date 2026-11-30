package com.naury.kinetica.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 편집 SDK 스캐너와 편집기 화면 요청: 영역 안 스낵바와 Material 연결, 라벨 없는 입력란, 글자만 있는 켜고 끄기 칩. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class ScannerRequestsTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var scope: CoroutineScope

    /** 스낵바가 닫힌 뒤 Material 쪽 코루틴이 이어서 돌 때까지 시계를 조금씩 흘린다. */
    private fun settle() {
        repeat(4) {
            compose.mainClock.advanceTimeBy(250)
            compose.waitForIdle()
        }
    }

    @Test
    fun `inline 스낵바는 스캐폴드 안에서도 호출한 영역 아래에 그리고 TalkBack 알림을 유지한다`() {
        val state = KSnackbarState()
        compose.setContent {
            scope = rememberCoroutineScope()
            KineticaScaffold(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.size(360.dp, 300.dp).testTag("region")) {
                        KSnackbarHost(state, Modifier.fillMaxSize(), inline = true)
                    }
                    Box(Modifier.size(360.dp, 120.dp)) { BasicText("도구 패널") }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        scope.launch { state.show("레이어를 지웠습니다", actionLabel = "되돌리기", durationMs = 60_000) }
        compose.mainClock.advanceTimeBy(1_000)

        val region = compose.onNodeWithTag("region").getBoundsInRoot()
        val pill = compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        pill.assertExists()
        val bounds = pill.getBoundsInRoot()
        assertThat(bounds.bottom).isAtMost(region.bottom)
        assertThat(bounds.top).isAtLeast(region.top)
        // 영역 아래 가장자리에 붙는다. 스낵바 바깥 여백은 16dp다.
        assertThat(region.bottom - bounds.bottom).isAtMost(17.dp)
        compose.onNodeWithText("레이어를 지웠습니다", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `inline 스낵바도 동작 버튼과 닫기 링으로 결과를 돌려준다`() {
        val state = KSnackbarState()
        val results = mutableListOf<KSnackbarResult>()
        compose.setContent {
            scope = rememberCoroutineScope()
            Box(Modifier.size(360.dp, 300.dp)) { KSnackbarHost(state, Modifier.fillMaxSize(), inline = true) }
        }
        compose.mainClock.autoAdvance = false
        scope.launch { results += state.show("저장함", actionLabel = "열기", durationMs = 60_000) }
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("열기").performClick()
        compose.mainClock.advanceTimeBy(500)
        scope.launch { results += state.show("다시 저장함", durationMs = 60_000) }
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithContentDescription("Dismiss").performClick()
        compose.mainClock.advanceTimeBy(500)
        assertThat(results).containsExactly(KSnackbarResult.Action, KSnackbarResult.Dismissed).inOrder()
    }

    @Test
    fun `Material SnackbarHostState로 띄운 스낵바가 SnackbarResult를 돌려준다`() {
        val host = SnackbarHostState()
        val results = mutableListOf<SnackbarResult>()
        compose.setContent {
            scope = rememberCoroutineScope()
            Box(Modifier.fillMaxSize()) { KMaterialSnackbarHost(host) }
        }
        compose.mainClock.autoAdvance = false
        scope.launch { results += host.showSnackbar("사진을 지웠습니다", actionLabel = "되돌리기") }
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("사진을 지웠습니다", useUnmergedTree = true).assertExists()
        // 스캐폴드 밖 스낵바는 팝업 창에 뜨므로 터치 대신 접근성 동작으로 누른다.
        compose.onNodeWithText("되돌리기").performSemanticsAction(SemanticsActions.OnClick)
        settle()
        assertThat(results).containsExactly(SnackbarResult.ActionPerformed)

        scope.launch { results += host.showSnackbar("두 번째") }
        settle()
        compose.onNodeWithContentDescription("Dismiss").performSemanticsAction(SemanticsActions.OnClick)
        settle()
        assertThat(results).containsExactly(SnackbarResult.ActionPerformed, SnackbarResult.Dismissed).inOrder()
    }

    @Test
    fun `Material 쪽에서 먼저 닫으면 Kinetica 스낵바도 닫힌다`() {
        val host = SnackbarHostState()
        var result: SnackbarResult? = null
        compose.setContent {
            scope = rememberCoroutineScope()
            Box(Modifier.fillMaxSize()) { KMaterialSnackbarHost(host, inline = true) }
        }
        compose.mainClock.autoAdvance = false
        scope.launch { result = host.showSnackbar("업로드 중") }
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("업로드 중", useUnmergedTree = true).assertExists()
        host.currentSnackbarData?.dismiss()
        compose.mainClock.advanceTimeBy(1_000)
        assertThat(result).isEqualTo(SnackbarResult.Dismissed)
        compose.onNodeWithText("업로드 중", useUnmergedTree = true).assertDoesNotExist()
        assertThat(KSnackbarResult.Action.toSnackbarResult()).isEqualTo(SnackbarResult.ActionPerformed)
    }

    @Test
    fun `isError만 켜면 아래 문구 없이 TalkBack이 일반 오류 문구를 읽는다`() {
        var invalid by mutableStateOf(false)
        compose.setContent { KTextField("abc", {}, placeholder = "Layer name", isError = invalid) }
        compose.onNode(hasSetTextAction()).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
        invalid = true
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Invalid input"))
        compose.onNodeWithText("Invalid input", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `오류 문구가 있으면 isError와 상관없이 그 문구를 읽는다`() {
        compose.setContent {
            KTextField("abc", {}, label = "Name", error = "Too short", isError = true, variant = KTextFieldVariant.Outlined)
        }
        compose.onNode(hasSetTextAction()).assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Too short"))
        compose.onNodeWithText("Too short", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `label과 placeholder가 모두 없으면 예외를 던진다`() {
        val failure = runCatching { compose.setContent { KTextField("", {}) } }.exceptionOrNull()
        assertThat(failure).isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `글자 칩은 스위치로 켜고 끄며 48dp 영역을 차지하고 폭이 그대로다`() {
        var torch by mutableStateOf(false)
        compose.setContent {
            KineticaTheme(surface = SurfaceStyles.CleanLight) {
                // 칩 노드의 semantics 영역은 그려진 칩 크기이므로, 차지하는 영역은 감싼 상자로 잰다.
                Box(Modifier.testTag("chip")) { KToggleChip("손전등", torch, { torch = it }) }
            }
        }
        val chip = compose.onNodeWithText("손전등")
        chip.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
        chip.assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
        compose.onNodeWithTag("chip").assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        val before = chip.getBoundsInRoot()

        chip.performClick()
        compose.waitForIdle()
        assertThat(torch).isTrue()
        chip.assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
        val after = chip.getBoundsInRoot()
        assertThat(after.right - after.left).isEqualTo(before.right - before.left)
    }

    @Test
    fun `짧은 글자 칩도 가로 48dp 영역을 차지한다`() {
        compose.setContent { Box(Modifier.testTag("chip")) { KToggleChip("AF", true, {}, enabled = false) } }
        compose.onNodeWithTag("chip").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText("AF").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled))
    }
}

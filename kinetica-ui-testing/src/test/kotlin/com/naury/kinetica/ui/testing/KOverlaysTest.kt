package com.naury.kinetica.ui.testing

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.google.common.truth.Truth.assertThat
import com.naury.kinetica.ui.KAlertDialog
import com.naury.kinetica.ui.KButton
import com.naury.kinetica.ui.KDetentSheet
import com.naury.kinetica.ui.KDialog
import com.naury.kinetica.ui.KDialogAction
import com.naury.kinetica.ui.KIslandContent
import com.naury.kinetica.ui.KIslandHost
import com.naury.kinetica.ui.KListItem
import com.naury.kinetica.ui.KSheet
import com.naury.kinetica.ui.KSnackbarHost
import com.naury.kinetica.ui.KToastHost
import com.naury.kinetica.ui.KToastState
import com.naury.kinetica.ui.KToaster
import com.naury.kinetica.ui.KineticaScaffold
import com.naury.kinetica.ui.rememberKDetentSheetState
import com.naury.kinetica.ui.rememberKIslandState
import com.naury.kinetica.ui.rememberKSnackbarState
import com.naury.kinetica.ui.rememberKToasterState
import kotlinx.coroutines.launch
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ko")
class KOverlaysTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `스캐폴드 안 시트를 찾고 닫기 동작으로 닫는다`() {
        var open by mutableStateOf(false)
        var dismissed = 0
        compose.setKContent {
            KineticaScaffold {
                KButton("공유", onClick = { open = true })
                KSheet(open, onDismissRequest = {
                    dismissed++
                    open = false
                }, title = "공유하기") {
                    KListItem("링크 복사")
                }
            }
        }
        compose.assertNoKSheet()
        compose.onNodeWithText("공유").performClick()
        compose.assertKSheetShown("공유하기")
        compose.onKSheet().assertExistsWithText("링크 복사")
        compose.dismissKSheet("공유하기")
        assertThat(dismissed).isEqualTo(1)
        compose.assertNoKSheet()
    }

    @Test
    fun `스캐폴드 밖에서 대화 상자 창으로 뜬 다이얼로그도 찾는다`() {
        var open by mutableStateOf(true)
        compose.setKContent {
            Box(Modifier.fillMaxSize()) {
                KDialog(open, onDismissRequest = { open = false }, title = "확인") { KListItem("안쪽 내용") }
            }
        }
        compose.assertKDialogShown("확인")
        compose.assertNoKSheet()
        compose.dismissKDialog()
        compose.assertNoKDialog()
    }

    @Test
    fun `알림 다이얼로그는 다이얼로그로 찾는다`() {
        compose.setKContent {
            KineticaScaffold {
                KAlertDialog(true, onDismissRequest = {}, title = "삭제할까요?", actions = listOf(KDialogAction("삭제")), message = "되돌릴 수 없습니다.")
            }
        }
        compose.onKDialog().assertExistsWithText("되돌릴 수 없습니다.")
    }

    @Test
    fun `토스트를 글자로 찾고 닫는다`() {
        compose.setKContent {
            val toaster = rememberKToasterState()
            LaunchedEffect(Unit) {
                toaster.show("저장했습니다", durationMs = 60_000)
                toaster.show("보냈습니다", durationMs = 60_000)
            }
            KToaster(toaster)
        }
        compose.assertKToastShown("저장했습니다")
        compose.assertKToastShown("보냈습니다")
        compose.onKToast("저장했습니다").performKDismiss()
        compose.waitForIdle()
        compose.assertKToastShown("보냈습니다")
        compose.onAllNodes(isKToast() and hasKText("저장했습니다")).assertCountEqualsZero()
    }

    @Test
    fun `KToastHost 토스트도 스캐폴드 안과 밖(팝업 창)에서 찾는다`() = compose.withKPausedClock {
        var inScaffold by mutableStateOf(true)
        val state = KToastState()
        compose.setKContent {
            LaunchedEffect(inScaffold) { state.show(if (inScaffold) "안에서 저장" else "밖에서 저장", durationMs = 2_000) }
            if (inScaffold) KineticaScaffold { KToastHost(state) } else Box(Modifier.fillMaxSize()) { KToastHost(state) }
        }
        compose.advanceKTime(500)
        compose.assertKToastShown("안에서 저장")
        compose.advanceKTime(3_000)
        compose.assertNoKToast()
        inScaffold = false
        compose.advanceKTime(500)
        compose.assertKToastShown("밖에서 저장")
        Unit
    }

    @Test
    fun `스낵바와 아일랜드를 찾는다`() = compose.withKPausedClock {
        compose.setKContent {
            val snackbar = rememberKSnackbarState()
            val island = rememberKIslandState()
            val scope = rememberCoroutineScope()
            LaunchedEffect(Unit) {
                scope.launch { snackbar.show("보관함으로 옮김", actionLabel = "되돌리기") }
                scope.launch { island.show(KIslandContent("타이머", subtitle = "3분 남음")) }
            }
            Box(Modifier.fillMaxSize()) {
                KSnackbarHost(snackbar)
                KIslandHost(island)
            }
        }
        compose.advanceKTime(500)
        compose.assertKSnackbarShown("보관함으로 옮김")
        compose.assertKIslandShown("타이머")
        compose.onKSnackbar().performKDismiss()
        compose.advanceKTime(1_000)
        compose.assertNoKSnackbar()
        compose.onKIsland().performKDismiss()
        compose.advanceKTime(1_000)
        compose.assertNoKIsland()
    }

    /** 자동으로 흐르는 시계에서는 기다리는 동안 가상 시간이 시간 제한 끝까지 흘러, 확인하기도 전에 스낵바가 닫힌다. */
    @Test
    fun `자동 시계에서는 시간 제한 스낵바가 기다리는 사이 닫힌다`() {
        compose.setKContent {
            val snackbar = rememberKSnackbarState()
            LaunchedEffect(Unit) { snackbar.show("곧 닫힘", durationMs = 60_000) }
            KSnackbarHost(snackbar)
        }
        compose.assertNoKSnackbar()
    }

    @Test
    fun `닫힌 시트를 찾으면 실패한다`() {
        compose.setKContent { KSheet(false, onDismissRequest = {}) { KListItem("없음") } }
        val error = runCatching { compose.assertKSheetShown() }.exceptionOrNull()
        assertThat(error).isInstanceOf(AssertionError::class.java)
    }

    @Test
    fun `호스트가 시트에 붙인 testTag와 함께 쓸 수 있다`() {
        var open by mutableStateOf(true)
        compose.setKContent {
            KineticaScaffold {
                KSheet(open, onDismissRequest = { open = false }, modifier = Modifier.testTag("hostSheet")) {
                    KListItem("내용")
                }
            }
        }
        compose.onNode(isKSheet() and hasTestTag("hostSheet")).assertExists()
    }

    @Test
    fun `늘 붙은 높이 단계 시트는 모달 시트로 세지 않는다`() {
        var open by mutableStateOf(false)
        compose.setKContent {
            KineticaScaffold {
                Box(Modifier.fillMaxSize()) {
                    KDetentSheet(rememberKDetentSheetState(), title = "주변 장소") { KListItem("카페") }
                }
                KSheet(open, onDismissRequest = { open = false }, title = "공유하기") { KListItem("링크 복사") }
            }
        }
        compose.assertNoKSheet()
        compose.onKDetentSheet("주변 장소").assertExists()
        compose.onAllNodes(isKDetentSheet()).assertCountEquals(1)

        open = true
        compose.waitForIdle()
        compose.onKSheet().assertExistsWithText("링크 복사")
        compose.assertKSheetShown("공유하기")
        compose.dismissKSheet()
        compose.waitForIdle()
        compose.assertNoKSheet()
        compose.onKDetentSheet().assertExists()
    }
}

private fun SemanticsNodeInteraction.assertExistsWithText(text: String) = assert(hasKText(text))

private fun SemanticsNodeInteractionCollection.assertCountEqualsZero() =
    fetchSemanticsNodes(atLeastOneRootRequired = false).let { assertThat(it).isEmpty() }

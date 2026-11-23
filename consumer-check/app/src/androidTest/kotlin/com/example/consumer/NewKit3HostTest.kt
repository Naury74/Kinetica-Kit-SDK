package com.example.consumer

import android.content.Intent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.consumer.recent.NewKit3ChatActivity
import com.example.consumer.recent.NewKit3FormActivity
import com.example.consumer.recent.NewKit3MediaActivity
import com.naury.kinetica.ui.testing.assertKDialogShown
import com.naury.kinetica.ui.testing.assertNoKDialog
import com.naury.kinetica.ui.testing.assertNoKSheet
import com.naury.kinetica.ui.testing.dismissKDialog
import com.naury.kinetica.ui.testing.kSpokenText
import com.naury.kinetica.ui.testing.kTalkBackStops
import com.naury.kinetica.ui.testing.onKDetentSheet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 시나리오 (마): Material 3 가입 화면의 폼 검증, 전화번호, 목록 끝 불러오기 */
@RunWith(AndroidJUnit4::class)
class NewKit3FormTest {
    @get:Rule
    val rule = createAndroidComposeRule<NewKit3FormActivity>()

    @Test
    fun failedSubmitFocusesFirstErrorField() {
        rule.onNodeWithTag("submit").performClick()
        rule.waitForIdle()
        assertNull(rule.activity.submitted)
        // 등록 순서로 첫 오류 칸(이름)에 포커스가 간다.
        rule.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("name"))).assertIsFocused()
    }

    @Test
    fun validValuesSubmit() {
        rule.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("name"))).performTextInput("민지")
        rule.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("email"))).performTextInput("minji@example.com")
        // 붙여 넣은 국제 번호로 국가까지 바뀐다.
        rule.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("phone"))).performTextInput("+82 10-1234-5678")
        rule.onNodeWithTag("submit").performClick()
        rule.waitUntil(5_000) { rule.activity.submitted != null }
        assertEquals("+821012345678", rule.activity.submitted!!["phone"])
    }

    @Test
    fun loadMoreFooterLoadsNextPage() {
        rule.onNodeWithTag("list").performScrollToNode(hasTestTag("footer"))
        rule.waitUntil(5_000) { rule.activity.pagesLoaded >= 1 }
        rule.onNodeWithTag("list").performScrollToNode(hasText("행 39"))
    }
}

/** 다크 색 체계에서도 같은 화면이 뜬다(SurfaceStyles.material에 다크 색 체계). */
@RunWith(AndroidJUnit4::class)
class NewKit3DarkFormTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    @Test
    fun darkSchemeRenders() {
        val intent = Intent(ApplicationProvider.getApplicationContext(), NewKit3FormActivity::class.java)
            .putExtra(NewKit3FormActivity.EXTRA_DARK, true)
        ActivityScenario.launch<NewKit3FormActivity>(intent).use {
            rule.onNodeWithTag("submit").assertIsDisplayed()
        }
    }
}

/** 시나리오 (바): 대화 목록, 그리고 Dialog 창과 Popup 창 안의 이모지 선택판 */
@RunWith(AndroidJUnit4::class)
class NewKit3ChatTest {
    @get:Rule
    val rule = createAndroidComposeRule<NewKit3ChatActivity>()

    @Test
    fun threadReadsEachMessageOnce() {
        // 말풍선 행은 TalkBack이 한 번에 읽도록 내용을 행 이름으로 합치므로, 글자는 합치기 전 트리에서 보인다.
        rule.onNodeWithText("내일 몇 시에 볼까요?", substring = true, useUnmergedTree = true).assertIsDisplayed()
        val stops = rule.kTalkBackStops()
        assertEquals(1, stops.count { "내일 몇 시에 볼까요?" in it })
    }

    @Test
    fun emojiPickerInDialogWindowInsertsIntoDraft() {
        rule.onNodeWithText("창 이모지").performClick()
        rule.onNodeWithTag("dialogPicker").assertIsDisplayed()
        // 검색으로 고른다. 영어 이름과 한국어 이름을 모두 찾는다.
        rule.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("dialogPicker"))).performTextInput("heart")
        rule.waitForIdle()
        rule.onAllNodesWithText("❤", substring = true, useUnmergedTree = true)[0].performClick()
        rule.waitUntil(5_000) { rule.activity.picked == 1 }
    }

    @Test
    fun emojiPickerInPopupWindowOpens() {
        rule.onNodeWithText("팝업 이모지").performClick()
        rule.onNodeWithTag("popupPicker").assertIsDisplayed()
    }
}

/** 시나리오 (사): 자르기, 스캐너, 꼭짓점 편집, 탐색 막대와 ui-testing 도우미 */
@RunWith(AndroidJUnit4::class)
class NewKit3MediaTest {
    @get:Rule
    val rule = createAndroidComposeRule<NewKit3MediaActivity>()

    @Test
    fun dialogAndDetentSheetHelpers() {
        rule.onKDetentSheet("보관함").assertExists()
        // 고정 시트는 모달 시트로 세지 않는다.
        rule.assertNoKSheet()
        rule.onNodeWithText("확인").performClick()
        rule.assertKDialogShown("저장할까요?")
        rule.dismissKDialog("저장할까요?")
        rule.assertNoKDialog()
    }

    @Test
    fun seekBarSetsPositionAndSpeaksTime() {
        val seek = rule.onNodeWithTag("seek")
        val total = NewKit3MediaActivity.DURATION_MILLIS.toFloat()
        seek.performSemanticsAction(SemanticsActions.SetProgress) { it(total / 2) }
        rule.waitForIdle()
        assertTrue(rule.activity.seekMillis in 85_000L..95_000L)
        assertTrue(seek.kSpokenText().isNotBlank())
    }

    @Test
    fun cropperAndQuadEditorHaveActions() {
        // 자르기는 TalkBack 사용자 정의 동작(옮기기, 돌리기, 뒤집기, 초기화)을 내보낸다.
        rule.onAllNodes((hasTestTag("cropper") or hasAnyAncestor(hasTestTag("cropper"))) and SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions), useUnmergedTree = true)[0]
            .assertExists()
        rule.onNodeWithText("스캔").performClick()
        rule.onNodeWithTag("quad").assertIsDisplayed()
    }
}

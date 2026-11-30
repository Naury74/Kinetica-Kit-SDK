package com.naury.kinetica.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 편집 SDK 4차 요청: 토글로 알리는 아이콘 버튼, 내용 슬롯 아이콘 버튼, 구간 슬라이더 최소 간격, 사용자 정의 동작 공개, 가로 순서 바꾸기. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h800dp-mdpi")
class FrameKitRequests4Test {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun hasToggle(state: ToggleableState) = SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, state)

    private val isCheckboxRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)

    private val isButtonRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    private val hasNoToggle = SemanticsMatcher.keyNotDefined(SemanticsProperties.ToggleableState)

    @Test
    fun `checked를 준 아이콘 버튼은 켜짐 꺼짐을 알리고 누르면 onClick을 부른다`() {
        var muted by mutableStateOf(false)
        var clicks = 0
        compose.setContent {
            KineticaTheme {
                Column {
                    val toggle = {
                        clicks++
                        muted = !muted
                    }
                    KIconButton(KIcons.Close, "음소거", toggle, Modifier.testTag("vector"), checked = muted)
                    KLabeledIconButton(KIcons.Close, "흐림", { clicks++ }, Modifier.testTag("labeled"), checked = true)
                    KIconButton(KIcons.Close, "닫기", {}, Modifier.testTag("plain"))
                }
            }
        }
        compose.onNodeWithTag("vector").assert(hasToggle(ToggleableState.Off)).assert(isCheckboxRole)
        compose.onNodeWithTag("vector").performClick()
        compose.waitForIdle()
        assertThat(clicks).isEqualTo(1)
        compose.onNodeWithTag("vector").assert(hasToggle(ToggleableState.On))
        compose.onNodeWithTag("labeled").assert(hasToggle(ToggleableState.On)).assert(isCheckboxRole).performClick()
        assertThat(clicks).isEqualTo(2)
        compose.onNodeWithTag("plain").assert(hasNoToggle).assert(isButtonRole)
    }

    @Test
    fun `내용 슬롯 아이콘 버튼은 아이콘 색을 내려 주고 크기와 토글 규칙이 같다`() {
        var ink = Color.Unspecified
        var clicks = 0
        compose.setContent {
            KineticaTheme {
                Column {
                    KIconButton("재생", { clicks++ }, Modifier.testTag("slot"), contentColor = Color.Red, checked = false) {
                        ink = LocalKineticaContentColor.current
                        BasicText("▶", Modifier.size(22.dp))
                    }
                    KIconButton(KIcons.Close, "닫기", {}, Modifier.testTag("vector"))
                }
            }
        }
        assertThat(ink).isEqualTo(Color.Red)
        val slot = compose.onNodeWithTag("slot").fetchSemanticsNode().size
        val vector = compose.onNodeWithTag("vector").fetchSemanticsNode().size
        assertThat(slot).isEqualTo(vector)
        compose.onNodeWithTag("slot")
            .assert(hasToggle(ToggleableState.Off))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("재생")))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
            .performClick()
        assertThat(clicks).isEqualTo(1)
    }
}

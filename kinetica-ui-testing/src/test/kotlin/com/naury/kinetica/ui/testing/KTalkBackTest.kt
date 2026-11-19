package com.naury.kinetica.ui.testing

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import com.naury.kinetica.ui.KButton
import com.naury.kinetica.ui.KSlider
import com.naury.kinetica.ui.KSwitchRow
import com.naury.kinetica.ui.RollingText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ko")
class KTalkBackTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `멈추는 노드를 위에서 아래 순서로 읽는다`() {
        compose.setKContent {
            Column {
                Text("설정")
                KSwitchRow("와이파이", false, {})
                KButton("저장", onClick = {})
            }
        }
        val stops = compose.kTalkBackStops()
        assertThat(stops).hasSize(3)
        assertThat(stops[0]).isEqualTo("설정")
        assertThat(stops[1]).contains("와이파이")
        assertThat(stops[2]).contains("저장")
    }

    @Test
    fun `굴러가는 숫자는 한 번만 읽는다`() {
        compose.setKContent { RollingText("1:47") }
        compose.assertKReadOnce("1:47")
        assertThat(compose.onNodeWithContentDescription("1:47").kSpokenText()).isEqualTo("1:47")
    }

    @Test
    fun `이름과 묶인 글자를 함께 읽는 결함을 잡는다`() {
        compose.setKContent {
            Column(Modifier.semantics(mergeDescendants = true) { contentDescription = "통화 시간 1:47" }) {
                Text("1:47")
            }
        }
        assertThat(compose.onNodeWithContentDescription("통화 시간 1:47").kSpokenText()).isEqualTo("통화 시간 1:47, 1:47")
        val error = runCatching { compose.assertKReadOnce("1:47") }.exceptionOrNull()
        assertThat(error).isInstanceOf(AssertionError::class.java)
    }

    @Test
    fun `묶지 않은 노드에 붙인 이름은 건너뛴다`() {
        compose.setKContent {
            Column(Modifier.semantics { contentDescription = "건너뛰는 이름" }) {
                Text("안쪽 글자")
            }
        }
        assertThat(compose.kTalkBackStops()).containsExactly("안쪽 글자")
    }

    @Test
    fun `글자 없는 입력란과 슬라이더도 멈추고 키보드 포커스만 받는 노드는 건너뛴다`() {
        compose.setKContent {
            Column {
                Text("위")
                BasicTextField("", {}, Modifier.size(200.dp, 40.dp))
                KSlider(0.5f, {})
                Box(Modifier.size(40.dp).focusable())
                Text("아래")
            }
        }
        val stops = compose.kTalkBackStops()
        assertThat(stops).hasSize(4)
        assertThat(stops.first()).isEqualTo("위")
        assertThat(stops.last()).isEqualTo("아래")
    }
}

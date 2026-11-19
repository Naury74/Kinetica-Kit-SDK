package com.naury.kinetica.ui.testing

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import com.naury.kinetica.ui.KCheckboxRow
import com.naury.kinetica.ui.KCircularSlider
import com.naury.kinetica.ui.KSegmentedControl
import com.naury.kinetica.ui.KSlider
import com.naury.kinetica.ui.KSwitchRow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ko")
class KControlsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `슬라이더 값을 바꾸고 읽는다`() {
        var volume by mutableFloatStateOf(20f)
        compose.setKContent { KSlider(volume, { volume = it }, valueRange = 0f..100f, label = "음량") }
        compose.onKSlider("음량").assertKValue(20f)
        compose.onKSlider("음량").performKSetValue(65f)
        assertThat(volume).isWithin(0.001f).of(65f)
        compose.onKSlider("음량").assertKValue(65f)
    }

    @Test
    fun `단계가 있는 슬라이더는 가까운 단계로 맞춘다`() {
        var level by mutableFloatStateOf(0f)
        compose.setKContent { KSlider(level, { level = it }, valueRange = 0f..10f, steps = 9, label = "단계") }
        compose.onKSlider("단계").performKSetValue(3.4f)
        compose.onKSlider("단계").assertKValue(3f)
    }

    @Test
    fun `원형 슬라이더 값을 바꾼다`() {
        var temperature by mutableFloatStateOf(20f)
        compose.setKContent { KCircularSlider(temperature, { temperature = it }, label = "온도", valueRange = 10f..30f) }
        compose.onKSlider("온도").performKSetValue(24f)
        assertThat(temperature).isWithin(0.01f).of(24f)
    }

    @Test
    fun `비활성 슬라이더의 값 설정은 실패하고 값이 바뀌지 않는다`() {
        var volume by mutableFloatStateOf(20f)
        compose.setKContent { KSlider(volume, { volume = it }, valueRange = 0f..100f, enabled = false, label = "음량") }
        val error = runCatching { compose.onKSlider("음량").performKSetValue(65f) }.exceptionOrNull()
        assertThat(error).isInstanceOf(AssertionError::class.java)
        assertThat(volume).isEqualTo(20f)
    }

    @Test
    fun `값 설정 동작이 값을 받아들이지 않으면 실패한다`() {
        compose.setKContent {
            Box(
                Modifier.size(100.dp).semantics {
                    contentDescription = "고정"
                    progressBarRangeInfo = ProgressBarRangeInfo(0.5f, 0f..1f)
                    setProgress { false }
                },
            )
        }
        val error = runCatching { compose.onKSlider("고정").performKSetValue(0.8f) }.exceptionOrNull()
        assertThat(error).isInstanceOf(AssertionError::class.java)
    }

    @Test
    fun `값이 다르면 실패한다`() {
        compose.setKContent { KSlider(0.5f, {}, label = "밝기") }
        val error = runCatching { compose.onKSlider("밝기").assertKValue(0.9f) }.exceptionOrNull()
        assertThat(error).isInstanceOf(AssertionError::class.java)
    }

    @Test
    fun `스위치 행과 체크박스 행을 이름으로 켜고 끈다`() {
        var wifi by mutableStateOf(false)
        var agree by mutableStateOf(true)
        compose.setKContent {
            Column {
                KSwitchRow("와이파이", wifi, { wifi = it })
                KCheckboxRow("약관 동의", agree, { agree = it })
            }
        }
        compose.onKToggle("와이파이").assertIsOff()
        compose.toggleK("와이파이")
        compose.onKToggle("와이파이").assertIsOn()
        compose.toggleK("약관 동의")
        assertThat(agree).isFalse()
    }

    @Test
    fun `세그먼트 칸을 이름으로 고른다`() {
        var selected by mutableIntStateOf(0)
        compose.setKContent { KSegmentedControl(listOf("일", "주", "월"), selected, { selected = it }) }
        compose.onKOption("일").assertIsSelected()
        compose.selectK("월")
        assertThat(selected).isEqualTo(2)
        compose.onKOption("월").assertIsSelected()
        compose.onKOption("일").assertIsNotSelected()
    }
}

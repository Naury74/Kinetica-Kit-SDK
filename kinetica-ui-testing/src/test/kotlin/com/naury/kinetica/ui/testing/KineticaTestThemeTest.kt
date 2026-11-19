package com.naury.kinetica.ui.testing

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.google.common.truth.Truth.assertThat
import com.naury.kinetica.ui.KLoadingIndicator
import com.naury.kinetica.ui.KSheet
import com.naury.kinetica.ui.KThinkingIndicator
import com.naury.kinetica.ui.KineticaScaffold
import com.naury.kinetica.ui.KineticaTheme
import com.naury.kinetica.ui.SurfaceStyles
import com.naury.kinetica.ui.isReducedMotion
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ko")
class KineticaTestThemeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `테스트 테마는 단색 표면과 애니메이션 줄이기를 준다`() {
        var reduced: Boolean? = null
        var surface: Any? = null
        compose.setKContent {
            reduced = isReducedMotion()
            surface = KineticaTheme.surface
        }
        assertThat(reduced).isTrue()
        assertThat(surface).isEqualTo(SurfaceStyles.CleanLight)
    }

    @Test
    fun `애니메이션을 켜 두고 그릴 수도 있다`() {
        var reduced: Boolean? = null
        compose.setContent { KineticaTestTheme(darkTheme = true, reducedMotion = false) { reduced = isReducedMotion() } }
        assertThat(reduced).isFalse()
    }

    @Test
    fun `애니메이션 줄이기면 시트가 첫 프레임에 다 열린다`() {
        var open by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setKContent { KineticaScaffold { KSheet(open, onDismissRequest = { open = false }) { Text("내용") } } }
        open = true
        compose.advanceKTime(32)
        compose.assertKSheetShown()
        compose.onNodeWithText("내용").assertExistsCompat()
    }

    @Test
    fun `멈춘 시계에서 반복 애니메이션이 있는 화면을 넘긴다`() {
        compose.withKPausedClock {
            compose.setContent {
                KineticaTestTheme(reducedMotion = false) {
                    Column {
                        KLoadingIndicator()
                        KThinkingIndicator(thinking = true)
                        Text("준비")
                    }
                }
            }
            compose.advanceKTime(5_000)
            compose.onNodeWithText("준비").assertExistsCompat()
        }
        assertThat(compose.mainClock.autoAdvance).isTrue()
    }

    @Test
    fun `프레임보다 짧게 남은 시간은 올려 잡지 않고 정확히 넘긴다`() {
        compose.withKPausedClock {
            compose.setKContent { Text("준비") }
            val start = compose.mainClock.currentTime
            compose.advanceKTime(10)
            assertThat(compose.mainClock.currentTime - start).isEqualTo(10)
            compose.advanceKTime(40)
            assertThat(compose.mainClock.currentTime - start).isEqualTo(50)
        }
    }

    @Test
    fun `단계 크기를 키워 긴 시간을 넘기고 잘못된 단계는 거부한다`() {
        compose.withKPausedClock {
            compose.setKContent { Text("준비") }
            val start = compose.mainClock.currentTime
            compose.advanceKTime(60_000, stepMillis = 1_000)
            assertThat(compose.mainClock.currentTime - start).isEqualTo(60_000)
            compose.advanceKTime(1_010, stepMillis = 250)
            assertThat(compose.mainClock.currentTime - start).isEqualTo(61_010)
        }
        val error = runCatching { compose.advanceKTime(100, stepMillis = 0) }.exceptionOrNull()
        assertThat(error).isInstanceOf(IllegalArgumentException::class.java)
    }
}

private fun androidx.compose.ui.test.SemanticsNodeInteraction.assertExistsCompat() = assertExists()

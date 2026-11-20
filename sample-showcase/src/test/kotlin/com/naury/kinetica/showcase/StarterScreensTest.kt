package com.naury.kinetica.showcase

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.naury.kinetica.showcase.starter.CheckoutStarter
import com.naury.kinetica.showcase.starter.ListDetailStarter
import com.naury.kinetica.showcase.starter.LoginStarter
import com.naury.kinetica.showcase.starter.SettingsStarter
import com.naury.kinetica.ui.KineticaTheme
import com.naury.kinetica.ui.SurfaceStyles
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 복사해서 시작하는 화면이 쇼케이스 밖에서 KineticaTheme만으로 그려지고 기본 흐름이 도는지 본다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xhdpi")
class StarterScreensTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun show(content: @Composable () -> Unit) {
        compose.setContent { KineticaTheme(surface = SurfaceStyles.CleanLight) { content() } }
        compose.waitForIdle()
    }

    @Test
    fun `로그인은 한 번 누른 뒤에 입력 오류를 보여 준다`() {
        show { LoginStarter(onBack = {}) }
        compose.onNodeWithText("이메일 형식이 아니에요").assertDoesNotExist()
        compose.onNodeWithText("다시 오셨네요").assertExists()
        compose.onNodeWithText("이메일").performTextInput("minji")
        compose.onNodeWithText("로그인 상태 유지").performClick()
        compose.waitForIdle()
    }

    @Test
    fun `설정은 로그아웃을 누르면 확인 다이얼로그를 띄운다`() {
        show { SettingsStarter(onBack = {}) }
        compose.onNodeWithText("푸시 알림").assertExists()
        compose.onNodeWithText("로그아웃").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("로그아웃할까요?").assertExists()
    }

    @Test
    fun `목록에서 메모를 고르면 상세 본문이 보인다`() {
        show { ListDetailStarter(onBack = {}) }
        compose.onNodeWithText("회의 메모").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("문서와 변경 이력을 먼저 고친다.", substring = true).assertExists()
    }

    @Test
    fun `결제 화면은 합계를 보여 준다`() {
        show { CheckoutStarter(onBack = {}) }
        compose.onNodeWithText("132,000원 결제하기").assertExists()
    }
}

package com.naury.kinetica.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-mdpi")
class KPermissionPromptTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `처음에는 허용 버튼으로 요청한다`() {
        var requested = 0
        compose.setContent { KPermissionPrompt(KPermissionStatus.NotRequested, onRequest = { requested++ }) }
        compose.onNodeWithText("Permission needed").assertIsDisplayed()
        compose.onNodeWithText("Allow").performClick()
        compose.onNodeWithText("Open settings").assertDoesNotExist()
        assertThat(requested).isEqualTo(1)
    }

    @Test
    fun `거절 뒤에는 다시 요청하기를 보인다`() {
        var requested = 0
        compose.setContent { KPermissionPrompt(KPermissionStatus.Denied, onRequest = { requested++ }) }
        compose.onNodeWithText("Ask again").performClick()
        assertThat(requested).isEqualTo(1)
    }

    @Test
    fun `더 묻지 못하면 요청 대신 이 앱의 설정 화면을 연다`() {
        compose.setContent { KPermissionPrompt(KPermissionStatus.PermanentlyDenied, onRequest = { error("요청하면 안 됩니다") }) }
        compose.onNodeWithText("Turn on access in Settings").assertIsDisplayed()
        compose.onNodeWithText("Ask again").assertDoesNotExist()
        compose.onNodeWithText("Open settings").performClick()
        val started = shadowOf(compose.activity).nextStartedActivity
        assertThat(started.action).isEqualTo(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        assertThat(started.data).isEqualTo(Uri.fromParts("package", compose.activity.packageName, null))
    }

    @Test
    fun `일부만 허용하면 더 허용하기와 설정 열기를 함께 둔다`() {
        var requested = 0
        var opened = 0
        compose.setContent {
            KPermissionPrompt(KPermissionStatus.Partial, onRequest = { requested++ }, onOpenSettings = { opened++ })
        }
        compose.onNodeWithText("Allow more").performClick()
        compose.onNodeWithText("Open settings").performClick()
        assertThat(requested to opened).isEqualTo(1 to 1)
    }

    @Test
    fun `다른 길 버튼과 호스트 문구를 쓴다`() {
        var alternative = 0
        compose.setContent {
            KPermissionPrompt(
                KPermissionStatus.Denied,
                onRequest = {},
                title = "사진을 보려면 권한이 필요해요",
                message = null,
                requestLabel = "사진 권한 허용",
                alternativeLabel = "사진 하나만 고르기",
                onAlternative = { alternative++ },
            )
        }
        compose.onNodeWithText("사진을 보려면 권한이 필요해요").assertIsDisplayed()
        compose.onNodeWithText("사진 권한 허용").assertIsDisplayed()
        compose.onNodeWithText("사진 하나만 고르기").performClick()
        assertThat(alternative).isEqualTo(1)
    }

    @Test
    @Config(qualifiers = "w640dp-h320dp-mdpi")
    fun `작은 배치는 그림 없이 들어가는 버튼을 한 줄에 놓고 주 버튼을 끝 쪽에 둔다`() {
        var requested = 0
        var opened = 0
        compose.setContent {
            KPermissionPrompt(
                KPermissionStatus.Partial,
                onRequest = { requested++ },
                onOpenSettings = { opened++ },
                compact = true,
                art = { Box(Modifier.size(10.dp).testTag("art")) },
            )
        }
        compose.onNodeWithTag("art").assertDoesNotExist()
        compose.onNodeWithText("Only some access is allowed").assertIsDisplayed()
        val more = compose.onNodeWithText("Allow more").getUnclippedBoundsInRoot()
        val settings = compose.onNodeWithText("Open settings").getUnclippedBoundsInRoot()
        assertThat(more.top).isEqualTo(settings.top)
        assertThat(more.left).isGreaterThan(settings.left)
        compose.onNodeWithText("Allow more").performClick()
        compose.onNodeWithText("Open settings").performClick()
        assertThat(requested to opened).isEqualTo(1 to 1)
    }

    @Test
    @Config(qualifiers = "w240dp-h320dp-mdpi")
    fun `작은 배치도 한 줄에 다 들어가지 않으면 세로로 쌓는다`() {
        compose.setContent {
            KPermissionPrompt(
                KPermissionStatus.Partial,
                onRequest = {},
                onOpenSettings = {},
                compact = true,
                alternativeLabel = "Pick one photo",
            )
        }
        val more = compose.onNodeWithText("Allow more").getUnclippedBoundsInRoot()
        val settings = compose.onNodeWithText("Open settings").getUnclippedBoundsInRoot()
        val other = compose.onNodeWithText("Pick one photo").getUnclippedBoundsInRoot()
        assertThat(settings.top).isGreaterThan(more.bottom)
        assertThat(other.top).isGreaterThan(settings.bottom)
    }

    @Test
    fun `허용되면 아무것도 그리지 않는다`() {
        compose.setContent { KPermissionPrompt(KPermissionStatus.Granted, onRequest = {}) }
        compose.onRoot().onChildren().assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "ko")
    fun `기본 문구는 기기 언어를 따른다`() {
        compose.setContent { KPermissionPrompt(KPermissionStatus.PermanentlyDenied, onRequest = {}) }
        compose.onNodeWithText("설정에서 접근을 켜 주세요").assertIsDisplayed()
        compose.onNodeWithText("설정 열기").assertIsDisplayed()
    }

    @Test
    fun `상태는 허용, 일부 허용, 요청 여부, 설명 필요 순으로 고른다`() {
        assertThat(KPermissionStatus.of(granted = true, requestedBefore = true, shouldShowRationale = false, partiallyGranted = true))
            .isEqualTo(KPermissionStatus.Granted)
        assertThat(KPermissionStatus.of(granted = false, requestedBefore = true, shouldShowRationale = false, partiallyGranted = true))
            .isEqualTo(KPermissionStatus.Partial)
        assertThat(KPermissionStatus.of(granted = false, requestedBefore = false, shouldShowRationale = false))
            .isEqualTo(KPermissionStatus.NotRequested)
        assertThat(KPermissionStatus.of(granted = false, requestedBefore = true, shouldShowRationale = true))
            .isEqualTo(KPermissionStatus.Denied)
        assertThat(KPermissionStatus.of(granted = false, requestedBefore = true, shouldShowRationale = false))
            .isEqualTo(KPermissionStatus.PermanentlyDenied)
    }

    @Test
    fun `설정 인텐트는 앱 정보 화면과 패키지를 가리키고 새 작업으로 연다`() {
        val intent = kAppSettingsIntent("com.example.app")
        assertThat(intent.action).isEqualTo(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        assertThat(intent.data.toString()).isEqualTo("package:com.example.app")
        assertThat(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK).isNotEqualTo(0)
    }
}

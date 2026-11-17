package com.naury.kinetica.ui

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 편집 SDK 요청: 원형 슬라이더 색상환, 렌즈 슬라이더의 쉬는 손잡이 모양 유지 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class FrameKitColorLensTest {
    @get:Rule
    val compose = createComposeRule()

    private fun pixels(tag: String): IntArray {
        val b = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        return IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }
    }

    @Test
    fun `lensKeepsThumb면 쉬는 동안 렌즈를 끈 슬라이더와 같은 원형 손잡이다`() {
        compose.setContent {
            KineticaTheme(surface = SurfaceStyles.CleanLight) {
                androidx.compose.foundation.layout.Column {
                    KSlider(0.5f, {}, Modifier.width(240.dp).testTag("plain"), thumb = KSliderThumb.Circle)
                    KSlider(0.5f, {
                    }, Modifier.width(240.dp).testTag("kept"), thumb = KSliderThumb.Circle, lens = true, lensKeepsThumb = true)
                    KSlider(0.5f, {}, Modifier.width(240.dp).testTag("capsule"), thumb = KSliderThumb.Circle, lens = true)
                }
            }
        }
        compose.waitForIdle()
        val plain = pixels("plain")
        assertThat(pixels("kept").contentEquals(plain)).isTrue()
        assertThat(pixels("capsule").contentEquals(plain)).isFalse()
    }

    @Test
    fun `원형 슬라이더는 트랙을 위치별 색으로 칠하고 손잡이 안쪽을 지금 색으로 칠한다`() {
        compose.setContent {
            KineticaTheme(surface = SurfaceStyles.CleanLight) {
                KCircularSlider(
                    0f,
                    {},
                    "색상",
                    Modifier.size(200.dp).testTag("c"),
                    valueRange = 0f..360f,
                    trackColors = { if (it < 0.5f) Color.Red else Color.Blue },
                    thumbShowsValueColor = true,
                    content = {},
                )
            }
        }
        compose.waitForIdle()
        val b = compose.onNodeWithTag("c").captureToImage().asAndroidBitmap()
        val thick = (24 * b.width / 200f)
        // 손잡이는 12시(값 0). 가운데는 위치 0의 색(빨강)으로 채운다.
        val thumb = android.graphics.Color.valueOf(b.getPixel(b.width / 2, (thick / 2).toInt()))
        assertThat(thumb.red()).isGreaterThan(0.8f)
        assertThat(thumb.blue()).isLessThan(0.3f)
        // 6시 아래쪽 트랙은 위치 0.5 근처라 파랑 쪽이다(시계 방향으로 반 바퀴).
        val bottomLeft = android.graphics.Color.valueOf(b.getPixel((b.width * 0.4f).toInt(), b.height - (thick / 2).toInt()))
        assertThat(bottomLeft.blue()).isGreaterThan(0.6f)
    }
}

package com.naury.kinetica.ui

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class PreviewAndThemeTest {
    @get:Rule
    val compose = createComposeRule()

    /** Android Studio 미리보기처럼 LocalInspectionMode를 켠 글래스 화면에 [content]를 그린다. */
    private fun preview(dark: Boolean = false, content: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                KineticaTheme(surface = KAdaptiveSurfaces.Liquid, darkTheme = dark) {
                    KineticaScaffold(
                        Modifier.size(360.dp, 320.dp).testTag("screen"),
                        background = {
                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF5B8CFF), Color(0xFFFF7AB6)))))
                        },
                    ) {
                        Column(Modifier.padding(16.dp)) { Box(Modifier.testTag("item")) { content() } }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    /** [tag] 요소를 찍어 한 가지 색으로만 칠해지지 않았는지(내용이 그려졌는지) 확인한다. */
    private fun assertDrawn(tag: String = "item") {
        val bitmap = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        assertThat(distinctColors(bitmap)).isAtLeast(3)
    }

    private fun distinctColors(bitmap: Bitmap): Int {
        val seen = HashSet<Int>()
        for (y in 0 until bitmap.height step 2) {
            for (x in 0 until bitmap.width step 2) {
                seen += bitmap.getPixel(x, y)
                if (seen.size > 16) return seen.size
            }
        }
        return seen.size
    }

    @Test
    fun `미리보기 모드에서 버튼을 그린다`() {
        preview { KButton("저장", {}) }
        assertDrawn()
    }

    @Test
    fun `미리보기 모드에서 글래스 카드와 목록 항목을 그린다`() {
        preview {
            Column {
                KCard(Modifier.fillMaxWidth()) { ThemedText("글래스 카드") }
                KListItem("알림", supporting = "새 메시지 3개", leading = KListLeading.Icon(KIcons.Settings))
            }
        }
        assertDrawn()
    }

    @Test
    fun `미리보기 모드에서 슬라이더와 탭 바를 그린다`() {
        preview {
            Column {
                KSlider(0.4f, {})
                KTabBar(listOf(KTab("홈", KIcons.Home), KTab("검색", KIcons.Search)), 0, {})
            }
        }
        assertDrawn()
    }

    @Test
    fun `미리보기 모드에서 차트를 그린다`() {
        preview { KBarChart(listOf(3f, 5f, 2f, 6f), Modifier.fillMaxWidth().height(140.dp), labels = listOf("월", "화", "수", "목")) }
        assertDrawn()
    }

    @Test
    fun `미리보기 모드에서 글래스 표면과 반복 효과를 그린다`() {
        preview(dark = true) {
            Column {
                KSurface(Modifier.size(200.dp, 60.dp).glowBorder(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))) {
                    ThemedText("글래스")
                }
                MeshGradientBackground(Modifier.size(200.dp, 60.dp))
            }
        }
        assertDrawn()
    }

    @Test
    fun `미리보기 모드에서 열린 시트 내용을 그린다`() {
        preview { KSheet(visible = true, onDismissRequest = {}) { ThemedText("배송 정보") } }
        assertDrawn("screen")
    }

    @Test
    fun `미리보기 모드에서는 배경을 기록하지 않고 글래스를 대체 색으로 칠한다`() {
        val layers = GlassStats.elementLayers
        preview { KCard(Modifier.size(200.dp, 80.dp)) { ThemedText("카드") } }
        assertThat(GlassStats.elementLayers).isEqualTo(layers)
        assertDrawn()
    }

    @Test
    fun `미리보기 모드에서는 움직임을 줄이고 호스트가 정한 값이 있으면 그것을 따른다`() {
        var inPreview: Boolean? = null
        var overridden: Boolean? = null
        compose.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                inPreview = isReducedMotion()
                CompositionLocalProvider(LocalKineticaReducedMotion provides false) { overridden = isReducedMotion() }
            }
        }
        compose.waitForIdle()
        assertThat(inPreview).isTrue()
        assertThat(overridden).isFalse()
    }

    @Test
    fun `Material 색 체계에서 짝을 맞춘 키트 색과 표면을 만든다`() {
        val light = lightColorScheme()
        val dark = darkColorScheme()
        val colors = KineticaColors.from(dark)
        assertThat(colors.accent).isEqualTo(dark.primary)
        assertThat(colors.onAccent).isEqualTo(dark.onPrimary)
        assertThat(colors.destructive).isEqualTo(dark.error)
        assertThat(colors.onDestructive).isEqualTo(dark.onError)
        // Material 짝은 이미 4.5:1을 넘으므로 채운 버튼이 색을 고치지 않는다.
        for (scheme in listOf(light, dark)) {
            val made = KineticaColors.from(scheme)
            assertThat(ToneColors(made.accent, made.onAccent).fill).isEqualTo(made.accent)
            assertThat(ToneColors(made.destructive, made.onDestructive).fill).isEqualTo(made.destructive)
        }
        val darkSurface = SurfaceStyles.material(dark) as SurfaceStyle.Solid
        assertThat(darkSurface.isDark).isTrue()
        assertThat(darkSurface.color).isEqualTo(dark.surfaceContainer)
        assertThat(darkSurface.contentMuted).isEqualTo(dark.onSurfaceVariant)
        assertThat(SurfaceStyles.material(light).isDark).isFalse()
    }

    @Test
    fun `밝기 짝 표면은 테마의 darkTheme을 따른다`() {
        val seen = mutableListOf<SurfaceStyle>()
        compose.setContent {
            KineticaTheme(surface = KAdaptiveSurfaces.Clean, darkTheme = true) {
                seen += KineticaTheme.surface
                seen += KAdaptiveSurfaces.OneUi.current
            }
            KineticaTheme(surface = KAdaptiveSurfaces.Clean, darkTheme = false) { seen += KineticaTheme.surface }
        }
        compose.waitForIdle()
        assertThat(seen).containsExactly(SurfaceStyles.CleanDark, SurfaceStyles.OneUiDark, SurfaceStyles.CleanLight).inOrder()
        assertThat(KAdaptiveSurfaces.tonal(Color.Red).pick(true)).isEqualTo(SurfaceStyles.tonal(Color.Red, dark = true))
    }

    @Test
    fun `글자 배율은 키트 글자에 한 번만 곱한다`() {
        var scaled: TextStyle? = null
        compose.setContent {
            Column {
                Box(Modifier.testTag("plain")) { RollingText("12", style = TextStyle(fontSize = 20.sp)) }
                KineticaTheme(textScale = 2f) {
                    scaled = themed(TextStyle(fontSize = 16.sp, lineHeight = 20.sp))
                    Box(Modifier.testTag("big")) { RollingText("12", style = TextStyle(fontSize = 20.sp)) }
                    Box(Modifier.testTag("button")) { KButton("저장", {}) }
                }
                Box(Modifier.testTag("button1")) { KButton("저장", {}) }
            }
        }
        compose.waitForIdle()
        assertThat(scaled!!.fontSize).isEqualTo(32.sp)
        assertThat(scaled!!.lineHeight).isEqualTo(40.sp)
        val plain = compose.onNodeWithTag("plain").getUnclippedBoundsInRoot()
        val big = compose.onNodeWithTag("big").getUnclippedBoundsInRoot()
        val ratio = (big.bottom - big.top).value / (plain.bottom - plain.top).value
        assertThat(ratio).isWithin(0.35f).of(2f)
        val button = compose.onNodeWithTag("button").getUnclippedBoundsInRoot()
        val button1 = compose.onNodeWithTag("button1").getUnclippedBoundsInRoot()
        assertThat((button.right - button.left).value).isGreaterThan((button1.right - button1.left).value)
    }
}

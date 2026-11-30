package com.naury.kinetica.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.google.common.truth.Truth.assertThat
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 편집 SDK 편집기 패널 요청: 도구 줄 배치와 칸, 두 줄 이름, 아무 값 key, 영역 폭 스낵바와 동작 색, 라벨 없는 여러 줄 입력란. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-mdpi")
class EditorPanelRequestsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private enum class Tool { Crop, Rotate, Flip }

    private val three = Tool.entries.map { KToolItem(it, it.name, KIcons.Edit) }
    private val ten = listOf("Crop", "Rotate", "Flip", "Adjust", "Filter", "Text", "Sticker", "Draw", "Blur", "Frame")
        .map { KToolItem(it, it, KIcons.Edit) }

    private fun bounds(text: String): DpRect = compose.onNodeWithText(text).getUnclippedBoundsInRoot()

    private fun assertClose(actual: Dp, expected: Dp) {
        assertThat(abs((actual - expected).value)).isAtMost(1.5f)
    }

    @Test
    fun `enum key로 열린 도구를 견주고 누른 도구의 key를 그대로 돌려준다`() {
        var open by mutableStateOf<Any?>(Tool.Rotate)
        compose.setContent { KToolStrip(three, { open = it.key }, selectedKey = open) }
        compose.onNodeWithText("Rotate").assertIsSelected()
        compose.onNodeWithText("Flip").performClick()
        assertThat(open).isEqualTo(Tool.Flip)
        compose.onNodeWithText("Flip").assertIsSelected()
    }

    @Test
    fun `Center는 다 들어가는 도구를 가운데에 모은다`() {
        compose.setContent { KToolStrip(three, {}, layout = KToolStripLayout.Scroll, arrangement = KToolStripArrangement.Center) }
        val first = bounds("Crop")
        val last = bounds("Flip")
        // 양 끝 여백 8dp를 뺀 안쪽에서 왼쪽과 오른쪽 남는 자리가 같다.
        assertClose(first.left - 8.dp, 352.dp - last.right)
        assertThat(first.left).isGreaterThan(40.dp)
    }

    @Test
    fun `Spread는 남는 자리를 도구 사이와 양 끝에 고르게 나눈다`() {
        compose.setContent { KToolStrip(three, {}, layout = KToolStripLayout.Scroll, arrangement = KToolStripArrangement.Spread) }
        val crop = bounds("Crop")
        val rotate = bounds("Rotate")
        val flip = bounds("Flip")
        val edge = crop.left - 8.dp
        assertThat(edge).isGreaterThan(20.dp)
        assertClose(rotate.left - crop.right, edge)
        assertClose(flip.left - rotate.right, edge)
        assertClose(352.dp - flip.right, edge)
    }

    @Test
    fun `Spread여도 넘치면 시작 쪽부터 붙이고 스크롤한다`() {
        compose.setContent { KToolStrip(ten, {}, arrangement = KToolStripArrangement.Spread) }
        compose.onNodeWithContentDescription("Show more tools").assertExists()
        assertClose(bounds("Crop").left, 8.dp)
        assertClose(bounds("Rotate").left - bounds("Crop").right, 4.dp)
    }

    @Test
    fun `columns를 주면 줄 폭을 칸 수로 나눠 그만큼씩 줄을 채운다`() {
        compose.setContent { KToolStrip(ten, {}, layout = KToolStripLayout.Wrap, columns = 4) }
        val crop = bounds("Crop")
        // (360 - 양 끝 16 - 사이 3칸 12) / 4
        assertClose(crop.width, 83.dp)
        assertClose(bounds("Adjust").top, crop.top)
        assertThat(bounds("Filter").top).isGreaterThan(crop.bottom)
        assertClose(bounds("Filter").left, crop.left)
    }

    @Test
    fun `cellWidth로 줄 바꿈 칸 폭을 정한다`() {
        compose.setContent { KToolStrip(ten, {}, layout = KToolStripLayout.Wrap, cellWidth = 100.dp) }
        assertClose(bounds("Crop").width, 100.dp)
        // 시작 정렬이 기본이라 첫 칸은 시작 여백에 붙는다.
        assertClose(bounds("Crop").left, 8.dp)
    }

    @Test
    fun `labelMaxLines가 2면 긴 이름을 두 줄로 보이고 한 줄의 도구 높이는 같다`() {
        val items = listOf(KToolItem("a", "Crop", KIcons.Edit), KToolItem("b", "Farbe und Licht", KIcons.Edit))
        var lines by mutableStateOf(1)
        compose.setContent { KToolStrip(items, {}, layout = KToolStripLayout.Wrap, labelMaxLines = lines) }
        val oneLine = compose.onNodeWithText("Farbe und Licht", useUnmergedTree = true).getUnclippedBoundsInRoot().height
        lines = 2
        compose.waitForIdle()
        val twoLines = compose.onNodeWithText("Farbe und Licht", useUnmergedTree = true).getUnclippedBoundsInRoot().height
        assertThat(twoLines.value).isGreaterThan(oneLine.value * 1.5f)
        assertClose(bounds("Crop").height, bounds("Farbe und Licht").height)
        // 3을 줘도 두 줄까지만 쓴다.
        lines = 3
        compose.waitForIdle()
        assertClose(compose.onNodeWithText("Farbe und Licht", useUnmergedTree = true).getUnclippedBoundsInRoot().height, twoLines)
    }

    @Test
    fun `columns와 cellWidth가 잘못되면 거부한다`() {
        assertThat(runCatching { compose.setContent { KToolStrip(three, {}, columns = 0) } }.exceptionOrNull())
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `cellWidth가 0이면 거부한다`() {
        assertThat(runCatching { compose.setContent { KToolStrip(three, {}, cellWidth = 0.dp) } }.exceptionOrNull())
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    private lateinit var scope: CoroutineScope

    private fun pillBounds(): DpRect =
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)).getBoundsInRoot()

    @Test
    fun `fillWidth를 켜면 영역 안 스낵바가 영역 폭을 채운다`() {
        val state = KSnackbarState()
        var fill by mutableStateOf(false)
        compose.setContent {
            scope = rememberCoroutineScope()
            Box(Modifier.size(360.dp, 300.dp)) {
                KSnackbarHost(state, Modifier.fillMaxSize(), inline = true, fillWidth = fill, actionColor = Color(0xFF0975E2))
            }
        }
        compose.mainClock.autoAdvance = false
        scope.launch { state.show("저장함", actionLabel = "열기", durationMs = 60_000) }
        compose.mainClock.advanceTimeBy(1_000)
        assertThat(pillBounds().width.value).isLessThan(250f)
        fill = true
        compose.mainClock.advanceTimeBy(500)
        assertClose(pillBounds().width, 328.dp)
        compose.onNodeWithText("열기").assertExists()
    }

    @Test
    fun `Material 스낵바도 fillWidth를 넘긴다`() {
        val host = SnackbarHostState()
        compose.setContent {
            scope = rememberCoroutineScope()
            Box(Modifier.width(360.dp)) { KMaterialSnackbarHost(host, Modifier.size(360.dp, 200.dp), inline = true, fillWidth = true) }
        }
        compose.mainClock.autoAdvance = false
        scope.launch { host.showSnackbar("업로드 중") }
        compose.mainClock.advanceTimeBy(1_000)
        assertClose(pillBounds().width, 328.dp)
    }

    @Test
    fun `라벨 없는 여러 줄 입력란도 isError만으로 오류를 알린다`() {
        var invalid by mutableStateOf(false)
        compose.setContent { KTextArea("메모", {}, placeholder = "Caption", isError = invalid) }
        compose.onNode(hasSetTextAction()).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
        invalid = true
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Invalid input"))
        compose.onNodeWithText("Invalid input", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `상태를 받는 여러 줄 입력란도 isError를 따른다`() {
        compose.setContent { KTextArea(TextFieldState("메모"), placeholder = "Caption", isError = true) }
        compose.onNode(hasSetTextAction()).assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Invalid input"))
    }

    @Test
    fun `여러 줄 입력란에 label과 placeholder가 모두 없으면 예외를 던진다`() {
        val failure = runCatching { compose.setContent { KTextArea("", {}) } }.exceptionOrNull()
        assertThat(failure).isInstanceOf(IllegalArgumentException::class.java)
    }
}

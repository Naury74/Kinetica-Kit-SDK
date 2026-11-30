package com.naury.kinetica.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-mdpi")
class KToolStripTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val tools = listOf("Crop", "Rotate", "Flip", "Adjust", "Filter", "Text", "Sticker", "Draw", "Blur", "Frame")
        .map { KToolItem(it.lowercase(), it, KIcons.Edit) }

    private fun strip(
        items: List<KToolItem> = tools,
        selected: String? = null,
        layout: KToolStripLayout = KToolStripLayout.Auto,
        direction: LayoutDirection = LayoutDirection.Ltr,
        onClick: (KToolItem) -> Unit = {},
    ) {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                KToolStrip(items, onClick, selectedKey = selected, layout = layout)
            }
        }
    }

    @Test
    fun `도구는 탭이 아닌 버튼이고 열린 도구만 선택됨으로 읽힌다`() {
        strip(selected = "rotate")
        compose.onNodeWithText("Rotate").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)).assertIsSelected()
        compose.onNodeWithText("Crop").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)).assertIsNotSelected()
    }

    @Test
    fun `누를 수 없는 도구는 눌러도 부르지 않는다`() {
        val clicked = mutableListOf<String>()
        strip(items = listOf(KToolItem("a", "Alpha", KIcons.Edit), KToolItem("b", "Beta", KIcons.Edit, enabled = false))) {
            clicked += it.key
        }
        compose.onNodeWithText("Beta").assertIsNotEnabled().performClick()
        compose.onNodeWithText("Alpha").performClick()
        assertThat(clicked).containsExactly("a")
    }

    @Test
    fun `좁은 화면에서는 가려진 쪽에만 화살표를 띄우고 화살표로 한 쪽 넘긴다`() {
        strip()
        compose.onNodeWithContentDescription("Show previous tools").assertDoesNotExist()
        compose.onNodeWithContentDescription("Show more tools").assertIsDisplayed().performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Show previous tools").assertIsDisplayed()
        // 첫 도구는 화면 밖으로 밀려 나간다.
        val crop = compose.onNodeWithText("Crop").getUnclippedBoundsInRoot()
        assertThat(crop.right.value).isLessThan(0f)
    }

    @Test
    fun `RTL에서는 다음 화살표가 왼쪽에 놓인다`() {
        strip(direction = LayoutDirection.Rtl)
        val next = compose.onNodeWithContentDescription("Show more tools").getUnclippedBoundsInRoot()
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        assertThat(next.left.value).isLessThan(root.right.value / 2)
    }

    @Test
    fun `도구가 모두 들어가면 화살표가 없다`() {
        strip(items = tools.take(2))
        compose.onNodeWithContentDescription("Show more tools").assertDoesNotExist()
        compose.onNodeWithContentDescription("Show previous tools").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w900dp-h700dp-mdpi")
    fun `넓은 창에서는 스크롤 대신 여러 줄로 늘어놓는다`() {
        val many = (1..16).map { KToolItem("t$it", "Tool $it", KIcons.Edit) }
        strip(items = many)
        compose.onNodeWithContentDescription("Show more tools").assertDoesNotExist()
        compose.onNodeWithText("Tool 16").assertIsDisplayed()
        val first = compose.onNodeWithText("Tool 1").getUnclippedBoundsInRoot()
        val last = compose.onNodeWithText("Tool 16").getUnclippedBoundsInRoot()
        assertThat(last.top.value).isGreaterThan(first.bottom.value)
    }

    @Test
    @Config(qualifiers = "w900dp-h700dp-mdpi")
    fun `넓은 창이라도 줄이 좁으면 스크롤한다`() {
        compose.setContent {
            Box(Modifier.width(320.dp)) { KToolStrip(tools, {}) }
        }
        compose.onNodeWithContentDescription("Show more tools").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w900dp-h700dp-mdpi")
    fun `Scroll을 고르면 넓은 창에서도 한 줄로 스크롤한다`() {
        val many = (1..16).map { KToolItem("t$it", "Tool $it", KIcons.Edit) }
        strip(items = many, layout = KToolStripLayout.Scroll)
        compose.onNodeWithContentDescription("Show more tools").assertIsDisplayed()
    }

    @Test
    fun `Wrap을 고르면 좁은 화면에서도 다음 줄로 넘긴다`() {
        strip(layout = KToolStripLayout.Wrap)
        compose.onNodeWithContentDescription("Show more tools").assertDoesNotExist()
        compose.onNodeWithText("Frame").assertIsDisplayed()
    }

    @Test
    fun `배지 개수를 상태 설명으로 읽는다`() {
        strip(items = listOf(KToolItem("a", "Alpha", KIcons.Edit, badge = 3)))
        compose.onNodeWithText("Alpha").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.StateDescription))
    }

    @Test
    fun `열린 도구가 바뀌면 선택 표시도 옮겨 간다`() {
        var open by mutableStateOf<String?>("crop")
        compose.setContent { KToolStrip(tools.take(3), { open = it.key }, selectedKey = open) }
        compose.onNodeWithText("Flip").performClick()
        compose.onNodeWithText("Flip").assertIsSelected()
        compose.onNodeWithText("Crop").assertIsNotSelected()
    }

    @Test
    fun `key가 겹치거나 아이콘이 없으면 거부한다`() {
        assertThrows(IllegalArgumentException::class.java) { KToolItem("a", "A") }
        assertThrows(IllegalArgumentException::class.java) {
            compose.setContent { KToolStrip(listOf(KToolItem("a", "A", KIcons.Edit), KToolItem("a", "B", KIcons.Edit)), {}) }
        }
    }
}

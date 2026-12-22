package com.naury.kinetica.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 묶음 머리글 바탕이 좌우 여백까지 격자 전체 폭에 깔리고, 직접 그린 머리글에도 깔리는지 화소로 본다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-w400dp-h800dp-mdpi")
class KMediaGridHeaderFillTest {
    @get:Rule
    val compose = createComposeRule()

    private val state = LazyGridState()

    private fun setGrid() {
        compose.setContent {
            KineticaTheme {
                Box(Modifier.size(400.dp, 600.dp).background(Color.White).testTag("root")) {
                    KMediaGrid(
                        listOf(
                            KMediaSection("a", (0 until 9).toList(), title = "첫 묶음"),
                            KMediaSection("b", (9 until 60).toList(), title = "둘째 묶음"),
                        ),
                        key = { it },
                        modifier = Modifier.fillMaxSize(),
                        state = state,
                        contentPadding = PaddingValues(start = PAD, top = TOP, end = PAD),
                        sectionHeaderColor = Color.Red,
                        sectionHeader = { _, title -> BasicText(title) },
                    ) { item ->
                        KMediaGridCell({}, "사진 $item") { Box(Modifier.fillMaxSize().background(Color.Blue)) }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun isRed(x: Int, y: Int): Boolean {
        val color = compose.onNodeWithTag("root").captureToImage().toPixelMap()[x, y]
        return color.red > 0.9f && color.green < 0.1f && color.blue < 0.1f
    }

    @Test
    fun `직접 그린 머리글도 제자리에서 좌우 여백까지 바탕이 깔리고 글자는 여백 안쪽에 있다`() {
        setGrid()
        val title = compose.onNodeWithText("첫 묶음").fetchSemanticsNode().boundsInRoot
        assertThat(title.left).isAtLeast(PAD.value - 1f)
        val y = title.center.y.toInt()
        assertThat(isRed(2, y)).isTrue()
        assertThat(isRed(397, y)).isTrue()
    }

    @Test
    fun `붙은 머리글도 좌우 여백까지 바탕이 깔려 아래로 지나가는 사진이 비치지 않는다`() {
        setGrid()
        compose.runOnIdle { kotlinx.coroutines.runBlocking { state.scrollToItem(30) } }
        compose.waitForIdle()
        val title = compose.onNodeWithText("둘째 묶음").fetchSemanticsNode().boundsInRoot
        assertThat(title.top).isAtLeast(TOP.value - 1f)
        assertThat(title.top).isLessThan(TOP.value + 30f)
        assertThat(title.left).isAtLeast(PAD.value - 1f)
        val y = title.center.y.toInt()
        assertThat(isRed(2, y)).isTrue()
        assertThat(isRed(397, y)).isTrue()
    }

    private companion object {
        val PAD = 24.dp
        val TOP = 40.dp
    }
}

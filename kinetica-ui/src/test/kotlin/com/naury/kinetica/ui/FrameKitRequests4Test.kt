package com.naury.kinetica.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 편집 SDK 4차 요청: 토글로 알리는 아이콘 버튼, 내용 슬롯 아이콘 버튼, 구간 슬라이더 최소 간격, 사용자 정의 동작 공개, 가로 순서 바꾸기. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h800dp-mdpi")
class FrameKitRequests4Test {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun hasToggle(state: ToggleableState) = SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, state)

    private val isCheckboxRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)

    private val isButtonRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    private val hasNoToggle = SemanticsMatcher.keyNotDefined(SemanticsProperties.ToggleableState)

    @Test
    fun `checked를 준 아이콘 버튼은 켜짐 꺼짐을 알리고 누르면 onClick을 부른다`() {
        var muted by mutableStateOf(false)
        var clicks = 0
        compose.setContent {
            KineticaTheme {
                Column {
                    val toggle = {
                        clicks++
                        muted = !muted
                    }
                    KIconButton(KIcons.Close, "음소거", toggle, Modifier.testTag("vector"), checked = muted)
                    KLabeledIconButton(KIcons.Close, "흐림", { clicks++ }, Modifier.testTag("labeled"), checked = true)
                    KIconButton(KIcons.Close, "닫기", {}, Modifier.testTag("plain"))
                }
            }
        }
        compose.onNodeWithTag("vector").assert(hasToggle(ToggleableState.Off)).assert(isCheckboxRole)
        compose.onNodeWithTag("vector").performClick()
        compose.waitForIdle()
        assertThat(clicks).isEqualTo(1)
        compose.onNodeWithTag("vector").assert(hasToggle(ToggleableState.On))
        compose.onNodeWithTag("labeled").assert(hasToggle(ToggleableState.On)).assert(isCheckboxRole).performClick()
        assertThat(clicks).isEqualTo(2)
        compose.onNodeWithTag("plain").assert(hasNoToggle).assert(isButtonRole)
    }

    @Test
    fun `내용 슬롯 아이콘 버튼은 아이콘 색을 내려 주고 크기와 토글 규칙이 같다`() {
        var ink = Color.Unspecified
        var clicks = 0
        compose.setContent {
            KineticaTheme {
                Column {
                    KIconButton("재생", { clicks++ }, Modifier.testTag("slot"), contentColor = Color.Red, checked = false) {
                        ink = LocalKineticaContentColor.current
                        BasicText("▶", Modifier.size(22.dp))
                    }
                    KIconButton(KIcons.Close, "닫기", {}, Modifier.testTag("vector"))
                }
            }
        }
        assertThat(ink).isEqualTo(Color.Red)
        val slot = compose.onNodeWithTag("slot").fetchSemanticsNode().size
        val vector = compose.onNodeWithTag("vector").fetchSemanticsNode().size
        assertThat(slot).isEqualTo(vector)
        compose.onNodeWithTag("slot")
            .assert(hasToggle(ToggleableState.Off))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("재생")))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
            .performClick()
        assertThat(clicks).isEqualTo(1)
    }

    @Test
    fun `구간 슬라이더는 minRange보다 가까워지지 않는다`() {
        val range = mutableStateOf(20f..60f)
        compose.setContent {
            Box(Modifier.width(300.dp)) {
                KRangeSlider(range.value, { range.value = it }, Modifier.testTag("slider"), valueRange = 0f..100f, minRange = 15f)
            }
        }
        val start = compose.onNodeWithContentDescription("Minimum")
        val end = compose.onNodeWithContentDescription("Maximum")
        start.performSemanticsAction(SemanticsActions.SetProgress) { it(90f) }
        compose.waitForIdle()
        assertThat(range.value).isEqualTo(45f..60f)

        end.performSemanticsAction(SemanticsActions.SetProgress) { it(0f) }
        compose.waitForIdle()
        assertThat(range.value).isEqualTo(45f..60f)

        start.requestFocus()
        start.performKeyInput { pressKey(Key.DirectionRight) }
        compose.waitForIdle()
        assertThat(range.value).isEqualTo(45f..60f)

        compose.onNodeWithTag("slider").performTouchInput {
            down(percentOffset(0.6f, 0.5f))
            moveBy(Offset(-60f, 0f))
            moveBy(Offset(-60f, 0f))
            up()
        }
        compose.waitForIdle()
        assertThat(range.value.endInclusive - range.value.start).isAtLeast(15f - 0.001f)
    }

    @Test
    fun `minRange는 눈금 칸으로 올리고 범위 전체를 넘으면 양 끝에 고정한다`() {
        val stepped = RangeModel(0f..100f, steps = 19, minRange = 7f)
        assertThat(stepped.gap).isWithin(0.001f).of(10f)
        assertThat(stepped.moved(20f..60f, isStart = true, value = 58f).start).isWithin(0.001f).of(50f)
        assertThat(stepped.moved(20f..60f, isStart = false, value = 22f).endInclusive).isWithin(0.001f).of(30f)

        val wide = RangeModel(0f..100f, steps = 0, minRange = 500f)
        assertThat(wide.gap).isEqualTo(100f)
        assertThat(wide.moved(30f..40f, isStart = true, value = 35f)).isEqualTo(0f..100f)

        // 이미 간격보다 좁게 들어온 구간은 움직인 손잡이를 물리고, 범위 끝에 막히면 반대쪽 손잡이를 민다.
        val narrow = RangeModel(0f..100f, steps = 0, minRange = 20f)
        assertThat(narrow.moved(50f..55f, isStart = false, value = 56f)).isEqualTo(50f..70f)
        assertThat(narrow.moved(90f..95f, isStart = false, value = 96f)).isEqualTo(80f..100f)
    }

    @Test
    fun `kCustomActions는 앞에서부터 한도까지만 달고 빈 목록이면 달지 않는다`() {
        val actions = List(40) { i -> CustomAccessibilityAction("동작 $i") { true } }
        assertThat(actions.kFitted()).hasSize(KAccessibilityActions.MAX_PER_NODE)
        assertThat(actions.kFitted().first().label).isEqualTo("동작 0")
        compose.setContent {
            Column {
                Box(Modifier.size(48.dp).testTag("many").kCustomActions(actions))
                Box(Modifier.size(48.dp).testTag("none").kCustomActions(emptyList()))
            }
        }
        val labels = compose.onNodeWithTag("many").fetchSemanticsNode().config[SemanticsActions.CustomActions].map { it.label }
        assertThat(labels).hasSize(32)
        assertThat(labels.last()).isEqualTo("동작 31")
        compose.onNodeWithTag("none").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.CustomActions))
    }

    private val cards = mutableStateListOf("A", "B", "C", "D", "E", "F", "G", "H", "I", "J")

    private lateinit var rowState: LazyListState

    private fun reorderRow(direction: LayoutDirection = LayoutDirection.Ltr) {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                rowState = rememberLazyListState()
                val reorder = rememberReorderableListState(rowState) { from, to -> cards.add(to, cards.removeAt(from)) }
                LazyRow(Modifier.fillMaxWidth().height(80.dp), state = rowState) {
                    items(cards, key = { it }) { card ->
                        ReorderableItem(reorder, card, Modifier.testTag(card)) {
                            BasicText(card, Modifier.width(80.dp).fillMaxHeight().background(Color.White))
                        }
                    }
                }
            }
        }
    }

    private fun dragA(step: Float, count: Int = 20) {
        compose.onNodeWithTag("A").performTouchInput {
            down(center)
            advanceEventTime(1_000)
            repeat(count) { moveBy(Offset(step, 0f)) }
            up()
        }
        compose.waitForIdle()
    }

    @Test
    fun `LazyRow 항목을 길게 눌러 가로로 끌면 순서가 바뀐다`() {
        reorderRow()
        dragA(8f)
        assertThat(cards.indexOf("A")).isGreaterThan(1)
    }

    @Test
    fun `RTL 가로 목록은 왼쪽으로 끌어야 뒤로 간다`() {
        reorderRow(LayoutDirection.Rtl)
        dragA(-8f)
        assertThat(cards.indexOf("A")).isGreaterThan(1)
    }

    @Test
    fun `가로 목록 끝 가까이 끌면 그쪽으로 자동 스크롤한다`() {
        reorderRow()
        // 끄는 동안 자동 스크롤이 프레임마다 돌아 목록이 쉬지 않으므로 시계를 직접 돌린다.
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("A").performTouchInput {
            down(center)
            advanceEventTime(1_000)
            repeat(11) { moveBy(Offset(width * 0.4f, 0f)) }
        }
        compose.mainClock.advanceTimeBy(1_000)
        assertThat(rowState.firstVisibleItemIndex).isGreaterThan(0)
        compose.onRoot().performTouchInput { up() }
        compose.mainClock.advanceTimeBy(1_000)
    }

    @Test
    fun `가로 목록은 앞으로 옮기기와 뒤로 옮기기 동작을 읽는 순서대로 준다`() {
        reorderRow(LayoutDirection.Rtl)
        compose.onNodeWithTag("A").performCustomAccessibilityActionWithLabel("Move later")
        compose.waitForIdle()
        assertThat(cards.take(3)).containsExactly("B", "A", "C").inOrder()
        compose.onNodeWithTag("C").performCustomAccessibilityActionWithLabel("Move earlier")
        compose.waitForIdle()
        assertThat(cards.take(3)).containsExactly("B", "C", "A").inOrder()
        compose.onNodeWithTag("C").assert(
            SemanticsMatcher("세로 동작 이름이 없다") { node ->
                node.config[SemanticsActions.CustomActions].none { it.label == "Move up" || it.label == "Move down" }
            },
        )
    }

    @Test
    fun `Painter를 받는 KIconToggleButton은 ImageVector판과 같게 켜짐 꺼짐을 알린다`() {
        var on by mutableStateOf(false)
        compose.setContent {
            KineticaTheme {
                Column {
                    KIconToggleButton(on, { on = it }, ColorPainter(Color.Black), "음소거", Modifier.testTag("painter"))
                    KIconToggleButton(false, {}, KIcons.Close, "닫기", Modifier.testTag("vector"))
                }
            }
        }
        compose.onNodeWithTag("painter").assert(hasToggle(ToggleableState.Off)).assert(isCheckboxRole).performClick()
        compose.waitForIdle()
        assertThat(on).isTrue()
        compose.onNodeWithTag("painter").assert(hasToggle(ToggleableState.On))
        val painter = compose.onNodeWithTag("painter").fetchSemanticsNode().size
        val vector = compose.onNodeWithTag("vector").fetchSemanticsNode().size
        assertThat(painter).isEqualTo(vector)
    }

    @Test
    fun `내용 슬롯으로 48dp 원형 재생 버튼을 만들 수 있다`() {
        var playing by mutableStateOf(false)
        compose.setContent {
            KineticaTheme {
                Column {
                    KIconButton("재생", { playing = !playing }, Modifier.testTag("play"), size = 48.dp) {
                        PlayPauseIcon(playing, Modifier.size(24.dp))
                    }
                    KIconButton(KIcons.Close, "닫기", {}, Modifier.testTag("icon"), size = 48.dp)
                }
            }
        }
        val play = compose.onNodeWithTag("play").fetchSemanticsNode()
        assertThat(play.size).isEqualTo(compose.onNodeWithTag("icon").fetchSemanticsNode().size)
        with(compose.density) { assertThat(play.size.width).isEqualTo(48.dp.roundToPx()) }
        assertThat(play.size.width).isEqualTo(play.size.height)
        compose.onNodeWithTag("play").assert(isButtonRole).assert(hasNoToggle).performClick()
        compose.waitForIdle()
        assertThat(playing).isTrue()
    }
}

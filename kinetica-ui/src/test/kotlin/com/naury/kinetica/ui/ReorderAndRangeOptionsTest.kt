package com.naury.kinetica.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import kotlin.math.roundToInt
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 편집 SDK 요청: 순서 바꾸기의 끄기, 다 옮긴 뒤 알림과 방법, 안쪽 노드 이동 동작, 구간 슬라이더의 KSlider 옵션. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h800dp-mdpi")
class ReorderAndRangeOptionsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val tasks = mutableStateListOf("A", "B", "C", "D", "E")
    private val moves = mutableListOf<Pair<Int, Int>>()
    private val finished = mutableListOf<String>()
    private var editing by mutableStateOf(true)

    private fun actionsOf(tag: String): List<CustomAccessibilityAction> =
        compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().config.getOrNull(SemanticsActions.CustomActions).orEmpty()

    private fun list(contentActions: Boolean = false, extra: List<CustomAccessibilityAction> = emptyList()) {
        compose.setContent {
            val listState = rememberLazyListState()
            val reorder = rememberReorderableListState(
                listState,
                onMoveFinished = { key, from, to, source -> finished += "$key $from $to $source" },
            ) { from, to ->
                moves += from to to
                tasks.add(to, tasks.removeAt(from))
            }
            LazyColumn(Modifier.fillMaxSize(), state = listState) {
                items(tasks, key = { it }) { task ->
                    ReorderableItem(reorder, task, Modifier.testTag(task), enabled = editing, contentActions = contentActions) {
                        BasicText(
                            task,
                            Modifier
                                .testTag("$task-row")
                                .clickable {}
                                .focusable()
                                .then(if (contentActions) Modifier.kReorderableActions(reorder, task, editing, extra) else Modifier)
                                .fillMaxWidth()
                                .height(60.dp)
                                .background(Color.White),
                        )
                    }
                }
            }
        }
    }

    private fun dragA(steps: Int) {
        compose.onNodeWithTag("A").performTouchInput {
            down(center)
            advanceEventTime(1_000)
            repeat(steps) { moveBy(Offset(0f, 8.dp.toPx())) }
            up()
        }
        compose.waitForIdle()
    }

    @Test
    fun `끌기는 자리를 여러 번 바꿔도 손을 뗄 때 처음과 마지막 위치로 한 번만 알린다`() {
        list()
        dragA(30)
        val to = tasks.indexOf("A")
        assertThat(to).isGreaterThan(1)
        assertThat(moves.size).isAtLeast(2)
        assertThat(finished).containsExactly("A 0 $to Drag")
    }

    @Test
    fun `자리를 바꾸지 않은 끌기는 알리지 않는다`() {
        list()
        dragA(1)
        assertThat(moves).isEmpty()
        assertThat(finished).isEmpty()
    }

    @Test
    fun `TalkBack 동작과 Alt 방향키는 옮길 때마다 방법과 함께 알린다`() {
        list()
        compose.onNodeWithTag("A").performCustomAccessibilityActionWithLabel("Move down")
        compose.waitForIdle()
        assertThat(finished).containsExactly("A 0 1 Accessibility")
        compose.onNodeWithTag("C-row").requestFocus()
        compose.onNodeWithTag("C-row").performKeyInput { withKeyDown(Key.AltLeft) { pressKey(Key.DirectionUp) } }
        compose.waitForIdle()
        assertThat(tasks.toList()).containsExactly("B", "C", "A", "D", "E").inOrder()
        assertThat(finished.last()).isEqualTo("C 2 1 Keyboard")
    }

    @Test
    fun `끄면 끌기와 이동 동작과 Alt 방향키가 모두 없다`() {
        editing = false
        list()
        assertThat(actionsOf("A")).isEmpty()
        dragA(30)
        compose.onNodeWithTag("B-row").requestFocus()
        compose.onNodeWithTag("B-row").performKeyInput { withKeyDown(Key.AltLeft) { pressKey(Key.DirectionDown) } }
        compose.waitForIdle()
        assertThat(tasks.toList()).containsExactly("A", "B", "C", "D", "E").inOrder()
        assertThat(finished).isEmpty()

        editing = true
        compose.waitForIdle()
        assertThat(actionsOf("A").map { it.label }).containsExactly("Move up", "Move down").inOrder()
    }

    @Test
    fun `contentActions면 이동 동작이 바깥 상자 대신 안쪽 클릭 노드에 붙고 다른 동작과 합쳐 32개까지만 쓴다`() {
        val extra = List(40) { CustomAccessibilityAction("동작 $it") { true } }
        list(contentActions = true, extra = extra)
        assertThat(actionsOf("A")).isEmpty()
        val inner = actionsOf("A-row")
        assertThat(inner).hasSize(KAccessibilityActions.MAX_PER_NODE)
        assertThat(inner.take(3).map { it.label }).containsExactly("Move up", "Move down", "동작 0").inOrder()
        compose.onNodeWithTag("A-row").performCustomAccessibilityActionWithLabel("Move down")
        compose.waitForIdle()
        assertThat(tasks.take(2)).containsExactly("B", "A").inOrder()
        assertThat(finished).containsExactly("A 0 1 Accessibility")
    }

    @Test
    fun `안쪽 노드도 순서 편집을 끄면 이동 동작을 빼고 다른 동작만 남긴다`() {
        editing = false
        list(contentActions = true, extra = listOf(CustomAccessibilityAction("삭제") { true }))
        assertThat(actionsOf("A-row").map { it.label }).containsExactly("삭제")
    }

    // 구간 슬라이더

    private var range by mutableStateOf(20f..80f)
    private var rangeFinished = 0
    private var badgeShown: ClosedFloatingPointRange<Float>? = null
    private var badgePosition by mutableStateOf(KSliderBadgePosition.AboveThumb)

    // 폭 300dp에서 손잡이 반폭 18dp를 뺀 264dp가 값 범위다.
    private fun xFor(fraction: Float) = (18f + 264f * fraction).dp

    private fun rangeSlider(
        label: String? = null,
        startLabel: String? = null,
        reset: ClosedFloatingPointRange<Float>? = null,
        badge: Boolean = false,
        position: KSliderBadgePosition = KSliderBadgePosition.AboveThumb,
        lens: Boolean = false,
    ) {
        badgePosition = position
        compose.setContent {
            Box(Modifier.width(300.dp)) {
                KRangeSlider(
                    range,
                    { range = it },
                    Modifier.testTag("slider"),
                    valueRange = 0f..100f,
                    onRangeChangeFinished = { rangeFinished++ },
                    minRange = 10f,
                    startLabel = startLabel,
                    label = label,
                    resetValue = reset,
                    valueBadge = if (badge) {
                        { r ->
                            badgeShown = r
                            BasicText("${r.start.toInt()}~${r.endInclusive.toInt()}")
                        }
                    } else {
                        null
                    },
                    badgePosition = badgePosition,
                    inactiveTrackColor = Color.Gray,
                    excludeSystemGestures = true,
                    lens = lens,
                    lensKeepsThumb = lens,
                )
            }
        }
    }

    @Test
    fun `손잡이 이름은 따로 준 이름을 쓰고 없으면 슬라이더 이름을 앞에 붙인다`() {
        rangeSlider(label = "가격", startLabel = "최저가")
        compose.onNodeWithContentDescription("최저가").assertIsThumb()
        compose.onNodeWithContentDescription("가격, Maximum").assertIsThumb()
    }

    @Test
    fun `이름을 주지 않으면 예전처럼 최솟값과 최댓값으로 읽는다`() {
        rangeSlider()
        compose.onNodeWithContentDescription("Minimum").assertIsThumb()
        compose.onNodeWithContentDescription("Maximum").assertIsThumb()
        assertThat(actionsOfDescription("Minimum")).isEmpty()
    }

    @Test
    fun `두 번 탭하면 초기화 구간으로 돌아간다`() {
        rangeSlider(reset = 40f..60f)
        compose.onNodeWithTag("slider").performTouchInput { doubleClick(Offset(xFor(0.9f).toPx(), centerY)) }
        compose.waitForIdle()
        assertThat(range).isEqualTo(40f..60f)
        assertThat(rangeFinished).isEqualTo(2)
    }

    @Test
    fun `초기화가 없으면 두 번 탭은 탭 두 번이다`() {
        rangeSlider()
        compose.onNodeWithTag("slider").performTouchInput { doubleClick(Offset(xFor(0.9f).toPx(), centerY)) }
        compose.waitForIdle()
        assertThat(range.endInclusive).isWithin(0.5f).of(90f)
    }

    @Test
    fun `초기화 동작은 범위 밖 끝을 맞추고 최소 간격을 지킨다`() {
        rangeSlider(reset = 95f..300f)
        compose.onNodeWithContentDescription("Minimum").performCustomAccessibilityActionWithLabel("Reset")
        compose.waitForIdle()
        assertThat(range).isEqualTo(90f..100f)
        assertThat(rangeFinished).isEqualTo(1)
    }

    @Test
    fun `유한하지 않은 초기화 구간은 초기화를 두지 않는다`() {
        rangeSlider(reset = Float.NaN..50f)
        assertThat(actionsOfDescription("Minimum")).isEmpty()
    }

    @Test
    fun `위 줄 배지는 지금 구간을 받고 슬라이더 이름은 손잡이 이름 앞에 붙는다`() {
        rangeSlider(label = "가격", badge = true, position = KSliderBadgePosition.Top)
        assertThat(badgeShown).isEqualTo(20f..80f)
        compose.onNodeWithContentDescription("가격, Minimum").assertIsThumb()
        compose.onNodeWithTag("slider").performTouchInput { doubleClick(Offset(xFor(0.9f).toPx(), bottom - 22.dp.toPx())) }
        compose.waitForIdle()
        assertThat(badgeShown?.endInclusive).isWithin(0.5f).of(90f)
    }

    @Test
    fun `손잡이 위 배지와 끝 배지, 렌즈 손잡이도 그리고 값을 바꾼다`() {
        rangeSlider(badge = true, lens = true)
        for (position in listOf(KSliderBadgePosition.AboveThumb, KSliderBadgePosition.End)) {
            range = 20f..80f
            badgePosition = position
            compose.waitForIdle()
            compose.onNodeWithTag("slider").performTouchInput {
                down(Offset(xFor(0.8f).toPx(), bottom - 22.dp.toPx()))
                moveBy(Offset(-40f, 0f))
                moveBy(Offset(-40f, 0f))
                up()
            }
            compose.waitForIdle()
            assertThat(range.endInclusive).isLessThan(80f)
        }
    }

    @Test
    fun `손잡이마다 초기화 동작이 있다`() {
        rangeSlider(reset = 10f..90f)
        assertThat(actionsOfDescription("Minimum").map { it.label }).containsExactly("Reset")
        compose.onNodeWithContentDescription("Maximum").performCustomAccessibilityActionWithLabel("Reset")
        compose.waitForIdle()
        assertThat(range).isEqualTo(10f..90f)
    }

    private fun actionsOfDescription(description: String): List<CustomAccessibilityAction> =
        compose.onNodeWithContentDescription(description).fetchSemanticsNode().config
            .getOrNull(SemanticsActions.CustomActions).orEmpty()

    private fun SemanticsNodeInteraction.assertIsThumb() {
        assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
    }

    @Test
    fun `docs 35의 새 예가 컴파일되고 그려진다`() {
        compose.setContent {
            Column {
                DocRangeOptions()
                DocReorderActions()
            }
        }
        compose.onNodeWithContentDescription("근무 시작").assertIsThumb()
        assertThat(actionsOf("사진 1")).isEmpty()
    }
}

// docs/35-ui-kit.md의 구간 슬라이더 옵션 예와 안쪽 노드 이동 동작 예를 옮겼다. 앞쪽 몇 줄은 예의 변수를 마련하고, 항목 찾기용 testTag만 더했다.
// 문서 예를 고치면 여기도 함께 고친다.

@Composable
private fun DocRangeOptions() {
    var hours by remember { mutableStateOf(9f..18f) }
    KRangeSlider(
        hours, { hours = it }, valueRange = 0f..24f, steps = 23, minRange = 1f,
        label = "근무 시간", startLabel = "근무 시작", endLabel = "근무 끝", resetValue = 9f..18f,
        valueBadge = { Text("${it.start.roundToInt()}시부터 ${it.endInclusive.roundToInt()}시까지") },
        badgePosition = KSliderBadgePosition.Top, excludeSystemGestures = true, lens = true,
    )
}

@Composable
private fun DocReorderActions() {
    var photos by remember { mutableStateOf(listOf("사진 1", "사진 2", "사진 3")) }
    var picked by remember { mutableStateOf("사진 1") }
    val editing = true
    val undo = object {
        fun commit() = Unit
    }
    fun deleteAction(photo: String) = CustomAccessibilityAction("$photo 지우기") { true }
    val rowState = rememberLazyListState()
    val reorderPhotos = rememberReorderableListState(
        rowState,
        onMoveFinished = { _, from, to, _ -> if (from != to) undo.commit() },
    ) { from, to -> photos = photos.toMutableList().apply { add(to, removeAt(from)) } }
    LazyRow(state = rowState) {
        items(photos, key = { it }) { photo ->
            ReorderableItem(reorderPhotos, photo, Modifier.testTag(photo), enabled = editing, contentActions = true) {
                KCard(
                    Modifier
                        .selectable(photo == picked, onClick = { picked = photo })
                        .kReorderableActions(reorderPhotos, photo, enabled = editing, extraActions = listOf(deleteAction(photo))),
                ) { Text(photo) }
            }
        }
    }
}

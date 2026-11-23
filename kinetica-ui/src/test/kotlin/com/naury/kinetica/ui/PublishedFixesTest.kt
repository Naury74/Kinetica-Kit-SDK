package com.naury.kinetica.ui

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 1.0.0-alpha06까지 공개된 컴포넌트에서 찾은 결함의 회귀 테스트. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class PublishedFixesTest {
    @get:Rule
    val compose = createComposeRule()

    private fun pixels(tag: String): PixelMap = compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    // 다른 자리의 두 요소를 비교하면 주변 그림자와 배경이 달라 같은 자리에서 찍은 두 장을 비교한다.
    private fun assertSameImage(first: PixelMap, second: PixelMap) {
        assertThat(first.width).isEqualTo(second.width)
        assertThat(first.height).isEqualTo(second.height)
        var diff = 0
        for (x in 0 until first.width) for (y in 0 until first.height) if (first[x, y] != second[x, y]) diff++
        assertThat(diff).isEqualTo(0)
    }

    private fun stateOf(tag: String): String? =
        compose.onNodeWithTag(tag).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)

    @Test
    fun `색인 막대는 범위 밖 선택을 무시하고 누르는 중 글자 수가 바뀌면 말풍선을 거둔다`() {
        var labels by mutableStateOf(listOf("A", "B", "C"))
        var selected by mutableStateOf<Int?>(-1)
        compose.setContent { Box(Modifier.fillMaxSize()) { KIndexBar(labels, {}, selected = selected) } }
        val bar = compose.onNodeWithContentDescription("Index")
        bar.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
        selected = 2
        compose.waitForIdle()
        bar.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "C"))

        bar.performTouchInput { down(Offset(centerX, height - 2f)) }
        compose.waitForIdle()
        // 막대 글자는 막대 노드 하나로 묶여 있으므로 따로 보이는 글자는 말풍선뿐이다.
        compose.onNodeWithText("C").assertExists()
        labels = listOf("X", "Y")
        compose.waitForIdle()
        bar.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
        compose.onAllNodesWithText("X").assertCountEquals(0)
        compose.onAllNodesWithText("Y").assertCountEquals(0)
        bar.performTouchInput { up() }
    }

    @Test
    fun `입력란이 흔들리는 도중에 오류가 풀리거나 움직임을 줄이면 제자리로 돌아온다`() {
        var error by mutableStateOf<String?>(null)
        var trigger by mutableIntStateOf(0)
        var reduced by mutableStateOf(false)
        compose.setContent {
            CompositionLocalProvider(LocalKineticaReducedMotion provides reduced) {
                Column(Modifier.fillMaxWidth()) {
                    KTextField("", {}, "기본", error = error)
                    KTextField("", {}, "윤곽", error = error, variant = KTextFieldVariant.Outlined)
                    Box(Modifier.shake(trigger)) { Box(Modifier.size(20.dp).testTag("shaken")) }
                }
            }
        }
        val fields = compose.onAllNodes(hasSetTextAction())
        fun lefts() = fields.fetchSemanticsNodes().map { it.positionInRoot.x } +
            compose.onNodeWithTag("shaken").fetchSemanticsNode().positionInRoot.x
        val rest = lefts()
        compose.mainClock.autoAdvance = false
        fun shakeThen(next: () -> Unit) {
            error = "틀렸습니다"
            trigger++
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(96)
            lefts().forEachIndexed { i, left -> assertThat(left).isNotEqualTo(rest[i]) }
            next()
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(1_000)
            assertThat(lefts()).isEqualTo(rest)
        }
        shakeThen { error = null }
        shakeThen {
            reduced = true
            error = null
            trigger++
        }
    }

    @Test
    fun `사진 뷰어는 범위 밖 번호로 열거나 사진이 줄어도 비율 람다에 범위 밖 번호를 넘기지 않는다`() {
        val ratios = mutableStateListOf(1f, 1.5f, 0.75f)
        lateinit var state: KImageViewerState
        compose.setContent {
            state = rememberKImageViewerState()
            KineticaScaffold {
                KImageViewer(state, ratios.size, aspectRatio = { ratios[it] }) { Box(Modifier.fillMaxSize()) }
            }
        }
        compose.runOnIdle { state.open(5) }
        compose.waitForIdle()
        assertThat(state.page).isEqualTo(2)
        compose.runOnIdle { ratios.removeAt(2) }
        compose.waitForIdle()
        assertThat(state.page).isEqualTo(1)
    }

    private data class Item(val id: Int, val name: String)

    @Test
    fun `표는 SnapshotStateList 행 변경을 따라가고 행을 불러오는 동안에는 복원된 선택을 지우지 않는다`() {
        val rows = mutableStateListOf<Item>()
        val state = KDataTableState(KTableSort(0), initialSelection = setOf(1, 2))
        compose.setContent {
            KDataTable(
                rows,
                listOf(KTableColumn.text("Name", { it.name })),
                key = { it.id },
                modifier = Modifier.height(400.dp),
                state = state,
                selectable = true,
            )
        }
        compose.waitForIdle()
        assertThat(state.selection).containsExactly(1, 2)

        compose.runOnIdle { rows.addAll(listOf(Item(1, "b"), Item(3, "a"))) }
        compose.waitForIdle()
        assertThat(state.selection).containsExactly(1)
        compose.runOnIdle { rows.add(Item(4, "0")) }
        compose.waitForIdle()
        val tops = listOf("0", "a", "b").map { compose.onNodeWithText(it).getUnclippedBoundsInRoot().top.value }
        assertThat(tops).isInStrictOrder()
    }

    @Test
    fun `게이지와 도넛은 SnapshotStateList 내용이 바뀌면 다시 계산한다`() {
        val segments = mutableStateListOf(KGaugeSegment(100f, Color.Red, "Low"))
        val slices = mutableStateListOf(ChartSlice(1f, "A", Color.Red), ChartSlice(1f, "B", Color.Blue))
        compose.setContent {
            Column {
                KGauge(50f, Modifier.testTag("gauge"), label = "Load", segments = segments)
                KDonutChart(slices, Modifier.size(160.dp).testTag("live"))
                KDonutChart(slices.toList(), Modifier.size(160.dp).testTag("copy"))
            }
        }
        assertThat(stateOf("gauge")).contains("Low")
        compose.runOnIdle {
            segments[0] = KGaugeSegment(40f, Color.Red, "Low")
            segments.add(KGaugeSegment(100f, Color.Blue, "High"))
            slices[0] = ChartSlice(3f, "A", Color.Red)
        }
        compose.waitForIdle()
        assertThat(stateOf("gauge")).contains("High")
        val live = compose.onNodeWithTag("live").fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription)
        val copy = compose.onNodeWithTag("copy").fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription)
        assertThat(live).isEqualTo(copy)
    }

    @Test
    fun `막대 차트와 히트맵은 SnapshotStateList 내용이 바뀌면 새로 그린 것과 똑같이 그린다`() {
        val values = mutableStateListOf(1f, 2f, 3f)
        val grid = mutableStateListOf(listOf(1f, 2f), listOf(3f, 4f))
        var round by mutableIntStateOf(0)
        compose.setContent {
            key(round) {
                Column {
                    KBarChart(values, Modifier.size(200.dp, 120.dp).testTag("bar"))
                    KHeatmap(grid, Modifier.width(200.dp).testTag("heat"), legend = false)
                }
            }
        }
        compose.waitForIdle()
        compose.runOnIdle {
            values[0] = 9f
            grid[1] = listOf(3f, 40f)
        }
        compose.waitForIdle()
        val bar = pixels("bar")
        val heat = pixels("heat")
        // 같은 목록으로 처음부터 다시 그린 것이 기준이다.
        round++
        compose.waitForIdle()
        assertSameImage(bar, pixels("bar"))
        assertSameImage(heat, pixels("heat"))
    }

    @Test
    fun `태그 입력은 추천 목록이 늘면 새 추천을 보이고 입력 중인 글자를 복원한다`() {
        val suggestions = mutableStateListOf("디자인")
        val restore = StateRestorationTester(compose)
        restore.setContent { KTagInput(emptyList(), {}, placeholder = "태그", suggestions = suggestions) }
        val field = compose.onNode(hasSetTextAction())
        field.performClick()
        field.performTextInput("개")
        compose.waitForIdle()
        compose.onAllNodesWithText("개발").assertCountEquals(0)
        compose.runOnIdle { suggestions.add("개발") }
        compose.waitForIdle()
        compose.onNodeWithText("개발").assertExists()

        restore.emulateSavedInstanceStateRestore()
        compose.onNode(hasSetTextAction())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, androidx.compose.ui.text.AnnotatedString("개")))
    }

    @Test
    fun `범위 슬라이더는 끄는 중에 비활성이 되어도 끝을 알린다`() {
        var enabled by mutableStateOf(true)
        var range by mutableStateOf(0.2f..0.8f)
        var finished = 0
        compose.setContent {
            KRangeSlider(
                range,
                { range = it },
                Modifier.width(300.dp).testTag("range"),
                enabled = enabled,
                onRangeChangeFinished = { finished++ },
            )
        }
        compose.onNodeWithTag("range").performTouchInput {
            down(Offset(width * 0.2f, centerY))
            repeat(5) { moveBy(Offset(20f, 0f)) }
        }
        compose.waitForIdle()
        assertThat(range.start).isGreaterThan(0.2f)
        enabled = false
        compose.waitForIdle()
        assertThat(finished).isEqualTo(1)
    }

    @Test
    fun `원형 슬라이더는 끄는 중에 비활성이 되어도 끝을 알린다`() {
        var enabled by mutableStateOf(true)
        var value by mutableStateOf(0f)
        var finished = 0
        compose.setContent {
            KCircularSlider(
                value,
                { value = it },
                "Level",
                Modifier.size(200.dp).testTag("dial"),
                enabled = enabled,
                onValueChangeFinished = { finished++ },
            )
        }
        compose.onNodeWithTag("dial").performTouchInput {
            down(Offset(centerX, 12.dp.toPx()))
            moveBy(Offset(20f, 2f))
            moveBy(Offset(20f, 4f))
        }
        compose.waitForIdle()
        enabled = false
        compose.waitForIdle()
        assertThat(finished).isEqualTo(1)
    }

    @Test
    fun `투명도 슬라이더는 터치가 취소돼도 끝을 알린다`() {
        var finished = 0
        compose.setContent { ColorAlphaSlider(Color.Red, {}, { finished++ }, Modifier.width(300.dp).testTag("alpha")) }
        compose.onNodeWithTag("alpha").performTouchInput {
            down(Offset(width * 0.5f, centerY))
            repeat(4) { moveBy(Offset(20f, 0f)) }
            cancel()
        }
        compose.waitForIdle()
        assertThat(finished).isEqualTo(1)
    }

    @Test
    fun `서명란은 그리는 중에 굵기가 바뀌어도 그리던 획을 남긴다`() {
        var width by mutableStateOf(3.dp)
        lateinit var state: SignaturePadState
        compose.setContent {
            state = rememberSignaturePadState()
            KSignaturePad(Modifier.size(300.dp, 200.dp).testTag("pad"), state, strokeWidth = width, showControls = false)
        }
        compose.onNodeWithTag("pad").performTouchInput {
            down(center)
            repeat(4) { moveBy(Offset(15f, 5f)) }
        }
        compose.waitForIdle()
        width = 5.dp
        compose.waitForIdle()
        assertThat(state.isEmpty).isFalse()
    }

    @Test
    fun `시트를 안쪽 목록으로 던져 닫으면 지금의 onDismissRequest를 부른다`() {
        var useNew by mutableStateOf(false)
        val calls = mutableListOf<String>()
        compose.setContent {
            KineticaScaffold(Modifier.fillMaxSize()) {
                val dismiss: () -> Unit = if (useNew) {
                    { calls += "new" }
                } else {
                    { calls += "old" }
                }
                KSheet(true, dismiss) {
                    Column(Modifier.fillMaxWidth().height(300.dp).testTag("list").verticalScroll(rememberScrollState())) {
                        repeat(30) { BasicText("줄 $it", Modifier.height(40.dp)) }
                    }
                }
            }
        }
        compose.waitForIdle()
        useNew = true
        compose.waitForIdle()
        compose.onNodeWithTag("list").performTouchInput { swipeDown(top + 10f, bottom - 10f, durationMillis = 80) }
        compose.waitForIdle()
        assertThat(calls).isNotEmpty()
        assertThat(calls.toSet()).containsExactly("new")
    }

    @Test
    fun `코드 입력란은 다른 숫자 체계를 ASCII로 바꾸고 이름을 입력란 글자로 내보낸다`() {
        assertThat(asciiDigits("١٢٣")).isEqualTo("123")
        assertThat(asciiDigits("１２a３")).isEqualTo("123")
        assertThat(acceptCode("", "٤٥٦", 6)).isEqualTo("456")

        var code by mutableStateOf("")
        compose.setContent { KCodeInput(code, { code = it }, Modifier.testTag("code"), length = 4) }
        compose.onNodeWithTag("code").performTextInput("١٢٣٤")
        compose.waitForIdle()
        assertThat(code).isEqualTo("1234")
        val node = compose.onNode(hasSetTextAction()).fetchSemanticsNode()
        assertThat(node.config.getOrNull(SemanticsProperties.ContentDescription)).isNull()
        assertThat(node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }).containsExactly("Verification code")
    }

    @Test
    fun `움직임 줄이기는 앱을 쓰는 중에 애니메이션 삭제 설정을 바꾸면 바로 따라간다`() {
        val resolver = ApplicationProvider.getApplicationContext<Context>().contentResolver
        val scale = Settings.Global.ANIMATOR_DURATION_SCALE
        Settings.Global.putFloat(resolver, scale, 1f)
        try {
            compose.setContent { BasicText(if (isReducedMotion()) "reduced" else "normal") }
            compose.onNodeWithText("normal").assertExists()
            Settings.Global.putFloat(resolver, scale, 0f)
            resolver.notifyChange(Settings.Global.getUriFor(scale), null)
            compose.waitForIdle()
            compose.onNodeWithText("reduced").assertExists()
        } finally {
            Settings.Global.putFloat(resolver, scale, 1f)
        }
    }

    @Test
    fun `달력은 범위 시작이 바뀌어도 보던 달을 유지한다`() {
        val end = LocalDate.of(2027, 12, 31)
        var liveStart by mutableStateOf(LocalDate.of(2026, 1, 1))
        lateinit var state: KCalendarState
        val restore = StateRestorationTester(compose)
        restore.setContent {
            state = rememberKCalendarState(YearMonth.of(2026, 7), liveStart..end)
            KCalendar(state, KCalendarSelection.Single(), {})
        }
        assertThat(state.currentMonth).isEqualTo(YearMonth.of(2026, 7))
        // LocalDate.now()로 범위를 만드는 호스트에서 복원할 때 시작 달이 달라진 경우
        liveStart = LocalDate.of(2026, 3, 1)
        restore.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertThat(state.currentMonth).isEqualTo(YearMonth.of(2026, 7))
        // 화면을 보는 중에 범위가 바뀐 경우
        liveStart = LocalDate.of(2026, 5, 1)
        compose.waitForIdle()
        assertThat(state.currentMonth).isEqualTo(YearMonth.of(2026, 7))
    }

    @Test
    fun `복사 버튼은 복사됨을 알리는 동안 역할을 빼고 다시 누르면 표시 시간을 처음부터 센다`() {
        compose.mainClock.autoAdvance = false
        compose.setContent { KCopyButton("abc", holdMs = 1_600L) }
        compose.onNodeWithContentDescription("Copy")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithContentDescription("Copied")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
        compose.mainClock.advanceTimeBy(1_200)
        compose.onNodeWithContentDescription("Copied").performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithContentDescription("Copied").assertExists()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Copy").assertExists()
    }

    @Test
    fun `세그먼트 컨트롤은 고른 칸이 범위 밖이면 인디케이터를 그리지 않는다`() {
        var selected by mutableIntStateOf(-1)
        compose.setContent { KSegmentedControl(listOf("A", "B"), selected, {}, Modifier.width(200.dp).testTag("segments")) }
        compose.waitForIdle()
        val none = pixels("segments")
        selected = 0
        compose.waitForIdle()
        selected = -1
        compose.waitForIdle()
        assertSameImage(none, pixels("segments"))
    }

    @Test
    fun `탭 바는 고른 탭이 범위 밖이면 인디케이터를 막대 밖으로 옮기지 않는다`() {
        var selected by mutableIntStateOf(0)
        compose.setContent { KTabBar(listOf(KTab("A"), KTab("B"), KTab("C")), selected, {}, Modifier.testTag("bar")) }
        compose.waitForIdle()
        // 첫 탭 시작 쪽 바깥, 바 안쪽 여백에 해당하는 세로 줄. 인디케이터를 -1번 칸으로 옮기면 여기에 그려진다.
        fun strip(): List<Color> {
            val image = pixels("bar")
            val x = with(compose.density) { (20.dp + 3.dp).roundToPx() }
            return (image.height / 3 until image.height * 2 / 3).map { image[x, it] }
        }
        val before = strip()
        selected = -1
        compose.waitForIdle()
        assertThat(strip()).isEqualTo(before)
    }

    @Test
    fun `날짜 휠과 시간 휠은 같은 숫자 체계를 쓴다`() {
        val locale = Locale.forLanguageTag("ar-EG")
        val date = DateLabels(locale)
        val time = TimeLabels(locale, is24Hour = true)
        assertThat(date.day(5).last()).isEqualTo(time.minutes[5].last())
        val english = DateLabels(Locale.US)
        assertThat(english.day(5)).isEqualTo("5")
    }
}

package com.naury.kinetica.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Locale
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 사진 고르기 부품: 썸네일 칸, 날짜 묶음 격자와 끌어 고르기, 필름 줄, 선택 상태. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ko-w400dp-h800dp-mdpi")
class KMediaPickerTest {
    @get:Rule
    val compose = createComposeRule()

    private val zone = ZoneOffset.UTC

    private fun SemanticsNodeInteraction.state(): String? = fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)

    private fun SemanticsNodeInteraction.description(): String? =
        fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()

    @Test
    fun `칸은 체크박스로 이름 뒤에 동영상 길이와 즐겨찾기를, 상태로 고른 순서를 읽는다`() {
        var clicks = 0
        compose.setContent {
            KineticaTheme {
                KMediaGridCell(
                    onClick = { clicks++ },
                    contentDescription = "바다 사진",
                    modifier = Modifier.size(120.dp).testTag("cell"),
                    selected = true,
                    order = 2,
                    durationMillis = 65_000L,
                    favorite = true,
                    blurred = true,
                ) { Box(Modifier.fillMaxSize().background(Color.Blue)) }
            }
        }
        val cell = compose.onNodeWithTag("cell")
        assertThat(cell.description()).isEqualTo("바다 사진, 동영상, 1분 5초, 즐겨찾기, 가려진 내용")
        assertThat(cell.state()).isEqualTo("선택됨, 2번째")
        val config = cell.fetchSemanticsNode().config
        assertThat(config.getOrNull(SemanticsProperties.ToggleableState)).isEqualTo(ToggleableState.On)
        assertThat(config.getOrNull(SemanticsProperties.Role)).isEqualTo(Role.Checkbox)
        cell.performClick()
        assertThat(clicks).isEqualTo(1)
    }

    @Test
    fun `막힌 칸은 까닭을 읽고 누르면 onClick 대신 onBlockedClick을 부르며 고른 칸은 막지 않는다`() {
        var clicks = 0
        var blockedClicks = 0
        var selected by mutableStateOf(false)
        compose.setContent {
            KineticaTheme {
                KMediaGridCell(
                    onClick = { clicks++ },
                    contentDescription = "사진",
                    modifier = Modifier.size(120.dp).testTag("cell"),
                    selected = selected,
                    blockedReason = "10장까지 고를 수 있어요",
                    onBlockedClick = { blockedClicks++ },
                ) { }
            }
        }
        val cell = compose.onNodeWithTag("cell")
        assertThat(cell.state()).isEqualTo("선택 안 됨, 10장까지 고를 수 있어요")
        cell.performClick()
        assertThat(clicks).isEqualTo(0)
        assertThat(blockedClicks).isEqualTo(1)
        selected = true
        compose.waitForIdle()
        assertThat(cell.state()).isEqualTo("선택됨")
        cell.performClick()
        assertThat(clicks).isEqualTo(1)
    }

    @Test
    fun `누를 곳이 없는 막힌 칸은 사용할 수 없음으로 읽고 고르기 화면이 아니면 버튼이다`() {
        compose.setContent {
            KineticaTheme {
                androidx.compose.foundation.layout.Column {
                    KMediaGridCell({}, "막힘", Modifier.size(100.dp).testTag("blocked"), blockedReason = "지원하지 않는 형식") { }
                    KMediaGridCell({}, "보기", Modifier.size(100.dp).testTag("browse"), selectionMode = false, typeLabel = "GIF") { }
                }
            }
        }
        val blocked = compose.onNodeWithTag("blocked").fetchSemanticsNode().config
        assertThat(blocked.contains(SemanticsProperties.Disabled)).isTrue()
        val browse = compose.onNodeWithTag("browse")
        assertThat(browse.description()).isEqualTo("보기, GIF")
        assertThat(browse.state()).isNull()
        val config = browse.fetchSemanticsNode().config
        assertThat(config.getOrNull(SemanticsProperties.Role)).isEqualTo(Role.Button)
        assertThat(config.getOrNull(SemanticsProperties.ToggleableState)).isNull()
    }

    @Test
    fun `동영상 길이는 한 시간 미만이면 분과 초, 넘으면 시까지 쓴다`() {
        assertThat(formatClock(65_000L)).isEqualTo("1:05")
        assertThat(formatClock(3_723_000L)).isEqualTo("1:02:03")
        assertThat(formatClock(-5L)).isEqualTo("0:00")
    }

    @Test
    fun `선택 상태는 고른 순서를 지키고 다 채우면 더 고르지 않으며 푼 뒤 번호를 당긴다`() {
        val state = KMediaSelectionState<String>(limit = 2, initial = listOf("a", "a", "b", "c"))
        assertThat(state.keys).containsExactly("a", "b").inOrder()
        assertThat(state.isFull).isTrue()
        assertThat(state.toggle("c")).isFalse()
        assertThat(state.isSelected("c")).isFalse()
        assertThat(state.toggle("a")).isTrue()
        assertThat(state.orderOf("b")).isEqualTo(1)
        assertThat(state.setSelected("c", true)).isTrue()
        assertThat(state.orderOf("c")).isEqualTo(2)
        state.clear()
        assertThat(state.count).isEqualTo(0)
    }

    @Test
    fun `열 수는 폭에 맞추고 최소와 최대 사이로 자른다`() {
        assertThat(mediaColumns(360, 96, 2, 3, 8)).isEqualTo(3)
        assertThat(mediaColumns(600, 96, 2, 3, 8)).isEqualTo(6)
        assertThat(mediaColumns(1280, 96, 2, 3, 8)).isEqualTo(8)
        assertThat(mediaColumns(200, 96, 2, 3, 8)).isEqualTo(3)
    }

    @Test
    fun `날짜 묶음은 처음 나온 순서로 나누고 머리글은 오늘, 어제, 날짜를 쓴다`() {
        fun at(day: LocalDate, hour: Int) = LocalDateTime.of(day, java.time.LocalTime.of(hour, 0)).toInstant(zone).toEpochMilli()
        val today = LocalDate.of(2026, 11, 30)
        val items = listOf(at(today, 9), at(today.minusDays(1), 20), at(today, 7), at(LocalDate.of(2025, 3, 2), 12))
        val days = KMediaSection.byDay(items, zone) { it }
        assertThat(days.map { it.key }).containsExactly("day-2026-11-30", "day-2026-11-29", "day-2025-03-02").inOrder()
        assertThat(days[0].items).hasSize(2)
        val months = KMediaSection.byMonth(items, zone) { it }
        assertThat(months.map { it.key }).containsExactly("month-2026-11", "month-2025-03").inOrder()

        val now = at(today, 12)
        val ko = Locale.KOREA
        fun title(millis: Long, unit: KMediaDateUnit) = mediaDateTitle(millis, unit, now, zone, ko, "오늘", "어제")
        assertThat(title(items[0], KMediaDateUnit.Day)).isEqualTo("오늘")
        assertThat(title(items[1], KMediaDateUnit.Day)).isEqualTo("어제")
        val sameYear = title(at(LocalDate.of(2026, 11, 28), 12), KMediaDateUnit.Day)
        assertThat(sameYear).contains("11월 28일")
        assertThat(sameYear).doesNotContain("2026")
        assertThat(title(items[3], KMediaDateUnit.Day)).contains("2025")
        assertThat(title(items[0], KMediaDateUnit.Month)).contains("11월")
        // 대만 중국어처럼 ICU가 'B'를 내는 언어에서도 예외 없이 만든다.
        assertThat(mediaDateTitle(items[3], KMediaDateUnit.Day, now, zone, Locale.TAIWAN, "今天", "昨天")).contains("2025")
    }

    private fun photoSections(): List<KMediaSection<Int>> = listOf(
        KMediaSection("a", (0 until 9).toList(), title = "첫 묶음"),
        KMediaSection("b", (9 until 30).toList(), title = "둘째 묶음"),
    )

    private fun setGrid(
        selected: MutableList<Int>,
        state: LazyGridState,
        direction: LayoutDirection = LayoutDirection.Ltr,
        padding: PaddingValues = PaddingValues(0.dp),
    ) {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                KineticaTheme {
                    KMediaGrid(
                        photoSections(),
                        key = { it },
                        modifier = Modifier.fillMaxWidth().size(400.dp, 600.dp).testTag("grid"),
                        state = state,
                        contentPadding = padding,
                        isSelected = { it in selected },
                        onSelectedChange = { item, on -> if (on) selected += item else selected -= item },
                    ) { item ->
                        KMediaGridCell(
                            { if (!selected.remove(item)) selected += item },
                            "사진 $item",
                            Modifier.testTag("c$item"),
                            selected = item in selected,
                            order = selected.indexOf(item).takeIf { it >= 0 }?.plus(1),
                        ) { }
                    }
                }
            }
        }
    }

    private fun center(tag: String): Offset {
        val grid = compose.onNodeWithTag("grid").fetchSemanticsNode().boundsInRoot
        val cell = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        return cell.center - grid.topLeft
    }

    @Test
    fun `길게 누른 채 끌면 범위를 끄는 순서대로 고르고 되돌아오면 지나친 칸을 원래대로 돌린다`() {
        val selected = androidx.compose.runtime.mutableStateListOf(1)
        setGrid(selected, LazyGridState())
        val start = center("c0")
        val far = center("c4")
        val back = center("c2")
        compose.onNodeWithTag("grid").performTouchInput {
            down(start)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveTo(far)
        }
        assertThat(selected).containsExactly(1, 0, 2, 3, 4).inOrder()
        compose.onNodeWithTag("grid").performTouchInput {
            moveTo(back)
            up()
        }
        assertThat(selected).containsExactly(1, 0, 2).inOrder()
    }

    @Test
    fun `이미 고른 칸에서 시작하면 범위를 풀고, 오른쪽에서 왼쪽으로 놓아도 손가락 아래 칸을 맞힌다`() {
        val selected = androidx.compose.runtime.mutableStateListOf(0, 1, 2, 3)
        setGrid(selected, LazyGridState(), LayoutDirection.Rtl, PaddingValues(start = 12.dp, top = 40.dp))
        val start = center("c0")
        val end = center("c2")
        assertThat(start.x).isGreaterThan(end.x)
        compose.onNodeWithTag("grid").performTouchInput {
            down(start)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveTo(end)
            up()
        }
        assertThat(selected).containsExactly(3)
    }

    @Test
    fun `길게 누르기 전에 움직이면 고르지 않고 짧게 누르면 칸을 누른다`() {
        val selected = androidx.compose.runtime.mutableStateListOf<Int>()
        setGrid(selected, LazyGridState())
        compose.onNodeWithTag("c5").performClick()
        assertThat(selected).containsExactly(5)
        val start = center("c7")
        compose.onNodeWithTag("grid").performTouchInput {
            down(start)
            moveTo(start + Offset(0f, -120f))
            up()
        }
        assertThat(selected).containsExactly(5)
    }

    @Test
    fun `머리글은 제목으로 읽히고 모두 선택 표시로 묶음 전체를 고르고 푼다`() {
        val selected = androidx.compose.runtime.mutableStateListOf(0)
        setGrid(selected, LazyGridState())
        val headerNode = compose.onNodeWithText("첫 묶음").fetchSemanticsNode()
        assertThat(headerNode.config.contains(SemanticsProperties.Heading)).isTrue()
        val all = compose.onNode(androidx.compose.ui.test.hasContentDescription("첫 묶음 모두 선택"))
        all.performClick()
        assertThat(selected).containsExactly(0, 1, 2, 3, 4, 5, 6, 7, 8).inOrder()
        all.performClick()
        assertThat(selected).isEmpty()
    }

    @Test
    fun `스크롤해도 지금 묶음의 머리글이 위에 붙어 있다`() {
        val state = LazyGridState()
        setGrid(mutableListOf(), state)
        compose.runOnIdle { kotlinx.coroutines.runBlocking { state.scrollToItem(20) } }
        compose.onNodeWithText("둘째 묶음").assertIsDisplayed()
        assertThat(state.firstVisibleItemIndex).isGreaterThan(10)
    }

    @Test
    @Config(qualifiers = "ko-w900dp-h800dp-mdpi")
    fun `넓은 화면에서는 열을 늘린다`() {
        val state = LazyGridState()
        compose.setContent {
            KineticaTheme {
                KMediaGrid(photoSections(), key = { it }, modifier = Modifier.fillMaxSize(), state = state) { item ->
                    KMediaGridCell({}, "사진 $item", selectionMode = false) { }
                }
            }
        }
        compose.runOnIdle {
            val columns = state.layoutInfo.visibleItemsInfo.filter { it.contentType == MEDIA_CELL_TYPE }.maxOf { it.column } + 1
            assertThat(columns).isEqualTo(8)
        }
    }

    @Test
    fun `필름 줄은 위치와 지금 보는 항목, 고른 순서를 읽고 누르면 그 항목을 알린다`() {
        var current by mutableIntStateOf(2)
        var clicked = -1
        val list = LazyListState()
        compose.setContent {
            KineticaTheme {
                KFilmStrip(
                    count = 12,
                    currentIndex = current,
                    onIndexClick = { clicked = it },
                    modifier = Modifier.fillMaxWidth().testTag("strip"),
                    state = list,
                    contentDescription = { "사진 ${it + 1}" },
                    selectionOrder = { if (it == 2) 2 else null },
                ) { Box(Modifier.fillMaxSize().testTag("f$it")) }
            }
        }
        val third = compose.onNode(androidx.compose.ui.test.hasContentDescription("사진 3"))
        assertThat(third.state()).isEqualTo("12개 중 3번째, 지금 보는 항목, 선택됨, 2번째")
        val second = compose.onNode(androidx.compose.ui.test.hasContentDescription("사진 2"))
        assertThat(second.state()).isEqualTo("12개 중 2번째")
        second.performClick()
        assertThat(clicked).isEqualTo(1)
        current = 11
        compose.waitForIdle()
        compose.onNode(androidx.compose.ui.test.hasContentDescription("사진 12")).assertIsDisplayed()
        assertThat(list.firstVisibleItemIndex).isGreaterThan(0)
    }

    @Test
    fun `선택 상태는 화면을 다시 만들어도 고른 순서를 되살린다`() {
        val restore = androidx.compose.ui.test.junit4.StateRestorationTester(compose)
        var state: KMediaSelectionState<Int>? = null
        restore.setContent { state = rememberKMediaSelectionState(limit = 3) }
        state!!.toggle(7)
        state!!.toggle(2)

        state = null
        restore.emulateSavedInstanceStateRestore()

        assertThat(state?.keys).containsExactly(7, 2).inOrder()
        assertThat(state?.limit).isEqualTo(3)
    }

    @Test
    fun `저장할 수 없는 키면 선택 상태를 저장하지 않는다`() {
        val restore = androidx.compose.ui.test.junit4.StateRestorationTester(compose)
        var state: KMediaSelectionState<Any>? = null
        restore.setContent { state = rememberKMediaSelectionState() }
        state!!.toggle(object {})

        state = null
        restore.emulateSavedInstanceStateRestore()

        assertThat(state?.keys).isEmpty()
    }
}

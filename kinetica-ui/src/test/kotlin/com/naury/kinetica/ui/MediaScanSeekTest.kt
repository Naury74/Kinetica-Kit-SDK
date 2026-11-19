package com.naury.kinetica.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import java.util.Locale
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 문서 스캐너 덮개, 꼭짓점 편집기, 탐색 막대. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MediaScanSeekTest {
    @get:Rule
    val compose = createComposeRule()

    private val quad = KQuad(Offset(0.1f, 0.1f), Offset(0.9f, 0.15f), Offset(0.85f, 0.9f), Offset(0.12f, 0.85f))

    @Test
    fun `카메라 프레임은 Fit이면 덮개 안에, Fill이면 덮개를 덮게 맞춘다`() {
        val view = Size(300f, 600f)
        val fit = scannerContentRect(view, 3f / 4f, KScannerScale.Fit)
        assertThat(fit).isEqualTo(Rect(0f, 100f, 300f, 500f))
        val fill = scannerContentRect(view, 3f / 4f, KScannerScale.Fill)
        assertThat(fill).isEqualTo(Rect(-75f, 0f, 375f, 600f))
        assertThat(mapNormalized(Offset(0.5f, 0.5f), fill)).isEqualTo(Offset(150f, 300f))
        assertThat(scannerContentRect(view, Float.NaN, KScannerScale.Fill)).isEqualTo(Rect(0f, 0f, 300f, 600f))
    }

    @Test
    fun `꼭짓점은 지수적으로 따라가다 가까우면 붙고 보간 0이면 바로 옮긴다`() {
        val from = KQuad.Full
        assertThat(followQuad(from, quad, 16f, 0)).isEqualTo(quad)
        val step = followQuad(from, quad, 16f, 80)
        val moved = (step.topLeft - from.topLeft).getDistance()
        val total = (quad.topLeft - from.topLeft).getDistance()
        assertThat(moved).isGreaterThan(0f)
        assertThat(moved).isLessThan(total)
        val late = followQuad(from, quad, 80f, 80)
        assertThat((late.topLeft - quad.topLeft).getDistance()).isLessThan(total * 0.06f)
        assertThat(followQuad(late, quad, 400f, 80)).isEqualTo(quad)
    }

    @Test
    fun `볼록한 사각형만 볼록으로 본다`() {
        assertThat(KQuad.Full.isConvex).isTrue()
        assertThat(quad.isConvex).isTrue()
        val crossed = KQuad(Offset(0f, 0f), Offset(1f, 1f), Offset(1f, 0f), Offset(0f, 1f))
        assertThat(crossed.isConvex).isFalse()
        assertThat(KQuad.Full.withCorner(2, Offset(0.2f, 0.2f)).isConvex).isFalse()
    }

    @Test
    fun `덮개는 TalkBack에서 숨고 터치를 아래로 넘긴다`() {
        var clicks = 0
        var shown by mutableStateOf<KQuad?>(quad)
        var locked by mutableStateOf(false)
        compose.setContent {
            Box(Modifier.size(200.dp).testTag("under").clickable { clicks++ }) {
                KScannerOverlay(shown, 3f / 4f, Modifier.size(200.dp).testTag("overlay"), locked = locked, progress = 0.5f, guide = true)
            }
        }
        val overlay = compose.onNodeWithTag("overlay", useUnmergedTree = true).fetchSemanticsNode()
        assertThat(overlay.config.getOrNull(SemanticsProperties.ContentDescription)).isNull()
        assertThat(overlay.children).isEmpty()
        compose.onNodeWithTag("under").performClick()
        assertThat(clicks).isEqualTo(1)
        locked = true
        compose.waitForIdle()
        shown = null
        compose.waitForIdle()
    }

    @Test
    fun `꼭짓점 편집기는 꼭짓점마다 이름과 옮기기 동작이 있고 꼬이는 이동은 받지 않는다`() {
        var current by mutableStateOf(quad)
        var finished = 0
        compose.setContent {
            KQuadEditor(ColorPainter(Color.Gray), current, { current = it }, Modifier.size(300.dp), onQuadChangeFinished = { finished++ })
        }
        val corner = compose.onNodeWithContentDescription("Top left corner")
        val actions = corner.fetchSemanticsNode().config[SemanticsActions.CustomActions].associateBy { it.label }
        compose.runOnIdle { actions.getValue("Move right").action() }
        assertThat(current.topLeft.x).isWithin(1e-4f).of(0.11f)
        assertThat(finished).isEqualTo(1)
        corner.requestFocus()
        corner.performKeyInput { pressKey(Key.DirectionDown) }
        assertThat(current.topLeft.y).isWithin(1e-4f).of(0.11f)
        val before = current
        current = KQuad(Offset(0.5f, 0.5f), Offset(0.51f, 0.5f), Offset(0.51f, 0.51f), Offset(0.5f, 0.51f))
        compose.waitForIdle()
        val bottomRight = compose.onNodeWithContentDescription("Bottom right corner")
        val moveLeft = bottomRight.fetchSemanticsNode().config[SemanticsActions.CustomActions].first { it.label == "Move left" }
        compose.runOnIdle { moveLeft.action() }
        assertThat(current.bottomRight).isEqualTo(Offset(0.51f, 0.51f))
        assertThat(before).isNotEqualTo(current)
    }

    @Test
    fun `꼭짓점을 끌면 따라오고 이미지 밖으로는 나가지 않는다`() {
        var current by mutableStateOf(quad)
        compose.setContent {
            KQuadEditor(ColorPainter(Color.Gray), current, { current = it }, Modifier.size(300.dp).testTag("editor"), contentPadding = 0.dp)
        }
        val density = compose.density.density
        compose.onNodeWithTag("editor").performTouchInput {
            down(Offset(30f, 30f) * density)
            moveBy(Offset(-80f, -80f) * density)
            up()
        }
        compose.waitForIdle()
        assertThat(current.topLeft).isEqualTo(Offset(0f, 0f))
    }

    @Test
    fun `시계 글자와 읽는 시간`() {
        assertThat(formatClock(0)).isEqualTo("0:00")
        assertThat(formatClock(65_000)).isEqualTo("1:05")
        assertThat(formatClock(3_723_000)).isEqualTo("1:02:03")
        assertThat(formatClock(-5)).isEqualTo("0:00")
        assertThat(spokenDuration(80_000, Locale.KOREAN)).isEqualTo("1분 20초")
        assertThat(spokenDuration(0, Locale.KOREAN)).isEqualTo("0초")
        assertThat(spokenDuration(3_600_000, Locale.ENGLISH)).isEqualTo("1 hour")
    }

    @Test
    fun `구간 경계는 막대 안쪽만 고르고 지금 구간을 찾는다`() {
        val chapters = listOf(KSeekChapter(0, "처음"), KSeekChapter(60_000, "중간"), KSeekChapter(30_000, "둘째"), KSeekChapter(200_000))
        assertThat(seekMarks(chapters, 180_000)).containsExactly(30_000L, 60_000L).inOrder()
        assertThat(chapterAt(chapters, 45_000)?.title).isEqualTo("둘째")
        assertThat(KSeekChapter.starts(listOf(1L, 2L))).containsExactly(KSeekChapter(1L), KSeekChapter(2L)).inOrder()
    }

    private val events = mutableListOf<String>()

    private fun setSeek(
        start: Long = 80_000,
        duration: Long = 180_000,
        chapters: List<KSeekChapter> = emptyList(),
        direction: LayoutDirection = LayoutDirection.Ltr,
        thumbnail: Boolean = false,
    ): () -> Long {
        var position by mutableLongStateOf(start)
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction, LocalKineticaReducedMotion provides true) {
                KSeekBar(
                    position,
                    duration,
                    {
                        position = it
                        events += "change"
                    },
                    Modifier.fillMaxWidth().testTag("seek"),
                    onSeekStart = { events += "start" },
                    onValueChangeFinished = { events += "finish" },
                    chapters = chapters,
                    thumbnail = if (thumbnail) ({ Box(Modifier.size(40.dp).testTag("thumb")) }) else null,
                )
            }
        }
        return { position }
    }

    private fun bar() = compose.onNodeWithContentDescription("Playback position")

    @Test
    fun `TalkBack은 진행 범위와 시간을 읽고 값을 바꾸면 시작, 변경, 끝을 한 번씩 알린다`() {
        val position = setSeek()
        val config = bar().fetchSemanticsNode().config
        val range = config[SemanticsProperties.ProgressBarRangeInfo]
        assertThat(range.current).isEqualTo(80_000f)
        assertThat(range.range.endInclusive).isEqualTo(180_000f)
        assertThat(config[SemanticsProperties.StateDescription]).isEqualTo("1 minute, 20 seconds of 3 minutes")
        bar().performSemanticsAction(SemanticsActions.SetProgress) { it(120_000f) }
        assertThat(position()).isEqualTo(120_000L)
        assertThat(events).containsExactly("start", "change", "finish").inOrder()
    }

    @Test
    fun `방향키는 5초씩 옮기고 RTL에서는 왼쪽이 앞이다`() {
        val position = setSeek()
        bar().requestFocus()
        bar().performKeyInput { pressKey(Key.DirectionRight) }
        assertThat(position()).isEqualTo(85_000L)
        bar().performKeyInput { pressKey(Key.MoveEnd) }
        assertThat(position()).isEqualTo(180_000L)
    }

    @Test
    fun `RTL에서는 왼쪽 방향키가 앞으로 간다`() {
        val position = setSeek(direction = LayoutDirection.Rtl)
        bar().requestFocus()
        bar().performKeyInput { pressKey(Key.DirectionLeft) }
        assertThat(position()).isEqualTo(85_000L)
    }

    @Test
    fun `끌면 시작과 끝은 한 번, 변경은 여러 번 알리고 끄는 동안만 미리 보기가 뜬다`() {
        val position = setSeek(start = 0, thumbnail = true)
        compose.onNodeWithTag("seek").performTouchInput {
            down(Offset(width * 0.2f, height / 4f))
            moveBy(Offset(width * 0.1f, 0f))
            moveBy(Offset(width * 0.2f, 0f))
        }
        compose.waitForIdle()
        compose.onAllNodesWithTag("thumb", useUnmergedTree = true).fetchSemanticsNodes().let { assertThat(it).hasSize(1) }
        compose.onNodeWithTag("seek").performTouchInput { up() }
        compose.waitForIdle()
        assertThat(compose.onAllNodesWithTag("thumb", useUnmergedTree = true).fetchSemanticsNodes()).isEmpty()
        assertThat(events.first()).isEqualTo("start")
        assertThat(events.last()).isEqualTo("finish")
        assertThat(events.count { it == "start" }).isEqualTo(1)
        assertThat(events.count { it == "change" }).isAtLeast(2)
        assertThat(position()).isGreaterThan(70_000L)
        assertThat(position()).isLessThan(110_000L)
    }

    @Test
    fun `탭하면 그 위치로 간다`() {
        val position = setSeek(start = 0)
        compose.onNodeWithTag("seek").performTouchInput { click(Offset(width / 2f, height / 4f)) }
        compose.waitForIdle()
        assertThat(position()).isWithin(2_000L).of(90_000L)
        assertThat(events).containsExactly("start", "change", "finish").inOrder()
    }

    @Test
    fun `구간이 있으면 이전, 다음 구간 동작으로 옮긴다`() {
        val position = setSeek(chapters = KSeekChapter.starts(listOf(0, 60_000, 120_000)))
        val actions = bar().fetchSemanticsNode().config[SemanticsActions.CustomActions].associateBy { it.label }
        compose.runOnIdle { actions.getValue("Next chapter").action() }
        assertThat(position()).isEqualTo(120_000L)
        compose.runOnIdle { actions.getValue("Previous chapter").action() }
        assertThat(position()).isEqualTo(60_000L)
    }

    @Test
    fun `길이를 모르면 입력을 받지 않는다`() {
        setSeek(duration = 0)
        val config = bar().fetchSemanticsNode().config
        assertThat(config.contains(SemanticsProperties.Disabled)).isTrue()
    }

    @Test
    fun `상태 글자는 호스트가 바꿀 수 있다`() {
        compose.setContent {
            val pos = remember { 5_000L }
            KSeekBar(pos, 10_000, {}, stateDescription = { p, d -> "${p / 1000} of ${d / 1000}" })
        }
        assertThat(bar().fetchSemanticsNode().config[SemanticsProperties.StateDescription]).isEqualTo("5 of 10")
    }
}

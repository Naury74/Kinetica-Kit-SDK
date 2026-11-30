package com.naury.kinetica.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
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
class CaptureButtonsTest {
    @get:Rule
    val compose = createComposeRule()

    private var now = 10_000L
    private val events = mutableListOf<String>()

    private fun stateOf(tag: String): String? =
        compose.onNodeWithTag(tag).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)

    @Test
    fun `셔터는 이름을 바꿀 수 있고 누르면 onClick을 부른다`() {
        var phase by mutableStateOf(KShutterPhase.Idle)
        compose.setContent {
            KShutterButton({ events += "shot" }, Modifier.testTag("shutter"), phase = phase, label = "스캔")
        }
        compose.onNodeWithContentDescription("스캔").performClick()
        assertThat(events).containsExactly("shot")

        phase = KShutterPhase.Capturing
        compose.waitForIdle()
        val capturing = compose.onNodeWithTag("shutter").fetchSemanticsNode().config
        assertThat(capturing.contains(SemanticsActions.OnClick)).isFalse()
        assertThat(capturing[SemanticsProperties.StateDescription]).isEqualTo("Capturing")

        phase = KShutterPhase.Disabled
        compose.waitForIdle()
        val disabled = compose.onNodeWithTag("shutter").fetchSemanticsNode().config
        assertThat(disabled.contains(SemanticsProperties.Disabled)).isTrue()
        compose.onNodeWithTag("shutter").performTouchInput { click() }
        compose.waitForIdle()
        assertThat(events).containsExactly("shot")
    }

    @Test
    fun `처리 중에는 누를 수 없고 처리 중으로 읽으며 상태 문구는 바꿀 수 있다`() {
        var phase by mutableStateOf(KShutterPhase.Processing)
        var described by mutableStateOf<String?>(null)
        compose.setContent {
            KShutterButton({ events += "shot" }, Modifier.testTag("shutter"), phase = phase, stateDescription = described)
        }
        val processing = compose.onNodeWithTag("shutter").fetchSemanticsNode().config
        assertThat(processing.contains(SemanticsActions.OnClick)).isFalse()
        assertThat(processing[SemanticsProperties.StateDescription]).isEqualTo("Processing")
        compose.onNodeWithTag("shutter").performTouchInput { click() }
        compose.waitForIdle()
        assertThat(events).isEmpty()

        described = "Flattening page"
        compose.waitForIdle()
        assertThat(stateOf("shutter")).isEqualTo("Flattening page")

        phase = KShutterPhase.Capturing
        compose.waitForIdle()
        assertThat(stateOf("shutter")).isEqualTo("Flattening page")

        phase = KShutterPhase.Idle
        described = null
        compose.waitForIdle()
        assertThat(stateOf("shutter")).isNull()
        compose.onNodeWithTag("shutter").performClick()
        assertThat(events).containsExactly("shot")
    }

    @Test
    fun `카운트다운 도우미는 남은 초를 알리고 다 되면 한 번 끝 콜백을 부른다`() {
        lateinit var countdown: KShutterCountdownState
        compose.mainClock.autoAdvance = false
        compose.setContent {
            countdown = rememberKShutterCountdown { events += "finish" }
            KShutterButton(
                { events += "shot" },
                Modifier.testTag("shutter"),
                phase = if (countdown.isRunning) KShutterPhase.Countdown else KShutterPhase.Idle,
                progress = countdown::progress,
                remainingMillis = countdown::remainingMillis,
            )
        }
        compose.runOnIdle { countdown.start(3_000L) }
        compose.mainClock.advanceTimeBy(50)
        compose.onNodeWithTag("shutter")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Auto capture in 3 seconds"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))

        compose.mainClock.advanceTimeBy(1_200)
        assertThat(stateOf("shutter")).isEqualTo("Auto capture in 2 seconds")
        assertThat(countdown.progress()).isWithin(0.05f).of(0.4f)

        compose.mainClock.advanceTimeBy(1_000)
        assertThat(stateOf("shutter")).isEqualTo("Auto capture in 1 second")

        compose.mainClock.advanceTimeBy(1_000)
        assertThat(events).containsExactly("finish")
        assertThat(countdown.isRunning).isFalse()
        assertThat(stateOf("shutter")).isNull()
        compose.mainClock.advanceTimeBy(2_000)
        assertThat(events).containsExactly("finish")

        // 멈추면 끝 콜백을 부르지 않는다.
        compose.runOnIdle { countdown.start(1_000L) }
        compose.mainClock.advanceTimeBy(300)
        compose.runOnIdle { countdown.cancel() }
        compose.mainClock.advanceTimeBy(2_000)
        assertThat(events).containsExactly("finish")
    }

    @Test
    fun `남은 시간이 없으면 25퍼센트 단계로 알리고 1초 안에는 다시 바꾸지 않는다`() {
        var progress by mutableFloatStateOf(0.3f)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KShutterButton({}, Modifier.testTag("shutter"), phase = KShutterPhase.Countdown, progress = { progress })
        }
        compose.mainClock.advanceTimeBy(50)
        compose.onNodeWithTag("shutter")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Auto capture 25% ready"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(0.25f, 0f..1f)))

        progress = 0.6f
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(300)
        assertThat(stateOf("shutter")).isEqualTo("Auto capture 25% ready")
        compose.mainClock.advanceTimeBy(800)
        assertThat(stateOf("shutter")).isEqualTo("Auto capture 50% ready")
    }

    @Test
    fun `녹음 버튼은 켜고 끄는 상태와 흐른 시간을 내보낸다`() {
        var recording by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KRecordButton(
                recording,
                { events += "change:$it" },
                Modifier.testTag("rec"),
                level = { 0.7f },
                elapsedMillis = { 12_400L },
            )
        }
        compose.mainClock.advanceTimeBy(50)
        compose.onNodeWithTag("rec")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Not recording"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Record")))
            .performSemanticsAction(SemanticsActions.OnClick)
        assertThat(events).containsExactly("change:true")

        recording = true
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithTag("rec")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Recording"))
            .assert(hasText("00:12"))
    }

    @Test
    fun `녹음 버튼은 일시 정지 상태를 읽고 녹음 중이 아니면 무시한다`() {
        var recording by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KRecordButton(recording, { events += "change:$it" }, Modifier.testTag("rec"), paused = true, elapsedMillis = { 3_000L })
        }
        compose.mainClock.advanceTimeBy(50)
        compose.onNodeWithTag("rec")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Paused"))
            .assert(hasText("00:03"))
            .performSemanticsAction(SemanticsActions.OnClick)
        // 멈춘 동안 눌러도 녹음을 끝낸다.
        assertThat(events).containsExactly("change:false")

        recording = false
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(50)
        assertThat(stateOf("rec")).isEqualTo("Not recording")
    }

    private fun setUpHold(
        state: KHoldToRecordState,
        rtl: Boolean = false,
        interruption: KHoldInterruption = KHoldInterruption.Cancel,
        canStart: () -> Boolean = { true },
        shown: () -> Boolean = { true },
        enabled: () -> Boolean = { true },
    ) {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                Box(Modifier.fillMaxSize().padding(top = 200.dp), contentAlignment = Alignment.Center) {
                    if (shown()) {
                        KHoldToRecordButton(
                            onStart = {
                                val ok = canStart()
                                events += if (ok) "start" else "refused"
                                ok
                            },
                            onSend = { events += "send:$it" },
                            onLock = { events += "lock" },
                            onCancel = { events += "cancel:$it" },
                            state = state,
                            enabled = enabled(),
                            interruption = interruption,
                            modifier = Modifier.testTag("hold"),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `누르는 동안 녹음하고 떼면 시간과 함께 보낸다`() {
        val state = KHoldToRecordState { now }
        setUpHold(state)
        compose.onNodeWithTag("hold").performTouchInput { down(center) }
        compose.waitForIdle()
        assertThat(state.phase).isEqualTo(KHoldRecordPhase.Holding)
        assertThat(stateOf("hold")).isEqualTo("Recording")
        now += 2_300
        compose.onNodeWithTag("hold").performTouchInput { up() }
        compose.waitForIdle()
        assertThat(events).containsExactly("start", "send:2300").inOrder()
        assertThat(state.isActive).isFalse()
    }

    @Test
    fun `잠근 뒤 같은 손가락은 다시 시작하지 않고 다음 탭이 보낸다`() {
        val state = KHoldToRecordState { now }
        setUpHold(state)
        val node = compose.onNodeWithTag("hold")
        node.performTouchInput {
            down(center)
            moveBy(Offset(0f, -100.dp.toPx()))
            moveBy(Offset(0f, 100.dp.toPx()))
            up()
        }
        compose.waitForIdle()
        assertThat(state.phase).isEqualTo(KHoldRecordPhase.Locked)
        assertThat(events).containsExactly("start", "lock").inOrder()

        now += 5_000
        node.performTouchInput { click() }
        compose.waitForIdle()
        assertThat(events.last()).startsWith("send:")
        assertThat(state.isActive).isFalse()
    }

    @Test
    fun `시작 쪽으로 밀면 취소하고 그 손가락으로 돌아와도 다시 시작하지 않는다`() = slideToCancel(rtl = false)

    @Test
    fun `RTL에서는 오른쪽으로 밀어야 취소한다`() = slideToCancel(rtl = true)

    private fun slideToCancel(rtl: Boolean) {
        val state = KHoldToRecordState { now }
        setUpHold(state, rtl)
        val towardStart = if (rtl) 1f else -1f
        compose.onNodeWithTag("hold").performTouchInput {
            down(center)
            // 끝 쪽으로 미는 것은 취소가 아니다.
            moveBy(Offset(-towardStart * 140.dp.toPx(), 0f))
            moveBy(Offset(towardStart * 280.dp.toPx(), 0f))
            moveBy(Offset(-towardStart * 140.dp.toPx(), 0f))
        }
        compose.waitForIdle()
        assertThat(events).containsExactly("start", "cancel:Slide").inOrder()
        assertThat(state.isActive).isFalse()
        compose.onNodeWithTag("hold").performTouchInput { up() }
        compose.waitForIdle()
        assertThat(events).containsExactly("start", "cancel:Slide").inOrder()
    }

    @Test
    fun `터치를 빼앗기면 기본으로 보내지 않고 까닭과 함께 취소한다`() {
        val state = KHoldToRecordState { now }
        setUpHold(state)
        compose.onNodeWithTag("hold").performTouchInput {
            down(center)
            moveBy(Offset(0f, -10f))
            cancel()
        }
        compose.waitForIdle()
        assertThat(events).containsExactly("start", "cancel:Interrupted").inOrder()
    }

    @Test
    fun `빼앗겼을 때 보내기를 고르면 그때까지 녹음한 시간으로 보낸다`() {
        val state = KHoldToRecordState { now }
        setUpHold(state, interruption = KHoldInterruption.Send)
        compose.onNodeWithTag("hold").performTouchInput {
            down(center)
            moveBy(Offset(0f, -10f))
        }
        compose.waitForIdle()
        now += 1_500
        compose.onNodeWithTag("hold").performTouchInput { cancel() }
        compose.waitForIdle()
        assertThat(events).containsExactly("start", "send:1500").inOrder()
        assertThat(state.isActive).isFalse()
    }

    @Test
    fun `onStart가 false면 녹음에 들어가지 않고 그 손가락으로는 아무것도 하지 않는다`() {
        val state = KHoldToRecordState { now }
        var allowed = false
        setUpHold(state, canStart = { allowed })
        compose.onNodeWithTag("hold").performTouchInput {
            down(center)
            moveBy(Offset(0f, -100.dp.toPx()))
            up()
        }
        compose.waitForIdle()
        assertThat(events).containsExactly("refused")
        assertThat(state.phase).isEqualTo(KHoldRecordPhase.Idle)

        // TalkBack 두 번 탭도 잠그지 않는다.
        compose.onNodeWithTag("hold").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertThat(events).containsExactly("refused", "refused")
        assertThat(state.phase).isEqualTo(KHoldRecordPhase.Idle)

        allowed = true
        compose.onNodeWithTag("hold").performTouchInput { down(center) }
        compose.waitForIdle()
        assertThat(state.phase).isEqualTo(KHoldRecordPhase.Holding)
    }

    @Test
    fun `버튼이 빠지거나 꺼지면 Removed, 호스트가 취소하면 Action으로 알린다`() {
        val state = KHoldToRecordState { now }
        var shown by mutableStateOf(true)
        var enabled by mutableStateOf(true)
        setUpHold(state, shown = { shown }, enabled = { enabled })
        compose.onNodeWithTag("hold").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        enabled = false
        compose.waitForIdle()
        assertThat(events.last()).isEqualTo("cancel:Removed")

        enabled = true
        compose.waitForIdle()
        compose.onNodeWithTag("hold").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        shown = false
        compose.waitForIdle()
        // 테스트 액티비티는 설정을 바꾸는 중이 아니므로 그냥 빠진 것이다.
        assertThat(events.last()).isEqualTo("cancel:Removed")

        shown = true
        compose.waitForIdle()
        compose.onNodeWithTag("hold").performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { state.cancel() }
        assertThat(events.last()).isEqualTo("cancel:Action")
    }

    @Test
    fun `설정을 바꾸는 중이면 ConfigurationChange로 알리고 보내기를 골랐어도 보내지 않는다`() {
        val state = KHoldToRecordState { now }
        state.callbacks = HoldCallbacks({ true }, {}, { events += "cancel:$it" }, { events += "send:$it" })
        state.interruption = KHoldInterruption.Send
        state.changingConfigurations = { true }
        assertThat(state.start()).isTrue()
        state.interrupt()
        assertThat(events).containsExactly("cancel:ConfigurationChange")

        assertThat(state.start()).isTrue()
        state.remove()
        assertThat(events).containsExactly("cancel:ConfigurationChange", "cancel:ConfigurationChange")
    }

    @Test
    fun `TalkBack은 두 번 탭으로 잠긴 녹음을 켜고 끄며 단계에 맞는 사용자 정의 동작을 받는다`() {
        val state = KHoldToRecordState { now }
        setUpHold(state)
        val idle = compose.onNodeWithTag("hold").fetchSemanticsNode().config
        assertThat(idle[SemanticsActions.CustomActions].map { it.label }).containsExactly("Start recording")
        assertThat(idle[SemanticsActions.OnClick].label).isEqualTo("Start recording")

        compose.onNodeWithTag("hold").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertThat(events).containsExactly("start", "lock").inOrder()
        val locked = compose.onNodeWithTag("hold").fetchSemanticsNode().config
        assertThat(locked[SemanticsProperties.StateDescription]).isEqualTo("Recording, locked")
        assertThat(locked[SemanticsActions.CustomActions].map { it.label }).containsExactly("Stop and send", "Cancel recording").inOrder()

        compose.runOnIdle { locked[SemanticsActions.CustomActions].first { it.label == "Cancel recording" }.action() }
        assertThat(events.last()).isEqualTo("cancel:Action")

        // 누른 채 녹음 중에는 잠그기 동작이 있다.
        compose.onNodeWithTag("hold").performTouchInput { down(center) }
        compose.waitForIdle()
        val holding = compose.onNodeWithTag("hold").fetchSemanticsNode().config
        assertThat(holding[SemanticsActions.CustomActions].map { it.label })
            .containsExactly("Lock recording", "Stop and send", "Cancel recording").inOrder()
        compose.runOnIdle { holding[SemanticsActions.CustomActions].first().action() }
        assertThat(state.phase).isEqualTo(KHoldRecordPhase.Locked)
        compose.onNodeWithTag("hold").performTouchInput { up() }
        compose.waitForIdle()
        assertThat(state.phase).isEqualTo(KHoldRecordPhase.Locked)
    }

    @Test
    fun `소리 크기는 빨리 오르고 천천히 내린다`() {
        val smoother = LevelSmoother()
        smoother.next(0f, 0f)
        val up = smoother.next(0.05f, 1f)
        assertThat(up).isGreaterThan(0.5f)
        var t = 0.05f
        repeat(10) {
            t += 0.016f
            smoother.next(t, 1f)
        }
        t += 0.05f
        val down = smoother.next(t, 0f)
        assertThat(down).isGreaterThan(0.7f)
        assertThat(smoother.next(t + 0.1f, 2f)).isAtMost(1f)
    }
}

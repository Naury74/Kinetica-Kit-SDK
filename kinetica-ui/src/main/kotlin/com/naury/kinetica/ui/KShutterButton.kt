package com.naury.kinetica.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** [KShutterButton]이 보여 주는 단계. */
public enum class KShutterPhase {
    /** 누르면 찍는다. */
    Idle,

    /** 자동 촬영을 기다린다. 버튼 둘레에 진행 링이 차오른다. */
    Countdown,

    /** 찍는 중이다. 누르기를 받지 않는다. */
    Capturing,

    /** 찍은 것을 다듬는 중이다. 문서를 펴거나 저장하는 동안처럼 셔터는 끝났지만 아직 다음 촬영을 받지 않는다. 누르기를 받지 않는다. */
    Processing,

    /** 누를 수 없다. */
    Disabled,
}

/**
 * [KShutterButton]의 자동 촬영 카운트다운. [start]로 시작하면 프레임마다 진행을 갱신하고, 시간이 다 되면 [rememberKShutterCountdown]에
 * 넘긴 콜백을 한 번 부른다. 시간은 화면 프레임 시각으로 재므로 앱이 화면 밖에 있는 동안 멈춰 있다가 돌아오면 그동안 흐른 시간까지 센다.
 * 메인 스레드에서 쓴다.
 */
@Stable
public class KShutterCountdownState internal constructor() {
    /** 카운트다운 중이면 true. 끝나거나 [cancel]하면 false. */
    public var isRunning: Boolean by mutableStateOf(false)
        private set

    /** 마지막으로 [start]에 넘긴 시간(ms). */
    public var durationMillis: Long by mutableLongStateOf(0L)
        private set

    internal var elapsed by mutableLongStateOf(0L)
    internal var round by mutableIntStateOf(0)

    /**
     * [durationMillis] 동안 카운트다운한다. 이미 돌고 있으면 처음부터 다시 센다.
     *
     * @throws IllegalArgumentException [durationMillis]가 0 이하일 때
     */
    public fun start(durationMillis: Long) {
        require(durationMillis > 0L) { "durationMillis는 0보다 커야 합니다: $durationMillis" }
        this.durationMillis = durationMillis
        elapsed = 0L
        isRunning = true
        round++
    }

    /** 카운트다운을 멈춘다. 끝 콜백은 부르지 않는다. 돌고 있지 않으면 아무것도 하지 않는다. */
    public fun cancel() {
        isRunning = false
        elapsed = 0L
    }

    /** 흐른 몫(0..1). 돌고 있지 않으면 0. 그리기 단계에서 읽으면 프레임마다 재구성하지 않는다. */
    public fun progress(): Float = if (isRunning && durationMillis > 0L) (elapsed.toFloat() / durationMillis).coerceIn(0f, 1f) else 0f

    /** 남은 시간(ms). 돌고 있지 않으면 0. */
    public fun remainingMillis(): Long = if (isRunning) (durationMillis - elapsed).coerceAtLeast(0L) else 0L

    internal fun finish() {
        isRunning = false
        elapsed = 0L
    }
}

/**
 * 화면이 다시 구성되어도 같은 [KShutterCountdownState]를 돌려준다. 카운트다운은 이 함수를 부른 컴포저블이 화면에 있는 동안만 돈다.
 * 설정 변경(회전 등)에서는 카운트다운을 지키지 않는다.
 *
 * @param onFinish 시간이 다 됐을 때. 보통 여기서 사진을 찍는다. [KShutterCountdownState.cancel]로 멈추면 부르지 않는다.
 */
@Composable
public fun rememberKShutterCountdown(onFinish: () -> Unit): KShutterCountdownState {
    val state = remember { KShutterCountdownState() }
    val latest by rememberUpdatedState(onFinish)
    LaunchedEffect(state, state.round, state.isRunning) {
        if (!state.isRunning) return@LaunchedEffect
        var start = -1L
        while (true) {
            val now = withFrameMillis { it }
            if (start < 0L) start = now
            state.elapsed = now - start
            if (state.elapsed >= state.durationMillis) {
                state.finish()
                latest()
                break
            }
        }
    }
    return state
}

/**
 * 카메라 셔터 버튼. 바깥 링 안에 둥근 판이 있고, 누르면 판이 살짝 줄어든다. [KShutterPhase.Countdown]이면 링에 [progress]만큼 진행 호를
 * 그려 자동 촬영까지 남은 몫을 보이고, [KShutterPhase.Capturing]이면 판을 줄이고 링에 도는 호를 그린다. [KShutterPhase.Processing]이면
 * 판을 더 작고 흐리게 하고 링에 늘었다 줄었다 하며 도는 호를 그린다. '애니메이션 삭제' 설정에서는 눌림이 바로 바뀌고 호가 돌지 않는다. 기본 크기는 72dp이고 [modifier]의 크기가 우선한다. 카메라 미리보기 위에 올리는 것을 생각해
 * 기본 색은 흰색이다.
 *
 * 진행은 그리기 단계에서만 읽는다. 카운트다운을 직접 재지 않으려면 [rememberKShutterCountdown]을 쓴다.
 *
 * TalkBack에는 [label]을 이름으로 내보낸다. 카운트다운 중에는 진행 범위와 함께 '자동 촬영 3초 전' 같은 상태를 알린다(정중한 live region).
 * 알림은 남은 초가 바뀔 때만, [remainingMillis]가 없으면 진행이 25%씩 넘어갈 때만 바꾸고, 그래도 1초에 한 번을 넘지 않는다.
 * 찍는 중에는 '촬영 중', 다듬는 중에는 '처리 중'으로 읽으며, [stateDescription]을 주면 어느 단계에서든 그 문구로 바꿔 읽는다.
 *
 * ```kotlin
 * val countdown = rememberKShutterCountdown(onFinish = camera::capture)
 * KShutterButton(
 *     onClick = { countdown.cancel(); camera.capture() },
 *     phase = when {
 *         camera.busy -> KShutterPhase.Capturing
 *         countdown.isRunning -> KShutterPhase.Countdown
 *         else -> KShutterPhase.Idle
 *     },
 *     progress = countdown::progress,
 *     remainingMillis = countdown::remainingMillis,
 * )
 * ```
 *
 * @param onClick 누를 때. [KShutterPhase.Capturing], [KShutterPhase.Processing], [KShutterPhase.Disabled]에서는 부르지 않는다.
 * @param phase 지금 단계
 * @param progress 자동 촬영까지 찬 몫(0..1). 범위를 넘으면 잘라 쓴다. [KShutterPhase.Countdown]에서만 그린다.
 * @param remainingMillis 자동 촬영까지 남은 시간(ms). 주면 TalkBack이 남은 초를 알리고, null이면 진행 백분율을 알린다.
 * @param label TalkBack 이름. null이면 '사진 찍기'다.
 * @param color 링과 판의 색
 * @param progressColor 진행 호 색. 지정하지 않으면 테마 강조색이다.
 * @param stateDescription TalkBack이 읽을 상태 문구. null이면 단계에 맞는 기본 문구를 쓴다. 카운트다운 중에 주면 진행 범위와 live region은
 * 그대로 두고 문구만 바꾸므로, 문구가 바뀔 때만 다시 알린다.
 */
@Composable
public fun KShutterButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    phase: KShutterPhase = KShutterPhase.Idle,
    progress: () -> Float = { 0f },
    remainingMillis: (() -> Long)? = null,
    label: String? = null,
    color: Color = Color.White,
    progressColor: Color = Color.Unspecified,
    stateDescription: String? = null,
) {
    val arc = if (progressColor.isSpecified) progressColor else KineticaTheme.colors.accent
    val still = reducedMotion()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressable = phase == KShutterPhase.Idle || phase == KShutterPhase.Countdown
    val squeeze = remember { Animatable(1f) }
    val target = when {
        phase == KShutterPhase.Capturing -> CAPTURE_SCALE
        phase == KShutterPhase.Processing -> PROCESS_SCALE
        pressed && pressable -> PRESS_SCALE
        else -> 1f
    }
    LaunchedEffect(target, still) {
        if (still) squeeze.snapTo(target) else squeeze.animateTo(target, spring(PRESS_DAMPING, Spring.StiffnessMedium))
    }
    val spinning = phase == KShutterPhase.Capturing || phase == KShutterPhase.Processing
    val clock = rememberLoopClock(running = spinning && !still)
    val haptic = kHapticFeedback()
    val latestClick by rememberUpdatedState(onClick)
    val click = remember(haptic) {
        {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            latestClick()
        }
    }
    val announce = shutterAnnouncement(phase, progress, remainingMillis)
    val look = ShutterLook(color, arc, still)
    Box(
        modifier
            .size(SHUTTER_SIZE)
            .loopVisibility(clock)
            // 이름과 누르기 동작은 호스트가 넘긴 수정자와 같은 노드에 둔다. clickable이 내보내는 동작은 지우고 단계에 맞게 다시 단다.
            .shutterSemantics(phase, label, stateDescription, announce, if (pressable) click else null)
            .clickable(interaction, indication = null, enabled = pressable, role = Role.Button, onClick = click)
            .graphicsLayer { alpha = if (phase == KShutterPhase.Disabled) DISABLED_ALPHA else 1f }
            .drawBehind { drawShutter(phase, look, progress, clock, squeeze.value) },
    )
}

/** 셔터 색과 움직임 설정. */
private class ShutterLook(val color: Color, val arc: Color, val still: Boolean)

@Composable
private fun Modifier.shutterSemantics(
    phase: KShutterPhase,
    label: String?,
    override: String?,
    announce: ShutterAnnouncement?,
    click: (() -> Unit)?,
): Modifier {
    val name = label ?: stringResource(R.string.kinetica_ui_shutter)
    val capturing = stringResource(R.string.kinetica_ui_shutter_capturing)
    val processing = stringResource(R.string.kinetica_ui_shutter_processing)
    return clearAndSetSemantics {
        role = Role.Button
        contentDescription = name
        when (phase) {
            KShutterPhase.Countdown -> if (announce != null) {
                stateDescription = announce.text
                progressBarRangeInfo = ProgressBarRangeInfo(announce.fraction, 0f..1f)
                liveRegion = LiveRegionMode.Polite
            }

            KShutterPhase.Capturing -> stateDescription = capturing

            KShutterPhase.Processing -> stateDescription = processing

            KShutterPhase.Disabled -> disabled()

            KShutterPhase.Idle -> Unit
        }
        if (override != null) stateDescription = override
        if (click != null) {
            onClick {
                click()
                true
            }
        }
    }
}

private fun DrawScope.drawShutter(phase: KShutterPhase, look: ShutterLook, progress: () -> Float, clock: LoopClock, squeeze: Float) {
    val ring = size.minDimension * RING_FRACTION
    val outer = size.minDimension / 2f - ring / 2f
    val busy = phase != KShutterPhase.Idle && phase != KShutterPhase.Disabled
    val color = look.color
    drawCircle(color.copy(alpha = color.alpha * if (busy) TRACK_ALPHA else 1f), outer, style = Stroke(ring))
    val box = Size(outer * 2f, outer * 2f)
    val topLeft = Offset(center.x - outer, center.y - outer)
    val stroke = Stroke(ring, cap = StrokeCap.Round)
    if (phase == KShutterPhase.Countdown) {
        val p = progress().coerceIn(0f, 1f)
        if (p > 0f) drawArc(look.arc, TOP_ANGLE, FULL_TURN * p, false, topLeft, box, style = stroke)
    }
    if (phase == KShutterPhase.Capturing) {
        val turn = if (look.still) 0f else clock.seconds * FULL_TURN
        drawArc(look.arc, turn + TOP_ANGLE, SPIN_SWEEP, false, topLeft, box, style = stroke)
    }
    val plate = (size.minDimension / 2f - ring - size.minDimension * GAP_FRACTION) * squeeze
    if (phase == KShutterPhase.Processing) {
        // 찍는 중과 구별되게 호가 늘었다 줄었다 하며 더 천천히 돈다.
        val t = if (look.still) 0f else clock.seconds
        val sweep = PROCESS_MIN_SWEEP + (PROCESS_MAX_SWEEP - PROCESS_MIN_SWEEP) * (1f - cos(t * PROCESS_BREATH)) / 2f
        drawArc(look.arc, t * PROCESS_TURN + TOP_ANGLE, sweep, false, topLeft, box, style = stroke)
        drawCircle(color.copy(alpha = color.alpha * PROCESS_PLATE_ALPHA), plate)
        return
    }
    drawCircle(color, plate)
}

/** TalkBack에 알릴 카운트다운 상태. */
private class ShutterAnnouncement(val text: String, val fraction: Float)

/**
 * 카운트다운 알림 문장. 남은 초나 25% 단계가 바뀔 때만 새로 만들고, 바뀐 뒤 [ANNOUNCE_GAP_MILLIS] 안에는 다시 바꾸지 않는다.
 * 정중한 live region이라도 너무 자주 바뀌면 TalkBack이 앞 문장을 끊고 새로 읽기 때문이다.
 */
@Composable
private fun shutterAnnouncement(phase: KShutterPhase, progress: () -> Float, remainingMillis: (() -> Long)?): ShutterAnnouncement? {
    val latestProgress by rememberUpdatedState(progress)
    val latestRemaining by rememberUpdatedState(remainingMillis)
    var shown by remember { mutableStateOf<ShutterStep?>(null) }
    val counting = phase == KShutterPhase.Countdown
    LaunchedEffect(counting) {
        if (!counting) {
            shown = null
            return@LaunchedEffect
        }
        // 진행 값은 여기서만 읽는다. 컴포지션에서 읽으면 프레임마다 다시 구성한다.
        snapshotFlow {
            val left = latestRemaining
            if (left != null) {
                ((left().coerceAtLeast(0L) + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND).toInt()
            } else {
                -1 - (latestProgress().coerceIn(0f, 1f) * PERCENT_STEPS).toInt()
            }
        }.collect { step ->
            val fraction = (latestProgress().coerceIn(0f, 1f) * PERCENT).roundToInt() / PERCENT
            shown = if (step >= 0) ShutterStep(step, fraction, seconds = true) else ShutterStep(-1 - step, fraction, seconds = false)
            delay(ANNOUNCE_GAP_MILLIS)
        }
    }
    val value = shown ?: return null
    return if (value.seconds) {
        ShutterAnnouncement(pluralStringResource(R.plurals.kinetica_ui_shutter_countdown, value.step, value.step), value.fraction)
    } else {
        val percent = value.step * (PERCENT.toInt() / PERCENT_STEPS)
        ShutterAnnouncement(stringResource(R.string.kinetica_ui_shutter_ready, percent), percent / PERCENT)
    }
}

/** 알림 단계. [seconds]면 [step]은 남은 초이고, 아니면 25% 단계 수다. */
private data class ShutterStep(val step: Int, val fraction: Float, val seconds: Boolean)

private val SHUTTER_SIZE = 72.dp
private const val RING_FRACTION = 0.06f
private const val GAP_FRACTION = 0.05f
private const val TRACK_ALPHA = 0.4f
private const val DISABLED_ALPHA = 0.38f
private const val PRESS_SCALE = 0.86f
private const val CAPTURE_SCALE = 0.72f
private const val PRESS_DAMPING = 0.6f
private const val FULL_TURN = 360f
private const val TOP_ANGLE = -90f
private const val SPIN_SWEEP = 90f
private const val PROCESS_SCALE = 0.6f
private const val PROCESS_PLATE_ALPHA = 0.5f
private const val PROCESS_MIN_SWEEP = 30f
private const val PROCESS_MAX_SWEEP = 270f
private const val PROCESS_TURN = 240f
private const val PROCESS_BREATH = 3f
private const val PERCENT_STEPS = 4
private const val PERCENT = 100f
private const val MILLIS_PER_SECOND = 1_000L
private const val ANNOUNCE_GAP_MILLIS = 900L

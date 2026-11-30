package com.naury.kinetica.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope

/** [KHoldToRecordButton]의 녹음 단계. */
public enum class KHoldRecordPhase {
    /** 녹음하지 않는다. */
    Idle,

    /** 누른 채 녹음 중이다. 떼면 보낸다. */
    Holding,

    /** 잠긴 녹음 중이다. 손을 떼도 이어지고, 버튼을 다시 누르면 보낸다. */
    Locked,
}

/** 누른 채 녹음하는 동안 터치를 빼앗겼을 때 [KHoldToRecordButton]이 할 일. */
public enum class KHoldInterruption {
    /** 녹음을 버리고 onCancel에 [KHoldCancelReason.Interrupted]를 넘긴다. */
    Cancel,

    /** 손가락을 뗀 것처럼 그때까지 녹음한 것을 onSend로 보낸다. */
    Send,
}

/** [KHoldToRecordButton]이 녹음을 버린 까닭. onCancel이 받는다. */
public enum class KHoldCancelReason {
    /** 사용자가 시작 쪽으로 밀어 취소했다. */
    Slide,

    /** 시스템 제스처, 알림 창, 다른 창이 가린 화면, 부모 스크롤 같은 것이 터치를 가져갔다. */
    Interrupted,

    /** 녹음 중에 버튼이 화면에서 빠졌거나 enabled가 false가 되었다. */
    Removed,

    /** 회전 같은 설정 변경으로 액티비티를 다시 만드느라 버튼이 빠졌다. 액티비티를 찾을 수 없으면 [Removed]로 넘어간다. */
    ConfigurationChange,

    /** TalkBack이나 키보드의 취소 동작, 또는 호스트가 [KHoldToRecordState.cancel]을 불렀다. */
    Action,
}

/**
 * [KHoldToRecordButton]의 녹음 단계와 시간, 손가락이 민 정도. 실제 녹음은 하지 않고 단계가 바뀔 때 버튼에 넘긴 콜백만 부른다.
 * 호스트 화면의 취소 버튼이나 보내기 버튼은 [cancel]과 [send]를 부른다. 메인 스레드에서 쓴다.
 */
@Stable
public class KHoldToRecordState internal constructor(private val clock: () -> Long) {
    public constructor() : this(SystemClock::elapsedRealtime)

    /** 지금 단계. */
    public var phase: KHoldRecordPhase by mutableStateOf(KHoldRecordPhase.Idle)
        private set

    /** 누른 채 녹음 중이거나 잠긴 녹음 중이면 true. */
    public val isActive: Boolean get() = phase != KHoldRecordPhase.Idle

    private var startedAt = 0L
    internal var callbacks: HoldCallbacks = HoldCallbacks.None
    internal var interruption: KHoldInterruption = KHoldInterruption.Cancel
    internal var changingConfigurations: () -> Boolean = { false }

    // 손가락이 시작 쪽과 위쪽으로 민 거리(px). 그리기 단계에서만 읽는다.
    internal val slide = SettleOffset()
    internal val lift = SettleOffset()
    internal var cancelDistance = 1f
    internal var lockDistance = 1f

    /** 녹음을 시작한 뒤 흐른 시간(ms). 녹음 중이 아니면 0. 그리기 단계나 타이머에서 읽는다. */
    public fun elapsedMillis(): Long = if (isActive) (clock() - startedAt).coerceAtLeast(0L) else 0L

    /** 취소 쪽으로 민 몫(0..1). 1이 되면 취소한다. 녹음 중이 아니면 0. 그리기 단계에서 읽는다. */
    public fun cancelProgress(): Float = if (phase == KHoldRecordPhase.Holding) (slide.value / cancelDistance).coerceIn(0f, 1f) else 0f

    /** 잠금 쪽으로 민 몫(0..1). 1이 되면 잠근다. 누른 채 녹음 중이 아니면 0. 그리기 단계에서 읽는다. */
    public fun lockProgress(): Float = if (phase == KHoldRecordPhase.Holding) (lift.value / lockDistance).coerceIn(0f, 1f) else 0f

    /** 호스트의 onStart가 false를 돌려주면 녹음에 들어가지 않고 Idle에 남는다. */
    internal fun start(): Boolean {
        if (phase != KHoldRecordPhase.Idle) return false
        if (!callbacks.onStart()) return false
        startedAt = clock()
        phase = KHoldRecordPhase.Holding
        return true
    }

    internal fun lock() {
        if (phase != KHoldRecordPhase.Holding) return
        phase = KHoldRecordPhase.Locked
        callbacks.onLock()
    }

    /** 녹음을 버린다. 녹음 중이 아니면 아무것도 하지 않는다. 버튼의 onCancel에 [KHoldCancelReason.Action]을 넘긴다. */
    public fun cancel() {
        cancel(KHoldCancelReason.Action)
    }

    internal fun cancel(reason: KHoldCancelReason) {
        if (!isActive) return
        phase = KHoldRecordPhase.Idle
        callbacks.onCancel(reason)
    }

    /** 버튼이 빠질 때. 설정 변경 중이면 그 까닭을 따로 알린다. */
    internal fun remove() {
        cancel(if (changingConfigurations()) KHoldCancelReason.ConfigurationChange else KHoldCancelReason.Removed)
    }

    /** 누른 채 녹음하다 터치를 빼앗겼을 때. 설정 변경 중이면 보내지 않고 그 까닭으로 버린다. */
    internal fun interrupt() {
        if (!isActive) return
        when {
            changingConfigurations() -> cancel(KHoldCancelReason.ConfigurationChange)
            interruption == KHoldInterruption.Send -> send()
            else -> cancel(KHoldCancelReason.Interrupted)
        }
    }

    /** 녹음을 끝내고 보낸다. 녹음 중이 아니면 아무것도 하지 않는다. 버튼의 onSend에 흐른 시간(ms)을 넘긴다. */
    public fun send() {
        if (!isActive) return
        val duration = elapsedMillis()
        phase = KHoldRecordPhase.Idle
        callbacks.onSend(duration)
    }
}

/** 버튼이 넘긴 콜백 묶음. */
internal class HoldCallbacks(
    val onStart: () -> Boolean,
    val onLock: () -> Unit,
    val onCancel: (KHoldCancelReason) -> Unit,
    val onSend: (Long) -> Unit,
) {
    companion object {
        val None = HoldCallbacks({ true }, {}, {}, {})
    }
}

/** 화면이 다시 구성되어도 같은 [KHoldToRecordState]를 돌려준다. 설정 변경(회전 등)에서는 녹음 단계를 지키지 않는다. */
@Composable
public fun rememberKHoldToRecordState(): KHoldToRecordState = remember { KHoldToRecordState() }

/**
 * 누르고 있는 동안 녹음하는 버튼(무전기식). 누르자마자 녹음을 시작하고, 떼면 보낸다. 누른 채 위로 밀면 잠가서 손을 떼도 이어 녹음하고,
 * 잠긴 뒤 버튼을 다시 누르면 보낸다. 시작 쪽으로 밀면 취소한다. RTL에서는 오른쪽이 시작 쪽이다. 잠그거나 취소한 뒤에는 같은 손가락을
 * 계속 대고 있어도 다시 녹음하지 않고, 모든 손가락을 뗀 다음 누르기부터 받는다. 부모가 스크롤로 터치를 가져가거나 시스템이 제스처를
 * 가져가면 [interruption]에 따라 버리거나 보낸다.
 *
 * 녹음 중에 회전 같은 설정 변경이 일어나면 버튼이 화면에서 빠지므로 녹음을 버리고 onCancel에 [KHoldCancelReason.ConfigurationChange]를
 * 넘긴다. 이때는 [interruption]이 [KHoldInterruption.Send]여도 보내지 않으니, 녹음을 살리려면 호스트가 이 까닭을 보고 직접 마무리한다.
 * 버튼이 액티비티를 찾지 못하는 곳에 있으면 같은 경우가 [KHoldCancelReason.Removed]로 온다.
 *
 * 누르는 동안 버튼 위에 잠금 레일이, 시작 쪽에 '밀어서 취소' 안내가 나온다. 둘 다 버튼 크기 밖에 그리므로 위쪽과 시작 쪽에 자리를 둔다.
 * [level]은 그리기 단계에서만 읽어 소리 크기만큼 버튼 둘레를 부풀린다. '애니메이션 삭제' 설정에서는 둘레가 부풀지 않는다.
 * 기본 크기는 56dp이고 [modifier]의 크기가 우선한다.
 *
 * TalkBack 사용자는 누르고 있을 수 없으므로 두 번 탭하면 잠긴 녹음을 시작하고, 다시 두 번 탭하면 멈추고 보낸다. 사용자 정의 동작으로
 * 녹음 시작, 잠그기, 멈추고 보내기, 녹음 취소를 단계에 맞게 내보낸다. 키보드 Enter와 Space도 두 번 탭과 같다.
 *
 * ```kotlin
 * val hold = rememberKHoldToRecordState()
 * KHoldToRecordButton(
 *     onStart = mic::tryStart,
 *     onSend = { ms -> mic.finish(ms) },
 *     onCancel = { reason -> if (reason == KHoldCancelReason.ConfigurationChange) mic.keepForRestore() else mic.discard() },
 *     interruption = KHoldInterruption.Send,
 *     level = mic::level,
 *     state = hold,
 * )
 * ```
 *
 * @param onStart 녹음을 시작하려 할 때. 권한이 없거나 마이크를 쓸 수 없어 시작하지 못했으면 false를 돌려준다. 그러면 녹음 단계로
 * 들어가지 않고 진동도 없으며, 그 누르기는 손가락을 뗄 때까지 아무것도 하지 않는다.
 * @param onSend 녹음을 끝내고 보낼 때. 녹음 시간(ms)을 받는다.
 * @param onLock 위로 밀어 잠갔을 때. TalkBack이나 키보드로 시작하면 [onStart] 바로 뒤에 부른다.
 * @param onCancel 녹음을 버렸을 때. 까닭은 [KHoldCancelReason]으로 받는다.
 * @param interruption 누른 채 녹음하다 터치를 빼앗겼을 때 할 일. 잠긴 녹음은 손가락을 따라가지 않으므로 영향을 받지 않는다.
 * @param level 지금 소리 크기(0..1). 범위를 넘으면 잘라 쓴다.
 * @param label TalkBack 이름. null이면 '녹음'이다.
 * @param accent 녹음 중 버튼 색. 지정하지 않으면 테마 강조색이다.
 */
@Composable
public fun KHoldToRecordButton(
    onStart: () -> Boolean,
    onSend: (durationMillis: Long) -> Unit,
    modifier: Modifier = Modifier,
    onLock: () -> Unit = {},
    onCancel: (reason: KHoldCancelReason) -> Unit = {},
    level: () -> Float = { 0f },
    state: KHoldToRecordState = rememberKHoldToRecordState(),
    enabled: Boolean = true,
    label: String? = null,
    surface: SurfaceStyle = KineticaTheme.surface,
    accent: Color = Color.Unspecified,
    interruption: KHoldInterruption = KHoldInterruption.Cancel,
) {
    val callbacks = HoldCallbacks(onStart, onLock, onCancel, onSend)
    val context = LocalContext.current
    SideEffect {
        state.callbacks = callbacks
        state.interruption = interruption
    }
    DisposableEffect(state, context) {
        // 회전으로 다시 만들 때도 버튼이 빠지는 시점에는 isChangingConfigurations가 이미 true다.
        val activity = context.findActivity()
        state.changingConfigurations = { activity?.isChangingConfigurations == true }
        onDispose { state.remove() }
    }
    // 꺼지면 누르기 수정자가 빠져 손가락 추적이 끊기므로, 남은 녹음은 여기서 버린다.
    if (!enabled) SideEffect { state.cancel(KHoldCancelReason.Removed) }
    val density = LocalDensity.current
    state.cancelDistance = with(density) { HOLD_CANCEL_DISTANCE.toPx() }
    state.lockDistance = with(density) { HOLD_LOCK_DISTANCE.toPx() }
    val color = if (accent.isSpecified) accent else KineticaTheme.colors.accent
    val look = RecorderLook(surface, color, KineticaTheme.colors.onAccent)
    val latestLevel by rememberUpdatedState(level)
    val active = remember { Animatable(0f) }
    val still = reducedMotion()
    LaunchedEffect(state.isActive, still) {
        val target = if (state.isActive) 1f else 0f
        if (still) active.snapTo(target) else active.animateTo(target, spring(HOLD_DAMPING, Spring.StiffnessMedium))
    }
    Layout(
        content = {
            HoldCore(state, look, active, { latestLevel() }, enabled)
            RecordLockRail(state.phase == KHoldRecordPhase.Locked, look, active, { state.lift.value }, { state.lockDistance })
            CancelHint(state, surface)
        },
        // 이름과 누르기 동작은 호스트가 넘긴 수정자와 같은 노드에 둔다. 그래야 호스트가 붙인 testTag나 semantics가 버튼 노드에 붙는다.
        modifier = modifier.holdSemantics(state, enabled, label),
    ) { measurables, constraints ->
        val loose = Constraints()
        val core = measurables[0].measure(constraints)
        val rail = measurables[1].measure(loose)
        val hint = measurables[2].measure(loose)
        val gap = HOLD_RAIL_GAP.roundToPx()
        layout(core.width, core.height) {
            core.placeRelative(0, 0)
            // 레일과 안내는 버튼 크기에 넣지 않는다. 녹음할 때 둘레 배치가 바뀌지 않게 하기 위해서다.
            rail.placeRelative((core.width - rail.width) / 2, -rail.height - gap)
            hint.placeRelative(-hint.width - gap, (core.height - hint.height) / 2)
        }
    }
}

@Composable
private fun HoldCore(state: KHoldToRecordState, look: RecorderLook, active: Animatable<Float, *>, level: () -> Float, enabled: Boolean) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val still = reducedMotion()
    val clock = rememberLoopClock(running = state.isActive && !still)
    val smoother = remember { LevelSmoother() }
    val haptic = kHapticFeedback()
    val scope = rememberCoroutineScope()
    val locked = state.phase == KHoldRecordPhase.Locked
    Box(
        Modifier
            .size(HOLD_SIZE)
            .loopVisibility(clock)
            // 누르기는 움직이는 레이어보다 바깥에서 받아야 손가락 좌표가 버튼을 따라 흔들리지 않는다.
            .then(if (enabled) Modifier.holdGesture(state, rtl, haptic, scope) else Modifier)
            .graphicsLayer {
                // 손가락을 따라오되 멀리 가지 않게 절반만 따른다.
                val dir = if (rtl) 1f else -1f
                translationX = dir * state.slide.value * HOLD_FOLLOW
                translationY = -state.lift.value * HOLD_FOLLOW
                val scale = 1f + (HOLD_ACTIVE_SCALE - 1f) * active.value
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else HOLD_DISABLED_ALPHA
            }
            .kSurface(look.surface, CircleShape, intensity = 1f - active.value.coerceIn(0f, 1f))
            .drawBehind {
                val p = active.value.coerceIn(0f, 1f)
                if (p <= 0f) {
                    smoother.reset()
                    return@drawBehind
                }
                val radius = size.minDimension / 2
                if (!still && state.isActive) {
                    val swell = smoother.next(clock.seconds, level())
                    drawCircle(look.accent.copy(alpha = HOLD_HALO_ALPHA * p), radius * (1f + HOLD_HALO_GROW * swell))
                }
                drawCircle(look.accent, radius * p)
            },
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (state.isActive) look.onAccent else look.surface.contentColor
        RecorderIcon(if (locked) SocialGlyphs.ArrowUp else SocialGlyphs.Mic, tint)
    }
}

/** 누른 채 녹음하는 동안 시작 쪽에 나오는 안내. 취소 쪽으로 밀수록 흐려진다. */
@Composable
private fun CancelHint(state: KHoldToRecordState, surface: SurfaceStyle) {
    if (state.phase != KHoldRecordPhase.Holding) {
        Box(Modifier)
        return
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        Modifier
            .graphicsLayer {
                val p = state.cancelProgress()
                alpha = 1f - p * HINT_FADE
                translationX = (if (rtl) 1f else -1f) * state.slide.value * HOLD_FOLLOW
            }
            .clearAndSetSemantics { }
            .kSurface(surface.forPopup(), CircleShape)
            .padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        // 갈매기표는 레이아웃 방향을 따라 뒤집히는 아이콘이라 RTL에서도 시작 쪽을 가리킨다.
        RecorderIcon(KIcons.ChevronBack, surface.muted(HINT_MUTED))
        ThemedText(
            stringResource(R.string.kinetica_ui_voice_slide_cancel),
            style = TextStyle(color = surface.contentColor, fontSize = 13.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
    }
}

/** 버튼이 TalkBack에 내보낼 문구. 이름은 호스트가 바꿀 수 있어 따로 받는다. */
private data class HoldLabels(
    val start: String,
    val stopSend: String,
    val cancel: String,
    val lock: String,
    val recording: String,
    val locked: String,
)

@Composable
private fun rememberHoldLabels(): HoldLabels = HoldLabels(
    stringResource(R.string.kinetica_ui_voice_start),
    stringResource(R.string.kinetica_ui_record_stop_send),
    stringResource(R.string.kinetica_ui_voice_cancel),
    stringResource(R.string.kinetica_ui_record_lock),
    stringResource(R.string.kinetica_ui_voice_recording),
    stringResource(R.string.kinetica_ui_record_locked),
)

/** 단계마다 내보낼 사용자 정의 동작. 누른 채 녹음 중일 때만 잠그기가 있다. */
private fun holdActions(state: KHoldToRecordState, labels: HoldLabels, phase: KHoldRecordPhase): List<CustomAccessibilityAction> {
    fun action(label: String, run: () -> Unit) = CustomAccessibilityAction(label) {
        run()
        true
    }
    val send = action(labels.stopSend, state::send)
    val cancel = action(labels.cancel) { state.cancel(KHoldCancelReason.Action) }
    return when (phase) {
        KHoldRecordPhase.Idle -> listOf(action(labels.start) { state.toggle() })
        KHoldRecordPhase.Holding -> listOf(action(labels.lock, state::lock), send, cancel)
        KHoldRecordPhase.Locked -> listOf(send, cancel)
    }
}

/** TalkBack과 키보드의 누르기. 녹음 중이 아니면 잠긴 녹음을 시작하고, 녹음 중이면 보낸다. */
private fun KHoldToRecordState.toggle(): Boolean {
    if (isActive) {
        send()
    } else if (start()) {
        lock()
    }
    return true
}

@Composable
private fun Modifier.holdSemantics(state: KHoldToRecordState, enabled: Boolean, label: String?): Modifier {
    val labels = rememberHoldLabels()
    val name = label ?: stringResource(R.string.kinetica_ui_record)
    val phase = state.phase
    val actions = remember(state, labels, phase, enabled) { if (enabled) holdActions(state, labels, phase) else emptyList() }
    return this
        .clearAndSetSemantics {
            role = Role.Button
            contentDescription = name
            when (phase) {
                KHoldRecordPhase.Idle -> Unit
                KHoldRecordPhase.Holding -> stateDescription = labels.recording
                KHoldRecordPhase.Locked -> stateDescription = labels.locked
            }
            if (!enabled) disabled()
            onClick(if (state.isActive) labels.stopSend else labels.start) { enabled && state.toggle() }
            if (actions.isNotEmpty()) customActions = actions
        }
        .focusable(enabled)
        .onKeyEvent { event ->
            val press = enabled && event.key in HOLD_PRESS_KEYS
            if (press && event.type == KeyEventType.KeyUp) state.toggle()
            press
        }
}

/**
 * 누르자마자 녹음을 시작하고 손가락을 따라가며 잠금, 취소, 보내기를 정한다. 잠긴 뒤의 탭은 보내기다.
 * [awaitEachGesture]는 한 제스처가 끝나면 모든 손가락이 떨어질 때까지 기다리므로, 잠그거나 취소한 손가락으로는 다시 시작하지 않는다.
 */
private fun Modifier.holdGesture(state: KHoldToRecordState, rtl: Boolean, haptic: HapticFeedback, scope: CoroutineScope): Modifier =
    pointerInput(state, rtl) {
        awaitEachGesture {
            val down = awaitFirstDown()
            if (state.phase == KHoldRecordPhase.Locked) {
                if (waitForUpOrCancellation() != null) {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    state.send()
                }
                return@awaitEachGesture
            }
            down.consume()
            if (!state.start()) return@awaitEachGesture
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            trackHold(state, down.id, down.position, rtl, haptic)
            state.slide.settle(scope, 0f, spring(Spring.DampingRatioMediumBouncy))
            state.lift.settle(scope, 0f, spring(Spring.DampingRatioMediumBouncy))
        }
    }

/** 녹음을 시작한 손가락이 떨어질 때까지 따라간다. 잠그거나 취소한 뒤에도 그 손가락의 사건은 계속 소비해 부모가 스크롤하지 않게 한다. */
private suspend fun AwaitPointerEventScope.trackHold(
    state: KHoldToRecordState,
    id: PointerId,
    start: Offset,
    rtl: Boolean,
    haptic: HapticFeedback,
) {
    var decided = false
    var change = awaitPointerEvent().changes.firstOrNull { it.id == id }
    while (change != null && change.pressed) {
        // 앞 단계(Initial)에서 부모가 먼저 소비했으면 터치를 빼앗긴 것이다.
        if (!decided && change.isConsumed) {
            state.interrupt()
            decided = true
        }
        change.consume()
        if (!decided) decided = followHold(state, change.position - start, rtl, haptic)
        change = awaitPointerEvent().changes.firstOrNull { it.id == id }
    }
    if (decided || state.phase != KHoldRecordPhase.Holding) return
    // 부모가 터치를 가로채거나 시스템이 제스처를 가져가면 Compose는 이미 소비된 놓기 사건을 보낸다. 손가락을 뗀 것이 아니므로 버린다.
    if (change == null || change.isConsumed) {
        state.interrupt()
    } else {
        change.consume()
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        state.send()
    }
}

/** 처음 누른 자리에서 [moved]만큼 간 손가락으로 버튼을 옮기고, 잠그거나 취소했으면 true를 돌려준다. */
private fun followHold(state: KHoldToRecordState, moved: Offset, rtl: Boolean, haptic: HapticFeedback): Boolean {
    val toStart = (if (rtl) moved.x else -moved.x).coerceAtLeast(0f)
    val up = (-moved.y).coerceAtLeast(0f)
    // 한 번에 한 방향만 따른다. 비스듬히 밀면 많이 간 쪽을 고른다.
    state.slide.snap(if (toStart >= up) toStart else 0f)
    state.lift.snap(if (toStart >= up) 0f else up)
    return when {
        state.slide.value >= state.cancelDistance -> {
            haptic.performHapticFeedback(HapticFeedbackType.Reject)
            state.cancel(KHoldCancelReason.Slide)
            true
        }

        state.lift.value >= state.lockDistance -> {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            state.lock()
            true
        }

        else -> false
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private val HOLD_SIZE = 56.dp
private val HOLD_CANCEL_DISTANCE = 120.dp
private val HOLD_LOCK_DISTANCE = 80.dp
private val HOLD_RAIL_GAP = 16.dp
private val HOLD_PRESS_KEYS = setOf(Key.Enter, Key.NumPadEnter, Key.Spacebar)
private const val HOLD_FOLLOW = 0.5f
private const val HOLD_ACTIVE_SCALE = 1.25f
private const val HOLD_HALO_ALPHA = 0.28f
private const val HOLD_HALO_GROW = 0.5f
private const val HOLD_DAMPING = 0.7f
private const val HOLD_DISABLED_ALPHA = 0.38f
private const val HINT_FADE = 0.8f
private const val HINT_MUTED = 0.6f

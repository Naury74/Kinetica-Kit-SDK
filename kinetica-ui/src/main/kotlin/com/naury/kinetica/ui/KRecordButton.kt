package com.naury.kinetica.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.exp
import kotlinx.coroutines.delay

/**
 * 눌러서 녹음을 켜고 다시 눌러 끄는 큰 녹음 버튼. 꺼져 있으면 표면 위에 빨간 점을, 켜지면 빨간 원 안에 정지 사각형을 그린다.
 * 녹음 중에는 [level]을 부드럽게 따라가는 소리 크기 링이 버튼 둘레로 번진다. 링은 버튼 크기 밖으로 그리므로 둘레에 여백을 둔다.
 * [elapsedMillis]를 주면 버튼 아래에 흐른 시간을 'MM:SS'로 보인다. 실제 녹음은 하지 않고 상태만 그린다.
 * '애니메이션 삭제' 설정에서는 모양이 바로 바뀌고 링이 번지지 않는다. 기본 크기는 72dp이고 [modifier]의 크기가 우선한다.
 *
 * [paused]가 true면 녹음 중이어도 원이 흐려지고 정지 사각형 대신 일시 정지 막대를 그리며, 소리 크기 링이 멈춘다. 누르면 여전히
 * [onRecordingChange]에 false를 넘겨 녹음을 끝낸다. 멈춘 동안 흐른 시간이 늘지 않게 하는 것은 [elapsedMillis]를 주는 호스트 몫이다.
 *
 * TalkBack에는 켜고 끄는 버튼으로 내보내고, 상태는 '녹음 중', '일시 정지됨', '녹음 안 함'으로 읽는다. 흐른 시간은 이름 뒤에 함께 읽지만
 * 바뀔 때마다 알리지는 않는다.
 *
 * ```kotlin
 * KRecordButton(
 *     recording = recorder.isRecording,
 *     onRecordingChange = { if (it) recorder.start() else recorder.stop() },
 *     level = recorder::level,
 *     elapsedMillis = recorder::elapsedMillis,
 * )
 * ```
 *
 * @param recording 지금 녹음 중인지
 * @param onRecordingChange 누를 때 바뀔 값을 받는다. 호스트가 [recording]을 바꿔야 모양이 바뀐다.
 * @param level 지금 소리 크기(0..1). 범위를 넘으면 잘라 쓴다. 그리기 단계에서만 읽는다.
 * @param paused 녹음을 잠시 멈췄는지. [recording]이 true일 때만 뜻이 있고, false일 때는 무시한다.
 * @param elapsedMillis 녹음을 시작한 뒤 흐른 시간(ms). null이면 시간을 보이지 않는다. 1초마다 읽는다.
 * @param label TalkBack 이름. null이면 '녹음'이다.
 * @param color 녹음 색. 지정하지 않으면 테마의 destructive 색이다.
 */
@Composable
public fun KRecordButton(
    recording: Boolean,
    onRecordingChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    level: () -> Float = { 0f },
    elapsedMillis: (() -> Long)? = null,
    enabled: Boolean = true,
    label: String? = null,
    surface: SurfaceStyle = KineticaTheme.surface,
    color: Color = Color.Unspecified,
    paused: Boolean = false,
) {
    val red = if (color.isSpecified) color else KineticaTheme.colors.destructive
    val onRed = if (color.isSpecified) Color.White else KineticaTheme.colors.onDestructive
    val still = reducedMotion()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val holding = recording && paused
    val on = rememberMorph(recording, still)
    val rest = rememberMorph(holding, still)
    val squeeze = remember { Animatable(1f) }
    LaunchedEffect(pressed, still) {
        val target = if (pressed && enabled) RECORD_PRESS_SCALE else 1f
        if (still) squeeze.snapTo(target) else squeeze.animateTo(target, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
    }
    Column(
        modifier
            .recordToggle(recording, holding, enabled, label, interaction, onRecordingChange)
            .graphicsLayer { alpha = if (enabled) 1f else RECORD_DISABLED_ALPHA },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TIME_GAP),
    ) {
        RecordDisc(RecordLook(surface, red, onRed), on, rest, squeeze, recording && !holding && !still, level)
        if (elapsedMillis != null) ElapsedLabel(recording, holding, elapsedMillis, surface)
    }
}

/** 녹음 버튼 색. */
private class RecordLook(val surface: SurfaceStyle, val red: Color, val onRed: Color)

/** [flag]가 켜지면 1로, 꺼지면 0으로 모양을 바꾸는 값. '애니메이션 삭제'면 바로 바뀐다. */
@Composable
private fun rememberMorph(flag: Boolean, still: Boolean): Animatable<Float, *> {
    val value = remember { Animatable(if (flag) 1f else 0f) }
    LaunchedEffect(flag, still) {
        val target = if (flag) 1f else 0f
        if (still) value.snapTo(target) else value.animateTo(target, spring(MORPH_DAMPING, Spring.StiffnessMediumLow))
    }
    return value
}

@Composable
private fun RecordDisc(
    look: RecordLook,
    on: Animatable<Float, *>,
    rest: Animatable<Float, *>,
    squeeze: Animatable<Float, *>,
    swelling: Boolean,
    level: () -> Float,
) {
    val clock = rememberLoopClock(running = swelling)
    val smoother = remember { LevelSmoother() }
    val latestLevel by rememberUpdatedState(level)
    val red = look.red
    Box(
        Modifier
            .size(RECORD_SIZE)
            .loopVisibility(clock)
            .graphicsLayer {
                scaleX = squeeze.value
                scaleY = squeeze.value
            }
            // 링은 표면 뒤에 그려야 버튼 안쪽이 링 색으로 물들지 않는다.
            .drawBehind {
                val p = on.value.coerceIn(0f, 1f)
                if (swelling && p > 0f) {
                    val swell = smoother.next(clock.seconds, latestLevel())
                    drawCircle(red.copy(alpha = RECORD_HALO_ALPHA * p), size.minDimension / 2f * (1f + RECORD_HALO_GROW * swell))
                } else {
                    smoother.reset()
                }
            }
            .kSurface(look.surface, CircleShape, intensity = 1f - on.value.coerceIn(0f, 1f))
            .drawBehind {
                val p = on.value.coerceIn(0f, 1f)
                val r = rest.value.coerceIn(0f, 1f) * p
                if (p > 0f) drawCircle(red.copy(alpha = red.alpha * p * (1f - (1f - PAUSED_ALPHA) * r)), size.minDimension / 2f)
                drawRecordGlyph(red, look.onRed, p, r)
            },
    )
}

@Composable
private fun Modifier.recordToggle(
    recording: Boolean,
    paused: Boolean,
    enabled: Boolean,
    label: String?,
    interaction: MutableInteractionSource,
    onRecordingChange: (Boolean) -> Unit,
): Modifier {
    val haptic = kHapticFeedback()
    val latestChange by rememberUpdatedState(onRecordingChange)
    val name = label ?: stringResource(R.string.kinetica_ui_record)
    val state = stringResource(
        when {
            paused -> R.string.kinetica_ui_record_paused
            recording -> R.string.kinetica_ui_voice_recording
            else -> R.string.kinetica_ui_record_off
        },
    )
    return semantics {
        contentDescription = name
        stateDescription = state
    }.toggleable(recording, interaction, indication = null, enabled = enabled, role = Role.Button) {
        haptic.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
        latestChange(it)
    }
}

/**
 * 꺼진 쪽은 빨간 점, 켜진 쪽은 정지 사각형. 점이 모서리를 잃으며 사각형으로 바뀐다. 멈춘 몫 [rest]만큼 사각형이 가운데에서 갈라져
 * 일시 정지 막대 둘이 된다.
 */
private fun DrawScope.drawRecordGlyph(red: Color, onRed: Color, p: Float, rest: Float) {
    val dot = size.minDimension * DOT_FRACTION
    val square = size.minDimension * SQUARE_FRACTION
    val side = dot + (square - dot) * p
    val corner = side / 2f + (side * SQUARE_CORNER - side / 2f) * p
    val ink = lerp(red, onRed, p)
    if (rest <= 0f) {
        drawRoundRect(ink, Offset(center.x - side / 2f, center.y - side / 2f), Size(side, side), CornerRadius(corner, corner))
    } else {
        // 사각형 가운데를 비워 두 막대로 나눈다. 막대 모서리는 폭에 맞춰 둥글게 한다.
        val split = side * PAUSE_SPLIT * rest
        val bar = (side - split) / 2f
        val round = (corner + (bar / 2f - corner) * rest).coerceAtMost(bar / 2f)
        val top = center.y - side / 2f
        drawRoundRect(ink, Offset(center.x - side / 2f, top), Size(bar, side), CornerRadius(round, round))
        drawRoundRect(ink, Offset(center.x + split / 2f, top), Size(bar, side), CornerRadius(round, round))
    }
    if (p < 1f) {
        val radius = size.minDimension / 2f - RING_OUTLINE_INSET.toPx()
        drawCircle(red.copy(alpha = RING_OUTLINE_ALPHA * (1f - p)), radius, style = Stroke(RING_OUTLINE.toPx()))
    }
}

@Composable
private fun ElapsedLabel(recording: Boolean, paused: Boolean, elapsedMillis: () -> Long, surface: SurfaceStyle) {
    val latest by rememberUpdatedState(elapsedMillis)
    val shown = remember { mutableLongStateOf(0L) }
    LaunchedEffect(recording) {
        if (!recording) {
            shown.longValue = 0L
            return@LaunchedEffect
        }
        while (true) {
            val now = latest().coerceAtLeast(0L)
            shown.longValue = now
            delay(TICK_MILLIS - now % TICK_MILLIS)
        }
    }
    ThemedText(
        elapsedText(shown.longValue),
        style = TextStyle(
            color = if (recording && !paused) surface.contentColor else surface.muted(ELAPSED_MUTED),
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
        ),
        maxLines = 1,
    )
}

/**
 * 소리 크기를 VU 미터처럼 따라간다. 커질 때는 빨리, 작아질 때는 천천히 따라가서 말소리 사이사이에 링이 떨리지 않는다.
 * 그리기 단계에서 [LoopClock]의 초를 받아 쓴다. [KHoldToRecordButton]도 같이 쓴다.
 */
internal class LevelSmoother {
    private var value = 0f
    private var last = -1f

    fun next(seconds: Float, target: Float): Float {
        val goal = target.coerceIn(0f, 1f)
        val dt = if (last < 0f) 0f else (seconds - last).coerceIn(0f, MAX_STEP_SECONDS)
        last = seconds
        val tau = if (goal > value) ATTACK_SECONDS else RELEASE_SECONDS
        value += (goal - value) * (1f - exp(-dt / tau))
        return value
    }

    fun reset() {
        value = 0f
        last = -1f
    }
}

private val RECORD_SIZE = 72.dp

// 소리가 클 때 고리가 버튼 밖으로 지름의 22%쯤(72dp면 16dp) 번지므로 시간 글자는 그보다 아래에 둔다.
private val TIME_GAP = 20.dp

private val RING_OUTLINE = 2.dp
private val RING_OUTLINE_INSET = 4.dp
private const val RECORD_PRESS_SCALE = 0.92f
private const val RECORD_DISABLED_ALPHA = 0.38f
private const val MORPH_DAMPING = 0.75f
private const val RECORD_HALO_ALPHA = 0.25f
private const val RECORD_HALO_GROW = 0.45f
private const val DOT_FRACTION = 0.42f
private const val SQUARE_FRACTION = 0.32f
private const val SQUARE_CORNER = 0.2f
private const val RING_OUTLINE_ALPHA = 0.35f
private const val ELAPSED_MUTED = 0.6f
private const val PAUSED_ALPHA = 0.6f
private const val PAUSE_SPLIT = 0.3f
private const val TICK_MILLIS = 1_000L
private const val ATTACK_SECONDS = 0.05f
private const val RELEASE_SECONDS = 0.25f
private const val MAX_STEP_SECONDS = 0.1f

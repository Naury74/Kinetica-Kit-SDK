package com.naury.kinetica.ui

import android.icu.text.MeasureFormat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * [KSeekBar]의 구간(챕터). 구간은 시작 시각만 정하고, 다음 구간 시작이나 영상 끝에서 끝난다.
 *
 * @property startMillis 구간 시작(밀리초). 0 이하나 길이 이상이면 경계를 그리지 않는다.
 * @property title 구간 이름. null이면 이름 없이 경계만 그린다.
 */
@Immutable
public class KSeekChapter(public val startMillis: Long, public val title: String? = null) {
    override fun equals(other: Any?): Boolean = other is KSeekChapter && other.startMillis == startMillis && other.title == title

    override fun hashCode(): Int = startMillis.hashCode() * 31 + title.hashCode()

    override fun toString(): String = "KSeekChapter(startMillis=$startMillis, title=$title)"

    public companion object {
        /** 장면 시작 시각(밀리초) 목록을 이름 없는 구간으로 바꾼다. 순서는 상관없다. */
        public fun starts(startsMillis: List<Long>): List<KSeekChapter> = startsMillis.map { KSeekChapter(it) }
    }
}

/**
 * 영상과 음악의 탐색 막대. 재생 위치, 미리 받아 둔 구간(버퍼), 구간 경계 틈을 그리고 아래에 경과·남은 시간과 지금 구간 이름을 보여 준다.
 * 끌거나 탭하면 그 위치로 이동하고, 끄는 동안 막대가 굵어지고 손잡이가 커지며 손잡이 위에 [thumbnail] 미리 보기가 뜬다.
 * 가로로 움직이기 시작해야 끌기로 보므로 세로 목록 안에서도 스크롤을 막지 않는다. 터치 높이는 48dp이고 RTL에서는 오른쪽부터 찬다.
 *
 * 키보드 좌우 방향키로 [keyStepMillis]씩, Home·End 키로 처음·끝으로 옮긴다. TalkBack은 진행 범위와 값 설정 동작으로 조절하고
 * "1분 20초 / 3분"처럼 읽으며, 구간이 둘 이상이면 이전·다음 구간 동작이 붙는다.
 *
 * 끌기 한 번은 [onSeekStart] 한 번, [onValueChange] 여러 번, [onValueChangeFinished] 한 번으로 알린다. 탭, 키보드, TalkBack도
 * 같은 순서로 한 번씩 부른다. 끄는 동안에는 [positionMillis]가 바뀌어도 손가락 위치를 그린다.
 *
 * ```kotlin
 * KSeekBar(
 *     player.positionMillis, player.durationMillis, { scrub = it },
 *     onSeekStart = player::pause, onValueChangeFinished = { player.seekTo(scrub); player.play() },
 *     bufferedMillis = player.bufferedMillis, chapters = KSeekChapter.starts(sceneStarts),
 * )
 * ```
 *
 * @param positionMillis 재생 위치(밀리초). 0..[durationMillis] 밖이면 가까운 끝으로 그린다.
 * @param durationMillis 전체 길이(밀리초). 0 이하면 길이를 모르는 것으로 보고 막대를 비운 채 입력을 받지 않는다.
 * @param onValueChange 사용자가 고른 위치(밀리초, 0..[durationMillis])
 * @param onSeekStart 끌기나 탭이 시작될 때 한 번. 재생을 잠시 멈출 때 쓴다.
 * @param onValueChangeFinished 손을 떼거나 탭, 키보드, TalkBack으로 옮긴 뒤 한 번
 * @param bufferedMillis 미리 받아 둔 구간 끝(밀리초). [positionMillis]보다 작으면 그리지 않는다.
 * @param chapters 구간. 비우면 한 줄 막대다.
 * @param enabled false면 입력을 받지 않고 흐리게 그린다.
 * @param showTime false면 아래 시간 줄을 그리지 않는다.
 * @param keyStepMillis 방향키 한 번에 움직일 시간(밀리초). 1 미만이면 [IllegalArgumentException]을 던진다.
 * @param thumbnail 끄는 동안 손잡이 위에 띄울 미리 보기. 끄는 위치(밀리초)를 받는다. null이면 띄우지 않는다.
 * @param label TalkBack이 읽는 이름. null이면 기본 이름("재생 위치")이다.
 * @param stateDescription 위치와 길이(밀리초)를 받아 TalkBack이 읽을 상태 글자를 돌려준다. 위치는 초 단위로 내려 주고 초가 바뀔 때만 부른다.
 *   [durationMillis]가 20초보다 짧으면 길이의 1/20 단위로 내려 주되, 재생 중에는 초가 바뀔 때만, 사용자가 옮기거나 위치가 멈추면 그 위치로 부른다.
 *   null이면 "1분 20초 / 3분" 꼴이고, 20초보다 짧으면 "0.3초 / 6초"처럼 소수 한 자리까지 읽는다.
 * @param excludeSystemGestures true면 막대를 시스템 제스처에서 빼서 화면 가장자리에서 끌어도 뒤로 가기가 되지 않는다.
 */
@Composable
public fun KSeekBar(
    positionMillis: Long,
    durationMillis: Long,
    onValueChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onSeekStart: (() -> Unit)? = null,
    onValueChangeFinished: (() -> Unit)? = null,
    bufferedMillis: Long = 0L,
    chapters: List<KSeekChapter> = emptyList(),
    enabled: Boolean = true,
    showTime: Boolean = true,
    keyStepMillis: Long = 5_000L,
    thumbnail: (@Composable (positionMillis: Long) -> Unit)? = null,
    accent: Color = KineticaTheme.colors.accent,
    surface: SurfaceStyle = KineticaTheme.surface,
    label: String? = null,
    stateDescription: ((positionMillis: Long, durationMillis: Long) -> String)? = null,
    excludeSystemGestures: Boolean = true,
) {
    require(keyStepMillis >= 1L) { "keyStepMillis는 1 이상이어야 합니다." }
    val scope = rememberCoroutineScope()
    val model = remember { SeekModel() }
    val duration = durationMillis.coerceAtLeast(0L)
    model.duration = duration
    model.position = positionMillis
    model.onChange = onValueChange
    model.onStart = onSeekStart
    model.onFinished = onValueChangeFinished
    model.keyStep = keyStepMillis
    val marks = remember(chapters, duration) { seekMarks(chapters, duration) }
    model.marks = marks
    model.markFractions = remember(marks, duration) { FloatArray(marks.size) { marks[it].toFloat() / duration } }
    model.reduced = isReducedMotion()
    val active = enabled && duration > 0L
    LaunchedEffect(positionMillis) {
        // 비동기로 옮기는 플레이어는 손을 뗀 뒤에도 옛 위치를 몇 번 더 넘기므로, 고른 위치 가까이 왔을 때만 손을 뗀 위치를 내려놓는다.
        val held = model.pending
        if (held != null && abs(positionMillis - held) <= PENDING_NEAR_MS) model.pending = null
    }
    LaunchedEffect(model.pending) {
        if (model.pending != null) {
            delay(PENDING_HOLD_MS)
            model.pending = null
        }
    }
    // 끄는 도중 꺼지면 터치 처리가 빠지며 끝을 알리지만, 남은 끄기 표시는 여기서도 한 번 더 정리한다.
    LaunchedEffect(active) { if (!active) model.cancelDrag() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val a11y = rememberSeekA11y(model, label, stateDescription, active)
    val paint = SeekPaint(
        if (active) accent else surface.contentColor.copy(alpha = DISABLED_ALPHA),
        progressTrackColor(accent, surface),
        accent.copy(alpha = accent.alpha * BUFFER_ALPHA),
    )
    val bar = Modifier
        .fillMaxWidth()
        .height(BAR_TOUCH)
        .then(if (excludeSystemGestures) Modifier.systemGestureExclusion() else Modifier)
        .seekSemantics(model, a11y)
        .onFocusChanged { scope.launch { model.grabTo(if (it.isFocused) 1f else 0f) } }
        .focusable(active)
        .onKeyEvent { active && it.type == KeyEventType.KeyDown && model.key(it.key, rtl) }
        .then(if (active) Modifier.pointerInput(model, rtl) { seekGesture(model, rtl, scope) } else Modifier)
        .drawBehind { drawSeekBar(model, bufferedMillis, rtl, paint) }
    // 호스트 수정자(testTag 등)가 조절 동작이 있는 노드를 가리키도록, 막대 노드를 바깥 틀에 합친다. 시간 줄은 TalkBack에서 숨겨 합쳐지지 않는다.
    Column(modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        SeekTrack(model, bar, thumbnail, surface)
        if (showTime) SeekTimes(model, chapters, surface)
    }
}

/**
 * TalkBack에 알릴 위치. 초 단위로 내리되, 짧은 길이에서는 접근성 조절 한 번(길이의 1/20)보다 거칠면 앞으로 조절해도 같은 자리로
 * 내려가 움직이지 않으므로 [seekStep]으로 촘촘하게 내린다. 재생 중에 잦은 변화를 모두 읽지 않도록, 사용자가 옮기는 중이 아니면
 * 초가 바뀌거나 [SETTLE_MS] 동안 멈췄을 때만 따라간다.
 */
@Composable
private fun rememberSpokenMs(model: SeekModel): Long {
    val exact by remember(model) { derivedStateOf { model.spokenMs() } }
    val moving by remember(model) { derivedStateOf { model.scrub != null || model.pending != null } }
    val settled = remember(model) { mutableLongStateOf(exact) }
    val follow = moving || exact / SEEK_SECOND_MS != settled.longValue / SEEK_SECOND_MS
    LaunchedEffect(exact, moving) {
        // 구성할 때 정한 값을 쓴다. 호스트가 옮긴 위치를 바로 돌려주면 이 효과가 돌 때는 이미 옮기는 중이 아니다.
        if (!follow) delay(SETTLE_MS)
        settled.longValue = exact
    }
    return if (follow) exact else settled.longValue
}

/** 막대 접근성 정보. 상태 글자는 알릴 위치([rememberSpokenMs])가 바뀔 때만 다시 만들어 끄는 프레임마다 TalkBack에 알리지 않는다. */
@Composable
private fun rememberSeekA11y(
    model: SeekModel,
    label: String?,
    stateDescription: ((positionMillis: Long, durationMillis: Long) -> String)?,
    active: Boolean,
): SeekA11y {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.WIDE) }
    val shown = rememberSpokenMs(model)
    val duration = model.duration
    val tenths = seekStep(duration) < SEEK_SECOND_MS
    val stateText = stateDescription?.invoke(shown, duration) ?: stringResource(
        R.string.kinetica_ui_seek_state,
        remember(format, shown, tenths) { spokenDuration(shown, format, tenths) },
        remember(format, duration, tenths) { spokenDuration(duration, format, tenths) },
    )
    return SeekA11y(
        label ?: stringResource(R.string.kinetica_ui_waveform_position),
        stateText,
        stringResource(R.string.kinetica_ui_seek_previous_chapter),
        stringResource(R.string.kinetica_ui_seek_next_chapter),
        active,
        shown,
    )
}

/** 탐색 막대의 값과 동작. 구성할 때마다 최신 인자를 받으므로, 한 번 만든 터치 처리 코루틴에서도 지금 값과 콜백을 쓴다. */
internal class SeekModel {
    var duration by mutableLongStateOf(0L)
    var position by mutableLongStateOf(0L)
    var keyStep = DEFAULT_KEY_STEP
    var onChange: (Long) -> Unit = {}
    var onStart: (() -> Unit)? = null
    var onFinished: (() -> Unit)? = null
    var marks: List<Long> = emptyList()

    /** [marks]를 길이로 나눈 값(0..1). 그릴 때 프레임마다 만들지 않도록 구성할 때 한 번 만든다. */
    var markFractions: FloatArray = FloatArray(0)
    var reduced = false

    /** 끄는 위치. 끌지 않으면 null이다. */
    var scrub by mutableStateOf<Long?>(null)

    /** 손을 뗀 위치. 호스트가 새 재생 위치를 넘기기 전까지 뒤로 튀지 않게 잠시 그린다. */
    var pending by mutableStateOf<Long?>(null)

    val grab = Animatable(0f)

    fun shownMs(): Long = (scrub ?: pending ?: position).coerceIn(0L, duration)

    /** [shownMs]를 [seekStep] 단위로 내린 값. 끝에 닿으면 끝이다. */
    fun spokenMs(): Long {
        val step = seekStep(duration)
        val shown = shownMs()
        return if (shown >= duration) duration else shown / step * step
    }

    fun fraction(ms: Long): Float = if (duration <= 0L) 0f else (ms.coerceIn(0L, duration).toFloat() / duration)

    fun msAt(fraction: Float): Long = (fraction.coerceIn(0f, 1f) * duration).toLong()

    suspend fun grabTo(target: Float) {
        if (reduced) grab.snapTo(target) else grab.animateTo(target, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
    }

    fun start() {
        onStart?.invoke()
    }

    fun drag(ms: Long) {
        scrub = ms
        onChange(ms)
    }

    fun finish() {
        pending = scrub
        scrub = null
        onFinished?.invoke()
    }

    /** 끄던 중이면 [finish]로 끝을 알린다. 이미 끝났으면 아무것도 하지 않아 [onFinished]가 짝을 넘어 불리지 않는다. */
    fun cancelDrag() {
        if (scrub != null) finish()
    }

    /** 탭, 키보드, TalkBack처럼 한 번에 옮기는 이동 */
    fun jump(ms: Long): Boolean {
        val target = ms.coerceIn(0L, duration)
        start()
        drag(target)
        finish()
        return true
    }

    fun key(key: Key, rtl: Boolean): Boolean {
        val now = shownMs()
        return when (key) {
            Key.DirectionRight -> jump(now + if (rtl) -keyStep else keyStep)
            Key.DirectionLeft -> jump(now + if (rtl) keyStep else -keyStep)
            Key.MoveHome -> jump(0L)
            Key.MoveEnd -> jump(duration)
            else -> false
        }
    }

    /** 다음([forward]) 또는 이전 구간 시작으로 옮긴다. 이전은 지금 구간 시작에서 [CHAPTER_BACK_SLACK_MS] 넘게 지났으면 지금 구간 시작이다. */
    fun chapterJump(forward: Boolean): Boolean {
        val now = shownMs()
        val starts = listOf(0L) + marks
        val target = if (forward) {
            marks.firstOrNull { it > now } ?: return false
        } else {
            starts.lastOrNull { it < now - CHAPTER_BACK_SLACK_MS } ?: 0L
        }
        return jump(target)
    }
}

/** TalkBack에 알리는 위치의 단위(밀리초). 접근성 조절 한 번에 움직이는 길이의 1/20을 넘지 않는 1초 이하 값이다. */
internal fun seekStep(duration: Long): Long = (duration / ACCESSIBILITY_STEPS).coerceIn(1L, SEEK_SECOND_MS)

/** [chapters]에서 막대 안쪽(0과 [duration] 사이) 경계만 골라 정렬한다. */
internal fun seekMarks(chapters: List<KSeekChapter>, duration: Long): List<Long> =
    chapters.map { it.startMillis }.filter { it in 1 until duration }.distinct().sorted()

/** [ms] 시각이 속한 구간. 시작이 가장 늦으면서 [ms] 이하인 구간이다. */
internal fun chapterAt(chapters: List<KSeekChapter>, ms: Long): KSeekChapter? =
    chapters.filter { it.startMillis <= ms }.maxByOrNull { it.startMillis }

/** 막대 접근성 정보. [shownMs]는 [seekStep] 단위로 내린 위치라 끄는 동안 프레임마다 바뀌지 않는다. */
internal class SeekA11y(
    val label: String,
    val state: String,
    val previous: String,
    val next: String,
    val enabled: Boolean,
    val shownMs: Long,
)

private fun Modifier.seekSemantics(model: SeekModel, a11y: SeekA11y): Modifier {
    val info = ProgressBarRangeInfo(a11y.shownMs.toFloat(), 0f..model.duration.coerceAtLeast(1L).toFloat())
    val chapters = model.marks.isNotEmpty()
    return semantics {
        contentDescription = a11y.label
        stateDescription = a11y.state
        progressBarRangeInfo = info
        if (!a11y.enabled) disabled()
        setProgress { target -> a11y.enabled && model.jump(target.toLong()) }
        if (a11y.enabled && chapters) {
            customActions = listOf(
                CustomAccessibilityAction(a11y.previous) { model.chapterJump(forward = false) },
                CustomAccessibilityAction(a11y.next) { model.chapterJump(forward = true) },
            )
        }
    }
}

/**
 * 가로로 터치 슬롭을 넘으면 끌기로, 움직이지 않고 떼면 탭으로 본다. 세로로 먼저 움직이면 부모 스크롤에 넘긴다.
 */
private suspend fun PointerInputScope.seekGesture(model: SeekModel, rtl: Boolean, scope: CoroutineScope) {
    awaitEachGesture {
        val down = awaitFirstDown()
        val width = size.width.toFloat()
        val inset = THUMB_GRABBED.toPx()
        val usable = (width - inset * 2).coerceAtLeast(1f)
        fun msAt(x: Float): Long = model.msAt(((if (rtl) width - x else x) - inset) / usable)
        val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
        if (start == null) {
            val up = currentEvent.changes.firstOrNull { it.id == down.id }
            if (up != null && !up.pressed && !up.isConsumed) model.jump(msAt(up.position.x))
            return@awaitEachGesture
        }
        model.start()
        scope.launch { model.grabTo(1f) }
        // 끄는 도중 enabled가 꺼지거나 길이가 0이 되어 이 코루틴이 취소돼도 onSeekStart의 짝인 끝 알림을 보낸다.
        try {
            model.drag(msAt(start.position.x))
            horizontalDrag(start.id) { change ->
                model.drag(msAt(change.position.x))
                change.consume()
            }
        } finally {
            scope.launch { model.grabTo(0f) }
            model.cancelDrag()
        }
    }
}

private val BAR_TOUCH = 48.dp
private const val DISABLED_ALPHA = 0.3f
private const val BUFFER_ALPHA = 0.35f
private const val PENDING_HOLD_MS = 1_500L
private const val PENDING_NEAR_MS = 1_000L
private const val SETTLE_MS = 500L

// Compose는 steps를 정하지 않은 진행 범위를 접근성 조절 한 번에 1/20씩 움직인다.
private const val ACCESSIBILITY_STEPS = 20L
private const val DEFAULT_KEY_STEP = 5_000L
private const val CHAPTER_BACK_SLACK_MS = 3_000L

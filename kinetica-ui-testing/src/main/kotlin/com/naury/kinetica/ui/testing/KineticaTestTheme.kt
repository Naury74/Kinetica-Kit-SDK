package com.naury.kinetica.ui.testing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.ComposeTestRule
import com.naury.kinetica.ui.KineticaTheme
import com.naury.kinetica.ui.LocalKineticaReducedMotion
import com.naury.kinetica.ui.SurfaceStyle
import com.naury.kinetica.ui.SurfaceStyles

/**
 * 테스트용 [KineticaTheme]. 기본값으로 단색 표면([SurfaceStyles.CleanLight] 또는 [SurfaceStyles.CleanDark])을 써서 글래스 블러를
 * 기록하지 않고, [LocalKineticaReducedMotion]을 true로 두어 열고 닫기, 눌림, 등장, 반복 효과를 '애니메이션 삭제'처럼 바로 끝낸다.
 * 기기의 '애니메이션 삭제' 설정과 상관없이 같게 동작하므로 결과가 기기마다 달라지지 않는다.
 *
 * 컴포넌트에 `surface`를 직접 넘긴 곳은 그 값이 이긴다. 그런 곳까지 단색으로 바꾸려면 호스트가 표면을 테마에서 읽게 만든다.
 *
 * @param darkTheme 어두운 단색 표면을 쓸지. [surface]를 직접 주면 쓰이지 않는다.
 * @param surface 기본 표면 스타일
 * @param reducedMotion true면 애니메이션을 줄인다. 실제 움직임을 시험하려면 false를 준다.
 */
@Composable
public fun KineticaTestTheme(
    darkTheme: Boolean = false,
    surface: SurfaceStyle = if (darkTheme) SurfaceStyles.CleanDark else SurfaceStyles.CleanLight,
    reducedMotion: Boolean = true,
    content: @Composable () -> Unit,
) {
    KineticaTheme(darkTheme = darkTheme, surface = surface) {
        CompositionLocalProvider(LocalKineticaReducedMotion provides reducedMotion, content = content)
    }
}

/**
 * [content]를 [KineticaTestTheme]으로 감싸 그린다. `setContent { KineticaTestTheme { content() } }`와 같다.
 *
 * @param reducedMotion [KineticaTestTheme]의 같은 이름 파라미터
 */
public fun ComposeContentTestRule.setKContent(reducedMotion: Boolean = true, content: @Composable () -> Unit) {
    setContent { KineticaTestTheme(reducedMotion = reducedMotion, content = content) }
}

/**
 * 시계를 멈추고(`mainClock.autoAdvance = false`) [millis]만큼 넘긴다. 먼저 `waitForIdle()`로 밀린 재구성을 끝낸 뒤 넘기므로,
 * 바로 전에 바꾼 상태에서 시작한 애니메이션도 0ms부터 계산된다. [stepMillis]씩 넘기며 매번 밀린 재구성과 코루틴을 끝내고,
 * 마지막에 [stepMillis]보다 짧게 남은 조각은 프레임 길이로 올려 잡지 않아 정확히 [millis]만 넘긴다. 시계는 멈춘 채로 남는다.
 *
 * 반복 애니메이션(로딩 표시, 물결 진행, 생각 중 표시, 반복 효과)이나 매초 바뀌는 시계가 화면에 있으면 자동으로 흐르는 시계에서
 * `waitForIdle()`이 끝나지 않거나 오래 걸릴 수 있다. 또 자동으로 흐르는 시계에서는 기다리는 동안 가상 시간이 시간 제한 끝까지 흘러
 * 스낵바와 아일랜드 알림이 확인하기도 전에 닫힌다. 그런 화면은 시계를 멈추고 이 함수로 필요한 만큼만 넘긴다.
 *
 * 한 단계마다 `waitForIdle()`을 한 번 부르므로 [millis]가 길면 느리다. 10초를 넘기는데 그 사이 일어나는 일을 프레임마다 볼 필요가 없으면
 * [stepMillis]를 키운다(예: 250).
 *
 * @param millis 넘길 시간(ms). 0 이상이어야 하고, 아니면 [IllegalArgumentException]을 던진다.
 * @param stepMillis 한 번에 넘길 시간(ms). 1 이상이어야 하고, 아니면 [IllegalArgumentException]을 던진다. 기본은 한 프레임(16ms)이다.
 */
public fun ComposeTestRule.advanceKTime(millis: Long, stepMillis: Long = FRAME_MS) {
    require(millis >= 0) { "millis는 0 이상이어야 한다: $millis" }
    require(stepMillis >= 1) { "stepMillis는 1 이상이어야 한다: $stepMillis" }
    mainClock.autoAdvance = false
    waitForIdle()
    // 한 번에 넘기면 그 사이 코루틴이 바꾼 상태(알림 닫힘 등)에서 시작할 애니메이션과 창 정리가 다음 호출로 밀린다.
    // 단계마다 밀린 일을 끝내면 실제 기기처럼 한 흐름으로 이어진다. 시계가 멈춰 있어 waitForIdle 동안 시간은 흐르지 않는다.
    var left = millis
    while (left > 0) {
        val step = minOf(stepMillis, left)
        // 테스트 시계는 프레임 길이의 배수로만 넘어가므로, 짧은 조각은 올림되지 않게 프레임 길이를 무시한다.
        mainClock.advanceTimeBy(step, ignoreFrameDuration = step % FRAME_MS != 0L)
        waitForIdle()
        left -= step
    }
}

private const val FRAME_MS = 16L

/**
 * 시계를 멈춘 채 [block]을 실행하고, 끝나면(예외가 나도) 시계 자동 진행을 원래대로 돌린다. 안에서는 [advanceKTime]으로 시간을 넘긴다.
 * 무한 애니메이션이 있는 화면을 그릴 때는 `setContent`도 이 안에서 부른다.
 */
public inline fun <R> ComposeTestRule.withKPausedClock(block: () -> R): R {
    val before = mainClock.autoAdvance
    mainClock.autoAdvance = false
    try {
        return block()
    } finally {
        mainClock.autoAdvance = before
    }
}

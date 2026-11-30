@file:JvmName("KineticaMaterial")

package com.naury.kinetica.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// kinetica-ui는 Material 3를 compileOnly로만 본다. 이 파일의 함수는 호스트에 Material 3가 있을 때만 부를 수 있고,
// 다른 클래스는 Material 3 타입을 참조하지 않아 Material 3 없는 앱에서도 그대로 동작한다.

/**
 * Material 3 색 체계에서 키트 색을 만든다. 강조색은 `primary`와 `onPrimary`, 위험 색은 `error`와 `onError`를 짝으로 쓴다.
 * Material 3는 이 짝이 밝은 테마와 다크 테마 모두에서 4.5:1 이상이 되도록 정하므로, 채운 버튼이 색을 고치지 않고 그대로 칠한다.
 * 짝의 대비가 [LocalKineticaFillContrast]에 못 미치는 직접 만든 색 체계라면 채운 면만 기준을 막 넘는 만큼 고쳐 칠한다.
 * 동적 색(`dynamicLightColorScheme`, `dynamicDarkColorScheme`)에서 만든 색 체계도 그대로 넘긴다.
 *
 * Material 3에는 성공 색이 없으므로 스위치와 밀어서 확인하기에 쓰는 [positive]와 [onPositive]는 따로 받는다.
 * 이 함수를 부르려면 호스트가 `androidx.compose.material3:material3`에 의존해야 한다.
 *
 * ```kotlin
 * KineticaTheme(colors = KineticaColors.from(MaterialTheme.colorScheme)) { App() }
 * ```
 *
 * @param colorScheme 호스트의 Material 3 색 체계. 보통 `MaterialTheme.colorScheme`
 * @param positive 긍정 동작 색. 기본값은 [KineticaColors]의 기본 초록이다.
 * @param onPositive [positive]로 채운 면 위 글자 색
 */
public fun KineticaColors.Companion.from(
    colorScheme: ColorScheme,
    positive: Color = Color(DEFAULT_POSITIVE),
    onPositive: Color = Color.White,
): KineticaColors = KineticaColors(
    accent = colorScheme.primary,
    onAccent = colorScheme.onPrimary,
    positive = positive,
    destructive = colorScheme.error,
    onDestructive = colorScheme.onError,
    onPositive = onPositive,
)

/**
 * Material 3 색 체계로 만든 단색 표면. 카드와 판은 `surfaceContainer`, 화면 바탕은 `surface`, 글자는 `onSurface`,
 * 보조 글자는 `onSurfaceVariant`, 트랙과 올라온 면은 `surfaceContainerHighest`로 칠한다. 밝기는 색 체계를 따르므로
 * 다크 색 체계를 넘기면 어두운 표면이 된다. 밝은 표면은 옅은 그림자(1dp)를 주고, 어두운 표면은 그림자 없이 색으로 구분한다.
 * 이 함수를 부르려면 호스트가 `androidx.compose.material3:material3`에 의존해야 한다.
 *
 * ```kotlin
 * KineticaTheme(surface = SurfaceStyles.material(MaterialTheme.colorScheme)) { App() }
 * ```
 */
public fun SurfaceStyles.material(colorScheme: ColorScheme): SurfaceStyle {
    val dark = colorScheme.onSurface.luminance() > DARK_INK_LUMINANCE
    return SurfaceStyle.Solid(
        color = colorScheme.surfaceContainer,
        contentColor = colorScheme.onSurface,
        background = colorScheme.surface,
        elevation = if (dark) 0.dp else 1.dp,
        contentMuted = colorScheme.onSurfaceVariant,
        raised = colorScheme.surfaceContainerHighest,
    )
}

/** Material 3의 [SnackbarResult]로 옮긴다. [KSnackbarResult.Action]은 [SnackbarResult.ActionPerformed]다. */
public fun KSnackbarResult.toSnackbarResult(): SnackbarResult = when (this) {
    KSnackbarResult.Action -> SnackbarResult.ActionPerformed
    KSnackbarResult.Dismissed -> SnackbarResult.Dismissed
}

/**
 * Material 3 [SnackbarHostState]에 들어온 스낵바를 [KSnackbarHost] 모양으로 보여 준다. 호스트는 지금처럼
 * `hostState.showSnackbar(...)`를 부르고 [SnackbarResult]를 받으면 되고, Material `SnackbarHost` 자리에 이 함수를 둔다.
 * 동작 버튼을 누르면 [SnackbarResult.ActionPerformed], 시간이 지나거나 쓸어 닫거나 닫기 링을 누르면 [SnackbarResult.Dismissed]가 돌아간다.
 *
 * 표시 시간은 [SnackbarDuration.Short]가 4초, [SnackbarDuration.Long]이 10초이고, [SnackbarDuration.Indefinite]는 닫을 때까지 보인다.
 * TalkBack 사용자가 접근성 설정에서 시간을 늘렸으면 그 값을 따른다. 닫기 링은 늘 있으므로 `withDismissAction`은 따로 보지 않는다.
 * 호스트가 `currentSnackbarData?.dismiss()`로 먼저 닫으면 Kinetica 스낵바도 함께 닫힌다.
 * [modifier], [bottomOffset], [surface], [inline], [fillWidth], [actionColor]는 [KSnackbarHost]와 뜻이 같다.
 * 이 함수를 부르려면 호스트가 `androidx.compose.material3:material3`에 의존해야 한다.
 *
 * ```kotlin
 * val snackbar = remember { SnackbarHostState() }
 * Scaffold(snackbarHost = { KMaterialSnackbarHost(snackbar) }) { … }
 * scope.launch { if (snackbar.showSnackbar("삭제함", "되돌리기") == SnackbarResult.ActionPerformed) undo() }
 * ```
 *
 * @param statusOf 스낵바마다 상태 아이콘 종류를 고른다. 직접 만든 [SnackbarVisuals]에 담은 값을 꺼낼 때 쓴다.
 */
@Composable
public fun KMaterialSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    bottomOffset: Dp = 0.dp,
    surface: SurfaceStyle = KineticaTheme.surface,
    inline: Boolean = false,
    fillWidth: Boolean = false,
    actionColor: Color = Color.Unspecified,
    statusOf: (SnackbarVisuals) -> KStatus = { KStatus.Neutral },
) {
    val state = rememberKSnackbarState()
    val data = hostState.currentSnackbarData
    val latestStatus = rememberUpdatedState(statusOf)
    LaunchedEffect(data) {
        if (data == null) return@LaunchedEffect
        val visuals = data.visuals
        val result = state.show(visuals.message, visuals.actionLabel, visuals.duration.toMillis(), latestStatus.value(visuals))
        if (result == KSnackbarResult.Action) data.performAction() else data.dismiss()
    }
    KSnackbarHost(state, modifier, bottomOffset, surface, inline, fillWidth, actionColor)
}

private fun SnackbarDuration.toMillis(): Long = when (this) {
    SnackbarDuration.Short -> SHORT_SNACKBAR_MS
    SnackbarDuration.Long -> LONG_SNACKBAR_MS
    SnackbarDuration.Indefinite -> Long.MAX_VALUE
}

private const val DARK_INK_LUMINANCE = 0.5f
private const val SHORT_SNACKBAR_MS = 4_000L
private const val LONG_SNACKBAR_MS = 10_000L

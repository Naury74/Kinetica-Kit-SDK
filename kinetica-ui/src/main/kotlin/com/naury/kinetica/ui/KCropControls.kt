package com.naury.kinetica.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * [KImageCropper] 아래에 두는 도구 모음. 미세 회전 다이얼, 90° 돌리기, 비율 칩, 좌우 뒤집기, 되돌리기 버튼이 한 묶음이다.
 * 일부만 쓰거나 배치를 바꾸려면 [KCropState]의 함수로 직접 만든다.
 *
 * @param aspects 칩으로 보여 줄 비율. 비우면 칩 줄을 그리지 않는다. 지금 비율이 목록에 없으면 어느 칩도 고르지 않은 채로 보인다.
 * @param showAngle false면 미세 회전 다이얼을 그리지 않는다.
 * @param accent 고른 칩과 바뀐 다이얼 값의 색
 */
@Composable
public fun KCropControls(
    state: KCropState,
    modifier: Modifier = Modifier,
    aspects: List<KCropAspect> = KCropAspect.Defaults,
    showAngle: Boolean = true,
    enabled: Boolean = true,
    accent: Color = KineticaTheme.colors.accent,
    surface: SurfaceStyle = KineticaTheme.surface,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CONTROL_GAP)) {
        if (showAngle) {
            KDialSlider(
                state.angle,
                state::setAngle,
                label = stringResource(R.string.kinetica_ui_crop_straighten),
                valueRange = -MAX_CROP_ANGLE..MAX_CROP_ANGLE,
                formatValue = { "${it.roundToInt()}°" },
                tickEvery = 1f,
                majorEvery = ANGLE_MAJOR,
                snapThreshold = ANGLE_SNAP,
                enabled = enabled,
                accent = accent,
                surface = surface,
                changedThreshold = HALF_DEGREE,
            )
        }
        CropButtons(state, aspects, enabled, surface)
    }
}

/** 90° 돌리기, 비율 칩, 뒤집기, 되돌리기 한 줄 */
@Composable
private fun CropButtons(state: KCropState, aspects: List<KCropAspect>, enabled: Boolean, surface: SurfaceStyle) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CONTROL_GAP),
    ) {
        KIconButton(
            KIcons.Rotate,
            stringResource(R.string.kinetica_ui_crop_rotate),
            { state.rotateQuarter() },
            variant = KVariant.Text,
            tone = KTone.Neutral,
            enabled = enabled,
            surface = surface,
        )
        if (aspects.isNotEmpty()) {
            val labels = aspects.map { aspectLabel(it) }
            val index = aspects.indexOf(state.aspect)
            KChipGroup(
                labels,
                if (index >= 0) setOf(index) else emptySet(),
                { picked -> picked.firstOrNull()?.let { state.setAspect(aspects[it]) } },
                Modifier.weight(1f),
                enabled = enabled,
                // 판 위에서는 칩 그림자를 줄여 스크롤 영역 경계에서 네모로 잘려 보이지 않게 한다.
                surface = surface.forField(),
                wrap = false,
                fadeEdges = true,
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
        KIconButton(
            KIcons.Flip,
            stringResource(R.string.kinetica_ui_crop_flip),
            state::flip,
            variant = KVariant.Text,
            tone = KTone.Neutral,
            enabled = enabled,
            surface = surface,
        )
        KIconButton(
            KIcons.Undo,
            stringResource(R.string.kinetica_ui_crop_reset),
            state::reset,
            variant = KVariant.Text,
            tone = KTone.Neutral,
            enabled = enabled && state.isChanged,
            surface = surface,
        )
    }
}

@Composable
private fun aspectLabel(aspect: KCropAspect): String = when {
    aspect.isFree -> stringResource(R.string.kinetica_ui_crop_free)
    aspect.isOriginal -> stringResource(R.string.kinetica_ui_crop_original)
    else -> "${aspect.width}:${aspect.height}"
}

private val CONTROL_GAP = 8.dp
private const val ANGLE_MAJOR = 5f
private const val ANGLE_SNAP = 0.8f
private const val HALF_DEGREE = 0.5f

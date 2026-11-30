package com.naury.kinetica.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 원형 아이콘 버튼. 지름 [size] 안에 아이콘을 지름의 절반 크기(44dp면 22dp)로 가운데 놓고, 누르면 원 모양 [KIndication]이 덮인다.
 * 색 규칙은 [KButton]과 같다. 기본값 [KVariant.Glass]는 표면 원 위에 [SurfaceStyle.contentColor] 색 아이콘을 그린다.
 *
 * ```kotlin
 * KIconButton(Icons.Default.Share, "공유", onClick = ::share)
 * ```
 *
 * @param contentDescription TalkBack이 읽을 이름. 옆에 같은 뜻의 글자가 있어 읽을 필요가 없을 때만 null로 둔다.
 * @param size 버튼 지름. 터치 영역을 지키려면 44dp 이상을 권장한다. 32dp보다 작게 주면 32dp로 맞춘다.
 * @param enabled `false`면 누를 수 없고 흐리게 그린다.
 * @param variant 모양. 기본값은 [KVariant.Glass]다.
 * @param tone 색 역할. 기본값은 [KTone.Accent]다.
 * @param shape 버튼 모양. 기본값은 [KineticaShapes.button]이고(캡슐 토큰이면 원), 다른 모양을 주면 눌림 표시도 같은 모양으로 잘린다.
 *   크기는 [KIconButtonSizes]에 모아 두었다.
 * @param contentColor 아이콘 색. 지정하지 않으면 [variant]와 [tone]으로 정한다. 회색 보조 동작이라면 `surface.contentMuted`를 넘긴다.
 * @param checked null이 아니면 켜고 끄는 버튼으로 알린다. TalkBack은 [KIconToggleButton]처럼 '선택됨'과 '선택 안 됨'을 읽고,
 *   누르면 그대로 [onClick]을 부른다. 모양은 바꾸지 않으므로 켜진 상태는 [contentColor]나 아이콘으로 호스트가 보여 준다.
 */
@Composable
public fun KIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: KVariant = KVariant.Glass,
    tone: KTone = KTone.Accent,
    size: Dp = KMetrics.IconButton,
    enabled: Boolean = true,
    surface: SurfaceStyle = KineticaTheme.surface,
    shape: Shape = shapeFor { button },
    contentColor: Color = Color.Unspecified,
    checked: Boolean? = null,
) {
    KIconButton(
        rememberVectorPainter(
            icon,
        ),
        contentDescription, onClick, modifier, variant, tone, size, enabled, surface, shape, contentColor, checked,
    )
}

@Deprecated("바이너리 호환용", level = DeprecationLevel.HIDDEN)
@Composable
public fun KIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: KVariant = KVariant.Glass,
    tone: KTone = KTone.Accent,
    size: Dp = KMetrics.IconButton,
    enabled: Boolean = true,
    surface: SurfaceStyle = KineticaTheme.surface,
    shape: Shape = shapeFor { button },
    contentColor: Color = Color.Unspecified,
) {
    KIconButton(icon, contentDescription, onClick, modifier, variant, tone, size, enabled, surface, shape, contentColor, null)
}

@Deprecated("바이너리 호환용", level = DeprecationLevel.HIDDEN)
@Composable
public fun KIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: KVariant = KVariant.Glass,
    tone: KTone = KTone.Accent,
    size: Dp = KMetrics.IconButton,
    enabled: Boolean = true,
    surface: SurfaceStyle = KineticaTheme.surface,
    shape: Shape = shapeFor { button },
) {
    KIconButton(icon, contentDescription, onClick, modifier, variant, tone, size, enabled, surface, shape, Color.Unspecified)
}

/**
 * 아이콘으로 `painterResource`로 읽은 drawable 같은 [Painter]를 받는 [KIconButton]. 아이콘은 버튼 글자 색으로 칠하고, 그 밖의 규칙은 같다.
 *
 * ```kotlin
 * KIconButton(painterResource(R.drawable.ic_undo), "실행 취소", onClick = ::undo)
 * ```
 */
@Composable
public fun KIconButton(
    icon: Painter,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: KVariant = KVariant.Glass,
    tone: KTone = KTone.Accent,
    size: Dp = KMetrics.IconButton,
    enabled: Boolean = true,
    surface: SurfaceStyle = KineticaTheme.surface,
    shape: Shape = shapeFor { button },
    contentColor: Color = Color.Unspecified,
    checked: Boolean? = null,
) {
    IconButtonFrame(
        variant,
        tone,
        size,
        enabled,
        surface,
        shape,
        contentColor,
        contentDescription,
        onClick,
        modifier,
        checked,
    ) { ink, iconSize ->
        Image(icon, null, Modifier.size(iconSize), colorFilter = ColorFilter.tint(ink))
    }
}

@Deprecated("바이너리 호환용", level = DeprecationLevel.HIDDEN)
@Composable
public fun KIconButton(
    icon: Painter,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: KVariant = KVariant.Glass,
    tone: KTone = KTone.Accent,
    size: Dp = KMetrics.IconButton,
    enabled: Boolean = true,
    surface: SurfaceStyle = KineticaTheme.surface,
    shape: Shape = shapeFor { button },
    contentColor: Color = Color.Unspecified,
) {
    KIconButton(icon, contentDescription, onClick, modifier, variant, tone, size, enabled, surface, shape, contentColor, null)
}

@Deprecated("바이너리 호환용", level = DeprecationLevel.HIDDEN)
@Composable
public fun KIconButton(
    icon: Painter,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: KVariant = KVariant.Glass,
    tone: KTone = KTone.Accent,
    size: Dp = KMetrics.IconButton,
    enabled: Boolean = true,
    surface: SurfaceStyle = KineticaTheme.surface,
    shape: Shape = shapeFor { button },
) {
    KIconButton(icon, contentDescription, onClick, modifier, variant, tone, size, enabled, surface, shape, Color.Unspecified)
}

/**
 * 아이콘 대신 [content]를 그리는 [KIconButton]. 재생과 일시 정지 사이를 모양이 바뀌며 오가는 아이콘처럼 직접 그리는 아이콘에 쓴다.
 * 지름, 터치 영역, 눌림 표시, [checked] 규칙은 아이콘을 받는 [KIconButton]과 같다. [content]는 가운데 놓이고,
 * 아이콘 색은 [LocalKineticaContentColor]로 받는다. 지름의 절반 크기(48dp면 24dp)로 그리면 다른 아이콘 버튼과 크기가 맞는다.
 * 기본 [shape]인 [KineticaShapes.button]이 캡슐 토큰이면 원으로 그린다.
 *
 * ```kotlin
 * KIconButton(if (playing) "일시 정지" else "재생", onClick = ::toggle, size = 48.dp) {
 *     PlayPauseIcon(playing, Modifier.size(24.dp))
 * }
 * ```
 *
 * @param contentDescription TalkBack이 읽을 이름. [content] 안의 글자나 이름은 읽지 않으므로 여기에 준다.
 * @param checked null이 아니면 켜고 끄는 버튼으로 알리고, 누르면 그대로 [onClick]을 부른다.
 */
@Composable
public fun KIconButton(
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: KVariant = KVariant.Glass,
    tone: KTone = KTone.Accent,
    size: Dp = KMetrics.IconButton,
    enabled: Boolean = true,
    surface: SurfaceStyle = KineticaTheme.surface,
    shape: Shape = shapeFor { button },
    contentColor: Color = Color.Unspecified,
    checked: Boolean? = null,
    content: @Composable () -> Unit,
) {
    IconButtonFrame(
        variant,
        tone,
        size,
        enabled,
        surface,
        shape,
        contentColor,
        contentDescription,
        onClick,
        modifier,
        checked,
    ) { ink, _ ->
        // 버튼 이름은 contentDescription 하나로 정하므로 안쪽 내용은 TalkBack에 따로 내보내지 않는다.
        Box(Modifier.clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
            CompositionLocalProvider(LocalKineticaContentColor provides ink) { content() }
        }
    }
}

/**
 * 누를 수 있는 표면. 카드처럼 통째로 눌리는 요소에 쓴다. 눌림 표시는 [shape]으로 잘린다.
 * 안쪽 콘텐츠는 [LocalKineticaContentColor]로 색을 받는다.
 *
 * 안쪽에 둥근 요소(이미지, 버튼)를 넣을 때는 모서리 반지름을 바깥 반지름에서 안쪽 여백을 뺀 값으로 주면 모서리가 나란히 굽는다.
 * 예를 들어 24dp 카드 안에 12dp 여백으로 넣은 이미지는 12dp로 깎는다.
 *
 * ```kotlin
 * KSurface(onClick = { open(item) }, shape = RoundedCornerShape(24.dp)) { Row(Modifier.padding(12.dp)) { ... } }
 * ```
 *
 * @param onClickLabel TalkBack이 누르기 동작을 알릴 때 쓰는 이름
 * @param enabled `false`면 누를 수 없다. 모양은 그대로 둔다.
 * @param variant 모양. 기본값 [KVariant.Glass]는 [surface] 그대로 그린다. 카드라면 [KVariant.Elevated], [KVariant.Outlined],
 *   [KVariant.Tonal]도 어울린다.
 * @param tone 색 역할. [KVariant.Filled], [KVariant.Tonal], [KVariant.Outlined]에서 쓰는 색이다. 기본값은 [KTone.Neutral]이다.
 */
@Composable
public fun KSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = shapeFor { card },
    enabled: Boolean = true,
    onClickLabel: String? = null,
    surface: SurfaceStyle = KineticaTheme.surface,
    backdrop: GlassBackdrop? = LocalGlassBackdrop.current,
    variant: KVariant = KVariant.Glass,
    tone: KTone = KTone.Neutral,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = tone.colors(surface)
    val ink = variantContent(variant, tone, colors, surface)
    Box(
        modifier
            .then(
                if (variant ==
                    KVariant.Glass
                ) {
                    Modifier.kSurface(surface, shape, backdrop)
                } else {
                    Modifier.variantBackground(variant, colors, surface, shape)
                },
            )
            .clip(shape)
            .clickable(null, KIndication(shape, ink), enabled, onClickLabel, Role.Button, onClick),
    ) {
        CompositionLocalProvider(LocalKineticaContentColor provides ink) { content() }
    }
}

/** [KIconButton] 겉모양과 누르기 처리. [content]는 (아이콘 색, 권장 아이콘 크기)를 받는다. */
@Composable
private fun IconButtonFrame(
    variant: KVariant,
    tone: KTone,
    size: Dp,
    enabled: Boolean,
    surface: SurfaceStyle,
    shape: Shape,
    contentColor: Color,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier,
    checked: Boolean?,
    content: @Composable (Color, Dp) -> Unit,
) {
    val diameter = size.coerceAtLeast(MIN_ICON_BUTTON)
    val colors = tone.colors(surface)
    val ink = contentColor.takeIf { it.isSpecified } ?: buttonInk(variant, tone, colors, surface, INK_GRAPHIC_CONTRAST)
    Box(
        modifier
            .graphicsLayer { alpha = if (enabled) 1f else DISABLED_ALPHA }
            .size(diameter)
            .variantBackground(variant, colors, surface, shape)
            .clip(shape)
            .pressOrToggle(checked, KIndication(shape, ink, PRESS_ALPHA), enabled, onClick)
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        content(ink, diameter / 2)
    }
}

/**
 * [checked]가 null이면 버튼으로, 아니면 [KIconToggleButton]과 같은 체크박스 역할의 토글로 누르기를 받는다.
 * 토글이어도 다음 상태는 호스트가 정하므로 [onClick]만 부른다.
 */
internal fun Modifier.pressOrToggle(checked: Boolean?, indication: KIndication, enabled: Boolean, onClick: () -> Unit): Modifier =
    if (checked == null) {
        clickable(null, indication, enabled, role = Role.Button, onClick = onClick)
    } else {
        toggleable(checked, null, indication, enabled, Role.Checkbox) { onClick() }
    }

private val MIN_ICON_BUTTON = 32.dp
private const val DISABLED_ALPHA = 0.4f
private const val PRESS_ALPHA = 0.12f

package com.naury.kinetica.ui

import android.icu.text.MeasureFormat
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 사진 고르기와 갤러리 격자의 썸네일 칸. 그림은 [thumbnail]에 호스트가 직접 그리므로 이미지 불러오기 라이브러리에 기대지 않는다.
 * 칸은 정사각형이고, 받은 폭에 맞춰 높이를 정한다.
 *
 * [selectionMode]가 true면 칸 전체가 체크박스처럼 동작한다. 구석에 [KSelectionBadge]를 그리고, 고르면 그림이 살짝 안으로 줄어든다.
 * [order]를 주면 고른 순서 번호를, 주지 않으면 체크 표시를 그린다. TalkBack은 [contentDescription] 뒤에 '선택됨, 2번째'나
 * '선택 안 됨'을 읽는다. 고르고 푸는 일은 호스트가 [onClick]에서 한다.
 * [selectionMode]가 false면 보통 버튼처럼 읽히고 선택 표시를 그리지 않는다. 갤러리에서 누르면 크게 보는 화면에 쓴다.
 *
 * [blockedReason]을 주면 고르지 않은 칸을 흐리게 막는다. 고를 수 있는 수를 다 채웠거나 지원하지 않는 형식일 때 쓰고,
 * TalkBack은 선택 상태 뒤에 그 까닭을 읽는다. 이미 고른 칸에는 적용하지 않으므로 다 채운 뒤에도 고른 칸을 풀 수 있다.
 * 막힌 칸을 누르면 [onBlockedClick]을 부른다. 토스트로 까닭을 알릴 때 쓰고, null이면 막힌 칸은 누를 수 없다.
 *
 * [onAccessoryClick]과 [accessory]를 함께 주면 [accessoryAlignment] 구석에 작은 단추를 둔다. 크게 보기나 정보 단추처럼
 * 칸을 고르지 않고 따로 할 일에 쓴다. 단추를 눌러도 [onClick]은 불리지 않고, 보이는 크기와 달리 누르는 자리는 48dp다.
 * 막힌 칸에서도 누를 수 있다. TalkBack은 단추에 따로 멈추지 않고 칸의 사용자 정의 동작([accessoryLabel])으로 같은 일을 한다.
 * 위 끝 구석에는 선택 표시, 위 시작 구석에는 형식 표시가 있으므로 단추는 아래 구석에 두는 편이 낫다.
 *
 * [blurred]는 민감한 사진처럼 내용을 가린다. Android 12 이상에서는 그림을 흐리게, 그 아래에서는 어둡게 덮어 내용이 보이지 않게 한다.
 *
 * ```kotlin
 * KMediaGridCell(
 *     onClick = { selection.toggle(photo.id) },
 *     contentDescription = photo.label,
 *     selected = selection.isSelected(photo.id),
 *     order = selection.orderOf(photo.id),
 *     durationMillis = photo.videoMillis,
 *     blockedReason = if (selection.isFull) "10장까지 고를 수 있어요" else null,
 * ) {
 *     Image(photo.thumb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
 * }
 * ```
 *
 * @param onClick 칸을 눌렀을 때. 막힌 칸에서는 부르지 않는다.
 * @param contentDescription TalkBack이 읽는 이름. 찍은 날짜나 파일 이름처럼 칸을 구별하는 말을 준다.
 * @param selected 골랐는지. [selectionMode]가 false면 무시한다.
 * @param order 고른 순서(1부터). null이나 0 이하면 순서 없이 체크 표시를 그린다. [selected]가 false면 무시한다.
 * @param selectionMode 고르는 화면인지. false면 선택 표시와 선택 상태 읽기를 하지 않는다.
 * @param blockedReason 막는 까닭. null이 아니면 고르지 않은 칸을 흐리게 막는다.
 * @param onBlockedClick 막힌 칸을 눌렀을 때. null이면 막힌 칸은 누를 수 없다.
 * @param onLongClick 길게 눌렀을 때. 크게 보기에 쓴다. [KMediaGrid]의 끌어 고르기를 켰다면 길게 누르기는 격자가 쓰므로 주지 않는다.
 * @param onLongClickLabel 길게 누르기 동작을 TalkBack에 알리는 이름
 * @param blurred 내용을 가릴지
 * @param durationMillis 동영상 길이(밀리초). null이면 동영상 표시를 그리지 않는다. 음수는 0으로 본다. 한 시간 미만은 "1:05", 넘으면 "1:02:03"으로 쓴다.
 * @param favorite 즐겨찾기 표시를 그릴지
 * @param typeIcon 형식 표시 아이콘. 움직이는 사진이나 연사처럼 형식을 알릴 때 위 시작 쪽 구석에 그린다.
 * @param typeLabel 형식 이름. [typeIcon]이 없으면 글자로 그리고("GIF"), 있으면 TalkBack만 읽는다.
 * @param shape 칸 모양
 * @param onAccessoryClick 구석 단추를 누르거나 TalkBack에서 그 동작을 골랐을 때. null이면 단추를 두지 않는다.
 * @param accessoryLabel 구석 단추 동작을 TalkBack에 알리는 이름. null이면 '더보기'를 쓴다.
 * @param accessoryAlignment 구석 단추 자리. 기본은 아래 끝 구석이다.
 * @param accessibilityActions 칸에 더 달 TalkBack 사용자 정의 동작. 구석 단추 동작 뒤에 붙고, 모두 합쳐
 * [KAccessibilityActions.MAX_PER_NODE]개를 넘는 동작은 버린다.
 * @param accessory 구석 단추 모양. 24dp 안팎으로 그리고, 사진 위에서도 보이게 바탕을 깔아 준다. null이면 단추를 두지 않는다.
 * @param thumbnail 썸네일. 칸 크기를 꽉 채워 그린다.
 */
@Suppress("LongParameterList") // 썸네일 칸이 보이는 상태를 하나씩 받는다.
@Composable
public fun KMediaGridCell(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    order: Int? = null,
    selectionMode: Boolean = true,
    blockedReason: String? = null,
    onBlockedClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    blurred: Boolean = false,
    durationMillis: Long? = null,
    favorite: Boolean = false,
    typeIcon: ImageVector? = null,
    typeLabel: String? = null,
    shape: Shape = RectangleShape,
    onAccessoryClick: (() -> Unit)? = null,
    accessoryLabel: String? = null,
    accessoryAlignment: Alignment = Alignment.BottomEnd,
    accessibilityActions: List<CustomAccessibilityAction> = emptyList(),
    accessory: (@Composable BoxScope.() -> Unit)? = null,
    thumbnail: @Composable BoxScope.() -> Unit,
) {
    val isSelected = selectionMode && selected
    val blocked = blockedReason != null && !isSelected
    val description = mediaCellDescription(contentDescription, typeLabel, durationMillis, favorite, blurred)
    val state = mediaCellState(selectionMode, isSelected, order, blockedReason.takeIf { blocked })
    val inset by animateFloatAsState(
        if (isSelected) 1f else 0f,
        if (reducedMotion()) snap() else spring(dampingRatio = INSET_DAMPING, stiffness = INSET_STIFFNESS),
        label = "media-cell-inset",
    )
    val tint = KineticaTheme.colors.accent.copy(alpha = SELECTED_TINT)
    val actions = rememberCellActions(onAccessoryClick, accessory, accessoryLabel, accessibilityActions)
    Box(
        modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(if (isSelected || inset > 0f) tint else Color.Transparent)
            .combinedClickable(
                interactionSource = null,
                indication = KIndication(shape),
                enabled = !blocked || onBlockedClick != null || onLongClick != null,
                role = if (selectionMode) Role.Checkbox else Role.Button,
                onLongClickLabel = onLongClickLabel,
                onLongClick = onLongClick,
                onClick = { if (blocked) onBlockedClick?.invoke() else onClick() },
            )
            .semantics {
                this.contentDescription = description
                if (state != null) stateDescription = state
                if (selectionMode) toggleableState = ToggleableState(isSelected)
            }
            .kCustomActions(actions),
    ) {
        val reserve = accessoryCorner(onAccessoryClick, accessory, accessoryAlignment)
        CellBody({ inset }, blurred, blocked, thumbnail) { CellMarks(durationMillis, favorite, typeIcon, typeLabel, reserve) }
        if (selectionMode) CellBadge(isSelected, order, blocked)
        CellAccessory(accessoryAlignment, onAccessoryClick, accessory)
    }
}

/** 선택 상태와 막힌 까닭을 이은 TalkBack 상태 글. 읽을 것이 없으면 null이다. */
@Composable
private fun mediaCellState(selectionMode: Boolean, selected: Boolean, order: Int?, blockedReason: String?): String? {
    val selection = when {
        !selectionMode -> null
        selected && order != null && order > 0 -> stringResource(R.string.kinetica_ui_selection_on_order, order)
        selected -> stringResource(R.string.kinetica_ui_selection_on)
        else -> stringResource(R.string.kinetica_ui_selection_off)
    }
    return listOfNotNull(selection, blockedReason).joinToString(", ").ifEmpty { null }
}

/** 고르면 안으로 줄어드는 그림 층. 가림과 막힘 덮개도 이 층에 그려 함께 줄어든다. */
@Composable
private fun CellBody(
    inset: () -> Float,
    blurred: Boolean,
    blocked: Boolean,
    thumbnail: @Composable BoxScope.() -> Unit,
    marks: @Composable BoxScope.() -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                val f = inset()
                val scale = 1f - (1f - SELECTED_SCALE) * f
                scaleX = scale
                scaleY = scale
                shape = RoundedCornerShape(SELECTED_CORNER * f)
                clip = f > 0f
            }
            .clearAndSetSemantics { },
    ) {
        Box(Modifier.fillMaxSize().then(if (blurred) Modifier.hidden() else Modifier), content = thumbnail)
        if (blurred) HiddenMark()
        marks()
        if (blocked) Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = BLOCKED_ALPHA)))
    }
}

/** 위 끝 쪽 구석의 선택 표시. 순서가 있으면 번호, 순서 없이 골랐으면 체크를 그린다. */
@Composable
private fun BoxScope.CellBadge(selected: Boolean, order: Int?, blocked: Boolean) {
    val badge = Modifier
        .align(Alignment.TopEnd)
        .padding(BADGE_PAD)
        .graphicsLayer { alpha = if (blocked) BLOCKED_BADGE_ALPHA else 1f }
        .clearAndSetSemantics { }
    val numbered = order != null && order > 0
    if (numbered || !selected) {
        KSelectionBadge(order = if (selected) order else null, modifier = badge, size = BADGE)
    } else {
        KSelectionBadge(selected = true, modifier = badge, size = BADGE)
    }
}

/** 구석 단추를 그릴 때 그 구석. 단추가 없으면 null이다. */
private fun accessoryCorner(onClick: (() -> Unit)?, content: (@Composable BoxScope.() -> Unit)?, alignment: Alignment): Alignment? =
    alignment.takeIf { onClick != null && content != null }

/** 칸의 TalkBack 사용자 정의 동작. 구석 단추 동작을 맨 앞에 두고 호스트 동작을 잇는다. */
@Composable
private fun rememberCellActions(
    onAccessoryClick: (() -> Unit)?,
    accessory: (@Composable BoxScope.() -> Unit)?,
    label: String?,
    extra: List<CustomAccessibilityAction>,
): List<CustomAccessibilityAction> {
    val name = label ?: stringResource(R.string.kinetica_ui_media_accessory)
    val currentClick by rememberUpdatedState(onAccessoryClick)
    val shown = onAccessoryClick != null && accessory != null
    return remember(shown, name, extra) {
        val own = if (shown) {
            listOf(
                CustomAccessibilityAction(name) {
                    val click = currentClick
                    click?.invoke()
                    click != null
                },
            )
        } else {
            emptyList()
        }
        own + extra
    }
}

/**
 * 구석 단추. 누르는 자리는 48dp이고 그 안 구석에 [content]를 그린다. 칸의 사용자 정의 동작이 같은 일을 하므로
 * TalkBack이 단추에 한 번 더 멈추지 않게 의미를 지운다. [onClick]이나 [content]가 null이면 그리지 않는다.
 */
@Composable
private fun BoxScope.CellAccessory(alignment: Alignment, onClick: (() -> Unit)?, content: (@Composable BoxScope.() -> Unit)?) {
    if (onClick == null || content == null) return
    val currentClick by rememberUpdatedState(onClick)
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier
            .align(alignment)
            .size(ACCESSORY_TARGET)
            .clearAndSetSemantics { }
            .clickable(interactionSource = source, indication = null) { currentClick() },
        contentAlignment = alignment,
    ) {
        Box(
            Modifier
                .padding(ACCESSORY_PAD)
                .clip(CircleShape)
                .indication(source, KIndication(CircleShape)),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/** TalkBack이 읽는 칸 이름. 형식, 동영상 길이, 즐겨찾기, 가림을 이름 뒤에 붙인다. */
@Composable
private fun mediaCellDescription(name: String, typeLabel: String?, durationMillis: Long?, favorite: Boolean, blurred: Boolean): String {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.WIDE) }
    val video = durationMillis?.let { stringResource(R.string.kinetica_ui_media_video, spokenDuration(it, format)) }
    val star = if (favorite) stringResource(R.string.kinetica_ui_media_favorite) else null
    val hidden = if (blurred) stringResource(R.string.kinetica_ui_media_hidden) else null
    return listOfNotNull(name.ifBlank { null }, typeLabel, video, star, hidden).joinToString(", ")
}

/** 흐림이 안 되는 Android 11 이하에서도 내용이 보이지 않게 어둡게 덮는다. */
private fun Modifier.hidden(): Modifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    blur(HIDE_BLUR).background(Color.Black.copy(alpha = BLUR_SCRIM))
} else {
    graphicsLayer { alpha = 0f }
}

@Composable
private fun BoxScope.HiddenMark() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        Box(Modifier.fillMaxSize().background(Color(HIDDEN_FALLBACK)))
    }
    Image(
        rememberVectorPainter(KIcons.EyeOff),
        null,
        Modifier.align(Alignment.Center).size(MARK_ICON),
        colorFilter = ColorFilter.tint(Color.White),
    )
}

/** 아래쪽 동영상 길이와 즐겨찾기, 위 시작 쪽 형식 표시. 밝은 사진 위에서도 읽히도록 아래에 옅은 그늘을 깐다. */
@Composable
private fun BoxScope.CellMarks(
    durationMillis: Long?,
    favorite: Boolean,
    typeIcon: ImageVector?,
    typeLabel: String?,
    accessory: Alignment?,
) {
    if (durationMillis != null || favorite) {
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(SHADE)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = SHADE_ALPHA)))),
        )
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(
                    // 아래 구석 단추와 겹치지 않게 그쪽 끝을 비워 둔다.
                    start = if (accessory == Alignment.BottomStart) ACCESSORY_TARGET else MARK_PAD,
                    end = if (accessory == Alignment.BottomEnd) ACCESSORY_TARGET else MARK_PAD,
                    top = MARK_PAD,
                    bottom = MARK_PAD,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (favorite) {
                Image(rememberVectorPainter(KIcons.Heart), null, Modifier.size(MARK_ICON), colorFilter = ColorFilter.tint(Color.White))
            }
            Box(Modifier.weight(1f))
            if (durationMillis != null) MarkText(formatClock(durationMillis))
        }
    }
    if (typeIcon != null) {
        Image(
            rememberVectorPainter(typeIcon),
            null,
            Modifier.align(Alignment.TopStart).padding(MARK_PAD).size(MARK_ICON),
            colorFilter = ColorFilter.tint(Color.White),
        )
    } else if (typeLabel != null) {
        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(MARK_PAD)
                .background(Color.Black.copy(alpha = LABEL_ALPHA), RoundedCornerShape(LABEL_CORNER))
                .padding(horizontal = LABEL_PAD_H, vertical = LABEL_PAD_V),
        ) { MarkText(typeLabel) }
    }
}

/** 사진 위 작은 글자. 칸이 작아 글자가 그림을 다 덮지 않도록 시스템 글자 크기는 1.3배까지만 따른다. */
@Composable
private fun MarkText(text: String) {
    val density = LocalDensity.current
    val fontSize = with(density) { (MARK_FONT * minOf(fontScale, MAX_MARK_SCALE)).toSp() }
    ThemedText(
        text,
        style = TextStyle(
            color = Color.White,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        ),
        maxLines = 1,
    )
}

private val ACCESSORY_TARGET = 48.dp
private val ACCESSORY_PAD = 6.dp
private val BADGE: Dp = 22.dp
private val BADGE_PAD = 6.dp
private val MARK_ICON = 16.dp
private val MARK_PAD = 6.dp
private val SHADE = 32.dp
private val LABEL_CORNER = 4.dp
private val LABEL_PAD_H = 4.dp
private val LABEL_PAD_V = 1.dp
private val HIDE_BLUR = 24.dp
private val SELECTED_CORNER = 10.dp
private val MARK_FONT = 12.dp
private const val MAX_MARK_SCALE = 1.3f
private const val SELECTED_SCALE = 0.86f
private const val SELECTED_TINT = 0.16f
private const val INSET_DAMPING = 0.7f
private const val INSET_STIFFNESS = 600f
private const val BLOCKED_ALPHA = 0.55f
private const val BLOCKED_BADGE_ALPHA = 0.4f
private const val SHADE_ALPHA = 0.45f
private const val LABEL_ALPHA = 0.5f
private const val BLUR_SCRIM = 0.25f
private const val HIDDEN_FALLBACK = 0xFF3A3A3C

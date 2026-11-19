package com.naury.kinetica.ui

import android.text.format.DateFormat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/**
 * 입력줄 위에 놓는 답장 인용. 시작 쪽 강조색 막대, '민지에게 답장', 인용한 글 한 줄, 끝 쪽 닫기 버튼으로 이뤄진다.
 * [KChatThread]는 `input`이 있으면 이것을 알아서 그리므로, 입력줄을 직접 배치할 때만 쓴다. 나타나면 TalkBack이 답장 대상을 알린다.
 *
 * ```kotlin
 * thread.replyTo?.let { KChatReplyPreview(it.toQuote(), onCancel = thread::cancelReply) }
 * ```
 */
@Composable
public fun KChatReplyPreview(
    quote: KChatQuote,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    surface: SurfaceStyle = KineticaTheme.surface,
) {
    val accent = KineticaTheme.colors.accent
    val title = stringResource(R.string.kinetica_ui_chat_replying_to, quote.senderName)
    val shape = RoundedCornerShape(QUOTE_RADIUS)
    Row(
        modifier.height(IntrinsicSize.Min).kSurface(surface, shape).padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.width(QUOTE_BAR).fillMaxHeight().background(accent, CircleShape))
        Column(
            Modifier.weight(1f).clearAndSetSemantics {
                contentDescription = "$title, ${quote.text}"
                liveRegion = LiveRegionMode.Polite
            },
        ) {
            ThemedText(title, style = TextStyle(color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold), maxLines = 1)
            ThemedText(
                quote.text,
                style = TextStyle(color = surface.muted(MUTED_ALPHA), fontSize = 14.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        KIconButton(
            KIcons.Close,
            stringResource(R.string.kinetica_ui_chat_cancel_reply),
            onCancel,
            variant = KVariant.Text,
            tone = KTone.Neutral,
            surface = surface,
        )
    }
}

/** 메시지 한 줄. 밀어서 답장하는 상자 안에 아바타 칸, 이름, 말풍선, 다시 보내기 버튼을 놓는다. */
@Composable
internal fun ChatMessageItem(row: ChatMessageRow, look: ChatRowLook, modifier: Modifier) {
    val message = row.message
    val received = message.side == KChatSide.Received
    val description = chatMessageDescription(message, look.zone)
    val actions = chatMessageActions(message, look)
    val gap = if (row.position == KChatGroupPosition.Single || row.position == KChatGroupPosition.First) {
        KChatBubbleDefaults.Spacing
    } else {
        KChatBubbleDefaults.GroupSpacing
    }
    SwipeReplyBox(
        enabled = look.swipe,
        onReply = { look.state.startReply(message) },
        modifier = modifier
            .padding(top = gap)
            .clearAndSetSemantics {
                contentDescription = description
                if (actions.isNotEmpty()) customActions = actions
            },
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            if (received && look.showAvatars) {
                Box(Modifier.width(AVATAR_COLUMN)) {
                    if (row.showAvatar) KAvatar(message.sender.avatar, size = KAvatarSize.Small, surface = look.surface)
                }
            }
            Column(Modifier.weight(1f)) {
                if (row.showName && look.showNames) ChatSenderName(message.sender.name, look.surface)
                ChatBubbleFor(row, look)
                val retry = look.onRetry
                if (message.status == KChatStatus.Failed && retry != null) {
                    ChatRetry(Modifier.align(Alignment.End)) { retry(message) }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleFor(row: ChatMessageRow, look: ChatRowLook) {
    val message = row.message
    val locale = currentLocale()
    val context = LocalContext.current
    val time = remember(message.timeMillis, look.zone, locale) { chatTimeText(message.timeMillis, look.zone, locale, context) }
    val longClick = look.onLongClick?.let { handler -> { handler(message) } }
    KChatBubble(
        message.side,
        position = row.position,
        time = if (row.showMeta) time else null,
        status = if (row.showMeta) message.status else null,
        onLongClick = longClick,
        surface = look.surface,
    ) {
        message.replyTo?.let { ChatQuoteBlock(it) { look.onQuoteClick(it.key) } }
        val content = look.content
        if (content != null) {
            content(message)
        } else {
            ThemedText(message.text, style = TextStyle(color = LocalKineticaContentColor.current, fontSize = 16.sp, lineHeight = 21.sp))
        }
    }
}

/** 받은 묶음 첫 메시지 위에 적는 보낸 사람 이름 */
@Composable
private fun ChatSenderName(name: String, surface: SurfaceStyle) {
    ThemedText(
        name,
        Modifier.padding(start = TAIL_GUTTER + 12.dp, bottom = 3.dp),
        style = TextStyle(color = surface.muted(MUTED_ALPHA), fontSize = 12.sp, fontWeight = FontWeight.Medium),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** 말풍선 안 위에 놓는 인용. 누르면 원래 메시지로 스크롤한다. */
@Composable
private fun ChatQuoteBlock(quote: KChatQuote, onClick: () -> Unit) {
    val ink = LocalKineticaContentColor.current
    val shape = RoundedCornerShape(QUOTE_INNER_RADIUS)
    Row(
        Modifier
            .padding(bottom = 6.dp)
            .height(IntrinsicSize.Min)
            .clip(shape)
            .background(ink.copy(alpha = QUOTE_FILL_ALPHA))
            .kClickable(shape, onClick = onClick)
            .padding(end = 10.dp),
    ) {
        Box(Modifier.width(QUOTE_BAR).fillMaxHeight().background(ink.copy(alpha = QUOTE_BAR_ALPHA)))
        Column(Modifier.padding(start = 8.dp, top = 5.dp, bottom = 5.dp)) {
            ThemedText(quote.senderName, style = TextStyle(color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold), maxLines = 1)
            ThemedText(
                quote.text,
                style = TextStyle(color = ink.copy(alpha = QUOTE_TEXT_ALPHA), fontSize = 13.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 실패한 메시지 아래 '다시 보내기' */
@Composable
private fun ChatRetry(modifier: Modifier, onClick: () -> Unit) {
    val color = KineticaTheme.colors.destructive
    val shape = CircleShape
    Row(
        modifier
            .padding(top = 4.dp, end = TAIL_GUTTER)
            .heightIn(min = KMetrics.MinTouch)
            .clip(shape)
            .kClickable(shape, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Image(rememberVectorPainter(SocialGlyphs.Retry), null, Modifier.size(16.dp), colorFilter = ColorFilter.tint(color))
        ThemedText(
            stringResource(R.string.kinetica_ui_chat_retry),
            style = TextStyle(color = color, fontSize = 13.sp, fontWeight = FontWeight.Medium),
        )
    }
}

/** 날짜 구분선. TalkBack은 제목으로 읽어 날짜 사이를 건너뛸 수 있다. */
@Composable
internal fun ChatDaySeparator(day: LocalDate, look: ChatRowLook, modifier: Modifier) {
    val label = chatDayText(day, look.zone, currentLocale())
    Box(modifier.padding(top = 14.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
        ThemedText(
            label,
            Modifier
                .kSurface(look.surface, CircleShape, intensity = DAY_INTENSITY)
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .semantics { heading() },
            style = TextStyle(color = look.surface.muted(MUTED_ALPHA), fontSize = 12.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
    }
}

/** 목록 맨 아래 입력 중 표시. 받은 말풍선과 같은 자리에 놓는다. */
@Composable
internal fun ChatTypingRow(look: ChatRowLook, modifier: Modifier) {
    val start = if (look.showAvatars) AVATAR_COLUMN else 0.dp
    KTypingIndicator(modifier.padding(start = start, top = KChatBubbleDefaults.Spacing), surface = look.surface)
}

/** '새 메시지 N개' 알약. 새 메시지가 없으면 아래 화살표 원 버튼이다. */
@Composable
internal fun ChatJumpButton(count: Int, surface: SurfaceStyle, onClick: () -> Unit) {
    val label = if (count > 0) {
        pluralStringResource(R.plurals.kinetica_ui_chat_new_messages, count, count)
    } else {
        stringResource(R.string.kinetica_ui_chat_scroll_bottom)
    }
    val colors = KineticaTheme.colors
    val filled = count > 0
    val ink = if (filled) colors.onAccent else surface.contentColor
    val shape = CircleShape
    Row(
        Modifier
            .heightIn(min = KMetrics.IconButton)
            .then(if (filled) Modifier.background(colors.accent, shape) else Modifier.kSurface(surface, shape))
            .clip(shape)
            .kClickable(shape, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Button
                // 위로 올려 둔 동안 새 메시지가 오면 수가 바뀐 것을 TalkBack이 알린다.
                if (filled) liveRegion = LiveRegionMode.Polite
            }
            .padding(horizontal = if (filled) 14.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (filled) ThemedText(label, style = TextStyle(color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold), maxLines = 1)
        Image(rememberVectorPainter(KIcons.ChevronDown), null, Modifier.size(20.dp), colorFilter = ColorFilter.tint(ink))
    }
}

/**
 * 끝 방향으로 밀면 따라 움직이며 시작 쪽에 답장 아이콘을 드러낸다. [REPLY_TRIGGER]를 넘기면 진동이 한 번 울리고, 그 상태로 손을 떼면
 * [onReply]를 부른 뒤 제자리로 돌아간다. 터치가 취소되면(부모가 가로채거나 창이 사라짐) 답장 없이 되돌리기만 한다.
 */
@Composable
private fun SwipeReplyBox(enabled: Boolean, onReply: () -> Unit, modifier: Modifier, content: @Composable () -> Unit) {
    val offset = remember { Animatable(0f) }
    val armed = remember { booleanArrayOf(false) }
    val scope = rememberCoroutineScope()
    val haptic = kHapticFeedback()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val trigger = with(density) { REPLY_TRIGGER.toPx() }
    val limit = with(density) { REPLY_LIMIT.toPx() }
    val tint = KineticaTheme.colors.accent
    val reply by rememberUpdatedState(onReply)
    // draggable은 끝과 취소를 같은 onDragStopped로 알려 주므로, 둘을 나눠 받는 제스처 감지를 쓴다.
    val swipe = if (enabled) {
        Modifier.pointerInput(rtl, trigger, limit) {
            fun settle(commit: Boolean) {
                if (commit && armed[0]) reply()
                armed[0] = false
                scope.launch { offset.animateTo(0f, spring(dampingRatio = REPLY_DAMPING, stiffness = REPLY_STIFFNESS)) }
            }
            detectHorizontalDragGestures(
                onDragEnd = { settle(commit = true) },
                onDragCancel = { settle(commit = false) },
            ) { change, amount ->
                val delta = if (rtl) -amount else amount
                val next = (offset.value + delta * REPLY_RESISTANCE).coerceIn(0f, limit)
                change.consume()
                scope.launch(start = CoroutineStart.UNDISPATCHED) { offset.snapTo(next) }
                val now = next >= trigger
                if (now != armed[0]) {
                    armed[0] = now
                    if (now) haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                }
            }
        }
    } else {
        Modifier
    }
    Box(modifier.then(swipe)) {
        Image(
            rememberVectorPainter(SocialGlyphs.Reply),
            null,
            Modifier
                .align(Alignment.CenterStart)
                .size(REPLY_ICON)
                .graphicsLayer {
                    val p = (offset.value / trigger).coerceIn(0f, 1f)
                    alpha = p
                    val scale = REPLY_MIN_SCALE + (1f - REPLY_MIN_SCALE) * p
                    scaleX = scale
                    scaleY = scale
                },
            colorFilter = ColorFilter.tint(tint),
        )
        Box(Modifier.graphicsLayer { translationX = offset.value * if (rtl) -1f else 1f }) { content() }
    }
}

/** TalkBack이 읽는 메시지 한 줄: 보낸 사람, 답장 대상, 내용, 시각, 상태 */
@Composable
private fun chatMessageDescription(message: KChatMessage, zone: ZoneId): String {
    val sender = if (message.side == KChatSide.Sent) stringResource(R.string.kinetica_ui_chat_you) else message.sender.name
    val reply = message.replyTo?.let { stringResource(R.string.kinetica_ui_chat_in_reply_to, it.senderName) }
    val locale = currentLocale()
    val context = LocalContext.current
    val time = remember(message.timeMillis, zone, locale) { chatTimeText(message.timeMillis, zone, locale, context) }
    val status = message.status?.let { stringResource(it.labelRes()) }
    return listOfNotNull(sender, reply, message.text, time, status).joinToString(", ")
}

/**
 * 메시지 한 줄의 사용자 정의 동작: 답장, 인용한 메시지로 가기, 옵션 더보기, 다시 보내기.
 * 행은 한 노드로 읽히므로 말풍선 안 인용을 누를 수 없어, 인용으로 가는 길도 동작으로 둔다.
 */
@Composable
private fun chatMessageActions(message: KChatMessage, look: ChatRowLook): List<CustomAccessibilityAction> {
    val replyLabel = stringResource(R.string.kinetica_ui_chat_reply)
    val quoteLabel = stringResource(R.string.kinetica_ui_chat_go_to_quote)
    val moreLabel = stringResource(R.string.kinetica_ui_more_options)
    val retryLabel = stringResource(R.string.kinetica_ui_chat_retry)
    return buildList {
        if (look.swipe) add(CustomAccessibilityAction(replyLabel) { look.state.startReply(message).let { true } })
        message.replyTo?.let { quote -> add(CustomAccessibilityAction(quoteLabel) { look.onQuoteClick(quote.key).let { true } }) }
        look.onLongClick?.let { handler -> add(CustomAccessibilityAction(moreLabel) { handler(message).let { true } }) }
        val retry = look.onRetry
        if (retry != null && message.status == KChatStatus.Failed) {
            add(CustomAccessibilityAction(retryLabel) { retry(message).let { true } })
        }
    }
}

internal fun KChatStatus.labelRes(): Int = when (this) {
    KChatStatus.Sending -> R.string.kinetica_ui_chat_sending
    KChatStatus.Sent -> R.string.kinetica_ui_chat_sent
    KChatStatus.Delivered -> R.string.kinetica_ui_chat_delivered
    KChatStatus.Read -> R.string.kinetica_ui_chat_read
    KChatStatus.Failed -> R.string.kinetica_ui_chat_failed
}

@Composable
private fun currentLocale(): Locale = LocalConfiguration.current.locales.get(0) ?: Locale.ROOT

/** 시스템 12/24시간 설정과 언어에 맞춘 시각 글. 예: "2:14 PM", "오후 2:14" */
internal fun chatTimeText(millis: Long, zone: ZoneId, locale: Locale, context: android.content.Context): String {
    val skeleton = if (DateFormat.is24HourFormat(context)) "Hm" else "hm"
    return bestDateTimeFormatter(locale, skeleton).format(Instant.ofEpochMilli(millis).atZone(zone))
}

/** 날짜 구분선 글. 오늘과 어제는 말로, 올해는 연도 없이, 그 밖은 연도까지 적는다. */
@Composable
private fun chatDayText(day: LocalDate, zone: ZoneId, locale: Locale): String {
    val today = LocalDate.now(zone)
    return when (day) {
        today -> stringResource(R.string.kinetica_ui_chat_today)

        today.minusDays(1) -> stringResource(R.string.kinetica_ui_chat_yesterday)

        else -> remember(day, locale, today.year) {
            val skeleton = if (day.year == today.year) "MMMMdEEEE" else "yMMMMdEEEE"
            bestDateTimeFormatter(locale, skeleton).format(day)
        }
    }
}

/** 받은 메시지 아바타 칸 폭. 32dp 아바타와 말풍선 사이 6dp */
internal val AVATAR_COLUMN = 38.dp
private val QUOTE_RADIUS = 16.dp
private val QUOTE_INNER_RADIUS = 10.dp
private val QUOTE_BAR = 3.dp
private val REPLY_TRIGGER = 64.dp
private val REPLY_LIMIT = 96.dp
private val REPLY_ICON = 22.dp
private const val REPLY_RESISTANCE = 0.7f
private const val REPLY_MIN_SCALE = 0.5f
private const val REPLY_DAMPING = 0.7f
private const val REPLY_STIFFNESS = 500f
private const val MUTED_ALPHA = 0.6f
private const val DAY_INTENSITY = 0.6f
private const val QUOTE_FILL_ALPHA = 0.1f
private const val QUOTE_BAR_ALPHA = 0.55f
private const val QUOTE_TEXT_ALPHA = 0.75f

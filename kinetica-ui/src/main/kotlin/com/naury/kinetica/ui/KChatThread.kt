package com.naury.kinetica.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.ZoneId
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/**
 * 채팅 대화 목록. [KChatBubble], [KTypingIndicator], [KChatReplyPreview]를 엮어 메신저 대화 화면 하나를 만든다.
 *
 * 목록은 아래가 가장 새 메시지이고(`reverseLayout`), 날이 바뀌는 곳마다 날짜 구분선을 넣는다. 같은 사람이 같은 날
 * [groupWindowMillis] 안에 이어 보낸 메시지는 한 묶음으로 보고, 말풍선 안쪽 모서리를 작게 깎으며 꼬리와 시각, 전송 상태는
 * 묶음 마지막에만 붙인다. 받은 묶음은 마지막 메시지 옆에 아바타를, [showSenderNames]면 첫 메시지 위에 이름을 적는다.
 *
 * 말풍선을 끝 방향(LTR이면 오른쪽)으로 밀면 답장 아이콘이 드러나고, 끝까지 밀면 진동이 한 번 울린 뒤 손을 떼면
 * [KChatThreadState.startReply]로 답장을 시작한다. 답장 대상이 있으면 [input] 위에 [KChatReplyPreview]가 나타난다.
 * 위로 스크롤해 있는 동안 받은 메시지가 오면 '새 메시지 N개' 버튼이 뜨고, 맨 아래를 보고 있거나 내가 보낸 메시지가 붙으면 맨 아래로 따라간다.
 * 넓은 화면(폴드, 태블릿)에서는 대화가 [maxContentWidth] 폭으로 가운데에 모여 말풍선이 한 줄로 너무 길어지지 않는다.
 *
 * TalkBack은 메시지 하나를 '보낸 사람, 내용, 시각, 상태'로 한 번에 읽는다. 답장, 옵션 더보기, 다시 보내기는 사용자 정의 동작으로 노출한다.
 *
 * ```kotlin
 * val thread = rememberKChatThreadState()
 * val draft = rememberTextFieldState()
 * KChatThread(
 *     messages,
 *     Modifier.fillMaxSize().imePadding(),
 *     state = thread,
 *     onLoadEarlier = if (hasMore) ::loadEarlier else null,
 *     onRetry = ::resend,
 *     input = {
 *         KChatInput(draft, onSend = {
 *             send(draft.text.toString(), thread.replyTo?.toQuote())
 *             draft.clearText()
 *             thread.cancelReply()
 *         })
 *     },
 * )
 * ```
 *
 * @param messages 보여 줄 메시지. 오래된 것부터 새 것 순서다. [KChatMessage.key]가 겹치면 [IllegalArgumentException]을 던진다.
 * @param input 목록 아래 입력줄 자리. 보통 [KChatInput]을 넣는다. null이면 답장 인용도 그리지 않는다.
 * @param showSenderNames true면 받은 묶음 첫 메시지 위에 보낸 사람 이름을 적는다. 여러 사람 대화방에서 켠다.
 * @param showAvatars true면 받은 묶음 마지막 메시지 옆에 아바타를 그리고, 받은 말풍선을 아바타 폭만큼 들여 놓는다.
 * @param typing true면 목록 맨 아래에 [KTypingIndicator]를 둔다.
 * @param onLoadEarlier 위 끝에서 [KChatThreadDefaults.LOAD_EARLIER_THRESHOLD]행 안쪽까지 올라오면 부른다. 행 수가 바뀔 때까지 다시 부르지 않는다.
 *   더 불러올 메시지가 없으면 null을 넘긴다.
 * @param loadingEarlier true면 목록 맨 위에 불러오는 중 표시를 둔다.
 * @param onMessageLongClick 메시지를 길게 눌렀을 때. 반응이나 복사 메뉴를 띄운다. TalkBack에는 '옵션 더보기' 동작이다.
 * @param onRetry 전송에 실패한 메시지([KChatStatus.Failed]) 아래 '다시 보내기'를 눌렀을 때. null이면 버튼을 두지 않는다.
 * @param swipeToReply false면 밀어서 답장과 답장 동작을 끈다.
 * @param zone 날짜 구분선과 시각을 셀 때 쓰는 시간대
 * @param groupWindowMillis 같은 사람이 보낸 메시지를 한 묶음으로 보는 최대 간격(밀리초). 음수면 [IllegalArgumentException]을 던진다.
 * @param maxContentWidth 넓은 화면에서 대화가 차지하는 최대 폭
 * @param bubbleContent 말풍선 안 내용. 사진이나 링크 미리보기를 그릴 때 준다. null이면 [KChatMessage.text]를 글자로 그린다.
 */
@Composable
public fun KChatThread(
    messages: List<KChatMessage>,
    modifier: Modifier = Modifier,
    state: KChatThreadState = rememberKChatThreadState(),
    input: (@Composable () -> Unit)? = null,
    showSenderNames: Boolean = false,
    showAvatars: Boolean = true,
    typing: Boolean = false,
    onLoadEarlier: (() -> Unit)? = null,
    loadingEarlier: Boolean = false,
    onMessageLongClick: ((KChatMessage) -> Unit)? = null,
    onRetry: ((KChatMessage) -> Unit)? = null,
    swipeToReply: Boolean = true,
    zone: ZoneId = ZoneId.systemDefault(),
    groupWindowMillis: Long = KChatThreadDefaults.GROUP_WINDOW_MILLIS,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    maxContentWidth: Dp = KWindowDefaults.ReadingMaxWidth,
    surface: SurfaceStyle = KineticaTheme.surface,
    bubbleContent: (@Composable ColumnScope.(KChatMessage) -> Unit)? = null,
) {
    require(groupWindowMillis >= 0) { "groupWindowMillis는 0 이상이어야 합니다." }
    // SnapshotStateList를 그대로 넘겨도 바뀐 내용을 따라가도록 읽기를 derivedStateOf로 감싼다.
    val rows by remember(messages, zone, groupWindowMillis) {
        derivedStateOf {
            require(messages.mapTo(HashSet()) { it.key }.size == messages.size) { "messages의 key가 겹치면 안 됩니다." }
            chatThreadRows(messages, zone, groupWindowMillis)
        }
    }
    val scope = rememberCoroutineScope()
    val look = ChatRowLook(
        state = state,
        options = ChatRowOptions(showSenderNames, showAvatars, swipeToReply, zone),
        callbacks = ChatRowCallbacks(onMessageLongClick, onRetry) { key -> scope.launch { state.scrollToMessage(key) } },
        surface = surface,
        content = bubbleContent,
    )
    ChatThreadEffects(state, messages, rows, typing, onLoadEarlier, loadingEarlier)
    Column(modifier) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(Modifier.fillMaxWidth(), state.listState, contentPadding, reverseLayout = true) {
                chatItems(rows, look, typing, loadingEarlier, maxContentWidth)
            }
            JumpToBottom(state, surface, Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 12.dp))
        }
        if (input != null) {
            ReplyArea(state, surface)
            input()
        }
    }
}

/** 행 모양을 정하는 설정 */
internal class ChatRowOptions(val showNames: Boolean, val showAvatars: Boolean, val swipe: Boolean, val zone: ZoneId)

/** 행에서 부르는 콜백 */
internal class ChatRowCallbacks(
    val onLongClick: ((KChatMessage) -> Unit)?,
    val onRetry: ((KChatMessage) -> Unit)?,
    val onQuoteClick: (Any) -> Unit,
)

/** 행을 그리는 데 필요한 설정과 콜백 */
internal class ChatRowLook(
    val state: KChatThreadState,
    private val options: ChatRowOptions,
    private val callbacks: ChatRowCallbacks,
    val surface: SurfaceStyle,
    val content: (@Composable ColumnScope.(KChatMessage) -> Unit)?,
) {
    val showNames: Boolean get() = options.showNames
    val showAvatars: Boolean get() = options.showAvatars
    val swipe: Boolean get() = options.swipe
    val zone: ZoneId get() = options.zone
    val onLongClick: ((KChatMessage) -> Unit)? get() = callbacks.onLongClick
    val onRetry: ((KChatMessage) -> Unit)? get() = callbacks.onRetry
    val onQuoteClick: (Any) -> Unit get() = callbacks.onQuoteClick
}

private fun LazyListScope.chatItems(rows: List<ChatRow>, look: ChatRowLook, typing: Boolean, loading: Boolean, maxWidth: Dp) {
    if (typing) {
        item(key = TYPING_KEY, contentType = TYPING_KEY) {
            ChatTypingRow(look, Modifier.kReadableWidth(maxWidth).animateItem())
        }
    }
    items(rows.size, key = { rows[it].key }, contentType = { if (rows[it] is ChatDayRow) DAY_TYPE else MESSAGE_TYPE }) { index ->
        val row = rows[index]
        val rowModifier = Modifier.kReadableWidth(maxWidth).animateItem()
        when (row) {
            is ChatDayRow -> ChatDaySeparator(row.day, look, rowModifier)
            is ChatMessageRow -> ChatMessageItem(row, look, rowModifier)
        }
    }
    if (loading) {
        item(key = LOADING_KEY, contentType = LOADING_KEY) { ChatLoadingRow(Modifier.fillMaxWidth()) }
    }
}

/** 메시지가 바뀔 때 맨 아래 따라가기, 새 메시지 세기, 이전 메시지 불러오기 */
@Composable
private fun ChatThreadEffects(
    state: KChatThreadState,
    messages: List<KChatMessage>,
    rows: List<ChatRow>,
    typing: Boolean,
    onLoadEarlier: (() -> Unit)?,
    loadingEarlier: Boolean,
) {
    SideEffect {
        state.rowKeys = buildList {
            if (typing) add(TYPING_KEY)
            rows.forEach { add(it.key) }
            if (loadingEarlier) add(LOADING_KEY)
        }
    }
    LaunchedEffect(state, rows) {
        val visible = state.listState.layoutInfo.visibleItemsInfo.mapTo(HashSet()) { it.key }
        if (state.onMessages(messages, visible)) state.listState.animateScrollToItem(0)
    }
    LaunchedEffect(state, typing) {
        // 맨 아래를 보는 중에 입력 중 표시가 붙으면 목록이 보던 행을 지키느라 표시가 화면 밖에 생기므로 따라 내려간다.
        if (typing && state.listState.firstVisibleItemIndex <= 1) state.listState.animateScrollToItem(0)
    }
    LaunchedEffect(state) {
        snapshotFlow { state.isAtBottom }.filter { it }.collect { state.clearNew() }
    }
    val load by rememberUpdatedState(onLoadEarlier)
    val busy by rememberUpdatedState(loadingEarlier)
    LaunchedEffect(state, onLoadEarlier != null) {
        if (onLoadEarlier == null) return@LaunchedEffect
        snapshotFlow {
            val info = state.listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            if (info.totalItemsCount > 0 && last >= info.totalItemsCount - 1 - KChatThreadDefaults.LOAD_EARLIER_THRESHOLD) {
                info.totalItemsCount
            } else {
                -1
            }
        }.filter { it >= 0 }.distinctUntilChanged().collect { if (!busy) load?.invoke() }
    }
}

/** 위로 스크롤해 있을 때 뜨는 '새 메시지 N개'나 '맨 아래로' 버튼 */
@Composable
private fun JumpToBottom(state: KChatThreadState, surface: SurfaceStyle, modifier: Modifier) {
    val away by remember(state) { derivedStateOf { !state.isAtBottom } }
    val scope = rememberCoroutineScope()
    val still = reducedMotion()
    AnimatedVisibility(
        away,
        modifier,
        enter = if (still) fadeIn() else fadeIn() + scaleIn(initialScale = JUMP_SCALE),
        exit = if (still) fadeOut() else fadeOut() + scaleOut(targetScale = JUMP_SCALE),
        label = "chat-jump",
    ) {
        ChatJumpButton(state.newMessageCount, surface) { scope.launch { state.scrollToBottom() } }
    }
}

/** 답장 대상이 있으면 입력줄 위에 인용을 펼친다. 닫히는 동안에는 마지막 인용을 그대로 그린다. */
@Composable
private fun ReplyArea(state: KChatThreadState, surface: SurfaceStyle) {
    val target = state.replyTo
    val last = remember { arrayOfNulls<KChatMessage>(1) }
    if (target != null) last[0] = target
    val still = reducedMotion()
    AnimatedVisibility(
        target != null,
        enter = if (still) fadeIn() else fadeIn() + expandVertically(),
        exit = if (still) fadeOut() else fadeOut() + shrinkVertically(),
        label = "chat-reply",
    ) {
        val shown = target ?: last[0] ?: return@AnimatedVisibility
        KChatReplyPreview(
            shown.toQuote(),
            onCancel = { state.cancelReply() },
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            surface = surface,
        )
    }
}

/** 불러오는 중 표시 행 */
@Composable
private fun ChatLoadingRow(modifier: Modifier) {
    Box(modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        KLoadingIndicator(size = 28.dp, label = stringResource(R.string.kinetica_ui_chat_loading_earlier))
    }
}

private const val TYPING_KEY = "kinetica-chat-typing"
private const val LOADING_KEY = "kinetica-chat-loading"
private const val DAY_TYPE = "day"
private const val MESSAGE_TYPE = "message"
private const val JUMP_SCALE = 0.6f

// 예시 대화의 시각 간격과 묶음 크기는 그 자리에서 읽는 편이 낫다.
@file:Suppress("MagicNumber")

package com.naury.kinetica.showcase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.insert
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.naury.kinetica.ui.KAvatarData
import com.naury.kinetica.ui.KButton
import com.naury.kinetica.ui.KButtonSize
import com.naury.kinetica.ui.KChatInput
import com.naury.kinetica.ui.KChatMessage
import com.naury.kinetica.ui.KChatQuote
import com.naury.kinetica.ui.KChatSender
import com.naury.kinetica.ui.KChatSide
import com.naury.kinetica.ui.KChatStatus
import com.naury.kinetica.ui.KChatThread
import com.naury.kinetica.ui.KEmoji
import com.naury.kinetica.ui.KEmojiCategory
import com.naury.kinetica.ui.KEmojiPicker
import com.naury.kinetica.ui.KEmojiPickerState
import com.naury.kinetica.ui.KReactionPicker
import com.naury.kinetica.ui.KToggleChip
import com.naury.kinetica.ui.KVariant
import com.naury.kinetica.ui.LocalKineticaContentColor
import com.naury.kinetica.ui.kClickable
import com.naury.kinetica.ui.rememberKChatThreadState
import com.naury.kinetica.ui.rememberKEmojiPickerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val DEMO_SOURCE = "ChatKitDemos.kt"

/** 메신저 묶음: 대화 목록과 이모지 선택판. 대화 목록 입력줄에서 이모지 판을 열 수 있다. */
internal fun LazyListScope.chatKitDemos() {
    item { ChatThreadCard() }
    item { EmojiPickerCard() }
}

private val ME = KChatSender("me", KAvatarData("나"))
private val MINJI = KChatSender("minji", KAvatarData("민지"))
private val JUNHO = KChatSender("junho", KAvatarData("준호"))

/** 대화 데모의 메시지와 흉내 낸 서버 응답 */
@Stable
private class ChatDemo(val messages: SnapshotStateList<KChatMessage>, private val scope: CoroutineScope) {
    var typing by mutableStateOf(false)
    var loading by mutableStateOf(false)
    var olderLeft by mutableIntStateOf(OLDER_BATCHES)

    fun send(text: String, replyTo: KChatQuote?) {
        val message = KChatMessage("s${messages.size}", ME, KChatSide.Sent, now(), text, KChatStatus.Sending, replyTo)
        messages += message
        scope.launch {
            delay(SEND_MS)
            messages.replaceStatus(message.key, KChatStatus.Read)
            typing = true
            delay(TYPING_MS)
            typing = false
            messages += KChatMessage("r${messages.size}", MINJI, KChatSide.Received, now(), REPLIES[messages.size % REPLIES.size])
        }
    }

    fun loadEarlier() {
        scope.launch {
            loading = true
            delay(LOAD_MS)
            messages.addAll(0, olderBatch(olderLeft))
            olderLeft--
            loading = false
        }
    }

    fun retry(failed: KChatMessage) {
        scope.launch {
            messages.replaceStatus(failed.key, KChatStatus.Sending)
            delay(SEND_MS)
            messages.replaceStatus(failed.key, KChatStatus.Delivered)
        }
    }
}

@Composable
private fun ChatThreadCard() {
    val scope = rememberCoroutineScope()
    val chat = remember { ChatDemo(seedThread().toMutableStateList(), scope) }
    val thread = rememberKChatThreadState()
    val draft = rememberTextFieldState()
    val picker = rememberKEmojiPickerState()
    var emojiOpen by rememberSaveable { mutableStateOf(false) }
    var reactTo by remember { mutableStateOf<KChatMessage?>(null) }
    var reaction by remember { mutableStateOf<String?>(null) }
    val send = {
        val text = draft.text.toString().trim()
        if (text.isNotEmpty()) {
            chat.send(text, thread.replyTo?.toQuote())
            draft.clearText()
            thread.cancelReply()
        }
    }
    DemoCard(
        DEMO_SOURCE,
        "대화 목록",
        "같은 사람이 이어 보낸 메시지는 묶이고 날마다 구분선이 생깁니다. 말풍선을 오른쪽으로 밀면 답장하고, 길게 누르면 반응을 고릅니다. " +
            "위로 올리면 이전 메시지를 불러오고, 그동안 온 메시지는 아래 버튼에 개수로 보입니다. 보내지 못한 메시지는 다시 보낼 수 있습니다.",
    ) {
        KChatThread(
            chat.messages,
            Modifier.fillMaxWidth().height(if (emojiOpen) THREAD_TALL else THREAD_HEIGHT),
            state = thread,
            showSenderNames = true,
            typing = chat.typing,
            onLoadEarlier = if (chat.olderLeft > 0) chat::loadEarlier else null,
            loadingEarlier = chat.loading,
            onMessageLongClick = { reactTo = it },
            onRetry = chat::retry,
            input = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EmojiToggle(emojiOpen) { emojiOpen = !emojiOpen }
                        KChatInput(draft, onSend = send, modifier = Modifier.weight(1f))
                    }
                    if (emojiOpen) EmojiPanel(draft, picker)
                }
            },
        )
        reactTo?.let { target ->
            Note("'${target.text.take(NOTE_PREVIEW)}'에 남길 반응")
            KReactionPicker({
                reaction = it
                reactTo = null
            })
        }
        reaction?.let { Note("남긴 반응: $it") }
        KButton(
            "새 메시지 받기",
            { chat.messages += KChatMessage("r${chat.messages.size}", JUNHO, KChatSide.Received, now(), "방금 도착한 메시지예요") },
            variant = KVariant.Tonal,
            size = KButtonSize.Small,
        )
    }
}

/** 입력줄 옆 이모지 판 열기 버튼 */
@Composable
private fun EmojiToggle(open: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .kClickable(CircleShape, onClick = onClick)
            .clearAndSetSemantics { contentDescription = if (open) "이모지 닫기" else "이모지" },
        contentAlignment = Alignment.Center,
    ) {
        BasicText(if (open) "⌨️" else "😊", style = TextStyle(fontSize = 22.sp))
    }
}

/** 고른 이모지를 입력란 커서 자리에 넣는다. */
@Composable
private fun EmojiPanel(draft: TextFieldState, picker: KEmojiPickerState) {
    KEmojiPicker(
        onSelect = { emoji -> draft.edit { insert(selection.start, emoji) } },
        modifier = Modifier.fillMaxWidth().height(EMOJI_PANEL),
        state = picker,
        searchable = false,
    )
}

@Composable
private fun EmojiPickerCard() {
    val picker = rememberKEmojiPickerState(initialRecent = listOf("👍", "🎉", "❤️"))
    var last by remember { mutableStateOf<String?>(null) }
    var hideFlags by rememberSaveable { mutableStateOf(false) }
    DemoCard(
        DEMO_SOURCE,
        "이모지 선택판",
        "분류 탭과 격자가 함께 움직이고, 화면 언어 이름이나 영어 이름으로 찾습니다. 일본어, 중국어, 독일어 등 11개 언어는 유니코드 CLDR 이름을 읽습니다. " +
            "손과 사람 이모지는 길게 눌러 피부색을 고르고, 고른 피부색이 기본이 됩니다. 최근 쓴 이모지와 피부색은 상태가 들고 있어 앱이 저장할 수 있습니다. " +
            "깃발을 숨기면 깃발 탭도 사라집니다.",
    ) {
        KToggleChip("깃발 숨기기", hideFlags, { hideFlags = it })
        val noFlags: (KEmoji) -> Boolean = { it.category != KEmojiCategory.Flags }
        KEmojiPicker(
            { last = it },
            Modifier.fillMaxWidth().height(PICKER_HEIGHT),
            state = picker,
            filter = if (hideFlags) noFlags else null,
        )
        Note("고른 이모지: ${last ?: "없음"}   최근 ${picker.recent.size}개")
    }
}

/** 설명 글보다 흐린 작은 글 */
@Composable
private fun Note(text: String) {
    Label(text, NOTE_TEXT, color = LocalKineticaContentColor.current.copy(alpha = NOTE_ALPHA))
}

private fun SnapshotStateList<KChatMessage>.replaceStatus(key: Any, status: KChatStatus) {
    val index = indexOfFirst { it.key == key }
    if (index < 0) return
    val old = this[index]
    this[index] = KChatMessage(old.key, old.sender, old.side, old.timeMillis, old.text, status, old.replyTo)
}

private fun now(): Long = System.currentTimeMillis()

private fun seedThread(): List<KChatMessage> {
    val now = now()
    val yesterday = now - DAY_MS
    return listOf(
        KChatMessage("y1", MINJI, KChatSide.Received, yesterday, "내일 전시회 몇 시에 볼까요?"),
        KChatMessage("y2", MINJI, KChatSide.Received, yesterday + MINUTE_MS, "오전이 덜 붐빈대요"),
        KChatMessage("y3", ME, KChatSide.Sent, yesterday + 3 * MINUTE_MS, "11시 어때요?", KChatStatus.Read),
        KChatMessage("y4", JUNHO, KChatSide.Received, yesterday + 5 * MINUTE_MS, "저도 갈게요 🙌"),
        KChatMessage("t1", MINJI, KChatSide.Received, now - 40 * MINUTE_MS, "입구 앞에 도착했어요"),
        KChatMessage("t2", MINJI, KChatSide.Received, now - 39 * MINUTE_MS, "사진 찍어 둘게요 📸"),
        KChatMessage(
            "t3",
            ME,
            KChatSide.Sent,
            now - 30 * MINUTE_MS,
            "5분이면 가요",
            KChatStatus.Read,
            KChatMessage("t1", MINJI, KChatSide.Received, 0, "입구 앞에 도착했어요").toQuote(),
        ),
        KChatMessage("t4", ME, KChatSide.Sent, now - 29 * MINUTE_MS, "커피 사 갈까요?", KChatStatus.Failed),
    )
}

/** 위로 올렸을 때 붙이는 이전 메시지 한 묶음. [batch]가 작을수록 오래된 묶음이다. */
private fun olderBatch(batch: Int): List<KChatMessage> {
    val base = now() - (OLDER_BATCHES - batch + 2) * DAY_MS
    return (0 until OLDER_SIZE).map { i ->
        val mine = i % 3 == 2
        KChatMessage(
            "o$batch-$i",
            when {
                mine -> ME
                i % 2 == 0 -> MINJI
                else -> JUNHO
            },
            if (mine) KChatSide.Sent else KChatSide.Received,
            base + i * 2 * MINUTE_MS,
            OLDER_TEXTS[i % OLDER_TEXTS.size],
            if (mine) KChatStatus.Read else null,
        )
    }
}

private val REPLIES = listOf("좋아요!", "그럼 거기서 봐요", "ㅋㅋ 알겠어요", "잠깐만요, 확인해 볼게요")
private val OLDER_TEXTS = listOf("이번 주말 시간 돼요?", "토요일 오후요", "좋아요, 장소는요?", "성수 쪽 어때요", "괜찮아요", "예약해 둘게요")
private val THREAD_HEIGHT = 520.dp
private val THREAD_TALL = 760.dp
private val EMOJI_PANEL = 260.dp
private val PICKER_HEIGHT = 360.dp
private const val OLDER_BATCHES = 2
private const val OLDER_SIZE = 12
private const val NOTE_PREVIEW = 16
private const val NOTE_TEXT = 13
private const val NOTE_ALPHA = 0.6f
private const val SEND_MS = 700L
private const val TYPING_MS = 1_600L
private const val LOAD_MS = 900L
private const val MINUTE_MS = 60_000L
private const val DAY_MS = 86_400_000L

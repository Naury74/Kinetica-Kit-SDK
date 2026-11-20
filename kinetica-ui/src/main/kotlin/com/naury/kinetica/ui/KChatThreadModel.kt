package com.naury.kinetica.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

/**
 * [KChatThread]에서 메시지를 보낸 사람.
 *
 * @property id 사람을 가리키는 값. 같은 [id]가 이어 보낸 메시지가 한 묶음이 된다.
 * @property avatar 받은 메시지 묶음 끝에 그리는 아바타. 이름은 [KAvatarData.name]을 쓴다.
 */
@Immutable
public class KChatSender(public val id: String, public val avatar: KAvatarData) {
    /** 보낸 사람 이름. 묶음 첫 메시지 위에 보이고 TalkBack이 메시지 앞에 읽는다. */
    public val name: String get() = avatar.name

    override fun equals(other: Any?): Boolean = other is KChatSender && id == other.id && avatar == other.avatar

    override fun hashCode(): Int = id.hashCode() * HASH + avatar.hashCode()
}

/**
 * 답장 메시지 위에 붙는 인용. 원래 메시지가 목록에 아직 없어도(오래된 메시지) 그대로 그릴 수 있게 이름과 글을 함께 들고 있다.
 *
 * @property key 인용한 메시지의 [KChatMessage.key]. 인용을 누르면 이 메시지가 목록에 있을 때 그 자리로 스크롤한다.
 * @property senderName 인용한 메시지를 보낸 사람 이름
 * @property text 인용한 메시지 글. 두 줄까지 보이고 넘치면 말줄임표로 끝난다.
 */
@Immutable
public class KChatQuote(public val key: Any, public val senderName: String, public val text: String) {
    override fun equals(other: Any?): Boolean =
        other is KChatQuote && key == other.key && senderName == other.senderName && text == other.text

    override fun hashCode(): Int = (key.hashCode() * HASH + senderName.hashCode()) * HASH + text.hashCode()
}

/**
 * [KChatThread]에 넣는 메시지 하나. 호스트의 데이터 모델을 그대로 넘기지 않고 화면에 필요한 값만 옮겨 담는다.
 *
 * Kotlin에서는 같은 이름의 함수 `KChatMessage(key, sender, side, timeMillis, text, status, replyTo)`로 만들고,
 * Java에서는 [Builder]로 만든다. 일부만 바꾼 값은 [copy]나 [toBuilder]로 만든다.
 * 나중 판에서 값이 늘면 [Builder]에 설정만 더하므로 이미 컴파일된 호출자는 다시 컴파일하지 않아도 된다.
 *
 * @property key 메시지를 가리키는 값. 목록 안에서 겹치면 안 되며, 밀어서 답장하는 중인 위치 같은 행 상태가 이 값에 묶인다.
 *   `LazyColumn` 키로 쓰므로 `Bundle`에 넣을 수 있는 값(String, Long 등)이어야 하고, 아니면 목록을 그릴 때 [IllegalArgumentException]이 난다.
 * @property sender 보낸 사람
 * @property side 내가 보냈는지([KChatSide.Sent]), 받았는지
 * @property timeMillis 보낸 시각. 1970-01-01T00:00Z부터 잰 밀리초다. 날짜 구분선과 묶기, 시각 글에 쓴다.
 * @property text 메시지 글. 말풍선 기본 내용이고, 사진처럼 다른 내용을 그릴 때도 TalkBack과 답장 인용이 이 글을 쓰므로 '사진' 같은 설명을 넣는다.
 * @property status 보낸 메시지의 전송 상태. 받은 메시지는 null이다.
 * @property replyTo 이 메시지가 답장이면 인용한 메시지
 */
@Immutable
public class KChatMessage internal constructor(builder: Builder) {
    public val key: Any = builder.key
    public val sender: KChatSender = builder.sender
    public val side: KChatSide = builder.side
    public val timeMillis: Long = builder.timeMillis
    public val text: String = builder.text
    public val status: KChatStatus? = builder.status
    public val replyTo: KChatQuote? = builder.replyTo

    /** 이 메시지를 인용하는 [KChatQuote]를 만든다. 답장을 보낼 때 새 메시지의 [replyTo]에 넣는다. */
    public fun toQuote(): KChatQuote = KChatQuote(key, sender.name, text)

    /** 이 메시지의 값을 모두 옮겨 담은 [Builder] */
    public fun toBuilder(): Builder = Builder(key, sender, side, timeMillis, text).also {
        it.status = status
        it.replyTo = replyTo
    }

    /** [block]에서 바꾼 값만 다른 복사본. 예: `message.copy { status = KChatStatus.Read }` */
    public fun copy(block: Builder.() -> Unit): KChatMessage = toBuilder().apply(block).build()

    override fun equals(other: Any?): Boolean = other is KChatMessage &&
        key == other.key &&
        sender == other.sender &&
        side == other.side &&
        timeMillis == other.timeMillis &&
        text == other.text &&
        status == other.status &&
        replyTo == other.replyTo

    override fun hashCode(): Int {
        var result = key.hashCode()
        result = result * HASH + sender.hashCode()
        result = result * HASH + side.hashCode()
        result = result * HASH + timeMillis.hashCode()
        result = result * HASH + text.hashCode()
        result = result * HASH + (status?.hashCode() ?: 0)
        return result * HASH + (replyTo?.hashCode() ?: 0)
    }

    override fun toString(): String = "KChatMessage(key=$key, side=$side, timeMillis=$timeMillis, status=$status)"

    /**
     * [KChatMessage]를 만드는 빌더. 꼭 필요한 값은 생성자로 받고, 나머지는 속성으로 정한 뒤 [build]를 부른다.
     * 각 값의 뜻은 [KChatMessage]의 같은 이름 속성과 같다.
     */
    public class Builder(
        public var key: Any,
        public var sender: KChatSender,
        public var side: KChatSide,
        public var timeMillis: Long,
        public var text: String,
    ) {
        /** 보낸 메시지의 전송 상태. 받은 메시지는 null로 둔다. */
        public var status: KChatStatus? = null

        /** 이 메시지가 답장이면 인용한 메시지 */
        public var replyTo: KChatQuote? = null

        /** 지금 값으로 메시지를 만든다. */
        public fun build(): KChatMessage = KChatMessage(this)
    }
}

/**
 * [KChatMessage]를 만든다. 값의 뜻은 [KChatMessage]의 같은 이름 속성과 같다. 이 함수의 파라미터는 늘리지 않고, 새 값은 [KChatMessage.Builder]에만 더한다.
 */
@Suppress("FunctionName", "LongParameterList") // 클래스 생성자처럼 쓰는 팩토리이고, 메시지 하나를 이루는 값을 한 번에 받는다.
public fun KChatMessage(
    key: Any,
    sender: KChatSender,
    side: KChatSide,
    timeMillis: Long,
    text: String,
    status: KChatStatus? = null,
    replyTo: KChatQuote? = null,
): KChatMessage = KChatMessage.Builder(key, sender, side, timeMillis, text).also {
    it.status = status
    it.replyTo = replyTo
}.build()

/** [KChatThread]의 기본값 */
public object KChatThreadDefaults {
    /** 같은 사람이 보낸 메시지를 한 묶음으로 보는 최대 간격. 3분이다. */
    public const val GROUP_WINDOW_MILLIS: Long = 3 * 60 * 1000L

    /** 위 끝에서 이만큼 남았을 때 이전 메시지를 불러온다(행 수). */
    public const val LOAD_EARLIER_THRESHOLD: Int = 5
}

/**
 * [KChatThread]의 스크롤, 답장 대상, 아직 보지 않은 새 메시지 수.
 * [rememberKChatThreadState]로 만들며, 화면을 회전하거나 프로세스가 다시 만들어져도 스크롤 자리와 답장 대상, 새 메시지 수가 유지된다.
 */
@Stable
public class KChatThreadState internal constructor(
    firstIndex: Int,
    firstOffset: Int,
    restoredReplyKey: Any? = null,
    restoredNewCount: Int = 0,
    restoredNewestKey: Any? = null,
) {
    /** 메시지 목록의 스크롤 상태. 목록은 아래가 처음(`reverseLayout`)이라 0번 항목이 가장 새 메시지다. */
    public val listState: LazyListState = LazyListState(firstIndex, firstOffset)

    /** 입력창 위에 인용으로 보이는 답장 대상. 없으면 null이다. */
    public var replyTo: KChatMessage? by mutableStateOf(null)
        private set

    /** 위로 스크롤해 있는 동안 도착한 새 메시지 수. 맨 아래로 돌아오면 0이 된다. */
    public var newMessageCount: Int by mutableIntStateOf(restoredNewCount)
        private set

    /** 맨 아래(가장 새 메시지)를 보고 있으면 true */
    public val isAtBottom: Boolean
        get() = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset <= BOTTOM_SLOP_PX

    /** [message]에 답장한다. 입력창 위에 인용이 나타난다. */
    public fun startReply(message: KChatMessage) {
        pendingReplyKey = null
        replyTo = message
    }

    /** 답장을 그만둔다. 보낸 뒤에도 호출한 쪽이 부른다. */
    public fun cancelReply() {
        pendingReplyKey = null
        replyTo = null
    }

    /** 맨 아래로 스크롤하고 새 메시지 수를 0으로 되돌린다. [animate]가 false면 바로 옮긴다. */
    public suspend fun scrollToBottom(animate: Boolean = true) {
        newMessageCount = 0
        if (animate) listState.animateScrollToItem(0) else listState.scrollToItem(0)
    }

    /** 지금 목록에 [key] 메시지가 있으면 그 자리로 스크롤하고 true를, 없으면 false를 돌려준다. */
    public suspend fun scrollToMessage(key: Any): Boolean {
        val index = rowKeys.indexOf(key)
        if (index < 0) return false
        listState.animateScrollToItem(index)
        return true
    }

    /** 지금 그리는 행 키. 0번이 가장 아래다. [scrollToMessage]가 메시지 자리를 찾는 데 쓴다. */
    internal var rowKeys: List<Any> = emptyList()

    /** 되살린 답장 대상 키. 처음 받는 메시지 목록에서 그 메시지를 찾아 [replyTo]로 되돌린 뒤 지운다. */
    private var pendingReplyKey: Any? = restoredReplyKey

    /** 마지막으로 본 가장 새 메시지 키와 시각. 새 메시지가 몇 개 붙었는지 세는 데 쓴다. */
    private var newestKey: Any? = restoredNewestKey
    private var newestTime = Long.MIN_VALUE

    /** 직전 목록의 메시지 키 */
    private var knownKeys: Set<Any> = emptySet()
    private var seeded = false
    private val restored = restoredNewestKey != null

    /**
     * 메시지 목록이 바뀌었을 때 새로 붙은 메시지를 센다. [visibleRowKeys]는 지금 화면에 보이는 행 키다.
     *
     * 새 메시지는 직전 목록에 없던 키이면서 직전 가장 새 메시지보다 아래에 붙은 것만이다. 위에 이전 메시지가 붙거나,
     * 임시 키가 서버 키로 바뀌는 것처럼 같은 메시지의 키만 바뀐 것은 세지 않는다. 직전 가장 새 메시지가 사라졌으면
     * 직전 목록에도 있던 메시지 중 가장 아래 것을 기준으로 삼고, 그것도 없으면 아무것도 세지 않는다.
     * 새 메시지가 있고, 맨 아래를 보고 있었거나 내가 보낸 메시지가 붙었으면 맨 아래로 가야 하므로 true를 돌려준다.
     * 아니면 받은 새 메시지 수를 [newMessageCount]에 더한다.
     */
    internal fun onMessages(messages: List<KChatMessage>, visibleRowKeys: Set<Any>): Boolean {
        // 호스트가 메시지를 나중에 채우면 첫 목록이 비어 있으므로, 비어 있는 동안은 기준을 잡지 않는다.
        if (messages.isEmpty() && !seeded) return false
        restoreReply(messages)
        val previousKey = newestKey
        val previousTime = newestTime
        val previousKeys = knownKeys
        val first = !seeded
        seeded = true
        val newest = messages.lastOrNull()
        newestKey = newest?.key
        newestTime = newest?.timeMillis ?: Long.MIN_VALUE
        knownKeys = messages.mapTo(HashSet()) { it.key }
        if (first) {
            // 되살린 직후에는 직전 목록이 없으므로, 저장해 둔 가장 새 메시지 뒤에 붙은 받은 메시지만 센다.
            if (restored && previousKey != null) newMessageCount += receivedAfter(messages, previousKey)
            return false
        }
        val changed = newest != null && newest.key != previousKey
        val added = if (changed) addedMessages(messages, previousKey, previousTime, previousKeys) else emptyList()
        // 새 행이 들어와도 목록은 보던 행을 제자리에 두므로, 직전의 가장 새 메시지가 보이면 맨 아래를 보고 있던 것이다.
        val follow = added.isNotEmpty() &&
            (previousKey == null || previousKey in visibleRowKeys || added.any { it.side == KChatSide.Sent })
        if (follow) newMessageCount = 0 else newMessageCount += added.count { it.side == KChatSide.Received }
        return follow
    }

    private fun restoreReply(messages: List<KChatMessage>) {
        val key = pendingReplyKey ?: return
        pendingReplyKey = null
        if (replyTo == null) replyTo = messages.firstOrNull { it.key == key }
    }

    /** 맨 아래로 돌아왔을 때 새 메시지 수를 지운다. */
    internal fun clearNew() {
        newMessageCount = 0
    }

    internal companion object {
        val Saver: Saver<KChatThreadState, *> = listSaver<KChatThreadState, Any?>(
            save = {
                listOf(
                    it.listState.firstVisibleItemIndex,
                    it.listState.firstVisibleItemScrollOffset,
                    it.replyTo?.key ?: it.pendingReplyKey,
                    it.newMessageCount,
                    it.newestKey,
                )
            },
            restore = { KChatThreadState(it[0] as Int, it[1] as Int, it[2], it[3] as Int, it[4]) },
        )
    }
}

/** [previousKey] 메시지 뒤에 붙은 받은 메시지 수. 그 메시지가 목록에 없으면 0이다. */
private fun receivedAfter(messages: List<KChatMessage>, previousKey: Any): Int {
    val at = messages.indexOfLast { it.key == previousKey }
    if (at < 0) return 0
    return messages.subList(at + 1, messages.size).count { it.side == KChatSide.Received }
}

/** 직전 목록([previousKeys])에 없고 직전 가장 새 메시지보다 아래에 붙은 메시지 */
private fun addedMessages(messages: List<KChatMessage>, previousKey: Any?, previousTime: Long, previousKeys: Set<Any>): List<KChatMessage> {
    if (previousKey == null) return messages
    val at = messages.indexOfLast { it.key == previousKey }
    if (at >= 0) return messages.subList(at + 1, messages.size).filter { it.key !in previousKeys }
    // 직전 가장 새 메시지가 사라졌으면 남은 옛 메시지 중 가장 아래 것 뒤에서, 직전 가장 새 메시지보다 늦게 보낸 것만 새로 본다.
    // 시각까지 보는 것은 임시 키가 서버 키로 바뀐 같은 메시지를 새 메시지로 세지 않기 위해서다.
    val anchor = messages.indexOfLast { it.key in previousKeys }
    if (anchor < 0) return emptyList()
    return messages.subList(anchor + 1, messages.size).filter { it.key !in previousKeys && it.timeMillis > previousTime }
}

/**
 * [KChatThread]의 상태를 만든다. 스크롤 자리, 답장 대상, 새 메시지 수는 화면을 회전하거나 프로세스가 다시 만들어져도 유지된다.
 * 답장 대상은 키만 저장하므로, 되살린 뒤 처음 받는 비어 있지 않은 메시지 목록에 그 키가 없으면 답장 대상 없이 시작한다.
 */
@Composable
public fun rememberKChatThreadState(): KChatThreadState = rememberSaveable(saver = KChatThreadState.Saver) { KChatThreadState(0, 0) }

/** 목록 한 줄. 날짜 구분선이거나 메시지다. */
internal sealed interface ChatRow {
    val key: Any
}

/** 날짜 구분선 행. 목록 키는 `Bundle`에 넣을 수 있어야 하므로 글자로 둔다. */
@Immutable
internal class ChatDayRow(val day: LocalDate) : ChatRow {
    override val key: Any = DAY_KEY_PREFIX + day.toEpochDay()

    override fun equals(other: Any?): Boolean = other is ChatDayRow && day == other.day

    override fun hashCode(): Int = day.hashCode()
}

/**
 * 메시지 한 줄.
 *
 * @property position 같은 사람 묶음 안 위치. 말풍선 모서리와 꼬리를 정한다.
 * @property showName 받은 메시지 묶음의 첫 메시지면 true. 위에 이름을 적는다.
 * @property showAvatar 받은 메시지 묶음의 마지막 메시지면 true. 옆에 아바타를 그린다.
 */
// 메시지가 하나 붙을 때마다 행 목록을 새로 만들므로, 내용이 같은 행은 같다고 봐야 바뀌지 않은 행의 재구성을 건너뛴다.
@Immutable
internal class ChatMessageRow(
    val message: KChatMessage,
    val position: KChatGroupPosition,
    val showName: Boolean,
    val showAvatar: Boolean,
) : ChatRow {
    override val key: Any = message.key

    override fun equals(other: Any?): Boolean = other is ChatMessageRow &&
        message == other.message &&
        position == other.position &&
        showName == other.showName &&
        showAvatar == other.showAvatar

    override fun hashCode(): Int {
        var result = message.hashCode()
        result = result * HASH + position.hashCode()
        result = result * HASH + showName.hashCode()
        return result * HASH + showAvatar.hashCode()
    }

    /** 시각과 상태는 묶음 끝에만 적는다. 실패는 어디에 있든 보인다. */
    val showMeta: Boolean
        get() = position == KChatGroupPosition.Single || position == KChatGroupPosition.Last || message.status == KChatStatus.Failed
}

/**
 * [messages](오래된 것부터)를 화면에 놓을 행으로 바꾼다. 결과는 가장 새 행이 0번이다(`reverseLayout` 목록용).
 * 날이 바뀌는 곳마다 날짜 구분선을 넣고, 같은 사람이 같은 날 [groupWindowMillis] 안에 이어 보낸 메시지를 한 묶음으로 본다.
 */
internal fun chatThreadRows(messages: List<KChatMessage>, zone: ZoneId, groupWindowMillis: Long): List<ChatRow> {
    val days = messages.map { Instant.ofEpochMilli(it.timeMillis).atZone(zone).toLocalDate() }
    fun joined(a: Int, b: Int): Boolean = a in messages.indices &&
        b in messages.indices &&
        messages[a].sender.id == messages[b].sender.id &&
        messages[a].side == messages[b].side &&
        days[a] == days[b] &&
        abs(messages[b].timeMillis - messages[a].timeMillis) <= groupWindowMillis
    val rows = ArrayList<ChatRow>(messages.size + DAY_ROWS_GUESS)
    for (i in messages.indices) {
        if (i == 0 || days[i] != days[i - 1]) rows += ChatDayRow(days[i])
        val position = chatGroupPosition(joined(i - 1, i), joined(i, i + 1))
        val received = messages[i].side == KChatSide.Received
        val first = position == KChatGroupPosition.Single || position == KChatGroupPosition.First
        val last = position == KChatGroupPosition.Single || position == KChatGroupPosition.Last
        rows += ChatMessageRow(messages[i], position, showName = received && first, showAvatar = received && last)
    }
    rows.reverse()
    return rows
}

private const val HASH = 31
private const val DAY_ROWS_GUESS = 4
private const val BOTTOM_SLOP_PX = 8
private const val DAY_KEY_PREFIX = "kinetica-chat-day:"

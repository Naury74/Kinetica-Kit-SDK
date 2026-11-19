package com.naury.kinetica.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KChatThreadTest {
    @get:Rule
    val compose = createComposeRule()

    private val ana = KChatSender("ana", KAvatarData("Ana"))
    private val me = KChatSender("me", KAvatarData("Me"))

    /** 2024-03-05 14:00 UTC부터 [minute]분 뒤 */
    private fun at(minute: Long, day: Long = 0): Long =
        ZonedDateTime.of(2024, 3, 5, 14, 0, 0, 0, ZoneOffset.UTC).plusDays(day).plusMinutes(minute).toInstant().toEpochMilli()

    private fun received(key: String, text: String, minute: Long, day: Long = 0, sender: KChatSender = ana) =
        KChatMessage(key, sender, KChatSide.Received, at(minute, day), text)

    private fun manyMessages(count: Int) =
        mutableStateListOf<KChatMessage>().apply { addAll((0 until count).map { received("m$it", "message $it", it.toLong()) }) }

    private fun sent(key: String, text: String, minute: Long, status: KChatStatus? = KChatStatus.Read, replyTo: KChatQuote? = null) =
        KChatMessage(key, me, KChatSide.Sent, at(minute), text, status, replyTo)

    @Test
    fun `같은 사람이 시간 안에 이어 보낸 메시지를 묶고 날마다 구분선을 넣는다`() {
        val messages = listOf(
            received("1", "a", 0),
            received("2", "b", 1),
            received("3", "c", 2),
            received("4", "d", 30),
            sent("5", "e", 31),
            received("6", "f", 0, day = 1),
        )
        val rows = chatThreadRows(messages, ZoneOffset.UTC, KChatThreadDefaults.GROUP_WINDOW_MILLIS).reversed()
        assertThat(rows.map { (it as? ChatDayRow)?.day?.dayOfMonth ?: (it as ChatMessageRow).message.key })
            .containsExactly(5, "1", "2", "3", "4", "5", 6, "6").inOrder()
        val byKey = rows.filterIsInstance<ChatMessageRow>().associateBy { it.message.key }
        assertThat(byKey.getValue("1").position).isEqualTo(KChatGroupPosition.First)
        assertThat(byKey.getValue("2").position).isEqualTo(KChatGroupPosition.Middle)
        assertThat(byKey.getValue("3").position).isEqualTo(KChatGroupPosition.Last)
        // 30분 뒤 메시지는 같은 사람이어도 새 묶음이다.
        assertThat(byKey.getValue("4").position).isEqualTo(KChatGroupPosition.Single)
        // 이름은 묶음 처음, 아바타는 묶음 끝 받은 메시지에만
        assertThat(byKey.getValue("1").showName).isTrue()
        assertThat(byKey.getValue("1").showAvatar).isFalse()
        assertThat(byKey.getValue("3").showAvatar).isTrue()
        assertThat(byKey.getValue("5").showAvatar).isFalse()
        // 시각과 상태는 묶음 끝에만
        assertThat(byKey.getValue("2").showMeta).isFalse()
        assertThat(byKey.getValue("3").showMeta).isTrue()
    }

    @Test
    fun `위로 올려 둔 동안 받은 메시지만 세고 내가 보내면 맨 아래로 간다`() {
        val state = KChatThreadState(0, 0)
        val base = listOf(received("1", "a", 0))
        assertThat(state.onMessages(base, emptySet())).isFalse()
        // 직전 가장 새 메시지가 보이지 않으면 위로 올려 둔 것이다.
        assertThat(state.onMessages(base + received("2", "b", 1) + received("3", "c", 2), emptySet())).isFalse()
        assertThat(state.newMessageCount).isEqualTo(2)
        // 위에 이전 메시지가 붙는 것은 세지 않는다.
        val older = listOf(received("0", "z", -5)) + base + received("2", "b", 1) + received("3", "c", 2)
        assertThat(state.onMessages(older, emptySet())).isFalse()
        assertThat(state.newMessageCount).isEqualTo(2)
        assertThat(state.onMessages(older + sent("4", "d", 3), emptySet())).isTrue()
        assertThat(state.newMessageCount).isEqualTo(0)
        // 맨 아래를 보고 있으면 받은 메시지도 따라간다.
        assertThat(state.onMessages(older + sent("4", "d", 3) + received("5", "e", 4), setOf<Any>("4"))).isTrue()
    }

    @Test
    fun `메시지 하나를 보낸 사람과 내용과 시각과 상태로 한 번에 읽는다`() {
        compose.setContent {
            KChatThread(
                listOf(received("1", "Hello", 14), sent("2", "Hi there", 15)),
                Modifier.fillMaxSize(),
                zone = ZoneOffset.UTC,
            )
        }
        compose.onNodeWithContentDescription("Ana, Hello, 2:14 PM").assertExists()
        compose.onNodeWithContentDescription("You, Hi there, 2:15 PM, Read").assertExists()
        // 말풍선 글은 따로 읽지 않는다.
        compose.onAllNodesWithText("Hello").assertCountEquals(0)
        compose.onNode(isHeading() and hasText("Tuesday, March 5, 2024")).assertExists()
    }

    @Test
    fun `답장 동작으로 입력줄 위에 인용이 뜨고 닫으면 사라진다`() {
        val state = KChatThreadState(0, 0)
        compose.setContent {
            KChatThread(
                listOf(received("1", "Lunch?", 0)),
                Modifier.fillMaxSize(),
                state = state,
                zone = ZoneOffset.UTC,
                onMessageLongClick = {},
                input = { KChatInput("", {}, onSend = {}) },
            )
        }
        val actions = compose.onNodeWithContentDescription("Ana, Lunch?", substring = true)
            .fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertThat(actions.map { it.label }).containsExactly("Reply", "More options").inOrder()
        compose.runOnIdle { actions.first().action() }
        assertThat(state.replyTo?.key).isEqualTo("1")
        compose.onNodeWithContentDescription("Replying to Ana, Lunch?").assertExists()
        compose.onNodeWithContentDescription("Cancel reply").performClick()
        compose.waitForIdle()
        assertThat(state.replyTo).isNull()
        compose.onNodeWithContentDescription("Replying to Ana, Lunch?").assertDoesNotExist()
    }

    @Test
    fun `끝 방향으로 끝까지 밀면 답장을 시작한다`() {
        val state = KChatThreadState(0, 0)
        compose.setContent {
            KChatThread(listOf(received("1", "Swipe me", 0)), Modifier.width(360.dp).height(600.dp), state = state, zone = ZoneOffset.UTC)
        }
        compose.onNodeWithContentDescription("Ana, Swipe me", substring = true).performTouchInput { swipeRight(left + 10f, right) }
        compose.waitForIdle()
        assertThat(state.replyTo?.key).isEqualTo("1")
    }

    @Test
    fun `답장 메시지는 인용 대상을 함께 읽고 실패한 메시지는 다시 보내기를 둔다`() {
        val retried = mutableListOf<Any>()
        compose.setContent {
            KChatThread(
                listOf(received("1", "Where?", 0), sent("2", "Cafe", 1, KChatStatus.Failed, replyTo = KChatQuote("1", "Ana", "Where?"))),
                Modifier.fillMaxSize(),
                zone = ZoneOffset.UTC,
                onRetry = { retried += it.key },
            )
        }
        val node = compose.onNodeWithContentDescription("You, In reply to Ana, Cafe, 2:01 PM, Not sent")
        val actions = node.fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertThat(actions.map { it.label }).containsExactly("Reply", "Resend").inOrder()
        compose.runOnIdle { actions.last().action() }
        assertThat(retried).containsExactly("2")
    }

    @Test
    fun `위로 올린 동안 온 메시지 수를 버튼으로 보이고 누르면 맨 아래로 간다`() {
        val messages = manyMessages(40)
        val state = KChatThreadState(0, 0)
        compose.setContent {
            CompositionLocalProvider(LocalKineticaReducedMotion provides true) {
                KChatThread(messages, Modifier.width(360.dp).height(400.dp).testTag("thread"), state = state, zone = ZoneOffset.UTC)
            }
        }
        compose.onNodeWithTag("thread").assertExists()
        compose.runOnIdle { runBlocking { state.listState.scrollToItem(30) } }
        compose.waitForIdle()
        compose.runOnIdle {
            messages += received("n1", "new 1", 50)
            messages += received("n2", "new 2", 51)
        }
        compose.waitForIdle()
        assertThat(state.newMessageCount).isEqualTo(2)
        compose.onNodeWithContentDescription("2 new messages").assertIsDisplayed().performClick()
        compose.waitForIdle()
        assertThat(state.isAtBottom).isTrue()
        assertThat(state.newMessageCount).isEqualTo(0)
        compose.onNodeWithContentDescription("Ana, new 2", substring = true).assertIsDisplayed()
    }

    @Test
    fun `위 끝에 가까워지면 이전 메시지를 한 번 불러온다`() {
        var loads = 0
        val messages = manyMessages(30)
        compose.setContent {
            KChatThread(
                messages,
                Modifier.width(360.dp).height(400.dp).testTag("thread"),
                zone = ZoneOffset.UTC,
                onLoadEarlier = { loads++ },
            )
        }
        compose.waitForIdle()
        assertThat(loads).isEqualTo(0)
        compose.onNodeWithTag("thread").performScrollToIndexIn(30)
        compose.waitForIdle()
        assertThat(loads).isEqualTo(1)
        compose.onNodeWithTag("thread").performScrollToIndexIn(29)
        compose.waitForIdle()
        assertThat(loads).isEqualTo(1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `키가 겹치면 거부한다`() {
        compose.setContent { KChatThread(listOf(received("1", "a", 0), received("1", "b", 1))) }
    }

    /** 목록 노드는 스레드 안 LazyColumn이므로 태그 노드의 자식에서 스크롤한다. */
    private fun androidx.compose.ui.test.SemanticsNodeInteraction.performScrollToIndexIn(index: Int) {
        compose.onNode(
            hasScrollToIndexAction() and hasAnyAncestor(hasTestTag("thread")),
        ).performScrollToIndex(index)
    }
}

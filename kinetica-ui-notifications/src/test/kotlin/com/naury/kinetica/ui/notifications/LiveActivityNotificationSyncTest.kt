package com.naury.kinetica.ui.notifications

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.naury.kinetica.ui.KLiveActivity
import com.naury.kinetica.ui.KLiveActivityState
import java.time.Duration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** 앱 안 라이브 활동 상태를 알림으로 비추는 동기화: 갱신 빈도 제한, 시작과 끝, 컴포저블 연결. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LiveActivityNotificationSyncTest {
    @get:Rule
    val compose = createComposeRule()

    private class Sink(override val key: Any = "live") : LiveNotificationSink {
        val posts = mutableListOf<Pair<Int, KLiveActivityNotification>>()
        val cancels = mutableListOf<Int>()
        var shown = listOf<Int>()

        override fun shownOngoing(): List<Int> = shown

        override fun post(id: Int, content: KLiveActivityNotification): Boolean {
            posts += id to content
            return true
        }

        override fun cancel(id: Int) {
            cancels += id
        }
    }

    private fun activity(id: String, status: String, progress: (() -> Float)? = null) =
        KLiveActivity(id, id, status, leading = {}, trailing = {}, expanded = {}, progress = progress)

    private fun content(activity: KLiveActivity) = KLiveActivityNotifications.from(activity, android.R.drawable.stat_sys_download)

    private fun TestScope.handoff() = LiveNotificationHandoff(backgroundScope, 5_000L)

    private fun TestScope.settle() {
        Snapshot.sendApplyNotifications()
        runCurrent()
    }

    @Test
    fun `내용 변경은 간격마다 한 번만 마지막 값으로 올리고 시작과 끝은 바로 보인다`() = runTest {
        val sink = Sink()
        val state = KLiveActivityState()
        val job = launch {
            val onEnd = { a: KLiveActivity -> content(a).copy { text = "끝났어요" } }
            syncLiveNotifications(sink, state, LiveSyncOptions(1_000L), handoff(), { it.hashCode() }, onEnd, ::content)
        }
        settle()
        state.start(activity("a", "0"))
        settle()
        assertThat(sink.posts.map { it.second.text }).containsExactly("0")

        // 1초 동안 열 번 바뀌어도 그 사이에는 올리지 않는다.
        repeat(10) {
            state.update(activity("a", "${it + 1}"))
            settle()
            advanceTimeBy(90)
            runCurrent()
        }
        assertThat(sink.posts).hasSize(1)
        advanceTimeBy(200)
        runCurrent()
        assertThat(sink.posts.map { it.second.text }).containsExactly("0", "10").inOrder()

        // 같은 내용은 다시 올리지 않는다.
        state.update(activity("a", "10"))
        settle()
        advanceTimeBy(2_000)
        runCurrent()
        assertThat(sink.posts).hasSize(2)

        // 새 활동은 간격을 기다리지 않는다.
        state.update(activity("a", "11"))
        settle()
        state.start(activity("b", "x"))
        settle()
        assertThat(sink.posts.map { it.second.text }).containsExactly("0", "10", "11", "x").inOrder()

        // 끝난 활동은 바로 지울 수 있는 마지막 알림으로 바뀐다.
        state.end("a")
        settle()
        val last = sink.posts.last()
        assertThat(last.first).isEqualTo("a".hashCode())
        assertThat(last.second.text).isEqualTo("끝났어요")
        assertThat(last.second.ongoing).isFalse()
        assertThat(last.second.requestPromoted).isFalse()
        assertThat(sink.cancels).isEmpty()

        // 취소되면 아직 진행 중인 알림(b)만 내린다.
        job.cancel()
        runCurrent()
        assertThat(sink.cancels).containsExactly("b".hashCode())
    }

    @Test
    fun `진행 람다가 읽는 상태가 바뀌어도 간격을 지키고 null 내용은 알림을 내린다`() = runTest {
        val sink = Sink()
        val state = KLiveActivityState()
        val progress = mutableFloatStateOf(0f)
        var hidden by mutableStateOf(false)
        val job = launch {
            syncLiveNotifications(sink, state, LiveSyncOptions(1_000L), handoff(), { it.hashCode() }, { null }) {
                if (hidden) null else content(it)
            }
        }
        settle()
        state.start(activity("d", "배달") { progress.floatValue })
        settle()
        // 한 프레임(16ms)마다 진행이 바뀌는 3초 동안 올린 횟수는 처음 한 번과 초마다 한 번이다.
        repeat(180) {
            progress.floatValue = it / 180f
            settle()
            advanceTimeBy(16)
            runCurrent()
        }
        advanceTimeBy(1_000)
        runCurrent()
        assertThat(sink.posts.size).isIn(4..5)
        assertThat(sink.posts.last().second.progress).isWithin(0.001f).of(179 / 180f)

        hidden = true
        settle()
        advanceTimeBy(1_000)
        runCurrent()
        assertThat(sink.cancels).containsExactly("d".hashCode())

        // 끝 알림이 없으면 이미 내린 알림을 다시 내리지 않는다.
        state.end("d")
        settle()
        job.cancel()
        runCurrent()
        assertThat(sink.cancels).containsExactly("d".hashCode())
    }

    @Test
    fun `취소되면 ongoing을 끈 알림은 남기고 진행 중 알림만 내린다`() = runTest {
        val sink = Sink()
        val state = KLiveActivityState()
        val job = launch {
            syncLiveNotifications(sink, state, LiveSyncOptions(0L), handoff(), { it.hashCode() }, { null }) {
                if (it.id == "done") content(it).copy { ongoing = false } else content(it)
            }
        }
        settle()
        state.start(activity("live", "진행"))
        state.start(activity("done", "다 됐어요"))
        settle()
        assertThat(sink.posts).hasSize(2)

        job.cancel()
        runCurrent()
        assertThat(sink.cancels).containsExactly("live".hashCode())
    }

    @Test
    fun `새 동기화는 프로세스가 죽으며 남긴 진행 중 알림을 내리고 지금 활동의 알림은 남긴다`() = runTest {
        val sink = Sink()
        val state = KLiveActivityState()
        state.start(activity("a", "진행"))
        // 앞 프로세스가 올린 채 죽은 알림 둘. a는 지금 활동이라 이어서 쓰고, 7은 아무도 맡지 않는다.
        sink.shown = listOf("a".hashCode(), 7)
        val job = launch { syncLiveNotifications(sink, state, LiveSyncOptions(0L), handoff(), { it.hashCode() }, { null }, ::content) }
        settle()
        assertThat(sink.cancels).containsExactly(7)
        assertThat(sink.posts.map { it.first }).containsExactly("a".hashCode())

        // 정리는 시작할 때 한 번만 한다.
        sink.shown = listOf(8)
        state.start(activity("b", "진행"))
        settle()
        assertThat(sink.cancels).containsExactly(7)
        job.cancel()
    }

    @Test
    fun `다른 동기화가 맡은 알림은 시작할 때 정리하지 않는다`() = runTest {
        val handoff = handoff()
        val first = Sink()
        val firstState = KLiveActivityState().apply { start(activity("a", "진행")) }
        val one = launch { syncLiveNotifications(first, firstState, LiveSyncOptions(0L), handoff, { it.hashCode() }, { null }, ::content) }
        settle()
        val second = Sink().apply { shown = listOf("a".hashCode()) }
        val two = launch {
            syncLiveNotifications(second, KLiveActivityState(), LiveSyncOptions(0L), handoff, { it.hashCode() }, { null }, ::content)
        }
        settle()
        assertThat(second.cancels).isEmpty()
        one.cancel()
        two.cancel()
    }

    @Test
    fun `미룬 정리는 새 동기화가 같은 id를 이어받으면 내리지도 다시 올리지도 않는다`() = runTest {
        val handoff = handoff()
        val sink = Sink()
        val state = KLiveActivityState().apply { start(activity("a", "진행")) }
        val deferred = LiveSyncOptions(0L, deferRelease = { true })
        val old = launch { syncLiveNotifications(sink, state, deferred, handoff, { it.hashCode() }, { null }, ::content) }
        settle()
        assertThat(sink.posts).hasSize(1)
        // 액티비티가 다시 만들어지는 동안 앞 동기화가 끝난다.
        old.cancel()
        runCurrent()
        assertThat(sink.cancels).isEmpty()
        advanceTimeBy(1_000)

        sink.shown = listOf("a".hashCode())
        val next = launch { syncLiveNotifications(sink, state, deferred, handoff, { it.hashCode() }, { null }, ::content) }
        settle()
        advanceTimeBy(10_000)
        runCurrent()
        assertThat(sink.cancels).isEmpty()
        assertThat(sink.posts).hasSize(1)

        // 바뀐 내용은 같은 id로 갱신한다.
        state.update(activity("a", "거의 다 왔어요"))
        settle()
        assertThat(sink.posts.map { it.first }).containsExactly("a".hashCode(), "a".hashCode())
        assertThat(sink.cancels).isEmpty()
        next.cancel()
    }

    @Test
    fun `미룬 정리는 아무도 이어받지 않으면 유예 뒤에 내리고 채널이 바뀌면 같은 id로 다시 올린다`() = runTest {
        val handoff = handoff()
        val sink = Sink("live")
        val state = KLiveActivityState().apply { start(activity("a", "진행")) }
        val deferred = LiveSyncOptions(0L, deferRelease = { true })
        val old = launch { syncLiveNotifications(sink, state, deferred, handoff, { it.hashCode() }, { null }, ::content) }
        settle()
        old.cancel()
        runCurrent()
        advanceTimeBy(4_900)
        runCurrent()
        assertThat(sink.cancels).isEmpty()
        advanceTimeBy(200)
        runCurrent()
        assertThat(sink.cancels).containsExactly("a".hashCode())

        val loud = Sink("live-loud")
        val again = launch { syncLiveNotifications(sink, state, deferred, handoff, { it.hashCode() }, { null }, ::content) }
        settle()
        again.cancel()
        runCurrent()
        val moved = launch { syncLiveNotifications(loud, state, deferred, handoff, { it.hashCode() }, { null }, ::content) }
        settle()
        assertThat(loud.posts.map { it.first }).containsExactly("a".hashCode())
        advanceTimeBy(10_000)
        runCurrent()
        assertThat(sink.cancels).containsExactly("a".hashCode())
        moved.cancel()
    }

    @Test
    fun `진행 중 알림에는 고아 제한 시간을 붙이고 살아 있는 동안 절반마다 다시 올린다`() = runTest {
        val sink = Sink()
        val state = KLiveActivityState()
        val options = LiveSyncOptions(0L, orphanTimeoutMillis = 60_000L)
        val job = launch {
            syncLiveNotifications(sink, state, options, handoff(), { it.hashCode() }, { content(it).copy { text = "끝" } }) {
                if (it.id == "own") content(it).copy { timeoutMillis = 5_000L } else content(it)
            }
        }
        settle()
        state.start(activity("a", "진행"))
        state.start(activity("own", "진행"))
        settle()
        assertThat(sink.posts.map { it.second.timeoutMillis }).containsExactly(60_000L, 5_000L)

        advanceTimeBy(30_001)
        runCurrent()
        // 직접 제한 시간을 준 알림은 다시 올리지 않는다.
        assertThat(sink.posts.map { it.second.timeoutMillis }).containsExactly(60_000L, 5_000L, 60_000L)

        // 끝 알림은 사용자가 지울 수 있으므로 제한 시간을 붙이지 않는다.
        state.end("a")
        settle()
        assertThat(sink.posts.last().second.ongoing).isFalse()
        assertThat(sink.posts.last().second.timeoutMillis).isNull()
        job.cancel()
    }

    @Test
    fun `효과는 남은 tag 알림을 시작할 때 정리하고 채널이 바뀌어도 알림을 내리지 않는다`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        KLiveActivityNotifications.createChannel(app, "live", "진행 중인 활동")
        KLiveActivityNotifications.createChannel(app, "live-2", "진행 중인 활동 2")
        val system = app.getSystemService(NotificationManager::class.java)
        val manager = shadowOf(system)
        // 앞 프로세스가 남긴 진행 중 알림, 사용자가 지울 수 있는 끝 알림, 호스트가 tag 없이 올린 알림
        val stale = KLiveActivityNotifications.build(app, "live", content(activity("old", "진행")))
        val done = KLiveActivityNotifications.build(app, "live", content(activity("done", "끝")).copy { ongoing = false })
        system.notify(KLiveActivityNotifications.TAG, 1, stale)
        system.notify(KLiveActivityNotifications.TAG, 2, done)
        system.notify(3, stale)

        val state = KLiveActivityState()
        var channel by mutableStateOf("live")
        compose.setContent { KLiveActivityNotificationEffect(state, channel) { content(it) } }
        compose.waitForIdle()
        assertThat(system.activeNotifications.map { it.tag to it.id })
            .containsExactly(KLiveActivityNotifications.TAG to 2, null to 3)

        compose.runOnIdle { state.start(activity("delivery", "도착까지 12분")) }
        compose.waitForIdle()
        val id = KLiveActivityNotifications.notificationIdOf("delivery")
        assertThat(manager.getNotification(KLiveActivityNotifications.TAG, id)).isNotNull()

        compose.runOnIdle { channel = "live-2" }
        compose.waitForIdle()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(10))
        val moved = manager.getNotification(KLiveActivityNotifications.TAG, id)
        assertThat(moved).isNotNull()
        assertThat(moved.channelId).isEqualTo("live-2")
    }

    @Test
    fun `효과 컴포저블은 활동을 알림으로 올리고 꺼지면 내린다`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        KLiveActivityNotifications.createChannel(app, "live", "진행 중인 활동")
        val manager = shadowOf(app.getSystemService(NotificationManager::class.java))
        val state = KLiveActivityState()
        var enabled by mutableStateOf(true)
        compose.setContent {
            KLiveActivityNotificationEffect(state, "live", enabled = enabled) { content(it).copy { shortText = "12분" } }
        }
        compose.runOnIdle { state.start(activity("delivery", "도착까지 12분") { 0.4f }) }
        compose.waitForIdle()

        val id = KLiveActivityNotifications.notificationIdOf("delivery")
        val n = manager.getNotification(KLiveActivityNotifications.TAG, id)
        assertThat(n.extras.getCharSequence(Notification.EXTRA_TEXT).toString()).isEqualTo("도착까지 12분")
        assertThat(n.extras.getInt(Notification.EXTRA_PROGRESS)).isEqualTo(400)
        assertThat(n.flags and Notification.FLAG_ONGOING_EVENT).isNotEqualTo(0)

        compose.runOnIdle { enabled = false }
        compose.waitForIdle()
        assertThat(manager.allNotifications).isEmpty()
    }
}

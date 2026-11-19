package com.naury.kinetica.ui

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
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

    private class Sink : LiveNotificationSink {
        val posts = mutableListOf<Pair<Int, KLiveActivityNotification>>()
        val cancels = mutableListOf<Int>()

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

    private fun TestScope.settle() {
        Snapshot.sendApplyNotifications()
        runCurrent()
    }

    @Test
    fun `내용 변경은 간격마다 한 번만 마지막 값으로 올리고 시작과 끝은 바로 보인다`() = runTest {
        val sink = Sink()
        val state = KLiveActivityState()
        val job = launch {
            syncLiveNotifications(sink, state, 1_000L, { it.hashCode() }, { content(it).copy(text = "끝났어요") }, ::content)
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
            syncLiveNotifications(sink, state, 1_000L, { it.hashCode() }, { null }) { if (hidden) null else content(it) }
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
    fun `효과 컴포저블은 활동을 알림으로 올리고 꺼지면 내린다`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        KLiveActivityNotifications.createChannel(app, "live", "진행 중인 활동")
        val manager = shadowOf(app.getSystemService(NotificationManager::class.java))
        val state = KLiveActivityState()
        var enabled by mutableStateOf(true)
        compose.setContent {
            KLiveActivityNotificationEffect(state, "live", enabled = enabled) { content(it).copy(shortText = "12분") }
        }
        compose.runOnIdle { state.start(activity("delivery", "도착까지 12분") { 0.4f }) }
        compose.waitForIdle()

        val id = KLiveActivityNotifications.notificationIdOf("delivery")
        val n = manager.getNotification(id)
        assertThat(n.extras.getCharSequence(Notification.EXTRA_TEXT).toString()).isEqualTo("도착까지 12분")
        assertThat(n.extras.getInt(Notification.EXTRA_PROGRESS)).isEqualTo(400)
        assertThat(n.flags and Notification.FLAG_ONGOING_EVENT).isNotEqualTo(0)

        compose.runOnIdle { enabled = false }
        compose.waitForIdle()
        assertThat(manager.allNotifications).isEmpty()
    }
}

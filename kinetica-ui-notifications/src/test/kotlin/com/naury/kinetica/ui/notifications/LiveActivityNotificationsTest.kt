package com.naury.kinetica.ui.notifications

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.naury.kinetica.ui.KLiveActivity
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** 알림 내용 변환과 권한 확인. 모든 테스트가 Android 8(API 26), Android 16(API 36), API 37에서 한 번씩 돈다. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 36, 37])
class LiveActivityNotificationsTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val manager: NotificationManager get() = app.getSystemService(NotificationManager::class.java)
    private val promotedApi get() = Build.VERSION.SDK_INT >= 36

    private fun intent(code: Int): PendingIntent =
        PendingIntent.getActivity(app, code, Intent(Intent.ACTION_VIEW), PendingIntent.FLAG_IMMUTABLE)

    private fun delivery(progress: Float? = 0.5f) = KLiveActivityNotification(android.R.drawable.stat_sys_download, "배달", "도착까지 12분") {
        shortText = "12분"
        this.progress = progress
        segments = listOf(
            KLiveActivityNotification.Segment(1, Color(0xFFFFB340)),
            KLiveActivityNotification.Segment(3, Color(0xFF30D158)),
        )
        points = listOf(KLiveActivityNotification.Point(0.25f, Color.Red))
        trackerIcon = Icon.createWithBitmap(Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888))
        color = Color(0xFFFFB340)
        contentIntent = intent(1)
        actions = listOf(KLiveActivityNotification.Action(android.R.drawable.ic_menu_call, "전화", intent(2)))
    }

    @Before
    fun channel() {
        KLiveActivityNotifications.createChannel(app, "live", "진행 중인 활동")
    }

    @Test
    fun `진행 알림은 채널, 글자, 진행 중 표시를 담고 API 36부터 ProgressStyle로 승격을 요청한다`() {
        val n = KLiveActivityNotifications.build(app, "live", delivery())

        assertThat(n.channelId).isEqualTo("live")
        assertThat(n.extras.getCharSequence(Notification.EXTRA_TITLE).toString()).isEqualTo("배달")
        assertThat(n.extras.getCharSequence(Notification.EXTRA_TEXT).toString()).isEqualTo("도착까지 12분")
        assertThat(n.flags and Notification.FLAG_ONGOING_EVENT).isNotEqualTo(0)
        assertThat(n.flags and Notification.FLAG_ONLY_ALERT_ONCE).isNotEqualTo(0)
        assertThat(n.color).isEqualTo(Color(0xFFFFB340).toArgb())
        assertThat(n.contentIntent).isNotNull()
        assertThat(n.actions.map { it.title.toString() }).containsExactly("전화")
        assertThat(n.category).isEqualTo(Notification.CATEGORY_PROGRESS)

        if (promotedApi) {
            assertThat(n.extras.getString(Notification.EXTRA_TEMPLATE)).isEqualTo(Notification.ProgressStyle::class.java.name)
            assertThat(n.extras.getBoolean(Notification.EXTRA_REQUEST_PROMOTED_ONGOING)).isTrue()
            assertThat(n.shortCriticalText).isEqualTo("12분")
            // Robolectric의 API 36 이미지는 정식판 이전 빌드라 승격 조건 판정이 다르다(색 칠한 알림만 통과).
            if (Build.VERSION.SDK_INT >= 37) assertThat(KLiveActivityNotifications.isPromotable(n)).isTrue()
            val style = Notification.Builder.recoverBuilder(app, n).style as Notification.ProgressStyle
            // 구간 1:3은 해상도를 지키려 250:750으로 늘어난다.
            assertThat(style.progressSegments.map { it.length }).containsExactly(250, 750).inOrder()
            assertThat(style.progressSegments.map { it.color }).containsExactly(Color(0xFFFFB340).toArgb(), Color(0xFF30D158).toArgb())
            assertThat(style.progressPoints.single().position).isEqualTo(250)
            assertThat(style.progressMax).isEqualTo(1000)
            assertThat(style.progress).isEqualTo(500)
            assertThat(style.progressTrackerIcon).isNotNull()
        } else {
            assertThat(n.extras.getInt(Notification.EXTRA_PROGRESS_MAX)).isEqualTo(1000)
            assertThat(n.extras.getInt(Notification.EXTRA_PROGRESS)).isEqualTo(500)
            assertThat(n.extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE)).isFalse()
            assertThat(KLiveActivityNotifications.isPromotable(n)).isFalse()
        }
    }

    @Test
    fun `진행 값은 잘라 쓰고 진행이 없으면 진행 막대를 붙이지 않는다`() {
        val over = KLiveActivityNotifications.build(app, "live", delivery(progress = 3f).copy { segments = emptyList() })
        if (promotedApi) {
            val style = Notification.Builder.recoverBuilder(app, over).style as Notification.ProgressStyle
            assertThat(style.progress).isEqualTo(style.progressMax)
            assertThat(style.progressSegments).hasSize(1)
        } else {
            assertThat(over.extras.getInt(Notification.EXTRA_PROGRESS)).isEqualTo(over.extras.getInt(Notification.EXTRA_PROGRESS_MAX))
        }

        val none = KLiveActivityNotifications.build(app, "live", delivery(progress = null).copy { points = emptyList() })
        assertThat(none.extras.getString(Notification.EXTRA_TEMPLATE)).isNull()
        assertThat(none.extras.getInt(Notification.EXTRA_PROGRESS_MAX)).isEqualTo(0)

        val spinning = KLiveActivityNotifications.build(app, "live", delivery(progress = null).copy { indeterminate = true })
        if (promotedApi) {
            val style = Notification.Builder.recoverBuilder(app, spinning).style as Notification.ProgressStyle
            assertThat(style.isProgressIndeterminate).isTrue()
        } else {
            assertThat(spinning.extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE)).isTrue()
        }
    }

    @Test
    fun `끝난 알림은 지울 수 있고 승격을 요청하지 않으며 시간이 지나면 사라진다`() {
        val n = KLiveActivityNotifications.build(
            app,
            "live",
            delivery(1f).copy {
                ongoing = false
                timeoutMillis = 30_000L
            },
        )
        assertThat(n.flags and Notification.FLAG_ONGOING_EVENT).isEqualTo(0)
        assertThat(n.extras.getBoolean(Notification.EXTRA_REQUEST_PROMOTED_ONGOING)).isFalse()
        assertThat(n.timeoutAfter).isEqualTo(30_000L)
        assertThat(KLiveActivityNotifications.isPromotable(n)).isFalse()
    }

    @Test
    fun `시간을 세는 알림은 기준 시각과 거꾸로 세기를 담는다`() {
        val ends = 1_800_000_000_000L
        val n = KLiveActivityNotifications.build(
            app,
            "live",
            delivery(null).copy {
                chronometerBaseMillis = ends
                countDown = true
            },
        )
        assertThat(n.`when`).isEqualTo(ends)
        assertThat(n.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)).isTrue()
        assertThat(n.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN)).isTrue()
    }

    @Test
    fun `알림 내용은 값으로 비교하고 copy는 준 값만 바꾼다`() {
        val a = delivery()
        // 아이콘은 같은 객체여야 같다.
        assertThat(delivery()).isNotEqualTo(a)
        val b = delivery().copy { trackerIcon = a.trackerIcon }
        assertThat(b).isEqualTo(a)
        assertThat(b.hashCode()).isEqualTo(a.hashCode())

        val shorter = a.copy {
            shortText = "3분"
            timeoutMillis = 1_000L
        }
        assertThat(shorter.shortText).isEqualTo("3분")
        assertThat(shorter.timeoutMillis).isEqualTo(1_000L)
        assertThat(shorter.segments).isEqualTo(a.segments)
        assertThat(shorter.actions).isEqualTo(a.actions)
        assertThat(
            shorter.copy {
                shortText = "12분"
                timeoutMillis = null
            },
        ).isEqualTo(a)
        assertThat(a.toString()).contains("배달")

        assertThat(KLiveActivityNotification.Segment(2, Color.Red)).isEqualTo(KLiveActivityNotification.Segment(2, Color.Red))
        assertThat(KLiveActivityNotification.Point(0.5f)).isNotEqualTo(KLiveActivityNotification.Point(0.6f))
        assertThrows(IllegalArgumentException::class.java) { a.copy { timeoutMillis = 0L } }
    }

    @Test
    fun `빌더는 값을 옮겨 담고 Java용 색 설정과 구간 생성자는 Kotlin 색과 같다`() {
        val a = delivery()
        assertThat(a.toBuilder().build()).isEqualTo(a)
        val builder = KLiveActivityNotification.Builder(android.R.drawable.stat_sys_download, "배달", "도착까지 12분")
        builder.setColor(0xFFFFB340.toInt())
        assertThat(builder.color).isEqualTo(Color(0xFFFFB340))
        assertThat(builder.build().colorArgb).isEqualTo(0xFFFFB340.toInt())
        assertThat(KLiveActivityNotification(android.R.drawable.stat_sys_download, "a", "b").colorArgb).isEqualTo(0)
        assertThat(KLiveActivityNotification.Segment(2, 0xFFFF0000.toInt())).isEqualTo(KLiveActivityNotification.Segment(2, Color.Red))
        assertThat(KLiveActivityNotification.Point(0.5f, 0xFFFF0000.toInt())).isEqualTo(KLiveActivityNotification.Point(0.5f, Color.Red))
        // 만든 뒤 빌더를 바꿔도 이미 만든 값은 그대로다.
        val segments = mutableListOf(KLiveActivityNotification.Segment(1))
        val built = KLiveActivityNotification(android.R.drawable.stat_sys_download, "a", "b") { this.segments = segments }
        segments += KLiveActivityNotification.Segment(2)
        assertThat(built.segments).hasSize(1)
    }

    @Test
    fun `동작 버튼은 셋까지이고 구간 길이는 1 이상이다`() {
        val action = KLiveActivityNotification.Action(android.R.drawable.ic_menu_close_clear_cancel, "취소", intent(3))
        assertThrows(IllegalArgumentException::class.java) { delivery().copy { actions = List(4) { action } } }
        assertThrows(IllegalArgumentException::class.java) { KLiveActivityNotification.Segment(0) }
        val three = KLiveActivityNotifications.build(app, "live", delivery().copy { actions = List(3) { action } })
        assertThat(three.actions).hasLength(3)
    }

    @Test
    fun `앱 안 활동의 이름, 상태, 진행, 강조색을 옮긴다`() {
        val activity = KLiveActivity(
            "delivery",
            "배달",
            "도착까지 12분",
            leading = {},
            trailing = {},
            expanded = {},
            progress = { 0.123456f },
            accent = Color.Green,
        )
        val content = KLiveActivityNotifications.from(activity, android.R.drawable.stat_sys_download)
        assertThat(content.title).isEqualTo("배달")
        assertThat(content.text).isEqualTo("도착까지 12분")
        assertThat(content.progress).isEqualTo(0.123f)
        assertThat(content.color).isEqualTo(Color.Green)
        assertThat(content.ongoing).isTrue()
        assertThat(content.requestPromoted).isTrue()
    }

    @Test
    fun `권한이 없거나 채널이 없으면 올리지 않고 false를 돌려준다`() {
        if (Build.VERSION.SDK_INT >= 33) {
            shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
            assertThat(KLiveActivityNotifications.canPost(app)).isFalse()
            assertThat(KLiveActivityNotifications.notify(app, 7, "live", delivery())).isFalse()
            assertThat(shadowOf(manager).allNotifications).isEmpty()
            shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        }
        assertThat(KLiveActivityNotifications.canPost(app, "live")).isTrue()
        assertThat(KLiveActivityNotifications.canPost(app, "없는 채널")).isFalse()
        assertThat(KLiveActivityNotifications.notify(app, 7, "없는 채널", delivery())).isFalse()

        assertThat(KLiveActivityNotifications.notify(app, 7, "live", delivery())).isTrue()
        assertThat(shadowOf(manager).getNotification(7).extras.getCharSequence(Notification.EXTRA_TITLE).toString()).isEqualTo("배달")
        KLiveActivityNotifications.cancel(app, 7)
        assertThat(shadowOf(manager).allNotifications).isEmpty()

        shadowOf(manager).setNotificationsEnabled(false)
        assertThat(KLiveActivityNotifications.canPost(app)).isFalse()
        assertThat(KLiveActivityNotifications.canPostPromoted(app)).isFalse()
    }

    @Test
    fun `채널은 기본으로 소리와 진동이 없고 승격 설정 화면은 API마다 다른 화면을 연다`() {
        val channel = manager.getNotificationChannel("live")
        assertThat(channel.importance).isEqualTo(NotificationManager.IMPORTANCE_DEFAULT)
        assertThat(channel.sound).isNull()
        assertThat(channel.shouldVibrate()).isFalse()

        val settings = KLiveActivityNotifications.promotionSettingsIntent(app)
        assertThat(settings.getStringExtra(Settings.EXTRA_APP_PACKAGE)).isEqualTo(app.packageName)
        assertThat(settings.action).isEqualTo(
            if (promotedApi) Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS else Settings.ACTION_APP_NOTIFICATION_SETTINGS,
        )
        if (!promotedApi) assertThat(KLiveActivityNotifications.canPostPromoted(app)).isFalse()
    }
}

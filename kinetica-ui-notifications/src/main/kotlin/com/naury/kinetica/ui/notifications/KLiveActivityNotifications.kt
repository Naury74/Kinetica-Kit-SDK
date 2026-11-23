package com.naury.kinetica.ui.notifications

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.naury.kinetica.ui.KLiveActivity
import com.naury.kinetica.ui.KLiveActivityState
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * 라이브 활동을 시스템 알림으로 내보내는 도우미. 앱 화면 밖(상태 표시줄, 잠금 화면, 알림 창)에서도 활동이 보이게 한다.
 *
 * 이 모듈의 매니페스트는 `android.permission.POST_NOTIFICATIONS`와 `android.permission.POST_PROMOTED_NOTIFICATIONS`(설치 때 주어지는 일반 권한)를
 * 선언하므로 앱 매니페스트에 자동으로 합쳐진다. 라이브러리는 권한을 요청하지 않는다. 호스트 앱이 할 일은 다음과 같다.
 * - Android 13(API 33)부터는 `POST_NOTIFICATIONS`를 실행 중에 요청한다. 허용 여부는 [canPost]로 본다.
 * - 사용자가 앱의 Live Update 승격을 껐는지는 [canPostPromoted]로 보고, 다시 켜는 설정 화면은 [promotionSettingsIntent]로 연다.
 * - 알림 채널을 정해 만든다. [createChannel]은 소리와 진동이 없는 채널을 기본으로 만든다.
 *
 * Java에서는 [build], [notify], [cancel], [canPost], [canPostPromoted], [isPromotable], [createChannel], [promotionSettingsIntent],
 * [notificationIdOf]와 [KLiveActivityNotification.Builder]를 쓴다. [sync], [from], [KLiveActivityNotificationEffect]는 Compose 상태인
 * [KLiveActivityState]와 [KLiveActivity]를 받으므로 Kotlin 전용이다.
 *
 * 화면이 떠 있는 동안 [KLiveActivityState]를 그대로 알림에 비추려면 [KLiveActivityNotificationEffect]를 쓴다.
 * 화면이 없어도 이어져야 하는 활동(배달 추적, 녹음 등)은 포그라운드 서비스에서 [notify]와 [cancel]을 직접 부른다.
 */
public object KLiveActivityNotifications {
    /** [KLiveActivityNotificationEffect]와 [sync]의 기본 최소 갱신 간격(밀리초). 시스템은 너무 잦은 알림 갱신을 버린다. */
    public const val DEFAULT_MIN_INTERVAL_MILLIS: Long = 1_000L

    /**
     * [KLiveActivityNotificationEffect]와 [sync]의 기본 고아 알림 제한 시간(밀리초). 10분이다.
     * 앱 프로세스가 갑자기 죽어 진행 중 알림을 내리지 못해도 이 시간이 지나면 시스템이 지운다.
     */
    public const val DEFAULT_ORPHAN_TIMEOUT_MILLIS: Long = 10 * 60 * 1_000L

    /**
     * [content]로 알림을 만든다. 올리지는 않는다.
     *
     * API 36 이상에서는 `Notification.ProgressStyle`(구간, 지점, 진행 추적 아이콘)을 쓰고 [KLiveActivityNotification.requestPromoted]면
     * `EXTRA_REQUEST_PROMOTED_ONGOING`을 켠다. 그 아래에서는 일반 진행 막대 알림이다. 진행도 끝을 모르는 진행도 없으면 스타일을 붙이지 않는다.
     *
     * @param channelId 알림 채널 id. 채널이 없으면 API 26 이상에서 시스템이 알림을 버린다.
     */
    @JvmStatic
    public fun build(context: Context, channelId: String, content: KLiveActivityNotification): Notification {
        val promote = content.ongoing && content.requestPromoted
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(content.smallIcon)
            .setContentTitle(content.title)
            .setContentText(content.text)
            .setOngoing(content.ongoing)
            // 진행이 바뀔 때마다 소리와 진동이 다시 나면 안 된다.
            .setOnlyAlertOnce(true)
            // 색을 칠한 알림은 승격되지 않는다.
            .setColorized(false)
            .setRequestPromotedOngoing(promote)
            .setCategory(content.category)
            .setContentIntent(content.contentIntent)
            .setDeleteIntent(content.deleteIntent)
        content.shortText?.let(builder::setShortCriticalText)
        if (content.color.isSpecified) builder.setColor(content.color.toArgb())
        content.timeoutMillis?.let(builder::setTimeoutAfter)
        val base = content.chronometerBaseMillis
        if (base != null) {
            builder.setWhen(base).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(content.countDown)
        } else {
            builder.setShowWhen(false)
        }
        content.actions.forEach { builder.addAction(it.icon, it.title, it.intent) }
        if (content.progress != null || content.indeterminate) builder.setStyle(progressStyle(context, content))
        return builder.build()
    }

    /**
     * [content]로 알림을 만들어 [notificationId]로 올린다. 같은 id면 앞의 알림을 바꾼다.
     *
     * @return 올렸으면 true. 알림 권한이 없거나 앱 알림이 꺼져 있거나 [channelId] 채널이 없거나 꺼져 있으면 아무것도 하지 않고 false.
     */
    @JvmStatic
    public fun notify(context: Context, notificationId: Int, channelId: String, content: KLiveActivityNotification): Boolean =
        postLiveNotification(context, null, notificationId, channelId, content)

    /** [notificationId] 알림을 내린다. 없으면 아무 일도 없다. */
    @JvmStatic
    public fun cancel(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    /**
     * 지금 알림을 올릴 수 있는지. 앱 알림이 켜져 있고, API 33 이상에서는 `POST_NOTIFICATIONS`가 허용되어 있어야 한다.
     *
     * @param channelId 주면 그 채널이 있고 꺼져 있지 않은지(`IMPORTANCE_NONE`이 아닌지)도 본다.
     */
    @JvmStatic
    @JvmOverloads
    public fun canPost(context: Context, channelId: String? = null): Boolean {
        val manager = NotificationManagerCompat.from(context)
        val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!manager.areNotificationsEnabled() || !permitted) return false
        if (channelId == null) return true
        val importance = manager.getNotificationChannelCompat(channelId)?.importance ?: NotificationManagerCompat.IMPORTANCE_NONE
        return importance != NotificationManagerCompat.IMPORTANCE_NONE
    }

    /**
     * 승격된 Live Update 알림을 올릴 수 있는지. [canPost]가 true이고 사용자가 앱의 승격을 끄지 않았어야 한다.
     * API 36 미만에서는 언제나 false다. API 36.1 이상에서 호스트가 매니페스트 병합으로 `POST_PROMOTED_NOTIFICATIONS`를 뺐으면(`tools:node="remove"`) false다.
     */
    @JvmStatic
    public fun canPostPromoted(context: Context): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA &&
        canPost(context) &&
        NotificationManagerCompat.from(context).canPostPromotedNotifications()

    /**
     * [notification]이 승격 조건(진행 중, 승격 요청, 제목, 색 칠하지 않음, 허용된 스타일 등)을 갖췄는지. 채널 중요도와 사용자 설정은 보지 않는다.
     * API 36 미만에서는 언제나 false다.
     */
    @JvmStatic
    public fun isPromotable(notification: Notification): Boolean = NotificationCompat.hasPromotableCharacteristics(notification)

    /**
     * 알림 채널을 만든다. 같은 [id]의 채널이 이미 있으면 이름과 설명만 바뀌고 중요도와 소리는 그대로다(시스템 규칙).
     *
     * @param importance `NotificationManager.IMPORTANCE_*`. 승격되려면 `IMPORTANCE_MIN`보다 높아야 한다.
     * @param silent true이면 소리와 진동을 끈다. 라이브 활동은 계속 바뀌므로 기본은 true다.
     */
    @JvmStatic
    @JvmOverloads
    @Suppress("LongParameterList") // 시스템 채널 설정을 기본값과 함께 그대로 받는다.
    public fun createChannel(
        context: Context,
        id: String,
        name: CharSequence,
        importance: Int = NotificationManager.IMPORTANCE_DEFAULT,
        description: String? = null,
        silent: Boolean = true,
    ) {
        val channel = NotificationChannelCompat.Builder(id, importance)
            .setName(name)
            .setDescription(description)
            .apply { if (silent) setSound(null, null).setVibrationEnabled(false) }
            .build()
        NotificationManagerCompat.from(context).createNotificationChannel(channel)
    }

    /**
     * 사용자가 앱의 Live Update 승격을 켜고 끄는 설정 화면을 여는 intent. API 36 미만에서는 앱 알림 설정 화면이다.
     * 액티비티가 아닌 [context]로 열 때는 `FLAG_ACTIVITY_NEW_TASK`를 더한다.
     */
    @JvmStatic
    public fun promotionSettingsIntent(context: Context): Intent {
        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS
        } else {
            Settings.ACTION_APP_NOTIFICATION_SETTINGS
        }
        return Intent(action).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }

    /**
     * 앱 안 활동의 이름, 상태, 진행, 강조색을 그대로 옮긴 알림 내용. 진행 람다는 부를 때 한 번 읽고 0.001 단위로 반올림한다.
     * 그 밖의 값(지점, 짧은 상태 글자, 동작 버튼 등)은 돌려받은 값에 `copy { … }`로 더한다.
     */
    @JvmStatic
    @JvmOverloads
    public fun from(
        activity: KLiveActivity,
        @DrawableRes smallIcon: Int,
        contentIntent: PendingIntent? = null,
    ): KLiveActivityNotification = KLiveActivityNotification(smallIcon, activity.title, activity.status) {
        progress = activity.progress?.invoke()?.let { (it.finite() * PROGRESS_STEPS).roundToInt() / PROGRESS_STEPS.toFloat() }
        color = activity.accent
        this.contentIntent = contentIntent
    }

    /**
     * [KLiveActivityNotificationEffect]와 [sync]가 활동 id마다 쓰는 기본 알림 id. 두 함수는 라이브러리 전용 tag를 붙여 올리므로
     * [notify]로 직접 올린 알림과 id가 같아도 서로 덮지 않는다.
     */
    @JvmStatic
    public fun notificationIdOf(activityId: String): Int = "kinetica.live:$activityId".hashCode()

    /**
     * [state]의 활동을 알림으로 계속 비춘다. 취소될 때까지 돌아오지 않으며, 메인 스레드 코루틴에서 부른다. Kotlin 전용이다.
     *
     * - 활동이 시작되거나 끝나면 바로 알림을 올리거나 내린다.
     * - 내용이 바뀌면 [minIntervalMillis]에 한 번만, 그 사이 마지막 내용으로 올린다. 내용이 같으면 다시 올리지 않는다.
     * - 끝난 활동은 [onEnd]가 돌려준 마지막 알림으로 바꾸고(진행 중과 승격 요청은 끈다), null이면 내린다. 이 마지막 알림은 취소되어도 남는다.
     * - 취소되면 아직 떠 있는 진행 중 알림(`ongoing`이 true인 것)을 모두 내린다. 앱 안 상태가 사라진 뒤에 지울 수 없는 알림이 남지 않게 하려는 것이다.
     *   `ongoing`을 false로 준 알림은 사용자가 지울 수 있으므로 남긴다.
     * - 알림은 라이브러리 전용 tag를 붙여 올린다. 시작할 때 그 tag로 떠 있는 진행 중 알림 가운데 이 프로세스에서 아무도 맡지 않은 것은 내린다.
     *   프로세스가 죽어 정리하지 못하고 남은 알림이 다음 실행에서 지워진다.
     *
     * 권한이 없어 올리지 못한 활동은 다음에 내용이 바뀔 때 다시 시도한다.
     *
     * @param minIntervalMillis 내용 갱신 사이 최소 간격(밀리초). 0 이상이어야 하고, 아니면 [IllegalArgumentException]을 던진다.
     * @param notificationId 활동 id를 알림 id로 바꾼다.
     * @param orphanTimeoutMillis 진행 중 알림이 갱신 없이 이 시간(밀리초)을 넘기면 시스템이 지우게 한다. 살아 있는 동안은 그 절반마다 같은 내용으로
     *   다시 올려 시간을 늘리므로 사용자에게는 달라 보이지 않는다. 내용에 `timeoutMillis`를 직접 준 알림은 그 값을 쓴다.
     *   0이면 끈다. 0 이상이어야 하고, 아니면 [IllegalArgumentException]을 던진다.
     * @param content 활동 하나의 알림 내용. null이면 그 활동은 알림으로 보이지 않는다. 안에서 읽은 Compose 상태가 바뀌면 다시 부른다.
     *   내용이 같은지는 `equals`로 보는데 `Icon`은 같은 객체여야 같으므로, 부를 때마다 새로 만들지 말고 한 번 만들어 둔다.
     */
    @Suppress("LongParameterList") // 효과 컴포저블의 파라미터를 그대로 받는다.
    public suspend fun sync(
        context: Context,
        state: KLiveActivityState,
        channelId: String,
        minIntervalMillis: Long = DEFAULT_MIN_INTERVAL_MILLIS,
        notificationId: (String) -> Int = ::notificationIdOf,
        onEnd: (KLiveActivity) -> KLiveActivityNotification? = { null },
        orphanTimeoutMillis: Long = DEFAULT_ORPHAN_TIMEOUT_MILLIS,
        content: (KLiveActivity) -> KLiveActivityNotification?,
    ) {
        syncSystemLiveNotifications(
            context,
            state,
            channelId,
            minIntervalMillis,
            notificationId,
            onEnd,
            orphanTimeoutMillis,
            deferRelease = { false },
            content = content,
        )
    }

    private fun progressStyle(context: Context, content: KLiveActivityNotification): NotificationCompat.ProgressStyle {
        val given = content.segments.ifEmpty { listOf(KLiveActivityNotification.Segment(1, content.color)) }
        // 진행은 구간 길이 합에 대한 정수라서, 합이 작으면 늘려 해상도를 지킨다. 비율은 그대로다.
        val scale = (PROGRESS_STEPS / given.sumOf { it.length }).coerceAtLeast(1)
        val total = given.sumOf { it.length * scale }
        val style = NotificationCompat.ProgressStyle()
            .setProgressSegments(
                given.map { s ->
                    NotificationCompat.ProgressStyle.Segment(s.length * scale).apply { if (s.color.isSpecified) setColor(s.color.toArgb()) }
                },
            )
            .setProgressPoints(
                content.points.map { p ->
                    NotificationCompat.ProgressStyle.Point((p.position.finite() * total).roundToInt())
                        .apply { if (p.color.isSpecified) setColor(p.color.toArgb()) }
                },
            )
            .setProgressIndeterminate(content.indeterminate)
            .setProgress(((content.progress ?: 0f).finite() * total).roundToInt())
        content.trackerIcon?.let { style.setProgressTrackerIcon(IconCompat.createFromIcon(context, it)) }
        content.startIcon?.let { style.setProgressStartIcon(IconCompat.createFromIcon(context, it)) }
        content.endIcon?.let { style.setProgressEndIcon(IconCompat.createFromIcon(context, it)) }
        return style
    }

    private fun Float.finite(): Float = if (isNaN()) 0f else coerceIn(0f, 1f)

    private const val PROGRESS_STEPS = 1_000

    // 호스트 앱의 다른 알림과 겹치지 않고, 프로세스가 다시 떠도 남은 알림을 찾을 수 있게 붙이는 tag.
    internal const val TAG = "com.naury.kinetica.live"
}

@Suppress("LongParameterList") // 공개 sync의 파라미터에 정리 방식만 더해 받는다.
internal suspend fun syncSystemLiveNotifications(
    context: Context,
    state: KLiveActivityState,
    channelId: String,
    minIntervalMillis: Long,
    notificationId: (String) -> Int,
    onEnd: (KLiveActivity) -> KLiveActivityNotification?,
    orphanTimeoutMillis: Long,
    deferRelease: () -> Boolean,
    content: (KLiveActivity) -> KLiveActivityNotification?,
) {
    val app = context.applicationContext
    val sink = object : LiveNotificationSink {
        override val key: Any = channelId

        override fun post(id: Int, content: KLiveActivityNotification): Boolean =
            postLiveNotification(app, KLiveActivityNotifications.TAG, id, channelId, content)

        override fun cancel(id: Int) = NotificationManagerCompat.from(app).cancel(KLiveActivityNotifications.TAG, id)

        override fun shownOngoing(): List<Int> {
            val manager = app.getSystemService(NotificationManager::class.java) ?: return emptyList()
            val active = runCatching { manager.activeNotifications }.getOrNull() ?: return emptyList()
            return active
                .filter { it.tag == KLiveActivityNotifications.TAG && it.notification.flags and Notification.FLAG_ONGOING_EVENT != 0 }
                .map { it.id }
        }
    }
    val options = LiveSyncOptions(minIntervalMillis, orphanTimeoutMillis, deferRelease)
    syncLiveNotifications(sink, state, options, LiveNotificationHandoff.process, notificationId, onEnd, content)
}

private fun postLiveNotification(context: Context, tag: String?, id: Int, channelId: String, content: KLiveActivityNotification): Boolean {
    if (!KLiveActivityNotifications.canPost(context, channelId)) return false
    val notification = KLiveActivityNotifications.build(context, channelId, content)
    val manager = context.getSystemService(NotificationManager::class.java) ?: return false
    // 확인과 올리기 사이에 사용자가 권한을 거둘 수 있다.
    return runCatching { manager.notify(tag, id, notification) }.isSuccess
}

/**
 * 화면에 떠 있는 동안 [state]의 활동을 시스템 알림으로도 보인다. [KLiveActivityNotifications.sync]를 컴포지션에 묶은 것이다.
 *
 * 활동이 시작되면 알림이 뜨고, 내용(진행 람다가 읽는 값 포함)이 바뀌면 [minIntervalMillis]에 한 번 갱신되며, 끝나면 [onEnd]의 마지막 알림으로 바뀌거나 내려간다.
 * [enabled]가 false가 되거나 이 컴포저블이 컴포지션에서 빠지면 진행 중인 알림을 모두 내린다. 화면이 없어도 이어져야 하는 활동은 서비스에서
 * [KLiveActivityNotifications.notify]를 직접 부른다.
 *
 * 화면 회전이나 폴더블 접기처럼 구성이 바뀌어 액티비티가 다시 만들어질 때와 [channelId], [minIntervalMillis], [orphanTimeoutMillis]가 바뀔 때는
 * 알림을 곧바로 내리지 않고 몇 초 기다린다. 그 사이 새 효과가 같은 알림 id를 이어받으면 내리지 않고 같은 알림을 그대로 갱신하므로,
 * 상태 표시줄 칩이 깜빡이거나 헤드업 알림과 소리가 다시 나지 않는다. 이어받으려면 [state]가 다시 만들어진 화면에서도 활동을 갖고 있어야 하므로
 * ViewModel처럼 화면보다 오래 사는 곳에 둔다.
 *
 * 알림 권한이 없으면 아무것도 올리지 않는다. 권한 요청과 채널 만들기는 호스트가 먼저 한다.
 *
 * ```kotlin
 * KLiveActivityNotificationEffect(live, channelId = "live", enabled = showInStatusBar) { activity ->
 *     KLiveActivityNotifications.from(activity, R.drawable.ic_stat_delivery, openApp)
 *         .copy { shortText = "12분" }
 * }
 * ```
 *
 * @param channelId 알림 채널 id. 호스트가 [KLiveActivityNotifications.createChannel] 등으로 미리 만든다.
 * @param minIntervalMillis 내용 갱신 사이 최소 간격(밀리초). 시작과 끝은 이 간격을 기다리지 않는다.
 * @param notificationId 활동 id를 알림 id로 바꾼다.
 * @param onEnd 끝난 활동의 마지막 알림. null이면 알림을 내린다.
 * @param orphanTimeoutMillis [KLiveActivityNotifications.sync]의 같은 이름 파라미터. 0이면 끈다.
 * @param content 활동 하나의 알림 내용. null이면 그 활동은 알림으로 보이지 않는다.
 */
@Composable
public fun KLiveActivityNotificationEffect(
    state: KLiveActivityState,
    channelId: String,
    enabled: Boolean = true,
    minIntervalMillis: Long = KLiveActivityNotifications.DEFAULT_MIN_INTERVAL_MILLIS,
    notificationId: (String) -> Int = KLiveActivityNotifications::notificationIdOf,
    onEnd: (KLiveActivity) -> KLiveActivityNotification? = { null },
    orphanTimeoutMillis: Long = KLiveActivityNotifications.DEFAULT_ORPHAN_TIMEOUT_MILLIS,
    content: (KLiveActivity) -> KLiveActivityNotification?,
) {
    val context = LocalContext.current
    val app = context.applicationContext
    val activity = remember(context) { context.findActivity() }
    val currentId by rememberUpdatedState(notificationId)
    val currentOnEnd by rememberUpdatedState(onEnd)
    val currentContent by rememberUpdatedState(content)
    val release = remember { LiveRelease() }
    // 효과 코루틴은 취소된 뒤 다음 디스패치에서 정리하므로, 그때 읽을 값을 컴포지션에서 먼저 적어 둔다.
    release.enabled = enabled
    if (enabled) {
        LaunchedEffect(state, channelId, minIntervalMillis, orphanTimeoutMillis, app) {
            syncSystemLiveNotifications(
                app,
                state,
                channelId,
                minIntervalMillis,
                { currentId(it) },
                { currentOnEnd(it) },
                orphanTimeoutMillis,
                release::shouldDefer,
            ) { currentContent(it) }
        }
    }
    // 위 효과보다 뒤에 두어야 컴포지션에서 빠질 때 이 정리가 먼저 불린다.
    DisposableEffect(release, activity) {
        release.leaving = false
        onDispose {
            release.leaving = true
            release.changingConfigurations = activity?.isChangingConfigurations == true
        }
    }
}

/** 효과가 끝난 까닭. 다시 만들어질 화면이 이어받을 수 있으면 알림 내리기를 미룬다. */
private class LiveRelease {
    var enabled = true
    var leaving = false
    var changingConfigurations = false

    // 컴포지션에 남아 있고 켜져 있는데 끝났다면 키가 바뀌어 곧 새 동기화가 이어받는다.
    fun shouldDefer(): Boolean = if (leaving) changingConfigurations else enabled
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** 알림을 올리고 내리는 곳. 테스트는 올린 횟수를 세는 구현을 넣는다. */
internal interface LiveNotificationSink {
    /** 같은 키의 곳끼리만 미뤄 둔 알림을 이어받는다. 실제 구현은 채널 id다. */
    val key: Any

    /** @return 올렸으면 true */
    fun post(id: Int, content: KLiveActivityNotification): Boolean

    fun cancel(id: Int)

    /** 라이브러리 tag로 지금 떠 있는 진행 중 알림의 id */
    fun shownOngoing(): List<Int>
}

internal class LiveSyncOptions(
    val minIntervalMillis: Long,
    val orphanTimeoutMillis: Long = 0L,
    /** 끝날 때 부른다. true면 진행 중 알림을 바로 내리지 않고 [LiveNotificationHandoff]에 맡긴다. */
    val deferRelease: () -> Boolean = { false },
) {
    init {
        require(minIntervalMillis >= 0) { "minIntervalMillis는 0 이상이어야 합니다: $minIntervalMillis" }
        require(orphanTimeoutMillis >= 0) { "orphanTimeoutMillis는 0 이상이어야 합니다: $orphanTimeoutMillis" }
    }
}

@Suppress("LongParameterList") // 공개 sync의 파라미터에 올리는 곳만 바꿔 받는다.
internal suspend fun syncLiveNotifications(
    sink: LiveNotificationSink,
    state: KLiveActivityState,
    options: LiveSyncOptions,
    handoff: LiveNotificationHandoff,
    notificationId: (String) -> Int,
    onEnd: (KLiveActivity) -> KLiveActivityNotification?,
    content: (KLiveActivity) -> KLiveActivityNotification?,
) {
    val mirror = LiveNotificationMirror(sink, handoff, notificationId, onEnd, options.orphanTimeoutMillis)
    handoff.attach(mirror)
    try {
        coroutineScope {
            var cooldown: Job? = null
            if (options.orphanTimeoutMillis > 0) {
                launch {
                    while (true) {
                        delay(options.orphanTimeoutMillis / 2)
                        mirror.refresh()
                    }
                }
            }
            snapshotFlow { state.activities.map { it to content(it) } }.collectLatest { snapshot ->
                // 시작과 끝은 바로 보이고, 내용 변경만 간격을 지킨다. 새 값이 오면 기다림이 취소되고 마지막 값으로 다시 기다린다.
                if (!mirror.changesMembers(snapshot)) cooldown?.join()
                mirror.apply(snapshot)
                cooldown = launch { delay(options.minIntervalMillis) }
            }
        }
    } finally {
        mirror.release(defer = options.deferRelease())
        handoff.detach(mirror)
    }
}

/**
 * 동기화가 끝난 뒤 곧 다시 시작될 때(액티비티 재생성, 키 변경) 진행 중 알림을 바로 내리지 않고 잠깐 맡아 둔다.
 * 새 동기화가 같은 id를 이어받으면 내리지 않고, 아무도 이어받지 않으면 [graceMillis] 뒤에 내린다. 메인 스레드에서만 쓴다.
 */
internal class LiveNotificationHandoff(private val scope: CoroutineScope, private val graceMillis: Long) {
    private class Pending(val key: Any, val content: KLiveActivityNotification, val job: Job)

    private val mirrors = HashSet<LiveNotificationMirror>()
    private val pending = HashMap<Int, Pending>()

    fun attach(mirror: LiveNotificationMirror) {
        mirrors += mirror
    }

    fun detach(mirror: LiveNotificationMirror) {
        mirrors -= mirror
    }

    /** 맡아 둔 [id] 알림을 넘겨받는다. 같은 [key]면 마지막으로 올린 내용을 돌려주고, 다르면 null(새로 올려야 한다)이다. */
    fun adopt(id: Int, key: Any): KLiveActivityNotification? {
        val held = pending.remove(id) ?: return null
        held.job.cancel()
        return held.content.takeIf { held.key == key }
    }

    fun hold(sink: LiveNotificationSink, id: Int, content: KLiveActivityNotification) {
        pending.remove(id)?.job?.cancel()
        val job = scope.launch {
            delay(graceMillis)
            pending.remove(id)
            sink.cancel(id)
        }
        pending[id] = Pending(sink.key, content, job)
    }

    /** 지금 떠 있는 동기화나 맡아 둔 알림이 [id]를 쓰고 있는지 */
    fun isClaimed(id: Int): Boolean = id in pending || mirrors.any { it.owns(id) }

    companion object {
        /** 앱 프로세스 하나에 하나. 액티비티가 다시 만들어져도 남아야 하므로 컴포지션 밖 메인 스레드 범위에서 기다린다. */
        val process: LiveNotificationHandoff by lazy {
            LiveNotificationHandoff(CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate), HANDOFF_MILLIS)
        }
    }
}

// 회전이나 접기로 액티비티가 다시 만들어지는 데 걸리는 시간보다 넉넉하게 잡는다.
private const val HANDOFF_MILLIS = 5_000L

/** 마지막으로 올린 알림을 기억해 바뀐 것만 올리고, 끝난 활동을 정리한다. */
internal class LiveNotificationMirror(
    private val sink: LiveNotificationSink,
    private val handoff: LiveNotificationHandoff,
    private val notificationId: (String) -> Int,
    private val onEnd: (KLiveActivity) -> KLiveActivityNotification?,
    private val orphanTimeoutMillis: Long,
) {
    // 활동 id → 그 활동의 알림 id와 올린 내용
    private val posted = HashMap<String, Pair<Int, KLiveActivityNotification>>()
    private val activities = HashMap<String, KLiveActivity>()
    private var cleaned = false

    fun owns(id: Int): Boolean = posted.values.any { it.first == id }

    fun changesMembers(snapshot: List<Pair<KLiveActivity, KLiveActivityNotification?>>): Boolean =
        snapshot.size != activities.size || snapshot.any { (activity, _) -> activity.id !in activities }

    fun apply(snapshot: List<Pair<KLiveActivity, KLiveActivityNotification?>>) {
        val live = snapshot.mapTo(HashSet()) { it.first.id }
        activities.keys.filter { it !in live }.forEach { id -> finish(id, activities.remove(id)) }
        for ((activity, notification) in snapshot) {
            activities[activity.id] = activity
            val id = activity.id
            val nid = notificationId(id)
            if (id !in posted) handoff.adopt(nid, sink.key)?.let { posted[id] = nid to it }
            when {
                notification == null -> posted.remove(id)?.let { sink.cancel(it.first) }

                posted[id]?.second != notification -> {
                    if (sink.post(nid, withOrphanTimeout(notification))) posted[id] = nid to notification
                }
            }
        }
        if (!cleaned) {
            cleaned = true
            // 이 프로세스에서 아무도 맡지 않은 진행 중 알림은 앞 프로세스가 죽으며 남긴 것이다.
            sink.shownOngoing().filterNot(handoff::isClaimed).forEach(sink::cancel)
        }
    }

    /** 고아 알림 제한 시간을 늘리려 진행 중 알림을 같은 내용으로 다시 올린다. */
    fun refresh() {
        posted.values.filter { (_, content) -> content.ongoing && content.timeoutMillis == null }
            .forEach { (nid, content) -> sink.post(nid, withOrphanTimeout(content)) }
    }

    /** 진행 중 알림만 내리거나 [defer]면 맡긴다. 사용자가 지울 수 있는 알림은 남긴다. */
    fun release(defer: Boolean) {
        posted.values.filter { it.second.ongoing }.forEach { (nid, content) ->
            if (defer) handoff.hold(sink, nid, content) else sink.cancel(nid)
        }
        posted.clear()
    }

    private fun withOrphanTimeout(content: KLiveActivityNotification): KLiveActivityNotification =
        if (orphanTimeoutMillis > 0 && content.ongoing && content.timeoutMillis == null) {
            content.copy { timeoutMillis = orphanTimeoutMillis }
        } else {
            content
        }

    private fun finish(id: String, activity: KLiveActivity?) {
        // 알림으로 보인 적 없는 활동은 끝 알림도 올리지 않는다.
        val (nid, _) = posted.remove(id) ?: return
        val last = activity?.let(onEnd)
        if (last != null) {
            sink.post(
                nid,
                last.copy {
                    ongoing = false
                    requestPromoted = false
                },
            )
        } else {
            sink.cancel(nid)
        }
    }
}

package com.naury.kinetica.ui

import android.app.Notification
import android.app.PendingIntent
import android.graphics.drawable.Icon
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * 라이브 활동 하나를 시스템 알림으로 보일 때의 내용. [KLiveActivityNotifications.build]가 이 값으로 알림을 만든다.
 *
 * Android 16(API 36)부터는 진행 구간과 지점, 진행 추적 아이콘이 있는 `Notification.ProgressStyle` 알림이 되고,
 * [requestPromoted]가 true이면 상태 표시줄 칩과 잠금 화면 위쪽에 오래 머무는 Live Update로 승격을 요청한다.
 * 그 아래 버전에서는 같은 제목과 내용에 일반 진행 막대(`setProgress`)가 붙은 알림이 되고, [shortText], 구간 색, 지점, 아이콘은 보이지 않는다.
 *
 * 승격되려면 시스템 조건을 모두 채워야 한다. [ongoing]과 [requestPromoted]가 true이고, 제목이 비어 있지 않고, 채널 중요도가
 * `IMPORTANCE_MIN`보다 높고, 사용자가 앱의 승격을 끄지 않아야 한다. 이 클래스는 색을 칠한 알림(`setColorized`)과 사용자 지정 뷰를 쓰지 않으므로
 * 나머지 조건은 저절로 맞는다. 승격 여부는 [KLiveActivityNotifications.canPostPromoted]와 [KLiveActivityNotifications.isPromotable]로 확인한다.
 *
 * @property smallIcon 상태 표시줄 아이콘. 흰색 실루엣 drawable이어야 한다.
 * @property title 알림 제목. 비어 있으면 승격되지 않는다.
 * @property text 알림 내용 한 줄(예: '도착까지 12분').
 * @property shortText 승격된 알림의 상태 표시줄 칩에 보일 짧은 글자(예: '12분'). 칩 자리가 좁아 7자 안팎을 권한다. API 36 미만에서는 보이지 않는다.
 * @property progress 진행(0..1). 범위 밖이면 잘라 쓰고, NaN이면 0으로 본다. null이면 진행 막대를 그리지 않는다. [indeterminate]가 true이면 무시한다.
 * @property indeterminate 끝을 모르는 진행. true이면 [progress]가 없어도 흘러가는 막대를 그린다.
 * @property segments 진행 막대를 나누는 구간. 길이는 서로의 비율로만 쓴다. 비어 있으면 [color] 한 구간이다. API 36 미만에서는 구간 없이 한 막대다.
 * @property points 막대 위 지점(예: 픽업, 경유지). API 36 미만에서는 보이지 않는다.
 * @property trackerIcon 진행 위치를 따라가는 아이콘(예: 배달 오토바이). API 36 미만에서는 보이지 않는다.
 * @property startIcon 막대 시작 쪽 아이콘. API 36 미만에서는 보이지 않는다.
 * @property endIcon 막대 끝 쪽 아이콘. API 36 미만에서는 보이지 않는다.
 * @property color 알림 강조색과 기본 구간 색. 지정하지 않으면 시스템 기본색이다.
 * @property chronometerBaseMillis 경과 시간이나 남은 시간을 시스템이 세어 보이게 할 기준 시각(`System.currentTimeMillis()` 기준 밀리초).
 *   null이면 시간을 보이지 않는다. 매초 알림을 다시 올리지 않고도 타이머와 녹음 시간을 보일 수 있다.
 * @property countDown true이면 [chronometerBaseMillis]까지 남은 시간을, false이면 그때부터 흐른 시간을 센다.
 * @property contentIntent 알림을 눌렀을 때 보낼 intent. 보통 앱 화면을 여는 `PendingIntent.getActivity`다. null이면 눌러도 아무 일이 없다.
 * @property deleteIntent 사용자가 알림을 지웠을 때 보낼 intent. [ongoing]이면 사용자가 지울 수 없으므로 끝난 알림에만 의미가 있다.
 * @property actions 알림 아래 동작 버튼. 최대 3개이고, 넘으면 생성할 때 [IllegalArgumentException]을 던진다.
 * @property ongoing 사용자가 밀어서 지울 수 없는 진행 중 알림인지. 끝난 활동의 마지막 알림은 false로 둔다.
 * @property requestPromoted Live Update 승격을 요청할지. [ongoing]이 false이면 요청하지 않는다. API 36 미만에서는 효과가 없다.
 * @property timeoutMillis 올린 뒤 이 시간(밀리초)이 지나면 시스템이 알림을 지운다. null이면 지우지 않는다. 끝난 활동의 마지막 알림에 쓴다.
 * @property category 알림 분류(`Notification.CATEGORY_*`). 시스템이 방해 금지와 정렬에 쓴다.
 */
@Immutable
public data class KLiveActivityNotification(
    @DrawableRes val smallIcon: Int,
    val title: String,
    val text: String,
    val shortText: String? = null,
    val progress: Float? = null,
    val indeterminate: Boolean = false,
    val segments: List<Segment> = emptyList(),
    val points: List<Point> = emptyList(),
    val trackerIcon: Icon? = null,
    val startIcon: Icon? = null,
    val endIcon: Icon? = null,
    val color: Color = Color.Unspecified,
    val chronometerBaseMillis: Long? = null,
    val countDown: Boolean = false,
    val contentIntent: PendingIntent? = null,
    val deleteIntent: PendingIntent? = null,
    val actions: List<Action> = emptyList(),
    val ongoing: Boolean = true,
    val requestPromoted: Boolean = true,
    val timeoutMillis: Long? = null,
    val category: String? = Notification.CATEGORY_PROGRESS,
) {
    init {
        require(actions.size <= MAX_ACTIONS) { "알림 동작 버튼은 최대 ${MAX_ACTIONS}개입니다: ${actions.size}개" }
        require(timeoutMillis == null || timeoutMillis > 0) { "timeoutMillis는 0보다 커야 합니다: $timeoutMillis" }
    }

    /**
     * 진행 막대의 한 구간.
     *
     * @property length 구간 길이. 다른 구간과의 비율로만 쓴다. 1 이상이어야 하고, 아니면 [IllegalArgumentException]을 던진다.
     * @property color 구간 색. 지정하지 않으면 알림 강조색이다.
     */
    @Immutable
    public data class Segment(val length: Int, val color: Color = Color.Unspecified) {
        init {
            require(length >= 1) { "구간 길이는 1 이상이어야 합니다: $length" }
        }
    }

    /**
     * 진행 막대 위 지점 하나.
     *
     * @property position 막대 전체에서의 위치(0..1). 범위 밖이면 잘라 쓴다.
     * @property color 지점 색. 지정하지 않으면 시스템 기본색이다.
     */
    @Immutable
    public data class Point(val position: Float, val color: Color = Color.Unspecified)

    /**
     * 알림 아래 동작 버튼 하나.
     *
     * @property icon 버튼 아이콘. Android 7.0부터 대부분의 알림 모양에서 보이지 않지만 접근성과 일부 기기에서 쓴다.
     * @property title 버튼 글자.
     * @property intent 눌렀을 때 보낼 intent.
     */
    @Immutable
    public data class Action(@DrawableRes val icon: Int, val title: String, val intent: PendingIntent)
}

private const val MAX_ACTIONS = 3

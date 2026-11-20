package com.naury.kinetica.ui.notifications

import android.app.Notification
import android.app.PendingIntent
import android.graphics.drawable.Icon
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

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
 * 만들기는 [Builder]로 한다. Kotlin에서는 같은 이름의 함수로 줄여 쓸 수 있다.
 *
 * ```kotlin
 * val content = KLiveActivityNotification(R.drawable.ic_stat_delivery, "배달 중", "도착까지 12분") {
 *     shortText = "12분"
 *     progress = 0.4f
 * }
 * val done = content.copy { text = "배달을 받았어요"; progress = 1f }
 * ```
 *
 * ```java
 * KLiveActivityNotification.Builder builder = new KLiveActivityNotification.Builder(R.drawable.ic_stat_delivery, "배달 중", "도착까지 12분");
 * builder.setShortText("12분");
 * builder.setColor(0xFF30D158);
 * KLiveActivityNotification content = builder.build();
 * ```
 *
 * 공개 생성자와 모든 값을 받는 `copy`가 없으므로, 나중 판에서 값이 늘어도 [Builder]에 설정이 더해질 뿐 이미 컴파일된 호출자는 그대로 동작한다.
 * 같은지는 모든 값으로 보며, `Icon`은 같은 객체여야 같다.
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
 * @property color 알림 강조색과 기본 구간 색. 지정하지 않으면 시스템 기본색이다. Java에서는 [colorArgb]로 읽는다.
 * @property chronometerBaseMillis 경과 시간이나 남은 시간을 시스템이 세어 보이게 할 기준 시각(`System.currentTimeMillis()` 기준 밀리초).
 *   null이면 시간을 보이지 않는다. 매초 알림을 다시 올리지 않고도 타이머와 녹음 시간을 보일 수 있다.
 * @property countDown true이면 [chronometerBaseMillis]까지 남은 시간을, false이면 그때부터 흐른 시간을 센다.
 * @property contentIntent 알림을 눌렀을 때 보낼 intent. 보통 앱 화면을 여는 `PendingIntent.getActivity`다. null이면 눌러도 아무 일이 없다.
 * @property deleteIntent 사용자가 알림을 지웠을 때 보낼 intent. [ongoing]이면 사용자가 지울 수 없으므로 끝난 알림에만 의미가 있다.
 * @property actions 알림 아래 동작 버튼. 최대 3개다.
 * @property ongoing 사용자가 밀어서 지울 수 없는 진행 중 알림인지. 끝난 활동의 마지막 알림은 false로 둔다.
 * @property requestPromoted Live Update 승격을 요청할지. [ongoing]이 false이면 요청하지 않는다. API 36 미만에서는 효과가 없다.
 * @property timeoutMillis 올린 뒤 이 시간(밀리초)이 지나면 시스템이 알림을 지운다. null이면 지우지 않는다. 끝난 활동의 마지막 알림에 쓴다.
 * @property category 알림 분류(`Notification.CATEGORY_*`). 시스템이 방해 금지와 정렬에 쓴다.
 */
@Immutable
public class KLiveActivityNotification internal constructor(builder: Builder) {
    @DrawableRes public val smallIcon: Int = builder.smallIcon
    public val title: String = builder.title
    public val text: String = builder.text
    public val shortText: String? = builder.shortText
    public val progress: Float? = builder.progress
    public val indeterminate: Boolean = builder.indeterminate
    public val segments: List<Segment> = builder.segments.toList()
    public val points: List<Point> = builder.points.toList()
    public val trackerIcon: Icon? = builder.trackerIcon
    public val startIcon: Icon? = builder.startIcon
    public val endIcon: Icon? = builder.endIcon
    public val color: Color = builder.color
    public val chronometerBaseMillis: Long? = builder.chronometerBaseMillis
    public val countDown: Boolean = builder.countDown
    public val contentIntent: PendingIntent? = builder.contentIntent
    public val deleteIntent: PendingIntent? = builder.deleteIntent
    public val actions: List<Action> = builder.actions.toList()
    public val ongoing: Boolean = builder.ongoing
    public val requestPromoted: Boolean = builder.requestPromoted
    public val timeoutMillis: Long? = builder.timeoutMillis
    public val category: String? = builder.category

    init {
        require(actions.size <= MAX_ACTIONS) { "알림 동작 버튼은 최대 ${MAX_ACTIONS}개입니다: ${actions.size}개" }
        val timeout = timeoutMillis
        require(timeout == null || timeout > 0) { "timeoutMillis는 0보다 커야 합니다: $timeout" }
    }

    /** [color]를 ARGB 정수로. 지정하지 않았으면 0이다. Java에서 강조색을 읽을 때 쓴다. */
    @get:ColorInt
    public val colorArgb: Int get() = if (color == Color.Unspecified) 0 else color.toArgb()

    /** 이 알림의 값을 모두 옮겨 담은 [Builder] */
    public fun toBuilder(): Builder = Builder(smallIcon, title, text).also {
        it.shortText = shortText
        it.progress = progress
        it.indeterminate = indeterminate
        it.segments = segments
        it.points = points
        it.trackerIcon = trackerIcon
        it.startIcon = startIcon
        it.endIcon = endIcon
        it.color = color
        it.chronometerBaseMillis = chronometerBaseMillis
        it.countDown = countDown
        it.contentIntent = contentIntent
        it.deleteIntent = deleteIntent
        it.actions = actions
        it.ongoing = ongoing
        it.requestPromoted = requestPromoted
        it.timeoutMillis = timeoutMillis
        it.category = category
    }

    /**
     * [block]에서 바꾼 값만 다른 복사본. 예: `content.copy { shortText = "3분"; progress = 0.8f }`.
     * [Builder.build]와 같은 조건을 어기면 [IllegalArgumentException]을 던진다.
     */
    public fun copy(block: Builder.() -> Unit): KLiveActivityNotification = toBuilder().apply(block).build()

    private fun values(): List<Any?> = listOf(
        smallIcon, title, text, shortText, progress, indeterminate, segments, points, trackerIcon, startIcon, endIcon, color,
        chronometerBaseMillis, countDown, contentIntent, deleteIntent, actions, ongoing, requestPromoted, timeoutMillis, category,
    )

    override fun equals(other: Any?): Boolean = other is KLiveActivityNotification && values() == other.values()

    override fun hashCode(): Int = values().hashCode()

    override fun toString(): String =
        "KLiveActivityNotification(title=$title, text=$text, shortText=$shortText, progress=$progress, ongoing=$ongoing)"

    /**
     * [KLiveActivityNotification]을 만드는 빌더. 꼭 필요한 값은 생성자로 받고, 나머지는 속성(Java에서는 `set…` 메서드)으로 정한 뒤 [build]를 부른다.
     * 각 값의 뜻과 기본값은 [KLiveActivityNotification]의 같은 이름 속성과 같다. 한 스레드에서만 쓴다.
     */
    public class Builder(@DrawableRes public var smallIcon: Int, public var title: String, public var text: String) {
        public var shortText: String? = null
        public var progress: Float? = null
        public var indeterminate: Boolean = false
        public var segments: List<Segment> = emptyList()
        public var points: List<Point> = emptyList()
        public var trackerIcon: Icon? = null
        public var startIcon: Icon? = null
        public var endIcon: Icon? = null

        /** 알림 강조색. Java에서는 [setColor]의 `@ColorInt` 판을 쓴다. */
        public var color: Color = Color.Unspecified
        public var chronometerBaseMillis: Long? = null
        public var countDown: Boolean = false
        public var contentIntent: PendingIntent? = null
        public var deleteIntent: PendingIntent? = null

        /** 알림 아래 동작 버튼. 최대 3개이고, 넘으면 [build]가 [IllegalArgumentException]을 던진다. */
        public var actions: List<Action> = emptyList()
        public var ongoing: Boolean = true
        public var requestPromoted: Boolean = true

        /** 0보다 커야 하고, 아니면 [build]가 [IllegalArgumentException]을 던진다. */
        public var timeoutMillis: Long? = null
        public var category: String? = Notification.CATEGORY_PROGRESS

        /** 강조색을 ARGB 정수로 정한다. Java에서 [color]를 정할 때 쓴다. */
        public fun setColor(@ColorInt argb: Int) {
            color = Color(argb)
        }

        /** 지금 값으로 알림 내용을 만든다. 동작 버튼이 3개를 넘거나 [timeoutMillis]가 0 이하면 [IllegalArgumentException]을 던진다. */
        public fun build(): KLiveActivityNotification = KLiveActivityNotification(this)
    }

    /**
     * 진행 막대의 한 구간.
     *
     * @property length 구간 길이. 다른 구간과의 비율로만 쓴다. 1 이상이어야 하고, 아니면 [IllegalArgumentException]을 던진다.
     * @property color 구간 색. 지정하지 않으면 알림 강조색이다.
     */
    @Immutable
    public class Segment(public val length: Int, public val color: Color = Color.Unspecified) {
        init {
            require(length >= 1) { "구간 길이는 1 이상이어야 합니다: $length" }
        }

        /** 알림 강조색을 쓰는 구간. Java용이다. */
        public constructor(length: Int) : this(length, Color.Unspecified)

        /** [argb] 색 구간. Java용이다. */
        public constructor(length: Int, @ColorInt argb: Int) : this(length, Color(argb))

        override fun equals(other: Any?): Boolean = other is Segment && length == other.length && color == other.color

        override fun hashCode(): Int = length * HASH + color.hashCode()

        override fun toString(): String = "Segment(length=$length, color=$color)"
    }

    /**
     * 진행 막대 위 지점 하나.
     *
     * @property position 막대 전체에서의 위치(0..1). 범위 밖이면 잘라 쓴다.
     * @property color 지점 색. 지정하지 않으면 시스템 기본색이다.
     */
    @Immutable
    public class Point(public val position: Float, public val color: Color = Color.Unspecified) {
        /** 시스템 기본색 지점. Java용이다. */
        public constructor(position: Float) : this(position, Color.Unspecified)

        /** [argb] 색 지점. Java용이다. */
        public constructor(position: Float, @ColorInt argb: Int) : this(position, Color(argb))

        override fun equals(other: Any?): Boolean = other is Point && position == other.position && color == other.color

        override fun hashCode(): Int = position.hashCode() * HASH + color.hashCode()

        override fun toString(): String = "Point(position=$position, color=$color)"
    }

    /**
     * 알림 아래 동작 버튼 하나.
     *
     * @property icon 버튼 아이콘. Android 7.0부터 대부분의 알림 모양에서 보이지 않지만 접근성과 일부 기기에서 쓴다.
     * @property title 버튼 글자.
     * @property intent 눌렀을 때 보낼 intent.
     */
    @Immutable
    public class Action(@DrawableRes public val icon: Int, public val title: String, public val intent: PendingIntent) {
        override fun equals(other: Any?): Boolean = other is Action && icon == other.icon && title == other.title && intent == other.intent

        override fun hashCode(): Int = (icon * HASH + title.hashCode()) * HASH + intent.hashCode()

        override fun toString(): String = "Action(title=$title)"
    }
}

/**
 * [KLiveActivityNotification.Builder]로 알림 내용을 만든다. 꼭 필요한 값만 파라미터로 받고 나머지는 [block]에서 정한다.
 * 동작 버튼이 3개를 넘거나 `timeoutMillis`가 0 이하면 [IllegalArgumentException]을 던진다.
 */
@Suppress("FunctionName") // 클래스 생성자처럼 쓰는 팩토리다.
public fun KLiveActivityNotification(
    @DrawableRes smallIcon: Int,
    title: String,
    text: String,
    block: KLiveActivityNotification.Builder.() -> Unit = {},
): KLiveActivityNotification = KLiveActivityNotification.Builder(smallIcon, title, text).apply(block).build()

private const val MAX_ACTIONS = 3
private const val HASH = 31

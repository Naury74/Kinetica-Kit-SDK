package com.naury.kinetica.ui

import androidx.compose.runtime.Immutable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/** [KMediaSection]의 날짜를 머리글로 쓸 때의 단위 */
public enum class KMediaDateUnit {
    /** 하루. 오늘, 어제는 그 말로, 나머지는 '11월 28일 금요일'처럼 쓴다. */
    Day,

    /** 한 달. '2026년 11월'처럼 연도와 함께 쓴다. */
    Month,
}

/**
 * [KMediaGrid]의 한 묶음. 보통 찍은 날짜나 달로 나눈다.
 *
 * 머리글은 [title]이 있으면 그 글을, 없고 [dateMillis]가 있으면 [dateUnit]에 맞춰 기기 언어로 만든 날짜를 쓴다.
 * 둘 다 없으면 머리글 없이 항목만 이어 붙인다.
 *
 * @property key 묶음 키. 묶음마다 달라야 하고 바뀌지 않아야 한다. 문자열이나 숫자처럼 Bundle에 담을 수 있는 값을 쓴다.
 * @property items 이 묶음의 항목. 보일 순서대로다.
 * @property dateMillis 머리글 날짜(에포크 밀리초). 그 날이나 그 달 안의 아무 때나 된다.
 * @property dateUnit 머리글 날짜 단위
 * @property title 머리글 글. 주면 날짜 대신 쓴다.
 */
@Immutable
public class KMediaSection<out T>(
    public val key: Any,
    public val items: List<T>,
    public val dateMillis: Long? = null,
    public val dateUnit: KMediaDateUnit = KMediaDateUnit.Day,
    public val title: String? = null,
) {
    override fun equals(other: Any?): Boolean = other is KMediaSection<*> &&
        key == other.key &&
        items == other.items &&
        dateMillis == other.dateMillis &&
        dateUnit == other.dateUnit &&
        title == other.title

    override fun hashCode(): Int {
        var result = key.hashCode()
        result = HASH * result + items.hashCode()
        result = HASH * result + dateMillis.hashCode()
        result = HASH * result + dateUnit.hashCode()
        result = HASH * result + title.hashCode()
        return result
    }

    override fun toString(): String =
        "KMediaSection(key=$key, items=${items.size}, dateMillis=$dateMillis, dateUnit=$dateUnit, title=$title)"

    public companion object {
        /**
         * [items]를 [zone]의 날짜로 나눈다. 묶음은 그 날짜가 처음 나온 순서이고, 묶음 안 항목 순서는 [items] 순서를 지킨다.
         * 키는 "day-2026-11-28" 꼴의 문자열이다.
         *
         * @param dateMillisOf 항목이 찍힌 때(에포크 밀리초)
         */
        public fun <T> byDay(items: List<T>, zone: ZoneId = ZoneId.systemDefault(), dateMillisOf: (T) -> Long): List<KMediaSection<T>> =
            group(items, zone, KMediaDateUnit.Day, dateMillisOf)

        /**
         * [items]를 [zone]의 달로 나눈다. 묶음 순서와 항목 순서는 [byDay]와 같다. 키는 "month-2026-11" 꼴의 문자열이다.
         *
         * @param dateMillisOf 항목이 찍힌 때(에포크 밀리초)
         */
        public fun <T> byMonth(items: List<T>, zone: ZoneId = ZoneId.systemDefault(), dateMillisOf: (T) -> Long): List<KMediaSection<T>> =
            group(items, zone, KMediaDateUnit.Month, dateMillisOf)

        private fun <T> group(items: List<T>, zone: ZoneId, unit: KMediaDateUnit, dateMillisOf: (T) -> Long): List<KMediaSection<T>> {
            val groups = LinkedHashMap<String, Pair<Long, MutableList<T>>>()
            for (item in items) {
                val millis = dateMillisOf(item)
                val date = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
                val key = when (unit) {
                    KMediaDateUnit.Day -> "day-$date"
                    KMediaDateUnit.Month -> "month-${date.year}-${"%02d".format(Locale.ROOT, date.monthValue)}"
                }
                groups.getOrPut(key) { millis to mutableListOf() }.second += item
            }
            return groups.map { (key, value) -> KMediaSection(key, value.second, value.first, unit) }
        }
    }
}

/**
 * [dateMillis]를 머리글 글로 만든다. 하루 단위에서 [nowMillis]와 같은 날이면 [today], 전날이면 [yesterday]를 쓴다.
 * 올해가 아니면 연도를 붙인다. 형식은 기기 언어의 표준 순서를 따른다.
 */
@Suppress("LongParameterList") // 날짜 하나를 만드는 데 필요한 값을 모두 받아 시험하기 쉽게 한다.
internal fun mediaDateTitle(
    dateMillis: Long,
    unit: KMediaDateUnit,
    nowMillis: Long,
    zone: ZoneId,
    locale: Locale,
    today: String,
    yesterday: String,
): String {
    val date = Instant.ofEpochMilli(dateMillis).atZone(zone).toLocalDate()
    val now = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val sameYear = date.year == now.year
    return when (unit) {
        KMediaDateUnit.Day -> when (date) {
            now -> today
            now.minusDays(1) -> yesterday
            else -> format(date, locale, if (sameYear) "MMMMdEEEE" else "yMMMMdEEEE")
        }

        // 달만 쓰는 독립형 패턴(LLLL)은 일부 런타임에서 숫자로 나와 연도와 함께 쓴다.
        KMediaDateUnit.Month -> format(date, locale, "yMMMM")
    }
}

private fun format(date: LocalDate, locale: Locale, skeleton: String): String = bestDateTimeFormatter(locale, skeleton).format(date)

private const val HASH = 31

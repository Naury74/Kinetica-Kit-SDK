package com.naury.kinetica.ui

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import java.util.Locale

/** [KEmojiPicker]의 분류. 탭 순서와 같다. */
public enum class KEmojiCategory {
    /** 최근에 고른 이모지. [KEmojiPickerState.recent]가 비어 있으면 탭을 두지 않는다. */
    Recent,

    /** 표정과 손, 사람 */
    People,

    /** 동물과 자연 */
    Nature,

    /** 음식과 음료 */
    Food,

    /** 운동, 취미, 축하 */
    Activity,

    /** 탈것과 장소 */
    Travel,

    /** 사물 */
    Objects,

    /** 하트, 기호, 화살표 */
    Symbols,

    /** 깃발 */
    Flags,
}

/** 사람과 손 이모지의 피부색. [Default]는 노란 기본 색이다. */
public enum class KEmojiSkinTone(internal val modifier: String?) {
    Default(null),
    Light("🏻"),
    MediumLight("🏼"),
    Medium("🏽"),
    MediumDark("🏾"),
    Dark("🏿"),
}

/**
 * 이모지 하나.
 *
 * @property value 이모지 글자. 피부색이 없는 기본 모양이다.
 * @property name 영어 이름. 유니코드 CLDR 짧은 이름을 따른다.
 * @property koreanName 한국어 이름
 * @property category 속한 분류. [KEmojiCategory.Recent]는 아니다.
 * @property supportsSkinTone 피부색을 바꿀 수 있으면 true
 */
@Immutable
public class KEmoji internal constructor(
    public val value: String,
    public val name: String,
    public val koreanName: String,
    public val category: KEmojiCategory,
    public val supportsSkinTone: Boolean,
) {
    /**
     * [tone] 피부색을 입힌 글자. 피부색을 바꿀 수 없거나 [KEmojiSkinTone.Default]면 [value]를 그대로 돌려준다.
     * 피부색 수식자는 첫 글자 바로 뒤에 넣고, 그 자리에 있던 이모지 모양 선택자(U+FE0F)는 뺀다.
     */
    public fun withSkinTone(tone: KEmojiSkinTone): String {
        val modifier = tone.modifier
        if (!supportsSkinTone || modifier == null) return value
        val first = Character.charCount(value.codePointAt(0))
        val rest = value.substring(first).removePrefix(VARIATION_SELECTOR)
        return value.substring(0, first) + modifier + rest
    }

    /** [locale]에 맞는 이름. 한국어면 [koreanName], 그 밖은 [name]이다. TalkBack이 이 이름을 읽는다. */
    public fun label(locale: Locale): String = if (locale.language == KOREAN) koreanName else name

    override fun equals(other: Any?): Boolean = other is KEmoji && value == other.value

    override fun hashCode(): Int = value.hashCode()

    override fun toString(): String = value
}

/** 내장 이모지 표. 유니코드 15 가운데 자주 쓰는 대표 세트(약 600개)이며 분류 순서대로 늘어놓는다. */
public object KEmojis {
    /** 모든 이모지. [KEmojiCategory.Recent]를 뺀 분류 순서다. */
    public val all: List<KEmoji> by lazy {
        CATEGORY_TABLES.flatMap { (category, table) -> parseEmojiTable(category, table) }
    }

    private val byValue: Map<String, KEmoji> by lazy { all.associateBy { it.value } }

    /** [category]에 속한 이모지. [KEmojiCategory.Recent]면 빈 목록이다. */
    public fun inCategory(category: KEmojiCategory): List<KEmoji> = all.filter { it.category == category }

    /**
     * 영어 이름이나 한국어 이름에 [query]가 들어 있는 이모지. 대소문자와 띄어쓰기는 가리지 않는다.
     * [query]가 비어 있으면 빈 목록이다. 이모지 글자를 그대로 넣어도 찾는다.
     */
    public fun search(query: String): List<KEmoji> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return emptyList()
        val compact = q.replace(" ", "")
        find(q)?.let { return listOf(it) }
        return all.filter { emoji ->
            emoji.name.lowercase(Locale.ROOT).contains(q) || emoji.koreanName.replace(" ", "").contains(compact)
        }
    }

    /** [value]에 맞는 이모지. 피부색을 입힌 글자도 기본 모양으로 찾는다. 표에 없으면 null이다. */
    public fun find(value: String): KEmoji? {
        byValue[value]?.let { return it }
        val plain = stripSkinTone(value)
        if (plain.isEmpty()) return null
        // ☝️처럼 기본 모양에 모양 선택자가 붙은 이모지는 피부색을 입히면 선택자가 빠지므로 첫 글자 뒤에 다시 넣어 찾는다.
        val first = Character.charCount(plain.codePointAt(0))
        return byValue[plain] ?: byValue[plain.substring(0, first) + VARIATION_SELECTOR + plain.substring(first)]
    }
}

/**
 * [KEmojiPicker]의 검색어, 피부색, 최근 쓴 이모지, 격자 스크롤 자리. [rememberKEmojiPickerState]로 만들며 화면을 회전해도 유지된다.
 *
 * 최근 목록은 앱을 다시 켜면 사라지므로, 남기려면 [recent]를 저장했다가 다음에 `initialRecent`로 넘긴다.
 *
 * ```kotlin
 * val picker = rememberKEmojiPickerState(initialRecent = prefs.recentEmoji)
 * LaunchedEffect(picker) { snapshotFlow { picker.recent.toList() }.collect { prefs.recentEmoji = it } }
 * ```
 */
@Stable
public class KEmojiPickerState internal constructor(
    initialRecent: List<String>,
    /** 최근 목록에 남기는 최대 개수 */
    public val maxRecent: Int,
    initialTone: KEmojiSkinTone,
    initialQuery: String,
    gridIndex: Int = 0,
    gridOffset: Int = 0,
) {
    init {
        require(maxRecent >= 1) { "maxRecent는 1 이상이어야 합니다." }
    }

    private val recentList = mutableStateListOf<String>().apply { addAll(initialRecent.distinct().take(maxRecent)) }

    /** 최근에 고른 이모지. 가장 최근 것이 앞이며, 피부색을 입혀 고른 것은 그 글자 그대로다. */
    public val recent: List<String> get() = recentList

    /** 피부색을 바꿀 수 있는 이모지를 눌렀을 때 입히는 피부색. 길게 눌러 피부색을 고르면 그 색으로 바뀐다. */
    public var skinTone: KEmojiSkinTone by mutableStateOf(initialTone)

    /** 검색어. 비어 있지 않으면 분류 대신 검색 결과를 보여 준다. */
    public var query: String by mutableStateOf(initialQuery)

    /** [emoji]를 최근 목록 맨 앞에 넣는다. 이미 있으면 앞으로 옮기고, [maxRecent]를 넘으면 오래된 것을 지운다. */
    public fun record(emoji: String) {
        recentList.remove(emoji)
        recentList.add(0, emoji)
        while (recentList.size > maxRecent) recentList.removeAt(recentList.lastIndex)
    }

    /** 최근 목록을 비운다. */
    public fun clearRecent() {
        recentList.clear()
    }

    internal val grid = LazyGridState(gridIndex, gridOffset)

    /** 피부색 고르기 판을 띄운 이모지 */
    internal var toneTarget: KEmoji? by mutableStateOf(null)

    internal companion object {
        val Saver: Saver<KEmojiPickerState, *> = listSaver<KEmojiPickerState, Any>(
            save = {
                listOf(
                    ArrayList(it.recent),
                    it.maxRecent,
                    it.skinTone.ordinal,
                    it.query,
                    it.grid.firstVisibleItemIndex,
                    it.grid.firstVisibleItemScrollOffset,
                )
            },
            restore = {
                @Suppress("UNCHECKED_CAST")
                val recent = it[0] as List<String>
                KEmojiPickerState(recent, it[1] as Int, KEmojiSkinTone.entries[it[2] as Int], it[3] as String, it[4] as Int, it[5] as Int)
            },
        )
    }
}

/**
 * [KEmojiPicker]의 상태를 만든다.
 *
 * @param initialRecent 처음 최근 목록. 가장 최근 것이 앞이다. 겹치는 글자는 하나만 남긴다.
 * @param maxRecent 최근 목록 최대 개수. 1 미만이면 [IllegalArgumentException]을 던진다.
 * @param skinTone 처음 피부색
 */
@Composable
public fun rememberKEmojiPickerState(
    initialRecent: List<String> = emptyList(),
    maxRecent: Int = KEmojiPickerDefaults.MAX_RECENT,
    skinTone: KEmojiSkinTone = KEmojiSkinTone.Default,
): KEmojiPickerState = rememberSaveable(saver = KEmojiPickerState.Saver) { KEmojiPickerState(initialRecent, maxRecent, skinTone, "") }

/** 표 한 분류를 나눈다. 빈 줄은 건너뛴다. */
internal fun parseEmojiTable(category: KEmojiCategory, table: String): List<KEmoji> = table.lineSequence()
    .filter { it.isNotBlank() }
    .map { line ->
        val tone = line.startsWith(TONE_MARK)
        val parts = line.removePrefix(TONE_MARK).split('|')
        require(parts.size == EMOJI_FIELDS) { "이모지 표 줄 모양이 맞지 않습니다: $line" }
        KEmoji(parts[0], parts[1], parts[2], category, tone)
    }
    .toList()

/** 피부색 수식자를 뺀 글자. 첫 글자 뒤에 수식자만 있던 이모지는 표의 기본 모양과 같아진다. */
internal fun stripSkinTone(value: String): String {
    var result = value
    KEmojiSkinTone.entries.forEach { tone -> tone.modifier?.let { result = result.replace(it, "") } }
    return result
}

private val CATEGORY_TABLES = listOf(
    KEmojiCategory.People to EMOJI_PEOPLE,
    KEmojiCategory.Nature to EMOJI_NATURE,
    KEmojiCategory.Food to EMOJI_FOOD,
    KEmojiCategory.Activity to EMOJI_ACTIVITY,
    KEmojiCategory.Travel to EMOJI_TRAVEL,
    KEmojiCategory.Objects to EMOJI_OBJECTS,
    KEmojiCategory.Symbols to EMOJI_SYMBOLS,
    KEmojiCategory.Flags to EMOJI_FLAGS,
)
private const val VARIATION_SELECTOR = "️"
private const val TONE_MARK = "*"
private const val EMOJI_FIELDS = 3
private const val KOREAN = "ko"

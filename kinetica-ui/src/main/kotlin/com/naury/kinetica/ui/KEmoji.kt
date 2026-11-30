package com.naury.kinetica.ui

import android.content.Context
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale
import kotlinx.coroutines.flow.Flow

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
 * 이모지 하나. 한국어와 영어 밖의 이름은 [KEmojiNames]로 읽는다.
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
    // KEmojis.all 안의 자리. 언어별 이름 파일의 줄 번호와 같다.
    internal val index: Int,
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

    override fun equals(other: Any?): Boolean = other is KEmoji && value == other.value

    override fun hashCode(): Int = value.hashCode()

    override fun toString(): String = value
}

/** 내장 이모지 표. 유니코드 15 가운데 자주 쓰는 대표 세트(약 650개)이며 분류 순서대로 늘어놓는다. */
public object KEmojis {
    /** 모든 이모지. [KEmojiCategory.Recent]를 뺀 분류 순서다. */
    public val all: List<KEmoji> by lazy {
        val list = ArrayList<KEmoji>()
        CATEGORY_TABLES.forEach { (category, table) -> parseEmojiTable(category, table, list) }
        list
    }

    private val byValue: Map<String, KEmoji> by lazy { all.associateBy { it.value } }

    private val loaded = HashMap<String, KEmojiNames>()

    /** [category]에 속한 이모지. [KEmojiCategory.Recent]면 빈 목록이다. */
    public fun inCategory(category: KEmojiCategory): List<KEmoji> = all.filter { it.category == category }

    /**
     * 이름에 [query]가 들어 있는 이모지. 영어 이름은 늘 보고, [names]를 주면 그 언어 이름도 본다.
     * [names]가 null이면 영어와 한국어 이름을 본다. 대소문자와 띄어쓰기는 가리지 않는다.
     * [query]가 비어 있으면 빈 목록이다. 이모지 글자를 그대로 넣어도 찾는다.
     */
    public fun search(query: String, names: KEmojiNames? = null): List<KEmoji> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return emptyList()
        val compact = q.replace(" ", "")
        find(q)?.let { return listOf(it) }
        return all.filter { emoji ->
            val local = names?.get(emoji) ?: emoji.koreanName
            emoji.name.lowercase(Locale.ROOT).contains(q) || local.lowercase(Locale.ROOT).replace(" ", "").contains(compact)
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

    /**
     * [locale]에 맞는 이름 표. 한국어와 영어는 내장 이름을 쓰고, 그 밖의 언어는 라이브러리 assets에 든 CLDR 이름 파일을 읽는다.
     * 지역까지 맞는 파일이 없으면 언어로, 언어 파일도 없으면 영어로 물러난다. 읽은 표는 기억해 두므로 같은 언어는 한 번만 읽는다.
     * 파일 하나가 10~20KB라 메인 스레드에서 불러도 되며, 첫 화면을 더 가볍게 하려면 다른 스레드에서 미리 불러 둔다.
     */
    public fun names(context: Context, locale: Locale): KEmojiNames {
        val file = emojiNameFile(locale)
            ?: return if (locale.language == KOREAN) KEmojiNames.Korean else KEmojiNames.English
        synchronized(loaded) { loaded[file]?.let { return it } }
        val names = readEmojiNames(context, file)?.let { KEmojiNames(file, it) } ?: KEmojiNames.English
        synchronized(loaded) { loaded[file] = names }
        return names
    }
}

/**
 * 한 언어의 이모지 이름. TalkBack이 읽고 검색이 찾는 이름이다. [KEmojis.names]나 [rememberKEmojiNames]로 얻는다.
 *
 * 한국어는 [KEmoji.koreanName], 영어는 [KEmoji.name]이고 그 밖의 언어는 유니코드 CLDR의 짧은 이름이다.
 * CLDR에 그 언어 이름이 없는 이모지는 영어 이름을 돌려준다.
 *
 * @property languageTag 이름을 읽어 온 언어. `ko`, `en`, `ja`, `zh`, `zh-Hant`, `pt` 같은 모양이다.
 */
@Immutable
public class KEmojiNames internal constructor(public val languageTag: String, private val names: Array<String>?) {
    /** [emoji]의 이름 */
    public operator fun get(emoji: KEmoji): String = when (names) {
        null -> if (languageTag == KOREAN) emoji.koreanName else emoji.name
        else -> names.getOrNull(emoji.index)?.takeIf { it.isNotEmpty() } ?: emoji.name
    }

    override fun toString(): String = "KEmojiNames($languageTag)"

    internal companion object {
        val English = KEmojiNames("en", null)
        val Korean = KEmojiNames(KOREAN, null)
    }
}

/** 지금 화면 언어에 맞는 [KEmojiNames]. 언어가 바뀌면 다시 고른다. */
@Composable
public fun rememberKEmojiNames(): KEmojiNames {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales.get(0) ?: Locale.ROOT
    return remember(context, locale) { KEmojis.names(context.applicationContext ?: context, locale) }
}

/**
 * [locale]에 맞는 이름 파일. 한국어와 영어처럼 내장 이름을 쓰거나 파일이 없는 언어면 null이다.
 * 중국어는 번체 글자(Hant)이거나 대만, 홍콩, 마카오 지역이면 번체 파일을 쓰고 그 밖은 간체 파일을 쓴다.
 */
internal fun emojiNameFile(locale: Locale): String? {
    // 옛 자바는 인도네시아어를 in으로 적는다.
    val language = if (locale.language == "in") "id" else locale.language
    if (language != "zh") return language.takeIf { it in NAME_FILES }
    val traditional = locale.script == "Hant" || (locale.script.isEmpty() && locale.country in TRADITIONAL_REGIONS)
    return if (traditional) "zh-Hant" else "zh"
}

/** 이름 파일을 읽는다. 파일이 없거나 머리글의 개수가 표와 맞지 않으면 null이다. */
private fun readEmojiNames(context: Context, file: String): Array<String>? = runCatching {
    context.assets.open("$NAME_DIR/$file.txt").bufferedReader(Charsets.UTF_8).use { reader ->
        val header = reader.readLine().orEmpty()
        val count = header.substringAfterLast(' ').toIntOrNull()
        if (header.startsWith("#") && count == KEmojis.all.size) Array(count) { reader.readLine().orEmpty() } else null
    }
}.getOrNull()

/**
 * [KEmojiPicker]의 검색어, 피부색, 최근 쓴 이모지, 격자 스크롤 자리.
 *
 * [rememberKEmojiPickerState]로 만들면 화면을 회전해도 남지만, 선택판을 담은 시트를 닫는 것처럼 그 자리가 구성에서 빠지면 함께 사라진다.
 * 열고 닫아도 최근 목록과 피부색을 지키려면 ViewModel처럼 더 오래 사는 곳에서 생성자로 만들어 넘긴다.
 * 앱을 다시 켜도 남기려면 [recentChanges]와 [skinToneChanges]를 모아 저장했다가 다음에 생성자로 넘긴다.
 *
 * ```kotlin
 * class ChatViewModel(prefs: EmojiPrefs) : ViewModel() {
 *     val emoji = KEmojiPickerState(prefs.recent, skinTone = prefs.skinTone)
 *
 *     init {
 *         viewModelScope.launch { emoji.recentChanges.drop(1).collect { prefs.recent = it } }
 *         viewModelScope.launch { emoji.skinToneChanges.drop(1).collect { prefs.skinTone = it } }
 *     }
 * }
 * ```
 *
 * @param initialRecent 처음 최근 목록. 가장 최근 것이 앞이다. 겹치는 글자는 하나만 남긴다.
 * @param maxRecent 최근 목록 최대 개수. 1 미만이면 [IllegalArgumentException]을 던진다.
 * @param skinTone 처음 피부색
 */
@Stable
public class KEmojiPickerState(
    initialRecent: List<String> = emptyList(),
    public val maxRecent: Int = KEmojiPickerDefaults.MAX_RECENT,
    skinTone: KEmojiSkinTone = KEmojiSkinTone.Default,
) {
    init {
        require(maxRecent >= 1) { "maxRecent는 1 이상이어야 합니다." }
    }

    internal constructor(
        initialRecent: List<String>,
        maxRecent: Int,
        skinTone: KEmojiSkinTone,
        query: String,
        gridIndex: Int = 0,
        gridOffset: Int = 0,
    ) : this(initialRecent, maxRecent, skinTone) {
        this.query = query
        grid = LazyGridState(gridIndex, gridOffset)
    }

    private val recentList = mutableStateListOf<String>().apply { addAll(initialRecent.distinct().take(maxRecent)) }

    /** 최근에 고른 이모지. 가장 최근 것이 앞이며, 피부색을 입혀 고른 것은 그 글자 그대로다. */
    public val recent: List<String> get() = recentList

    /** 피부색을 바꿀 수 있는 이모지를 눌렀을 때 입히는 피부색. 길게 눌러 피부색을 고르면 그 색으로 바뀐다. */
    public var skinTone: KEmojiSkinTone by mutableStateOf(skinTone)

    /** 검색어. 비어 있지 않으면 분류 대신 검색 결과를 보여 준다. */
    public var query: String by mutableStateOf("")

    /**
     * 최근 목록이 바뀔 때마다 새 목록을 내보낸다. 모으기 시작하면 지금 목록을 먼저 내보내므로, 바뀐 것만 저장하려면 첫 값을 건너뛴다.
     * 같은 목록은 이어서 다시 내보내지 않는다.
     */
    public val recentChanges: Flow<List<String>> get() = snapshotFlow { recentList.toList() }

    /** 피부색이 바뀔 때마다 새 피부색을 내보낸다. 모으기 시작하면 지금 피부색을 먼저 내보낸다. */
    public val skinToneChanges: Flow<KEmojiSkinTone> get() = snapshotFlow { this.skinTone }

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

    internal var grid = LazyGridState()
        private set

    /** 피부색 고르기 판을 띄운 이모지 */
    internal var toneTarget: KEmoji? by mutableStateOf(null)

    public companion object {
        /**
         * `rememberSaveable`이나 `SavedStateHandle`에 넣을 때 쓰는 저장 방법. 최근 목록, 최대 개수, 피부색, 검색어, 격자 스크롤 자리를 남기고
         * 열려 있던 피부색 판은 남기지 않는다.
         */
        public val Saver: Saver<KEmojiPickerState, *> = listSaver<KEmojiPickerState, Any>(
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
 * [KEmojiPicker]의 상태를 만든다. 화면 회전과 프로세스 재시작에는 남지만, 이 함수를 부른 자리가 구성에서 빠지면 사라진다.
 * 선택판을 닫았다 열어도 남겨야 하면 [KEmojiPickerState] 생성자로 더 오래 사는 곳에 만든다.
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
): KEmojiPickerState = rememberSaveable(saver = KEmojiPickerState.Saver) { KEmojiPickerState(initialRecent, maxRecent, skinTone) }

/** 표 한 분류를 나눠 [into] 끝에 붙인다. 빈 줄은 건너뛴다. */
internal fun parseEmojiTable(category: KEmojiCategory, table: String, into: MutableList<KEmoji>) {
    table.lineSequence().filter { it.isNotBlank() }.forEach { line ->
        val tone = line.startsWith(TONE_MARK)
        val parts = line.removePrefix(TONE_MARK).split('|')
        require(parts.size == EMOJI_FIELDS) { "이모지 표 줄 모양이 맞지 않습니다: $line" }
        into += KEmoji(parts[0], parts[1], parts[2], category, tone, into.size)
    }
}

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

// assets/kinetica_emoji의 이름 파일. kinetica-ui/tools/generate_emoji_names.py가 만든다.
private val NAME_FILES = setOf("ja", "de", "es", "fr", "pt", "ru", "id", "th", "vi")
private val TRADITIONAL_REGIONS = setOf("TW", "HK", "MO")
private const val NAME_DIR = "kinetica_emoji"
private const val VARIATION_SELECTOR = "️"
private const val TONE_MARK = "*"
private const val EMOJI_FIELDS = 3
private const val KOREAN = "ko"

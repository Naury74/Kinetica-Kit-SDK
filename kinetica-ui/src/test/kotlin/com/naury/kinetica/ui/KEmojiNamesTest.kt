package com.naury.kinetica.ui

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import java.util.Locale
import kotlinx.coroutines.launch
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KEmojiNamesTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun emoji(value: String) = KEmojis.find(value)!!

    @Test
    @Config(qualifiers = "ja")
    fun `일본어 화면은 CLDR 일본어 이름을 읽고 일본어와 영어로 찾는다`() {
        compose.setContent { KEmojiPicker({}, Modifier.width(360.dp).height(400.dp)) }
        compose.onNodeWithContentDescription("にっこり笑う").assertExists()
        compose.onNode(hasSetTextAction()).performTextInput("ピザ")
        compose.waitForIdle()
        compose.onNodeWithContentDescription("ピザ").assertExists()
        compose.onNodeWithContentDescription("にっこり笑う").assertDoesNotExist()
        val names = KEmojis.names(context, Locale.JAPANESE)
        assertThat(KEmojis.search("pizza", names).map { it.value }).containsExactly("🍕")
        // 일본어 화면에서는 한국어 이름을 보지 않는다.
        assertThat(KEmojis.search("피자", names)).isEmpty()
    }

    @Test
    @Config(qualifiers = "de")
    fun `독일어 화면은 독일어 이름을 읽는다`() {
        compose.setContent { KEmojiPicker({}, Modifier.width(360.dp).height(400.dp), state = KEmojiPickerState()) }
        compose.onNodeWithContentDescription("grinsendes Gesicht").assertExists()
        val names = KEmojis.names(context, Locale.GERMANY)
        assertThat(names.languageTag).isEqualTo("de")
        assertThat(names[emoji("👍")]).isEqualTo("Daumen hoch")
        assertThat(KEmojis.search("daumen", names).map { it.value }).containsAtLeast("👍", "👎")
    }

    @Test
    @Config(qualifiers = "zh-rTW")
    fun `대만 중국어 화면은 번체 이름을 읽는다`() {
        compose.setContent { KEmojiPicker({}, Modifier.width(360.dp).height(400.dp)) }
        compose.onNodeWithContentDescription("笑臉").assertExists()
        assertThat(KEmojis.names(context, Locale.TRADITIONAL_CHINESE)[emoji("🍕")]).isEqualTo("披薩")
        assertThat(KEmojis.names(context, Locale.SIMPLIFIED_CHINESE)[emoji("🍕")]).isEqualTo("披萨")
    }

    @Test
    fun `지역, 언어, 영어 순으로 물러난다`() {
        assertThat(emojiNameFile(Locale.forLanguageTag("pt-PT"))).isEqualTo("pt")
        assertThat(emojiNameFile(Locale.forLanguageTag("pt-BR"))).isEqualTo("pt")
        assertThat(emojiNameFile(Locale.forLanguageTag("zh-HK"))).isEqualTo("zh-Hant")
        assertThat(emojiNameFile(Locale.forLanguageTag("zh-Hant-CN"))).isEqualTo("zh-Hant")
        assertThat(emojiNameFile(Locale.forLanguageTag("zh-Hans-TW"))).isEqualTo("zh")
        assertThat(emojiNameFile(Locale.forLanguageTag("zh"))).isEqualTo("zh")
        assertThat(emojiNameFile(Locale("in"))).isEqualTo("id")
        assertThat(emojiNameFile(Locale.forLanguageTag("es-MX"))).isEqualTo("es")
        assertThat(emojiNameFile(Locale.ITALIAN)).isNull()
        assertThat(emojiNameFile(Locale.KOREAN)).isNull()

        val thumbs = emoji("👍")
        assertThat(KEmojis.names(context, Locale.ITALIAN)[thumbs]).isEqualTo("thumbs up")
        assertThat(KEmojis.names(context, Locale.KOREA)[thumbs]).isEqualTo("좋아요")
        assertThat(KEmojis.names(context, Locale.US)[thumbs]).isEqualTo("thumbs up")
        assertThat(KEmojis.names(context, Locale.forLanguageTag("pt-BR"))[thumbs]).isEqualTo("polegar para cima")
        // CLDR 인도네시아어에 없는 이름은 영어로 읽는다.
        val indonesian = KEmojis.names(context, Locale.forLanguageTag("id"))
        assertThat(indonesian[thumbs]).isEqualTo("jempol ke atas")
        assertThat(indonesian[emoji("🔟")]).isEqualTo("keycap 10")
        // 한 번 읽은 언어는 같은 표를 돌려준다.
        assertThat(KEmojis.names(context, Locale.JAPAN)).isSameInstanceAs(KEmojis.names(context, Locale.JAPANESE))
    }

    @Test
    fun `모든 언어 파일이 표의 모든 이모지 이름을 담는다`() {
        val tags = listOf("ja", "zh-CN", "zh-TW", "de", "es", "fr", "pt-BR", "ru", "id", "th", "vi")
        tags.forEach { tag ->
            val names = KEmojis.names(context, Locale.forLanguageTag(tag))
            assertThat(names.languageTag).isNotEqualTo("en")
            val translated = KEmojis.all.count { names[it] != it.name }
            // 깃발이나 숫자처럼 언어마다 같은 이름이 있어도 대부분은 번역되어 있어야 한다.
            assertThat(translated).isAtLeast(KEmojis.all.size * 8 / 10)
        }
    }

    @Test
    fun `걸러 낸 이모지는 어디에도 없고 빈 분류는 탭을 두지 않는다`() {
        val state = KEmojiPickerState(listOf("🇯🇵", "👍"))
        val noFlags: (KEmoji) -> Boolean = { it.category != KEmojiCategory.Flags }
        val sections = emojiSections(state.recent, "", null, noFlags)
        assertThat(sections.headers.map { it.first }).doesNotContain(KEmojiCategory.Flags)
        assertThat(sections.cells.filterIsInstance<EmojiCell>().map { it.text }).doesNotContain("🇯🇵")
        assertThat(emojiSections(emptyList(), "japan", null, noFlags).cells).isEmpty()

        compose.setContent { KEmojiPicker({}, Modifier.width(360.dp).height(400.dp), state = state, filter = noFlags) }
        compose.onNodeWithContentDescription("Flags").assertDoesNotExist()
        compose.onNodeWithContentDescription("Recently used").assertExists()
        compose.onNodeWithContentDescription("Food and drink").assertExists()
    }

    @Test
    fun `밖에 둔 상태는 선택판이 구성에서 빠졌다 돌아와도 최근 목록과 피부색을 지킨다`() {
        val state = KEmojiPickerState()
        var shown by mutableStateOf(true)
        compose.setContent {
            Column { if (shown) KEmojiPicker({}, Modifier.width(360.dp).height(400.dp), state = state) }
        }
        compose.onNodeWithContentDescription("grinning face").performClick()
        compose.runOnIdle {
            state.skinTone = KEmojiSkinTone.Dark
            shown = false
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("grinning face").assertDoesNotExist()
        compose.runOnIdle { shown = true }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Recently used").assertExists()
        assertThat(state.recent).containsExactly("😀")
        assertThat(state.skinTone).isEqualTo(KEmojiSkinTone.Dark)
    }

    @Test
    fun `저장 방법은 최근 목록, 피부색, 검색어를 되살린다`() {
        val state = KEmojiPickerState(listOf("🎉"), maxRecent = 5, skinTone = KEmojiSkinTone.Light)
        state.record("👍🏻")
        state.query = "cat"
        val saved = with(KEmojiPickerState.Saver) { SaverScope { true }.save(state) }!!

        @Suppress("UNCHECKED_CAST")
        val restored = (KEmojiPickerState.Saver as Saver<KEmojiPickerState, Any>).restore(saved)!!
        assertThat(restored.recent).containsExactly("👍🏻", "🎉").inOrder()
        assertThat(restored.maxRecent).isEqualTo(5)
        assertThat(restored.skinTone).isEqualTo(KEmojiSkinTone.Light)
        assertThat(restored.query).isEqualTo("cat")
    }

    @Test
    fun `바뀐 최근 목록과 피부색을 흐름으로 받는다`() {
        val state = KEmojiPickerState()
        val recents = mutableListOf<List<String>>()
        val tones = mutableListOf<KEmojiSkinTone>()
        compose.setContent {
            LaunchedEffect(state) {
                launch { state.recentChanges.collect { recents += it } }
                state.skinToneChanges.collect { tones += it }
            }
        }
        compose.waitForIdle()
        compose.runOnIdle {
            state.record("🍕")
            state.skinTone = KEmojiSkinTone.Medium
        }
        compose.waitForIdle()
        assertThat(recents).containsExactly(emptyList<String>(), listOf("🍕")).inOrder()
        assertThat(tones).containsExactly(KEmojiSkinTone.Default, KEmojiSkinTone.Medium).inOrder()
    }
}

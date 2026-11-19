package com.naury.kinetica.ui

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import java.util.Locale
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KEmojiPickerTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `내장 표는 분류마다 이모지가 있고 글자가 겹치지 않는다`() {
        val all = KEmojis.all
        assertThat(all.size).isAtLeast(500)
        assertThat(all.map { it.value }.toSet()).hasSize(all.size)
        KEmojiCategory.entries.filter { it != KEmojiCategory.Recent }.forEach { assertThat(KEmojis.inCategory(it)).isNotEmpty() }
        assertThat(KEmojis.inCategory(KEmojiCategory.Recent)).isEmpty()
    }

    @Test
    fun `영어와 한국어 이름으로 찾고 이모지 글자로도 찾는다`() {
        assertThat(KEmojis.search("pizza").map { it.value }).containsExactly("🍕")
        assertThat(KEmojis.search("HEART").map { it.value }).contains("❤️")
        assertThat(KEmojis.search("하트").map { it.value }).containsAtLeast("❤️", "🫶")
        assertThat(KEmojis.search("생일케이크").map { it.value }).containsExactly("🎂")
        assertThat(KEmojis.search("🍕").map { it.value }).containsExactly("🍕")
        assertThat(KEmojis.search("  ")).isEmpty()
    }

    @Test
    fun `피부색은 첫 글자 뒤에 넣고 모양 선택자를 뺀다`() {
        val thumbs = KEmojis.find("👍")!!
        assertThat(thumbs.withSkinTone(KEmojiSkinTone.Medium)).isEqualTo("👍🏽")
        assertThat(thumbs.withSkinTone(KEmojiSkinTone.Default)).isEqualTo("👍")
        assertThat(KEmojis.find("☝️")!!.withSkinTone(KEmojiSkinTone.Dark)).isEqualTo("☝🏿")
        assertThat(KEmojis.find("🧑‍💻")!!.withSkinTone(KEmojiSkinTone.Light)).isEqualTo("🧑🏻‍💻")
        // 피부색을 못 바꾸는 이모지는 그대로
        assertThat(KEmojis.find("🍕")!!.withSkinTone(KEmojiSkinTone.Dark)).isEqualTo("🍕")
        // 피부색을 입힌 글자도 기본 이모지로 찾는다.
        assertThat(KEmojis.find("☝🏿")?.name).isEqualTo("index pointing up")
        assertThat(KEmojis.find("🧑🏻‍💻")?.name).isEqualTo("technologist")
        assertThat(thumbs.label(Locale.KOREAN)).isEqualTo("좋아요")
        assertThat(thumbs.label(Locale.US)).isEqualTo("thumbs up")
    }

    @Test
    fun `최근 목록은 앞에 넣고 겹치면 앞으로 옮기며 최대 개수를 지킨다`() {
        val state = KEmojiPickerState(listOf("😀", "😀", "🍕"), maxRecent = 3, KEmojiSkinTone.Default, "")
        assertThat(state.recent).containsExactly("😀", "🍕").inOrder()
        state.record("🍕")
        state.record("🎉")
        state.record("❤️")
        assertThat(state.recent).containsExactly("❤️", "🎉", "🍕").inOrder()
        state.clearRecent()
        assertThat(state.recent).isEmpty()
    }

    @Test
    fun `보이는 분류는 앞에 놓인 마지막 머리글이다`() {
        val sections = emojiSections(listOf("😀"), "")
        assertThat(sections.headers.first()).isEqualTo(KEmojiCategory.Recent to 0)
        val people = sections.headers[1].second
        assertThat(visibleCategory(sections.headers, 1)).isEqualTo(KEmojiCategory.Recent)
        assertThat(visibleCategory(sections.headers, people + 3)).isEqualTo(KEmojiCategory.People)
        assertThat(emojiSections(emptyList(), "").headers.first().first).isEqualTo(KEmojiCategory.People)
        assertThat(emojiSections(emptyList(), "taco").headers).isEmpty()
    }

    @Test
    fun `이모지를 누르면 넘기고 최근 탭이 생긴다`() {
        val picked = mutableListOf<String>()
        val state = KEmojiPickerState(emptyList(), 32, KEmojiSkinTone.Default, "")
        compose.setContent { KEmojiPicker({ picked += it }, Modifier.width(360.dp).height(400.dp), state = state) }
        compose.onNodeWithContentDescription("Recently used").assertDoesNotExist()
        compose.onNodeWithContentDescription("Smileys and people").assertIsSelected()
        compose.onNodeWithContentDescription("grinning face").performClick()
        assertThat(picked).containsExactly("😀")
        assertThat(state.recent).containsExactly("😀")
        compose.onNodeWithContentDescription("Recently used").assertExists()
    }

    @Test
    fun `분류 탭을 누르면 그 분류로 옮긴다`() {
        compose.setContent { KEmojiPicker({}, Modifier.width(360.dp).height(400.dp)) }
        compose.onNodeWithContentDescription("Flags").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("chequered flag").assertIsDisplayed()
        compose.onNodeWithContentDescription("Flags").assertIsSelected()
    }

    @Test
    fun `검색하면 결과만 보이고 없으면 안내한다`() {
        compose.setContent { KEmojiPicker({}, Modifier.width(360.dp).height(400.dp)) }
        compose.onNode(hasSetTextAction()).performTextInput("pizza")
        compose.waitForIdle()
        compose.onNodeWithContentDescription("pizza").assertIsDisplayed()
        compose.onNodeWithContentDescription("grinning face").assertDoesNotExist()
        compose.onNode(hasSetTextAction()).performTextInput("zzzqqq")
        compose.waitForIdle()
        compose.onNodeWithContentDescription("pizza").assertDoesNotExist()
    }

    @Test
    fun `피부색 동작으로 고르면 그 색으로 넘기고 기본 피부색이 된다`() {
        val picked = mutableListOf<String>()
        val state = KEmojiPickerState(emptyList(), 32, KEmojiSkinTone.Default, "thumbs")
        compose.setContent { KEmojiPicker({ picked += it }, Modifier.width(360.dp).height(400.dp), state = state) }
        val actions = compose.onNodeWithContentDescription("thumbs up").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertThat(actions.map { it.label }).containsExactly("Choose skin tone")
        compose.runOnIdle { actions.single().action() }
        compose.onNodeWithContentDescription("thumbs up, Medium skin tone").performClick()
        compose.waitForIdle()
        assertThat(picked).containsExactly("👍🏽")
        assertThat(state.skinTone).isEqualTo(KEmojiSkinTone.Medium)
        compose.onNodeWithContentDescription("thumbs down").performClick()
        assertThat(picked.last()).isEqualTo("👎🏽")
    }
}

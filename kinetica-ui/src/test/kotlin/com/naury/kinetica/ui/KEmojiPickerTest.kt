package com.naury.kinetica.ui

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import java.util.Locale
import kotlinx.coroutines.runBlocking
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
        compose.onNodeWithContentDescription("Flags").performScrollTo().performClick()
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
        val config = compose.onNodeWithContentDescription("thumbs up").fetchSemanticsNode().config
        // 길게 누르기 동작 하나에 이름을 붙이고, 같은 일을 하는 사용자 정의 동작은 따로 두지 않는다.
        assertThat(config[SemanticsActions.OnLongClick].label).isEqualTo("Choose skin tone")
        assertThat(config.contains(SemanticsActions.CustomActions)).isFalse()
        compose.onNodeWithContentDescription("thumbs up").performSemanticsAction(SemanticsActions.OnLongClick)
        compose.onNodeWithContentDescription("thumbs up, Medium skin tone").performClick()
        compose.waitForIdle()
        assertThat(picked).containsExactly("👍🏽")
        assertThat(state.skinTone).isEqualTo(KEmojiSkinTone.Medium)
        compose.onNodeWithContentDescription("thumbs down").performClick()
        assertThat(picked.last()).isEqualTo("👎🏽")
    }

    @Test
    fun `좁은 화면에서도 분류 탭은 48dp를 지키고 보이는 분류 탭으로 탭 줄이 따라간다`() {
        val state = KEmojiPickerState(listOf("😀"), 32, KEmojiSkinTone.Default, "")
        compose.setContent { KEmojiPicker({}, Modifier.width(360.dp).height(400.dp), state = state) }
        listOf("Recently used", "Smileys and people", "Flags").forEach { label ->
            // 화면 밖 탭은 잘린 경계가 0이므로 배치된 크기를 본다.
            val width = compose.onNodeWithContentDescription(label).fetchSemanticsNode().size.width.toFloat()
            assertThat(with(compose.density) { width.toDp() }).isAtLeast(48.dp)
        }
        compose.onNodeWithContentDescription("Flags").assertIsNotDisplayed()
        val flags = emojiSections(state.recent, "").headers.first { it.first == KEmojiCategory.Flags }.second
        compose.runOnIdle { runBlocking { state.grid.scrollToItem(flags) } }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Flags").assertIsSelected().assertIsDisplayed()
    }

    @Test
    fun `피부색 판은 닫힐 때 애니메이션으로 사라지고 칸이 빠지면 대상을 비운다`() {
        val state = KEmojiPickerState(emptyList(), 32, KEmojiSkinTone.Default, "waving hand")
        compose.setContent { KEmojiPicker({}, Modifier.width(360.dp).height(400.dp), state = state) }
        compose.onNodeWithContentDescription("waving hand").performSemanticsAction(SemanticsActions.OnLongClick)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("waving hand, Dark skin tone").assertExists()
        compose.mainClock.autoAdvance = false
        compose.runOnIdle { state.toneTarget = null }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        // 닫히는 중에는 판이 아직 남아 있다.
        compose.onNodeWithContentDescription("waving hand, Dark skin tone").assertExists()
        compose.mainClock.advanceTimeBy(2_000)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithContentDescription("waving hand, Dark skin tone").assertDoesNotExist()

        // 판을 연 채 칸이 구성에서 빠지면 대상이 비워져, 칸이 돌아와도 판이 다시 뜨지 않는다.
        compose.onNodeWithContentDescription("waving hand").performSemanticsAction(SemanticsActions.OnLongClick)
        compose.waitForIdle()
        assertThat(state.toneTarget).isNotNull()
        compose.runOnIdle { state.query = "pizza" }
        compose.waitForIdle()
        assertThat(state.toneTarget).isNull()
        compose.runOnIdle { state.query = "waving hand" }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("waving hand").assertExists()
        compose.onNodeWithContentDescription("waving hand, Dark skin tone").assertDoesNotExist()
    }

    @Test
    fun `격자 스크롤 자리는 상태를 되살려도 남는다`() {
        val restore = StateRestorationTester(compose)
        lateinit var state: KEmojiPickerState
        restore.setContent {
            state = rememberKEmojiPickerState()
            KEmojiPicker({}, Modifier.width(360.dp).height(400.dp), state = state)
        }
        compose.runOnIdle { runBlocking { state.grid.scrollToItem(200) } }
        compose.waitForIdle()
        val index = state.grid.firstVisibleItemIndex
        restore.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertThat(state.grid.firstVisibleItemIndex).isEqualTo(index)
    }
}

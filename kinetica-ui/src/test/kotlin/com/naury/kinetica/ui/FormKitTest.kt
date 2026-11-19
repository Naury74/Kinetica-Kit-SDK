package com.naury.kinetica.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import java.util.Locale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FormKitTest {
    @get:Rule
    val compose = createComposeRule()

    private val messages = KFormMessages(
        required = "필수",
        minLength = "%1\$d자 이상",
        maxLength = "%1\$d자 이하",
        pattern = "형식",
        email = "이메일",
        number = "숫자",
        numberMin = "%1\$s 이상",
        numberMax = "%1\$s 이하",
        numberRange = "%1\$s~%2\$s",
        sameAs = "다름",
        phone = "전화",
    )

    private fun context(vararg values: Pair<String, String>) = object : KFormRuleContext {
        override val messages: KFormMessages = this@FormKitTest.messages
        override val locale: Locale = Locale.US
        override fun valueOf(name: String): String = values.toMap()[name] ?: ""
    }

    @Test
    fun `기본 규칙은 빈 값을 통과시키고 required만 빈 값을 막는다`() {
        val c = context()
        assertThat(KFormRules.required().validate("  ", c)).isEqualTo("필수")
        assertThat(KFormRules.required("직접").validate("", c)).isEqualTo("직접")
        assertThat(KFormRules.required().validate("a", c)).isNull()
        for (rule in listOf(KFormRules.minLength(3), KFormRules.email(), KFormRules.numberRange(1.0, 2.0), KFormRules.phone())) {
            assertThat(rule.validate("", c)).isNull()
        }
    }

    @Test
    fun `길이 규칙은 코드 포인트로 세고 문구에 길이를 넣는다`() {
        val c = context()
        assertThat(KFormRules.minLength(3).validate("ab", c)).isEqualTo("3자 이상")
        assertThat(KFormRules.minLength(3).validate("ab😀", c)).isNull()
        assertThat(KFormRules.maxLength(2).validate("😀😀", c)).isNull()
        assertThat(KFormRules.maxLength(2).validate("abc", c)).isEqualTo("2자 이하")
    }

    @Test
    fun `정규식과 이메일과 사용자 함수`() {
        val c = context()
        assertThat(KFormRules.pattern(Regex("[a-z]+")).validate("abc1", c)).isEqualTo("형식")
        assertThat(KFormRules.pattern(Regex("[a-z]+")).validate("abc", c)).isNull()
        listOf("a@b.co", "first.last+tag@mail.example.com", " me@kinetica.dev ").forEach {
            assertThat(KFormRules.email().validate(it, c)).isNull()
        }
        listOf("a@b", "a@@b.com", ".a@b.com", "a..b@c.com", "a@b.c", "a b@c.com").forEach {
            assertThat(KFormRules.email().validate(it, c)).isEqualTo("이메일")
        }
        val even = KFormRules.check("짝수만") { it.length % 2 == 0 }
        assertThat(even.validate("abc", c)).isEqualTo("짝수만")
        assertThat(even.validate("", c)).isNull()
    }

    @Test
    fun `숫자 범위는 한쪽 끝만 있어도 그쪽 문구를 쓴다`() {
        val c = context()
        assertThat(KFormRules.numberRange(14.0, 120.0).validate("abc", c)).isEqualTo("숫자")
        assertThat(KFormRules.numberRange(14.0, 120.0).validate("13", c)).isEqualTo("14~120")
        assertThat(KFormRules.numberRange(14.0, 120.0).validate("1,000", c)).isEqualTo("14~120")
        assertThat(KFormRules.numberRange(14.0, 120.0).validate("20.5", c)).isNull()
        assertThat(KFormRules.numberRange(min = 0.5).validate("0.25", c)).isEqualTo("0.5 이상")
        assertThat(KFormRules.numberRange(max = 10.0).validate("11", c)).isEqualTo("10 이하")
        assertThat(KFormRules.numberRange().validate("-3", c)).isNull()
    }

    @Test
    fun `같은 값 규칙은 다른 필드를 읽고 전화번호 규칙은 국제 형식을 읽는다`() {
        val c = context("password" to "secret1")
        assertThat(KFormRules.sameAs("password").validate("secret2", c)).isEqualTo("다름")
        assertThat(KFormRules.sameAs("password").validate("secret1", c)).isNull()
        assertThat(KFormRules.phone().validate("+82 10-1234-5678", c)).isNull()
        assertThat(KFormRules.phone().validate("+82 10-12", c)).isEqualTo("전화")
    }

    @Test
    fun `오류는 처음 떠난 뒤부터 입력마다 보인다`() {
        lateinit var form: KFormState
        compose.setContent {
            form = rememberKFormState {
                field("email", KFormRules.required(), KFormRules.email())
                field("name", KFormRules.required())
            }
            Column {
                KTextField(
                    form["email"],
                    { form["email"] = it },
                    "Email",
                    Modifier.testTag("email").kFormField(form, "email"),
                    error = form.errorOf("email"),
                )
                KTextField(
                    form["name"],
                    { form["name"] = it },
                    "Name",
                    Modifier.testTag("name").kFormField(form, "name"),
                    error = form.errorOf("name"),
                )
            }
        }
        val email = compose.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("email")))
        email.requestFocus()
        email.performTextInput("me@")
        compose.waitForIdle()
        assertThat(form.errorOf("email")).isNull()
        assertThat(form.currentErrorOf("email")).isEqualTo("Enter a valid email address")
        compose.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("name"))).requestFocus()
        compose.waitForIdle()
        assertThat(form.isTouched("email")).isTrue()
        compose.onNodeWithText("Enter a valid email address").assertExists()
        // 떠난 적 없는 이름 칸은 아직 조용하다.
        assertThat(form.errorOf("name")).isNull()
        compose.runOnIdle { form["email"] = "me@kinetica.dev" }
        compose.waitForIdle()
        compose.onNodeWithText("Enter a valid email address").assertDoesNotExist()
    }

    @Test
    fun `제출이 실패하면 모든 오류를 보이고 첫 오류 칸으로 포커스를 옮기고 항목 수를 알린다`() {
        lateinit var form: KFormState
        val submitted = mutableListOf<Map<String, String>>()
        compose.setContent {
            form = rememberKFormState {
                field("name", KFormRules.required(), initial = "Kim")
                field("email", KFormRules.required(), KFormRules.email())
                field("password", KFormRules.required(), KFormRules.minLength(8), saveValue = false)
            }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                KTextField(form["name"], { form["name"] = it }, "Name", Modifier.kFormField(form, "name"))
                Spacer(Modifier.height(2000.dp))
                KTextField(
                    form["email"],
                    { form["email"] = it },
                    "Email",
                    Modifier.testTag("email").kFormField(form, "email"),
                    error = form.errorOf("email"),
                )
                KPasswordField(
                    form["password"],
                    { form["password"] = it },
                    "Password",
                    Modifier.kFormField(form, "password"),
                    error = form.errorOf("password"),
                )
                KFormErrorSummary(form, Modifier.testTag("summary"))
            }
        }
        compose.runOnIdle { form.submit { submitted += it } }
        compose.waitForIdle()
        assertThat(submitted).isEmpty()
        assertThat(form.submitCount).isEqualTo(1)
        compose.onAllNodesWithText("This field is required").assertCountEquals(2)
        compose.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("email"))).assertIsFocused()
        compose.onNodeWithContentDescription("Fields to fix: 2")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Assertive))
        compose.runOnIdle {
            form["email"] = "me@kinetica.dev"
            form["password"] = "longenough"
        }
        compose.onNodeWithContentDescription("Fields to fix: 2").assertDoesNotExist()
        compose.runOnIdle { form.submit { submitted += it } }
        compose.waitForIdle()
        assertThat(submitted.single()).containsExactly("name", "Kim", "email", "me@kinetica.dev", "password", "longenough").inOrder()
    }

    @Test
    fun `비동기 규칙은 입력이 멈춘 뒤 검사하고 제출은 끝날 때까지 기다리며 두 번 눌러도 한 번만 넘긴다`() {
        lateinit var form: KFormState
        val calls = mutableListOf<String>()
        val gate = CompletableDeferred<Unit>()
        var submits = 0
        compose.setContent {
            form = rememberKFormState(asyncDelayMillis = 300) {
                field(
                    "nick",
                    KFormRules.required(),
                    async = KFormAsyncRule { value, _ ->
                        calls += value
                        gate.await()
                        if (value == "taken") "이미 쓰는 이름" else null
                    },
                )
            }
        }
        compose.mainClock.autoAdvance = false
        compose.runOnIdle {
            form["nick"] = "ta"
            form["nick"] = "taken"
        }
        compose.mainClock.advanceTimeBy(400)
        compose.runOnIdle { assertThat(form.isValidating("nick")).isTrue() }
        assertThat(calls).containsExactly("taken")
        compose.runOnIdle {
            form.submit { submits++ }
            form.submit { submits++ }
        }
        compose.mainClock.autoAdvance = true
        gate.complete(Unit)
        compose.waitForIdle()
        assertThat(submits).isEqualTo(0)
        assertThat(form.errorOf("nick")).isEqualTo("이미 쓰는 이름")
        assertThat(form.isValidating("nick")).isFalse()
        compose.runOnIdle { form["nick"] = "free" }
        compose.runOnIdle { form.submit { submits++ } }
        compose.waitForIdle()
        assertThat(submits).isEqualTo(1)
        assertThat(calls).containsExactly("taken", "free")
    }

    @Test
    fun `비동기 규칙이 예외를 던지면 제출을 막지 않는다`() {
        lateinit var form: KFormState
        var submits = 0
        compose.setContent {
            form = rememberKFormState {
                field("code", async = KFormAsyncRule { _, _ -> error("서버 꺼짐") }, initial = "A1")
            }
        }
        compose.runOnIdle { form.submit { submits++ } }
        compose.waitForIdle()
        assertThat(submits).isEqualTo(1)
    }

    @Test
    fun `회전 뒤에도 값과 건드림과 제출 횟수를 되살리고 저장하지 않을 값은 버린다`() {
        val restore = StateRestorationTester(compose)
        lateinit var form: KFormState
        restore.setContent {
            form = rememberKFormState(messages = KFormDefaults.messages { required = "채워 주세요" }) {
                field("email", KFormRules.required())
                field("password", KFormRules.required(), saveValue = false)
            }
        }
        compose.runOnIdle {
            form["email"] = "me@kinetica.dev"
            form["password"] = "secret"
            form.markTouched("email")
            form.submit {}
        }
        compose.waitForIdle()
        restore.emulateSavedInstanceStateRestore()
        compose.runOnIdle {
            assertThat(form["email"]).isEqualTo("me@kinetica.dev")
            assertThat(form["password"]).isEmpty()
            assertThat(form.isTouched("email")).isTrue()
            assertThat(form.submitCount).isEqualTo(1)
            // 제출한 적이 있으니 떠나지 않은 칸의 오류도 보이고, 덮어쓴 문구를 쓴다.
            assertThat(form.errorOf("password")).isEqualTo("채워 주세요")
            form.reset()
            assertThat(form["email"]).isEmpty()
            assertThat(form.errorOf("password")).isNull()
        }
    }

    @Test
    fun `기본 문구는 기기 언어를 따른다`() {
        lateinit var messages: KFormMessages
        compose.setContent { messages = KFormDefaults.messages() }
        compose.runOnIdle {
            assertThat(messages.required).isEqualTo("This field is required")
            assertThat(messages.minLength).contains("%1\$d")
        }
    }

    @Test
    fun `숫자 범위는 지수와 16진수와 꼬리 글자와 NaN과 무한을 숫자로 보지 않는다`() {
        val c = context()
        for (text in listOf("1e5", "12f", "12d", "0x1p3", "NaN", "Infinity", "-Infinity", "1_000", "--3", "+", ".")) {
            assertThat(KFormRules.numberRange().validate(text, c)).isEqualTo("숫자")
        }
        for (text in listOf("-3", "+2", "1,000.5", "0.25", ".5")) {
            assertThat(KFormRules.numberRange().validate(text, c)).isNull()
        }
        assertThat(parseNumber("1.234,5", Locale.GERMANY)).isEqualTo(1234.5)
        assertThat(parseNumber("1e5", Locale.GERMANY)).isNull()
    }

    @Test
    fun `문구는 블록에서 일부만 바꾸고 구성 밖에서도 만든다`() {
        val app = RuntimeEnvironment.getApplication()
        val base = KFormDefaults.messages(app)
        assertThat(base.required).isEqualTo("This field is required")
        val edited = KFormDefaults.messages(app) { email = "메일 확인" }
        assertThat(edited.email).isEqualTo("메일 확인")
        assertThat(edited.required).isEqualTo(base.required)
        val copied = messages.copy { phone = "번호" }
        assertThat(copied.phone).isEqualTo("번호")
        assertThat(copied.sameAs).isEqualTo("다름")
        assertThat(messages.phone).isEqualTo("전화")
    }

    @Test
    fun `수정자를 붙이지 않은 첫 오류 필드는 건너뛰고 붙인 필드로 포커스를 옮긴다`() {
        lateinit var form: KFormState
        compose.setContent {
            form = rememberKFormState {
                field("hidden", KFormRules.required())
                field("email", KFormRules.required())
            }
            KTextField(form["email"], { form["email"] = it }, "Email", Modifier.testTag("email").kFormField(form, "email"))
        }
        compose.runOnIdle { form.submit {} }
        compose.waitForIdle()
        compose.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("email"))).assertIsFocused()
    }

    @Test
    fun `비어 있는 선택 입력란은 비동기 규칙을 부르지 않고 폼을 막지 않는다`() {
        lateinit var form: KFormState
        val calls = mutableListOf<String>()
        var submits = 0
        compose.setContent {
            form = rememberKFormState {
                field(
                    "referral",
                    async = KFormAsyncRule { value, _ ->
                        calls += value
                        null
                    },
                )
            }
        }
        compose.runOnIdle {
            assertThat(form.isValid).isTrue()
            form["referral"] = "AB"
            form["referral"] = ""
        }
        compose.waitForIdle()
        compose.runOnIdle { form.submit { submits++ } }
        compose.waitForIdle()
        assertThat(submits).isEqualTo(1)
        assertThat(calls).isEmpty()
    }

    @Test
    fun `제출 검사 중에 값을 고치면 고친 값으로 다시 묻고 그 오류 칸으로 포커스를 옮긴다`() {
        lateinit var form: KFormState
        val calls = mutableListOf<String>()
        val gate = CompletableDeferred<Unit>()
        var submits = 0
        compose.setContent {
            form = rememberKFormState(asyncDelayMillis = 0) {
                field(
                    "nick",
                    KFormRules.required(),
                    async = KFormAsyncRule { value, _ ->
                        calls += value
                        if (value == "first") gate.await()
                        if (value == "taken") "이미 쓰는 이름" else null
                    },
                )
            }
            KTextField(form["nick"], { form["nick"] = it }, "Nick", Modifier.testTag("nick").kFormField(form, "nick"))
        }
        compose.mainClock.autoAdvance = false
        compose.runOnIdle {
            form["nick"] = "first"
            form.submit { submits++ }
        }
        compose.mainClock.advanceTimeBy(100)
        compose.runOnIdle { form["nick"] = "taken" }
        compose.mainClock.autoAdvance = true
        gate.complete(Unit)
        compose.waitForIdle()
        assertThat(submits).isEqualTo(0)
        assertThat(calls).contains("taken")
        assertThat(form.errorOf("nick")).isEqualTo("이미 쓰는 이름")
        assertThat(form.isSubmitting).isFalse()
        compose.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("nick"))).assertIsFocused()
    }

    @Test
    fun `초기화하면 진행 중인 검사와 제출을 취소하고 취소를 무시한 규칙의 결과도 버린다`() {
        lateinit var form: KFormState
        val gate = CompletableDeferred<Unit>()
        var submits = 0
        compose.setContent {
            form = rememberKFormState {
                field(
                    "nick",
                    async = KFormAsyncRule { _, _ ->
                        withContext(NonCancellable) { gate.await() }
                        "이미 쓰는 이름"
                    },
                    initial = "kim",
                )
            }
        }
        compose.runOnIdle { form.submit { submits++ } }
        compose.runOnIdle {
            assertThat(form.isSubmitting).isTrue()
            form.reset()
            assertThat(form.isSubmitting).isFalse()
        }
        gate.complete(Unit)
        compose.waitForIdle()
        assertThat(submits).isEqualTo(0)
        assertThat(form.isSubmitting).isFalse()
        assertThat(form.currentErrorOf("nick")).isNull()
    }

    @Test
    fun `회전 뒤에는 검사를 마친 값을 다시 묻지 않는다`() {
        val restore = StateRestorationTester(compose)
        lateinit var form: KFormState
        val calls = mutableListOf<String>()
        restore.setContent {
            form = rememberKFormState(asyncDelayMillis = 0) {
                field(
                    "nick",
                    async = KFormAsyncRule { value, _ ->
                        calls += value
                        if (value == "taken") "이미 쓰는 이름" else null
                    },
                )
            }
        }
        compose.runOnIdle { form["nick"] = "taken" }
        compose.waitForIdle()
        assertThat(calls).containsExactly("taken")
        restore.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertThat(calls).containsExactly("taken")
        compose.runOnIdle {
            assertThat(form.currentErrorOf("nick")).isEqualTo("이미 쓰는 이름")
            assertThat(form.isValidating("nick")).isFalse()
        }
    }
}

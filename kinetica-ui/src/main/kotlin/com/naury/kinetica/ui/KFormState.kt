package com.naury.kinetica.ui

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/** [rememberKFormState]의 필드 등록 블록 */
public interface KFormScope {
    /**
     * 필드 하나를 등록한다. 이름이 같은 필드를 다시 부르면 규칙만 바꾸고 값은 그대로 둔다.
     *
     * @param name 필드 이름. 폼 안에서 겹치지 않아야 한다. 오류 포커스 순서는 처음 등록한 순서다.
     * @param rules 동기 규칙. 앞에서부터 검사해 처음 나온 오류 하나만 보인다.
     * @param async 동기 규칙을 모두 통과한 값에만 부르는 비동기 규칙. null이면 없다.
     * @param initial 처음 값. 저장된 값이 있으면 무시한다.
     * @param saveValue false면 화면 회전이나 프로세스 종료 때 값을 저장하지 않는다. 비밀번호처럼 기기에 남기면 안 되는 값에 쓴다.
     */
    public fun field(name: String, vararg rules: KFormRule, async: KFormAsyncRule? = null, initial: String = "", saveValue: Boolean = true)
}

/**
 * 폼 입력 검증 상태. [rememberKFormState]로 만든다.
 *
 * 필드마다 값, 건드림 여부, 오류를 들고 있다. 오류는 사용자가 그 입력란을 처음 떠난 뒤(포커스를 잃은 뒤)부터 입력할 때마다 바뀌어 보이고,
 * [submit]이나 [validate]를 부른 뒤에는 모든 필드의 오류가 보인다. 그래서 처음 입력하는 동안에는 빨간 글이 나오지 않는다.
 *
 * 입력란과 잇는 방법은 둘이다. 값과 오류는 기존 컴포넌트의 `value`, `onValueChange`, `error`에 넘기고,
 * 떠남 추적과 첫 오류로 이동은 [Modifier.kFormField]로 붙인다.
 *
 * ```kotlin
 * val form = rememberKFormState {
 *     field("email", KFormRules.required(), KFormRules.email())
 *     field("password", KFormRules.required(), KFormRules.minLength(8), saveValue = false)
 * }
 * KTextField(form["email"], { form["email"] = it }, "이메일", Modifier.kFormField(form, "email"), error = form.errorOf("email"))
 * KButton("가입", onClick = { form.submit { values -> signUp(values) } }, loading = form.isSubmitting)
 * ```
 */
@Stable
public class KFormState internal constructor(
    private val scope: CoroutineScope,
    private val restored: Map<String, String>,
    private val restoredTouched: Set<String>,
    restoredSubmits: Int,
    private val restoredChecks: Map<String, String?> = emptyMap(),
) {
    private val fields = LinkedHashMap<String, FormField>()
    private val initialChecks = LinkedHashSet<String>()
    private var submitJob: Job? = null
    internal var messages: KFormMessages? = null
    internal var locale: Locale = Locale.getDefault()
    internal var asyncDelayMillis: Long = KFormDefaults.AsyncDelayMillis
    private var showAll by mutableStateOf(restoredSubmits > 0)
    private val context = object : KFormRuleContext {
        override val messages: KFormMessages get() = checkNotNull(this@KFormState.messages) { "rememberKFormState 밖에서 만든 폼입니다." }
        override val locale: Locale get() = this@KFormState.locale
        override fun valueOf(name: String): String = this@KFormState[name]
    }

    /** [submit]을 부른 횟수. 저장했다가 되살린다. */
    public var submitCount: Int by mutableIntStateOf(restoredSubmits)
        private set

    /** [submit]이 검사하는 동안 true. 이때 다시 [submit]을 불러도 무시한다. */
    public var isSubmitting: Boolean by mutableStateOf(false)
        private set

    /** 등록한 필드 이름. 등록한 순서다. */
    public val fieldNames: List<String> get() = fields.keys.toList()

    /** 모든 필드의 지금 값. 등록한 순서다. */
    public val values: Map<String, String> get() = fields.mapValues { it.value.value }

    /** 모든 필드가 동기 규칙을 통과하고, 비동기 규칙이 있는 필드는 지금 값으로 검사를 마쳐 통과했으면 true */
    public val isValid: Boolean get() = fields.values.all { it.error(context) == null && it.settled }

    /** 지금 값으로 오류가 있는 필드 수. 보이는지와 상관없이 센다. */
    public val errorCount: Int get() = fields.values.count { it.error(context) != null }

    /** [name] 필드 값. 등록하지 않은 이름이면 빈 문자열이다. */
    public operator fun get(name: String): String = fields[name]?.value ?: ""

    /** [name] 필드 값을 바꾸고, 비동기 규칙이 있으면 입력이 멈춘 뒤 검사를 예약한다. 등록하지 않은 이름이면 규칙 없는 필드로 등록한다. */
    public operator fun set(name: String, value: String) {
        val field = fieldFor(name)
        if (field.value == value) return
        field.value = value
        field.schedule(scope, asyncDelayMillis, context)
    }

    /** 보여 줄 오류 문구. 아직 떠나지 않았고 제출도 하지 않은 필드면 null이다. 입력란의 `error`에 그대로 넘긴다. */
    public fun errorOf(name: String): String? {
        val field = fields[name] ?: return null
        return if (field.touched || showAll) field.error(context) else null
    }

    /** 보이는지와 상관없이 지금 값의 오류 문구. 버튼을 미리 흐리게 하는 데 쓴다. */
    public fun currentErrorOf(name: String): String? = fields[name]?.error(context)

    /** 사용자가 그 입력란을 한 번이라도 떠났으면 true */
    public fun isTouched(name: String): Boolean = fields[name]?.touched == true

    /** 비동기 규칙이 지금 값을 검사하는 중이면 true. 입력란에 '확인 중'을 보일 때 쓴다. */
    public fun isValidating(name: String): Boolean = fields[name]?.validating == true

    /** [name] 필드를 떠난 것으로 표시해 오류가 보이게 한다. 키패드처럼 포커스를 받지 않는 입력에서 값을 고른 뒤 부른다. */
    public fun markTouched(name: String) {
        fieldFor(name).touched = true
    }

    /** 모든 값을 처음 값으로 되돌리고 건드림 표시, 비동기 결과, 제출 횟수를 지운다. 진행 중인 검사와 제출도 취소한다. */
    public fun reset() {
        submitJob?.cancel()
        submitJob = null
        isSubmitting = false
        initialChecks.clear()
        fields.values.forEach { field ->
            field.cancelAsync()
            field.value = field.initial
            field.touched = false
            field.hadFocus = false
            field.asyncChecked = null
            field.asyncError = null
        }
        showAll = false
        submitCount = 0
    }

    /**
     * 모든 필드의 오류를 보이게 하고, 지금 값으로 검사하지 않은 비동기 규칙을 끝날 때까지 기다린 뒤 결과를 돌려준다.
     * 기다리는 동안 값이 바뀌면 바뀐 값으로 다시 검사한다. 빈 값은 비동기 규칙에 넘기지 않는다. 포커스는 옮기지 않는다.
     */
    public suspend fun validate(): Boolean {
        showAll = true
        do {
            val pending = fields.values.filter { it.async != null && !it.settled && it.error(context) == null }
            val asked = pending.map { it.value }
            for (field in pending) field.async?.let { field.settle(scope, it, context) }
            // 검사하는 동안 사용자가 고친 값은 결과가 버려지므로, 그 값으로 한 번 더 돈다.
            val changed = pending.zip(asked).any { (field, value) -> field.value != value }
        } while (changed)
        return isValid
    }

    /**
     * 제출한다. [validate]가 통과하면 [onValid]에 모든 값을 넘기고, 아니면 등록 순서로 첫 오류 필드를 화면에 보이게 스크롤하고 포커스를 옮긴다.
     * 그 입력란의 오류 문구는 TalkBack이 바로 읽고, [KFormErrorSummary]를 두었으면 고칠 항목 수도 알린다.
     * 검사하는 동안([isSubmitting]) 다시 부르면 무시하므로 버튼을 여러 번 눌러도 한 번만 넘긴다.
     */
    public fun submit(onValid: (Map<String, String>) -> Unit) {
        if (isSubmitting) return
        isSubmitting = true
        submitCount++
        val mine = scope.launch(start = CoroutineStart.LAZY) {
            try {
                if (validate()) onValid(values) else focusFirstError()
            } finally {
                // reset() 뒤 새 제출이 시작됐으면 취소된 옛 제출이 그 표시를 끄지 않게 한다.
                if (submitJob === coroutineContext[Job]) isSubmitting = false
            }
        }
        submitJob = mine
        mine.start()
    }

    /**
     * 등록 순서로 첫 오류 필드를 화면에 보이게 스크롤하고 포커스를 준다. [Modifier.kFormField]를 붙이지 않은 필드는 건너뛴다.
     *
     * @return 옮겨 간 필드 이름. 오류가 없거나 붙은 입력란이 없으면 null
     */
    public suspend fun focusFirstError(): String? {
        for (field in fields.values.toList()) {
            if (field.error(context) == null) continue
            // 수정자를 붙이지 않은 필드는 요청할 대상이 없어 false가 돌아오므로(옛 판은 예외) 다음 필드로 넘어간다.
            if (runCatching { field.focus.requestFocus() }.getOrDefault(false)) {
                field.bring.bringIntoView()
                return field.name
            }
        }
        return null
    }

    internal fun fieldFor(name: String, initial: String = ""): FormField = fields.getOrPut(name) {
        FormField(name, restored[name] ?: initial).also { field ->
            field.touched = name in restoredTouched
            // 되살린 값을 이미 검사했으면 그 결과를 써서 서버에 다시 묻지 않는다.
            if (name in restoredChecks && restored[name] != null) {
                field.asyncChecked = field.value
                field.asyncError = restoredChecks[name]
            }
        }
    }

    internal fun register(name: String, rules: List<KFormRule>, async: KFormAsyncRule?, initial: String, saveValue: Boolean) {
        val isNew = name !in fields
        val field = fieldFor(name, initial)
        field.initial = initial
        field.rules = rules
        field.async = async
        field.saveValue = saveValue
        if (isNew && async != null && !field.settled) initialChecks += name
    }

    /** 구성 중에 새로 등록한, 처음 값이 있는 비동기 필드를 검사한다. 구성 중에는 작업을 띄우지 않으려고 구성이 끝난 뒤 부른다. */
    internal fun runInitialChecks() {
        if (initialChecks.isEmpty()) return
        val names = initialChecks.toList()
        initialChecks.clear()
        for (name in names) {
            val field = fields[name] ?: continue
            if (!field.settled && field.job == null) field.schedule(scope, asyncDelayMillis, context)
        }
    }

    internal companion object {
        fun saver(scope: CoroutineScope): Saver<KFormState, Any> = listSaver(
            save = { state ->
                val kept = state.fields.values.filter { it.saveValue }
                val checked = kept.filter { it.async != null && it.asyncChecked == it.value && it.value.isNotBlank() }
                listOf(
                    ArrayList(kept.map { it.name }),
                    ArrayList(kept.map { it.value }),
                    ArrayList(state.fields.values.filter { it.touched }.map { it.name }),
                    state.submitCount,
                    ArrayList(checked.map { it.name }),
                    ArrayList(checked.map { it.asyncError }),
                )
            },
            restore = { list ->
                @Suppress("UNCHECKED_CAST")
                val names = list[0] as List<String>

                @Suppress("UNCHECKED_CAST")
                val values = list[1] as List<String>

                @Suppress("UNCHECKED_CAST")
                val touched = list[2] as List<String>

                @Suppress("UNCHECKED_CAST")
                val checkedNames = list[SAVED_CHECKED] as List<String>

                @Suppress("UNCHECKED_CAST")
                val checkedErrors = list[SAVED_CHECK_ERRORS] as List<String?>
                KFormState(
                    scope,
                    names.zip(values).toMap(),
                    touched.toSet(),
                    list[SAVED_SUBMITS] as Int,
                    checkedNames.zip(checkedErrors).toMap(),
                )
            },
        )
    }
}

/** 필드 하나의 상태. 값과 표시 여부는 스냅샷 상태라 읽는 쪽이 다시 그려진다. */
@Stable
internal class FormField(val name: String, initialValue: String) {
    var value by mutableStateOf(initialValue)
    var touched by mutableStateOf(false)
    var validating by mutableStateOf(false)
    var asyncChecked by mutableStateOf<String?>(null)
    var asyncError by mutableStateOf<String?>(null)

    // 규칙은 구성마다 새 람다로 들어오므로 상태로 두면 매번 다시 구성하게 된다.
    var rules: List<KFormRule> = emptyList()
    var async: KFormAsyncRule? = null
    var initial: String = ""
    var saveValue: Boolean = true
    var hadFocus: Boolean = false
    var job: Job? = null
    var jobValue: String? = null
    var generation: Int = 0
    val focus = FocusRequester()
    val bring = BringIntoViewRequester()

    fun cancelAsync() {
        job?.cancel()
        job = null
        generation++
        validating = false
    }

    /** 동기 규칙의 첫 오류, 없으면 지금 값으로 마친 비동기 검사의 오류 */
    fun error(context: KFormRuleContext): String? {
        for (rule in rules) {
            rule.validate(value, context)?.let { return it }
        }
        return if (async != null && asyncChecked == value && value.isNotBlank()) asyncError else null
    }

    /** 비동기 규칙이 없거나, 값이 비었거나, 지금 값으로 검사를 마쳤으면 true. 빈 선택 입력란이 폼을 막지 않게 빈 값은 묻지 않는다. */
    val settled: Boolean get() = async == null || value.isBlank() || asyncChecked == value

    /** 입력이 [delayMillis] 동안 멈추면 비동기 검사를 한다. 빈 값과 동기 규칙에 걸리는 값은 검사하지 않는다. */
    fun schedule(scope: CoroutineScope, delayMillis: Long, context: KFormRuleContext) {
        cancelAsync()
        val rule = async ?: return
        if (value.isBlank() || rules.any { it.validate(value, context) != null }) return
        val checking = value
        jobValue = checking
        job = scope.launch {
            delay(delayMillis)
            check(rule, checking, context)
        }
    }

    /**
     * 지금 값을 이미 묻는 중이면 끝날 때까지 기다리고, 입력 멈춤을 기다리는 중이면 바로 검사한다. 같은 값을 두 번 묻지 않는다.
     * 검사는 [job]으로 띄워, 값이 바뀌거나 [KFormState.reset]이 [cancelAsync]를 부르면 함께 취소된다.
     */
    suspend fun settle(scope: CoroutineScope, rule: KFormAsyncRule, context: KFormRuleContext) {
        val asking = job?.takeIf { it.isActive && validating }
        if (asking != null && jobValue == value) asking.join()
        if (settled) return
        cancelAsync()
        val checking = value
        jobValue = checking
        val mine = scope.launch { check(rule, checking, context) }
        job = mine
        mine.join()
    }

    /** [checking] 값을 검사해 결과를 남긴다. 그 사이 값이 바뀌었으면 결과를 버린다. */
    suspend fun check(rule: KFormAsyncRule, checking: String, context: KFormRuleContext) {
        val mine = ++generation
        validating = true
        try {
            val result = runCatching { rule.validate(checking, context) }
            result.exceptionOrNull()?.let { if (it is CancellationException) throw it }
            // 취소를 무시한 규칙이 끝까지 가도, 취소된 검사의 결과는 남기지 않는다.
            currentCoroutineContext().ensureActive()
            if (value == checking) {
                asyncError = result.getOrNull()
                asyncChecked = checking
            }
        } finally {
            if (generation == mine) validating = false
        }
    }

    fun onFocus(hasFocus: Boolean) {
        if (hasFocus) {
            hadFocus = true
        } else if (hadFocus) {
            touched = true
        }
    }
}

private const val SAVED_SUBMITS = 3
private const val SAVED_CHECKED = 4
private const val SAVED_CHECK_ERRORS = 5

/**
 * 입력 검증 상태를 만들고 화면 회전과 프로세스 종료 뒤에도 값, 건드림 여부, 제출 횟수, 저장한 값의 비동기 검사 결과를 되살린다.
 * [fields]는 구성마다 다시 불러 규칙을 바꾸므로, 규칙 안에서 바뀌는 바깥 값을 읽어도 된다. 값은 바뀌지 않는다.
 *
 * @param messages 규칙이 문구를 따로 받지 않았을 때 쓰는 오류 문구. 일부만 바꾸려면 `KFormDefaults.messages { required = "…" }`.
 * @param asyncDelayMillis 입력이 멈춘 뒤 비동기 규칙을 부르기까지 기다리는 시간(밀리초). 0 이상이어야 하고, 음수면 0으로 본다.
 * @param fields 필드 등록. [KFormScope.field]를 부른다.
 */
@Composable
public fun rememberKFormState(
    messages: KFormMessages = KFormDefaults.messages(),
    asyncDelayMillis: Long = KFormDefaults.AsyncDelayMillis,
    fields: KFormScope.() -> Unit,
): KFormState {
    val scope = rememberCoroutineScope()
    val state = rememberSaveable(saver = KFormState.saver(scope)) { KFormState(scope, emptyMap(), emptySet(), 0) }
    state.messages = messages
    state.locale = LocalConfiguration.current.locales.get(0) ?: Locale.ROOT
    state.asyncDelayMillis = asyncDelayMillis.coerceAtLeast(0L)
    val registrar = object : KFormScope {
        override fun field(name: String, vararg rules: KFormRule, async: KFormAsyncRule?, initial: String, saveValue: Boolean) {
            state.register(name, rules.toList(), async, initial, saveValue)
        }
    }
    registrar.fields()
    SideEffect { state.runInitialChecks() }
    return state
}

/**
 * 입력란을 [form]의 [name] 필드와 잇는다. 포커스를 잃으면 떠난 것으로 표시해 오류가 보이기 시작하고,
 * 제출이 실패하면 이 입력란이 첫 오류일 때 화면에 보이게 스크롤하고 포커스를 받는다.
 *
 * 입력란 자체나 입력란을 감싼 묶음 어디에 붙여도 된다. 안쪽 입력란의 포커스를 따라간다.
 * [KPasswordField], [KTagInput]처럼 `fieldModifier`가 따로 있는 컴포넌트는 바깥 묶음인 `modifier`에 붙여야 오류 문구까지 보이게 스크롤한다.
 */
public fun Modifier.kFormField(form: KFormState, name: String): Modifier {
    val field = form.fieldFor(name)
    return this
        .bringIntoViewRequester(field.bring)
        .focusRequester(field.focus)
        .onFocusChanged { field.onFocus(it.hasFocus) }
}

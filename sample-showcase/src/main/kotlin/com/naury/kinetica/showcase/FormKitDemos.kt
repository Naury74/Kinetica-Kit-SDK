package com.naury.kinetica.showcase

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.naury.kinetica.ui.KButton
import com.naury.kinetica.ui.KButtonSize
import com.naury.kinetica.ui.KFormAsyncRule
import com.naury.kinetica.ui.KFormErrorSummary
import com.naury.kinetica.ui.KFormRules
import com.naury.kinetica.ui.KFormState
import com.naury.kinetica.ui.KListItem
import com.naury.kinetica.ui.KListLeading
import com.naury.kinetica.ui.KLoadMoreStatus
import com.naury.kinetica.ui.KPasswordField
import com.naury.kinetica.ui.KPhoneInput
import com.naury.kinetica.ui.KPhoneNumber
import com.naury.kinetica.ui.KSkeletonListItem
import com.naury.kinetica.ui.KSwitch
import com.naury.kinetica.ui.KTextField
import com.naury.kinetica.ui.KVariant
import com.naury.kinetica.ui.LocalKineticaContentColor
import com.naury.kinetica.ui.kFormField
import com.naury.kinetica.ui.kLoadMoreFooter
import com.naury.kinetica.ui.rememberKFormState
import com.naury.kinetica.ui.rememberKLoadMoreState
import kotlinx.coroutines.delay

private const val DEMO_SOURCE = "FormKitDemos.kt"

/** 폼 묶음: 입력 검증을 붙인 가입 폼, 국가를 고르는 전화번호 입력, 끝에서 다음 쪽을 부르는 목록. */
internal fun LazyListScope.formKitDemos() {
    item { SignUpCard() }
    item { PhoneCard() }
    item { LoadMoreCard() }
}

@Composable
private fun SignUpCard() {
    val form = rememberKFormState {
        field("name", KFormRules.required(), KFormRules.maxLength(NAME_MAX))
        field("email", KFormRules.required(), KFormRules.email(), async = TakenEmail)
        field("password", KFormRules.required(), KFormRules.minLength(PASSWORD_MIN), saveValue = false)
        field("confirm", KFormRules.required(), KFormRules.sameAs("password", "비밀번호가 서로 다릅니다"), saveValue = false)
        field("age", KFormRules.numberRange(min = AGE_MIN, max = AGE_MAX))
        field("phone", KFormRules.required(), KFormRules.phone())
    }
    var phone by rememberSaveable(stateSaver = KPhoneNumber.Saver) { mutableStateOf(KPhoneNumber.empty()) }
    var joined by rememberSaveable { mutableStateOf<String?>(null) }
    DemoCard(
        DEMO_SOURCE,
        "가입 폼 검증",
        "입력란을 처음 떠난 뒤부터 오류가 보이고, 가입을 누르면 첫 오류 칸으로 스크롤해 포커스를 옮깁니다. " +
            "이메일은 taken@kinetica.dev를 넣으면 서버 확인에서 걸립니다.",
    ) {
        FormText(form, "name", "이름")
        FormText(form, "email", "이메일", KeyboardType.Email, supporting = if (form.isValidating("email")) "확인 중…" else null)
        KPasswordField(
            form["password"],
            { form["password"] = it },
            "비밀번호",
            Modifier.fillMaxWidth().kFormField(form, "password"),
            error = form.errorOf("password"),
            imeAction = ImeAction.Next,
        )
        KPasswordField(
            form["confirm"],
            { form["confirm"] = it },
            "비밀번호 확인",
            Modifier.fillMaxWidth().kFormField(form, "confirm"),
            showStrength = false,
            newPassword = true,
            error = form.errorOf("confirm"),
            imeAction = ImeAction.Next,
        )
        FormText(form, "age", "나이(선택)", KeyboardType.Number)
        KPhoneInput(
            phone,
            {
                phone = it
                form["phone"] = it.e164
            },
            Modifier.fillMaxWidth().kFormField(form, "phone"),
            error = form.errorOf("phone"),
        )
        KFormErrorSummary(form)
        KButton(
            "가입하기",
            onClick = { form.submit { values -> joined = values["email"] } },
            loading = form.isSubmitting,
            fullWidth = true,
        )
        joined?.let { Note("$it 계정으로 가입했습니다.") }
    }
}

@Composable
private fun FormText(form: KFormState, name: String, label: String, type: KeyboardType = KeyboardType.Text, supporting: String? = null) {
    KTextField(
        form[name],
        { form[name] = it },
        label,
        Modifier.fillMaxWidth().kFormField(form, name),
        error = form.errorOf(name),
        keyboardOptions = KeyboardOptions(keyboardType = type, imeAction = ImeAction.Next),
        supportingText = supporting,
    )
}

/** 서버에 이미 있는 이메일인지 묻는 흉내. 0.6초 걸린다. */
private val TakenEmail = KFormAsyncRule { value, _ ->
    delay(CHECK_MS)
    if (value.trim().equals("taken@kinetica.dev", ignoreCase = true)) "이미 가입한 이메일입니다" else null
}

@Composable
private fun PhoneCard() {
    var phone by rememberSaveable(stateSaver = KPhoneNumber.Saver) { mutableStateOf(KPhoneNumber.parse("+82 10-1234-5678")) }
    DemoCard(
        DEMO_SOURCE,
        "전화번호 입력",
        "국기를 누르면 국가를 검색해 고릅니다. 나라마다 자리 묶음이 다르고, +1 415 555 0100처럼 국제 형식을 붙여 넣으면 국가가 함께 바뀝니다.",
    ) {
        KPhoneInput(phone, { phone = it }, Modifier.fillMaxWidth())
        Note("E.164: ${phone.e164.ifEmpty { "-" }}")
        Note("국제 서식: ${phone.international.ifEmpty { "-" }}")
        Note(if (phone.isPossible) "자릿수가 맞습니다" else "자릿수를 확인하세요")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (sample in PHONE_SAMPLES) {
                KButton(sample, { phone = KPhoneNumber.parse(sample, phone.country) }, variant = KVariant.Tonal, size = KButtonSize.Small)
            }
        }
    }
}

@Composable
private fun LoadMoreCard() {
    val rows = remember { mutableStateListOf<Int>() }
    var failOnce by rememberSaveable { mutableStateOf(true) }
    var pages by remember { mutableIntStateOf(0) }
    val list = rememberLazyListState()
    val more = rememberKLoadMoreState(list, threshold = 4) {
        delay(PAGE_MS)
        if (failOnce && pages == 2) {
            failOnce = false
            error("연결이 끊겼습니다")
        }
        val start = rows.size
        rows.addAll(start until start + PAGE_SIZE)
        pages++
        pages < PAGE_COUNT
    }
    DemoCard(
        DEMO_SOURCE,
        "목록 끝 자동 불러오기",
        "끝에서 네 줄이 남으면 다음 쪽을 부르고, 실패하면 다시 시도 버튼을, 다 불렀으면 끝 문구를 보입니다. 세 번째 쪽은 한 번 실패합니다.",
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Label("세 번째 쪽 실패 시험", ROW_TEXT, modifier = Modifier.weight(1f))
            KSwitch(failOnce, { failOnce = it })
        }
        LazyColumn(Modifier.fillMaxWidth().height(LIST_HEIGHT.dp), state = list) {
            items(rows, key = { it }) { index ->
                KListItem(
                    "주문 ${index + 1}",
                    supporting = "${index % ITEM_KINDS + 1}개 상품",
                    leading = KListLeading.Avatar("${index % AVATAR_KINDS + 1}"),
                )
            }
            kLoadMoreFooter(more, loading = { KSkeletonListItem() })
        }
        val status = when (more.status) {
            KLoadMoreStatus.Idle -> "대기"
            KLoadMoreStatus.Loading -> "불러오는 중"
            KLoadMoreStatus.Error -> "실패"
            KLoadMoreStatus.EndReached -> "끝"
        }
        Note("불러온 행 ${rows.size}개, $status")
    }
}

/** 설명 글보다 흐린 작은 글 */
@Composable
private fun Note(text: String) {
    Label(text, NOTE_TEXT, FontWeight.Normal, color = LocalKineticaContentColor.current.copy(alpha = NOTE_ALPHA))
}

private val PHONE_SAMPLES = listOf("+1 415 555 0100", "+44 7700 900123", "+81 90-1234-5678")
private const val NAME_MAX = 20
private const val PASSWORD_MIN = 8
private const val AGE_MIN = 14.0
private const val AGE_MAX = 120.0
private const val CHECK_MS = 600L
private const val PAGE_MS = 700L
private const val PAGE_SIZE = 12
private const val PAGE_COUNT = 5
private const val LIST_HEIGHT = 360
private const val NOTE_TEXT = 13
private const val ITEM_KINDS = 7
private const val AVATAR_KINDS = 9
private const val NOTE_ALPHA = 0.6f
private const val ROW_TEXT = 15

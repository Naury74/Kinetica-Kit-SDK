// 복사해서 시작하는 로그인 화면. 이 파일 하나만 앱에 옮기고 패키지 이름만 바꾸면 빌드된다.
// 필요한 것: com.naurylab:kinetica-ui 의존성과 화면 루트의 KineticaTheme.
@file:Suppress("MagicNumber")

package com.naury.kinetica.showcase.starter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.naury.kinetica.ui.KButton
import com.naury.kinetica.ui.KCheckbox
import com.naury.kinetica.ui.KPasswordField
import com.naury.kinetica.ui.KTextField
import com.naury.kinetica.ui.KToastHost
import com.naury.kinetica.ui.KTopAppBar
import com.naury.kinetica.ui.KVariant
import com.naury.kinetica.ui.KineticaScaffold
import com.naury.kinetica.ui.KineticaTheme
import com.naury.kinetica.ui.LocalKineticaContentColor
import com.naury.kinetica.ui.kReadableWidth
import com.naury.kinetica.ui.rememberKToastState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 이메일과 비밀번호로 로그인하는 화면. 로그인을 한 번 누른 뒤부터 입력 오류를 입력란 아래에 보여 주고, 로그인하는 동안 버튼에 로딩 표시를 띄운다.
 * [onSignIn]에 실제 인증을 넣는다. 여기서는 1초 기다린 뒤 성공으로 친다.
 */
@Composable
internal fun LoginStarter(onBack: () -> Unit, onSignIn: (email: String) -> Unit = {}) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var keepSignedIn by rememberSaveable { mutableStateOf(true) }
    var tried by rememberSaveable { mutableStateOf(false) }
    var loading by rememberSaveable { mutableStateOf(false) }
    val toast = rememberKToastState()
    val scope = rememberCoroutineScope()
    // 처음부터 빨간 글자가 뜨면 입력하기도 전에 틀린 것처럼 보이므로, 한 번 눌러 본 뒤부터 오류를 보여 준다.
    val emailError = if (tried && !email.matches(EMAIL)) "이메일 형식이 아니에요" else null
    val passwordError = if (tried && password.length < MIN_PASSWORD) "${MIN_PASSWORD}자 이상 입력하세요" else null
    val submit: () -> Unit = {
        tried = true
        if (email.matches(EMAIL) && password.length >= MIN_PASSWORD && !loading) {
            loading = true
            scope.launch {
                delay(1_000)
                loading = false
                toast.show("로그인했어요")
                onSignIn(email)
            }
        }
    }
    val ink = LocalKineticaContentColor.current
    KineticaScaffold(topBar = { KTopAppBar("로그인", onBack = onBack) }) { padding ->
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(padding)
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 24.dp)
                    .kReadableWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                BasicText("다시 오셨네요", style = KineticaTheme.typography.titleLarge.copy(color = ink))
                BasicText("가입한 이메일로 로그인하세요.", style = KineticaTheme.typography.body.copy(color = ink.copy(alpha = 0.7f)))
                Spacer(Modifier.height(8.dp))
                CredentialFields(email, { email = it.trim() }, emailError, password, { password = it }, passwordError)
                CheckRow("로그인 상태 유지", keepSignedIn) { keepSignedIn = it }
                KButton("로그인", submit, loading = loading, fullWidth = true)
                KButton(
                    "비밀번호를 잊었어요",
                    { scope.launch { toast.show("재설정 메일을 보냈어요") } },
                    variant = KVariant.Text,
                    fullWidth = true,
                )
            }
            KToastHost(toast)
        }
    }
}

/** 이메일과 비밀번호 입력란. 이메일에서 다음을 누르면 비밀번호로 넘어간다. */
@Composable
private fun CredentialFields(
    email: String,
    onEmailChange: (String) -> Unit,
    emailError: String?,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordError: String?,
) {
    KTextField(
        email,
        onEmailChange,
        "이메일",
        Modifier.fillMaxWidth(),
        error = emailError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
    )
    KPasswordField(password, onPasswordChange, "비밀번호", Modifier.fillMaxWidth(), showStrength = false, error = passwordError)
}

/** 글자까지 눌러지는 체크 줄. 줄 전체를 체크박스 하나로 묶어 TalkBack이 이름과 상태를 함께 읽는다. */
@Composable
private fun CheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        KCheckbox(checked, onCheckedChange = null)
        BasicText(label, style = KineticaTheme.typography.body.copy(color = LocalKineticaContentColor.current))
    }
}

private val EMAIL = Regex("""[^@\s]+@[^@\s]+\.[^@\s]+""")
private const val MIN_PASSWORD = 8

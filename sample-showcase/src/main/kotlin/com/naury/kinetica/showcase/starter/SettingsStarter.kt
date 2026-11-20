// 복사해서 시작하는 설정 화면. 이 파일 하나만 앱에 옮기고 패키지 이름만 바꾸면 빌드된다.
// 필요한 것: com.naurylab:kinetica-ui 의존성과 화면 루트의 KineticaTheme.
@file:Suppress("MagicNumber")

package com.naury.kinetica.showcase.starter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.naury.kinetica.ui.KAlertDialog
import com.naury.kinetica.ui.KDialogAction
import com.naury.kinetica.ui.KDialogActionStyle
import com.naury.kinetica.ui.KIcons
import com.naury.kinetica.ui.KListItem
import com.naury.kinetica.ui.KListLeading
import com.naury.kinetica.ui.KListSection
import com.naury.kinetica.ui.KListTrailing
import com.naury.kinetica.ui.KSegmentedControl
import com.naury.kinetica.ui.KSwitchRow
import com.naury.kinetica.ui.KTopAppBar
import com.naury.kinetica.ui.KineticaScaffold
import com.naury.kinetica.ui.kReadableWidth

/**
 * 묶음 목록으로 된 설정 화면. 스위치, 값이 보이는 행, 세그먼트, 확인을 받는 위험 동작을 한 화면에 담았다.
 * 값은 [rememberSaveable]에 두었으니 앱에서는 DataStore나 ViewModel 상태로 바꾼다.
 */
@Composable
internal fun SettingsStarter(onBack: () -> Unit) {
    var push by rememberSaveable { mutableStateOf(true) }
    var marketing by rememberSaveable { mutableStateOf(false) }
    var theme by rememberSaveable { mutableIntStateOf(0) }
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    KineticaScaffold(topBar = { KTopAppBar("설정", onBack = onBack) }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().kReadableWidth(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                KListSection(header = "계정") {
                    item { KListItem("김민지", supporting = "minji@example.com", leading = KListLeading.Avatar("민지"), onClick = {}) }
                    item {
                        KListItem("비밀번호 바꾸기", leading = KListLeading.Icon(KIcons.Lock), trailing = KListTrailing.Disclosure(), onClick = {})
                    }
                }
            }
            item {
                KListSection(header = "알림", footer = "마케팅 알림은 언제든 끌 수 있어요.") {
                    item { KSwitchRow("푸시 알림", push, { push = it }, leading = KListLeading.Icon(KIcons.Bell)) }
                    item { KSwitchRow("마케팅 알림", marketing, { marketing = it }, subtitle = "할인과 새 기능 소식") }
                }
            }
            item {
                KListSection(header = "화면") {
                    item { KSegmentedControl(THEMES, theme, { theme = it }, Modifier.fillMaxWidth().padding(12.dp)) }
                    item { KListItem("언어", trailing = KListTrailing.Disclosure("한국어"), onClick = {}) }
                }
            }
            item {
                KListSection {
                    item { KListItem("버전", trailing = KListTrailing.Value("1.0.0")) }
                    item { KListItem("로그아웃", onClick = { confirmSignOut = true }) }
                }
            }
        }
    }
    KAlertDialog(
        visible = confirmSignOut,
        onDismissRequest = { confirmSignOut = false },
        title = "로그아웃할까요?",
        message = "다시 로그인할 때까지 알림을 받지 않아요.",
        actions = listOf(
            KDialogAction("취소", KDialogActionStyle.Cancel),
            KDialogAction("로그아웃", KDialogActionStyle.Destructive, onClick = { /* 세션을 지운다 */ }),
        ),
    )
}

private val THEMES = listOf("시스템", "밝게", "어둡게")

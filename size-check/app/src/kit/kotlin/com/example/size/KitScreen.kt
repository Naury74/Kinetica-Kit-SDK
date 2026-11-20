package com.example.size

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.naury.kinetica.ui.KAlertDialog
import com.naury.kinetica.ui.KButton
import com.naury.kinetica.ui.KCard
import com.naury.kinetica.ui.KDialogAction
import com.naury.kinetica.ui.KListItem
import com.naury.kinetica.ui.KSheet
import com.naury.kinetica.ui.KSlider
import com.naury.kinetica.ui.KSwitch
import com.naury.kinetica.ui.KTab
import com.naury.kinetica.ui.KTabBar
import com.naury.kinetica.ui.KTextField
import com.naury.kinetica.ui.KTopAppBar
import com.naury.kinetica.ui.KineticaScaffold
import com.naury.kinetica.ui.KineticaTheme

// kinetica-ui 대표 컴포넌트 10개: 상단 바, 버튼, 입력란, 스위치, 슬라이더, 목록 행, 카드, 시트, 다이얼로그, 탭 바.
// 모듈 하나를 더하는 맛은 extra에 그 모듈의 진입점을 넣는다.
@Composable
fun KitScreen(extra: @Composable () -> Unit = {}) {
    KineticaTheme {
        var text by remember { mutableStateOf("") }
        var on by remember { mutableStateOf(false) }
        var level by remember { mutableFloatStateOf(0.5f) }
        var tab by remember { mutableIntStateOf(0) }
        var sheet by remember { mutableStateOf(false) }
        var dialog by remember { mutableStateOf(false) }
        KineticaScaffold(
            topBar = { KTopAppBar("Size") },
            bottomBar = { KTabBar(listOf(KTab("Home"), KTab("Settings")), tab, { tab = it }) },
        ) { padding ->
            Column(Modifier.padding(padding)) {
                KButton("Sheet", onClick = { sheet = true })
                KTextField(text, { text = it }, label = "Name")
                KSwitch(on, { on = it })
                KSlider(level, { level = it })
                KListItem("Dialog", onClick = { dialog = true })
                KCard { BasicText("Card") }
                extra()
            }
            KSheet(sheet, onDismissRequest = { sheet = false }) { KListItem("Close", onClick = { sheet = false }) }
            KAlertDialog(dialog, { dialog = false }, title = "Title", actions = listOf(KDialogAction("OK")))
        }
    }
}

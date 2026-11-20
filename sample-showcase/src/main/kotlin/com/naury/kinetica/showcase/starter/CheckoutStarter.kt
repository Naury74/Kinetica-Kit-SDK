// 복사해서 시작하는 결제 확인 화면. 이 파일 하나만 앱에 옮기고 패키지 이름만 바꾸면 빌드된다.
// 필요한 것: com.naurylab:kinetica-ui 의존성과 화면 루트의 KineticaTheme.
@file:Suppress("MagicNumber")

package com.naury.kinetica.showcase.starter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.naury.kinetica.ui.KAlertDialog
import com.naury.kinetica.ui.KButton
import com.naury.kinetica.ui.KDialogAction
import com.naury.kinetica.ui.KDialogActionStyle
import com.naury.kinetica.ui.KIcons
import com.naury.kinetica.ui.KListItem
import com.naury.kinetica.ui.KListLeading
import com.naury.kinetica.ui.KListSection
import com.naury.kinetica.ui.KListTrailing
import com.naury.kinetica.ui.KQuantityStepper
import com.naury.kinetica.ui.KTopAppBar
import com.naury.kinetica.ui.KineticaScaffold
import com.naury.kinetica.ui.KineticaTheme
import com.naury.kinetica.ui.LocalKineticaContentColor
import com.naury.kinetica.ui.kReadableWidth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 주문 내용과 결제 수단을 확인하고 결제하는 화면. 수량을 바꾸면 합계가 바로 바뀌고, 결제 버튼은 화면 아래에 붙어 있다.
 * [onPaid]에 실제 결제 요청을 넣는다. 여기서는 1.2초 뒤 성공으로 치고 완료 다이얼로그를 띄운다.
 */
@Composable
internal fun CheckoutStarter(onBack: () -> Unit, onPaid: (total: Int) -> Unit = {}) {
    var quantity by rememberSaveable { mutableIntStateOf(1) }
    var method by rememberSaveable { mutableIntStateOf(0) }
    var paying by rememberSaveable { mutableStateOf(false) }
    var done by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val subtotal = UNIT_PRICE * quantity
    val total = subtotal + SHIPPING
    KineticaScaffold(
        topBar = { KTopAppBar("결제", onBack = onBack) },
        bottomBar = {
            PayBar(total, paying) {
                paying = true
                scope.launch {
                    delay(1_200)
                    paying = false
                    done = true
                    onPaid(total)
                }
            }
        },
    ) { padding ->
        OrderSummary(padding, quantity, { quantity = it }, method, { method = it })
    }
    KAlertDialog(
        visible = done,
        onDismissRequest = { done = false },
        title = "결제를 마쳤어요",
        message = "${won(total)}을 ${METHODS[method]}(으)로 결제했어요.",
        icon = KIcons.Check,
        actions = listOf(KDialogAction("확인", KDialogActionStyle.Preferred, onClick = onBack)),
    )
}

/** 주문 상품, 결제 수단, 결제 금액 묶음 */
@Composable
private fun OrderSummary(
    padding: PaddingValues,
    quantity: Int,
    onQuantityChange: (Int) -> Unit,
    method: Int,
    onMethodChange: (Int) -> Unit,
) {
    val subtotal = UNIT_PRICE * quantity
    LazyColumn(
        Modifier.fillMaxSize().kReadableWidth(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = padding.calculateTopPadding() + 8.dp,
            bottom = padding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            KListSection(header = "주문 상품") {
                item {
                    KListItem(
                        "무선 이어폰",
                        supporting = won(UNIT_PRICE),
                        leading = KListLeading.Icon(KIcons.Bag),
                        trailing = KListTrailing.Custom { KQuantityStepper(quantity, onQuantityChange, range = 1..9, label = "수량") },
                    )
                }
            }
        }
        item {
            KListSection(header = "결제 수단") {
                METHODS.forEachIndexed { index, name ->
                    item(key = name) { KListItem(name, trailing = KListTrailing.Radio(method == index) { onMethodChange(index) }) }
                }
            }
        }
        item {
            KListSection(header = "결제 금액") {
                item { KListItem("상품 금액", trailing = KListTrailing.Value(won(subtotal))) }
                item { KListItem("배송비", trailing = KListTrailing.Value(won(SHIPPING))) }
                item { KListItem("합계", trailing = KListTrailing.Value(won(subtotal + SHIPPING))) }
            }
        }
    }
}

/** 화면 아래에 붙는 합계와 결제 버튼 */
@Composable
private fun PayBar(total: Int, paying: Boolean, onPay: () -> Unit) {
    val ink = LocalKineticaContentColor.current
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
        Column(Modifier.kReadableWidth().align(Alignment.Center), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
                BasicText("총 결제 금액", Modifier.weight(1f), style = KineticaTheme.typography.body.copy(color = ink))
                BasicText(won(total), style = KineticaTheme.typography.title.copy(color = ink))
            }
            KButton("${won(total)} 결제하기", onPay, loading = paying, fullWidth = true)
        }
    }
}

private fun won(amount: Int): String = "%,d원".format(amount)

private const val UNIT_PRICE = 129_000
private const val SHIPPING = 3_000
private val METHODS = listOf("신용카드", "계좌이체", "간편결제")

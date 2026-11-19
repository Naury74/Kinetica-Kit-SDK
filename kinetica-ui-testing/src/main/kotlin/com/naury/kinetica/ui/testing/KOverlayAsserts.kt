package com.naury.kinetica.ui.testing

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.assertCountEquals

/** 모달 시트가 정확히 하나 떠 있는지 확인한다. [title]은 [onKSheet]와 같다. `KDetentSheet`는 세지 않는다. */
public fun SemanticsNodeInteractionsProvider.assertKSheetShown(title: String? = null): SemanticsNodeInteraction =
    onKSheet(title).assertExists("Kinetica 시트가 떠 있지 않다${title?.let { "(제목 $it)" }.orEmpty()}")

/**
 * 모달 시트가 하나도 없는지 확인한다. 화면에 붙은 `KDetentSheet`는 세지 않는다.
 * 자동으로 흐르는 시계에서는 닫힘 애니메이션이 끝날 때까지 기다린 뒤 센다.
 */
public fun SemanticsNodeInteractionsProvider.assertNoKSheet() {
    onAllNodes(isKSheet()).assertCountEquals(0)
}

/** 다이얼로그가 정확히 하나 떠 있는지 확인한다. */
public fun SemanticsNodeInteractionsProvider.assertKDialogShown(title: String? = null): SemanticsNodeInteraction =
    onKDialog(title).assertExists("Kinetica 다이얼로그가 떠 있지 않다${title?.let { "(제목 $it)" }.orEmpty()}")

/** 다이얼로그가 하나도 없는지 확인한다. */
public fun SemanticsNodeInteractionsProvider.assertNoKDialog() {
    onAllNodes(isKDialog()).assertCountEquals(0)
}

/** [text]가 들어 있는 토스트가 떠 있는지 확인한다. */
public fun SemanticsNodeInteractionsProvider.assertKToastShown(text: String): SemanticsNodeInteraction =
    onKToast(text).assertExists("\"$text\" 토스트가 떠 있지 않다")

/** 토스트가 하나도 없는지 확인한다. */
public fun SemanticsNodeInteractionsProvider.assertNoKToast() {
    onAllNodes(isKToast()).assertCountEquals(0)
}

/** [text]가 들어 있는 스낵바가 떠 있는지 확인한다. */
public fun SemanticsNodeInteractionsProvider.assertKSnackbarShown(text: String): SemanticsNodeInteraction =
    onKSnackbar(text).assertExists("\"$text\" 스낵바가 떠 있지 않다")

/** 스낵바가 없는지 확인한다. */
public fun SemanticsNodeInteractionsProvider.assertNoKSnackbar() {
    onAllNodes(isKSnackbar()).assertCountEquals(0)
}

/** 아일랜드 알림이 떠 있는지 확인한다. [text]는 [onKIsland]와 같다. */
public fun SemanticsNodeInteractionsProvider.assertKIslandShown(text: String? = null): SemanticsNodeInteraction =
    onKIsland(text).assertExists("Kinetica 아일랜드 알림이 떠 있지 않다${text?.let { "(\"$it\")" }.orEmpty()}")

/** 아일랜드 알림이 없는지 확인한다. */
public fun SemanticsNodeInteractionsProvider.assertNoKIsland() {
    onAllNodes(isKIsland()).assertCountEquals(0)
}

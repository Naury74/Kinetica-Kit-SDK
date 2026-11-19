package com.naury.kinetica.ui

import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver

/**
 * 테스트 도우미(kinetica-ui-testing)가 시트, 다이얼로그, 알림처럼 떠 있는 컴포넌트를 찾는 표식.
 * 호스트가 넘긴 `Modifier.testTag`와 부딪치지 않게 testTag 대신 따로 둔다. 그 모듈은 키를 이름으로 찾으므로
 * [KPartKey]의 이름과 [KParts]의 값을 바꾸면 kinetica-ui-testing의 같은 상수도 함께 바꾼다.
 * 접근성 노드로는 나가지 않아 TalkBack 읽기에는 영향이 없다.
 */
internal val KPartKey = SemanticsPropertyKey<String>(
    name = "KineticaPart",
    // 바깥 노드가 자식을 묶어도 안쪽 표식이 바깥 노드로 올라오지 않게 한다.
    mergePolicy = { parent, _ -> parent },
)

internal var SemanticsPropertyReceiver.kPart by KPartKey

internal object KParts {
    const val SHEET = "sheet"
    const val DIALOG = "dialog"
    const val TOAST = "toast"
    const val SNACKBAR = "snackbar"
    const val ISLAND = "island"
}

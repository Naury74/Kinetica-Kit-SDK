package com.naury.kinetica.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics

/** TalkBack 사용자 정의 동작에 관한 값. */
public object KAccessibilityActions {
    /**
     * Android가 노드 하나에 받는 사용자 정의 동작 수. 이보다 많이 주면 Compose가 TalkBack 노드 정보를 만들다 앱을 멈춘다.
     * 데이터 수만큼 동작을 만든다면 [kFitted]나 [kCustomActions]로 이 수까지만 남긴다.
     */
    public const val MAX_PER_NODE: Int = 32
}

/**
 * 앞에서부터 [KAccessibilityActions.MAX_PER_NODE]개까지만 남긴 목록. 넘치는 동작은 버리므로 자주 쓰는 동작을 앞에 둔다.
 * 버려진 동작은 TalkBack 메뉴에 나오지 않으니 화면의 다른 버튼이나 메뉴로도 할 수 있어야 한다.
 */
public fun List<CustomAccessibilityAction>.kFitted(): List<CustomAccessibilityAction> = take(KAccessibilityActions.MAX_PER_NODE)

/**
 * 이 노드에 TalkBack 사용자 정의 동작을 단다. [actions]는 [kFitted]처럼 앞에서부터 [KAccessibilityActions.MAX_PER_NODE]개까지만 쓰므로
 * 중요한 동작을 앞에 두고, 잘려 나갈 수 있는 동작은 화면의 다른 길로도 할 수 있게 한다. 빈 목록이면 아무것도 달지 않는다.
 *
 * ```kotlin
 * Row(Modifier.kCustomActions(listOf(CustomAccessibilityAction("삭제") { delete(); true })))
 * ```
 */
public fun Modifier.kCustomActions(actions: List<CustomAccessibilityAction>): Modifier =
    if (actions.isEmpty()) this else semantics { customActions = actions.kFitted() }

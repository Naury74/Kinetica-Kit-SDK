package com.naury.kinetica.ui.testing

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.performSemanticsAction

private fun withPaneTitle(base: SemanticsMatcher, title: String?): SemanticsMatcher =
    if (title == null) base else base and SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, title)

private fun withText(base: SemanticsMatcher, text: String?): SemanticsMatcher = if (text == null) base else base and hasKText(text)

/**
 * 떠 있는 모달 시트 하나([isKSheet]). [KineticaScaffold][com.naury.kinetica.ui.KineticaScaffold] 안이든 밖(대화 상자 창)이든 찾는다.
 * 시트가 없거나 둘 이상 맞으면 그 다음 단언이나 동작에서 실패한다. 화면에 붙은 `KDetentSheet`는 세지 않는다.
 *
 * @param title 시트의 `title`(TalkBack 창 제목)과 정확히 같아야 한다. null이면 제목을 보지 않는다.
 */
public fun SemanticsNodeInteractionsProvider.onKSheet(title: String? = null): SemanticsNodeInteraction =
    onNode(withPaneTitle(isKSheet(), title))

/** `KDetentSheet` 하나. [title]은 [onKSheet]와 같다. */
public fun SemanticsNodeInteractionsProvider.onKDetentSheet(title: String? = null): SemanticsNodeInteraction =
    onNode(withPaneTitle(isKDetentSheet(), title))

/** 떠 있는 다이얼로그 하나. [title]은 [onKSheet]와 같다. */
public fun SemanticsNodeInteractionsProvider.onKDialog(title: String? = null): SemanticsNodeInteraction =
    onNode(withPaneTitle(isKDialog(), title))

/** [text]가 들어 있는 토스트 하나. 여러 장이 쌓여 있어도 글자로 고른다. */
public fun SemanticsNodeInteractionsProvider.onKToast(text: String): SemanticsNodeInteraction = onNode(withText(isKToast(), text))

/** 떠 있는 스낵바. [text]를 주면 그 글자가 들어 있는 것만 맞는다. */
public fun SemanticsNodeInteractionsProvider.onKSnackbar(text: String? = null): SemanticsNodeInteraction =
    onNode(withText(isKSnackbar(), text))

/** 떠 있는 아일랜드 알림. [text]를 주면 제목이나 부제에 그 글자가 있는 것만 맞는다. 접힌 상태에서는 제목만 맞는다. */
public fun SemanticsNodeInteractionsProvider.onKIsland(text: String? = null): SemanticsNodeInteraction = onNode(withText(isKIsland(), text))

/**
 * TalkBack 닫기 동작(Dismiss)으로 시트, 다이얼로그, 토스트, 스낵바, 아일랜드를 닫는다. 사용자가 바깥을 누르거나 뒤로 가기를 눌렀을 때처럼
 * 컴포넌트의 닫기 요청 콜백(`onDismissRequest` 등)이 불린다. 실제로 사라지는지는 호스트가 상태를 바꾸는지에 달렸다.
 * 닫기 동작이 없는 노드면 실패한다.
 */
public fun SemanticsNodeInteraction.performKDismiss(): SemanticsNodeInteraction = performSemanticsAction(SemanticsActions.Dismiss)

/** 떠 있는 시트를 닫기 동작으로 닫는다. [onKSheet]과 [performKDismiss]를 합친 것이다. */
public fun SemanticsNodeInteractionsProvider.dismissKSheet(title: String? = null): SemanticsNodeInteraction =
    onKSheet(title).performKDismiss()

/** 떠 있는 다이얼로그를 닫기 동작으로 닫는다. */
public fun SemanticsNodeInteractionsProvider.dismissKDialog(title: String? = null): SemanticsNodeInteraction =
    onKDialog(title).performKDismiss()

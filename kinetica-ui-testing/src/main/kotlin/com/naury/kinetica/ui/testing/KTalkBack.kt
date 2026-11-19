package com.naury.kinetica.ui.testing

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider

/**
 * 이 노드에 TalkBack 초점이 갔을 때 읽힐 문구. 묶인(merged) 노드의 contentDescription, 글자, 입력란 글자, 상태 설명을
 * 이 순서로 ", "로 이어 붙인다. 역할("버튼")과 동작 안내는 넣지 않는다.
 *
 * 이름을 직접 정한 노드가 안쪽 글자를 또 읽는지(같은 말이 두 번 나오는지) 확인할 때 쓴다. 노드는 기본 트리(useUnmergedTree = false)에서
 * 찾아야 묶인 값이 나온다.
 */
public fun SemanticsNodeInteraction.kSpokenText(): String = fetchSemanticsNode().config.spoken()

/**
 * 화면을 처음부터 끝까지 쓸어 넘길 때 TalkBack이 멈추는 노드마다 읽을 문구([kSpokenText]와 같은 형식)를 순서대로 돌려준다.
 * 대화 상자 창이나 팝업 창에 뜬 내용도 그 창 순서대로 이어서 넣는다.
 *
 * 멈추는 노드는 Compose가 화면 낭독기 초점 대상으로 내보내는 규칙을 따른다. 자식을 묶은 노드(누를 수 있는 요소 포함)는
 * 읽을 것이 있거나 누를 수 있으면 멈추고, 묶지 않은 잎 노드는 읽을 것이 있을 때만 멈춘다. 묶지 않은 노드에 이름만 붙이고 자식이 있으면
 * 건너뛴다. 접근성에서 숨긴 노드와 크기가 0인 노드는 뺀다. 순서는 형제 사이에서 traversalIndex, 위쪽, 왼쪽 순으로 정하므로
 * 실제 TalkBack의 기하 정렬과 겹치는 배치에서 조금 다를 수 있다. 실기기 확인을 대신하지는 않는다.
 */
public fun SemanticsNodeInteractionsProvider.kTalkBackStops(): List<String> {
    val all = onAllNodes(SemanticsMatcher("모든 노드") { true }).fetchSemanticsNodes(atLeastOneRootRequired = false)
    val stops = mutableListOf<String>()
    all.filter { it.parent == null }.forEach { root -> root.sortedChildren().forEach { collectStops(it, stops) } }
    return stops
}

/**
 * [text]가 TalkBack 쓸어 넘기기에서 정확히 한 번 읽히는지 확인한다. 멈추는 노드 하나에만 있고, 그 노드 안에서도 한 번만 나와야 한다.
 * 같은 이름을 contentDescription과 묶인 글자로 두 번 읽거나, 묶지 않아 따로 한 번 더 멈추는 결함을 잡는다.
 */
public fun SemanticsNodeInteractionsProvider.assertKReadOnce(text: String) {
    require(text.isNotEmpty()) { "text가 비어 있다" }
    val stops = kTalkBackStops()
    val count = stops.sumOf { it.occurrences(text) }
    if (count != 1) {
        throw AssertionError("\"$text\"를 한 번 읽어야 하는데 ${count}번 읽는다. 멈추는 노드: ${stops.joinToString(" | ")}")
    }
}

private fun collectStops(node: SemanticsNode, into: MutableList<String>) {
    val config = node.config
    if (config.contains(SemanticsProperties.HideFromAccessibility)) return
    if (node.size.width > 0 && node.size.height > 0) {
        val spoken = config.spoken()
        val actionable = config.contains(SemanticsActions.OnClick) || config.contains(SemanticsActions.OnLongClick)
        val stops = if (config.isMergingSemanticsOfDescendants) {
            spoken.isNotEmpty() || actionable
        } else {
            (node.children.isEmpty() && spoken.isNotEmpty()) || actionable
        }
        if (stops) into += spoken
    }
    node.sortedChildren().forEach { collectStops(it, into) }
}

private fun SemanticsNode.sortedChildren(): List<SemanticsNode> = children.sortedWith(
    compareBy<SemanticsNode>(
        { it.config.getOrNull(SemanticsProperties.TraversalIndex) ?: 0f },
        { it.boundsInRoot.top },
        { it.boundsInRoot.left },
    ),
)

private fun SemanticsConfiguration.spoken(): String = listOfNotNull(
    getOrNull(SemanticsProperties.ContentDescription)?.filter { it.isNotBlank() }?.joinToString(", ")?.takeIf { it.isNotEmpty() },
    getOrNull(SemanticsProperties.Text)?.map { it.text }?.filter { it.isNotBlank() }?.joinToString(", ")?.takeIf { it.isNotEmpty() },
    getOrNull(SemanticsProperties.EditableText)?.text?.takeIf { it.isNotBlank() },
    getOrNull(SemanticsProperties.StateDescription)?.takeIf { it.isNotBlank() },
).joinToString(", ")

private fun String.occurrences(part: String): Int {
    var count = 0
    var from = indexOf(part)
    while (from >= 0) {
        count++
        from = indexOf(part, from + part.length)
    }
    return count
}

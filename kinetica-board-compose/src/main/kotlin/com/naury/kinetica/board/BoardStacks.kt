@file:JvmName("BoardStacks")

package com.naury.kinetica.board

import com.naury.kinetica.core.command.CommandResult
import com.naury.kinetica.core.command.SceneCommand
import com.naury.kinetica.core.geometry.Size
import com.naury.kinetica.core.scene.NodeContent
import com.naury.kinetica.core.scene.NodeId
import com.naury.kinetica.core.scene.SceneNode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private const val STACK_KEY = "kinetica.stack"
private const val MEMBER_ID = "id"
private const val MEMBER_KEY = "key"

internal fun SceneNode.stackMembers(): List<StackMember> = metadata[STACK_KEY]?.let { raw ->
    runCatching {
        Json.parseToJsonElement(raw).jsonArray.mapNotNull { element ->
            val item = element.jsonObject
            val id = item[MEMBER_ID]?.jsonPrimitive?.contentOrNull
            val key = item[MEMBER_KEY]?.jsonPrimitive?.contentOrNull
            // 손상된 저장본의 id로 NodeId를 만들면 앱 시작에서 예외가 나므로 형식이 맞는 id만 남긴다.
            if (id != null && key != null && NodeId.isValid(id)) StackMember(id, key) else null
        }
    }.getOrNull()
}.orEmpty()

private fun stackMetadata(members: List<StackMember>): Map<String, String> = mapOf(
    STACK_KEY to
        JsonArray(members.map { JsonObject(mapOf(MEMBER_ID to JsonPrimitive(it.id), MEMBER_KEY to JsonPrimitive(it.key))) }).toString(),
)

/** 저장본을 열 때 목록에 없는 위젯을 스택에서 제거한다. 하나만 남으면 일반 위젯 노드를, 하나도 없으면 `null`을 돌려준다. */
internal fun reconcileStack(node: SceneNode, keys: Set<String>): SceneNode? {
    val members = node.stackMembers().filter { it.key in keys }
    return when (members.size) {
        0 -> null

        1 -> members.single().let {
            node.copy(
                id = NodeId(it.id),
                content = slot(node, it.id),
                metadata = KineticaBoardState.widgetMetadata(it.id, it.key) + node.columnCellsMetadata(),
            )
        }

        else -> node.copy(metadata = stackMetadata(members) + node.columnCellsMetadata())
    }
}

private fun slot(node: SceneNode, key: String): NodeContent.HostSlot = (node.content as NodeContent.HostSlot).copy(key = key)

/**
 * 슬롯 [id]가 스택이면 그 안의 슬롯 id를 보이는 순서대로 돌려준다. 스택이 아니면 빈 목록이다.
 */
public fun KineticaBoardState.stackMembers(id: String): List<String> =
    NodeId.parseOrNull(id)?.let(document.value::node)?.stackMembers()?.map { it.id }.orEmpty()

/**
 * [itemId] 위젯을 [targetId] 위젯 위에 겹쳐 스택으로 만든다. 휴대폰 홈 화면의 위젯 스택처럼 한 위치에서 넘겨 본다.
 * [targetId]가 이미 스택이면 맨 뒤에 추가한다. 스택은 [targetId]의 위치와 크기를 그대로 쓰고 `stack.N` id를 받는다. 실행 취소 한 단계다.
 *
 * @return 스택 id. 둘 중 하나가 놓여 있지 않거나 같은 슬롯이면 `null`
 */
public fun KineticaBoardState.stack(targetId: String, itemId: String): String? {
    val document = document.value
    val target = NodeId.parseOrNull(targetId)?.let(document::node)
    val item = NodeId.parseOrNull(itemId)?.let(document::node)
    if (target == null || item == null || target.id == item.id) return null
    fun membersOf(node: SceneNode) =
        node.stackMembers().ifEmpty { listOf(StackMember(node.id.value, KineticaBoardState.widgetKeyOf(node))) }
    val members = membersOf(target) + membersOf(item)
    val stackId = target.id.value.takeIf { target.stackMembers().isNotEmpty() }
        ?: generateSequence(1) { it + 1 }.map { "stack.$it" }.first { document.node(NodeId(it)) == null }
    // 스택은 대상 위젯의 자리를 열 수마다 그대로 물려받는다.
    val stackNode = target.copy(
        id = NodeId(stackId),
        content = slot(target, stackId),
        metadata = stackMetadata(members) + target.columnCellsMetadata(),
        name = "",
    )
    // 둘을 지운 뒤 원래 대상이 있던 그리기 순서에 넣는다.
    val index = document.rootOrder.takeWhile { it != target.id }.count { it != item.id }
    if (!commands.beginTransaction("stack")) return null
    var ok = false
    try {
        ok = commands.execute(
            SceneCommand.RemoveNodes(
                setOfNotNull(
                    item.id,
                    target.id.takeIf {
                        it.value != stackId
                    },
                ),
            ),
        ) is CommandResult.Applied &&
            (stackId == target.id.value || commands.execute(SceneCommand.AddNode(stackNode, index)) is CommandResult.Applied) &&
            (stackId != target.id.value || commands.execute(SceneCommand.UpdateProperties(stackNode)) is CommandResult.Applied)
    } finally {
        // 도중에 예외가 나도 트랜잭션을 열어 둔 채 두지 않는다.
        if (ok) commands.commitTransaction() else commands.rollbackTransaction()
    }
    return stackId.takeIf { ok }
}

/**
 * 스택 [stackId]를 풀어 위젯을 하나씩 따로 놓는다. 첫 위젯은 스택이 있던 위치에, 나머지는 빈 위치에 놓는다. 실행 취소 한 단계다.
 */
public fun KineticaBoardState.unstack(stackId: String): Boolean {
    val start = document.value
    val stackNode = NodeId.parseOrNull(stackId)?.let(start::node)
    val members = stackNode?.stackMembers().orEmpty()
    if (stackNode == null || members.isEmpty()) return false
    val first = members.first()
    val firstNode = stackNode.copy(
        id = NodeId(first.id),
        content = slot(stackNode, first.id),
        metadata = KineticaBoardState.widgetMetadata(first.id, first.key) + stackNode.columnCellsMetadata(),
    )
    // 값 확인과 노드 준비는 트랜잭션을 열기 전에 끝낸다. 열고 나서 예외가 나도 finally에서 되돌린다.
    if (!commands.beginTransaction("unstack")) return false
    var ok = false
    try {
        ok = unstackInto(stackNode, firstNode, members, start.rootOrder.indexOf(stackNode.id))
    } finally {
        if (ok) commands.commitTransaction() else commands.rollbackTransaction()
    }
    return ok
}

private fun KineticaBoardState.unstackInto(stackNode: SceneNode, firstNode: SceneNode, members: List<StackMember>, index: Int): Boolean {
    var ok = commands.execute(SceneCommand.RemoveNodes(setOf(stackNode.id))) is CommandResult.Applied &&
        commands.execute(SceneCommand.AddNode(firstNode, index)) is CommandResult.Applied
    members.drop(1).forEach { member ->
        val widget = catalog.firstOrNull { it.key == member.key }
        val placed = widget?.let { placementFor(it, document.value, member.id) }
        val node = placed ?: firstNode.copy(id = NodeId(member.id), content = slot(stackNode, member.id).copy(size = Size(1.0, 1.0)))
        // 빈칸을 찾아 놓은 위젯만 그 자리의 칸을 가져간다. 대신 놓은 위젯이 첫 위젯의 칸을 물려받으면 겹친다.
        val cells = placed?.columnCellsMetadata().orEmpty()
        ok =
            ok &&
            commands.execute(
                SceneCommand.AddNode(node.copy(metadata = KineticaBoardState.widgetMetadata(member.id, member.key) + cells)),
            ) is CommandResult.Applied
    }
    return ok
}

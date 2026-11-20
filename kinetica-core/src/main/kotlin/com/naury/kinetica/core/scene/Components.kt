package com.naury.kinetica.core.scene

/**
 * 컴포넌트 인스턴스. [main]은 [SceneNode.component]가 있는 원본 Frame이다.
 *
 * @property overrides 원본 Frame 자신을 포함한 원본 자손 id별로, 이 인스턴스에서 덮어쓴 값
 */
public data class InstanceOf(val main: NodeId, val overrides: Map<NodeId, Override> = emptyMap())

/** 인스턴스에서 덮어쓴 값(오버라이드). `null`인 값은 원본을 따른다. */
public data class Override(
    val text: String? = null,
    val fill: ArgbColor? = null,
    val visible: Boolean? = null,
    val imageUri: String? = null,
) {
    internal val isEmpty: Boolean get() = text == null && fill == null && visible == null && imageUri == null
}

/**
 * 컴포넌트 원본과 인스턴스를 동기화하고, 인스턴스 자식에서 고친 값을 오버라이드로 남기는 순수 함수 모음.
 * [com.naury.kinetica.core.command.SceneReducer]가 명령마다 호출한다.
 */
public object Components {
    /**
     * 인스턴스마다 원본 자손을 복사해 자식을 다시 만든다. 위치, 크기, 모양은 원본을 따르고 오버라이드한 값만 인스턴스 값을 쓴다.
     * 인스턴스 자신의 위치와 크기는 바꾸지 않는다. 원본이 사라진 인스턴스는 현재 자식을 그대로 둔 채 일반 Frame이 된다.
     * 원본 안에 다른 컴포넌트 인스턴스가 있으면 안쪽부터 맞도록 중첩 깊이만큼 반복한다.
     *
     * 펼친 결과가 노드 10만 개(입력 문서가 더 크면 입력 노드 수)를 넘거나 컴포넌트끼리 서로를 품는 순환이 있으면
     * 펼치지 않고 [document]를 그대로 돌려준다. 실패를 구분해야 하면 노드 수 한도를 받는 [sync] 오버로드를 쓴다.
     */
    public fun sync(document: SceneDocument): SceneDocument = sync(document, maxOf(LEGACY_MAX_NODES, document.nodes.size)) ?: document

    /**
     * [sync]와 같지만 펼치는 도중 노드 수가 [maxNodes]를 넘거나, 컴포넌트 A가 B의 인스턴스를 품고 B가 다시 A의 인스턴스를 품는
     * 순환이 있으면 즉시 멈추고 `null`을 돌려준다. 외부에서 받은 문서는 인스턴스가 서로를 곱으로 펼쳐 메모리를 다 쓸 수 있으므로
     * 문서 한도([SceneLimits.maxNodes])를 넘겨 호출한다.
     *
     * @param maxNodes 결과 문서가 가질 수 있는 최대 노드 수. 1 이상이어야 한다.
     * @throws IllegalArgumentException [maxNodes]가 1보다 작은 경우
     */
    public fun sync(document: SceneDocument, maxNodes: Int): SceneDocument? {
        require(maxNodes >= 1) { "maxNodes는 1 이상이어야 합니다: $maxNodes" }
        return when {
            document.nodes.values.none { it.instanceOf != null } -> document
            hasComponentCycle(document) -> null
            else -> expand(document, maxNodes)
        }
    }

    /** 한 번 펼칠 때마다 한 단계 안쪽 인스턴스까지 맞는다. 더 바뀌지 않으면 멈추고, 한도를 넘으면 `null`이다. */
    private fun expand(document: SceneDocument, maxNodes: Int): SceneDocument? {
        var current = document
        repeat(MAX_NESTING) {
            val next = syncOnce(current, maxNodes) ?: return null
            if (next == current) return current
            current = next
        }
        return current
    }

    /** 인스턴스 [instanceId] 안에서 원본 [sourceId]를 복사한 자식의 id. 입력이 같으면 항상 같은 id를 돌려준다. */
    public fun childId(instanceId: NodeId, sourceId: NodeId): NodeId {
        var hash = FNV_OFFSET
        "${instanceId.value}|${sourceId.value}".forEach { char ->
            hash = hash xor char.code.toLong()
            hash *= FNV_PRIME
        }
        return NodeId("i" + java.lang.Long.toHexString(hash).padStart(HASH_DIGITS, '0'))
    }

    /**
     * 명령 전후를 비교해 인스턴스 자식에서 바뀐 텍스트, 채우기, 표시 여부, 이미지를 그 인스턴스의 오버라이드로 옮긴다.
     * 원본과 같은 값으로 되돌리면 오버라이드를 지운다.
     */
    internal fun captureOverrides(before: SceneDocument, after: SceneDocument): SceneDocument {
        val updated = after.nodes.values.filter { it.instanceOf != null }.mapNotNull { instance ->
            captured(instance, before, after)?.let { instance.id to instance.copy(instanceOf = it) }
        }
        return if (updated.isEmpty()) after else after.copy(nodes = after.nodes + updated)
    }

    /** [instance] 자식에서 바뀐 값을 반영한 새 [InstanceOf]. 바뀐 것이 없으면 `null`이다. */
    private fun captured(instance: SceneNode, before: SceneDocument, after: SceneDocument): InstanceOf? {
        val link = instance.instanceOf ?: return null
        val main = after.nodes[link.main] ?: return null
        var overrides = link.overrides
        sourceIds(after, main.id).forEach { sourceId ->
            val id = if (sourceId == main.id) instance.id else childId(instance.id, sourceId)
            val now = after.nodes[id]
            val was = before.nodes[id]
            if (now == null || was == null || now == was) return@forEach
            val override = overrideOf(now, after.nodes.getValue(sourceId), overrides[sourceId] ?: Override(), was)
            overrides = if (override.isEmpty) overrides - sourceId else overrides + (sourceId to override)
        }
        return link.copy(overrides = overrides).takeIf { overrides != link.overrides }
    }

    /** 바뀐 값만 오버라이드에 반영한다. 원본과 같아진 값은 오버라이드에서 뺀다. */
    private fun overrideOf(now: SceneNode, source: SceneNode, current: Override, was: SceneNode): Override {
        var result = current
        val text = (now.content as? NodeContent.Text)?.text
        if (text != (was.content as? NodeContent.Text)?.text) {
            result = result.copy(text = text.takeIf { it != (source.content as? NodeContent.Text)?.text })
        }
        if (now.style.fill != was.style.fill) result = result.copy(fill = now.style.fill.takeIf { it != source.style.fill })
        if (now.visible != was.visible) result = result.copy(visible = now.visible.takeIf { it != source.visible })
        val uri = (now.content as? NodeContent.Image)?.uri
        if (uri != (was.content as? NodeContent.Image)?.uri) {
            result = result.copy(imageUri = uri.takeIf { it != (source.content as? NodeContent.Image)?.uri })
        }
        return result
    }

    /** 한 번 펼친 문서. 펼치는 도중 노드 수가 [maxNodes]를 넘으면 그 자리에서 멈추고 `null`이다. */
    private fun syncOnce(document: SceneDocument, maxNodes: Int): SceneDocument? {
        val nodes = LinkedHashMap(document.nodes)
        document.nodes.values.filter { it.instanceOf != null }.forEach { snapshot ->
            // 안쪽 인스턴스의 원본이 바뀌어 바깥 인스턴스가 이번 반복에서 이 노드를 새로 복사했을 수 있으므로 현재 값을 쓴다.
            val instance = nodes[snapshot.id]?.takeIf { it.instanceOf != null } ?: return@forEach
            val link = requireNotNull(instance.instanceOf)
            val main = document.nodes[link.main]
            val mainFrame = main?.content as? NodeContent.Frame
            if (main?.component == null || mainFrame == null || isInside(document, instance.id, main.id)) {
                // 원본이 없거나 컴포넌트가 아니면 현재 모습 그대로 일반 Frame이 된다.
                nodes[instance.id] = instance.copy(instanceOf = null, bindings = instance.bindings - BoundProperty.Variant)
                return@forEach
            }
            val copies = copySubtree(document, main, instance, link.overrides, maxNodes) ?: return null
            val frame = instance.content as? NodeContent.Frame ?: return@forEach
            val old = descendants(document, instance.id)
            old.filterNot(copies::containsKey).forEach(nodes::remove)
            nodes.putAll(copies)
            if (nodes.size > maxNodes) return null
            // 인스턴스 크기가 원본과 다르면 자식은 원본 크기를 기준으로 제약을 따른다. 자동 레이아웃이면 레이아웃이 위치를 정한다.
            if (mainFrame.layout == null && mainFrame.size != frame.size) {
                Layouts.follow(nodes, mainFrame.childIds.map { childId(instance.id, it) }, mainFrame.size, frame.size)
            }
            val rootOverride = link.overrides[main.id]
            nodes[instance.id] = instance.copy(
                content = mainFrame.copy(size = frame.size, childIds = mainFrame.childIds.map { childId(instance.id, it) }),
                style = main.style.withOverride(rootOverride),
                visible = rootOverride?.visible ?: instance.visible,
            )
        }
        return document.copy(nodes = nodes)
    }

    /**
     * 원본 루트를 뺀 자손 전체를 인스턴스 아래로 복사한다. 복사본이 [maxNodes]개를 넘으면 `null`이다.
     * 원본 안의 인스턴스는 복사본에도 [SceneNode.instanceOf]를 남겨 다음 반복에서 다시 펼친다. 중첩 인스턴스는 이렇게 맞춘다.
     */
    private fun copySubtree(
        document: SceneDocument,
        main: SceneNode,
        instance: SceneNode,
        overrides: Map<NodeId, Override>,
        maxNodes: Int,
    ): Map<NodeId, SceneNode>? {
        val copies = LinkedHashMap<NodeId, SceneNode>()
        var overflow = false
        fun copy(sourceId: NodeId, parent: NodeId) {
            if (overflow) return
            if (copies.size >= maxNodes) {
                overflow = true
                return
            }
            val source = document.nodes[sourceId] ?: return
            val id = childId(instance.id, sourceId)
            val override = overrides[sourceId]
            val content = copiedContent(source.content, instance.id, override)
            // 원본 안의 인스턴스는 자기 자식을 직접 동기화하므로, 그 자식 대신 인스턴스 정보만 옮긴다.
            copies[id] = source.copy(
                id = id,
                parentId = parent,
                content = content,
                style = source.style.withOverride(override),
                visible = override?.visible ?: source.visible,
                component = null,
                locked = false,
            )
            (source.content as? NodeContent.Container)?.childIds?.forEach { copy(it, id) }
        }
        (main.content as NodeContent.Frame).childIds.forEach { copy(it, instance.id) }
        return copies.takeUnless { overflow }
    }

    private fun copiedContent(content: NodeContent, instanceId: NodeId, override: Override?): NodeContent = when (content) {
        is NodeContent.Group -> content.copy(childIds = content.childIds.map { childId(instanceId, it) })
        is NodeContent.Frame -> content.copy(childIds = content.childIds.map { childId(instanceId, it) })
        is NodeContent.Text -> override?.text?.let { content.copy(text = it, spans = TextSpans.clamp(content.spans, it.length)) } ?: content
        is NodeContent.Image -> override?.imageUri?.let { content.copy(uri = it) } ?: content
        else -> content
    }

    private fun NodeStyle.withOverride(override: Override?): NodeStyle =
        override?.fill?.let { copy(fill = it, gradient = null, fillToken = null) } ?: this

    /** 원본 자신과 모든 자손의 id. */
    private fun sourceIds(document: SceneDocument, mainId: NodeId): List<NodeId> = listOf(mainId) + descendants(document, mainId)

    private fun descendants(document: SceneDocument, id: NodeId): List<NodeId> {
        val result = ArrayList<NodeId>()
        val pending = ArrayDeque(document.childrenOf(id))
        while (pending.isNotEmpty()) {
            val next = pending.removeFirst()
            if (document.nodes.containsKey(next) && result.size < document.nodes.size) {
                result += next
                pending.addAll(document.childrenOf(next))
            }
        }
        return result
    }

    /** [nodeId]가 [ancestorId] 자신이거나 그 자손이면 `true`. 원본 안에 자기 인스턴스를 넣는 순환을 막는 데 쓴다. */
    private fun isInside(document: SceneDocument, nodeId: NodeId, ancestorId: NodeId): Boolean =
        generateSequence(document.nodes[nodeId]) { node -> node.parentId?.let(document.nodes::get) }.take(document.nodes.size + 1).any {
            it.id ==
                ancestorId
        }

    private const val MAX_NESTING = 8

    /** 노드 수 한도를 받지 않는 [sync]가 쓰는 한도. 기본 문서 한도의 10배다. */
    private const val LEGACY_MAX_NODES = 100_000
    private const val FNV_OFFSET = -0x340d631b7bdddcdbL
    private const val FNV_PRIME = 0x100000001b3L
    private const val HASH_DIGITS = 16
}

/**
 * 컴포넌트 원본 A의 자손에 원본 B의 인스턴스가 있으면 A→B로 잇고, 이 그래프에 길이 2 이상의 순환이 있으면 `true`.
 * 원본 안에 자기 인스턴스를 넣은 경우는 동기화가 일반 Frame으로 바꾸므로 순환으로 보지 않는다.
 */
private fun hasComponentCycle(document: SceneDocument): Boolean {
    val edges = componentEdges(document)
    // 반복 깊이 우선 탐색. 탐색 중인 노드를 다시 만나면 순환이다.
    val visiting = HashSet<NodeId>()
    val done = HashSet<NodeId>()
    for (start in edges.keys) {
        if (start in done) continue
        val stack = ArrayDeque<Pair<NodeId, Iterator<NodeId>>>()
        visiting += start
        stack.addLast(start to edges[start].orEmpty().iterator())
        while (stack.isNotEmpty()) {
            val (id, next) = stack.last()
            val child = if (next.hasNext()) next.next() else null
            if (child == null) {
                visiting -= id
                done += id
                stack.removeLast()
            } else if (child in visiting) {
                return true
            } else if (child !in done) {
                visiting += child
                stack.addLast(child to edges[child].orEmpty().iterator())
            }
        }
    }
    return false
}

/** 컴포넌트 원본 id에서, 그 자손에 인스턴스로 들어 있는 다른 원본 id로 가는 간선. */
private fun componentEdges(document: SceneDocument): Map<NodeId, Set<NodeId>> {
    val edges = HashMap<NodeId, MutableSet<NodeId>>()
    document.nodes.values.forEach { node ->
        val target = node.instanceOf?.main ?: return@forEach
        val visited = HashSet<NodeId>()
        var ancestor = node.parentId?.let(document.nodes::get)
        while (ancestor != null && visited.add(ancestor.id)) {
            if (ancestor.component != null && ancestor.id != target) edges.getOrPut(ancestor.id, ::HashSet) += target
            ancestor = ancestor.parentId?.let(document.nodes::get)
        }
    }
    return edges
}

/** 디자인 토큰을 노드 색에 반영하는 순수 함수 모음. */
public object Tokens {
    /** 토큰에 연결된 채우기 색과 선 색을 토큰 값으로 맞춘다. 문서에 없는 토큰이면 현재 색을 그대로 둔다. */
    public fun resolve(document: SceneDocument): SceneDocument {
        if (document.nodes.values.none { it.style.fillToken != null || it.style.strokeToken != null }) return document
        val nodes = document.nodes.mapValues { (_, node) ->
            val style = node.style
            val fill = style.fillToken?.let(document.tokens::get)
            val stroke = style.strokeToken?.let(document.tokens::get)
            val fillCurrent = fill == null || (fill == style.fill && style.gradient == null)
            val strokeCurrent = stroke == null || stroke == style.stroke
            if (fillCurrent && strokeCurrent) {
                node
            } else {
                node.copy(
                    style = style.copy(
                        fill = fill ?: style.fill,
                        gradient = if (fill !=
                            null
                        ) {
                            null
                        } else {
                            style.gradient
                        },
                        stroke = stroke ?: style.stroke,
                    ),
                )
            }
        }
        return if (nodes == document.nodes) document else document.copy(nodes = nodes)
    }

    /** 명령이 토큰에 연결된 색을 직접 바꿨으면 그 노드의 토큰 연결을 끊는다. 그래야 다음 동기화에서 토큰 값으로 되돌아가지 않는다. */
    internal fun unlinkEdited(before: SceneDocument, after: SceneDocument): SceneDocument {
        var changed = false
        val nodes = after.nodes.mapValues { (id, node) ->
            val was = before.nodes[id] ?: return@mapValues node
            val style = node.style
            val fillEdited = style.fillToken != null && style.fillToken == was.style.fillToken &&
                (style.fill != was.style.fill || style.gradient != was.style.gradient) && before.tokens == after.tokens
            val strokeEdited = style.strokeToken != null && style.strokeToken == was.style.strokeToken &&
                style.stroke != was.style.stroke && before.tokens == after.tokens
            if (!fillEdited && !strokeEdited) return@mapValues node
            changed = true
            node.copy(
                style = style.copy(
                    fillToken = style.fillToken.takeUnless {
                        fillEdited
                    },
                    strokeToken = style.strokeToken.takeUnless { strokeEdited },
                ),
            )
        }
        return if (changed) after.copy(nodes = nodes) else after
    }
}

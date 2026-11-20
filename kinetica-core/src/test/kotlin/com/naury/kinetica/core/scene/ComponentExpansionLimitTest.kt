package com.naury.kinetica.core.scene

import com.google.common.truth.Truth.assertThat
import com.naury.kinetica.core.command.CommandError
import com.naury.kinetica.core.command.CommandResult
import com.naury.kinetica.core.command.SceneCommand
import com.naury.kinetica.core.command.SceneReducer
import com.naury.kinetica.core.geometry.Size
import com.naury.kinetica.core.testing.TestScenes.document
import com.naury.kinetica.core.testing.TestScenes.id
import com.naury.kinetica.core.testing.TestScenes.rect
import org.junit.Test

/** 인스턴스 펼치기가 노드 수를 곱으로 늘려 메모리를 다 쓰지 않는지 확인한다. */
class ComponentExpansionLimitTest {
    private fun frame(id: String, children: List<String>, parent: String? = null, component: String? = null, main: String? = null) =
        SceneNode(
            id(id),
            NodeContent.Frame(Size(100.0, 100.0), children.map(::id)),
            parentId = parent?.let(::id),
            component = component,
            instanceOf = main?.let { InstanceOf(id(it)) },
        )

    /** 원본 A가 B 인스턴스를 [count]개, B가 A 인스턴스를 [count]개 품는 문서. 그대로 펼치면 count^8 단위로 늘어난다. */
    private fun mutual(count: Int): SceneDocument {
        val aKids = (0 until count).map { "ab$it" }
        val bKids = (0 until count).map { "ba$it" }
        return document(
            listOf(frame("a", aKids, component = "A"), frame("b", bKids, component = "B")) +
                aKids.map { frame(it, emptyList(), parent = "a", main = "b") } +
                bKids.map { frame(it, emptyList(), parent = "b", main = "a") },
        )
    }

    /** 자식 [children]개인 원본 하나와 그 인스턴스 [instances]개. */
    private fun fanOut(children: Int, instances: Int): SceneDocument {
        val kids = (0 until children).map { "k$it" }
        val uses = (0 until instances).map { "u$it" }
        return document(
            listOf(frame("main", kids, component = "Card")) +
                kids.map { rect(it, parent = "main") } +
                uses.map { frame(it, emptyList(), main = "main") },
        )
    }

    @Test
    fun `컴포넌트가 서로의 인스턴스를 품으면 펼치지 않고 실패한다`() {
        val document = mutual(50)

        assertThat(Components.sync(document, 10_000)).isNull()
        // 한도를 받지 않는 예전 함수는 펼치지 않은 문서를 그대로 돌려준다.
        assertThat(Components.sync(document)).isSameInstanceAs(document)
    }

    @Test
    fun `펼친 노드 수가 한도를 넘으면 그 자리에서 멈춘다`() {
        val document = fanOut(children = 50, instances = 50)

        assertThat(Components.sync(document, 1_000)).isNull()
        assertThat(Components.sync(document, 10_000)!!.nodes).hasSize(1 + 50 + 50 + 50 * 50)
    }

    @Test
    fun `리듀서는 인스턴스를 펼쳐 한도를 넘는 명령을 거부한다`() {
        val reducer = SceneReducer(SceneLimits(maxNodes = 100))
        val document = fanOut(children = 40, instances = 1).let { Components.sync(it, 100)!! }

        val result = reducer.apply(document, SceneCommand.AddNode(frame("u9", emptyList(), main = "main")))

        val rejected = result as CommandResult.Rejected
        val codes = (rejected.error as CommandError.InvalidResult).violations.map { it.code }
        assertThat(codes).contains(ViolationCode.TooManyNodes)
    }

    @Test
    fun `원본 안 인스턴스의 복사본은 인스턴스 정보를 남겨 안쪽까지 펼친다`() {
        val document = document(
            listOf(
                frame("inner", listOf("dot"), component = "Inner"),
                rect("dot", parent = "inner"),
                frame("outer", listOf("useInner"), component = "Outer"),
                frame("useInner", emptyList(), parent = "outer", main = "inner"),
                frame("useOuter", emptyList(), main = "outer"),
            ),
        )

        val synced = Components.sync(document, 100)!!

        val copied = synced.node(Components.childId(id("useOuter"), id("useInner")))!!
        assertThat(copied.instanceOf?.main).isEqualTo(id("inner"))
        assertThat(synced.node(Components.childId(copied.id, id("dot")))).isNotNull()
    }
}

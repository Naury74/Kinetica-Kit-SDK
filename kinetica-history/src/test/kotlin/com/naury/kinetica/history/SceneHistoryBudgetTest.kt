package com.naury.kinetica.history

import com.google.common.truth.Truth.assertThat
import com.naury.kinetica.core.animation.AnimatableProperty
import com.naury.kinetica.core.animation.KeyValue
import com.naury.kinetica.core.animation.Keyframe
import com.naury.kinetica.core.animation.PropertyTrack
import com.naury.kinetica.core.animation.Timeline
import com.naury.kinetica.core.scene.SceneDocument
import com.naury.kinetica.core.testing.TestScenes
import com.naury.kinetica.core.testing.TestScenes.id
import org.junit.Test

/** 기록 예산이 노드뿐 아니라 timeline과 문서 머리 변경도 세는지 확인한다. */
class SceneHistoryBudgetTest {
    private val base: SceneDocument = TestScenes.sample()

    private fun withKeyframes(count: Int): SceneDocument {
        val track = PropertyTrack(
            id("a"),
            AnimatableProperty.Opacity,
            (0 until count).map { Keyframe(timeMs = it.toLong(), value = KeyValue.Scalar(1.0)) },
        )
        return base.copy(timelines = listOf(Timeline(id = "t", durationMs = count.toLong(), tracks = listOf(track))))
    }

    @Test
    fun `노드를 바꾸지 않고 timeline만 크게 바꾼 단계도 예산을 써서 오래된 단계가 밀려난다`() {
        val history = SceneHistory(capacity = 100, maxChangedNodes = 1_000)
        var current = base
        repeat(5) { step ->
            val next = withKeyframes(400 + step)
            history.record("keyframes", current, next)
            current = next
        }

        // 한 단계가 keyframe 800개 정도라 예산 1000 안에는 한 단계만 남는다.
        assertThat(history.undoDepth).isEqualTo(1)
    }

    @Test
    fun `큰 extensions 변경도 예산에 들어간다`() {
        val history = SceneHistory(capacity = 100, maxChangedNodes = 100)
        var current = base
        repeat(3) { step ->
            val next = current.copy(extensions = mapOf("blob" to "x".repeat(20_000 + step)))
            history.record("ext", current, next)
            current = next
        }

        assertThat(history.undoDepth).isEqualTo(1)
    }
}

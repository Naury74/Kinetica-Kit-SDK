package com.naury.kinetica.ui.testing

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import kotlin.math.abs

private fun labelled(label: String): SemanticsMatcher = hasText(label) or hasContentDescription(label)

/**
 * 슬라이더 하나. [label]을 주면 그 contentDescription(`KSlider`의 `label` 등)이 있는 것만 맞는다.
 * 손잡이가 둘인 `KCircularSlider`나 `KRangeSlider`는 손잡이마다 노드가 있으므로 `onAllNodes(isKSlider())[i]`로 고른다.
 */
public fun SemanticsNodeInteractionsProvider.onKSlider(label: String? = null): SemanticsNodeInteraction =
    onNode(if (label == null) isKSlider() else isKSlider() and hasContentDescription(label))

/**
 * TalkBack 값 설정 동작(SetProgress)으로 값을 [value]로 바꾼다. 끌기 제스처 없이 `onValueChange`가 불리고,
 * 범위 밖 값과 단계(steps) 사이 값은 컴포넌트가 맞춘다.
 *
 * 비활성(`enabled = false`)인 노드, 값 설정 동작이 없는 노드, 동작이 값을 받아들이지 않은(false를 돌려준) 노드면 [AssertionError]로 실패한다.
 *
 * @param value 컴포넌트의 `valueRange` 단위 값(0..1 비율이 아니다).
 */
public fun SemanticsNodeInteraction.performKSetValue(value: Float): SemanticsNodeInteraction {
    val config = fetchSemanticsNode("값을 바꿀 슬라이더를 찾지 못했다").config
    if (config.contains(SemanticsProperties.Disabled)) throw AssertionError("비활성 슬라이더라 값을 $value(으)로 바꿀 수 없다")
    var accepted = false
    performSemanticsAction(SemanticsActions.SetProgress) { setProgress -> accepted = setProgress(value) }
    if (!accepted) throw AssertionError("슬라이더가 값 $value 설정 동작을 받아들이지 않았다")
    return this
}

/** 슬라이더가 알리는 지금 값(`valueRange` 단위). 값 정보가 없는 노드면 실패한다. */
public fun SemanticsNodeInteraction.kValue(): Float {
    val info = fetchSemanticsNode("값 정보(ProgressBarRangeInfo)가 있는 노드를 찾지 못했다")
        .config.getOrElse(SemanticsProperties.ProgressBarRangeInfo) { throw AssertionError("값 정보(ProgressBarRangeInfo)가 없는 노드다") }
    return info.current
}

/**
 * 슬라이더가 알리는 값이 [expected]와 [tolerance] 안에서 같은지 확인한다.
 *
 * @param tolerance 허용 오차(`valueRange` 단위). 0 이상이어야 한다.
 */
public fun SemanticsNodeInteraction.assertKValue(expected: Float, tolerance: Float = 0.001f): SemanticsNodeInteraction {
    require(tolerance >= 0f) { "tolerance는 0 이상이어야 한다: $tolerance" }
    val actual = kValue()
    if (abs(actual - expected) > tolerance) throw AssertionError("값이 $expected(±$tolerance)여야 하는데 $actual 이다")
    return this
}

/**
 * 켜고 끄는 컨트롤 하나(`KSwitch`, `KCheckbox`, `KIconToggle`, 토글 칩, 스위치 행 등). [label]은 컨트롤이나 그것을 묶은 행의
 * 글자 또는 contentDescription과 같아야 한다. 상태는 `assertIsOn()`과 `assertIsOff()`로 확인한다.
 */
public fun SemanticsNodeInteractionsProvider.onKToggle(label: String): SemanticsNodeInteraction = onNode(isToggleable() and labelled(label))

/** [label] 컨트롤을 한 번 눌러 상태를 바꾼다. [onKToggle]과 같은 노드를 찾는다. */
public fun SemanticsNodeInteractionsProvider.toggleK(label: String): SemanticsNodeInteraction = onKToggle(label).performClick()

/**
 * 여럿 중 하나를 고르는 칸 하나(`KSegmentedControl`의 칸, `KTopTabs`와 탭 바의 탭, `KRadio`, 단일 선택 칩 등).
 * 상태는 `assertIsSelected()`로 확인한다.
 */
public fun SemanticsNodeInteractionsProvider.onKOption(label: String): SemanticsNodeInteraction = onNode(isSelectable() and labelled(label))

/** [label] 칸을 눌러 고른다. [onKOption]과 같은 노드를 찾는다. */
public fun SemanticsNodeInteractionsProvider.selectK(label: String): SemanticsNodeInteraction = onKOption(label).performClick()

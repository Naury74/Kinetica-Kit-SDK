package com.naury.kinetica.ui.testing

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText

// kinetica-ui의 KPartKey 이름과 KParts 값. 그 모듈의 internal 상수라 직접 참조할 수 없어 이름으로 찾는다.
internal const val PART_KEY = "KineticaPart"
internal const val PART_SHEET = "sheet"
internal const val PART_DETENT_SHEET = "detentSheet"
internal const val PART_DIALOG = "dialog"
internal const val PART_TOAST = "toast"
internal const val PART_SNACKBAR = "snackbar"
internal const val PART_ISLAND = "island"

internal fun isKPart(part: String, label: String): SemanticsMatcher = SemanticsMatcher(label) { node ->
    node.config.any { (key, value) -> key.name == PART_KEY && value == part }
}

/**
 * 열고 닫는 모달 바텀 시트 패널. [com.naury.kinetica.ui.KSheet], `KActionSheet`와 시트로 뜬 `KAlertDialog`가 해당한다.
 * 화면에 늘 붙어 있을 수 있는 `KDetentSheet`는 맞지 않으므로 그 위에 띄운 모달 시트도 하나로 찾는다. `KDetentSheet`는 [isKDetentSheet]로 찾는다.
 */
public fun isKSheet(): SemanticsMatcher = isKPart(PART_SHEET, "Kinetica 시트")

/** 여러 높이에 멈추는 `KDetentSheet` 패널. [isKSheet]에는 맞지 않는다. */
public fun isKDetentSheet(): SemanticsMatcher = isKPart(PART_DETENT_SHEET, "Kinetica 높이 단계 시트")

/** 다이얼로그 패널. [com.naury.kinetica.ui.KDialog]와 카드로 뜬 `KAlertDialog`가 해당한다. */
public fun isKDialog(): SemanticsMatcher = isKPart(PART_DIALOG, "Kinetica 다이얼로그")

/** `KToaster`가 띄운 토스트 한 장, 또는 `KToastHost`가 띄운 토스트. */
public fun isKToast(): SemanticsMatcher = isKPart(PART_TOAST, "Kinetica 토스트")

/** `KSnackbarHost`가 띄운 스낵바. */
public fun isKSnackbar(): SemanticsMatcher = isKPart(PART_SNACKBAR, "Kinetica 스낵바")

/** `KIslandHost`가 띄운 아일랜드 알림. 알림이 없을 때는 노드가 없다. */
public fun isKIsland(): SemanticsMatcher = isKPart(PART_ISLAND, "Kinetica 아일랜드")

/**
 * 노드나 그 자손의 글자 또는 contentDescription에 [text]가 있다. 스낵바처럼 자식을 묶지 않은 노드에도,
 * 접힌 아일랜드처럼 글자 대신 contentDescription만 있는 노드에도 맞는다.
 *
 * @param substring true면 일부만 같아도 맞는다.
 */
public fun hasKText(text: String, substring: Boolean = true): SemanticsMatcher {
    val self = hasText(text, substring) or hasContentDescription(text, substring)
    return self or hasAnyDescendant(self)
}

/** 값을 SetProgress로 바꿀 수 있는 슬라이더. `KSlider`, `KCircularSlider`(손잡이마다 하나), `KDialSlider` 등이 해당한다. */
public fun isKSlider(): SemanticsMatcher =
    SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress) and SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)

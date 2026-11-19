package com.naury.kinetica.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 제출이 실패했을 때 고칠 항목 수를 빨간 글로 보이고 TalkBack이 바로 읽게 한다. 제출 버튼 바로 위나 아래에 둔다.
 * [KFormState.submit]을 한 번이라도 부른 뒤 오류가 남아 있는 동안만 보이고, 고칠 때마다 수가 줄며, 모두 고치면 사라진다.
 * 다시 제출할 때마다 새로 알린다.
 *
 * @param text 항목 수로 보일 글을 만든다. null이면 "확인할 항목 N개"다.
 */
@Composable
public fun KFormErrorSummary(form: KFormState, modifier: Modifier = Modifier, text: ((Int) -> String)? = null) {
    val count = form.errorCount
    if (form.submitCount == 0 || count == 0) return
    val label = text?.invoke(count) ?: stringResource(R.string.kinetica_ui_form_summary, count)
    val color = KineticaTheme.colors.destructive
    // 다시 제출하면 노드를 새로 만들어, 같은 글이어도 TalkBack이 다시 알리게 한다.
    key(form.submitCount) {
        Row(
            modifier.clearAndSetSemantics {
                contentDescription = label
                liveRegion = LiveRegionMode.Assertive
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Glyph(KIcons.Info, color, size = 16.dp)
            ThemedText(label, style = TextStyle(color = color, fontSize = 14.sp, fontWeight = FontWeight.Medium))
        }
    }
}

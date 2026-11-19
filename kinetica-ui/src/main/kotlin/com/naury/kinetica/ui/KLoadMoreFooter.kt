package com.naury.kinetica.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 목록 끝에 자동 불러오기 바닥글 한 칸을 더한다. 불러오는 중에는 로딩 표시를, 실패하면 안내와 '다시 시도' 버튼을,
 * 끝에 닿으면 '모두 불러왔습니다'를 보인다. 쉬는 동안에도 로딩 표시를 두어 불러오기가 시작될 때 높이가 튀지 않는다.
 * 실패 안내는 TalkBack이 바로 읽는다.
 *
 * @param state [rememberKLoadMoreState]로 만든 상태
 * @param showEnd false면 끝에 닿았을 때 아무것도 그리지 않는다.
 * @param endText 끝 문구. null이면 '모두 불러왔습니다'다.
 * @param loading 로딩 표시 대신 그릴 내용. `{ repeat(2) { KSkeletonListItem() } }`처럼 스켈레톤을 넣는다. null이면 [KLoadingIndicator] 점 세 개다.
 */
public fun LazyListScope.kLoadMoreFooter(
    state: KLoadMoreState,
    modifier: Modifier = Modifier,
    showEnd: Boolean = true,
    endText: String? = null,
    loading: (@Composable () -> Unit)? = null,
) {
    item(contentType = FOOTER_TYPE) { LoadMoreFooter(state, modifier, showEnd, endText, loading) }
}

/** 격자용 [kLoadMoreFooter]. 한 줄을 모두 차지한다. */
public fun LazyGridScope.kLoadMoreFooter(
    state: KLoadMoreState,
    modifier: Modifier = Modifier,
    showEnd: Boolean = true,
    endText: String? = null,
    loading: (@Composable () -> Unit)? = null,
) {
    item(span = { GridItemSpan(maxLineSpan) }, contentType = FOOTER_TYPE) {
        LoadMoreFooter(state, modifier, showEnd, endText, loading)
    }
}

/** 엇갈린 격자용 [kLoadMoreFooter]. 한 줄을 모두 차지한다. */
public fun LazyStaggeredGridScope.kLoadMoreFooter(
    state: KLoadMoreState,
    modifier: Modifier = Modifier,
    showEnd: Boolean = true,
    endText: String? = null,
    loading: (@Composable () -> Unit)? = null,
) {
    item(contentType = FOOTER_TYPE, span = StaggeredGridItemSpan.FullLine) {
        LoadMoreFooter(state, modifier, showEnd, endText, loading)
    }
}

@Composable
private fun LoadMoreFooter(
    state: KLoadMoreState,
    modifier: Modifier,
    showEnd: Boolean,
    endText: String?,
    loading: (@Composable () -> Unit)?,
) {
    val muted = LocalKineticaContentColor.current.copy(alpha = MUTED_ALPHA)
    when (state.status) {
        KLoadMoreStatus.Idle, KLoadMoreStatus.Loading -> Box(
            modifier.fillMaxWidth().heightIn(min = FOOTER_HEIGHT),
            contentAlignment = Alignment.Center,
        ) {
            if (loading != null) {
                loading()
            } else {
                KLoadingIndicator(
                    style = KLoadingStyle.Dots,
                    size = 32.dp,
                    color = muted,
                    label = stringResource(R.string.kinetica_ui_load_more_loading),
                )
            }
        }

        KLoadMoreStatus.Error -> Column(
            modifier.fillMaxWidth().heightIn(min = FOOTER_HEIGHT).padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ThemedText(
                stringResource(R.string.kinetica_ui_load_more_failed),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = TextStyle(color = muted, fontSize = 14.sp, textAlign = TextAlign.Center),
            )
            KButton(
                stringResource(R.string.kinetica_ui_load_more_retry),
                onClick = state::retry,
                variant = KVariant.Tonal,
                size = KButtonSize.Small,
            )
        }

        KLoadMoreStatus.EndReached -> if (showEnd) {
            Box(modifier.fillMaxWidth().heightIn(min = FOOTER_HEIGHT), contentAlignment = Alignment.Center) {
                ThemedText(
                    endText ?: stringResource(R.string.kinetica_ui_load_more_end),
                    style = TextStyle(color = muted, fontSize = 13.sp, textAlign = TextAlign.Center),
                )
            }
        }
    }
}

// 바닥글에 키를 주면, 목록이 비어 바닥글이 첫 항목일 때 앞에 새 항목이 들어와도 목록이 바닥글을 따라가 맨 끝으로 밀려난다.
private const val FOOTER_TYPE = "kinetica-load-more-footer"
private const val MUTED_ALPHA = 0.6f
private val FOOTER_HEIGHT = 64.dp

// 복사해서 시작하는 목록-상세 화면. 이 파일 하나만 앱에 옮기고 패키지 이름만 바꾸면 빌드된다.
// 필요한 것: com.naurylab:kinetica-ui 의존성과 화면 루트의 KineticaTheme.
@file:Suppress("MagicNumber")

package com.naury.kinetica.showcase.starter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.naury.kinetica.ui.KButton
import com.naury.kinetica.ui.KListDetail
import com.naury.kinetica.ui.KListItem
import com.naury.kinetica.ui.KListLeading
import com.naury.kinetica.ui.KListTrailing
import com.naury.kinetica.ui.KTopAppBar
import com.naury.kinetica.ui.KVariant
import com.naury.kinetica.ui.KineticaScaffold
import com.naury.kinetica.ui.KineticaTheme
import com.naury.kinetica.ui.LocalKineticaContentColor
import com.naury.kinetica.ui.kReadableWidth

/**
 * 목록에서 항목을 고르면 상세가 열리는 화면. 폰에서는 상세가 옆에서 밀려 들어오고, 펼친 폴더블과 태블릿에서는 목록과 상세가 두 칸으로 놓인다.
 * 고른 항목은 [rememberSaveable]에 id로 두므로 회전하거나 접고 펼쳐도 남는다. 뒤로 가기는 상세를 닫고, 목록에서는 [onBack]을 부른다.
 */
@Composable
internal fun ListDetailStarter(onBack: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    KListDetail(
        selected = selected,
        onBack = { selected = null },
        list = { NoteList(selected, onBack) { selected = it } },
    ) { id ->
        val note = NOTES.first { it.id == id }
        NoteDetail(note) { selected = null }
    }
}

@Composable
private fun NoteList(selected: String?, onBack: () -> Unit, onOpen: (String) -> Unit) {
    KineticaScaffold(topBar = { KTopAppBar("메모", onBack = onBack) }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp),
        ) {
            items(NOTES, key = { it.id }) { note ->
                KListItem(
                    note.title,
                    supporting = note.preview,
                    leading = KListLeading.Avatar(note.title.take(1)),
                    trailing = if (note.id == selected) KListTrailing.Value("보는 중") else KListTrailing.Value(note.date),
                    onClick = { onOpen(note.id) },
                )
            }
        }
    }
}

@Composable
private fun NoteDetail(note: Note, onClose: () -> Unit) {
    val ink = LocalKineticaContentColor.current
    KineticaScaffold(topBar = { KTopAppBar(note.title, onBack = onClose, subtitle = note.date) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(20.dp)
                .kReadableWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            BasicText(note.body, style = KineticaTheme.typography.body.copy(color = ink))
            KButton("공유", {}, Modifier.fillMaxWidth(), variant = KVariant.Tonal)
        }
    }
}

@Immutable
private data class Note(val id: String, val title: String, val date: String, val body: String) {
    val preview: String get() = body.lineSequence().first()
}

private val NOTES = listOf(
    Note("1", "장보기", "오늘", "우유, 달걀, 사과\n주말 전에 세제도 사 둘 것"),
    Note("2", "회의 메모", "어제", "다음 판은 12월 첫 주에 낸다.\n문서와 변경 이력을 먼저 고친다."),
    Note("3", "여행 준비", "11월 12일", "여권 유효 기간 확인\n숙소 체크인은 오후 3시"),
    Note("4", "읽을 책", "11월 3일", "디자인 시스템 관련 책 두 권\n도서관 반납일 확인"),
)

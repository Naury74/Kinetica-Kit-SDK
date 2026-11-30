// 화면 모양 값(간격·크기·색)은 그 자리에서 읽는 편이 낫다.
@file:Suppress("MagicNumber")

package com.naury.kinetica.showcase

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.naury.kinetica.ui.KButton
import com.naury.kinetica.ui.KButtonSize
import com.naury.kinetica.ui.KIconButton
import com.naury.kinetica.ui.KIcons
import com.naury.kinetica.ui.KReorderSource
import com.naury.kinetica.ui.KSurface
import com.naury.kinetica.ui.KToggleChip
import com.naury.kinetica.ui.KTone
import com.naury.kinetica.ui.KVariant
import com.naury.kinetica.ui.KineticaTheme
import com.naury.kinetica.ui.LocalKineticaContentColor
import com.naury.kinetica.ui.MenuCloseIcon
import com.naury.kinetica.ui.PlayPauseIcon
import com.naury.kinetica.ui.PlusCloseIcon
import com.naury.kinetica.ui.ReorderableItem
import com.naury.kinetica.ui.kReorderableActions
import com.naury.kinetica.ui.rememberReorderableListState

private const val DEMO_SOURCE = "ToggleKitDemos.kt"

/** 글자 켜고 끄기 칩, 켜고 끄는 아이콘 버튼. 버튼 탭의 아이콘 버튼 데모 뒤에 놓는다. */
internal fun LazyListScope.toggleKitDemos() {
    item { ToggleChipCard() }
    item { IconButtonOptionsCard() }
}

/** 가로로 끌어 순서를 바꾸는 줄. 버튼 탭의 칩 데모 뒤에 놓는다. */
internal fun LazyListScope.reorderRowDemos() {
    item { ReorderRowCard() }
}

@Composable
private fun ToggleChipCard() {
    var auto by rememberSaveable { mutableStateOf(true) }
    var torch by rememberSaveable { mutableStateOf(false) }
    var grid by rememberSaveable { mutableStateOf(false) }
    var color by rememberSaveable { mutableStateOf(true) }
    DemoCard(
        DEMO_SOURCE,
        "켜고 끄는 글자 칩",
        "스캐너 도구 막대처럼 기능 하나를 켜고 끄는 칩입니다. 체크 표시 없이 켜지면 꽉 채워지고, 켜고 꺼도 칩 폭은 그대로입니다. " +
            "TalkBack은 스위치로 읽습니다.",
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(innerShape)
                .background(
                    Brush.verticalGradient(
                        if (torch) listOf(Color(0xFF6B6247), Color(0xFF2B2A26)) else listOf(Color(0xFF2B3440), Color(0xFF15181D)),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            val state = buildList {
                add(if (auto) "문서를 찾으면 바로 찍어요" else "셔터를 눌러 찍어요")
                if (grid) add("격자를 보여요")
                if (!color) add("흑백으로 저장해요")
            }.joinToString("\n")
            Label(state, 14, FontWeight.SemiBold, Modifier.padding(16.dp), color = Color.White)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            KToggleChip("자동 촬영", auto, { auto = it })
            KToggleChip("손전등", torch, { torch = it }, tone = KTone.Neutral)
            KToggleChip("격자", grid, { grid = it }, variant = KVariant.Outlined)
            KToggleChip("컬러", color, { color = it }, variant = KVariant.Outlined)
        }
    }
}

@Composable
private fun IconButtonOptionsCard() {
    var grid by rememberSaveable { mutableStateOf(true) }
    var liked by rememberSaveable { mutableStateOf(false) }
    var playing by rememberSaveable { mutableStateOf(false) }
    var menu by rememberSaveable { mutableStateOf(false) }
    var add by rememberSaveable { mutableStateOf(false) }
    val accent = KineticaTheme.colors.accent
    val muted = LocalKineticaContentColor.current.copy(alpha = 0.55f)
    DemoCard(
        DEMO_SOURCE,
        "켜고 끄는 아이콘 버튼과 그린 아이콘",
        "checked를 주면 모양은 그대로 두고 TalkBack에 켜짐과 꺼짐을 알립니다. 켜진 모습은 색으로 직접 보여 줍니다. " +
            "아이콘 대신 내용을 받는 버튼에는 재생과 일시 정지처럼 모양이 바뀌는 아이콘을 넣을 수 있습니다.",
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            KIconButton(KIcons.Grid, "격자 보기", { grid = !grid }, checked = grid, contentColor = if (grid) accent else muted)
            KIconButton(
                KIcons.Heart,
                "좋아요",
                { liked = !liked },
                variant = KVariant.Outlined,
                checked = liked,
                contentColor = if (liked) KineticaTheme.colors.destructive else muted,
            )
            Label(if (grid) "격자를 켰어요" else "격자를 껐어요", 13, color = muted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            KIconButton(if (playing) "일시 정지" else "재생", { playing = !playing }, size = 56.dp, variant = KVariant.Filled) {
                PlayPauseIcon(playing, Modifier.size(28.dp))
            }
            KIconButton(if (menu) "메뉴 닫기" else "메뉴 열기", { menu = !menu }, variant = KVariant.Tonal, checked = menu) {
                MenuCloseIcon(menu, Modifier.size(22.dp))
            }
            KIconButton(if (add) "닫기" else "추가", { add = !add }, variant = KVariant.Outlined, checked = add) {
                PlusCloseIcon(add, Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun ReorderRowCard() {
    var order by rememberSaveable { mutableStateOf(TAB_NAMES) }
    var editing by rememberSaveable { mutableStateOf(true) }
    var home by rememberSaveable { mutableStateOf(TAB_NAMES.first()) }
    var history by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var lastMove by rememberSaveable { mutableStateOf("아직 옮기지 않았어요") }
    val listState = rememberLazyListState()
    val reorder = rememberReorderableListState(
        listState,
        onMoveFinished = { key, from, to, source ->
            // 끌기 한 번이 실행 취소 한 단계가 되도록, 다 옮긴 뒤에만 기록을 남긴다.
            if (from != to) history = history + "$key ${from + 1}→${to + 1}"
            lastMove = "$key: ${from + 1}번째에서 ${to + 1}번째로, ${SOURCE_NAMES.getValue(source)}"
        },
    ) { from, to ->
        order = order.toMutableList().apply { add(to, removeAt(from)) }
    }
    DemoCard(
        DEMO_SOURCE,
        "가로로 끌어 순서 바꾸기",
        "LazyRow에서도 길게 눌러 끌면 순서가 바뀌고, 좌우 끝에 가까이 끌면 그쪽으로 스크롤합니다. " +
            "TalkBack에서는 사용자 지정 동작으로, 키보드에서는 Alt와 좌우 방향키로 옮깁니다. " +
            "타일을 누르면 첫 화면 탭으로 고르고, TalkBack은 고르기와 옮기기를 한 타일에서 함께 알려 줍니다. " +
            "순서 편집을 끄면 끌기와 이동 동작이 사라지고, 다 옮긴 뒤에만 불리는 onMoveFinished로 이동 기록을 남깁니다.",
    ) {
        ReorderControls(editing, { editing = it }, canUndo = history.isNotEmpty()) {
            val step = history.last()
            val name = step.substringBefore(" ")
            val from = step.substringAfter(" ").substringBefore("→").toInt() - 1
            order = order.toMutableList().apply {
                remove(name)
                add(from, name)
            }
            history = history.dropLast(1)
        }
        LazyRow(state = listState, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            items(order, key = { it }) { name ->
                ReorderableItem(reorder, name, shape = innerShape, enabled = editing, contentActions = true) { dragging ->
                    TabTile(
                        name,
                        TAB_ICONS.getValue(name),
                        dragging,
                        selected = home == name,
                        modifier = Modifier
                            .selectable(home == name, role = Role.RadioButton) { home = name }
                            .kReorderableActions(reorder, name, enabled = editing),
                    )
                }
            }
        }
        val muted = LocalKineticaContentColor.current.copy(alpha = 0.7f)
        Label("탭 막대 순서: ${order.joinToString(", ")}, 첫 화면: $home", 13, color = muted)
        Label("마지막 이동: $lastMove", 13, color = muted)
    }
}

@Composable
private fun ReorderControls(editing: Boolean, onEditingChange: (Boolean) -> Unit, canUndo: Boolean, onUndo: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        KToggleChip("순서 편집", editing, onEditingChange)
        KButton("한 단계 되돌리기", onUndo, variant = KVariant.Text, size = KButtonSize.Small, enabled = canUndo)
    }
}

@Composable
private fun TabTile(name: String, icon: ImageVector, dragging: Boolean, selected: Boolean, modifier: Modifier = Modifier) {
    val ink = if (dragging || selected) KineticaTheme.colors.accent else LocalKineticaContentColor.current
    KSurface(Modifier.width(88.dp).clip(innerShape).then(modifier), shape = innerShape) {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(rememberVectorPainter(icon), null, Modifier.size(24.dp), colorFilter = ColorFilter.tint(ink))
            Label(name, 13, FontWeight.SemiBold, Modifier.padding(top = 6.dp), color = ink)
        }
    }
}

private val SOURCE_NAMES = mapOf(
    KReorderSource.Drag to "끌어서",
    KReorderSource.Accessibility to "TalkBack 동작으로",
    KReorderSource.Keyboard to "키보드로",
)
private val TAB_NAMES = listOf("홈", "검색", "메일", "일정", "사진", "설정", "알림")
private val TAB_ICONS = mapOf(
    "홈" to KIcons.Home,
    "검색" to KIcons.Search,
    "메일" to KIcons.Mail,
    "일정" to KIcons.Calendar,
    "사진" to KIcons.Image,
    "설정" to KIcons.Settings,
    "알림" to KIcons.Bell,
)

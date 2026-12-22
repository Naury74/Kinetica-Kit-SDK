// 화면 모양 값(간격·크기·색)과 가짜 사진 목록은 그 자리에서 읽는 편이 낫다.
@file:Suppress("MagicNumber")

package com.naury.kinetica.showcase

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.naury.kinetica.ui.KFilmStrip
import com.naury.kinetica.ui.KIcons
import com.naury.kinetica.ui.KMediaGrid
import com.naury.kinetica.ui.KMediaGridCell
import com.naury.kinetica.ui.KMediaSection
import com.naury.kinetica.ui.KToastHost
import com.naury.kinetica.ui.LocalKineticaContentColor
import com.naury.kinetica.ui.rememberKMediaSelectionState
import com.naury.kinetica.ui.rememberKToastState
import kotlinx.coroutines.launch

private const val DEMO_SOURCE = "MediaPickerDemos.kt"

/** 사진 고르기 부품 묶음: 날짜별 사진 격자, 썸네일 칸 상태, 필름 줄. */
internal fun LazyListScope.mediaPickerDemos() {
    item { MediaGridCard() }
    item { MediaCellStatesCard() }
    item { FilmStripCard() }
}

/** 데모용 사진 한 장. [videoMillis]가 있으면 동영상이다. */
private class DemoMedia(
    val id: Int,
    val takenMillis: Long,
    val painter: Painter,
    val videoMillis: Long?,
    val sensitive: Boolean,
    val favorite: Boolean,
)

private fun demoMedia(): List<DemoMedia> {
    val day = 24 * 60 * 60 * 1000L
    val now = System.currentTimeMillis()
    val dayOffsets = listOf(0, 0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 3, 3, 3, 3, 9, 9, 9, 9, 9, 9, 9, 9, 40, 40, 40, 40, 40, 40)
    return dayOffsets.mapIndexed { i, offset ->
        DemoMedia(
            id = i,
            takenMillis = now - offset * day - i * 60_000L,
            painter = GradientPhoto(PHOTO_COLORS[i % PHOTO_COLORS.size]),
            videoMillis = if (i % 7 == 3) 12_000L + i * 9_000L else null,
            sensitive = i == 10,
            favorite = i % 9 == 2,
        )
    }
}

@Composable
private fun MediaGridCard() {
    val media = remember { demoMedia() }
    val sections = remember(media) { KMediaSection.byDay(media) { it.takenMillis } }
    val selection = rememberKMediaSelectionState<Int>(limit = 10)
    var selectAll by rememberSaveable { mutableStateOf(true) }
    var extraRows by rememberSaveable { mutableIntStateOf(0) }
    val toast = rememberKToastState()
    val scope = rememberCoroutineScope()
    val limitText = "10장까지 고를 수 있어요"
    val bar = 52.dp
    DemoCard(
        DEMO_SOURCE,
        "날짜별 사진 격자",
        "사진을 누르면 고른 순서가 붙습니다. 길게 누른 채 끌면 여러 장을 한 번에 고르고, 위아래 끝으로 끌면 스크롤됩니다. " +
            "머리글은 반투명 상단 바 바로 아래에 붙고, 동그라미는 그날 사진을 남은 수만큼 고릅니다. 칸 아래 구석 단추는 고르지 않고 크게 봅니다.",
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Label("${selection.count}장 고름", 14, FontWeight.SemiBold, Modifier.weight(1f))
            Pill(if (selectAll) "모두 고르기 숨기기" else "모두 고르기 보이기") { selectAll = !selectAll }
            Pill("모두 풀기") { selection.clear() }
        }
        Box(Modifier.fillMaxWidth().height(440.dp).clip(innerShape)) {
            KMediaGrid(
                sections,
                key = { it.id },
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = bar),
                isSelected = { selection.isSelected(it.id) },
                onSelectedChange = { item, on -> selection.setSelected(item.id, on) },
                sectionSelectAll = selectAll,
                selectionCapacity = { selection.remaining },
                onSelectAllLimited = { picked, _ -> scope.launch { toast.show("${picked}장을 더 골랐어요. $limitText") } },
                header = { RecentAlbums() },
                footer = { LoadMoreFooter(extraRows) { extraRows++ } },
            ) { item ->
                KMediaGridCell(
                    onClick = { selection.toggle(item.id) },
                    contentDescription = "사진 ${item.id + 1}",
                    selected = selection.isSelected(item.id),
                    order = selection.orderOf(item.id),
                    blockedReason = if (selection.isFull) limitText else null,
                    onBlockedClick = { scope.launch { toast.show(limitText) } },
                    blurred = item.sensitive,
                    durationMillis = item.videoMillis,
                    favorite = item.favorite,
                    onAccessoryClick = { scope.launch { toast.show("사진 ${item.id + 1} 크게 보기") } },
                    accessoryLabel = "크게 보기",
                    accessory = { ExpandMark() },
                ) {
                    Image(item.painter, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
            }
            TranslucentBar("사진 고르기", Modifier.height(bar))
            KToastHost(toast, Modifier.align(Alignment.BottomCenter))
        }
    }
}

/** 격자 위를 덮는 반투명 상단 바. 격자는 위 여백만큼 이 바 뒤로 지나간다. */
@Composable
private fun TranslucentBar(title: String, modifier: Modifier) {
    val ink = LocalKineticaContentColor.current
    val fill = if (ink.luminance() > 0.5f) Color.Black.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.6f)
    Box(modifier.fillMaxWidth().background(fill).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
        Label(title, 17, FontWeight.Bold, Modifier.semantics { heading() })
    }
}

/** 격자 뒤 칸: 더 불러오기 */
@Composable
private fun LoadMoreFooter(presses: Int, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
        Pill(if (presses == 0) "더 불러오기" else "더 불러오기 (${presses}번 누름)", onClick = onClick)
    }
}

/** 격자 앞 칸: 최근 앨범 줄 */
@Composable
private fun RecentAlbums() {
    val albums = listOf("최근 항목", "즐겨찾기", "스크린샷", "동영상", "여행")
    Column(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Label("최근 앨범", 14, FontWeight.SemiBold, Modifier.padding(horizontal = 12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(albums) { i, name ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Image(
                        GradientPhoto(PHOTO_COLORS[i % PHOTO_COLORS.size]),
                        null,
                        Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Label(name, 12)
                }
            }
        }
    }
}

/** 칸 구석의 크게 보기 단추 모양. 밝은 사진 위에서도 보이게 어두운 동그라미를 깐다. */
@Composable
private fun ExpandMark() {
    Box(
        Modifier.size(26.dp).background(Color.Black.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        ShowcaseIcon(KIcons.Eye, 14.dp, Color.White)
    }
}

@Composable
private fun MediaCellStatesCard() {
    val photos = remember { PHOTO_COLORS.map { GradientPhoto(it) } }
    var picked by rememberSaveable { mutableIntStateOf(1) }
    val shape = RoundedCornerShape(12.dp)
    DemoCard(
        DEMO_SOURCE,
        "썸네일 칸",
        "고른 순서, 체크만 하는 선택, 동영상 길이, 움직이는 사진 표시, 가린 사진, 더 고를 수 없는 칸입니다. TalkBack은 칸마다 상태와 막힌 까닭을 읽습니다.",
    ) {
        Row(Modifier.widthIn(max = 520.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            KMediaGridCell(
                { picked = if (picked == 0) 1 else 0 },
                "순서 있는 선택",
                Modifier.weight(1f),
                selected = picked == 0,
                order = 3,
                shape = shape,
            ) { Image(photos[0], null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            KMediaGridCell({}, "체크 선택", Modifier.weight(1f), selected = true, favorite = true, shape = shape) {
                Image(photos[1], null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            KMediaGridCell({
            }, "동영상", Modifier.weight(1f), durationMillis = 3_723_000L, typeIcon = KIcons.Video, typeLabel = "동영상", shape = shape) {
                Image(photos[2], null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }
        Row(Modifier.widthIn(max = 520.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            KMediaGridCell({}, "움직이는 사진", Modifier.weight(1f), typeLabel = "GIF", selectionMode = false, shape = shape) {
                Image(photos[3], null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            KMediaGridCell({}, "민감한 사진", Modifier.weight(1f), blurred = true, shape = shape) {
                Image(photos[4], null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            KMediaGridCell({}, "지원하지 않는 형식", Modifier.weight(1f), blockedReason = "지원하지 않는 형식이에요", shape = shape) {
                Image(photos[0], null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }
    }
}

@Composable
private fun FilmStripCard() {
    val photos = remember { List(14) { GradientPhoto(PHOTO_COLORS[it % PHOTO_COLORS.size]) } }
    var current by rememberSaveable { mutableIntStateOf(0) }
    val selection = rememberKMediaSelectionState<Int>()
    DemoCard(
        DEMO_SOURCE,
        "필름 줄",
        "아래 줄을 누르면 그 사진으로 옮겨 가고, 지금 사진이 조금 커진 채 줄 가운데로 따라옵니다. 큰 사진을 누르면 고르고 번호가 줄에도 붙습니다.",
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .aspectRatio(4f / 3f)
                .clip(innerShape),
        ) {
            KMediaGridCell(
                { selection.toggle(current) },
                "사진 ${current + 1}",
                Modifier.fillMaxSize(),
                selected = selection.isSelected(current),
                order = selection.orderOf(current),
            ) { Image(photos[current], null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Pill("이전") { current = (current - 1).coerceAtLeast(0) }
            Label(
                "${current + 1} / ${photos.size}",
                14,
                FontWeight.SemiBold,
                Modifier.weight(1f),
                color = LocalKineticaContentColor.current,
            )
            Pill("다음") { current = (current + 1).coerceAtMost(photos.lastIndex) }
        }
        KFilmStrip(
            count = photos.size,
            currentIndex = current,
            onIndexClick = { current = it },
            contentDescription = { "사진 ${it + 1}" },
            selectionOrder = { selection.orderOf(it) },
            currentScale = 1.2f,
        ) { index ->
            Image(photos[index], null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}

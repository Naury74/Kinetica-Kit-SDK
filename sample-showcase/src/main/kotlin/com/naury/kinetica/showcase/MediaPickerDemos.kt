// 화면 모양 값(간격·크기·색)과 가짜 사진 목록은 그 자리에서 읽는 편이 낫다.
@file:Suppress("MagicNumber")

package com.naury.kinetica.showcase

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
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
    val toast = rememberKToastState()
    val scope = rememberCoroutineScope()
    val limitText = "10장까지 고를 수 있어요"
    DemoCard(
        DEMO_SOURCE,
        "날짜별 사진 격자",
        "사진을 누르면 고른 순서가 붙습니다. 길게 누른 채 끌면 여러 장을 한 번에 고르고, 위아래 끝으로 끌면 스크롤됩니다. 머리글 동그라미는 그날 사진을 모두 고릅니다.",
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label("${selection.count}장 고름", 14, FontWeight.SemiBold, Modifier.weight(1f))
            Pill("모두 풀기") { selection.clear() }
        }
        Box(Modifier.fillMaxWidth().height(440.dp).clip(innerShape)) {
            KMediaGrid(
                sections,
                key = { it.id },
                modifier = Modifier.fillMaxSize(),
                isSelected = { selection.isSelected(it.id) },
                onSelectedChange = { item, on -> selection.setSelected(item.id, on) },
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
                ) {
                    Image(item.painter, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
            }
            KToastHost(toast, Modifier.align(Alignment.BottomCenter))
        }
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
        "아래 줄을 누르면 그 사진으로 옮겨 가고, 지금 사진이 줄 가운데로 따라옵니다. 큰 사진을 누르면 고르고 번호가 줄에도 붙습니다.",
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
        ) { index ->
            Image(photos[index], null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}

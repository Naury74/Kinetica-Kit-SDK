// 화면 모양 값(간격·크기·색)과 가짜 사진의 좌표는 그 자리에서 읽는 편이 낫다.
@file:Suppress("MagicNumber")

package com.naury.kinetica.showcase

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.naury.kinetica.ui.KButton
import com.naury.kinetica.ui.KButtonSize
import com.naury.kinetica.ui.KCropControls
import com.naury.kinetica.ui.KCropState
import com.naury.kinetica.ui.KFullScreenModal
import com.naury.kinetica.ui.KImageCropper
import com.naury.kinetica.ui.KQuad
import com.naury.kinetica.ui.KQuadEditor
import com.naury.kinetica.ui.KScannerOverlay
import com.naury.kinetica.ui.KSeekBar
import com.naury.kinetica.ui.KSeekChapter
import com.naury.kinetica.ui.KVariant
import com.naury.kinetica.ui.KZoomCanvas
import com.naury.kinetica.ui.LocalKineticaContentColor
import com.naury.kinetica.ui.rememberKCropState
import com.naury.kinetica.ui.rememberKZoomCanvasState
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

private const val DEMO_SOURCE = "MediaEditDemos.kt"

/** 사진 편집과 스캐너, 영상 탐색 묶음: 이미지 자르기, 문서 찾기 덮개, 꼭짓점 맞추기, 구간 있는 탐색 막대. */
internal fun LazyListScope.mediaEditDemos() {
    item { CropCard() }
    item { ScannerCard() }
    item { QuadEditorCard() }
    item { SeekBarCard() }
}

@Composable
private fun CropCard() {
    val photo = remember { ScenePhoto() }
    val crop = rememberKCropState(IntSize(1600, 1200))
    var editing by rememberSaveable { mutableStateOf(false) }
    DemoCard(
        DEMO_SOURCE,
        "이미지 자르기",
        "모서리와 변 손잡이로 틀을 바꾸고, 틀 안을 끌거나 두 손가락으로 벌려 사진을 옮깁니다. 놓으면 틀이 다시 꽉 차고, 사진은 늘 틀을 덮습니다.",
    ) {
        // 자르기 화면은 세로로 끌어도 사진을 옮기므로 목록 안에서는 보기만 하고, 편집은 전체 화면에서 한다.
        KImageCropper(
            crop,
            photo,
            null,
            Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(innerShape).background(Color(0xFF101014)),
            enabled = false,
        )
        KButton("자르기 화면 열기", { editing = true }, variant = KVariant.Tonal, size = KButtonSize.Small)
        CropNote(crop)
    }
    KFullScreenModal(editing, { editing = false }, dragToDismiss = false, title = "이미지 자르기") {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { CropNote(crop) }
                KButton("완료", { editing = false }, size = KButtonSize.Small)
            }
            KImageCropper(crop, photo, null, Modifier.fillMaxWidth().weight(1f).clip(innerShape).background(Color(0xFF101014)))
            KCropControls(crop)
        }
    }
}

@Composable
private fun CropNote(crop: KCropState) {
    val r = crop.result
    val n = crop.normalizedRect
    Note(
        "결과 ${r.outputWidth.roundToInt()}×${r.outputHeight.roundToInt()}px, 회전 ${r.rotation.roundToInt()}°" +
            (if (r.flipped) ", 뒤집힘" else "") +
            " · 정규화 (${"%.2f".format(n.left)}, ${"%.2f".format(n.top)}) ~ (${"%.2f".format(n.right)}, ${"%.2f".format(n.bottom)})",
    )
}

@Composable
private fun ScannerCard() {
    var run by remember { mutableIntStateOf(0) }
    var quad by remember { mutableStateOf<KQuad?>(null) }
    var locked by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(run) {
        if (run == 0) return@LaunchedEffect
        locked = false
        progress = 0f
        quad = null
        delay(500)
        // 손에 든 카메라처럼 흔들리다 점점 멈춘다.
        for (frame in 0 until 60) {
            val shake = (1f - frame / 60f) * 0.04f
            quad = paperQuad(frame * 0.35f, shake)
            delay(33)
        }
        locked = true
        for (step in 1..20) {
            progress = step / 20f
            delay(40)
        }
        delay(600)
        quad = null
        locked = false
        progress = 0f
    }
    DemoCard(
        DEMO_SOURCE,
        "문서 스캐너 덮개",
        "카메라 미리 보기 위에 얹어 찾은 문서를 표시합니다. 꼭짓점을 부드럽게 따라가다 안정되면 틀이 착 붙고 색이 바뀌며, 자동 촬영까지의 진행은 채움으로 보여 줍니다.",
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(3f / 4f).clip(innerShape)) {
            FakeCamera(quad, Modifier.fillMaxSize())
            KScannerOverlay(quad, frameAspect = 3f / 4f, Modifier.fillMaxSize(), locked = locked, progress = progress, guide = true)
        }
        KButton("스캔 흉내 내기", { run++ }, variant = KVariant.Tonal, size = KButtonSize.Small)
        Note(
            when {
                quad == null -> "문서를 찾는 중"
                locked -> "고정됨, 자동 촬영 ${(progress * 100).roundToInt()}%"
                else -> "문서 찾음"
            },
        )
    }
}

/** 책상 위 종이를 위에서 찍은 듯한 가짜 카메라 화면. [quad]가 있으면 그 자리에 종이를 그린다. */
@Composable
private fun FakeCamera(quad: KQuad?, modifier: Modifier) {
    val paper = quad ?: paperQuad(0f, 0f)
    Canvas(modifier) {
        drawRect(Brush.linearGradient(listOf(Color(0xFF4A3A2E), Color(0xFF2B211A))))
        drawPaper(paper)
    }
}

private fun DrawScope.drawPaper(quad: KQuad) {
    val points = quad.corners.map { Offset(it.x * size.width, it.y * size.height) }
    val path = Path().apply {
        moveTo(points[0].x, points[0].y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
        close()
    }
    drawPath(path, Color(0xFFF4F1EA))
    // 글줄
    for (i in 1..7) {
        val t = i / 9f
        val a = points[0] + (points[3] - points[0]) * t
        val b = points[1] + (points[2] - points[1]) * t
        drawLine(Color(0xFFB9B3A8), a + (b - a) * 0.12f, a + (b - a) * (if (i % 3 == 0) 0.6f else 0.88f), 3f)
    }
}

/** 조금 기울어진 종이 꼭짓점. [time]으로 흔들고 [shake]만큼 떨린다. */
private fun paperQuad(time: Float, shake: Float): KQuad {
    fun jitter(seed: Float) = Offset(sin(time * 2.1f + seed) * shake, cos(time * 1.7f + seed * 1.3f) * shake)
    return KQuad(
        Offset(0.2f, 0.18f) + jitter(0f),
        Offset(0.8f, 0.22f) + jitter(1f),
        Offset(0.84f, 0.8f) + jitter(2f),
        Offset(0.16f, 0.76f) + jitter(3f),
    )
}

@Composable
private fun QuadEditorCard() {
    val photo = remember { DeskPhoto() }
    var quad by remember { mutableStateOf(KQuad(Offset(0.24f, 0.2f), Offset(0.76f, 0.24f), Offset(0.8f, 0.82f), Offset(0.2f, 0.78f))) }
    val zoom = rememberKZoomCanvasState(maxScale = 4f)
    DemoCard(
        DEMO_SOURCE,
        "꼭짓점 맞추기",
        "찍은 뒤 자동으로 찾은 꼭짓점이 어긋나면 손잡이를 끌어 맞춥니다. 끄는 동안 손가락 위 돋보기로 꼭짓점 아래를 크게 봅니다. " +
            "두 손가락으로 벌려 확대해도 손잡이와 돋보기는 같은 크기입니다. 꼬이는 모양은 받지 않지만, 처음부터 잘못 찾은 모양은 끌어서 바로잡을 수 있습니다.",
    ) {
        KZoomCanvas(
            zoom,
            Modifier.fillMaxWidth().aspectRatio(3f / 4f).clip(innerShape).background(Color(0xFF101014)),
            doubleTapScale = 2f,
        ) {
            KQuadEditor(photo, quad, { quad = it }, Modifier.fillMaxSize())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KButton(
                "종이 모서리에 맞추기",
                { quad = KQuad(Offset(0.2f, 0.18f), Offset(0.8f, 0.22f), Offset(0.84f, 0.8f), Offset(0.16f, 0.76f)) },
                variant = KVariant.Tonal,
                size = KButtonSize.Small,
            )
            // 인식이 꼭짓점 하나를 안쪽에 잘못 찍은 경우. 오목한 모양이지만 그 꼭짓점을 끌어 고칠 수 있다.
            KButton(
                "잘못 찾은 모양",
                { quad = KQuad(Offset(0.2f, 0.18f), Offset(0.8f, 0.22f), Offset(0.45f, 0.4f), Offset(0.16f, 0.76f)) },
                variant = KVariant.Tonal,
                size = KButtonSize.Small,
            )
        }
    }
}

@Composable
private fun SeekBarCard() {
    var position by rememberSaveable { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf(false) }
    var scrubbing by remember { mutableStateOf(false) }
    LaunchedEffect(playing, scrubbing) {
        while (playing && !scrubbing && position < VIDEO_MS) {
            delay(100)
            position = (position + 100).coerceAtMost(VIDEO_MS)
        }
        if (position >= VIDEO_MS) playing = false
    }
    DemoCard(
        DEMO_SOURCE,
        "탐색 막대",
        "구간 경계에 틈이 있고, 끄는 동안 막대가 굵어지며 손잡이 위에 그 장면 미리 보기가 뜹니다. 아래 줄에는 경과·남은 시간과 지금 구간 이름이 나옵니다.",
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(innerShape).background(sceneBrush(position)))
        KSeekBar(
            position,
            VIDEO_MS,
            { position = it },
            Modifier.fillMaxWidth(),
            onSeekStart = { scrubbing = true },
            onValueChangeFinished = { scrubbing = false },
            bufferedMillis = (position + 40_000).coerceAtMost(VIDEO_MS),
            chapters = CHAPTERS,
            thumbnail = { ms -> Box(Modifier.size(width = 96.dp, height = 54.dp).background(sceneBrush(ms))) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            KButton(if (playing) "일시 정지" else "재생", {
                if (position >= VIDEO_MS) position = 0L
                playing = !playing
            }, variant = KVariant.Tonal, size = KButtonSize.Small)
            Note(if (scrubbing) "끄는 동안 재생을 멈춥니다" else "방향키는 5초씩 옮깁니다")
        }
    }
}

/** 시각마다 다른 색의 장면. 미리 보기와 큰 화면이 같은 색을 쓴다. */
private fun sceneBrush(ms: Long): Brush {
    val t = (ms.toFloat() / VIDEO_MS).coerceIn(0f, 1f)
    val a = lerp(Color(0xFF3B4BD8), Color(0xFFD8456B), t)
    val b = lerp(Color(0xFF16896B), Color(0xFFFFB74D), t)
    return Brush.linearGradient(listOf(a, b))
}

/** 해가 걸린 산 풍경 사진(가로 4:3). */
private class ScenePhoto : Painter() {
    override val intrinsicSize: Size = Size(1600f, 1200f)

    override fun DrawScope.onDraw() {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF2E7BFF), Color(0xFFFF9A62))))
        drawCircle(Color(0xFFFFE07A), size.minDimension * 0.1f, Offset(size.width * 0.7f, size.height * 0.36f))
        ridge(listOf(0.66f, 0.44f, 0.62f, 0.48f, 0.6f, 0.52f), Color(0xFF3D4E9E))
        ridge(listOf(0.84f, 0.7f, 0.78f, 0.64f, 0.76f, 0.7f), Color(0xFF1F7A5A))
        // 수평이 살짝 기운 호수 선이라 기울기 다이얼로 바로잡아 볼 수 있다.
        drawLine(
            Color.White.copy(alpha = 0.7f),
            Offset(0f, size.height * 0.88f),
            Offset(size.width, size.height * 0.84f),
            size.height * 0.008f,
        )
    }

    private fun DrawScope.ridge(peaks: List<Float>, color: Color) {
        val path = Path()
        path.moveTo(0f, size.height * peaks.first())
        peaks.forEachIndexed { i, y -> path.lineTo(size.width * i / (peaks.size - 1), size.height * y) }
        path.lineTo(size.width, size.height)
        path.lineTo(0f, size.height)
        path.close()
        drawPath(path, color)
    }
}

/** 책상 위 종이를 찍은 사진(세로 3:4). */
private class DeskPhoto : Painter() {
    override val intrinsicSize: Size = Size(1200f, 1600f)

    override fun DrawScope.onDraw() {
        drawRect(Brush.linearGradient(listOf(Color(0xFF5A4636), Color(0xFF2E241C))))
        drawPaper(KQuad(Offset(0.2f, 0.18f), Offset(0.8f, 0.22f), Offset(0.84f, 0.8f), Offset(0.16f, 0.76f)))
    }
}

/** 설명 글보다 흐린 작은 글 */
@Composable
private fun Note(text: String) {
    Label(text, 13, color = LocalKineticaContentColor.current.copy(alpha = 0.6f))
}

private const val VIDEO_MS = 225_000L

private val CHAPTERS = listOf(
    KSeekChapter(0, "오프닝"),
    KSeekChapter(32_000, "재료 손질"),
    KSeekChapter(95_000, "볶기"),
    KSeekChapter(150_000, "담기"),
    KSeekChapter(198_000, "맛보기"),
)

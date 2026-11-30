// 간격, 크기, 색 같은 화면 모양 값과 가짜 사진의 좌표는 그 자리에서 읽는 편이 낫다.
@file:Suppress("MagicNumber")

package com.naury.kinetica.showcase

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.naury.kinetica.ui.KButton
import com.naury.kinetica.ui.KButtonSize
import com.naury.kinetica.ui.KFullScreenModal
import com.naury.kinetica.ui.KIcons
import com.naury.kinetica.ui.KResizeMode
import com.naury.kinetica.ui.KTransform
import com.naury.kinetica.ui.KTransformBox
import com.naury.kinetica.ui.KVariant
import com.naury.kinetica.ui.KZoomCanvas
import com.naury.kinetica.ui.KZoomCanvasState
import com.naury.kinetica.ui.LocalKineticaContentColor
import com.naury.kinetica.ui.rememberKZoomCanvasState
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private const val DEMO_SOURCE = "LayerEditDemos.kt"

/** 사진 위 스티커와 글자 층 편집: 확대 캔버스와 변환 상자. */
internal fun LazyListScope.layerEditDemos() {
    item { LayerEditorCard() }
}

/** 편집 층 하나. 좌표는 캔버스 내용 좌표(px)다. */
private class DemoLayer(val id: Int, val kind: LayerKind, val transform: KTransform) {
    fun with(next: KTransform) = DemoLayer(id, kind, next)
}

// 접고 펴면 화면이 다시 만들어지므로 층 배치를 숫자 목록으로 저장해 둔다.
private val LayersSaver = listSaver<SnapshotStateList<DemoLayer>, Float>(
    save = { list ->
        list.flatMap { l ->
            val t = l.transform
            listOf(l.id.toFloat(), l.kind.ordinal.toFloat(), t.offset.x, t.offset.y, t.scaleX, t.scaleY, t.rotation)
        }
    },
    restore = { flat ->
        flat.chunked(LAYER_FIELDS).map { f ->
            DemoLayer(f[0].toInt(), LayerKind.entries[f[1].toInt()], KTransform(Offset(f[2], f[3]), f[4], f[5], f[6]))
        }.toMutableStateList()
    },
)

private const val LAYER_FIELDS = 7

private const val LAYER_EDIT_NOTE =
    "스티커를 끌어 옮기고 모서리 손잡이로 지우기, 돌리기, 크기, 복제를 합니다. 두 손가락으로 스티커를 벌리면 스티커가, 빈 곳을 벌리면 화면이 커집니다. " +
        "스티커를 끄는 도중 다른 손가락을 빈 곳에 대면 화면 확대로 넘어갑니다. 사각형은 변 손잡이로 가로와 세로를 따로 늘이고, 선택된 글자를 다시 누르면 문구가 바뀝니다. " +
        "빈 곳을 길게 누르면 별을 붙입니다. 손잡이는 화면 가장자리와 위쪽 배율 표시 아래로 숨지 않습니다."

private enum class LayerKind(val label: String) { Heart("하트 스티커"), Star("별 스티커"), Caption("글자"), Panel("사각형 도형") }

/** 선택된 글자 층을 다시 누를 때마다 바뀌는 문구. 글자 고치기 화면 대신 쓴다. */
private val CAPTIONS = listOf("오늘의 산책", "노을이 예뻐요", "다음엔 바다로")

@Composable
private fun LayerEditorCard() {
    val px = LocalDensity.current.density
    val layers = rememberSaveable(saver = LayersSaver) {
        listOf(
            DemoLayer(1, LayerKind.Caption, KTransform(Offset(180f, 60f) * px, rotation = -4f)),
            DemoLayer(2, LayerKind.Heart, KTransform(Offset(110f, 170f) * px, scale = 1.1f, rotation = -12f)),
            DemoLayer(3, LayerKind.Star, KTransform(Offset(260f, 180f) * px, scale = 0.9f, rotation = 10f)),
            DemoLayer(4, LayerKind.Panel, KTransform(Offset(300f, 60f) * px, scaleX = 0.9f, scaleY = 0.6f, rotation = 0f)),
        ).toMutableStateList()
    }
    var caption by rememberSaveable { mutableIntStateOf(0) }
    var selected by rememberSaveable { mutableStateOf<Int?>(2) }
    var nextId by rememberSaveable { mutableIntStateOf(5) }
    var editing by rememberSaveable { mutableStateOf(false) }
    val inline = rememberKZoomCanvasState(maxScale = 6f)
    val full = rememberKZoomCanvasState(maxScale = 8f)
    val editor = LayerEditor(
        layers = layers,
        selected = selected,
        onSelect = { selected = it },
        onDuplicate = { layer ->
            val copy = DemoLayer(nextId, layer.kind, layer.transform.copy(offset = layer.transform.offset + Offset(20f, 20f) * px))
            nextId++
            layers += copy
            selected = copy.id
        },
        onDelete = { layer ->
            layers.removeAll { it.id == layer.id }
            if (selected == layer.id) selected = null
        },
        caption = CAPTIONS[caption % CAPTIONS.size],
        onEditCaption = { caption++ },
        onAddStar = { at ->
            layers += DemoLayer(nextId, LayerKind.Star, KTransform(at, scale = 0.8f))
            selected = nextId++
        },
    )
    DemoCard(
        DEMO_SOURCE,
        "레이어 편집",
        LAYER_EDIT_NOTE,
    ) {
        LayerCanvas(inline, editor, Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(innerShape))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            KButton("전체 화면에서 편집", { editing = true }, variant = KVariant.Tonal, size = KButtonSize.Small)
            Box(Modifier.weight(1f)) { LayerNote(editor) }
        }
    }
    KFullScreenModal(editing, { editing = false }, dragToDismiss = false, title = "레이어 편집") {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { LayerNote(editor) }
                KButton("완료", { editing = false }, size = KButtonSize.Small)
            }
            LayerCanvas(full, editor, Modifier.fillMaxWidth().weight(1f).clip(innerShape), padding = 24.dp)
        }
    }
}

@Suppress("LongParameterList")
private class LayerEditor(
    val layers: MutableList<DemoLayer>,
    val selected: Int?,
    val onSelect: (Int?) -> Unit,
    val onDuplicate: (DemoLayer) -> Unit,
    val onDelete: (DemoLayer) -> Unit,
    val caption: String,
    val onEditCaption: () -> Unit,
    val onAddStar: (Offset) -> Unit,
) {
    /** TalkBack 사용자가 손잡이 없이 다른 층으로 넘어가게 하는 동작. */
    fun nextLayer(after: DemoLayer): CustomAccessibilityAction = CustomAccessibilityAction("다음 층 선택") {
        val index = layers.indexOfFirst { it.id == after.id }
        val next = layers.getOrNull((index + 1) % layers.size)
        if (next != null) onSelect(next.id)
        next != null
    }

    fun update(id: Int, next: KTransform) {
        val index = layers.indexOfFirst { it.id == id }
        if (index >= 0) layers[index] = layers[index].with(next)
    }
}

@Composable
private fun LayerCanvas(zoom: KZoomCanvasState, editor: LayerEditor, modifier: Modifier, padding: Dp = 0.dp) {
    val scope = rememberCoroutineScope()
    KZoomCanvas(
        zoom,
        modifier.background(Color(0xFF101014)),
        contentSize = DpSize(360.dp, 270.dp),
        contentPadding = padding,
        // 두 번 탭 확대의 첫 탭에 선택이 풀리지 않게 한 번 탭에서만 푼다.
        onSingleTap = { editor.onSelect(null) },
        onLongPress = { at -> editor.onAddStar(at) },
        overlay = {
            Row(
                Modifier.align(Alignment.TopStart).padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 덮개 층은 확대되지 않으므로 배율 표시는 늘 같은 크기로 보인다.
                Box(Modifier.background(Color.Black.copy(alpha = 0.55f), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Label("${(zoom.scale * 100).roundToInt()}%", 12, FontWeight.SemiBold, color = Color.White)
                }
                if (zoom.isZoomed) {
                    KButton("맞추기", { scope.launch { zoom.animateToFit() } }, variant = KVariant.Tonal, size = KButtonSize.Small)
                }
            }
        },
    ) {
        Canvas(Modifier.fillMaxSize()) { drawWalkPhoto() }
        for (layer in editor.layers.toList()) {
            key(layer.id) {
                KTransformBox(
                    layer.transform,
                    { next -> editor.update(layer.id, next) },
                    layer.kind.label,
                    Modifier.fillMaxSize(),
                    selected = editor.selected == layer.id,
                    onSelect = { editor.onSelect(layer.id) },
                    onDelete = { editor.onDelete(layer) },
                    onDuplicate = { editor.onDuplicate(layer) },
                    onTap = if (layer.kind == LayerKind.Caption) editor.onEditCaption else null,
                    resizeMode = if (layer.kind == LayerKind.Panel) KResizeMode.Free else KResizeMode.Uniform,
                    // 글자 층은 너무 작아지면 읽을 수 없다.
                    minScale = if (layer.kind == LayerKind.Caption) 0.5f else 0.3f,
                    maxScale = 4f,
                    hitSlop = 12.dp,
                    // 위쪽 배율 표시 줄 아래로 손잡이가 숨지 않게 한다.
                    handleInsets = PaddingValues(top = 44.dp),
                    extraActions = listOf(editor.nextLayer(layer)),
                ) { LayerContent(layer.kind, editor.caption) }
            }
        }
    }
}

@Composable
private fun LayerContent(kind: LayerKind, caption: String) {
    when (kind) {
        LayerKind.Heart -> StickerBadge(KIcons.Heart, Color(0xFFFF4D6D))

        LayerKind.Star -> StickerBadge(KIcons.Star, Color(0xFFFFB020))

        LayerKind.Caption -> Box(
            Modifier.background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(10.dp)).padding(horizontal = 14.dp, vertical = 6.dp),
        ) { Label(caption, 20, FontWeight.Bold, color = Color(0xFF1F1F24)) }

        LayerKind.Panel -> Box(
            Modifier
                .size(120.dp, 80.dp)
                .background(Color(0xFF3D7BFF).copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
        )
    }
}

@Composable
private fun StickerBadge(icon: ImageVector, color: Color) {
    Box(Modifier.size(64.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
        Image(rememberVectorPainter(icon), null, Modifier.size(34.dp), colorFilter = ColorFilter.tint(Color.White))
    }
}

@Composable
private fun LayerNote(editor: LayerEditor) {
    val layer = editor.layers.firstOrNull { it.id == editor.selected }
    val text = if (layer == null) {
        "빈 곳을 누르면 선택이 풀립니다. 층 ${editor.layers.size}개"
    } else {
        "${layer.kind.label}: ${sizeText(layer.transform)}, 회전 ${layer.transform.rotation.roundToInt()}°"
    }
    Label(text, 13, color = LocalKineticaContentColor.current.copy(alpha = 0.6f))
}

private fun sizeText(t: KTransform): String = if (t.isUniform) {
    "크기 ${(t.scale * 100).roundToInt()}%"
} else {
    "너비 ${(t.scaleX * 100).roundToInt()}%, 높이 ${(t.scaleY * 100).roundToInt()}%"
}

/** 노을 진 산책길 사진. */
private fun DrawScope.drawWalkPhoto() {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF6A5ACD), Color(0xFFFF8C69), Color(0xFFFFD29A))))
    drawCircle(Color(0xFFFFF1B8), size.minDimension * 0.12f, Offset(size.width * 0.72f, size.height * 0.42f))
    val hill = Path().apply {
        moveTo(0f, size.height * 0.7f)
        cubicTo(size.width * 0.3f, size.height * 0.55f, size.width * 0.6f, size.height * 0.8f, size.width, size.height * 0.62f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(hill, Color(0xFF2F5D50))
    val road = Path().apply {
        moveTo(size.width * 0.46f, size.height)
        lineTo(size.width * 0.54f, size.height * 0.7f)
        lineTo(size.width * 0.58f, size.height * 0.7f)
        lineTo(size.width * 0.7f, size.height)
        close()
    }
    drawPath(road, Color(0xFFE9D8B4))
}

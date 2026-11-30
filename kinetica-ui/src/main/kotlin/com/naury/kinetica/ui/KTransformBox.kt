package com.naury.kinetica.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * 편집 항목(스티커, 글자, 이미지 층) 둘레의 변환 상자. [content]를 [transform]의 자리, 배율, 회전으로 그리고,
 * 선택되어 있으면 틀과 손잡이 네 개를 띄운다. 시작 쪽 위는 지우기, 끝 쪽 위는 돌리기, 끝 쪽 아래는 크기, 시작 쪽 아래는 복제다.
 * 몸체를 한 손가락으로 끌면 옮기고, 두 손가락으로 벌리고 돌리면 크기와 회전을 함께 바꾼다. 돌릴 때 90도 배수 가까이에서 멈춘다.
 *
 * [KZoomCanvas] 안에 두면 캔버스 배율을 읽어 손잡이, 선 굵기, 누르는 자리(48dp)를 확대와 상관없이 화면에서 같은 크기로 지키고,
 * 끄는 동안 캔버스가 옮기거나 확대하지 않게 손을 잡는다. 캔버스 밖에서 바깥 확대를 따로 쓰면 [canvasScale]을 넘긴다.
 *
 * 상자는 부모 크기를 다 차지하지만 손을 받는 곳은 항목과 손잡이뿐이라, 빈 곳 터치는 아래 항목이나 캔버스로 간다.
 * 여러 항목을 겹쳐 두면 위에 그린 것이 먼저 받는다. 키보드는 방향키로 옮기고(Shift는 10배), +, - 키로 크기, [ ] 키로 돌리기,
 * Delete 키로 지우기, Ctrl+D로 복제한다. TalkBack은 같은 일을 사용자 정의 동작으로 한다.
 *
 * ```kotlin
 * var sticker by rememberSaveable(stateSaver = KTransform.Saver) { mutableStateOf(KTransform(Offset(300f, 400f))) }
 * KTransformBox(sticker, { sticker = it }, "하트 스티커", Modifier.fillMaxSize(), onDelete = ::remove) {
 *     Image(heart, null, Modifier.size(96.dp))
 * }
 * ```
 *
 * @param transform 지금 자리, 배율, 회전. 좌표는 이 상자 왼쪽 위 기준 px다.
 * @param onTransform 끄는 동안과 키보드, TalkBack으로 바꿀 때마다 새 값을 받는다. 배율은 [minScale]..[maxScale] 안이고 회전은 -180 이상 180 미만이다.
 * @param contentDescription TalkBack이 읽는 이름. null이면 [content] 안 글자와 이름을 모아 읽는다.
 * @param modifier 보통 부모를 채우는 `Modifier.fillMaxSize()`를 준다. [transform] 좌표의 원점이 이 상자 왼쪽 위다.
 * @param selected false면 틀과 손잡이를 숨긴다. 몸체를 누르면 [onSelect]를 부르고, 끌면 그대로 옮긴다.
 * @param onSelect 선택되지 않은 항목을 누르거나 TalkBack으로 고를 때 불린다.
 * @param onTransformFinished 손을 떼거나 키보드, TalkBack으로 한 번 바꾼 뒤 불린다. 실행 취소 기록을 남기는 데 쓴다.
 * @param onDelete null이 아니면 지우기 손잡이와 동작을 둔다.
 * @param onDuplicate null이 아니면 복제 손잡이와 동작을 둔다.
 * @param enabled false면 손, 키보드, TalkBack으로 바꿀 수 없다. 선택 틀은 그대로 그린다.
 * @param resizable false면 크기 손잡이와 크기 동작을 두지 않고 두 손가락으로도 키우지 않는다.
 * @param rotatable false면 돌리기 손잡이와 돌리기 동작을 두지 않고 두 손가락으로도 돌리지 않는다.
 * @param minScale 가장 작은 배율. 0보다 커야 하며 아니면 [IllegalArgumentException]을 던진다.
 * @param maxScale 가장 큰 배율. [minScale]보다 작으면 [IllegalArgumentException]을 던진다.
 * @param canvasScale 바깥 확대 배율(화면 px 대 이 상자 px). NaN이면 감싼 [KZoomCanvas]의 배율을 쓰고, 캔버스가 없으면 1이다.
 * @param color 틀 색
 * @param content 항목. 본래 크기로 재므로 `Modifier.size`처럼 스스로 크기를 정해야 한다.
 */
@Composable
public fun KTransformBox(
    transform: KTransform,
    onTransform: (KTransform) -> Unit,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    selected: Boolean = true,
    onSelect: (() -> Unit)? = null,
    onTransformFinished: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onDuplicate: (() -> Unit)? = null,
    enabled: Boolean = true,
    resizable: Boolean = true,
    rotatable: Boolean = true,
    minScale: Float = DEFAULT_MIN_SCALE,
    maxScale: Float = DEFAULT_MAX_SCALE,
    canvasScale: Float = Float.NaN,
    color: Color = KineticaTheme.colors.accent,
    content: @Composable () -> Unit,
) {
    require(minScale > 0f && minScale.isFinite()) { "minScale은 0보다 큰 유한한 값이어야 합니다: $minScale" }
    require(maxScale >= minScale && maxScale.isFinite()) { "maxScale은 minScale 이상이어야 합니다: $maxScale < $minScale" }
    val model = remember { TransformBoxModel() }
    val bodyCoords = remember { CoordinatesHolder() }
    model.transform = transform
    model.onTransform = onTransform
    model.onFinished = onTransformFinished
    model.onSelect = onSelect
    model.selected = selected
    model.minScale = minScale
    model.maxScale = maxScale
    model.canvas = LocalZoomCanvasState.current
    model.fixedCanvasScale = canvasScale
    model.haptics = kHapticFeedback()
    model.deleteAction = onDelete
    model.duplicateAction = onDuplicate
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val handles = visibleHandles(enabled && selected, onDelete != null, rotatable, resizable, onDuplicate != null)
    val icons = rememberHandleIcons()
    val step = with(LocalDensity.current) { KEY_MOVE_STEP.toPx() }
    val labels = transformLabels(transform, KEY_ROTATE_STEP)
    val access = TransformAccess(enabled, resizable, rotatable, onDelete, onDuplicate, step)
    Layout(
        content = {
            TransformChrome(model, handles, rtl, color, icons) {
                Box(
                    Modifier
                        .layoutId(BODY_ID)
                        .transformBody(model, bodyCoords, access, labels, contentDescription)
                        .drawWithContent {
                            drawContent()
                            if (selected) drawFrame(color, model.canvasScale)
                        }
                        .itemScale(model),
                ) { content() }
            }
        },
        modifier = modifier.onPlaced { model.root = it },
    ) { measurables, constraints ->
        val chrome = measurables.first().measure(Constraints())
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
        val height = if (constraints.hasBoundedHeight) constraints.maxHeight else constraints.minHeight
        layout(width, height) {
            // 자리와 회전은 그리기 층에서만 바꿔 손가락을 따라가는 동안 다시 배치하지 않는다. 좌표는 레이아웃 방향과 상관없이 왼쪽 위 기준이다.
            chrome.placeWithLayer(0, 0) {
                val t = model.transform
                translationX = t.offset.x - chrome.width / 2f
                translationY = t.offset.y - chrome.height / 2f
                rotationZ = t.rotation
            }
        }
    }
}

/** 띄울 손잡이. 그리는 순서가 곧 위에 놓이는 순서다. */
private fun visibleHandles(shown: Boolean, delete: Boolean, rotate: Boolean, resize: Boolean, duplicate: Boolean): List<HandleSpot> =
    if (!shown) {
        emptyList()
    } else {
        listOfNotNull(
            HandleSpot.Delete.takeIf { delete },
            HandleSpot.Rotate.takeIf { rotate },
            HandleSpot.Resize.takeIf { resize },
            HandleSpot.Duplicate.takeIf { duplicate },
        )
    }

/** 키보드와 TalkBack이 할 수 있는 일. */
private class TransformAccess(
    val enabled: Boolean,
    val resizable: Boolean,
    val rotatable: Boolean,
    val onDelete: (() -> Unit)?,
    val onDuplicate: (() -> Unit)?,
    val step: Float,
)

/** 몸체와 손잡이를 놓는 층. 손잡이 누르는 자리 절반만큼 몸체 둘레를 넓혀 손잡이가 층 밖으로 나가지 않게 한다. */
@Composable
private fun TransformChrome(
    model: TransformBoxModel,
    handles: List<HandleSpot>,
    rtl: Boolean,
    color: Color,
    icons: HandleIcons,
    body: @Composable () -> Unit,
) {
    Layout(
        content = {
            body()
            for (spot in handles) TransformHandle(model, spot, color, icons)
        },
    ) { measurables, _ ->
        val half = (HANDLE_TOUCH.toPx() / model.canvasScale / 2f).roundToInt().coerceAtLeast(1)
        val bodyMeasurable = measurables.first { it.layoutId == BODY_ID }
        val bodyPlaceable = bodyMeasurable.measure(Constraints())
        val handleConstraints = Constraints.fixed(half * 2, half * 2)
        val placed = measurables.filter { it.layoutId is HandleSpot }.map { it.layoutId as HandleSpot to it.measure(handleConstraints) }
        val bw = bodyPlaceable.width
        val bh = bodyPlaceable.height
        layout(bw + half * 2, bh + half * 2) {
            bodyPlaceable.place(half, half)
            for ((spot, p) in placed) {
                val corner = spot.corner(rtl)
                p.place((corner.x * bw).roundToInt(), (corner.y * bh).roundToInt())
            }
        }
    }
}

/** 손잡이 하나. 그림은 화면 크기를 지키도록 캔버스 배율로 나눠 그린다. TalkBack에는 몸체 동작으로 같은 일을 주므로 따로 드러내지 않는다. */
@Composable
private fun TransformHandle(model: TransformBoxModel, spot: HandleSpot, color: Color, icons: HandleIcons) {
    val holder = remember { CoordinatesHolder() }
    val gesture: Modifier = when (spot) {
        HandleSpot.Delete -> Modifier.pointerInput(model) { transformTapGestures(model) { model.deleteAction?.invoke() } }

        HandleSpot.Duplicate -> Modifier.pointerInput(model) { transformTapGestures(model) { model.duplicateAction?.invoke() } }

        HandleSpot.Rotate, HandleSpot.Resize -> Modifier.pointerInput(model, spot) {
            transformHandleGestures(model, spot) { holder.coords }
        }
    }
    Box(
        Modifier
            .layoutId(spot)
            .onPlaced { holder.coords = it }
            .then(gesture)
            .drawBehind { drawHandle(spot, model.active == spot, color, icons, model.canvasScale) },
    )
}

internal class CoordinatesHolder {
    var coords: LayoutCoordinates? = null
}

/** [content]를 본래 크기로 재고 [KTransform.scale]배 크기를 차지한다. 그림은 층에서 키워 글자와 벡터가 흐려지지 않는다. */
private fun Modifier.itemScale(model: TransformBoxModel): Modifier = layout { measurable, _ ->
    val p = measurable.measure(Constraints())
    val s = model.transform.scale
    val w = (p.width * s).roundToInt().coerceAtLeast(1)
    val h = (p.height * s).roundToInt().coerceAtLeast(1)
    layout(w, h) {
        p.placeWithLayer((w - p.width) / 2, (h - p.height) / 2) {
            scaleX = s
            scaleY = s
        }
    }
}

private fun Modifier.transformBody(
    model: TransformBoxModel,
    holder: CoordinatesHolder,
    access: TransformAccess,
    labels: TransformLabels,
    name: String?,
): Modifier {
    val pinch = access.resizable || access.rotatable
    val describe: SemanticsPropertyReceiver.() -> Unit = {
        if (name != null) contentDescription = name
        stateDescription = labels.state
        selected = model.selected
        if (access.enabled) {
            val select = model.onSelect
            if (!model.selected && select != null) {
                onClick(labels.select) {
                    select()
                    true
                }
            }
            customActions = transformActions(model, access, labels).kFitted()
        }
    }
    // focusable을 clearAndSetSemantics 뒤에 두면 포커스 요청 동작까지 지워진다.
    return this
        .onPlaced { holder.coords = it }
        .then(
            if (access.enabled) {
                Modifier.pointerInput(model, pinch) {
                    transformBodyGestures(model, { holder.coords }, pinch)
                }
            } else {
                Modifier
            },
        )
        .focusable(access.enabled)
        .onKeyEvent { event -> access.enabled && event.type == KeyEventType.KeyDown && transformKey(model, access, event) }
        .then(
            if (name !=
                null
            ) {
                Modifier.clearAndSetSemantics(describe)
            } else {
                Modifier.semantics(mergeDescendants = true, properties = describe)
            },
        )
}

private fun transformActions(model: TransformBoxModel, access: TransformAccess, labels: TransformLabels): List<CustomAccessibilityAction> =
    buildList {
        labels.moves.forEachIndexed { i, label -> add(CustomAccessibilityAction(label) { model.nudge(MOVE_DIRECTIONS[i], access.step) }) }
        if (access.resizable) {
            add(CustomAccessibilityAction(labels.bigger) { model.scaleStep(KEY_SCALE_STEP) })
            add(CustomAccessibilityAction(labels.smaller) { model.scaleStep(1f / KEY_SCALE_STEP) })
        }
        if (access.rotatable) {
            add(CustomAccessibilityAction(labels.rotateLeft) { model.rotateStep(-KEY_ROTATE_STEP) })
            add(CustomAccessibilityAction(labels.rotateRight) { model.rotateStep(KEY_ROTATE_STEP) })
        }
        access.onDuplicate?.let { action -> add(CustomAccessibilityAction(labels.duplicate) { runAction(action) }) }
        access.onDelete?.let { action -> add(CustomAccessibilityAction(labels.delete) { runAction(action) }) }
    }

private fun transformKey(model: TransformBoxModel, access: TransformAccess, event: KeyEvent): Boolean {
    val move = MOVE_KEYS.indexOf(event.key)
    if (move >= 0) return model.nudge(MOVE_DIRECTIONS[move], if (event.isShiftPressed) access.step * SHIFT_MULTIPLIER else access.step)
    val command = event.isCtrlPressed || event.isMetaPressed
    return when {
        event.key == Key.D && command -> access.onDuplicate?.let(::runAction) ?: false
        event.key == Key.Delete || event.key == Key.Backspace -> access.onDelete?.let(::runAction) ?: false
        else -> shapeKey(model, access, event.key)
    }
}

private fun shapeKey(model: TransformBoxModel, access: TransformAccess, key: Key): Boolean = when {
    key in BIGGER_KEYS && access.resizable -> model.scaleStep(KEY_SCALE_STEP)
    key in SMALLER_KEYS && access.resizable -> model.scaleStep(1f / KEY_SCALE_STEP)
    key == Key.LeftBracket && access.rotatable -> model.rotateStep(-KEY_ROTATE_STEP)
    key == Key.RightBracket && access.rotatable -> model.rotateStep(KEY_ROTATE_STEP)
    else -> false
}

private fun runAction(action: () -> Unit): Boolean {
    action()
    return true
}

/** 몸체 둘레 틀. 밝은 사진에서도 보이게 바깥에 옅은 어두운 선을 한 번 더 긋는다. */
private fun DrawScope.drawFrame(color: Color, canvasScale: Float) {
    val line = FRAME_LINE.toPx() / canvasScale
    val halo = line * 2f
    val haloSize = Size(size.width + line * 2, size.height + line * 2)
    drawRect(Color.Black.copy(alpha = FRAME_HALO_ALPHA), Offset(-line, -line), haloSize, style = Stroke(halo))
    drawRect(color, Offset(-line / 2f, -line / 2f), Size(size.width + line, size.height + line), style = Stroke(line))
}

/** 손잡이의 왼쪽 위가 몸체 크기에 대해 놓이는 비율. RTL이면 시작과 끝이 바뀐다. */
private fun HandleSpot.corner(rtl: Boolean): Offset {
    val start = if (rtl) 1f else 0f
    val end = 1f - start
    return when (this) {
        HandleSpot.Delete -> Offset(start, 0f)
        HandleSpot.Rotate -> Offset(end, 0f)
        HandleSpot.Resize -> Offset(end, 1f)
        HandleSpot.Duplicate -> Offset(start, 1f)
    }
}

private const val BODY_ID = "kinetica-transform-body"
private const val KEY_SCALE_STEP = 1.1f
private const val KEY_ROTATE_STEP = 15f
private const val SHIFT_MULTIPLIER = 10f
private const val FRAME_HALO_ALPHA = 0.28f
private val KEY_MOVE_STEP = 8.dp
private val HANDLE_TOUCH = 48.dp
private val FRAME_LINE = 1.5.dp
private val MOVE_KEYS = listOf(Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight)
private val MOVE_DIRECTIONS = listOf(Offset(0f, -1f), Offset(0f, 1f), Offset(-1f, 0f), Offset(1f, 0f))
private val BIGGER_KEYS = setOf(Key.Plus, Key.Equals, Key.NumPadAdd)
private val SMALLER_KEYS = setOf(Key.Minus, Key.NumPadSubtract)

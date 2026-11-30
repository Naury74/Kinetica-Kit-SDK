package com.naury.kinetica.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * 편집 항목(스티커, 글자, 이미지 층) 둘레의 변환 상자. [content]를 [transform]의 자리, 배율, 회전으로 그리고,
 * 선택되어 있으면 틀과 손잡이를 띄운다. 시작 쪽 위는 지우기, 끝 쪽 위는 돌리기, 끝 쪽 아래는 크기, 시작 쪽 아래는 복제이고,
 * [resizeMode]가 [KResizeMode.Free]면 네 변 가운데에 변 손잡이가 더 생긴다.
 * 몸체를 한 손가락으로 끌면 옮기고, 두 손가락으로 벌리고 돌리면 크기와 회전을 함께 바꾼다. 돌릴 때 90도 배수 가까이에서 멈춘다.
 *
 * [KZoomCanvas] 안에 두면 캔버스 배율을 읽어 손잡이, 선 굵기, 누르는 자리(48dp)를 확대와 상관없이 화면에서 같은 크기로 지키고,
 * 끄는 동안 캔버스가 옮기거나 확대하지 않게 손을 잡는다. 끄는 도중 캔버스가 두 번째 손가락으로 손을 넘겨받으면 그때까지 바꾼 값으로
 * 끌기를 끝내고 [onTransformFinished]를 부른다. 캔버스 밖에서 바깥 확대를 따로 쓰면 [canvasScale]을 넘긴다.
 *
 * 손잡이는 보이는 영역 안으로 당겨 놓는다. 보이는 영역은 캔버스 안이면 화면에 보이는 캔버스, 밖이면 이 상자이고, [handleInsets]만큼 더 줄일 수 있다.
 * 그래서 항목이 화면 가장자리에 붙거나 확대해서 모서리가 화면 밖으로 나가도 손잡이를 잡을 수 있다.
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
 * @param onTransform 끄는 동안과 키보드, TalkBack으로 바꿀 때마다 새 값을 받는다. 두 축 배율은 [minScale]..[maxScale] 안이고 회전은 -180 이상 180 미만이다.
 * @param contentDescription TalkBack이 읽는 이름. null이면 [content] 안 글자와 이름을 모아 읽는다.
 * @param modifier 보통 부모를 채우는 `Modifier.fillMaxSize()`를 준다. [transform] 좌표의 원점이 이 상자 왼쪽 위다.
 * @param selected false면 틀과 손잡이를 숨긴다. 몸체를 누르면 [onSelect]를 부르고, 끌면 그대로 옮긴다.
 * @param onSelect 선택되지 않은 항목을 누르거나 TalkBack으로 고를 때 불린다.
 * @param onTransformFinished 손을 떼거나 키보드, TalkBack으로 한 번 바꾼 뒤 불린다. 실행 취소 기록을 남기는 데 쓴다.
 * @param onDelete null이 아니면 지우기 손잡이와 동작을 둔다.
 * @param onDuplicate null이 아니면 복제 손잡이와 동작을 둔다.
 * @param onTap 이미 선택된 항목의 몸체를 움직이지 않고 탭하면 불린다. 선택된 글자를 다시 눌러 고치는 데 쓴다.
 *   선택되지 않은 항목을 탭하면 [onSelect]만 부른다. [onDoubleTap]이 있으면 두 번 탭이 아닐 때만, 두 번 탭 대기 시간 뒤에 불린다.
 * @param onDoubleTap 몸체를 두 번 탭하면 불린다. 선택되지 않은 항목이면 첫 탭이 선택을 알린다.
 * @param enabled false면 손, 키보드, TalkBack으로 바꿀 수 없다. 선택 틀은 그대로 그린다.
 * @param resizeHandles false면 크기 손잡이와 변 손잡이를 두지 않는다.
 * @param pinchToScale false면 두 손가락으로 크기를 바꾸지 않는다. [resizeHandles]와 함께 false면 키보드와 TalkBack의 크기 동작도 없다.
 * @param rotateHandle false면 돌리기 손잡이를 두지 않는다.
 * @param pinchToRotate false면 두 손가락으로 돌리지 않는다. [rotateHandle]과 함께 false면 키보드와 TalkBack의 돌리기 동작도 없다.
 *   [pinchToScale]과 함께 false면 두 번째 손가락을 받지 않아 [KZoomCanvas]가 넘겨받아 확대한다.
 * @param resizeMode 크기 손잡이가 비율을 지킬지, 가로와 세로를 따로 바꿀지
 * @param minScale 축마다 가장 작은 배율. 0보다 커야 하며 아니면 [IllegalArgumentException]을 던진다.
 * @param maxScale 축마다 가장 큰 배율. [minScale]보다 작으면 [IllegalArgumentException]을 던진다.
 * @param hitSlop 몸체 둘레로 손을 더 받는 폭. 화면에서 이만큼 바깥을 눌러도 몸체를 잡는다. 작은 스티커를 잡기 쉽게 한다. 음수면 0으로 본다.
 * @param handleInsets 손잡이를 둘 영역을 보이는 영역에서 줄이는 화면 여백. 캔버스 위에 떠 있는 버튼 아래로 손잡이가 숨지 않게 한다.
 * @param extraActions 몸체에 더할 TalkBack 사용자 정의 동작. 다음 항목, 글자 고치기, 앞으로 가져오기처럼 호스트가 정한 일이다.
 *   상자의 동작보다 앞에 놓이고, 노드 하나의 한도 [KAccessibilityActions.MAX_PER_NODE]를 넘으면 상자의 동작은 지키고 넘치는 이 목록 끝을 버린다.
 * @param canvasScale 바깥 확대 배율(화면 px 대 이 상자 px). NaN이면 감싼 [KZoomCanvas]의 배율을 쓰고, 캔버스가 없으면 1이다.
 * @param color 틀 색
 * @param content 항목. 본래 크기로 재므로 `Modifier.size`처럼 스스로 크기를 정해야 한다.
 */
@Suppress("LongMethod")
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
    onTap: (() -> Unit)? = null,
    onDoubleTap: (() -> Unit)? = null,
    enabled: Boolean = true,
    resizeHandles: Boolean = true,
    pinchToScale: Boolean = true,
    rotateHandle: Boolean = true,
    pinchToRotate: Boolean = true,
    resizeMode: KResizeMode = KResizeMode.Uniform,
    minScale: Float = DEFAULT_MIN_SCALE,
    maxScale: Float = DEFAULT_MAX_SCALE,
    hitSlop: Dp = 0.dp,
    handleInsets: PaddingValues = PaddingValues(0.dp),
    extraActions: List<CustomAccessibilityAction> = emptyList(),
    canvasScale: Float = Float.NaN,
    color: Color = KineticaTheme.colors.accent,
    content: @Composable () -> Unit,
) {
    require(minScale > 0f && minScale.isFinite()) { "minScale은 0보다 큰 유한한 값이어야 합니다: $minScale" }
    require(maxScale >= minScale && maxScale.isFinite()) { "maxScale은 minScale 이상이어야 합니다: $maxScale < $minScale" }
    val model = remember { TransformBoxModel() }
    val bodyCoords = remember { CoordinatesHolder() }
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    model.transform = transform
    model.onTransform = onTransform
    model.onFinished = onTransformFinished
    model.onSelect = onSelect
    model.onTap = onTap
    model.onDoubleTap = onDoubleTap
    model.selected = selected
    model.minScale = minScale
    model.maxScale = maxScale
    model.pinchScale = pinchToScale
    model.pinchRotate = pinchToRotate
    model.canvas = LocalZoomCanvasState.current
    model.fixedCanvasScale = canvasScale
    model.haptics = kHapticFeedback()
    model.deleteAction = onDelete
    model.duplicateAction = onDuplicate
    with(density) {
        model.hitSlop = hitSlop.coerceAtLeast(0.dp).toPx()
        model.handleInsets = Rect(
            handleInsets.calculateLeftPadding(direction).toPx(),
            handleInsets.calculateTopPadding().toPx(),
            handleInsets.calculateRightPadding(direction).toPx(),
            handleInsets.calculateBottomPadding().toPx(),
        )
    }
    val rtl = direction == LayoutDirection.Rtl
    val free = resizeMode == KResizeMode.Free
    val handles = visibleHandles(enabled && selected, onDelete != null, rotateHandle, resizeHandles, free, onDuplicate != null)
    val icons = rememberHandleIcons()
    val step = with(density) { KEY_MOVE_STEP.toPx() }
    val labels = transformLabels(transform, KEY_ROTATE_STEP)
    val access = TransformAccess(
        enabled = enabled,
        resizable = resizeHandles || pinchToScale,
        free = free,
        rotatable = rotateHandle || pinchToRotate,
        pinch = pinchToScale || pinchToRotate,
        onDelete = onDelete,
        onDuplicate = onDuplicate,
        step = step,
        extra = extraActions,
    )
    Layout(
        content = {
            TransformChrome(model, handles, rtl, free, color, icons) {
                Box(Modifier.layoutId(BODY_ID).bodyTouch(model, bodyCoords, access)) {
                    Box(
                        Modifier
                            .bodyAccess(model, access, labels, contentDescription)
                            .drawWithContent {
                                drawContent()
                                if (selected) drawFrame(color, model.canvasScale)
                            }
                            .itemScale(model),
                    ) { content() }
                }
            }
        },
        modifier = modifier.onPlaced { model.root = it },
    ) { measurables, constraints ->
        val chrome = measurables.first().measure(Constraints())
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
        val height = if (constraints.hasBoundedHeight) constraints.maxHeight else constraints.minHeight
        model.boxSize = Size(width.toFloat(), height.toFloat())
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

/** 띄울 손잡이. 그리는 순서가 곧 위에 놓이는 순서라 변 손잡이를 먼저 그려 모서리 손잡이가 위에서 손을 받게 한다. */
@Suppress("LongParameterList")
private fun visibleHandles(
    shown: Boolean,
    delete: Boolean,
    rotate: Boolean,
    resize: Boolean,
    free: Boolean,
    duplicate: Boolean,
): List<HandleSpot> = if (!shown) {
    emptyList()
} else {
    val edges = if (resize &&
        free
    ) {
        listOf(HandleSpot.EdgeTop, HandleSpot.EdgeBottom, HandleSpot.EdgeStart, HandleSpot.EdgeEnd)
    } else {
        emptyList()
    }
    edges + listOfNotNull(
        HandleSpot.Delete.takeIf { delete },
        HandleSpot.Rotate.takeIf { rotate },
        HandleSpot.Resize.takeIf { resize },
        HandleSpot.Duplicate.takeIf { duplicate },
    )
}

/** 키보드와 TalkBack이 할 수 있는 일. */
@Suppress("LongParameterList")
private class TransformAccess(
    val enabled: Boolean,
    val resizable: Boolean,
    val free: Boolean,
    val rotatable: Boolean,
    val pinch: Boolean,
    val onDelete: (() -> Unit)?,
    val onDuplicate: (() -> Unit)?,
    val step: Float,
    val extra: List<CustomAccessibilityAction>,
)

/** 몸체와 손잡이를 놓는 층. 손잡이 누르는 자리 절반만큼 몸체 둘레를 넓혀 손잡이가 층 밖으로 나가지 않게 한다. */
@Composable
private fun TransformChrome(
    model: TransformBoxModel,
    handles: List<HandleSpot>,
    rtl: Boolean,
    free: Boolean,
    color: Color,
    icons: HandleIcons,
    body: @Composable () -> Unit,
) {
    Layout(
        content = {
            body()
            for (spot in handles) TransformHandle(model, spot, rtl, free, color, icons)
        },
    ) { measurables, _ ->
        val scale = model.canvasScale
        val half = (HANDLE_TOUCH.toPx() / scale / 2f).roundToInt().coerceAtLeast(1)
        val bodyMeasurable = measurables.first { it.layoutId == BODY_ID }
        val bodyPlaceable = bodyMeasurable.measure(Constraints())
        val handleConstraints = Constraints.fixed(half * 2, half * 2)
        val placed = measurables.filter { it.layoutId is HandleSpot }.map { it.layoutId as HandleSpot to it.measure(handleConstraints) }
        val bw = bodyPlaceable.width
        val bh = bodyPlaceable.height
        val chromeW = bw + half * 2
        val chromeH = bh + half * 2
        // 손 받는 폭을 넓힌 만큼 몸체 안쪽 항목 자리는 줄어든다.
        val slop = model.slopPx()
        val inner = Rect(
            (half + slop).toFloat(),
            (half + slop).toFloat(),
            (half + bw - slop).toFloat(),
            (half + bh - slop).toFloat(),
        )
        layout(chromeW, chromeH) {
            bodyPlaceable.place(half, half)
            val placer = HandlePlacer(model, Size(chromeW.toFloat(), chromeH.toFloat()), half.toFloat())
            val tooShort = HANDLE_TOUCH.toPx() * 2f / scale
            for ((spot, p) in placed) {
                val corner = spot.corner(rtl)
                // 변 손잡이는 변이 짧아 모서리 손잡이와 겹치면 두지 않는다. 놓지 않은 손잡이는 그리지도 손을 받지도 않는다.
                val crowded = spot.isEdge && (if (corner.y == HALF) inner.height else inner.width) < tooShort
                if (crowded) continue
                val c = placer.clamp(Offset(inner.left + corner.x * inner.width, inner.top + corner.y * inner.height))
                p.place((c.x - half).roundToInt(), (c.y - half).roundToInt())
            }
        }
    }
}

/** 손잡이 가운데를 보이는 영역 안으로 당긴다. 층 좌표와 부모 좌표를 오가며 돌린 각도를 따라간다. */
private class HandlePlacer(model: TransformBoxModel, chrome: Size, private val half: Float) {
    private val t = model.transform
    private val center = Offset(chrome.width / 2f, chrome.height / 2f)
    private val region = model.handleRegion()

    fun clamp(local: Offset): Offset {
        val r = region ?: return local
        val root = t.offset + rotate(local - center, t.rotation)
        val x = if (r.width > half * 2) root.x.coerceIn(r.left + half, r.right - half) else root.x
        val y = if (r.height > half * 2) root.y.coerceIn(r.top + half, r.bottom - half) else root.y
        val clamped = Offset(x, y)
        return if (clamped == root) local else center + rotate(clamped - t.offset, -t.rotation)
    }
}

/** 손잡이 하나. 그림은 화면 크기를 지키도록 캔버스 배율로 나눠 그린다. TalkBack에는 몸체 동작으로 같은 일을 주므로 따로 드러내지 않는다. */
@Composable
private fun TransformHandle(model: TransformBoxModel, spot: HandleSpot, rtl: Boolean, free: Boolean, color: Color, icons: HandleIcons) {
    val holder = remember { CoordinatesHolder() }
    val gesture: Modifier = when (spot) {
        HandleSpot.Delete -> Modifier.pointerInput(model) { transformTapGestures(model) { model.deleteAction?.invoke() } }

        HandleSpot.Duplicate -> Modifier.pointerInput(model) { transformTapGestures(model) { model.duplicateAction?.invoke() } }

        else -> {
            val corner = spot.corner(rtl)
            val dir = Offset(corner.x * 2f - 1f, corner.y * 2f - 1f)
            Modifier.pointerInput(model, spot, rtl, free) { transformHandleGestures(model, spot, dir, free) { holder.coords } }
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

/** [content]를 본래 크기로 재고 축마다 배율만큼 크기를 차지한다. 그림은 층에서 키워 글자와 벡터가 흐려지지 않는다. */
private fun Modifier.itemScale(model: TransformBoxModel): Modifier = layout { measurable, _ ->
    val p = measurable.measure(Constraints())
    model.itemSize = Size(p.width.toFloat(), p.height.toFloat())
    val t = model.transform
    val w = (p.width * t.scaleX).roundToInt().coerceAtLeast(1)
    val h = (p.height * t.scaleY).roundToInt().coerceAtLeast(1)
    layout(w, h) {
        p.placeWithLayer((w - p.width) / 2, (h - p.height) / 2) {
            scaleX = t.scaleX
            scaleY = t.scaleY
        }
    }
}

/** 몸체의 손 받는 자리. [TransformBoxModel.hitSlop]만큼 둘레를 넓혀 잰다. 손을 받는 수정자는 넓힌 크기를 보도록 바깥에 둔다. */
private fun Modifier.bodyTouch(model: TransformBoxModel, holder: CoordinatesHolder, access: TransformAccess): Modifier = this
    .onPlaced { holder.coords = it }
    .then(
        if (access.enabled) {
            Modifier.pointerInput(model, access.pinch) { transformBodyGestures(model, { holder.coords }, access.pinch) }
        } else {
            Modifier
        },
    )
    .layout { measurable, _ ->
        val slop = model.slopPx()
        val p = measurable.measure(Constraints())
        layout(p.width + slop * 2, p.height + slop * 2) { p.place(slop, slop) }
    }

private fun Modifier.bodyAccess(model: TransformBoxModel, access: TransformAccess, labels: TransformLabels, name: String?): Modifier {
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
            customActions = withExtras(access.extra, transformActions(model, access, labels))
        }
    }
    // focusable을 clearAndSetSemantics 뒤에 두면 포커스 요청 동작까지 지워진다.
    return this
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

/** 호스트 동작을 앞에 두되, 한도를 넘으면 상자 동작은 지키고 호스트 동작 끝을 버린다. */
internal fun withExtras(extra: List<CustomAccessibilityAction>, own: List<CustomAccessibilityAction>): List<CustomAccessibilityAction> {
    val room = (KAccessibilityActions.MAX_PER_NODE - own.size).coerceAtLeast(0)
    return (extra.take(room) + own).kFitted()
}

private fun transformActions(model: TransformBoxModel, access: TransformAccess, labels: TransformLabels): List<CustomAccessibilityAction> =
    buildList {
        labels.moves.forEachIndexed { i, label -> add(CustomAccessibilityAction(label) { model.nudge(MOVE_DIRECTIONS[i], access.step) }) }
        if (access.resizable) {
            add(CustomAccessibilityAction(labels.bigger) { model.scaleStep(KEY_SCALE_STEP) })
            add(CustomAccessibilityAction(labels.smaller) { model.scaleStep(1f / KEY_SCALE_STEP) })
            if (access.free) {
                add(CustomAccessibilityAction(labels.wider) { model.axisStep(true, KEY_SCALE_STEP) })
                add(CustomAccessibilityAction(labels.narrower) { model.axisStep(true, 1f / KEY_SCALE_STEP) })
                add(CustomAccessibilityAction(labels.taller) { model.axisStep(false, KEY_SCALE_STEP) })
                add(CustomAccessibilityAction(labels.shorter) { model.axisStep(false, 1f / KEY_SCALE_STEP) })
            }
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

/** 손잡이 가운데가 항목 크기에 대해 놓이는 비율. RTL이면 시작과 끝이 바뀐다. */
private fun HandleSpot.corner(rtl: Boolean): Offset {
    val start = if (rtl) 1f else 0f
    val end = 1f - start
    return when (this) {
        HandleSpot.EdgeTop -> Offset(HALF, 0f)
        HandleSpot.EdgeBottom -> Offset(HALF, 1f)
        HandleSpot.EdgeStart -> Offset(start, HALF)
        HandleSpot.EdgeEnd -> Offset(end, HALF)
        HandleSpot.Delete -> Offset(start, 0f)
        HandleSpot.Rotate -> Offset(end, 0f)
        HandleSpot.Resize -> Offset(end, 1f)
        HandleSpot.Duplicate -> Offset(start, 1f)
    }
}

private const val BODY_ID = "kinetica-transform-body"
private const val HALF = 0.5f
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

package com.naury.kinetica.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 변환 상자와 확대 캔버스의 편집 옵션: 축별 크기, 두 손가락 옵션, 탭, 손 받는 폭, 손잡이 당기기, 캔버스 넘겨받기, 꼭짓점 편집기. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TransformCanvasEditTest {
    @get:Rule
    val compose = createComposeRule()

    private val px get() = compose.density.density

    private fun near(a: Offset, b: Offset, tolerance: Float = 0.5f) {
        assertThat((a - b).getDistance()).isLessThan(tolerance)
    }

    private class Box1 {
        var transform by mutableStateOf(KTransform())
        var selected by mutableStateOf(true)
        var finishes by mutableIntStateOf(0)
        var selects by mutableIntStateOf(0)
        var taps by mutableIntStateOf(0)
        var doubleTaps by mutableIntStateOf(0)
        var deletes by mutableIntStateOf(0)
        val canvasTaps = mutableListOf<Offset>()
        val singleTaps = mutableListOf<Offset>()
        val longPresses = mutableListOf<Offset>()
        lateinit var zoom: KZoomCanvasState
    }

    /** 300×200dp 캔버스에 600×400dp 내용(맞춘 배율 0.5). 항목은 100dp 정사각형이다. */
    @Suppress("LongParameterList")
    private fun setCanvas(
        box: Box1,
        at: Offset = Offset(300f, 200f),
        mode: KResizeMode = KResizeMode.Uniform,
        pinchToScale: Boolean = true,
        pinchToRotate: Boolean = true,
        resizeHandles: Boolean = true,
        hitSlop: Dp = 0.dp,
        insets: PaddingValues = PaddingValues(0.dp),
        doubleTap: Boolean = false,
        singleFingerPan: Boolean = true,
        pinchTakesOver: Boolean = true,
        extra: List<CustomAccessibilityAction> = emptyList(),
    ) {
        box.zoom = KZoomCanvasState(maxScale = 8f)
        box.transform = KTransform(at * px)
        compose.setContent {
            CompositionLocalProvider(LocalKineticaReducedMotion provides true) {
                KZoomCanvas(
                    box.zoom,
                    Modifier.size(300.dp, 200.dp).testTag("canvas"),
                    contentSize = DpSize(600.dp, 400.dp),
                    onTap = { box.canvasTaps += it },
                    onSingleTap = { box.singleTaps += it },
                    onLongPress = { box.longPresses += it },
                    singleFingerPan = singleFingerPan,
                    pinchTakesOver = pinchTakesOver,
                ) {
                    KTransformBox(
                        box.transform,
                        { box.transform = it },
                        "Sticker",
                        Modifier.fillMaxSize(),
                        selected = box.selected,
                        onSelect = {
                            box.selects++
                            box.selected = true
                        },
                        onTransformFinished = { box.finishes++ },
                        onDelete = { box.deletes++ },
                        onTap = { box.taps++ },
                        onDoubleTap = if (doubleTap) ({ box.doubleTaps++ }) else null,
                        resizeHandles = resizeHandles,
                        pinchToScale = pinchToScale,
                        pinchToRotate = pinchToRotate,
                        resizeMode = mode,
                        hitSlop = hitSlop,
                        handleInsets = insets,
                        extraActions = extra,
                    ) { Box(Modifier.size(100.dp)) }
                }
            }
        }
    }

    private fun body(): Rect = compose.onNodeWithContentDescription("Sticker").fetchSemanticsNode().boundsInRoot

    private fun zoomTo(box: Box1, scale: Float, center: Offset) {
        compose.runOnIdle { box.zoom.snapTo(scale, center * px) }
        compose.waitForIdle()
    }

    @Test
    fun `가로와 세로 배율은 따로 저장하고 행렬과 사본이 그 비율을 지킨다`() {
        val t = KTransform(Offset(100f, 50f), scaleX = 2f, scaleY = 1f, rotation = 0f)
        assertThat(t.isUniform).isFalse()
        assertThat(t.scale).isWithin(1e-4f).of(kotlin.math.sqrt(2f))
        near(t.toMatrix(Size(40f, 20f)).map(Offset(40f, 20f)), Offset(140f, 60f), 0.01f)
        val doubled = t.copy(scale = t.scale * 2f)
        assertThat(doubled.scaleX).isWithin(1e-4f).of(4f)
        assertThat(doubled.scaleY).isWithin(1e-4f).of(2f)
        assertThat(KTransform(scale = 1.5f).scaleY).isEqualTo(1.5f)
        val saved = with(KTransform.Saver) { SaverScope { true }.save(t) }!!
        assertThat(KTransform.Saver.restore(saved)).isEqualTo(t)
    }

    @Test
    fun `두 손가락 크기 바꾸기를 끄면 벌려도 크기가 그대로다`() {
        val box = Box1()
        setCanvas(box, pinchToScale = false)
        val c = body().center
        compose.onNodeWithTag("canvas").performTouchInput {
            pinch(c - Offset(10f, 0f) * px, c - Offset(20f, 0f) * px, c + Offset(10f, 0f) * px, c + Offset(20f, 0f) * px)
        }
        compose.runOnIdle {
            assertThat(box.transform.scale).isEqualTo(1f)
            assertThat(box.zoom.scale).isEqualTo(1f)
        }
    }

    @Test
    fun `크기 손잡이만 끄면 두 손가락으로는 키우고 모서리를 끌면 옮기기만 한다`() {
        val box = Box1()
        setCanvas(box, resizeHandles = false)
        val c = body().center
        compose.onNodeWithTag("canvas").performTouchInput {
            pinch(c - Offset(10f, 0f) * px, c - Offset(20f, 0f) * px, c + Offset(10f, 0f) * px, c + Offset(20f, 0f) * px)
        }
        compose.runOnIdle { assertThat(box.transform.scale).isWithin(0.1f).of(2f) }
        val grown = body()
        val scaled = box.transform.scale
        compose.onNodeWithTag("canvas").performTouchInput {
            down(grown.bottomRight - Offset(4f, 4f) * px)
            moveBy(Offset(20f, 20f) * px)
            moveBy(Offset(20f, 20f) * px)
            up()
        }
        compose.runOnIdle { assertThat(box.transform.scale).isEqualTo(scaled) }
        val labels = compose.onNodeWithContentDescription("Sticker").fetchSemanticsNode().config[SemanticsActions.CustomActions].map {
            it.label
        }
        assertThat(labels).contains("Make bigger")
    }

    @Test
    fun `자유 크기의 변 손잡이는 맞은편 변을 둔 채 한 축만 늘이고 크기 손잡이는 맞은편 꼭짓점을 둔다`() {
        val box = Box1()
        setCanvas(box, mode = KResizeMode.Free)
        // 변 손잡이가 모서리 손잡이와 겹치지 않을 만큼 확대한다. 캔버스 배율 1.25에서 항목은 화면 125dp다.
        zoomTo(box, 2.5f, Offset(300f, 200f))
        val b = body()
        val leftBefore = b.left
        compose.onNodeWithTag("canvas").performTouchInput {
            down(Offset(b.right, b.center.y))
            moveBy(Offset(12.5f, 0f) * px)
            moveBy(Offset(12.5f, 0f) * px)
            up()
        }
        compose.runOnIdle {
            // 화면 25dp는 캔버스 배율 1.25에서 내용 20dp, 항목 100dp에 대해 0.2배다.
            assertThat(box.transform.scaleX).isWithin(0.02f).of(1.2f)
            assertThat(box.transform.scaleY).isEqualTo(1f)
            assertThat(box.finishes).isEqualTo(1)
        }
        assertThat(body().left).isWithin(1.5f).of(leftBefore)
        val g = body()
        compose.onNodeWithTag("canvas").performTouchInput {
            down(g.bottomRight)
            moveBy(Offset(0f, 12.5f) * px)
            moveBy(Offset(0f, 12.5f) * px)
            up()
        }
        compose.runOnIdle {
            assertThat(box.transform.scaleX).isWithin(0.02f).of(1.2f)
            assertThat(box.transform.scaleY).isWithin(0.02f).of(1.2f)
        }
        val after = body()
        near(after.topLeft, g.topLeft, 1.5f)
        val actions = compose.onNodeWithContentDescription("Sticker").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        compose.runOnIdle { actions.first { it.label == "Make wider" }.action() }
        assertThat(box.transform.scaleX).isWithin(0.02f).of(1.32f)
        val state = compose.onNodeWithContentDescription("Sticker").fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertThat(state).matches("Width 13\\d%, height 1\\d\\d%, rotated 0 degrees")
    }

    @Test
    fun `호스트 동작은 앞에 놓이고 한도를 넘으면 상자 동작을 지킨다`() {
        val extra = (1..40).map { CustomAccessibilityAction("Host $it") { true } }
        val box = Box1()
        setCanvas(box, extra = extra)
        val labels = compose.onNodeWithContentDescription("Sticker").fetchSemanticsNode().config[SemanticsActions.CustomActions].map {
            it.label
        }
        assertThat(labels).hasSize(KAccessibilityActions.MAX_PER_NODE)
        assertThat(labels.first()).isEqualTo("Host 1")
        assertThat(labels).containsAtLeast("Move up", "Make bigger", "Rotate left 15 degrees", "Delete")
        assertThat(labels.last()).isEqualTo("Delete")
    }

    @Test
    fun `선택된 몸체를 탭하면 onTap, 선택되지 않았으면 선택만 하고 끌기는 그대로 옮긴다`() {
        val box = Box1()
        box.selected = false
        setCanvas(box)
        compose.onNodeWithTag("canvas").performTouchInput { click(body().center) }
        compose.runOnIdle {
            assertThat(box.selects).isEqualTo(1)
            assertThat(box.taps).isEqualTo(0)
            assertThat(box.canvasTaps).isEmpty()
        }
        compose.onNodeWithTag("canvas").performTouchInput { click(body().center) }
        compose.runOnIdle { assertThat(box.taps).isEqualTo(1) }
        val start = box.transform.offset
        compose.onNodeWithTag("canvas").performTouchInput {
            down(body().center)
            moveBy(Offset(20f, 0f) * px)
            moveBy(Offset(20f, 0f) * px)
            up()
        }
        compose.runOnIdle {
            assertThat(box.taps).isEqualTo(1)
            assertThat(box.transform.offset.x).isGreaterThan(start.x)
        }
    }

    @Test
    fun `두 번 탭 콜백이 있으면 두 번 탭에는 onTap을 부르지 않고 한 번 탭은 기다렸다 부른다`() {
        val box = Box1()
        setCanvas(box, doubleTap = true)
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("canvas").performTouchInput { doubleClick(body().center) }
        compose.mainClock.advanceTimeBy(1_000)
        assertThat(box.doubleTaps).isEqualTo(1)
        assertThat(box.taps).isEqualTo(0)
        assertThat(box.zoom.scale).isEqualTo(1f)
        compose.onNodeWithTag("canvas").performTouchInput { click(body().center) }
        assertThat(box.taps).isEqualTo(0)
        compose.mainClock.advanceTimeBy(1_000)
        assertThat(box.taps).isEqualTo(1)
    }

    @Test
    fun `손 받는 폭이 없으면 몸체 바로 바깥 누름은 아래로 간다`() {
        val box = Box1()
        box.selected = false
        setCanvas(box)
        val b = body()
        compose.onNodeWithTag("canvas").performTouchInput { click(Offset(b.right + 8f * px, b.center.y)) }
        compose.runOnIdle {
            assertThat(box.selects).isEqualTo(0)
            assertThat(box.canvasTaps).hasSize(1)
        }
    }

    @Test
    fun `손 받는 폭을 넓히면 몸체 바깥 가까이를 눌러도 잡는다`() {
        val box = Box1()
        box.selected = false
        setCanvas(box, hitSlop = 12.dp)
        val b = body()
        // 몸체 이름 노드의 크기는 넓히지 않는다. 항목 100dp가 맞춘 배율 0.5로 화면 50dp다.
        assertThat(b.width).isWithin(1f).of(50f * px)
        compose.onNodeWithTag("canvas").performTouchInput { click(Offset(b.right + 8f * px, b.center.y)) }
        compose.runOnIdle {
            assertThat(box.selects).isEqualTo(1)
            assertThat(box.canvasTaps).isEmpty()
        }
    }

    @Test
    fun `화면 밖으로 나간 손잡이는 보이는 영역과 여백 안으로 당겨 놓는다`() {
        val box = Box1()
        // 내용 (300, 30)dp는 화면 (150, 15)dp이고, 화면 50dp인 항목의 위쪽 변은 캔버스 위로 10dp 나가 있다.
        setCanvas(box, at = Offset(300f, 30f), insets = PaddingValues(top = 20.dp))
        // 지우기 손잡이 가운데는 여백 20dp와 누르는 자리 절반 24dp 아래로 당겨진다.
        compose.onNodeWithTag("canvas").performTouchInput { click(Offset(125f, 44f) * px) }
        compose.runOnIdle { assertThat(box.deletes).isEqualTo(1) }
    }

    @Test
    fun `항목을 끄는 도중 빈 곳에 두 번째 손가락이 닿으면 캔버스가 넘겨받아 확대한다`() {
        val box = Box1()
        setCanvas(box)
        val c = body().center
        val far = Offset(30f, 100f) * px
        compose.onNodeWithTag("canvas").performTouchInput {
            down(0, c)
            moveBy(0, Offset(20f, 0f) * px)
            moveBy(0, Offset(10f, 0f) * px)
            down(1, far)
            moveBy(1, Offset(-20f, 40f) * px)
            moveBy(1, Offset(-20f, 40f) * px)
            up(1)
            up(0)
        }
        compose.runOnIdle {
            assertThat(box.zoom.scale).isGreaterThan(1.2f)
            assertThat(box.zoom.isChildGestureActive).isFalse()
            assertThat(box.finishes).isEqualTo(1)
        }
    }

    @Test
    fun `넘겨받기를 끄면 항목 끌기가 끝날 때까지 캔버스는 기다린다`() {
        val box = Box1()
        setCanvas(box, pinchTakesOver = false)
        val c = body().center
        val far = Offset(30f, 100f) * px
        compose.onNodeWithTag("canvas").performTouchInput {
            down(0, c)
            moveBy(0, Offset(20f, 0f) * px)
            moveBy(0, Offset(10f, 0f) * px)
            down(1, far)
            moveBy(1, Offset(-20f, 40f) * px)
            moveBy(1, Offset(-20f, 40f) * px)
            up(1)
            up(0)
        }
        compose.runOnIdle {
            assertThat(box.zoom.scale).isEqualTo(1f)
            assertThat(box.finishes).isEqualTo(1)
        }
    }

    @Test
    fun `한 손가락 이동을 끄면 확대해도 끌어서 옮기지 않는다`() {
        val box = Box1()
        setCanvas(box, singleFingerPan = false)
        zoomTo(box, 3f, Offset(300f, 200f))
        val before = box.zoom.offset
        compose.onNodeWithTag("canvas").performTouchInput {
            down(Offset(20f, 20f) * px)
            moveBy(Offset(40f, 0f) * px)
            moveBy(Offset(40f, 0f) * px)
            up()
        }
        compose.runOnIdle {
            assertThat(box.zoom.offset).isEqualTo(before)
            assertThat(box.canvasTaps).isEmpty()
        }
    }

    @Test
    fun `한 번 탭은 두 번 탭이 아닐 때만 기다렸다 알리고 길게 누르면 내용 좌표로 알린다`() {
        val box = Box1()
        setCanvas(box)
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("canvas").performTouchInput { doubleClick(Offset(40f, 40f) * px) }
        compose.mainClock.advanceTimeBy(1_000)
        assertThat(box.zoom.scale).isEqualTo(2.5f)
        assertThat(box.singleTaps).isEmpty()
        assertThat(box.canvasTaps).hasSize(1)
        compose.runOnUiThread { box.zoom.snapTo(1f) }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithTag("canvas").performTouchInput { click(Offset(20f, 30f) * px) }
        assertThat(box.singleTaps).isEmpty()
        compose.mainClock.advanceTimeBy(1_000)
        near(box.singleTaps.single(), Offset(40f, 60f) * px, 1f)
        compose.onNodeWithTag("canvas").performTouchInput { longClick(Offset(50f, 20f) * px) }
        compose.mainClock.advanceTimeBy(1_000)
        near(box.longPresses.single(), Offset(100f, 40f) * px, 1f)
        assertThat(box.singleTaps).hasSize(1)
    }

    @Test
    fun `처음부터 오목한 사각형은 바로잡는 이동을 받고 볼록해진 뒤에는 다시 막는다`() {
        val model = QuadEditorModel()
        model.quad = KQuad(Offset(0.2f, 0.2f), Offset(0.8f, 0.2f), Offset(0.4f, 0.4f), Offset(0.2f, 0.8f))
        assertThat(model.quad.isConvex).isFalse()
        assertThat(model.move(2, Offset(0.5f, 0.45f))).isTrue()
        assertThat(model.quad.isConvex).isFalse()
        assertThat(model.move(2, Offset(0.8f, 0.8f))).isTrue()
        assertThat(model.quad.isConvex).isTrue()
        assertThat(model.move(2, Offset(0.3f, 0.3f))).isFalse()
        assertThat(model.quad.bottomRight).isEqualTo(Offset(0.8f, 0.8f))
    }

    @Test
    fun `확대 캔버스 안 꼭짓점 편집기는 잡는 자리를 화면 크기로 지키고 끄는 동안 캔버스를 잡는다`() {
        var quad by mutableStateOf(KQuad(Offset(0.2f, 0.2f), Offset(0.8f, 0.2f), Offset(0.8f, 0.8f), Offset(0.2f, 0.8f)))
        val zoom = KZoomCanvasState(maxScale = 8f)
        compose.setContent {
            CompositionLocalProvider(LocalKineticaReducedMotion provides true) {
                KZoomCanvas(zoom, Modifier.size(300.dp).testTag("canvas")) {
                    KQuadEditor(ColorPainter(Color.Gray), quad, { quad = it }, Modifier.fillMaxSize(), contentPadding = 0.dp)
                }
            }
        }
        // 왼쪽 위 꼭짓점(내용 60, 60dp)을 가운데에 두고 4배 확대한다.
        compose.runOnIdle { zoom.snapTo(4f, Offset(60f, 60f) * px) }
        compose.waitForIdle()
        val corner = compose.onNodeWithContentDescription("Top left corner").fetchSemanticsNode().boundsInRoot
        assertThat(corner.width).isWithin(2f).of(48f * px)
        val start = quad
        // 화면 40dp 떨어진 곳은 내용 10dp라 잡는 자리(화면 24dp) 밖이다. 확대하지 않은 잡는 자리였다면 닿았을 거리다.
        compose.onNodeWithTag("canvas").performTouchInput {
            down(corner.center + Offset(40f, 0f) * px)
            moveBy(Offset(0f, 10f) * px)
            moveBy(Offset(0f, 10f) * px)
            up()
        }
        compose.runOnIdle { assertThat(quad).isEqualTo(start) }
        val now = compose.onNodeWithContentDescription("Top left corner").fetchSemanticsNode().boundsInRoot
        val offsetBefore = zoom.offset
        compose.onNodeWithTag("canvas").performTouchInput {
            down(now.center + Offset(20f, 0f) * px)
            moveBy(Offset(-20f, 0f) * px)
            moveBy(Offset(-20f, 0f) * px)
            up()
        }
        compose.runOnIdle {
            assertThat(zoom.offset).isEqualTo(offsetBefore)
            assertThat(zoom.isChildGestureActive).isFalse()
            // 화면 40dp는 캔버스 배율 4에서 내용 10dp, 편집기 300dp에 대해 약 0.033이다.
            assertThat(quad.topLeft.x).isWithin(0.01f).of(0.2f - 10f / 300f)
        }
    }
}

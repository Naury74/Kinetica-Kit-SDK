package com.naury.kinetica.ui

import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 확대 캔버스와 변환 상자: 좌표 변환, 범위 제한, 손잡이 크기 보정, 손 양보, 접근성, RTL. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TransformCanvasTest {
    @get:Rule
    val compose = createComposeRule()

    private fun near(a: Offset, b: Offset, tolerance: Float = 0.5f) {
        assertThat((a - b).getDistance()).isLessThan(tolerance)
    }

    private fun laidOut(minScale: Float = 1f, maxScale: Float = 8f, padding: Float = 0f): KZoomCanvasState =
        KZoomCanvasState(minScale, maxScale).apply {
            viewportSize = Size(400f, 300f)
            contentSize = Size(800f, 600f)
            fitPadding = padding
        }

    @Test
    fun `맞춘 크기에서 내용은 가운데에 꼭 맞고 화면과 내용 좌표를 오가도 같은 점이다`() {
        val state = laidOut()
        assertThat(state.fitScale).isEqualTo(0.5f)
        assertThat(state.canvasScale).isEqualTo(0.5f)
        near(state.offset, Offset.Zero)
        val p = Offset(123f, 45f)
        near(state.contentToScreen(state.screenToContent(p)), p)
        val rect = state.contentToScreen(Rect(0f, 0f, 800f, 600f))
        assertThat(rect).isEqualTo(Rect(0f, 0f, 400f, 300f))
        val padded = laidOut(padding = 20f)
        assertThat(padded.fitScale).isWithin(0.001f).of(260f / 600f)
    }

    @Test
    fun `확대하면 손가락 아래 지점을 지키고 가장자리 밖으로는 옮기지 않는다`() {
        val state = laidOut()
        val focus = Offset(100f, 80f)
        val under = state.screenToContent(focus)
        state.transformBy(focus, 3f)
        assertThat(state.scale).isEqualTo(3f)
        near(state.contentToScreen(under), focus)
        state.panBy(Offset(10_000f, 10_000f))
        near(state.contentToScreen(Offset.Zero), Offset.Zero)
        state.panBy(Offset(-10_000f, -10_000f))
        near(state.contentToScreen(Offset(800f, 600f)), Offset(400f, 300f))
        state.transformBy(focus, 100f)
        assertThat(state.scale).isEqualTo(8f)
        state.transformBy(focus, 0.001f)
        assertThat(state.scale).isEqualTo(1f)
        assertThat(state.canPan(Offset(30f, 0f))).isFalse()
    }

    @Test
    fun `화면 크기가 바뀌어도 배율과 가운데 지점을 지키고 저장했다 되살린다`() {
        val state = laidOut()
        state.snapTo(4f, Offset(300f, 200f))
        val middle = state.screenToContent(Offset(200f, 150f))
        // 접힌 화면을 펼친 것처럼 화면이 넓어진다.
        state.viewportSize = Size(800f, 600f)
        state.clampToBounds()
        assertThat(state.scale).isEqualTo(4f)
        near(state.screenToContent(Offset(400f, 300f)), middle)
        val saved = with(KZoomCanvasState.Saver) { SaverScope { true }.save(state) }!!
        val restored = KZoomCanvasState.Saver.restore(saved)!!.apply {
            viewportSize = Size(800f, 600f)
            contentSize = Size(800f, 600f)
        }
        assertThat(restored.scale).isEqualTo(4f)
        near(restored.screenToContent(Offset(400f, 300f)), middle)
    }

    @Test
    fun `잘못된 배율 범위는 거절한다`() {
        val low = runCatching { KZoomCanvasState(minScale = 0f) }
        val inverted = runCatching { KZoomCanvasState(minScale = 2f, maxScale = 1f) }
        assertThat(low.exceptionOrNull()).isInstanceOf(IllegalArgumentException::class.java)
        assertThat(inverted.exceptionOrNull()).isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `변환 행렬은 가운데를 자리로 보내고 각도는 반 바퀴 안으로 맞춘다`() {
        val t = KTransform(Offset(100f, 50f), scale = 2f, rotation = 90f)
        val m = t.toMatrix(Size(40f, 20f))
        near(m.map(Offset(20f, 10f)), Offset(100f, 50f), 0.01f)
        // 시계 방향으로 90도 돌리면 오른쪽 위 꼭짓점이 오른쪽 아래로 간다.
        near(m.map(Offset(40f, 0f)), Offset(120f, 90f), 0.01f)
        assertThat(transformDegrees(190f)).isEqualTo(-170f)
        assertThat(transformDegrees(-540f)).isEqualTo(-180f)
        assertThat(snapTarget(88f)).isEqualTo(90f)
        assertThat(snapTarget(-182f)).isEqualTo(-180f)
        assertThat(snapTarget(45f)).isNull()
        val saved = with(KTransform.Saver) { SaverScope { true }.save(t) }!!
        assertThat(KTransform.Saver.restore(saved)).isEqualTo(t)
    }

    private class Scene {
        var transform by mutableStateOf(KTransform())
        var deletes by mutableIntStateOf(0)
        var duplicates by mutableIntStateOf(0)
        var finishes by mutableIntStateOf(0)
        var taps = mutableListOf<Offset>()
        lateinit var zoom: KZoomCanvasState
    }

    /** 300×200dp 캔버스에 600×400dp 내용(맞춘 배율 0.5), 가운데에 100dp 정사각형 항목 하나. Robolectric 기본 화면 폭 안에 들어가는 크기다. */
    private fun setScene(scene: Scene, direction: LayoutDirection = LayoutDirection.Ltr) {
        val px = compose.density.density
        scene.zoom = KZoomCanvasState(maxScale = 8f)
        scene.transform = KTransform(Offset(300f * px, 200f * px))
        compose.setContent {
            CompositionLocalProvider(LocalKineticaReducedMotion provides true, LocalLayoutDirection provides direction) {
                KZoomCanvas(
                    scene.zoom,
                    Modifier.size(300.dp, 200.dp).testTag("canvas"),
                    contentSize = DpSize(600.dp, 400.dp),
                    onTap = { scene.taps += it },
                ) {
                    KTransformBox(
                        scene.transform,
                        { scene.transform = it },
                        "Sticker",
                        Modifier.fillMaxSize(),
                        onTransformFinished = { scene.finishes++ },
                        onDelete = { scene.deletes++ },
                        onDuplicate = { scene.duplicates++ },
                    ) { Box(Modifier.size(100.dp)) }
                }
            }
        }
    }

    private fun bodyBounds(): Rect = compose.onNodeWithContentDescription("Sticker").fetchSemanticsNode().boundsInRoot

    @Test
    fun `손잡이 누르는 자리는 캔버스 배율과 상관없이 화면에서 48dp다`() {
        val scene = Scene()
        setScene(scene)
        val px = compose.density.density
        for (scale in listOf(1f, 2.5f)) {
            compose.runOnIdle { scene.zoom.snapTo(scale, Offset(300f * px, 200f * px)) }
            compose.waitForIdle()
            val body = bodyBounds()
            // 항목 100dp에 맞춘 배율 0.5와 확대 배율을 곱한 만큼 화면에 보인다.
            assertThat(body.width).isWithin(2f).of(100f * px * 0.5f * scale)
            val before = scene.deletes
            compose.onNodeWithTag("canvas").performTouchInput { click(body.topLeft - Offset(18f, 18f) * px) }
            assertThat(scene.deletes).isEqualTo(before + 1)
            // 손잡이가 같이 커졌다면 닿았을 자리다.
            compose.onNodeWithTag("canvas").performTouchInput { click(body.topLeft - Offset(34f, 34f) * px) }
            assertThat(scene.deletes).isEqualTo(before + 1)
        }
        compose.onNodeWithTag("canvas").performTouchInput { click(bodyBounds().bottomLeft + Offset(4f, -4f) * px) }
        assertThat(scene.duplicates).isEqualTo(1)
    }

    @Test
    fun `몸체를 끌면 항목만 옮겨지고 캔버스는 손을 양보한다`() {
        val scene = Scene()
        setScene(scene)
        val px = compose.density.density
        compose.runOnIdle { scene.zoom.snapTo(2f, Offset(300f * px, 200f * px)) }
        compose.waitForIdle()
        val offsetBefore = scene.zoom.offset
        val start = scene.transform.offset
        val center = bodyBounds().center
        compose.onNodeWithTag("canvas").performTouchInput {
            down(center)
            moveBy(Offset(30f, 0f) * px)
            moveBy(Offset(30f, 20f) * px)
            up()
        }
        compose.runOnIdle {
            assertThat(scene.zoom.offset).isEqualTo(offsetBefore)
            assertThat(scene.zoom.isChildGestureActive).isFalse()
            // 화면 60dp는 캔버스 배율 1(0.5×2)에서 내용 60dp다.
            near(scene.transform.offset - start, Offset(60f, 20f) * px, 1.5f)
            assertThat(scene.finishes).isEqualTo(1)
        }
        // 빈 곳을 끌면 캔버스가 옮겨진다.
        compose.onNodeWithTag("canvas").performTouchInput {
            down(Offset(20f, 20f) * px)
            moveBy(Offset(40f, 0f) * px)
            moveBy(Offset(40f, 0f) * px)
            up()
        }
        compose.runOnIdle { assertThat(scene.zoom.offset.x).isGreaterThan(offsetBefore.x) }
    }

    @Test
    fun `크기 손잡이는 가운데에서 멀어진 비율로 키우고 돌리기 손잡이는 90도에서 멈춘다`() {
        val scene = Scene()
        setScene(scene)
        val px = compose.density.density
        val body = bodyBounds()
        compose.onNodeWithTag("canvas").performTouchInput {
            down(body.bottomRight)
            moveTo(body.center + (body.bottomRight - body.center) * 1.5f)
            moveTo(body.center + (body.bottomRight - body.center) * 2f)
            up()
        }
        compose.runOnIdle { assertThat(scene.transform.scale).isWithin(0.05f).of(2f) }
        val grown = bodyBounds()
        val corner = Offset(grown.right, grown.top)
        val arm = corner - grown.center
        compose.onNodeWithTag("canvas").performTouchInput {
            down(corner)
            // 가운데를 축으로 시계 방향으로 88도 돌린다.
            for (deg in listOf(30, 60, 88)) moveTo(grown.center + rotateBy(arm, deg.toFloat()))
            up()
        }
        compose.runOnIdle {
            assertThat(scene.transform.rotation).isEqualTo(90f)
            assertThat(scene.transform.scale).isWithin(0.05f).of(2f)
        }
        assertThat(px).isGreaterThan(0f)
    }

    @Test
    fun `두 손가락으로 몸체를 벌리면 항목이 커지고 빈 곳을 벌리면 캔버스가 커진다`() {
        val scene = Scene()
        setScene(scene)
        val px = compose.density.density
        val c = bodyBounds().center
        compose.onNodeWithTag("canvas").performTouchInput {
            pinch(c - Offset(10f, 0f) * px, c - Offset(20f, 0f) * px, c + Offset(10f, 0f) * px, c + Offset(20f, 0f) * px)
        }
        compose.runOnIdle {
            assertThat(scene.transform.scale).isWithin(0.1f).of(2f)
            assertThat(scene.zoom.scale).isEqualTo(1f)
        }
        val far = Offset(40f, 100f) * px
        compose.onNodeWithTag("canvas").performTouchInput {
            pinch(far - Offset(0f, 10f) * px, far - Offset(0f, 30f) * px, far + Offset(0f, 10f) * px, far + Offset(0f, 30f) * px)
        }
        compose.runOnIdle { assertThat(scene.zoom.scale).isWithin(0.2f).of(3f) }
    }

    @Test
    fun `빈 곳 탭은 내용 좌표로 알리고 두 번 탭하면 확대했다가 돌아온다`() {
        val scene = Scene()
        setScene(scene)
        val px = compose.density.density
        compose.onNodeWithTag("canvas").performTouchInput { click(Offset(20f, 30f) * px) }
        compose.runOnIdle { near(scene.taps.single(), Offset(40f, 60f) * px, 1f) }
        compose.onNodeWithTag("canvas").performTouchInput { doubleClick(Offset(100f, 100f) * px) }
        compose.waitForIdle()
        assertThat(scene.zoom.scale).isEqualTo(2.5f)
        compose.onNodeWithTag("canvas").performTouchInput { doubleClick(Offset(100f, 100f) * px) }
        compose.waitForIdle()
        assertThat(scene.zoom.scale).isEqualTo(1f)
    }

    @Test
    fun `TalkBack 동작으로 옮기고 크기와 각도를 바꾸며 복제와 지우기를 한다`() {
        val scene = Scene()
        setScene(scene)
        val config = compose.onNodeWithContentDescription("Sticker").fetchSemanticsNode().config
        assertThat(config[SemanticsProperties.StateDescription]).isEqualTo("Size 100%, rotated 0 degrees")
        val actions = config[SemanticsActions.CustomActions].associateBy { it.label }
        assertThat(actions.keys).containsExactly(
            "Move up", "Move down", "Move left", "Move right", "Make bigger", "Make smaller",
            "Rotate left 15 degrees", "Rotate right 15 degrees", "Duplicate", "Delete",
        )
        val start = scene.transform.offset
        compose.runOnIdle { actions.getValue("Move right").action() }
        // 화면 8dp는 맞춘 배율 0.5에서 내용 16dp다.
        near(scene.transform.offset - start, Offset(16f * compose.density.density, 0f), 0.5f)
        compose.runOnIdle { actions.getValue("Make bigger").action() }
        assertThat(scene.transform.scale).isWithin(0.001f).of(1.1f)
        compose.runOnIdle { actions.getValue("Rotate left 15 degrees").action() }
        assertThat(scene.transform.rotation).isEqualTo(-15f)
        compose.runOnIdle { actions.getValue("Duplicate").action() }
        compose.runOnIdle { actions.getValue("Delete").action() }
        assertThat(scene.duplicates).isEqualTo(1)
        assertThat(scene.deletes).isEqualTo(1)
        val canvas = compose.onNodeWithTag("canvas").fetchSemanticsNode().config
        assertThat(canvas[SemanticsProperties.StateDescription]).isEqualTo("Zoom 100%")
        val zoomActions = canvas[SemanticsActions.CustomActions].map { it.label }
        assertThat(zoomActions).containsExactly("Zoom in")
    }

    @Test
    fun `RTL에서는 지우기 손잡이가 오른쪽 위에 온다`() {
        val scene = Scene()
        setScene(scene, LayoutDirection.Rtl)
        val px = compose.density.density
        val body = bodyBounds()
        compose.onNodeWithTag("canvas").performTouchInput { click(Offset(body.right, body.top) + Offset(10f, -10f) * px) }
        assertThat(scene.deletes).isEqualTo(1)
        compose.onNodeWithTag("canvas").performTouchInput { click(body.topLeft + Offset(-10f, -10f) * px) }
        assertThat(scene.deletes).isEqualTo(1)
    }

    private fun rotateBy(v: Offset, degrees: Float): Offset {
        val r = Math.toRadians(degrees.toDouble())
        val c = kotlin.math.cos(r).toFloat()
        val s = kotlin.math.sin(r).toFloat()
        return Offset(v.x * c - v.y * s, v.x * s + v.y * c)
    }
}

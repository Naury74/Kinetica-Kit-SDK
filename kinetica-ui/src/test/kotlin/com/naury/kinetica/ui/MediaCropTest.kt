package com.naury.kinetica.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import kotlin.math.abs
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 이미지 자르기: 좌표 변환, 비율 고정, 이미지가 틀을 덮는 제한, 상태 저장, 비트맵 자르기, 접근성과 손 입력. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MediaCropTest {
    @get:Rule
    val compose = createComposeRule()

    private val size = IntSize(400, 300)
    private val image = Size(400f, 300f)

    private fun near(a: Offset, b: Offset) {
        assertThat((a - b).getDistance()).isLessThan(0.01f)
    }

    @Test
    fun `원본 좌표는 회전과 뒤집기를 거쳐 결과 좌표로 간다`() {
        val full = Rect(0f, 0f, 400f, 300f)
        val turned = KCropResult(full, size, quarterTurns = 1)
        assertThat(turned.outputWidth).isEqualTo(300f)
        assertThat(turned.outputHeight).isEqualTo(400f)
        // 시계 방향으로 돌리면 왼쪽 위가 오른쪽 위로 간다.
        near(turned.mapToOutput(Offset(0f, 0f)), Offset(300f, 0f))
        near(turned.mapToOutput(Offset(400f, 300f)), Offset(0f, 400f))
        val flipped = KCropResult(full, size, flipped = true)
        near(flipped.mapToOutput(Offset(0f, 0f)), Offset(400f, 0f))
        val tilted = KCropResult(Rect(100f, 50f, 300f, 250f), size, angle = 30f)
        near(tilted.mapToOutput(Offset(200f, 150f)), Offset(100f, 100f))
    }

    @Test
    fun `축 행렬은 직교라 화면과 원본 사이를 오가도 같은 점으로 돌아온다`() {
        for (q in 0..3) {
            for (flip in listOf(false, true)) {
                for (angle in listOf(-45f, -12.5f, 0f, 33f)) {
                    val axes = cropAxes(q, flip, angle)
                    val v = Offset(37f, -11f)
                    near(axes.inverse(axes.apply(v)), v)
                    near(axes.apply(axes.inverse(v)), v)
                }
            }
        }
    }

    @Test
    fun `정규화 좌표로도 결과를 받고 되살린다`() {
        val state = KCropState(size)
        state.setAspect(KCropAspect.ratio(1, 1))
        val n = state.normalizedRect
        assertThat(n.width).isWithin(1e-4f).of(0.75f)
        assertThat(n.height).isWithin(1e-4f).of(1f)
        val big = KCropResult.fromNormalized(n, IntSize(4000, 3000))
        assertThat(big.rect.width).isWithin(0.1f).of(3000f)
        val again = KCropState(size, initial = big)
        assertThat(again.result.rect.width).isWithin(0.01f).of(300f)
    }

    @Test
    fun `비율을 고정하면 그 비율의 가장 큰 영역이 되고 90도 돌리면 비율도 돈다`() {
        val state = KCropState(size)
        state.setAspect(KCropAspect.ratio(16, 9))
        val r = state.result
        assertThat(r.outputWidth / r.outputHeight).isWithin(1e-3f).of(16f / 9f)
        assertThat(cropCovers(state.box, state.axes, image)).isTrue()
        state.rotateQuarter()
        assertThat(state.aspect).isEqualTo(KCropAspect.ratio(9, 16))
        assertThat(state.result.outputWidth / state.result.outputHeight).isWithin(1e-3f).of(9f / 16f)
        assertThat(cropCovers(state.box, state.axes, image)).isTrue()
        state.setAspect(KCropAspect.Original)
        // 돌린 원본은 세로로 길다.
        assertThat(state.result.outputWidth / state.result.outputHeight).isWithin(1e-3f).of(300f / 400f)
    }

    @Test
    fun `미세 회전하면 이미지가 틀을 덮도록 확대되고 각도를 되돌리면 다시 커진다`() {
        val state = KCropState(size)
        state.setAngle(20f)
        assertThat(cropCovers(state.box, state.axes, image)).isTrue()
        assertThat(state.box.width).isLessThan(400f)
        state.setAngle(60f)
        assertThat(state.angle).isEqualTo(45f)
        assertThat(cropCovers(state.box, state.axes, image)).isTrue()
        state.setAngle(0f)
        assertThat(state.box.width).isWithin(0.01f).of(400f)
        assertThat(state.isChanged).isFalse()
    }

    @Test
    fun `뒤집으면 미세 회전도 거울처럼 반대가 되고 영역은 원본 안에 남는다`() {
        val state = KCropState(size)
        state.setAngle(10f)
        state.flip()
        assertThat(state.flipped).isTrue()
        assertThat(state.angle).isEqualTo(-10f)
        assertThat(cropCovers(state.box, state.axes, image)).isTrue()
        state.rotateQuarter(clockwise = true)
        assertThat(state.quarterTurns).isEqualTo(3)
        state.reset()
        assertThat(state.result).isEqualTo(KCropResult(Rect(0f, 0f, 400f, 300f), size))
    }

    @Test
    fun `밖으로 끌어도 맞추면 원본 안으로 돌아오고 끄는 동안은 고무줄처럼 덜 나간다`() {
        val axes = cropAxes(0, false, 0f)
        val raw = CropBox(-100f, 150f, 200f, 200f)
        val inside = cropFitInside(raw, axes, image)
        assertThat(inside.cx).isEqualTo(100f)
        val shown = rubberBox(raw, axes, image)
        assertThat(shown.cx).isLessThan(100f)
        assertThat(shown.cx).isGreaterThan(-100f)
        // 원본보다 큰 상자는 비율을 지키며 줄어든다.
        val huge = cropFitInside(CropBox(200f, 150f, 800f, 300f), axes, image)
        assertThat(huge.width / huge.height).isWithin(1e-4f).of(800f / 300f)
        assertThat(huge.width).isAtMost(400f)
    }

    @Test
    fun `두 손가락 확대는 손가락 아래 점을 그 자리에 두고 확대 한도를 넘지 않는다`() {
        val box = CropBox(200f, 150f, 400f, 300f)
        val axes = cropAxes(1, false, 15f)
        val place = CropPlacement(0.5f, Offset(300f, 200f))
        val focal = Offset(340f, 170f)
        val zoomed = transformedBox(box, axes, place, CropMotion(focal, Offset.Zero, 2f), minSide = 10f)
        val before = box.center + axes.inverse((focal - place.center) / place.scale)
        val after = zoomed.center + axes.inverse((focal - place.center) / (place.scale * 2f))
        near(before, after)
        assertThat(zoomed.width).isWithin(1e-3f).of(200f)
        val capped = transformedBox(box, axes, place, CropMotion(focal, Offset.Zero, 1000f), minSide = 30f)
        assertThat(minOf(capped.width, capped.height)).isWithin(1e-3f).of(30f)
    }

    @Test
    fun `손잡이로 끈 틀은 비율과 최소 크기, 영역 경계를 지킨다`() {
        val start = Rect(20f, 20f, 420f, 320f)
        val bounds = Rect(20f, 20f, 420f, 320f)
        val free = cropDragFrame(start, CropHandle.TopLeft, Offset(500f, 30f), CropDragLimits(bounds, null, 50f))
        assertThat(free.width).isEqualTo(50f)
        assertThat(free.top).isEqualTo(50f)
        val locked = cropDragFrame(start, CropHandle.BottomRight, Offset(-100f, -10f), CropDragLimits(bounds, 4f / 3f, 50f))
        assertThat(locked.width / locked.height).isWithin(1e-4f).of(4f / 3f)
        assertThat(locked.topLeft).isEqualTo(start.topLeft)
        val edge = cropDragFrame(start, CropHandle.Right, Offset(-200f, 0f), CropDragLimits(bounds, 1f, 50f))
        assertThat(edge.width).isWithin(1e-3f).of(edge.height)
        assertThat(edge.center.y).isWithin(1e-3f).of(start.center.y)
        val stopped = coveredFrame(start, Rect(0f, 0f, 400f, 300f)) { it.left >= 10f }
        assertThat(stopped.left).isWithin(0.1f).of(10f)
    }

    @Test
    fun `회전하고 다시 만들어도 자르기 상태가 남는다`() {
        val restorer = StateRestorationTester(compose)
        var state: KCropState? = null
        restorer.setContent { state = rememberKCropState(size, KCropAspect.ratio(1, 1)) }
        state!!.rotateQuarter()
        state!!.setAngle(12f)
        state!!.flip()
        val before = state!!.result
        restorer.emulateSavedInstanceStateRestore()
        assertThat(state!!.result).isEqualTo(before)
        assertThat(state!!.aspect).isEqualTo(KCropAspect.ratio(1, 1))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `비트맵을 결과대로 자르고 뒤집고 돌린다`() {
        val bitmap = Bitmap.createBitmap(4, 2, Bitmap.Config.ARGB_8888)
        for (x in 0 until 4) {
            for (y in 0 until 2) {
                bitmap.setPixel(
                    x,
                    y,
                    if (x <
                        2
                    ) {
                        android.graphics.Color.RED
                    } else {
                        android.graphics.Color.BLUE
                    },
                )
            }
        }
        val source = bitmap.asImageBitmap()
        val full = Rect(0f, 0f, 4f, 2f)
        val flipped = source.cropTo(KCropResult(full, IntSize(4, 2), flipped = true)).asAndroidBitmap()
        assertThat(flipped.getPixel(0, 0)).isEqualTo(android.graphics.Color.BLUE)
        val turned = source.cropTo(KCropResult(full, IntSize(4, 2), quarterTurns = 1)).asAndroidBitmap()
        assertThat(turned.width).isEqualTo(2)
        assertThat(turned.height).isEqualTo(4)
        // 시계 방향으로 돌리면 왼쪽(빨강)이 위로 간다.
        assertThat(turned.getPixel(1, 0)).isEqualTo(android.graphics.Color.RED)
        assertThat(turned.getPixel(1, 3)).isEqualTo(android.graphics.Color.BLUE)
        val half = source.cropTo(KCropResult(Rect(1f, 0f, 2f, 1f), IntSize(2, 1))).asAndroidBitmap()
        // 미리 보기 크기의 결과를 두 배 큰 원본에 적용하면 결과도 두 배다.
        assertThat(half.width).isEqualTo(2)
        assertThat(half.getPixel(1, 1)).isEqualTo(android.graphics.Color.BLUE)
    }

    private fun setCropper(state: KCropState) {
        compose.setContent {
            CompositionLocalProvider(LocalKineticaReducedMotion provides true) {
                KImageCropper(state, ColorPainter(Color.Gray), Modifier.size(300.dp).testTag("crop"))
            }
        }
    }

    @Test
    fun `TalkBack 동작과 방향키로 영역을 옮기고 확대한다`() {
        val state = KCropState(size)
        setCropper(state)
        val node = compose.onNodeWithTag("crop")
        val config = node.fetchSemanticsNode().config
        assertThat(config[SemanticsProperties.StateDescription]).isEqualTo("400 by 300, rotated 0 degrees")
        val actions = config[SemanticsActions.CustomActions].associateBy { it.label }
        compose.runOnIdle { actions.getValue("Zoom in").action() }
        assertThat(state.result.outputWidth).isWithin(0.1f).of(400f / CROP_ZOOM_STEP)
        val x = state.box.cx
        node.requestFocus()
        node.performKeyInput { pressKey(Key.DirectionRight) }
        assertThat(state.box.cx).isGreaterThan(x)
        compose.runOnIdle { actions.getValue("Rotate 90 degrees left").action() }
        assertThat(state.quarterTurns).isEqualTo(3)
        compose.runOnIdle { actions.getValue("Reset crop").action() }
        assertThat(state.isChanged).isFalse()
    }

    @Test
    fun `꼭짓점 손잡이를 끌면 영역이 줄고 틀 안을 끌면 이미지가 움직이지만 원본 밖으로 나가지 않는다`() {
        val state = KCropState(size)
        setCropper(state)
        val density = compose.density.density
        // 300dp 정사각형, 여백 24dp 안에 400×300 상자를 맞추면 틀은 252×189dp이고 가운데에 있다.
        val corner = Offset(24f, 150f - 94.5f) * density
        compose.onNodeWithTag("crop").performTouchInput {
            down(corner)
            moveBy(Offset(30f, 20f) * density)
            moveBy(Offset(30f, 20f) * density)
            up()
        }
        compose.waitForIdle()
        assertThat(state.result.outputWidth).isLessThan(330f)
        assertThat(cropCovers(state.box, state.axes, image)).isTrue()
        compose.onNodeWithTag("crop").performTouchInput {
            val c = Offset(150f, 150f) * density
            down(c)
            moveBy(Offset(-200f, 0f) * density)
            moveBy(Offset(-200f, 0f) * density)
            up()
        }
        compose.waitForIdle()
        assertThat(cropCovers(state.box, state.axes, image)).isTrue()
        // 손가락을 왼쪽으로 밀면 영역은 원본 오른쪽 끝에 붙는다.
        assertThat(abs(state.result.rect.right - 400f)).isLessThan(0.5f)
    }
}

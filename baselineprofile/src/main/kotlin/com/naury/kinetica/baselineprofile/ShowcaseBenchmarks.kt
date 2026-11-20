package com.naury.kinetica.baselineprofile

import android.graphics.Point
import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 같은 시나리오를 프로파일 없이(CompilationMode.None)와 Baseline Profile만 적용해서(CompilationMode.Partial) 잰다.
 * 결과는 `baselineprofile/build/outputs/connected_android_test_additional_output/`의 JSON과 logcat에 나온다.
 * 에뮬레이터 값은 호스트 부하에 따라 흔들리므로 참고용이다. 실기기 측정 방법은 docs/evaluation.md.
 */
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun coldStartNoProfile() = coldStart(CompilationMode.None())

    @Test
    fun coldStartBaselineProfile() = coldStart(CompilationMode.Partial(BaselineProfileMode.Require))

    private fun coldStart(mode: CompilationMode) = rule.measureRepeated(
        packageName = SHOWCASE_PACKAGE,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = mode,
        startupMode = StartupMode.COLD,
        iterations = ITERATIONS,
        setupBlock = { pressHome() },
    ) {
        startActivityAndWait()
    }
}

/** 허브 스크롤과 동작 시트 열기의 프레임 시간. 반복마다 앱을 새로 띄워, 처음 그리는 화면의 JIT 비용이 들어가게 한다. */
@RunWith(AndroidJUnit4::class)
class InteractionBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun hubScrollNoProfile() = hubScroll(CompilationMode.None())

    @Test
    fun hubScrollBaselineProfile() = hubScroll(CompilationMode.Partial(BaselineProfileMode.Require))

    @Test
    fun sheetOpenNoProfile() = sheetOpen(CompilationMode.None())

    @Test
    fun sheetOpenBaselineProfile() = sheetOpen(CompilationMode.Partial(BaselineProfileMode.Require))

    private fun hubScroll(mode: CompilationMode) = rule.measureRepeated(
        packageName = SHOWCASE_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = mode,
        // COLD를 주면 setupBlock 다음에 앱을 끝내 버린다. 매번 새 프로세스로 띄우는 일은 setupBlock이 한다.
        startupMode = null,
        iterations = ITERATIONS,
        setupBlock = {
            killProcess()
            startShowcase()
            openHub()
        },
    ) {
        scrollHub()
    }

    private fun sheetOpen(mode: CompilationMode) = rule.measureRepeated(
        packageName = SHOWCASE_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = mode,
        // COLD를 주면 setupBlock 다음에 앱을 끝내 버린다. 매번 새 프로세스로 띄우는 일은 setupBlock이 한다.
        startupMode = null,
        iterations = ITERATIONS,
        setupBlock = {
            killProcess()
            startShowcase()
            openHub()
            openComponents()
            selectTab("내비게이션·오버레이")
            sheetButton = findInMiddle("동작 시트")
        },
    ) {
        // 측정 구간에는 누르기, 시트가 뜨기, 닫기만 넣는다. 버튼을 찾는 스크롤은 setupBlock에서 끝냈다.
        val at = sheetButton
        device.click(at.x, at.y)
        device.wait(Until.hasObject(By.text(SHEET_TITLE)), SHEET_TIMEOUT_MS)
        device.pressBack()
        device.wait(Until.gone(By.text(SHEET_TITLE)), SHEET_TIMEOUT_MS)
    }

    private var sheetButton = Point()
}

private const val ITERATIONS = 10
private const val SHEET_TITLE = "사진 3장"
private const val SHEET_TIMEOUT_MS = 3_000L

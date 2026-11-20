package com.naury.kinetica.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * sample-showcase를 움직여 Baseline Profile을 만든다. 테스트마다 나온 프로파일을 플러그인이 합쳐 sample-showcase에 두고,
 * 라이브러리 몫은 루트 `splitBaselineProfiles`가 패키지별로 나눠 각 모듈 `src/main/baseline-prof.txt`에 담는다.
 *
 * 시나리오를 테스트 여럿으로 나눈 까닭: 계측 테스트 하나가 출력 없이 5분을 넘기면 연결이 끊겨 실패한다.
 * 시나리오마다 앱을 처음부터 띄우므로 화면 상태가 섞이지 않는다.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    /** 앱 시작. 시작 프로파일(startup-prof.txt)에도 들어가 첫 화면까지의 코드를 dex 앞쪽에 모은다. */
    @Test
    fun startup() = rule.collect(SHOWCASE_PACKAGE, includeInStartupProfile = true) {
        startShowcase()
    }

    @Test
    fun hubScroll() = journey { scrollHub() }

    @Test
    fun componentTabs() = journey {
        openComponents()
        scrollComponentTabs(flings = 2)
    }

    @Test
    fun sheetsAndDialogs() = journey {
        openComponents()
        openAndCloseOverlays()
    }

    @Test
    fun glassSurfaces() = journey { browseSurfaces() }

    @Test
    fun navigationTransitions() = journey { browseNavigation() }

    @Test
    fun chatList() = journey { browseChat() }

    /** 첫 화면 → UI 키트 허브에서 시작하는 시나리오. 반복 수는 5분 안에 끝나도록 줄였다. */
    private fun journey(block: MacrobenchmarkScope.() -> Unit) = rule.collect(
        SHOWCASE_PACKAGE,
        maxIterations = MAX_ITERATIONS,
        stableIterations = STABLE_ITERATIONS,
    ) {
        killProcess()
        startShowcase()
        openHub()
        block()
    }

    private companion object {
        const val MAX_ITERATIONS = 3
        const val STABLE_ITERATIONS = 2
    }
}

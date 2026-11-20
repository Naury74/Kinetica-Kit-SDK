// 화면 비율과 대기 시간은 그 자리에서 읽는 편이 낫다.
@file:Suppress("MagicNumber")

package com.naury.kinetica.baselineprofile

import android.graphics.Point
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

/** 측정 대상 앱. */
internal const val SHOWCASE_PACKAGE = "com.naury.kinetica.showcase"

/** 쇼케이스 컴포넌트 화면의 탭 이름. sample-showcase COMPONENT_TABS와 같은 순서다. */
internal val COMPONENT_TABS = listOf(
    "기본", "입력", "미디어", "효과", "버튼·칩·카드", "내비게이션·오버레이", "피드백·로딩", "데이터·도메인", "소셜·모션", "통화",
)

private const val FIND_TIMEOUT_MS = 5_000L

// 쇼케이스 화면은 무한 애니메이션이 많아 UiDevice.waitForIdle이 매번 시간 초과까지 기다린다. 그래서 글자가 나타나기를 기다린다.

/** 앱을 처음부터 띄우고 첫 화면이 보일 때까지 기다린다. */
internal fun MacrobenchmarkScope.startShowcase() {
    pressHome()
    startActivityAndWait()
    device.wait(Until.hasObject(By.text("Kinetica")), FIND_TIMEOUT_MS)
}

/** [text]가 보일 때까지 기다렸다가 누른다. 화면 밖에 있으면 아래로 넘기며 찾는다. */
internal fun MacrobenchmarkScope.tapText(text: String, maxScrolls: Int = 8) {
    // 등장 애니메이션이나 재구성으로 노드가 바뀌면 찾은 객체가 낡아 클릭이 실패한다. 다시 찾아 누른다.
    repeat(STALE_RETRIES) { attempt ->
        val target = findText(text, maxScrolls) ?: error("\"$text\"를 찾지 못했습니다.")
        try {
            val center = target.visibleCenter
            device.click(center.x, center.y)
            device.waitForWindowUpdate(SHOWCASE_PACKAGE, 1_000)
            return
        } catch (e: StaleObjectException) {
            if (attempt == STALE_RETRIES - 1) throw e
            Thread.sleep(300)
        }
    }
}

private const val STALE_RETRIES = 4

/** [text]를 찾는다. 없으면 목록을 위로 끌어 올리며 [maxScrolls]번까지 다시 본다. */
internal fun MacrobenchmarkScope.findText(text: String, maxScrolls: Int = 8): UiObject2? {
    device.wait(Until.findObject(By.text(text)), FIND_TIMEOUT_MS)?.let { return it }
    repeat(maxScrolls) {
        drag(up = true, fraction = 0.35f)
        device.findObject(By.text(text))?.let { return it }
    }
    return null
}

/** [text]를 찾아 화면 아래쪽에 있으면 가운데 가까이 올린 뒤 그 중심 좌표를 준다. */
internal fun MacrobenchmarkScope.findInMiddle(text: String): Point {
    val found = findText(text) ?: error("\"$text\"를 찾지 못했습니다.")
    if (found.visibleCenter.y < device.displayHeight * 0.6f) return found.visibleCenter
    drag(up = true, fraction = 0.3f)
    return (device.findObject(By.text(text)) ?: error("\"$text\"를 찾지 못했습니다.")).visibleCenter
}

/** [text]가 나타나기를 기다린다. 나타났으면 true. */
internal fun MacrobenchmarkScope.waitText(text: String): Boolean = device.wait(Until.hasObject(By.text(text)), FIND_TIMEOUT_MS)

/** 화면 가운데를 세로로 빠르게 쓸어 목록을 [times]번 던진다. [down]이면 내용이 위로 올라간다. */
internal fun MacrobenchmarkScope.fling(times: Int, down: Boolean = true) {
    repeat(times) {
        val x = device.displayWidth / 2
        val (from, to) = (device.displayHeight * 0.78f).toInt() to (device.displayHeight * 0.3f).toInt()
        if (down) device.swipe(x, from, x, to, 8) else device.swipe(x, to, x, from, 8)
        Thread.sleep(450)
    }
}

/** 손가락을 천천히 움직여 화면 높이의 [fraction]만큼 끈다(던지지 않는다). */
private fun MacrobenchmarkScope.drag(up: Boolean, fraction: Float) {
    // 카드 안에 따로 스크롤되는 목록이 있으면 가운데를 끌 때 그 목록만 움직인다. 바깥 목록의 가장자리 여백을 끈다.
    // 화면 끝 몇 픽셀은 뒤로 가기 제스처 영역이라 피한다.
    val x = (device.displayWidth * 0.06f).toInt()
    val start = (device.displayHeight * 0.7f).toInt()
    val end = start - (device.displayHeight * fraction).toInt()
    if (up) device.swipe(x, start, x, end, 40) else device.swipe(x, end, x, start, 40)
    Thread.sleep(300)
}

/** 뒤로 가기를 누르고 전환이 끝나기를 잠깐 기다린다. */
internal fun MacrobenchmarkScope.back() {
    device.pressBack()
    Thread.sleep(600)
}

/** 첫 화면 → UI 키트 허브. */
internal fun MacrobenchmarkScope.openHub() {
    tapText("둘러보기")
    waitText("분류를 골라 데모로 들어갑니다")
}

/** 허브를 끝까지 내렸다가 다시 올린다. */
internal fun MacrobenchmarkScope.scrollHub() {
    fling(3, down = true)
    fling(3, down = false)
}

/** 허브 → 컴포넌트 화면의 첫 탭. */
internal fun MacrobenchmarkScope.openComponents() {
    tapText("기본")
    waitText("버튼·칩·카드")
}

/** 컴포넌트 화면에서 탭 [name]을 고른다. 탭 줄에 안 보이면 탭 줄을 옆으로 넘기며 찾는다. */
internal fun MacrobenchmarkScope.selectTab(name: String) {
    repeat(COMPONENT_TABS.size) {
        val tab = runCatching {
            device.findObjects(By.text(name))
                .filter { it.visibleBounds.top < device.displayHeight * 0.35f }
                .minByOrNull { it.visibleBounds.top }
        }.getOrNull()
        if (tab != null && runCatching { tab.click() }.isSuccess) {
            Thread.sleep(700)
            return
        }
        val y = runCatching { device.findObjects(By.text("미디어")).minOf { it.visibleBounds.centerY() } }.getOrNull() ?: return
        device.swipe((device.displayWidth * 0.8f).toInt(), y, (device.displayWidth * 0.2f).toInt(), y, 20)
        Thread.sleep(300)
    }
}

/** 컴포넌트 탭을 차례로 열고 목록을 [flings]번 던진다. */
internal fun MacrobenchmarkScope.scrollComponentTabs(flings: Int = 3) {
    COMPONENT_TABS.forEach { name ->
        selectTab(name)
        fling(flings, down = true)
    }
}

/** 내비게이션·오버레이 탭에서 다이얼로그 둘과 동작 시트를 열고 닫는다. */
internal fun MacrobenchmarkScope.openAndCloseOverlays(rounds: Int = 1) {
    selectTab("내비게이션·오버레이")
    repeat(rounds) {
        tapText("삭제 확인")
        waitText("사진을 삭제할까요?")
        back()
        tapText("버튼 셋")
        waitText("변경 사항을 저장할까요?")
        back()
        tapText("동작 시트")
        waitText("사진 3장")
        back()
    }
}

/** 허브 → 표면과 디자인(글래스, 단색, 톤 비교). */
internal fun MacrobenchmarkScope.browseSurfaces() {
    tapText("표면과 디자인")
    Thread.sleep(800)
    fling(3, down = true)
    fling(3, down = false)
    back()
}

/** 허브 → 앱 화면 예 → 메신저 대화 목록 → 대화 하나. */
internal fun MacrobenchmarkScope.browseChat() {
    tapText("앱 화면 예")
    tapText("메신저")
    waitText("디자인팀")
    fling(2, down = true)
    fling(2, down = false)
    tapText("디자인팀")
    Thread.sleep(800)
    fling(2, down = false)
    back()
    back()
    back()
}

/** 허브 → 화면 이동. 전환 몇 가지로 상세 화면을 열고 뒤로 간다. */
internal fun MacrobenchmarkScope.browseNavigation() {
    tapText("화면 이동")
    waitText("전환 고르기")
    listOf("Push", "Cube", "SheetStack", "Zoom").forEach { transition ->
        tapText(transition)
        tapText("알림")
        Thread.sleep(900)
        back()
    }
    fling(3, down = true)
    back()
}

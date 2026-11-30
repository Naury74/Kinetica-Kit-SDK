// 화면 모양 값(간격·크기·색)은 그 자리에서 읽는 편이 낫다.
@file:Suppress("MagicNumber")

package com.naury.kinetica.showcase

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.naury.kinetica.ui.KHoldRecordPhase
import com.naury.kinetica.ui.KHoldToRecordButton
import com.naury.kinetica.ui.KRecordButton
import com.naury.kinetica.ui.KShutterButton
import com.naury.kinetica.ui.KShutterPhase
import com.naury.kinetica.ui.KSlider
import com.naury.kinetica.ui.LocalKineticaContentColor
import com.naury.kinetica.ui.rememberKHoldToRecordState
import com.naury.kinetica.ui.rememberKShutterCountdown
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

private const val DEMO_SOURCE = "CaptureButtonDemos.kt"

/** 촬영과 녹음 버튼 데모. 카드마다 item 하나라서 화면 밖 카드의 반복 애니메이션은 돌지 않는다. */
internal fun LazyListScope.captureButtonDemos() {
    item { ShutterCard() }
    item { RecordToggleCard() }
    item { HoldToRecordCard() }
}

@Composable
private fun ShutterCard() {
    var shots by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    val countdown = rememberKShutterCountdown { busy = true }
    var steady by remember { mutableFloatStateOf(0.4f) }
    LaunchedEffect(busy) {
        if (!busy) return@LaunchedEffect
        delay(600)
        shots++
        busy = false
    }
    DemoCard(
        DEMO_SOURCE,
        "셔터 버튼",
        "누르면 바로 찍고, 자동 촬영을 켜면 링이 차오른 뒤 찍습니다. TalkBack은 남은 초를 1초에 한 번만 알려 줍니다. " +
            "오른쪽 버튼은 문서가 얼마나 반듯한지를 링으로 보여 주는 스캐너식입니다.",
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(Color(0xFF15171C), RoundedCornerShape(20.dp)),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KShutterButton(
                onClick = {
                    countdown.cancel()
                    busy = true
                },
                phase = when {
                    busy -> KShutterPhase.Capturing
                    countdown.isRunning -> KShutterPhase.Countdown
                    else -> KShutterPhase.Idle
                },
                progress = countdown::progress,
                remainingMillis = countdown::remainingMillis,
            )
            KShutterButton(
                onClick = { busy = true },
                phase = if (busy) KShutterPhase.Capturing else KShutterPhase.Countdown,
                progress = { steady },
                label = "문서 스캔",
                color = Color(0xFFFFD60A),
                progressColor = Color.White,
            )
        }
        Label("찍은 사진 ${shots}장", 13, color = LocalKineticaContentColor.current.copy(alpha = 0.7f))
        Label("문서 반듯함", 13, FontWeight.SemiBold)
        KSlider(steady, { steady = it }, Modifier.fillMaxWidth())
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("3초 뒤 자동 촬영") { countdown.start(3_000L) }
            Pill("자동 촬영 멈추기") { countdown.cancel() }
        }
    }
}

@Composable
private fun RecordToggleCard() {
    var recording by remember { mutableStateOf(false) }
    var startedAt by remember { mutableLongStateOf(0L) }
    val level = rememberDemoLevel(recording)
    DemoCard(
        DEMO_SOURCE,
        "녹음 버튼",
        "한 번 눌러 녹음하고 다시 눌러 멈춥니다. 소리 크기 링은 커질 때 빨리, 작아질 때 천천히 따라가서 말소리 사이에 떨리지 않습니다. 음성 메모 앱의 큰 버튼 자리에 맞습니다.",
    ) {
        Box(Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
            KRecordButton(
                recording = recording,
                onRecordingChange = {
                    if (it) startedAt = SystemClock.elapsedRealtime()
                    recording = it
                },
                level = { level.floatValue },
                elapsedMillis = { SystemClock.elapsedRealtime() - startedAt },
                label = "음성 메모",
            )
        }
    }
}

@Composable
private fun HoldToRecordCard() {
    val hold = rememberKHoldToRecordState()
    val level = rememberDemoLevel(hold.isActive)
    var note by remember { mutableStateOf("버튼을 누르고 있는 동안 녹음합니다.") }
    DemoCard(
        DEMO_SOURCE,
        "눌러서 말하기",
        "누르고 있는 동안 녹음하고 떼면 보냅니다. 위로 밀면 잠기고, 시작 쪽으로 밀면 취소됩니다. 잠그거나 취소한 손가락으로는 다시 시작하지 않습니다. " +
            "TalkBack에서는 두 번 탭으로 켜고 끕니다.",
    ) {
        Label(note, 13, color = LocalKineticaContentColor.current.copy(alpha = 0.7f))
        // 잠금 레일은 버튼 위로, 취소 안내는 시작 쪽으로 나오므로 둘 다 자리를 둔다.
        Box(Modifier.fillMaxWidth().padding(top = 120.dp, bottom = 8.dp), contentAlignment = Alignment.CenterEnd) {
            KHoldToRecordButton(
                onStart = { note = "녹음 중" },
                onSend = { ms -> note = "${ms / 1_000L}초 길이로 보냈어요." },
                onLock = { note = "잠겼어요. 다시 누르면 보냅니다." },
                onCancel = { note = "녹음을 취소했어요." },
                level = { level.floatValue },
                state = hold,
                modifier = Modifier.padding(end = 24.dp),
            )
        }
        if (hold.phase == KHoldRecordPhase.Locked) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("취소") { hold.cancel() }
                Pill("보내기", filled = true) { hold.send() }
            }
        }
    }
}

/** 녹음 대신 쓰는 가짜 소리 크기. 말하듯 오르내린다. 값은 그리기 단계에서만 읽는다. */
@Composable
private fun rememberDemoLevel(active: Boolean): MutableFloatState {
    val level = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(active) {
        var tick = 0L
        while (active) {
            tick++
            val t = tick * 0.05f
            level.floatValue = (0.15f + 0.75f * abs(sin(t * 2.3f)) * (0.5f + Random.nextFloat() * 0.5f)).coerceIn(0f, 1f)
            delay(50)
        }
        level.floatValue = 0f
    }
    return level
}

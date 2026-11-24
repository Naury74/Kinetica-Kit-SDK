// 탐색 막대의 그리기와 시간 글자를 모은 파일이다. 공개하지 않는 색 묶음 클래스가 하나뿐이라 detekt가 그 이름을 요구한다.
@file:Suppress("MatchingDeclarationName")

package com.naury.kinetica.ui

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.roundToInt

/** 탐색 막대 색. [played]는 재생한 구간과 손잡이, [track]은 빈 막대, [buffer]는 받아 둔 구간이다. */
internal class SeekPaint(val played: Color, val track: Color, val buffer: Color)

/** 막대를 그린다. 구간 경계마다 틈을 두고, 끄는 동안 지금 구간은 조금 더 굵게 그린다. */
internal fun DrawScope.drawSeekBar(model: SeekModel, bufferedMillis: Long, rtl: Boolean, paint: SeekPaint) {
    if (rtl) {
        scale(-1f, 1f) { drawSeekLine(model, bufferedMillis, paint) }
    } else {
        drawSeekLine(model, bufferedMillis, paint)
    }
}

private fun DrawScope.drawSeekLine(model: SeekModel, bufferedMillis: Long, paint: SeekPaint) {
    val grab = model.grab.value.coerceAtLeast(0f)
    val inset = THUMB_GRABBED.toPx()
    val length = (size.width - inset * 2).coerceAtLeast(0f)
    val cy = size.height / 2
    val thick = TRACK.toPx() + (TRACK_GRABBED.toPx() - TRACK.toPx()) * grab
    val played = model.fraction(model.shownMs())
    val loaded = model.fraction(bufferedMillis)
    val marks = model.markFractions
    val segments = marks.size + 1
    val gap = CHAPTER_GAP.toPx()
    for (i in 0 until segments) {
        val from = if (i == 0) 0f else marks[i - 1]
        val to = if (i == segments - 1) 1f else marks[i]
        val x0 = inset + from * length + if (i > 0) gap / 2 else 0f
        val x1 = inset + to * length - if (i < segments - 1) gap / 2 else 0f
        if (x1 <= x0) continue
        val current = segments > 1 && played >= from && played <= to
        val h = if (current) thick * (1f + CURRENT_GROW * grab) else thick
        val top = cy - h / 2
        val r = CornerRadius(h / 2)
        drawRoundRect(paint.track, Offset(x0, top), Size(x1 - x0, h), r)
        val bx = (inset + loaded * length).coerceIn(x0, x1)
        if (loaded > played && bx > x0) drawRoundRect(paint.buffer, Offset(x0, top), Size(bx - x0, h), r)
        val px = (inset + played * length).coerceIn(x0, x1)
        if (px > x0) drawRoundRect(paint.played, Offset(x0, top), Size(px - x0, h), r)
    }
    val thumb = THUMB.toPx() + (THUMB_GRABBED.toPx() - THUMB.toPx()) * grab
    drawCircle(paint.played, thumb, Offset(inset + played * length, cy))
}

/** 막대와, 끄는 동안 손잡이 위에 뜨는 미리 보기. 미리 보기는 막대 위쪽 바깥에 놓여 아래 내용을 밀지 않는다. */
@Composable
internal fun SeekTrack(model: SeekModel, bar: Modifier, thumbnail: (@Composable (Long) -> Unit)?, surface: SurfaceStyle) {
    // 끄는 위치는 미리 보기와 배치 단계만 읽어, 끄는 동안 이 함수 전체를 다시 구성하지 않는다.
    val dragging by remember(model) { derivedStateOf { model.scrub != null } }
    Layout(
        content = {
            Box(bar)
            if (thumbnail != null && dragging) SeekPreview(model, thumbnail, surface)
        },
    ) { measurables, constraints ->
        val track = measurables[0].measure(constraints)
        val preview = measurables.getOrNull(1)?.measure(Constraints(maxWidth = constraints.maxWidth))
        val scrub = model.scrub
        layout(track.width, track.height) {
            track.place(0, 0)
            if (preview != null && scrub != null) {
                val inset = THUMB_GRABBED.toPx()
                val along = inset + (track.width - inset * 2) * model.fraction(scrub)
                val center = if (layoutDirection == LayoutDirection.Rtl) track.width - along else along
                val x = (center - preview.width / 2f).roundToInt().coerceIn(0, (track.width - preview.width).coerceAtLeast(0))
                // 손잡이의 실제 x에 맞추므로 RTL에서 다시 뒤집지 않게 place를 쓴다.
                preview.place(x, track.height / 2 - THUMB_GRABBED.roundToPx() - PREVIEW_GAP.roundToPx() - preview.height)
            }
        }
    }
}

@Composable
private fun SeekPreview(model: SeekModel, thumbnail: @Composable (Long) -> Unit, surface: SurfaceStyle) {
    val ms = model.scrub ?: return
    val shape = RoundedCornerShape(PREVIEW_CORNER)
    Column(
        Modifier
            .clearAndSetSemantics { }
            .clip(shape)
            .background(if (surface.isDark) Color(PREVIEW_DARK) else Color(PREVIEW_LIGHT))
            .padding(PREVIEW_PADDING),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.clip(RoundedCornerShape(PREVIEW_CORNER - PREVIEW_PADDING))) { thumbnail(ms) }
        ThemedText(
            formatClock(ms),
            Modifier.padding(top = PREVIEW_PADDING),
            TextStyle(color = Color.White, fontSize = 12.sp, fontFeatureSettings = "tnum"),
        )
    }
}

/** 막대 아래 줄. 경과 시간, 지금 구간 이름, 남은 시간. 막대 노드가 같은 내용을 읽으므로 TalkBack에서는 숨긴다. */
@Composable
internal fun SeekTimes(model: SeekModel, chapters: List<KSeekChapter>, surface: SurfaceStyle) {
    val second by remember(model) { derivedStateOf { model.shownMs() / SEEK_SECOND_MS } }
    val shown = second * SEEK_SECOND_MS
    val style = KineticaTheme.typography.captionSmall.copy(color = surface.muted(TIME_ALPHA), fontFeatureSettings = "tnum")
    val title = chapterAt(chapters, shown)?.title
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics { }.padding(horizontal = TIME_INSET),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ThemedText(formatClock(shown), style = style)
        ThemedText(
            title.orEmpty(),
            Modifier.weight(1f).padding(horizontal = 8.dp),
            style = style.copy(textAlign = TextAlign.Center, color = surface.contentColor),
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
        )
        ThemedText("-" + formatClock(model.duration - shown), style = style)
    }
}

/** 시계 꼴 시간. 한 시간 미만은 "1:05", 넘으면 "1:02:03"이다. 음수는 0으로 본다. */
internal fun formatClock(ms: Long): String {
    val total = ms.coerceAtLeast(0L) / SEEK_SECOND_MS
    val hours = total / SECONDS_PER_HOUR
    val minutes = total % SECONDS_PER_HOUR / SECONDS_PER_MINUTE
    val seconds = total % SECONDS_PER_MINUTE
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}

/** TalkBack이 읽는 시간. [locale]에 맞춰 "1분 20초", "1 minute, 20 seconds"처럼 만든다. 0인 단위는 뺀다. */
// formatMeasures는 가변 인자만 받는다. 값은 셋뿐이라 배열 복사 비용은 없다시피 하다.
@Suppress("SpreadOperator")
internal fun spokenDuration(ms: Long, locale: Locale): String =
    spokenDuration(ms, MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.WIDE))

/**
 * [format]으로 만든 [spokenDuration]. 구성할 때마다 [MeasureFormat]을 새로 얻지 않도록 호출하는 쪽이 기억해 둔다.
 * [tenths]면 초를 소수 한 자리까지 읽는다.
 */
@Suppress("SpreadOperator")
internal fun spokenDuration(ms: Long, format: MeasureFormat, tenths: Boolean = false): String {
    val total = ms.coerceAtLeast(0L) / SEEK_SECOND_MS
    val hours = total / SECONDS_PER_HOUR
    val minutes = total % SECONDS_PER_HOUR / SECONDS_PER_MINUTE
    val seconds = total % SECONDS_PER_MINUTE
    val tenth = if (tenths) ms.coerceAtLeast(0L) % SEEK_SECOND_MS / TENTH_MS else 0L
    val parts = buildList {
        if (hours > 0) add(Measure(hours, MeasureUnit.HOUR))
        if (minutes > 0) add(Measure(minutes, MeasureUnit.MINUTE))
        if (seconds > 0 || tenth > 0 || isEmpty()) add(Measure(seconds + tenth / TENTHS, MeasureUnit.SECOND))
    }
    return format.formatMeasures(*parts.toTypedArray())
}

internal val THUMB_GRABBED = 10.dp
private val THUMB = 6.dp
private val TRACK = 4.dp
private val TRACK_GRABBED = 8.dp
private val CHAPTER_GAP = 3.dp
private val PREVIEW_GAP = 8.dp
private val PREVIEW_CORNER = 12.dp
private val PREVIEW_PADDING = 3.dp
private val TIME_INSET = 4.dp
private const val CURRENT_GROW = 0.5f
private const val TIME_ALPHA = 0.7f
private const val PREVIEW_DARK = 0xE6202024
private const val PREVIEW_LIGHT = 0xE62A2A2E
internal const val SEEK_SECOND_MS = 1_000L
private const val TENTH_MS = 100L
private const val TENTHS = 10.0
private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3_600L

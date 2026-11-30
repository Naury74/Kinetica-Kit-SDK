package com.naury.kinetica.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 권한 하나의 지금 상태. [KPermissionPrompt]가 이 값에 맞는 문구와 버튼을 고른다. */
public enum class KPermissionStatus {
    /** 허용됨. [KPermissionPrompt]는 아무것도 그리지 않는다. */
    Granted,

    /** 아직 한 번도 묻지 않았다. 요청하면 시스템 권한 창이 뜬다. */
    NotRequested,

    /** 거절했지만 다시 요청하면 시스템 권한 창이 또 뜬다. */
    Denied,

    /** 여러 번 거절해 시스템이 더는 권한 창을 띄우지 않는다. 앱 설정에서 사용자가 직접 켜야 한다. */
    PermanentlyDenied,

    /** 일부만 허용했다. Android 14의 '선택한 사진만 허용'처럼 고른 항목만 쓸 수 있는 상태다. */
    Partial,
    ;

    public companion object {
        /**
         * 호스트가 아는 사실로 상태를 고른다. [granted]가 가장 앞서고, 그다음 [partiallyGranted], [requestedBefore] 순이다.
         * 요청한 적이 있는데 [shouldShowRationale]이 `false`면 [PermanentlyDenied]로 본다.
         *
         * 시스템 권한 창을 뒤로 가기로 닫은 경우에도 Android는 [shouldShowRationale]을 `false`로 줄 수 있으므로,
         * [requestedBefore]는 권한 창에서 실제로 거절 결과를 받았을 때만 `true`로 기록하는 편이 정확하다.
         *
         * @param shouldShowRationale `ActivityCompat.shouldShowRequestPermissionRationale` 결과
         */
        @JvmStatic
        public fun of(
            granted: Boolean,
            requestedBefore: Boolean,
            shouldShowRationale: Boolean,
            partiallyGranted: Boolean = false,
        ): KPermissionStatus = when {
            granted -> Granted
            partiallyGranted -> Partial
            !requestedBefore -> NotRequested
            shouldShowRationale -> Denied
            else -> PermanentlyDenied
        }
    }
}

/**
 * 권한이 없어 기능을 쓸 수 없을 때 그 자리에 놓는 안내. [KEmptyState] 위에 상태별 문구와 버튼을 얹는다.
 * 이 컴포넌트는 권한을 직접 요청하지 않는다. 호스트가 [onRequest]에서 권한 요청 런처를 부르고, 결과로 [status]를 바꾼다.
 *
 * 상태마다 버튼이 다르다.
 * - [KPermissionStatus.NotRequested], [KPermissionStatus.Denied]: 요청 버튼 하나
 * - [KPermissionStatus.PermanentlyDenied]: 시스템 창이 더는 뜨지 않으므로 앱 설정 열기 버튼 하나
 * - [KPermissionStatus.Partial]: 더 허용하는 요청 버튼과 앱 설정 열기 버튼
 * - [KPermissionStatus.Granted]: 아무것도 그리지 않는다.
 *
 * [alternativeLabel]을 주면 권한 없이 할 수 있는 길을 글자 버튼으로 맨 아래에 둔다. 사진 권한이라면 시스템 사진 선택기로
 * '사진 하나만 고르기' 같은 길이다.
 *
 * 가로 화면의 낮은 시트처럼 세로 자리가 좁으면 [compact]를 켠다. 그림을 그리지 않고 글자와 간격을 줄이며, 버튼이 한 줄에 다 들어가면
 * 가로로 나란히 놓는다. 이때 주 버튼이 끝 쪽에 온다. 다 들어가지 않으면 보통 크기처럼 세로로 쌓는다.
 *
 * 문구를 직접 줄 때는 이렇게 쓰면 읽기 쉽다. 제목은 무엇을 할 수 있게 되는지 한 줄로, 설명은 왜 필요한지와 어디에 쓰는지
 * 한두 문장으로 쓴다. 버튼은 누르면 일어날 일을 동사로 쓴다. 거절한 사용자를 탓하는 말이나 겁주는 말은 피한다.
 * 기본 문구는 권한 종류를 모르는 일반 문장이므로, '사진'이나 '카메라'처럼 무엇인지 넣은 문구로 바꾸는 편이 좋다.
 *
 * ```kotlin
 * KPermissionPrompt(
 *     status = status,
 *     onRequest = { launcher.launch(Manifest.permission.CAMERA) },
 *     title = "사진을 찍으려면 카메라가 필요해요",
 *     message = "문서를 찍어 바로 스캔해요. 찍은 사진은 기기에만 저장돼요.",
 *     alternativeLabel = "갤러리에서 고르기",
 *     onAlternative = ::pickFromGallery,
 * )
 * ```
 *
 * @param onRequest 요청 버튼을 눌렀을 때. 호스트가 시스템 권한 요청을 띄운다.
 * @param onOpenSettings 설정 열기 버튼을 눌렀을 때. `null`이면 [kOpenAppSettings]로 이 앱의 설정 화면을 연다.
 * @param title 제목. 기본값은 [status]에 맞는 일반 문구다.
 * @param message 제목 아래 설명. `null`이면 두지 않는다.
 * @param requestLabel 요청 버튼 이름
 * @param settingsLabel 설정 열기 버튼 이름
 * @param alternativeLabel 권한 없이 가는 길의 버튼 이름. `null`이면 두지 않는다.
 * @param onAlternative [alternativeLabel] 버튼을 눌렀을 때
 * @param art 원판 안 그림. 기본값은 자물쇠 그림이다. [compact]면 그리지 않는다.
 * @param compact 좁은 자리에 맞춘 작은 배치를 쓸지
 */
@Composable
public fun KPermissionPrompt(
    status: KPermissionStatus,
    onRequest: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: (() -> Unit)? = null,
    title: String = KPermissionPromptDefaults.title(status),
    message: String? = KPermissionPromptDefaults.message(status),
    requestLabel: String = KPermissionPromptDefaults.requestLabel(status),
    settingsLabel: String = KPermissionPromptDefaults.settingsLabel(),
    alternativeLabel: String? = null,
    onAlternative: () -> Unit = {},
    art: @Composable () -> Unit = { KEmptyIcon(KEmptyIconKind.NoPermission) },
    surface: SurfaceStyle = KineticaTheme.surface,
    compact: Boolean = false,
) {
    if (status == KPermissionStatus.Granted) return
    val context = LocalContext.current
    val openSettings: () -> Unit = onOpenSettings ?: { context.kOpenAppSettings() }
    if (compact) {
        CompactPrompt(title, message, modifier, surface) {
            when (status) {
                KPermissionStatus.PermanentlyDenied -> KButton(settingsLabel, openSettings, surface = surface)

                KPermissionStatus.Partial -> {
                    KButton(requestLabel, onRequest, surface = surface)
                    KButton(settingsLabel, openSettings, variant = KVariant.Tonal, surface = surface)
                }

                else -> KButton(requestLabel, onRequest, surface = surface)
            }
            alternativeLabel?.let { KButton(it, onAlternative, variant = KVariant.Text, surface = surface) }
        }
        return
    }
    KEmptyState(title, modifier, message, art, surface = surface, action = {
        Column(
            Modifier.widthIn(min = BUTTON_MIN_WIDTH),
            verticalArrangement = Arrangement.spacedBy(BUTTON_GAP),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (status) {
                KPermissionStatus.PermanentlyDenied -> KButton(settingsLabel, openSettings, fullWidth = true, surface = surface)

                KPermissionStatus.Partial -> {
                    KButton(requestLabel, onRequest, fullWidth = true, surface = surface)
                    KButton(settingsLabel, openSettings, variant = KVariant.Tonal, fullWidth = true, surface = surface)
                }

                else -> KButton(requestLabel, onRequest, fullWidth = true, surface = surface)
            }
            alternativeLabel?.let {
                KButton(it, onAlternative, variant = KVariant.Text, fullWidth = true, surface = surface)
            }
        }
    })
}

/** 그림 없이 제목, 설명, 버튼만 촘촘히 놓는 [KPermissionPrompt]의 작은 배치. [buttons]는 중요한 것부터 넣는다. */
@Composable
private fun CompactPrompt(title: String, message: String?, modifier: Modifier, surface: SurfaceStyle, buttons: @Composable () -> Unit) {
    val ink = surface.contentColor
    Column(
        modifier.padding(horizontal = COMPACT_PADDING_H, vertical = COMPACT_PADDING_V).widthIn(max = COMPACT_MAX_WIDTH),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ThemedText(
            title,
            Modifier.semantics { heading() },
            style = TextStyle(
                color = ink,
                fontSize = 17.sp,
                fontWeight = KineticaTheme.design.title(FontWeight.SemiBold),
                textAlign = TextAlign.Center,
                lineBreak = PhraseBreak,
            ),
        )
        message?.let {
            Spacer(Modifier.height(COMPACT_TEXT_GAP))
            ThemedText(
                it,
                style = TextStyle(
                    color = surface.muted(COMPACT_MESSAGE_MUTED),
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                ),
            )
        }
        Spacer(Modifier.height(COMPACT_ACTION_GAP))
        CompactButtons(buttons)
    }
}

/**
 * 버튼이 한 줄에 다 들어가면 가로로 나란히, 아니면 같은 폭으로 세로로 쌓는다. 가로일 때는 첫 버튼(주 버튼)을 끝 쪽에 둔다.
 * 다 들어가는지는 버튼의 최대 고유 폭으로 정해서 한 번만 잰다.
 */
@Composable
private fun CompactButtons(buttons: @Composable () -> Unit) {
    Layout(buttons) { measurables, constraints ->
        val gap = BUTTON_GAP.roundToPx()
        val wants = measurables.map { it.maxIntrinsicWidth(constraints.maxHeight) }
        val total = wants.sum() + gap * (measurables.size - 1).coerceAtLeast(0)
        if (total <= constraints.maxWidth) {
            val placeables = measurables.mapIndexed { i, m -> m.measure(Constraints.fixedWidth(wants[i])) }
            val height = placeables.maxOfOrNull { it.height } ?: 0
            val width = total.coerceAtLeast(constraints.minWidth)
            layout(width, height) {
                var x = (width - total) / 2
                placeables.asReversed().forEach {
                    it.placeRelative(x, (height - it.height) / 2)
                    x += it.width + gap
                }
            }
        } else {
            val column = (wants.maxOrNull() ?: 0).coerceAtLeast(BUTTON_MIN_WIDTH.roundToPx()).coerceAtMost(constraints.maxWidth)
            val placeables = measurables.map { it.measure(Constraints.fixedWidth(column)) }
            val height = placeables.sumOf { it.height } + gap * (placeables.size - 1).coerceAtLeast(0)
            val width = column.coerceAtLeast(constraints.minWidth)
            layout(width, height) {
                var y = 0
                placeables.forEach {
                    it.placeRelative((width - it.width) / 2, y)
                    y += it.height + gap
                }
            }
        }
    }
}

/** [KPermissionPrompt]의 기본 문구. 기기 언어를 따르며, 권한 종류를 모르는 일반 문장이다. */
public object KPermissionPromptDefaults {
    /** [status]에 맞는 제목. [KPermissionStatus.Granted]면 빈 문자열이다. */
    @Composable
    public fun title(status: KPermissionStatus): String = when (status) {
        KPermissionStatus.Granted -> ""
        KPermissionStatus.NotRequested -> stringResource(R.string.kinetica_ui_permission_title_not_requested)
        KPermissionStatus.Denied -> stringResource(R.string.kinetica_ui_permission_title_denied)
        KPermissionStatus.PermanentlyDenied -> stringResource(R.string.kinetica_ui_permission_title_blocked)
        KPermissionStatus.Partial -> stringResource(R.string.kinetica_ui_permission_title_partial)
    }

    /** [status]에 맞는 설명. [KPermissionStatus.Granted]면 `null`이다. */
    @Composable
    public fun message(status: KPermissionStatus): String? = when (status) {
        KPermissionStatus.Granted -> null
        KPermissionStatus.NotRequested -> stringResource(R.string.kinetica_ui_permission_message_not_requested)
        KPermissionStatus.Denied -> stringResource(R.string.kinetica_ui_permission_message_denied)
        KPermissionStatus.PermanentlyDenied -> stringResource(R.string.kinetica_ui_permission_message_blocked)
        KPermissionStatus.Partial -> stringResource(R.string.kinetica_ui_permission_message_partial)
    }

    /** [status]에서 요청 버튼 이름. 처음이면 '허용하기', 거절 뒤면 '다시 요청하기', 일부 허용이면 '더 허용하기'다. */
    @Composable
    public fun requestLabel(status: KPermissionStatus): String = when (status) {
        KPermissionStatus.Denied -> stringResource(R.string.kinetica_ui_permission_ask_again)
        KPermissionStatus.Partial -> stringResource(R.string.kinetica_ui_permission_allow_more)
        else -> stringResource(R.string.kinetica_ui_permission_allow)
    }

    /** 설정 열기 버튼 이름 */
    @Composable
    public fun settingsLabel(): String = stringResource(R.string.kinetica_ui_permission_open_settings)
}

/**
 * [packageName] 앱의 '앱 정보' 설정 화면을 여는 인텐트. 사용자는 여기서 권한을 직접 켤 수 있다.
 * Activity가 아닌 [Context]에서도 열 수 있도록 [Intent.FLAG_ACTIVITY_NEW_TASK]를 붙인다.
 */
public fun kAppSettingsIntent(packageName: String): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

/**
 * 이 앱의 '앱 정보' 설정 화면을 연다. 그 화면을 처리할 앱이 없는 기기에서는 시스템 설정 첫 화면을 연다.
 *
 * @return 어느 화면이든 열었으면 `true`, 둘 다 열 수 없으면 `false`
 */
public fun Context.kOpenAppSettings(): Boolean {
    val starter = findActivity() ?: this
    val detail = kAppSettingsIntent(packageName)
    return tryStart(starter, detail) ||
        tryStart(starter, Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private fun tryStart(context: Context, intent: Intent): Boolean = try {
    context.startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
}

private tailrec fun Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private val BUTTON_MIN_WIDTH = 200.dp
private val BUTTON_GAP = 8.dp
private val COMPACT_PADDING_H = 20.dp
private val COMPACT_PADDING_V = 12.dp
private val COMPACT_MAX_WIDTH = 560.dp
private val COMPACT_TEXT_GAP = 4.dp
private val COMPACT_ACTION_GAP = 12.dp
private const val COMPACT_MESSAGE_MUTED = 0.68f

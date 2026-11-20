package com.example.consumer.recent

import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import com.naury.kinetica.ui.KAvatarData
import com.naury.kinetica.ui.KButton
import com.naury.kinetica.ui.KChatInput
import com.naury.kinetica.ui.KChatMessage
import com.naury.kinetica.ui.KChatSender
import com.naury.kinetica.ui.KChatSide
import com.naury.kinetica.ui.KChatThread
import com.naury.kinetica.ui.KCropAspect
import com.naury.kinetica.ui.KCropControls
import com.naury.kinetica.ui.KDetentSheet
import com.naury.kinetica.ui.KDialog
import com.naury.kinetica.ui.KEmojiPicker
import com.naury.kinetica.ui.KFormErrorSummary
import com.naury.kinetica.ui.KFormRules
import com.naury.kinetica.ui.KImageCropper
import com.naury.kinetica.ui.KListItem
import com.naury.kinetica.ui.KPhoneInput
import com.naury.kinetica.ui.KPhoneNumber
import com.naury.kinetica.ui.KQuad
import com.naury.kinetica.ui.KQuadEditor
import com.naury.kinetica.ui.KScannerOverlay
import com.naury.kinetica.ui.KSeekBar
import com.naury.kinetica.ui.KSeekChapter
import com.naury.kinetica.ui.KTextField
import com.naury.kinetica.ui.KineticaColors
import com.naury.kinetica.ui.KineticaScaffold
import com.naury.kinetica.ui.KineticaTheme
import com.naury.kinetica.ui.SurfaceStyles
import com.naury.kinetica.ui.from
import com.naury.kinetica.ui.kFormField
import com.naury.kinetica.ui.kLoadMoreFooter
import com.naury.kinetica.ui.material
import com.naury.kinetica.ui.rememberKChatThreadState
import com.naury.kinetica.ui.rememberKCropState
import com.naury.kinetica.ui.rememberKDetentSheetState
import com.naury.kinetica.ui.rememberKEmojiPickerState
import com.naury.kinetica.ui.rememberKFormState
import com.naury.kinetica.ui.rememberKLoadMoreState
import kotlinx.coroutines.delay

/**
 * Material 3 색 체계로 키트를 맞춘 앱. 키트 색과 단색 표면을 colorScheme 하나에서 만든다(1.0.0-alpha08 API).
 * 다크 모드는 인텐트로 고른다.
 */
@Composable
private fun M3KitTheme(dark: Boolean, content: @Composable () -> Unit) {
    val scheme = if (dark) darkColorScheme(primary = Color(0xFF9ECAFF)) else lightColorScheme(primary = Color(0xFF1565C0))
    MaterialTheme(colorScheme = scheme) {
        KineticaTheme(
            darkTheme = dark,
            surface = SurfaceStyles.material(scheme),
            colors = KineticaColors.from(scheme),
            textStyle = MaterialTheme.typography.bodyLarge,
            content = content,
        )
    }
}

/** 시나리오 (마): Material 3 가입 화면. 폼 검증의 첫 오류 포커스, 전화번호 입력, 목록 끝 불러오기. */
class NewKit3FormActivity : ComponentActivity() {
    /** 제출이 성공했을 때 받은 값. 테스트가 읽는다. */
    var submitted: Map<String, String>? = null

    /** 불러온 쪽 수. 테스트가 읽는다. */
    var pagesLoaded = 0

    @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = intent.getBooleanExtra(EXTRA_DARK, false)
        setContent {
            M3KitTheme(dark) {
                Scaffold(topBar = { TopAppBar(title = { Text("가입") }) }) { padding ->
                    val form = rememberKFormState {
                        field("name", KFormRules.required())
                        field("email", KFormRules.required(), KFormRules.email())
                        field("phone", KFormRules.required(), KFormRules.phone())
                    }
                    var phone by rememberSaveable(stateSaver = KPhoneNumber.Saver) { mutableStateOf(KPhoneNumber.empty()) }
                    val rows = remember { mutableStateListOf<String>().apply { repeat(PAGE) { add("행 $it") } } }
                    val list = rememberLazyListState()
                    val more = rememberKLoadMoreState(list, threshold = 3) {
                        delay(LOAD_DELAY_MILLIS)
                        val start = rows.size
                        repeat(PAGE) { rows += "행 ${start + it}" }
                        pagesLoaded++
                        pagesLoaded < MAX_PAGES
                    }
                    LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("list"), state = list) {
                        item {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                KTextField(form["name"], { form["name"] = it }, "이름", Modifier.kFormField(form, "name").testTag("name"), error = form.errorOf("name"))
                                KTextField(form["email"], { form["email"] = it }, "이메일", Modifier.kFormField(form, "email").testTag("email"), error = form.errorOf("email"))
                                KPhoneInput(
                                    phone,
                                    { phone = it; form["phone"] = it.e164 },
                                    Modifier.kFormField(form, "phone").testTag("phone"),
                                    error = form.errorOf("phone"),
                                )
                                KFormErrorSummary(form)
                                Button(onClick = { form.submit { submitted = it } }, Modifier.testTag("submit")) { Text("가입하기") }
                            }
                        }
                        items(rows, key = { it }) { KListItem(it) }
                        kLoadMoreFooter(more, Modifier.testTag("footer"))
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_DARK: String = "dark"
        private const val PAGE = 20
        private const val MAX_PAGES = 2
        private const val LOAD_DELAY_MILLIS = 200L
    }
}

/** 시나리오 (바): 대화 목록과 이모지 선택. 선택판은 Compose Dialog 창과 Popup 창 안에 띄운다. */
class NewKit3ChatActivity : ComponentActivity() {
    /** 이모지를 고른 횟수. 테스트가 읽는다. */
    var picked = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            M3KitTheme(dark = false) {
                val me = remember { KChatSender("me", KAvatarData("나")) }
                val friend = remember { KChatSender("minji", KAvatarData("민지")) }
                val now = remember { System.currentTimeMillis() }
                val messages = remember {
                    mutableStateListOf(
                        KChatMessage(1L, friend, KChatSide.Received, now - 60_000L, "내일 몇 시에 볼까요?"),
                        KChatMessage(2L, me, KChatSide.Sent, now - 30_000L, "두 시 어때요?"),
                    )
                }
                var nextKey by remember { mutableLongStateOf(3L) }
                var dialogPicker by remember { mutableStateOf(false) }
                var popupPicker by remember { mutableStateOf(false) }
                val draft = rememberTextFieldState()
                val thread = rememberKChatThreadState()
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { dialogPicker = true }) { Text("창 이모지") }
                        Button(onClick = { popupPicker = !popupPicker }) { Text("팝업 이모지") }
                    }
                    KChatThread(
                        messages = messages,
                        modifier = Modifier.weight(1f).testTag("thread"),
                        state = thread,
                        showSenderNames = true,
                        input = {
                            KChatInput(draft, onSend = {
                                messages += KChatMessage(nextKey++, me, KChatSide.Sent, System.currentTimeMillis(), draft.text.toString())
                                draft.clearText()
                                thread.cancelReply()
                            })
                        },
                    )
                }
                val onPick: (String) -> Unit = { emoji ->
                    picked++
                    draft.edit { append(emoji) }
                }
                if (dialogPicker) {
                    Dialog(onDismissRequest = { dialogPicker = false }) {
                        // Dialog 창 안은 KineticaTheme이 이어지지 않으므로 다시 감싼다.
                        M3KitTheme(dark = false) {
                            KEmojiPicker(onPick, Modifier.fillMaxWidth().height(360.dp).testTag("dialogPicker"), rememberKEmojiPickerState())
                        }
                    }
                }
                if (popupPicker) {
                    Popup(onDismissRequest = { popupPicker = false }) {
                        M3KitTheme(dark = false) {
                            KEmojiPicker(onPick, Modifier.fillMaxWidth().height(300.dp).testTag("popupPicker"), searchable = false)
                        }
                    }
                }
            }
        }
    }
}

/** 시나리오 (사): 자르기, 문서 스캐너 덮개와 꼭짓점 편집, 탐색 막대. 다이얼로그와 고정 시트는 ui-testing 도우미로 확인한다. */
class NewKit3MediaActivity : ComponentActivity() {
    /** 탐색 막대가 마지막으로 알린 위치. 테스트가 읽는다. */
    var seekMillis = 0L

    /** 꼭짓점 편집이 끝난 횟수 */
    var quadEdits = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val photo = Bitmap.createBitmap(PHOTO_W, PHOTO_H, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.rgb(90, 140, 200)) }
            .asImageBitmap()
        setContent {
            KineticaTheme(surface = SurfaceStyles.CleanLight) {
                KineticaScaffold { padding ->
                    var dialog by remember { mutableStateOf(false) }
                    var position by remember { mutableLongStateOf(0L) }
                    var quad by remember {
                        mutableStateOf(KQuad(Offset(0.1f, 0.1f), Offset(0.9f, 0.12f), Offset(0.88f, 0.9f), Offset(0.12f, 0.88f)))
                    }
                    var tab by remember { mutableIntStateOf(0) }
                    val crop = rememberKCropState(IntSize(PHOTO_W, PHOTO_H), KCropAspect.ratio(4, 3))
                    val sheet = rememberKDetentSheetState()
                    Column(Modifier.fillMaxSize().padding(padding)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KButton("자르기", onClick = { tab = 0 })
                            KButton("스캔", onClick = { tab = 1 })
                            KButton("확인", onClick = { dialog = true })
                        }
                        Box(Modifier.fillMaxWidth().weight(1f)) {
                            if (tab == 0) {
                                Column {
                                    KImageCropper(crop, photo, "사진", Modifier.fillMaxWidth().weight(1f).testTag("cropper"))
                                    KCropControls(crop)
                                }
                            } else {
                                Box(Modifier.fillMaxSize()) {
                                    KQuadEditor(ColorPainter(Color.DarkGray), quad, { quad = it }, Modifier.fillMaxSize().testTag("quad"), onQuadChangeFinished = { quadEdits++ })
                                    KScannerOverlay(quad, frameAspect = 3f / 4f, Modifier.fillMaxSize(), locked = true, progress = 0.5f, smoothingMillis = 0L)
                                }
                            }
                        }
                        KSeekBar(
                            position, DURATION_MILLIS, { position = it },
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("seek"),
                            onValueChangeFinished = { seekMillis = position },
                            bufferedMillis = DURATION_MILLIS / 2,
                            chapters = KSeekChapter.starts(listOf(0L, 60_000L, 120_000L)),
                            label = "재생 위치",
                        )
                        Box(Modifier.height(140.dp))
                    }
                    KDetentSheet(sheet, title = "보관함") { KListItem("사진 3장") }
                    KDialog(dialog, onDismissRequest = { dialog = false }, title = "저장할까요?") {
                        KButton("저장", onClick = { dialog = false })
                    }
                }
            }
        }
    }

    companion object {
        private const val PHOTO_W = 800
        private const val PHOTO_H = 600
        const val DURATION_MILLIS: Long = 180_000L
    }
}

# Changelog

장면 문서의 스키마 버전(`schemaVersion`)은 SDK 버전과 따로 올립니다. 지금 스키마 버전은 1입니다.

## 1.0.0-alpha08 (개발 중)

### 새 기능

- 새 모듈 `kinetica-ui-testing`: 앱의 Compose 테스트에서 시트, 다이얼로그, 토스트, 스낵바, 아일랜드를 찾고 닫으며, 슬라이더 값과 스위치, 세그먼트를 바꾸고, 테스트 테마(단색 표면, 애니메이션 줄이기)와 멈춘 시계, TalkBack 읽기 문구를 확인하는 도우미.([docs/37](docs/37-ui-testing.md)).
- `KCircularSlider`의 `trackColors`와 `thumbShowsValueColor`: 트랙을 위치별 색으로 칠하고(색상환이면 `{ Color.hsv(it * 360f, 1f, 1f) }`) 손잡이 안쪽을 지금 위치의 색으로 칠합니다. 주지 않으면 전과 같습니다.
- `KSlider`의 `lensKeepsThumb`: `lens`일 때 쉬는 손잡이를 캡슐 대신 `thumb` 모양 그대로 둡니다. 잡는 동안에는 그 손잡이가 옅어지며 렌즈가 그 자리를 맡습니다.
- 새 모듈 `kinetica-ui-notifications`(`com.naury.kinetica.ui.notifications`)의 `KLiveActivityNotificationEffect`와 `KLiveActivityNotifications`: 앱 안 라이브 활동을 시스템 알림으로도 보입니다. Android 16부터는 진행 구간과 지점이 있는 `ProgressStyle` 알림으로 Live Update 승격을 요청하고, 그 아래에서는 일반 진행 알림입니다. 갱신은 초당 한 번으로 묶고, 권한 선언은 모듈 매니페스트에서 합쳐지고 실행 중 요청은 호스트가 합니다. 알림 내용 `KLiveActivityNotification`은 빌더(`KLiveActivityNotification.Builder`, Kotlin은 `KLiveActivityNotification(smallIcon, title, text) { … }`)로 만들고 `copy { … }`로 바꿉니다. 회전이나 접기로 화면이 다시 만들어져도 같은 알림을 이어받고, 프로세스가 죽어 남은 진행 중 알림은 다음 시작 때 정리하거나 제한 시간(기본 10분) 뒤 시스템이 지웁니다. `kinetica-ui`와 따로 둔 까닭은 Android lint의 `NotificationPermission` 검사 때문입니다. `kinetica-ui`만 쓰는 앱은 `POST_NOTIFICATIONS`를 선언하지 않아도 되고, 알림 모듈을 넣으면 모듈 매니페스트의 `POST_NOTIFICATIONS`와 `POST_PROMOTED_NOTIFICATIONS`가 앱에 합쳐집니다.([docs/35](docs/35-ui-kit.md#라이브-활동을-시스템-알림으로도-보이기)).
- `KImageCropper`, `KCropControls`, `rememberKCropState`: 손잡이로 틀을 바꾸고 끌어 옮기고 두 손가락으로 확대하는 이미지 자르기. 비율 고정, 90° 회전과 ±45° 미세 회전, 좌우 뒤집기를 하고, 결과는 원본 픽셀 좌표와 정규화 좌표로 받습니다. 비트맵은 `ImageBitmap.cropTo`로 자릅니다.
- `KScannerOverlay`, `KQuad`: 카메라 미리 보기 위에 찾은 문서의 네 꼭짓점을 그리는 덮개. 미리 보기와 같은 `Fit`, `Fill` 맞춤을 하고, 안정되면 틀이 붙으며 자동 촬영 진행을 채움으로 보여 줍니다. 터치를 받지 않고 TalkBack에서 숨습니다.
- `KQuadEditor`: 찍은 문서의 꼭짓점을 돋보기를 보며 끌어 맞추는 편집기. 꼭짓점마다 키보드 초점과 TalkBack 옮기기 동작이 있습니다. 처음 받은 꼭짓점이 오목하거나 꼬였으면 바로잡는 이동을 받고, `KZoomCanvas` 안에서는 손잡이, 잡는 자리, 돋보기를 화면 크기로 지킵니다.
- `KSeekBar`, `KSeekChapter`: 버퍼, 구간 경계, 끄는 동안 뜨는 미리 보기, 경과·남은 시간이 있는 탐색 막대. 시간은 밀리초 `Long`이고 키보드 5초 이동, TalkBack 시간 읽기와 구간 이동 동작을 지원합니다. 호스트가 넘긴 `modifier`(`testTag` 등)는 조절 동작이 있는 노드에 붙습니다. 20초보다 짧은 길이도 접근성 조절로 끝까지 움직이고 소수 한 자리까지 읽습니다.
- `KChatThread`와 `rememberKChatThreadState`: 메신저 대화 목록. 날짜 구분선, 같은 사람 메시지 묶기, 밀어서 답장과 입력줄 위 인용, 위로 올린 동안 온 '새 메시지 N개' 버튼, 위 끝에서 이전 메시지 불러오기, 실패한 메시지 다시 보내기를 지원하고 TalkBack은 메시지 하나를 한 번에 읽습니다.
- `KEmojiPicker`와 `rememberKEmojiPickerState`: 분류 탭과 격자가 함께 움직이는 이모지 선택판. 이름 검색, 호스트가 저장할 수 있는 최근 목록, 길게 눌러 고르는 피부색을 지원합니다. 이모지 표(`KEmojis`)는 자주 쓰는 약 650개를 코드에 담았습니다.
- 이모지 이름을 SDK가 지원하는 13개 언어로 읽습니다(`KEmojiNames`, `rememberKEmojiNames`, `KEmojis.names`). 한국어와 영어 밖의 11개 언어는 유니코드 CLDR 49.0.0의 짧은 이름을 assets에 언어마다 한 파일로 두고 처음 쓸 때 읽으며, 지역, 언어, 영어 순으로 물러납니다. 검색은 화면 언어 이름과 영어 이름을 찾습니다. CLDR 자료의 Unicode License v3 고지는 AAR의 `assets/kinetica_emoji/LICENSE-unicode.txt`와 저장소 `NOTICE`에 있습니다.
- `KEmojiPickerState`를 생성자로 만들어 ViewModel에 둘 수 있습니다. 선택판을 닫았다 열어도 최근 목록과 피부색이 남고, `recentChanges`와 `skinToneChanges`로 바뀐 값을 저장하며, `KEmojiPickerState.Saver`로 직접 저장합니다.
- `KEmojiPicker`의 `filter`: 호스트가 숨길 이모지를 고릅니다. 남은 이모지가 없는 분류는 탭도 없어집니다.
- `rememberKFormState`, `KFormRules`, `Modifier.kFormField`, `KFormErrorSummary`: 필드를 이름으로 등록하고 필수, 길이, 정규식, 이메일, 숫자 범위, 같은 값, 전화번호, 직접 만든 규칙, 비동기 규칙을 붙이는 입력 검증입니다. 처음 떠난 뒤부터 오류를 보이고, 제출이 실패하면 첫 오류 칸으로 스크롤해 포커스를 옮기며, 값은 회전 뒤에도 되살립니다.
- `KPhoneInput`, `KPhoneNumber`, `KPhoneCountries`: 검색할 수 있는 국가 시트, 나라별 자리 묶음 서식, E.164 값, 붙여 넣은 국제 번호 해석이 있는 전화번호 입력란입니다. 번호 표는 라이브러리 안에 있습니다.
- `rememberKLoadMoreState`와 `kLoadMoreFooter`: `LazyColumn`, 격자, 엇갈린 격자의 끝에서 다음 쪽을 한 번에 하나씩 부르고, 불러오는 중, 실패와 다시 시도, 끝 표시를 바닥글로 보입니다.
- `KineticaColors.from(colorScheme)`과 `SurfaceStyles.material(colorScheme)`: Material 3 색 체계에서 키트 색(강조색과 위험 색을 글자 색과 짝지어)과 단색 표면을 만듭니다. 동적 색에서 만든 색 체계도 그대로 받습니다. 키트는 Material 3를 compileOnly로만 보므로 Material 3 없는 앱에는 영향이 없습니다([docs/35](docs/35-ui-kit.md#material-테마와-함께-쓰기)).
- `KAdaptiveSurface`, `KAdaptiveSurfaces`: 밝은 판과 어두운 판을 짝지은 표면. `KineticaTheme(surface = KAdaptiveSurfaces.Clean)`이면 다크 모드에 따라 `CleanLight`나 `CleanDark`를 씁니다. `KineticaTheme.isDarkTheme`으로 테마 밝기를 읽습니다.
- `KineticaTheme(textScale)`과 `KineticaTheme.resolve(style)`: 키트 글자 크기에 곱하는 배율. 글꼴은 전처럼 `textStyle`로 바꿉니다. 단계별 크기 덮어쓰기는 다음 판에서 합니다.
- Android Studio 미리보기 지원: `LocalInspectionMode`에서는 글래스가 배경을 기록하지 않고 반투명 대체 색을 칠하고, 셰이더와 블러 효과는 대체 모양으로, 반복 애니메이션은 첫 프레임에서 멈추며, 센서와 접힘 정보는 쓰지 않습니다([docs/35](docs/35-ui-kit.md#미리보기에서의-모습)).
- `KIconButton`, `KLabeledIconButton`의 `checked`: null이 아니면 TalkBack이 켜고 끄는 버튼으로 읽고 누르면 그대로 `onClick`을 부릅니다. `KIconButton`에는 아이콘 대신 직접 그린 내용을 받는 `content` 슬롯 오버로드가, `KIconToggleButton`에는 `Painter` 오버로드가 생겼습니다.
- `KRangeSlider`의 `minRange`: 두 손잡이 사이 최소 간격(값 단위). 끌기, 탭, 키보드, TalkBack 모두 그 간격에서 멈추고, 눈금이 있으면 칸 수로 올림합니다.
- `KRangeSlider`가 `KSlider`의 옵션을 같은 이름으로 받습니다. `startLabel`, `endLabel`로 손잡이마다 TalkBack 이름을 주고(주지 않으면 `label`을 '최솟값', '최댓값' 앞에 붙입니다), `resetValue`를 주면 트랙을 두 번 탭하거나 손잡이의 '초기화' 동작으로 그 구간에 돌아갑니다. 범위 밖 끝은 가까운 끝으로 맞추고 눈금과 `minRange`도 지킵니다. `valueBadge`, `badgePosition`, `labelTextStyle`, `labelSpacing`으로 늘 보이는 배지와 이름 줄을, `lens`, `lensKeepsThumb`로 렌즈 손잡이를, `inactiveTrackColor`, `excludeSystemGestures`도 씁니다.
- `Modifier.reorderable`과 `ReorderableItem`의 `enabled`: `false`면 끌기, TalkBack 이동 동작, Alt+방향키가 모두 없고 다른 항목도 그 항목과 자리를 바꾸지 않습니다.
- `rememberReorderableListState(listState, onMoveFinished) { from, to -> … }`와 `KReorderSource`: 순서를 다 바꾼 뒤 옮긴 항목의 key, 처음과 마지막 위치, 옮긴 방법(`Drag`, `Accessibility`, `Keyboard`)을 한 번 받습니다. 끌기는 손을 떼거나 취소될 때 한 번이라, 끌기 하나를 실행 취소 한 단계로 묶을 수 있습니다. 자리를 한 번도 바꾸지 않은 끌기는 알리지 않습니다. `onMove`는 전처럼 자리를 바꿀 때마다 불립니다.
- `Modifier.kReorderableActions`와 `ReorderableItem(contentActions = true)`: TalkBack 이동 동작을 바깥 상자 대신 항목 안의 선택이나 클릭 노드에 달아 한 노드에서 고르기와 옮기기를 함께 제공합니다. 그 노드의 다른 동작은 `extraActions`로 합치고, 합친 목록은 32개까지만 씁니다. `Modifier.reorderable(accessibilityActions = false)`도 같은 용도입니다.
- `KAccessibilityActions.MAX_PER_NODE`, `kFitted()`, `Modifier.kCustomActions`: TalkBack 사용자 정의 동작을 노드 하나에 32개까지만 남겨, 데이터 수만큼 동작을 만들어도 앱이 멈추지 않게 합니다.
- `ReorderableItem`과 `Modifier.reorderable`을 `LazyRow`에서도 씁니다. 가로 목록은 '앞으로 옮기기', '뒤로 옮기기' 동작과 Alt+왼쪽/오른쪽으로 옮기고, RTL에서는 앞과 뒤가 읽는 순서를 따릅니다.
- `KZoomCanvas`, `rememberKZoomCanvasState`: 편집 화면을 두 손가락으로 확대하고 옮기는 캔버스. 접고 펴도 배율과 보던 곳을 지키고, 안쪽 편집 제스처에 손을 양보하며, 확대되지 않는 `overlay` 층이 있습니다. 안쪽 제스처 도중 빈 곳에 닿은 두 번째 손가락은 확대로 넘겨받고(`pinchTakesOver`, 안쪽에는 `childGestureStarted(onCancel)`로 취소를 알림), `singleFingerPan = false`로 한 손가락 이동을 끄며, 두 번 탭이 아닐 때만 부르는 `onSingleTap`과 `onLongPress`가 있습니다.
- `KTransformBox`, `KTransform`, `KResizeMode`: 스티커와 글자 층을 옮기고 크기와 회전을 바꾸는 변환 상자. 지우기, 돌리기, 크기, 복제 손잡이는 캔버스를 확대해도 화면에서 같은 크기이고, 키보드와 TalkBack 동작으로도 할 수 있습니다. 손잡이와 두 손가락을 따로 끄고(`resizeHandles`, `pinchToScale`, `rotateHandle`, `pinchToRotate`), `KResizeMode.Free`로 가로와 세로를 따로 늘이며(`KTransform.scaleX`, `scaleY`), 선택된 항목 탭과 두 번 탭(`onTap`, `onDoubleTap`), 몸체 둘레 손 받는 폭(`hitSlop`), 호스트 TalkBack 동작(`extraActions`)을 받습니다. 손잡이는 보이는 영역과 `handleInsets` 안으로 당겨 놓습니다.
- `KToolStrip`, `KToolItem`, `KToolStripLayout`, `KToolStripArrangement`: 편집기 아래 도구 줄. 좁은 화면에서는 가로로 스크롤하며 가려진 끝을 흐리고, 넓은 화면에서는 줄을 넘깁니다. 다 들어갈 때 남는 자리는 `arrangement`로 시작, 가운데, 고르게 나누기 가운데 고르고, 줄을 넘길 때는 `columns`나 `cellWidth`로 격자 칸을 정합니다. 번역이 긴 이름은 `labelMaxLines = 2`로 두 줄까지 보이며 같은 줄 도구 높이는 같습니다. `KToolItem.key`는 문자열 말고도 enum 같은 아무 값이나 됩니다.
- `KPermissionPrompt`, `KPermissionStatus`, `KPermissionPromptDefaults`, `kAppSettingsIntent`, `kOpenAppSettings`: 권한 상태(처음, 거절, 영구 거절, 일부 허용)마다 맞는 문구와 버튼을 보이는 안내와 앱 설정 화면 열기. 권한 요청은 호스트가 합니다. `compact`를 켜면 가로 화면의 낮은 시트에 맞게 그림을 빼고 버튼을 나란히 놓습니다.
- `KMediaGridCell`, `KMediaGrid`, `KMediaSection`(`byDay`, `byMonth`), `KMediaDateUnit`, `KFilmStrip`, `KMediaSelectionState`: 날짜 머리글과 끌어 고르기가 있는 사진 격자, 순서 번호를 그리는 썸네일 칸, 필름 줄, 고른 순서를 지키는 선택 상태. `rememberKMediaSelectionState`는 키가 Bundle에 담기는 값이면 회전과 접고 펴기 뒤에도 순서를 되살립니다. 격자 머리글은 `contentPadding` 위 여백 바로 아래에 붙어 반투명 상단 바에 가리지 않고, `header`와 `footer`로 모든 열을 차지하는 칸을 앞뒤에 둡니다(묶음 머리글 슬롯은 `sectionHeader`). 머리글의 모두 고르기는 `sectionSelectAll`로 숨기고, `selectionCapacity`(`KMediaSelectionState.remaining`)만큼만 앞에서부터 고른 뒤 `onSelectAllLimited`나 TalkBack 알림으로 알립니다. 칸의 `accessory`와 `onAccessoryClick`은 고르지 않고 따로 누르는 48dp 구석 단추이고 TalkBack에서는 칸의 사용자 정의 동작이며, `accessibilityActions`로 동작을 더 답니다. `KFilmStrip(currentScale)`은 지금 항목을 키웁니다.
- `KShutterButton`, `KShutterPhase`, `rememberKShutterCountdown`: 자동 촬영 카운트다운 링이 있는 셔터. TalkBack은 남은 초를 정중한 live region으로 알립니다. 찍은 뒤 문서를 펴는 동안처럼 누르기를 받지 않는 `KShutterPhase.Processing`이 있고, `stateDescription`으로 TalkBack이 읽을 상태 문구를 바꿀 수 있습니다.
- `KRecordButton`(눌러서 켜고 끄는 녹음 토글)과 `KHoldToRecordButton`, `KHoldToRecordState`, `KHoldRecordPhase`(누르는 동안 녹음하고 위로 밀어 잠그는 버튼). TalkBack에서는 두 번 탭으로 잠긴 녹음을 시작하고 보냅니다. `KRecordButton(paused)`는 일시 정지를 그리고 '일시 정지됨'으로 읽습니다. `KHoldToRecordButton`의 `onStart`는 시작하지 못하면 false를 돌려주고, `onCancel`은 `KHoldCancelReason`(밀어서 취소, 터치를 빼앗김, 버튼이 빠짐, 설정 변경, 취소 동작)을 받으며, `interruption = KHoldInterruption.Send`면 터치를 빼앗겨도 그때까지 녹음한 것을 보냅니다.
- `KSnackbarHost(inline)`로 화면 아래 끝이 아닌 영역 안에 스낵바를 띄우고, `KMaterialSnackbarHost`로 Material 3 `SnackbarHostState`의 스낵바를 키트 모양으로 보입니다. `KSnackbarResult.toSnackbarResult()`는 결과를 Material 값으로 바꿉니다. 영역 안 스낵바는 `fillWidth`로 영역 폭을 채우고, 두 함수 모두 `actionColor`로 동작 버튼 색을 정합니다.
- `KTextField`와 `KTextArea`의 `label`을 생략하면 `placeholder`가 이름인 라벨 없는 입력란이 되고, `isError`는 문구 없이 오류 상태만 보입니다.
- `KToggleChip`: 체크 표시 없이 켜지면 꽉 채워지는 글자 칩. 켜고 꺼도 폭이 그대로이고 TalkBack은 스위치로 읽습니다.
- 바뀐 함수(`KCircularSlider`, `KSlider`, `KineticaTheme`, `KIconButton`, `KLabeledIconButton`, `KRangeSlider`, `KSnackbarHost`, `KTextArea`, `KTextField`, `Modifier.reorderable`, `ReorderableItem`)의 예전 시그니처는 바이너리 호환을 위해 숨긴 오버로드로 남깁니다.
- 새 모듈 `kinetica-bom`: 모든 Kinetica 모듈의 버전을 한 곳에 적는 BOM. `implementation(platform("com.naurylab:kinetica-bom:<버전>"))` 뒤로는 버전 없이 모듈을 적습니다. 각 모듈도 이 BOM을 품고 있어서, 의존성 그래프에 서로 다른 Kinetica 모듈 버전이 섞이면 Gradle이 모두 높은 쪽으로 맞춥니다. 이 판의 배포 모듈은 `kinetica-ui-testing`과 `kinetica-ui-notifications`를 더한 라이브러리 16개와 BOM 하나입니다([docs/36](docs/36-quick-start.md#1-의존성)).
- Baseline Profile: `kinetica-ui` 등 Android 모듈의 aar에 `baseline-prof.txt`가 들어갑니다. 호스트 앱을 빌드하면 앱 프로파일에 합쳐져 첫 실행과 첫 스크롤에서 JIT 대신 미리 컴파일된 코드를 씁니다(갱신 방법은 [docs/evaluation.md](docs/evaluation.md#시작-시간과-baseline-profile)).

### 바뀐 것

- 배포 메타데이터가 Compose BOM을 내보내지 않습니다. 전에는 Kinetica를 넣으면 앱의 Compose가 Kinetica를 빌드한 BOM(2026.09.00, Compose 1.12) 버전으로 올라갔습니다. 이제 Compose는 1.10.0, Material 3는 1.4.0을 최소 버전으로 적고, 앱이 더 높은 버전을 쓰면 그 버전이 그대로 쓰입니다. 지원 범위는 [docs/compatibility.md](docs/compatibility.md)에 있습니다.
- AAR 메타데이터의 `minCompileSdk`를 37에서 36으로 낮췄습니다. 이에 맞춰 `androidx.core`는 1.18.0, `androidx.lifecycle`은 2.10.0을 최소 버전으로 적습니다(core 1.19와 lifecycle 2.11은 compileSdk 37을 요구합니다).
- `kinetica-serialization`이 `kotlinx-serialization-json`을 컴파일 의존(api)으로 내보냅니다. `SceneMigration.migrate(JsonObject)`처럼 공개 API가 JSON 트리 타입을 주고받기 때문입니다. 시그니처는 그대로입니다.
- `kinetica-board-compose`가 `BoardStates.obtain(ViewModelStoreOwner, …)`에 쓰는 `lifecycle-viewmodel-compose`를, `kinetica-render-compose`와 `kinetica-export-android`가 공개 생성자에 쓰는 `kotlinx-coroutines-core`를 컴파일 의존으로 내보냅니다.
- `kinetica-core` 배포물에 이 저장소 테스트용 test-fixtures jar와 junit 선택 의존이 더는 실리지 않습니다.

### 고친 것

아래는 모두 1.0.0-alpha06 이하에 이미 있던 기능의 결함입니다. 서버 화면과 저장, 편집 기록이 먼저이고 UI 컴포넌트가 뒤입니다.

- 서버 문서로 앱 메모리를 다 쓰게 하던 경로를 막았습니다. 컴포넌트가 서로의 인스턴스를 품거나 인스턴스가 곱으로 펼쳐지면(수백만 노드) 이제 펼치기 전에, 또는 노드 수 한도에서 멈추고 `TooManyNodes`로 실패합니다(`Components.sync(document, maxNodes)`). 10 MB 안의 `[0,0,…]`처럼 원소만 많은 JSON은 파서가 트리를 만들기 전에 값 개수로 거절합니다(`SceneCodec.maxJsonTokens`, 기본 100만). 번들은 장면을 다시 문자열로 만들지 않고 읽습니다.
- 서버 화면 로더의 기본 코덱이 `SceneCodec.remote()`(2 MiB, 값 25만 개)로 바뀌었습니다. 영향: 서버 문서가 `content://media/...` 같은 기기 사진이나 `file://`을 이미지로 띄울 수 없습니다. 앱 자신의 ContentProvider는 `contentAuthorities`로 허용합니다. 로컬 `SceneCodec()`의 동작은 같습니다. 이미지 URI의 `%252e%252e`처럼 여러 번 인코딩한 상위 경로도 거부합니다.
- 서버 문서의 예상 밖 값이나 호스트 콜백 예외가 앱을 죽이던 문제: 읽는 도중의 런타임 예외는 실패 결과로, `SceneVerifier` 예외는 `Unverified`로, `accept` 예외는 `Rejected`로(번들은 그 화면만) 처리합니다. 다른 앱 ContentProvider가 던지는 예외와 이미지 디코딩 메모리 부족은 이미지 하나의 실패로 봅니다.
- 캐시 오염: 서버 문서가 `extensions`에 넣은 `kinetica.remote.etag`는 버리고, 제어 문자나 공백이 든 ETag는 저장하지도 보내지도 않습니다(영향: 예전에는 ETag가 고정되어 새 화면을 영영 받지 못하거나 HTTP 클라이언트가 예외를 던질 수 있었습니다). 번들에서 깨지거나 거절된 화면이 있으면 ETag를 저장하지 않습니다.
- 번들 캐시 이름이 `<접두사>.meta`, `<접두사>.s.<화면 id>`로 바뀌어 `bundle`이라는 화면과 목록이 겹치지 않고, 128자가 넘으면 해시로 줄입니다. 예전 캐시는 읽지 않으므로 업데이트 뒤 처음 한 번 번들 전체를 다시 받습니다. 번들에 없는 화면은 `Loading`에 머물지 않고 `Failed(RemoteSceneError.NotInBundle)`이 됩니다. `RemoteSceneError`를 `when`으로 빠짐없이 나누는 코드는 이 갈래나 `else`를 더해야 합니다.
- 서명 재전송과 화면 바꿔치기를 막는 선택 기능 `SceneVerifier.boundSignature`, `SignedPeriod`, `SceneFetch.Body(…, signedPeriod)`를 더했습니다. 기존 `SceneVerifier.signature`는 그대로 동작합니다([docs/integration.md](docs/integration.md#서명에-화면과-유효-기간-묶기)).
- `RemoteSceneCache(repository)`처럼 id를 생략하면 사용 중단 경고가 납니다. 로더 둘이 같은 캐시를 덮어쓰기 때문입니다. `FileSceneRepository`는 같은 id를 동시에 저장해도 임시 파일이 겹치지 않습니다.
- `rememberSceneImages`는 쿼리만 다른 URI를 한 번만 읽고, 문서가 바뀌면 안 쓰는 이미지를 버리며, 총량 64 MiB(새 오버로드로 조정)를 넘기지 않습니다. PNG 내보내기는 Android 8.0 이상에서 시스템 메모리와 미리 읽은 이미지 크기로 남은 메모리를 판단하고, 크기 0인 artboard는 예외 대신 `InvalidSize`로 실패합니다.
- `SceneViewFactory.accepts`와 `SceneViewFactory.only`: XML 재생기가 서버 문서의 모르는 호스트 뷰 키를 거절할 수 있습니다.
- 보드: 손상된 저장본의 묶음 위젯 id가 앱 시작을 죽이지 않고, 묶음 풀기 도중 예외가 나도 트랜잭션이 열린 채 남지 않습니다. 화면이 가려질 때의 자동 저장은 문서가 저장 한도를 넘거나 저장소가 예외를 던져도 저장만 건너뜁니다.
- 실행 취소 기록 예산이 timeline과 문서 머리 변경 크기도 셉니다. Java `Kinetica.moveBy`는 NaN이나 무한대 이동을 `false`로 돌려줍니다. `SceneAction.parse`가 푼 파라미터 값은 호스트가 검증해야 한다고 문서에 적었습니다.
- 실행 취소 라벨: R8로 줄인 앱에서 `command::class.simpleName`이 `a` 같은 이름이 되던 것을 고쳤습니다. 명령 종류마다 고정 이름을 두고, `HistoryState`의 라벨은 현지화 키로 쓰도록 문서에 적었습니다.
- `KIndexBar`: 범위 밖 `selected`나 줄어든 `labels`에서 예외가 나던 것, 누르는 중에 글자 수가 바뀌면 말풍선이 남던 것을 고쳤습니다.
- `KImageViewer`: `open(pageCount)`나 마지막 사진 삭제 뒤 `aspectRatio`에 범위 밖 번호를 넘겨 호스트 목록에서 예외가 나던 것을 고쳤습니다.
- `KDataTable`, `KBarChart`, `KGauge`, `KDonutChart`, `KHeatmap`, `KTagInput`: `mutableStateListOf`로 넘긴 목록의 내용만 바뀌면 정렬, 선택, 그림, 추천이 그대로이던 것을 고쳤습니다. `KDataTable`은 복원 직후 행이 잠깐 비어 있어도 선택을 지우지 않습니다.
- `KSignaturePad`는 그리는 중에 `strokeWidth`가 바뀌어도 그리던 획을 남기고, 색 선택기 투명도 슬라이더는 터치가 취소돼도 끝을 알립니다. `KRangeSlider`와 `KCircularSlider`도 끌기가 취소될 때 끝을 알리게 정리했습니다.
- `KSheet`: 안쪽 목록으로 던져 닫을 때 처음 받은 `onDismissRequest`를 부르던 것을 고쳤습니다.
- `KCodeInput`: 아랍-인도 숫자나 전각 숫자를 ASCII 숫자로 바꿔 넘기고, 입력란 이름을 TalkBack이 한 번만 읽습니다.
- `isReducedMotion`과 키트 컴포넌트가 앱을 쓰는 중에 바꾼 '애니메이션 삭제' 설정을 바로 따릅니다.
- `KCalendar`: 범위를 `LocalDate.now()`로 만드는 화면에서 복원하거나 범위가 바뀌면 다른 달이 보이던 것을 고쳤습니다.
- `KTagInput`: 칩으로 만들기 전 입력 중인 글자가 회전이나 접기 뒤에 사라지던 것을 고쳤습니다.
- `KCopyButton`: '복사됨'을 알릴 때 TalkBack이 '버튼'부터 읽던 것, 복사된 동안 다시 누르면 표시 시간이 늘지 않던 것을 고쳤습니다.
- `KSegmentedControl`, `KTabBar`, `KFloatingTabBar`: 고른 번호가 범위 밖이면 인디케이터가 이전 칸이나 막대 밖에 남던 것을 고쳤습니다.
- `KDatePicker`: 아랍어처럼 고유 숫자를 쓰는 언어에서 날짜 휠은 ASCII, 시간 휠은 그 언어 숫자로 달리 보이던 것을 언어 숫자로 맞췄습니다.
- 입력란이 오류로 흔들리는 도중에 오류가 풀리면 옆으로 밀린 채 남던 문제를 고쳤습니다(`KTextField`, `KPasswordField` 등 모든 변형). `Modifier.shake`도 흔들리는 도중에 '애니메이션 삭제'가 켜지면 제자리로 돌아옵니다.
- `KFullScreenModal` 안의 글래스가 가려진 뒤 화면의 색을 비추던 문제와, 화면을 다 덮은 뒤에도 상태 표시줄 아이콘이 뒤 화면용 흰색으로 남던 문제를 고쳤습니다. 모달 안에 둔 `KSystemBarIcons`는 자동으로 고른 아이콘보다 앞섭니다. 글래스 판 안에 놓인 `KineticaScaffold`는 자기 배경을 비춥니다.

### 업그레이드할 때 할 일

- 앱이 Kinetica를 통해 Compose 1.12를 받고 있었다면, 이제는 앱이 정한 Compose 버전이 쓰입니다. 1.12의 API를 직접 쓰는 앱은 Compose BOM을 앱에 직접 적습니다. 모든 앱에 해당합니다.

아래 세 가지는 Maven Central에 올린 적 없는 API의 변경이라, 개발 판(`1.0.0-alpha08-SNAPSHOT`)이나 mavenLocal의 1.0.0-alpha07을 쓰던 앱만 해당합니다. Central의 1.0.0-alpha06에서 올라오는 앱은 고칠 것이 없습니다.

- 라이브 활동 시스템 알림이 `kinetica-ui-notifications` 모듈로 옮겨 갔습니다. 의존성에 `com.naurylab:kinetica-ui-notifications`를 더하고, `KLiveActivityNotificationEffect`, `KLiveActivityNotifications`, `KLiveActivityNotification`의 import를 `com.naury.kinetica.ui`에서 `com.naury.kinetica.ui.notifications`로 바꿉니다. 매니페스트에 `POST_NOTIFICATIONS`도 선언해야 합니다.
- `KFormMessages`는 data class가 아니므로 문구를 바꿀 때 이름 있는 인자 대신 블록을 씁니다. `messages.copy(required = "채워 주세요")`는 `messages.copy { required = "채워 주세요" }`로, 처음부터 만들 때는 `KFormDefaults.messages { ... }`로 씁니다.
- `KLiveActivityNotification`은 data class가 아니어서 구조 분해(`val (title, text) = notification`)를 할 수 없습니다. 속성 이름으로 읽고, 일부만 바꿀 때는 `copy(...)`를 씁니다.

### 문서와 빌드

- 영어 문서: [README.en.md](README.en.md)와 [docs/en](docs/en)의 빠른 시작, UI 키트 요약과 컴포넌트 목록, UI 테스트 도우미. 머리말에 번역한 한국어 원문 커밋을 적습니다.
- Dokka 2로 만드는 API 레퍼런스: `./gradlew :dokkaGenerate`가 16개 모듈을 한 사이트(`build/dokka/html`)로 모읍니다. KDoc이 한국어라 레퍼런스도 한국어입니다([docs/publishing.md](docs/publishing.md#api-레퍼런스)).
- Maven Central의 `-javadoc.jar`에 안내 파일 대신 그 모듈의 Dokka HTML 레퍼런스를 담습니다. 묶음 파일 수는 같습니다.
- API 레퍼런스를 만드는 수동 실행 워크플로 `.github/workflows/docs.yml`(결과는 실행 화면에서 내려받습니다).
- [플랫폼 버전별 동작](docs/platform-behavior.md): API 26–30, 31–32, 33–35, 36 이상과 창 블러가 꺼진 기기, '애니메이션 삭제' 설정에서 글래스, 효과, 화면 전환, 햅틱, 알림이 어떻게 달라지는지 한 표로 모았습니다.
- [접근성](docs/accessibility.md): WCAG 2.2 항목별 상태, TalkBack 확인 범위와 방법, 알려진 예외를 정리했습니다. 누를 수 있는 요소의 기본 크기는 44dp로 두고, Compose가 터치 영역을 48dp까지 넓혀 주므로 크기 옵션은 넣지 않았습니다.
- 매일 밤과 수동 실행으로 소비자 앱 계측 테스트를 API 26과 API 36 에뮬레이터에서 돌리는 CI 워크플로(`.github/workflows/instrumented.yml`).
- 쇼케이스: 데모 카드마다 GitHub 소스 파일을 여는 '코드 보기' 버튼, 파일 하나만 복사하면 되는 시작 화면 네 가지(로그인, 설정, 목록과 상세, 결제 확인, 앱 화면 예 → 복사해서 시작하기). `ComponentsBatch*.kt` 파일은 담긴 데모에 맞는 이름으로 바꿨습니다.
- 배포 전 검사 `verifyRelease`: 문서의 설치 버전, "미공개" 표시, CHANGELOG 제목, README와 POM 설명의 컴포넌트 수를 확인하고, Central 묶음은 이번 버전 경로만 담으며 예상하지 않은 classifier가 있으면 멈춥니다([docs/publishing.md](docs/publishing.md#배포-체크리스트)).
- javadoc jar의 Dokka 레퍼런스는 Central 묶음에서만 만들고, `publishToMavenLocal`과 `publishDev`는 레퍼런스를 보는 방법을 적은 안내 파일을 담아 빨라졌습니다.

## 1.0.0-alpha07

Maven Central 월간 파일 수 한도에 걸려 Central에는 올라가지 않았습니다. 아래 변경은 모두 1.0.0-alpha08에 들어갑니다.

### 새 기능

- `KMarkdownText`: AI 답변용 마크다운 렌더러. `streaming`일 때 닫히지 않은 코드 울타리와 강조를 끝까지 열린 것으로 그리고, 끝난 앞 블록은 다시 파싱하지 않는다.
- `KCodeBlock`: 언어 이름, 복사 버튼, 줄 번호, 가로 스크롤이나 줄 접기, Kotlin, Java, JS, TS, JSON, Python, Shell 구문 강조가 있는 코드 블록.
- `KPromptInput`: 첨부 칩과 모델 선택 슬롯이 있는 AI 프롬프트 입력창. 생성 중에는 보내기 버튼이 멈춤 버튼으로 모핑하고 테두리에 빛이 돈다.
- `KThinkingIndicator`: 반짝이는 '생각 중' 글자와 경과 시간, 펼치면 보이는 추론 단계 목록. 끝나면 생각한 시간으로 접힌다.
- `KTreeView`와 `rememberKTreeState`: 펼친 노드만 늘어놓는 계층 목록. 세 상태 체크박스, 들여쓰기 안내선, 방향키 탐색, TalkBack 수준과 펼침 동작을 지원한다.
- `KKanbanBoard`: 카드를 길게 눌러 열 안 순서를 바꾸거나 다른 열로 옮기는 칸반 보드. 가장자리 자동 스크롤과 TalkBack, 키보드 이동 동작이 있다.
- `KDayTimeline`: 겹치는 일정을 나란히 놓는 하루 일정 보기. 1분마다 움직이는 지금 시각 선과 빈 시간 길게 눌러 새 일정 만들기를 지원한다.
- `KMentionInput`과 `rememberKMentionInputState`: @나 # 같은 트리거로 제안 팝업을 띄우고 고른 멘션을 지우기 한 번에 사라지는 토큰으로 넣는 입력란.
- `KRadarChart`, `KRadarSeries`: 여러 계열을 겹쳐 보는 방사형 차트. 축을 누르면 계열별 값을 보이고, TalkBack은 계열마다 요약을 읽는다.
- `KTreemap`, `KTreemapItem`: 값에 비례한 squarified 트리맵. 들어가는 칸에만 이름을 적고, 키로 선택을 강조한다.
- `KCandlestickChart`, `KCandle`, `KCandlestickState`: 거래량이 있는 캔들 차트. 옮기기, 두 손가락 확대, 길게 눌러 십자선을 지원하고 보이는 기간만 그린다.
- `KReviewSummary`: 평균 별점, 리뷰 수, 점수별 분포 막대를 보이고 막대를 눌러 점수로 거른다.
- `KStretchyHeader`와 `KStretchyHeaderBar`: 당기면 늘어나 확대되고 올리면 패럴랙스로 사라지며 제목이 상단 바로 넘어가는 대표 이미지 헤더. `LazyListState`와 `ScrollState`를 모두 받는다.
- `KNotificationStack`: 같은 앱 알림을 겹쳐 쌓고, 눌러 펼치며, 밀어 지우는 잠금 화면식 알림 묶음. 카드 상태는 id에 묶이고 TalkBack 요약과 지우기 동작이 있다.
- `KWordRotate`: 문장 속 한 단어가 주기적으로 올라오며 바뀌는 랜딩 머리글. 폭이 단어에 맞춰 부드럽게 변한다.
- `KShineButton`: 빛 띠가 지나가는 주 동작 버튼. `KButton`과 같은 크기, 톤, 불러오기와 완료 표시를 쓴다.

### 바뀐 것

- `KMorphMenu`: 메뉴 판이 칩 밑에 따로 뜨지 않고 칩 자리를 덮으며 칩의 시작 끝과 위 끝(위로 열면 아래 끝)을 그대로 둔 채 커집니다. 판은 칩 표면으로 시작해 팝업 표면으로 이어서 바뀌고, 칩보다 좁아지지 않습니다.
- `KTopTabs`, `KTabBar`, `KFloatingTabBar`, `KSegmentedControl`, `KNavigationRail`: 누른 칸에 눌림 덮개를 칠하지 않습니다. 미끄러져 오는 선택 인디케이터와 같은 모양 두 개가 잠깐 겹쳐 보였습니다. 키보드 초점과 마우스 올림 표시는 그대로입니다.

## 1.0.0-alpha06

### 새 기능

- `KMorphMenu`: 누르면 칩이 그 자리에서 늘어나며 메뉴 판으로 모양이 바뀌는 메뉴. 칩의 캡슐 모양이 메뉴 판의 둥근 사각형으로 이어서 바뀌고, 항목은 판이 펴지는 동안 드러납니다. 판 크기와 모서리는 배치와 그리기 단계에서만 바뀌어 애니메이션 동안 다시 구성하지 않고, 글래스 블러도 새로 하지 않습니다. 항목은 `KDropdownMenu`와 같은 `KMenuEntry`를 씁니다.
- 유리 렌즈 `Modifier.glassLens`와 `KLensThumb`: 손잡이를 잡는 동안 유리 방울이 아래 트랙과 글자를 확대하고 굴절시킵니다. `KSlider`, `KSwitch`, `KSegmentedControl`, `KFloatingTabBar`의 `lens = true`로 켜고, 세그먼트와 떠 있는 탭 바는 인디케이터를 끌어 옮길 수 있게 됩니다.
- `KGlassGroup`과 `Modifier.glassId`: 가까운 글래스 판끼리 액체처럼 녹아 붙고 멀어지면 갈라집니다. 판은 8개까지이고, Android 13 아래에서는 판을 따로 그립니다.
- `Modifier.scrollEdgeBlur`와 `KProgressiveBlur`: 바 아래나 목록 끝에서 내용이 점점 흐려지며 사라지는 점진 블러.
- `KDetentSheet(floatingGlass = true)`: 낮은 높이에서는 떠 있는 유리 시트였다가 가장 높은 높이로 올리면 가장자리에 붙고 불투명해집니다.
- `KLiveActivityHost`와 `rememberKLiveActivityState()`: 배달, 타이머, 녹음처럼 오래 떠 있는 활동을 캡슐로 띄웁니다. 활동이 둘이면 두 번째가 원으로 떨어져 나오고, 누르면 펼친 화면으로 모양이 이어서 바뀝니다. 화면 위와 아래 중 고릅니다.
- `KCountdownPill`과 `KTimePill`: 남은 시간이나 흐른 시간을 굴러가는 숫자와 링, 막대로 보여 주는 캡슐.
- `KVoiceRecorderButton`과 `KVoiceRecordingBar`: 길게 눌러 녹음하고 위로 밀어 잠그거나 시작 쪽으로 밀어 취소하는 녹음 버튼. `KChatInput(voiceButton = …)`으로 마이크 자리에 둡니다.
- `KLiveWaveform`과 `KWaveform`: 실시간 소리 크기 막대와, 누르거나 끌어서 위치를 옮기는 재생 파형.
- `KWavyProgressBar`와 `KWavyProgressRing`: 진행된 부분이 물결치는 Material 3 Expressive 진행 표시. 진행이 멈추면 물결이 잦아듭니다.
- `KCircularSlider`와 `KCircularRangeSlider`: 원형 트랙 위 손잡이로 값과 범위(자정을 넘는 수면 시간 등)를 고릅니다.
- `KShapeMorphButton`, `KShapeToggle`, `KMorphShape`: 누르거나 켜면 원에서 둥근 사각형이나 쿠키 모양으로 이어서 바뀌는 버튼.
- `KStackedCards`: 지갑 앱처럼 쌓였다 펼쳐지고 고른 카드만 앞으로 나오는 카드 묶음.
- `KScratchCard`: 긁어서 여는 카드. 긁은 비율이 문턱을 넘으면 다 열립니다.
- `KBlurTextReveal`: 단어마다 블러가 풀리며 떠오르는 글. 글이 늘어나면 새 단어만 이어서 나타납니다.
- `KBubblePicker`: 떠 있는 거품을 눌러 여러 개 고르는 선택기.
- `KMarquee`: 아무 내용이나 끝없이 흐르는 띠.
- `KAnimatedBeam`과 `Modifier.beamAnchor`: 두 요소 사이 곡선을 따라 빛이 흐릅니다.
- `KDock`: 가까운 아이콘이 커지는 독. 훑다가 뗀 곳의 아이콘을 실행합니다.
- `KOrbitingIcons`: 가운데 요소 둘레를 여러 궤도의 아이콘이 돕니다.
- `KBentoGrid`와 `KBentoCell`: 크기가 다른 칸을 빈틈 없이 채우는 소개 격자. 폭에 따라 열 수가 늘어납니다.
- `KCommandPalette`: Ctrl+K로 여는 명령 검색 판. 방향키, Enter, Esc로 다루고, 한글 자음만 치면 초성으로 찾습니다.
- `KDataTable`: 정렬, 첫 열 고정 가로 스크롤, 행 선택이 되는 데이터 표.
- 바뀐 함수(`KSlider`, `KSwitch`, `KSegmentedControl`, `KFloatingTabBar`, `KDetentSheet`, `KChatInput`)의 1.0.0-alpha05 시그니처는 바이너리 호환을 위해 숨긴 오버로드로 남깁니다.

### 고친 것

- 화면 위나 아래에 뜨는 오버레이가 보이는 동안 위치(위, 아래)를 바꾸면 옛 자리에 남아 누르기가 먹지 않던 것.

## 1.0.0-alpha05

### 새 기능

- `KChipRow`, `KChipGroup`의 `shadowRoom`: `false`면 한 줄 칩 줄 위아래의 그림자 여유(6dp씩)를 두지 않아, 그림자 없는 칩이나 `minTouchTarget` 칩 줄의 높이가 칩 높이(48dp)와 같습니다. 줄을 넘기는 `KChipGroup`에는 원래 이 여유가 없어 바뀌는 것이 없습니다. 기본값 `true`면 전과 같습니다.
- `KSlider`의 `labelTextStyle`과 `labelSpacing`: `KSliderBadgePosition.Top` 줄 이름의 글자 스타일(기본 16sp SemiBold 위에 덮어씀)과 그 줄과 트랙 사이 간격(기본 4dp)을 정합니다.
- `KDialSlider`의 `coerceResetValue`: `true`면 범위 밖 `resetValue`를 가까운 끝값으로 맞춰 흐리게 막지 않고 조작하게 합니다. 기본값 `false`면 전처럼 막습니다.
- `KSheet`, `KAlertDialog`의 `dragToDismiss`: `false`면 시트를 끌어도 닫히지 않고 손잡이를 그리지 않습니다(자리는 비워 두어 내용 위치는 같음). 바깥 누름과 뒤로 가기로는 그대로 닫힙니다. `KAlertDialog`는 시트로 뜰 때 이 값을 `KSheet`에 넘깁니다. 기본값 `true`면 전과 같습니다.
- `KDialog`, `KAlertDialog`의 `appearScale`: 카드가 열리기 시작할 때의 크기 배율. 기본값 `KSheetDefaults.DialogAppearScale`(0.6)이면 전과 같고, 1에 가까울수록 `origin`에서 커지기보다 미끄러져 들어오며 나타납니다.
- `SurfaceStyle.Solid`의 `borderEnd`(지정하면 위 `border`에서 아래 `borderEnd`로 바뀌는 세로 그라디언트 테두리)와 `shadowColor`(그림자 색, 알파가 진하기). 기본값 `Color.Unspecified`면 전과 같습니다.

- `KineticaScaffold`의 `contentSurface`: 바와 위층은 `surface`(예: 글래스)로 블러하고, 콘텐츠 안 컴포넌트의 기본 표면만 다른 표면(예: 단색)으로 둡니다. 기본값은 `surface`라 전과 같습니다.
- `SurfaceStyles.BarGlass`, `BarGlassDark`(`GlassStyles.Bar`, `BarDark`): 화면 폭 전체 바용 글래스. 사진 격자 위에서도 제목과 버튼이 읽히도록 색을 진하게 덮고 테두리와 그림자가 없습니다.
- `rememberKTopAppBarState(LazyGridState)`, `rememberKTopAppBarState(LazyStaggeredGridState)`: 사진 격자의 실제 스크롤 위치로 상단 바 배경과 접힘을 정합니다.
- 바뀐 함수(`KineticaScaffold`, `KChipRow`, `KChipGroup`, `KSlider`, `KDialSlider`, `KDialog`, `KSheet`, `KAlertDialog`)와 `SurfaceStyle.Solid`의 1.0.0-alpha04 시그니처는 바이너리 호환을 위해 숨긴 오버로드와 생성자로 남깁니다.

### 바뀐 것

- `SurfaceStyles.LiteGlass`의 테두리가 흰색 0.9 한 색에서 위쪽 흰색 0.95, 아래쪽 검정 0.08로 바뀌는 그라디언트가 되어 흰 바탕 위에서도 아래 경계가 보입니다. `LiteGlassDark`의 테두리는 흰색 0.24 한 색에서 위쪽 0.32, 아래쪽 0.06으로 바뀝니다.

## 1.0.0-alpha04

### 새 기능

- `SurfaceStyles.LiteGlass`, `LiteGlassDark`: 블러 없는 가벼운 유리 표면. 반투명 채움, 위쪽 광택, 테두리, 그림자만으로 그려 배경을 기록하지 않으므로 API 26부터 같은 모양입니다. 캔버스나 영상 위에 뜨는 작은 버튼과 묶음에 씁니다.
- `SurfaceStyle.Solid`의 `sheen`: 위에서 아래로 옅어지는 광택 색. 기본값은 투명이라 전과 같고, 옛 생성자와 `copy`는 바이너리 호환을 위해 숨겨 남깁니다.
- `KineticaTheme.typography`(`KineticaTypography`): 컴포넌트가 쓰는 글자 단계(`largeTitle`부터 `micro`, `label` 세 단계)를 읽기 전용으로 공개합니다. 호스트 글꼴과 디자인 언어의 굵기를 따릅니다.
- `KLabeledIconButton`: 아이콘이 위, 이름이 아래인 작은 동작 버튼. 항목마다 `tint`를 정하고 `ImageVector`와 `Painter` 아이콘을 받습니다.
- `KTopAppBar`에 제목 자리를 컴포저블로 받는 오버로드(`KTopAppBarTitleScope`)와 눌러서 목록을 펴는 제목 `KTopAppBarDropdownTitle`을 더했습니다. 슬롯도 TalkBack 제목으로 읽히고, `Medium`에서는 접힘에 따라 큰 제목 줄과 위 줄 가운데 한쪽만 터치와 TalkBack에 남습니다.
- `KImageViewer`에 `closeIcon`(`KImageViewerCloseIcon.Close`, `Back`), 위 바 끝 쪽 슬롯 `topActions`, 아래 전폭 슬롯 `bottomBar`, 슬롯 안 버튼용 `KImageViewerChromeScope.viewerChrome`을 더했습니다. 슬롯은 바를 숨기거나 끌어서 닫을 때 함께 옅어지고 숨는 동안 터치와 TalkBack에서 빠집니다. Painter 목록 판에서는 새 파라미터가 `caption` 앞에, `pageCount` 판에서는 `content` 앞에 들어가며, 옛 시그니처는 바이너리 호환을 위해 숨긴 오버로드로 남깁니다. 기본값이면 전과 같습니다.
- `KSelectionBadge`: 사진 썸네일 위에 놓는 원형 선택 표시. 고른 순서 번호(`order`)나 체크(`selected`)를 그리고, 밝고 어두운 사진 위 모두에서 보이며, TalkBack은 '선택됨, 3번째'처럼 읽습니다.
- `KSlider`에 TalkBack 이름 `label`과 상태 글자 `stateDescription`(값을 받아 글자를 돌려주며, null이면 전처럼 퍼센트), 트랙 줄 최소 높이 `minHeight`(기본 44dp), 트랙 굵기 `trackThickness`(기본 6dp)를 더했습니다. `KSliderBadgePosition.Top`이면 트랙 위 한 줄에 시작 쪽 `label`과 끝 쪽 값 배지를 둡니다. 옛 시그니처는 바이너리 호환을 위해 숨긴 오버로드로 남기고, 기본값이면 전과 같습니다.
- `KDialSlider`에 `changedThreshold`(기준값에서 이만큼 벗어나야 강조색으로 칠함, 기본 0이면 전과 같음)와 값 글자 스타일 `valueTextStyle`을 더했습니다. 옛 시그니처는 숨긴 오버로드로 남깁니다.
- `KAlertDialog`, `KDialog`, `KSheet`에 `onDismissed`: 닫힘 애니메이션이 끝나 화면에서 사라진 뒤 한 번 부릅니다. 버튼, 바깥 누름, 뒤로 가기, 끌어 내리기 모두, 카드와 시트 모두, '애니메이션 삭제'에서도 불립니다. 새 파라미터는 `content` 바로 앞에 들어가고, 옛 시그니처는 바이너리 호환을 위해 숨긴 오버로드로 남깁니다.
- `KDialogActionStyle.DestructiveTonal`(옅은 빨강 바탕에 빨간 글자, 권장 동작 곁의 위험 동작)과 `KDialogActionStyle.Text`(바탕 없는 보조 글자색 동작). `KActionSheet`에서는 각각 빨간 글자, 보조 글자색으로 씁니다.
- `KAlertDialog`의 `keepActionOrder`: true면 취소를 옮기지 않고 넘긴 순서대로 버튼을 놓습니다. 기본값 false면 전과 같습니다.
- `KButton`, `KIconButton`의 `contentColor`: 글자와 아이콘 색을 직접 정합니다. 회색 보조 동작이라면 `surface.contentMuted`를 넘깁니다.
- `KFilterChip`, `KChipGroup`의 `minTouchTarget`: 칩 위아래에 여유를 두어 차지하는 높이를 48dp 이상으로 만듭니다. 칩 모양은 그대로이고 누르는 영역이 넓어집니다.

### 바뀐 것

- 하나만 고르는 `KChipGroup`에서 이미 고른 칩을 다시 누르면 진동하지 않습니다.
- `KSlider`와 `KDialSlider`가 빈 범위, 유한하지 않은 범위, 범위 밖 기준값(`KDialSlider`의 `resetValue`)을 받으면 `IllegalArgumentException`을 던지는 대신 흐리게 그리고 입력을 받지 않습니다. `steps`, `spacing`, `tickEvery`, `majorEvery`, `snapThreshold`처럼 상수로 주는 값이 잘못되면 전처럼 던집니다.
- `KSliderBadgePosition`에 `Top`을 더했습니다. 이 enum을 `else` 없이 `when`으로 나누던 코드는 `Top` 가지를 더해야 컴파일됩니다.
- `KDialogActionStyle`에 `DestructiveTonal`과 `Text`를 더했습니다. 이 enum을 `else` 없이 `when`으로 나누던 코드는 두 가지를 더해야 컴파일됩니다.
- `KAlertDialog`가 버튼 1~3개가 아니면 `IllegalArgumentException`을 던지던 것을 없앴습니다. 버튼이 없으면 버튼 줄 없이 그리고(바깥 누름과 뒤로 가기로만 닫힘), 넷 이상이면 `stacked`와 상관없이 세로로 쌓습니다.

### 고친 것

- `KChipGroup`이 `colors`(`KChipColors`)를 무시하던 문제. alpha03의 `KFilterChip`에는 적용되었지만 묶음에는 빠져 있었습니다.

## 1.0.0-alpha03

### 새 기능

- `LocalKineticaReducedMotion`과 `isReducedMotion()`: 시스템 '애니메이션 삭제' 대신 호스트가 움직임 줄이기를 정하고, 직접 만든 애니메이션도 키트와 같은 기준을 따릅니다.
- `LocalKineticaFillContrast`: 채운 버튼, 배지, 선택된 칩이 지킬 글자 명암비를 정합니다. 기본값 4.5에서 브랜드 색을 진하게 고치지 않으려면 3.0이나 1 이하를 줍니다.
- `SurfaceStyle.Solid`의 `contentMuted`, `raised`: 호스트 팔레트의 보조 글자색과 한 단계 올라온 면의 색을 그대로 씁니다.
- `KButton`, `KIconButton`에 `painterResource`로 읽은 drawable 같은 `Painter` 아이콘을 받는 오버로드, `KTab.painter`.
- `KSlider`에 기준값 스냅(`KSliderSnap`, 붙는 순간 햅틱 한 번), 두 번 탭과 TalkBack '초기화' 동작으로 돌아가기(`resetValue`), 값 배지 슬롯(`valueBadge`, `badgePosition`), `inactiveTrackColor`, `excludeSystemGestures`, `rubberBand`를 더했습니다. 모두 기본값이면 전과 같고, 옛 시그니처는 바이너리 호환을 위해 숨긴 오버로드로 남깁니다.
- `KChipColors`로 `KFilterChip`과 `KChipGroup`의 선택, 미선택 칩 색을 직접 정합니다. `KChipRow`와 한 줄 `KChipGroup`은 스크롤 상태(`state`, `scrollState`)를 받고 `fadeEdges`로 화면 밖에 칩이 더 있는 쪽 끝을 흐리게 합니다.
- `Modifier.horizontalFadingEdges`, `verticalFadingEdges`: 스크롤되는 줄이나 목록의 끝을 흐리게 해 내용이 더 있음을 알립니다. `ScrollState`와 `LazyListState`를 받고 RTL을 따릅니다.
- `KIcons`에 편집용 아이콘 `Undo`, `Redo`, `Rotate`, `Flip`, `Crop`, `Compare`를 더해 69개가 되었습니다.
- `KDialSlider`: 사진 앱 보정 다이얼처럼 눈금을 끌어 값을 고르는 가로 눈금 다이얼. 관성, 기준값 스냅, 두 번 탭 초기화, 눈금 햅틱, 방향키와 TalkBack 조절을 지원합니다.
- `KAlertDialog`에 본문과 버튼 사이의 `content` 칸(입력란이 있어도 키보드에 가리지 않게 본문이 스크롤됨), 아이콘 색 `iconTint`, 표시 방식 `presentation`(`KDialogPresentation.Card`, `Sheet`, `Auto`)을 더했습니다. `Auto`면 600dp 미만 창에서는 끌어 닫는 바텀 시트로, 그 이상에서는 가운데 카드로 뜹니다. 기본값은 지금과 같은 카드이고, 옛 시그니처는 숨긴 오버로드로 남깁니다.
- `KDialogAction.dismissOnClick`: false면 `KAlertDialog`가 버튼을 눌러도 닫지 않고 `onClick`만 부릅니다. `KActionSheet`는 이 값과 상관없이 늘 닫습니다. 새 필드는 `onClick` 앞에 들어가므로 `KDialogAction("삭제") { }`처럼 쓰던 코드는 그대로입니다. 옛 생성자, `copy`, `component5`(onClick)는 바이너리 호환을 위해 숨겨 남기고, 소스에서 구조 분해로 다섯 번째 값을 받던 코드는 이제 `dismissOnClick`을 받습니다.

### 바뀐 것

- 표면에 `raised`를 주면 중립 톤(`KVariant.Tonal`, `KTone.Neutral`) 버튼 바탕도 그 색을 씁니다.
- `LocalKineticaHaptics`가 `false`면 이제 버튼, 칩, 스테퍼, 휠 피커, 메뉴, 밀어서 동작 등 이 키트의 모든 컴포넌트가 진동을 내지 않습니다. 전에는 `KHaptics`, 토스트, 당겨서 새로 고침만 따랐습니다.
- `KDialog`, `KSheet`(그리고 이를 쓰는 `KAlertDialog`)가 `LocalKineticaReducedMotion`을 따라, 움직임 줄이기면 열고 닫는 애니메이션 없이 바로 바뀝니다.

## 1.0.0-alpha02

### 새 기능

- `KListLeading.PainterIcon`: `painterResource`로 읽은 drawable처럼 `Painter`를 목록 앞 아이콘으로 씁니다. 색과 크기 규칙은 `KListLeading.Icon`과 같습니다.
- `KDialogAction`의 `onClick`에 기본값이 생겼습니다. 다이얼로그는 버튼을 누르면 스스로 닫히므로, 닫기만 하는 취소 버튼은 `KDialogAction("취소", KDialogActionStyle.Cancel)`처럼 씁니다.

### 고친 것

- 여러 개를 고르는 `KChipGroup`(`KChipSelection.Multiple`)이 줄을 넘길 때, 칩을 켜고 끄면 폭이 바뀌어 뒤 칩들이 다른 줄로 옮겨 가던 문제. 연달아 누르면 손가락 아래 칩이 바뀌어 다른 칩이 눌렸습니다. 이제 체크 자리를 늘 확보하고, 꺼진 칩은 글자를 가운데에 둡니다. 하나만 고르는 묶음은 전처럼 폭이 바뀝니다.
- 밝은 사진을 `KImageViewer`로 열면 흰 상태 표시줄 아이콘이 사진에 묻히던 문제. 상태 표시줄 뒤에 위에서 옅어지는 어두운 막을 둡니다.
- 흰 사진 위에서 `KImageViewer`의 닫기 버튼과 페이지 번호가 잘 보이지 않던 문제. 글자가 밝은 표면이면 버튼 안쪽을 옅게 어둡게 칠하고 ×에 어두운 테두리를 둡니다.

### 문서

- `PushNavigation`은 빠지는 화면도 전환이 끝날 때까지 그린다는 점과, 그 화면의 데이터를 다루는 법을 적었습니다.
- Material 3 색을 `KineticaColors`로 넘길 때는 짝이 되는 글자 색(`onError` 등)도 함께 넘기도록 예를 고쳤습니다. 다크 테마의 `error`만 넘기면 채운 버튼이 탁해집니다.

## 1.0.0-alpha01

첫 공개 버전입니다. 알파 동안에는 공개 API가 바뀔 수 있습니다.
UI와 모션 키트(`kinetica-ui`)가 중심이고, 위젯 보드, 화면 편집기, 재생기, 서버 주도 화면이 함께 들어 있습니다. 방향은 [ADR-0007](docs/adr/0007-ui-motion-kit-first.md)에 적었습니다.

### 주요 기능

#### UI 키트 (`kinetica-ui`, 새 모듈)

다른 Kinetica 모듈 없이 혼자 쓰는 Compose 컴포넌트 모음입니다. 자세한 내용은 [docs/35](docs/35-ui-kit.md)에 있습니다.

- 테마와 표면: 표면, 강조색, 글꼴, 터치 피드백을 한 번에 정하는 `KineticaTheme`, 그리고 `KineticaScaffold`, `KSurface`, `Modifier.kSurface`
- 표면 스타일 `SurfaceStyle`: 뒤 배경을 블러로 비추는 `Glass`, 불투명한 단색 `Solid`, 강조색을 옅게 섞은 `Tonal`이 있습니다. 프리셋 `SurfaceStyles`에는 글래스 15종(Liquid, Acrylic, One UI, Vision, Frosted, Mica, Material, HarmonyOS, Obsidian, Pastel과 그 어두운 변형), 단색 6종(Clean, One UI, Material의 밝은 판과 어두운 판), 톤(`Tonal`, `TonalDark`, `tonal(색)`)이 들어 있습니다
- 모양 베리언트 `KVariant`(`Filled`, `Tonal`, `Outlined`, `Text`, `Elevated`, `Glass`)와 색 역할 `KTone`(`Accent`, `Neutral`, `Destructive`, `Positive`)
- 컴포넌트 모양을 따라가는 터치 피드백 `KIndication`과 `kClickable`, `kCombinedClickable`, `kSelectable`, `kToggleable`
- 버튼과 선택: `KButton`(로딩, 성공 표시, 전체 폭), `KIconButton`, `KIconToggleButton`, `KFab`, `KExtendedFab`, `KSplitButton`, `KButtonGroup`, `KToggleGroup`, 칩 4종과 `KChipRow`, `KChipGroup`, 모양이 5가지인 `KSwitch`, `KCheckbox`, `KRadio`, `KSegmentedControl`, `KSlider`, `KRangeSlider`, `KStepper`, `KQuantityStepper`, `KRating`, `KSlideToConfirm`
- 입력: `KTextField`(모양 5종, 접두어와 접미어, 글자 수), `KTextArea`, `KSearchBar`, `KSelect`, `KAutocomplete`, SMS 자동 채우기를 지원하는 `KCodeInput`, `KTagInput`, `KPasswordField`와 `passwordStrength`, `KAmountInput`, `KKeypad`, `KColorPicker`, 이미지와 SVG로 내보내는 `KSignaturePad`
  - `KTextField`, `KTextArea`, `KChatInput`은 `TextFieldState` 오버로드도 받습니다
  - `KChatInput`은 `maxLength`, `showCounter`, 한도에 가까울 때만 글자 수를 보이는 `counterThreshold`, TalkBack이 읽을 이름 `label`을 받습니다
  - `KKeypadMode.Phone`은 `*`, `0`, `#` 줄과 통화 버튼 자리(`extraKey`)가 있는 전화 키패드입니다. 0을 길게 누르면 `+`를 넘깁니다
- 날짜와 시간: `KWheelPicker`, `KDatePicker`, `KTimePicker`, 하루나 기간을 고르는 `KCalendar`, `KWeekStrip`, `KDateRangeDialog`, `KTimeRangeDialog`
- 목록과 카드: `KListItem`, `KListSection`, 긴 목록용 `kListSection`, 설정 행 프리셋 5종, `KDivider`, `SwipeActionsRow`, `ReorderableItem`, `KExpandable`, `KCard`, `KSelectableCard`, `KMediaCard`, `KHorizontalCard`, `KCarousel`, `KPageIndicator`, `SwipeCardStack`, `KAvatar`, `AvatarStack`, `KBadge`, `KStatusBadge`. `KListTrailing.Value`는 글자 색 `color`를 받습니다
- 내비게이션: `KTopAppBar`, `KLargeTitleBar`, `KBottomAppBar`, `KFloatingToolbar`, `KTabBar`, `KFloatingTabBar`, 인디케이터가 4종인 `KTopTabs`, 밀기와 모달 방식의 `KDrawer`, 가장자리 스와이프와 예측형 뒤로 가기를 지원하는 `PushNavigation`, `KExpandHost`, `KSearchView`, `KStepIndicator`, `KWizard`, `KPagination`, `KBreadcrumb`, `KIndexBar`
- 오버레이: `KDialog`, `KAlertDialog`, `KSheet`, 넓은 화면에서는 팝오버로 뜨는 `KActionSheet`, `KDetentSheet`, `KFullScreenModal`, 체크와 하위 메뉴와 키보드 이동을 지원하는 `KDropdownMenu`, `kContextMenu`, `KSpeedDial`, `kTooltip`, `kRichTooltip`, `CoachMarkHost`
- 피드백과 로딩: `KToastHost`, 토스트를 쌓고 위치를 고르고 `promise`를 쓰는 `KToaster`, `KSnackbarHost`, `KIslandHost`, `KBanner`, `KAlert`, `KNoticeBar`, `KLoadingIndicator` 5종, `borderSpinner`, 진행 막대 4종과 `KProgressRing`, 스켈레톤과 그 프리셋, 인디케이터가 3종인 `KRefreshBox`, `KResultMark`, `KResultDialog`, 그림이 8종인 `KEmptyState`, `KHaptics`
  - `KIslandContent.leading`, 보이는 알림을 바꿀지 정하는 `KIslandState.show(key, replaceShowing)`, 보이는 알림의 내용만 코루틴 없이 바꾸고 바꿨는지를 돌려주는 `KIslandState.update(content)`
  - 같은 `KIslandState`를 여러 호스트가 그리면 가장 나중에 들어온 호스트 하나만 그립니다. 그 호스트가 사라지면 앞의 호스트가 이어서 그리므로, 앱 전체의 `KIslandHost`와 `KCallScreen(island)`에 같은 상태를 넘겨도 알림은 한 번만 뜹니다
- 데이터 표시: `KLineChart`, `KBarChart`, `KAreaChart`, `KMultiBarChart`, `KDonutChart`, `KPieChart`, `Sparkline`, `ActivityRings`, `KHeatmap`, `KCalendarHeatmap`, `KGauge`, `KStatCard`, `KChartPalettes`, `KTimeline`, `FlipDigits`, `FlipClock`, `KProfileHeader`, `KPriceTag`, `KPricingCard`, `KBillingPeriodToggle`
- 미디어와 소셜: `KMiniPlayer`, `KMiniPlayerBar`, `KMiniPlayerFullScreen`, 모핑 아이콘, `KImageViewer`, `BeforeAfterSlider`, `KOnboarding`, `LikeButton`, `KChatBubble`, `KTypingIndicator`, `KChatInput`, `KStoryRing`, `KStoryViewer`, `KAttachmentChip`, `KFileDropZone`, `KMapPin`. 지도 핀의 꼬리 끝을 좌표에 맞추려면 `Modifier.mapPinAnchor`를 씁니다
- 효과와 모션: `glowBorder`(`intensity`는 값이나 람다로 받음), `jellyPress`, `magnetic`, `motionTilt`, `tiltOnPress`, `holographic`, `shake`, `sparkle`, `parallaxScroll`, `spotlight`, `rippleDistortion`, `liquidMorph`, `KBlobButton`, `KBlobGroup`, `holdToConfirm`, `floatUp`, `RollingText`, `TypewriterText`, `ShimmerText`, `GradientText`, `ScrambleText`, `ConfettiHost`, `ParticleField`, `MeshGradientBackground`, `AuroraBackground`, `StarfieldBackground`, 이미지 대표색 배경, `FlipCard`, `MorphIcon`, `KCopyButton`, `KCircularReveal`, `KSharedTransitionHost`, `staggerIn`, `scrollTransform`, `KFlyToHost`
- 디자인 언어 `KineticaDesign`과 프리셋 `KineticaDesigns`(`Cupertino`, `Material`, `OneUi`, `Fluent`, `Brutal`, `Soft`): 표면 스타일과 별개로 컴포넌트의 생김새를 고릅니다. `KineticaTheme(design = …)`로 적용합니다. 들어 있는 것은 다음과 같습니다
  - 모양 토큰 `KineticaShapes`: 모서리 방식 `KCornerStyle`(둥근 모서리, 스쿼클, 잘린 모서리, 각진 모서리), 크기 단계, 역할별 `KShapeToken`. 스쿼클 모양 `KSquircleShape`도 따로 씁니다
  - 깊이 표현 `KDepth`(그림자, 테두리, 평면, 오프셋 그림자), 밀도 `KDensity`, 라벨과 제목 굵기, 탭 인디케이터, 목록 구분 `KListSeparator`
  - 컨트롤 모양 `KineticaControls`: 스위치 모양 `Outline`, `Block`과 슬라이더 손잡이 `KSliderThumb` 5종
  - 모션 성격 `KineticaMotion`
  - 화면 전환도 디자인 언어를 따릅니다. `SheetStack`과 `KFullScreenModal`은 sheet 모서리를, `CardStack`과 `KExpandHost`의 카드는 card 모서리를 쓰고, 기본 스프링은 `KineticaMotion`에 맞춥니다. 직접 만든 전환은 `KTransitionFrame.shapes`로 모서리 크기를 읽습니다
- 화면 이동 전환: `PushNavigation(transition = …)`과, 이동 방향을 알고 내용을 바꾸는 `KTransitionContent`에 `KTransitions` 프리셋 20종을 넣습니다. 밀기, 패럴랙스, 슬라이드, 덮기, 드러내기, 확대, 페이드, fade through, shared axis X/Y/Z, 탭 슬라이드, 시트 스택, 카드 스택, 큐브, 뒤집기, 원과 마름모와 별 모양으로 드러내기, 블러 디졸브, 와이프 등이 있고, `KScreenTransition`으로 직접 만들 수도 있습니다. 모든 전환은 예측형 뒤로 가기 제스처를 따라 되감기고, RTL에서는 방향이 뒤집히고, '애니메이션 삭제'를 켜면 애니메이션 없이 바로 바뀝니다. `PushNavigation`에 `paneTitle`을 주면 화면이 바뀔 때 TalkBack이 새 화면 이름을 읽습니다
- Navigation Compose의 `NavHost`와 `AnimatedContent`에 쓰는 전환 모음 `KNavTransitions`(`Push`, `Slide`, `SlideUp`, `SheetStack`, `Zoom`, `Fade`, `FadeThrough`, `SharedAxisX/Y/Z`), `kTransform`, `rememberKNavTransition`. `KNavTransitions.push`, `slide`, `slideUp`에 `KineticaMotion`을 넘기면 디자인 언어의 빠르기로 밉니다
- `KExpandHost`의 컨테이너 변환 모양 `KContainerTransform`(`Card`, `listRow(color)`, `fab(color)`)과 예측형 뒤로 가기 지원
- 선 아이콘 63종 `KIcons`: 홈, 검색, 설정, 더하기, 닫기, 방향, 공유, 휴지통, 하트, 별, 메일, 전화와 통화 끊기, 마이크, 영상, 카메라, 사진, 달력, 사람, 장바구니 등. 뒤로, 앞으로, 보내기 화살표는 RTL에서 뒤집힙니다. 전체 목록은 `KIcons.all`입니다
- 통화 컴포넌트: 영상과 오디오는 다루지 않고, 영상은 호스트가 슬롯으로 넣습니다
  - 부품: `KCallControlButton`, `KCallDock`(좁으면 버튼을 '더보기'로 접고 배지를 합치며, 버튼 위치를 알려 줌), `KCallTopBar`, `KParticipantTile`(영상 슬롯, 아바타, 이름표, 글로우 테두리, 고정), `KParticipantGrid`, `KSelfView`, `KCallStatusView`, `KIncomingCall`, `KCallBanner`, `KCallBubble`, `KRaisedHandPill`, `KReactionOverlay`, `KReactionPicker`, `KParticipantRow`, `KAudioRouteList`, `KAudioLevelIndicator`, `KNetworkQualityIndicator`, `KCallTimer`, `KOngoingCallPill`, 바를 자동으로 숨기는 `rememberKCallChromeState`, 발표자가 너무 자주 바뀌지 않게 늦추는 `rememberKStableSpeaker`, 통화 아이콘 `KCallIcons`
  - `KParticipantGrid`는 인원과 화면 비율에 맞춰 격자를 짜고, 1:1 작은 창, 크게 보기와 한 줄 띠, 쪽 넘김을 지원합니다. 모든 쪽은 꽉 찬 쪽 기준 칸 크기로 짜서 가운데에 놓으며, 쪽이 여럿이면 `columns`는 한 쪽에 들어가는 최대 인원을 받습니다
  - 완성 화면: `KCallScreen`(상태는 `KCallState`, 콜백은 `KCallActions`이고 넘기지 않은 콜백의 버튼은 숨김), `KIncomingCallScreen`, `KCallLobby`
  - `KCallScreen`은 높이가 480dp보다 낮은 가로 화면에서 조작 막대를 끝 쪽 세로 막대로 옮깁니다. 이때 `dock` 슬롯은 `vertical`도 함께 받습니다. 영상 격자 열 수는 `gridColumns`로 정합니다
  - `KReactionOverlay(confetti)`와 `KCallScreen(confettiReactions)`: 고른 반응이 오면 색종이를 함께 터뜨립니다. 기본 반응은 🎉이고, 부품에서는 기본으로 꺼져 있습니다
  - `KSelfView`는 던진 속도로 붙을 모서리를 고르고 그 속도를 이어받아 붙습니다. '애니메이션 삭제'를 켜면 바로 붙습니다
  - 영상 위 글래스 바가 장식 애니메이션 때문에 블러를 다시 계산하지 않도록, 타일을 영상 층과 장식 층으로 나눠 그립니다
- 넓은 화면과 폴더블: 힌지에 맞추는 `KListDetail`, `KNavigationRail`, `KAdaptiveNavigation`, `KTabletopLayout`, `rememberKWindowLayout`, `kReadableWidth`. `androidx.window` 의존성이 함께 들어갑니다
- 호스트 앱 연동
  - `KineticaScaffold` 밖에서 부르면 Dialog나 Popup 창으로 띄웁니다. 시스템 창 블러를 쓰고, 기기에서 창 블러가 꺼져 있으면 불투명한 판으로 대신합니다
  - `contentWindowInsets`, 모달 안 포커스 가두기, 닫을 때 키보드 내리기, 스낵바 `bottomOffset`, `KGlassLayer`
  - `KSystemBarIcons`: 요청이 걸려 있는 동안 호스트가 창의 아이콘 설정을 직접 바꾸면 그 값을 존중합니다. 시트가 콘텐츠를 절반 넘게 밀어내는 동안에는 상태 표시줄 아이콘을 `backdropColor` 밝기에 맞춥니다
  - 화면 밖에 있거나 앱이 백그라운드에 있으면 반복 효과를 멈춥니다
- XML 진입점 `com.naury.kinetica.ui.view`: `KSheets`, `KDialogs`, `KToasts`, `KSurfaceView`. RecyclerView, ViewPager2, CoordinatorLayout, Fragment 안에서 쓸 수 있고, 기본 스타일은 테마 속성 `kinetica_surfaceViewStyle`로 정합니다
- 접근성과 RTL: TalkBack 문구(영어, 한국어), 키보드 조작, RTL 배치, '애니메이션 삭제' 설정을 지원합니다
  - 차트는 요약과 축 이름을 먼저 읽고 막대, 점, 조각으로 넘어갑니다. `KAlert`, `KBanner`, `BeforeAfterSlider`는 한 번에 읽고, `KParticipantGrid`의 띠와 쪽 격자는 TalkBack 스크롤로 화면 밖 참가자까지 닿습니다
  - Android는 노드 하나에 사용자 정의 동작을 32개까지만 받습니다. 글자가 32개를 넘는 `KIndexBar`(예: `KIndexBarDefaults.HangulAndLatin`)는 위아래로 쓸어 글자를 옮기고, 32개 이하일 때만 글자마다 이동 동작을 줍니다. 메뉴, 떠 있는 탭 바, 밀어서 하는 동작도 32개를 넘으면 자릅니다
  - 토스트, 스낵바, 툴팁, 입력란처럼 `kinetica-ui`가 그리는 문구는 내용을 보고 문단 방향을 정하므로, RTL 화면에서도 한국어 문장의 마침표가 앞으로 가지 않습니다

#### 모션 효과 (`kinetica-render-compose`, `kinetica-presets`)

- 효과 모델 `NodeEffects`: 누름 효과(리플, 축소, 기울이기, 어둡게, 떠오르기, 버스트), 등장 효과 9종, 반복 효과 11종. 값은 장면 JSON에 저장되고 읽을 때 검증합니다
- Compose `Modifier.kineticaEffects`, XML `ViewEffects.apply`와 `ViewEffects.effectsOf`, 보드 위젯 `BoardWidget.effects`, 프리셋 `EffectPresets`. `EffectPresets.listItem(index)`의 등장 지연은 10번째 항목(600ms)부터 더 늘지 않습니다
- 화면 전환 `ContentTransitions`(`fadeThrough`, `sharedAxisX`, `sharedAxisY`, `sharedAxisZ`, `slideUp`, `pop`)와 숫자 애니메이션 `animateNumberAsState`
- Java에서 효과를 만들 때는 `PressEffect.of`, `LoopEffect.of`, `NodeEffects`와 `AppearEffect` 생성자의 기본값, `NodeEffects.None`을 씁니다

#### 위젯 보드 (`kinetica-board-compose`)

- 호스트 위젯을 올리는 보드 `KineticaBoard`와 XML용 `KineticaBoardView`. 자유 배치와 격자 배치를 지원하고, 가장자리로 끌면 화면의 절반이나 4분의 1에 붙습니다
- 위젯을 위로 끌면 Windows식 스냅 레이아웃 선택판이 열리고 7가지 배치 중 하나를 고릅니다
- 길게 눌러 편집 시작, 끄는 동안 자동 스크롤, TalkBack 동작, 키보드 편집(방향키, Shift+방향키, Delete)
- 같은 위젯 여러 개 두기(`multiple`, `widgetKeyOf`, `addItem`, `itemIds`)와 위젯 스택. 편집 중 위젯을 다른 위젯 가운데에 놓으면 스택으로 묶이고, `stackAutoAdvanceMs`로 자동 넘김 간격을 정합니다
- 배치 저장(`rememberKineticaBoardState`, `BoardStorage`, XML용 `BoardStates.obtain`). 위젯 목록이 바뀌면 저장본을 맞추고, 읽지 못한 저장본은 덮어쓰지 않습니다(`restoreFailed`)
- 넓은 화면의 열 수(`GridColumns.Adaptive`, `GridColumns.breakpoints`)와 열 수마다 따로 기억하는 배치, RTL 배치

#### 장면 엔진과 편집기

- core, history, motion, guides, serialization: 장면 문서와 검증, 행렬과 viewport, 명령과 reducer, hit test, 트랜잭션 단위 실행 취소(`KineticaSession`), keyframe 평가와 easing, 가이드라인 스냅, 스키마 버전 1 JSON과 migration 구조, 원자적으로 교체하는 파일 저장소
- UI 조립([ADR-0006](docs/adr/0006-host-ui-composer.md)): `Frame`, `HostSlot`, 데이터 바인딩, 동작(`SceneAction.parse("name?key=value")`), 노드마다 Compose 요소로 그리는 `SceneLayout`, 숫자 서식 `TextNumberFormat`, 접근성 정보 `NodeAccessibility`. 노드 순서가 바뀌어도 호스트 뷰 상태는 유지됩니다
- 오토 레이아웃(줄 바꿈, 채우기, 최소와 최대 크기), 제약, `SceneFit.Responsive`, 텍스트 자동 크기(`TextMeasurer`, `SceneTextMeasurer`), 끌어서 순서 바꾸기(`Layouts.dropIndex`)
- 컴포넌트와 인스턴스(덮어쓴 값 유지), 베리언트(`세트/변형` 이름 규칙, `ComponentVariants`, 데이터로 고르기, 누르는 동안 보여 주는 `pressed` 또는 `눌림` 베리언트), 디자인 토큰, 기본 키트 `UiKit`
- 디자인: 다각형, 별, 선, 화살표, 선형과 원형 그라디언트, 여러 겹의 바깥 그림자와 안쪽 그림자, 레이어 블러(내보내기 포함), 점선, 모서리별 반지름, 리치 텍스트와 호스트 글꼴, 기기 프레임 목업 PNG. 반투명 그룹은 레이어 하나로 합성하므로 겹친 자식이 더 진해 보이지 않습니다
- 애니메이션 속성: 이동, 배율, 회전, 불투명도, 색, 선 두께와 색, 너비, 높이, 모서리 반지름(모서리별 포함), 블러, 그림자(블러, X, Y, 퍼짐, 색), 그라디언트 색과 각도
- 계단 easing의 점프 방식(`EasingSpec.Steps.jump`: `Start`, `End`, `None`, `Both`)과 키마다 정하는 회전 방향(`Keyframe.rotation`). JSON에는 선택 필드 `easing.jump`, `rotationDirection`이 생기고, 스키마 버전은 1 그대로입니다
- 편집기 `KineticaEditor`: 선택, 이동, 크기 조절, 회전, 여러 노드 함께 크기 조절과 회전(`TransformOps.resizeMany`, `rotateMany`), 정렬과 분배, 속성 패널과 레이어 패널, 효과 미리보기, 밝은 테마(`StudioTheme.light`, `system`), 도구 모음 `StudioToolbarButton`, `StudioToolbarGroup`, `onExit`
- 타임라인: 두 손가락, Ctrl+휠, 버튼으로 시간 축 확대와 맞춤, 재생 위치 따라가기, 여러 키를 골라 함께 끌기, 복사, 붙여넣기, 삭제, 단축키(Delete, Ctrl+C/V/A, Esc), easing 곡선 편집기(베지어 조절점, 스프링 감쇠와 강성, 계단 수와 점프 방식). 키 줄의 빈 곳을 세로로 끌면 줄 목록이 스크롤되고, 사각 선택은 가로로 끌거나 길게 눌러 선택 모드를 켠 뒤 끌어서 시작합니다
- 편집기 문서 패널의 '장면 전환' 섹션에서 이 장면이 들어올 때의 전환 종류, 방향, 시간을 고르고, 실행 취소할 수 있습니다(`SceneCommand.SetTransition`)

#### 재생기와 서버 주도 화면 (`kinetica-player-compose`, `kinetica-serialization`)

- 편집기 없이 재생하는 `KineticaPlayer`, 장면 morph 전환, 끌어서 닫기, Compose `sharedBounds` 연결. 재생기는 화면이 가려지면 멈추고 돌아오면 이어서 재생합니다
- XML 재생기 `KineticaPlayerView`(`setLoader`, `setHostViews`, `refresh`, `kinetica_fit`, `kinetica_autoplay`)
- 서버 화면 `RemoteSceneLoader`, `RemoteKineticaPlayer`: 캐시(`RemoteSceneCache`), 앱에 넣어 둔 기본 문서, 앱을 다시 켜도 남는 etag, 서명 확인(`SceneVerifier.signature`, 키 교체용 `anyOf`), 받은 문서를 거절하는 `accept`. 서명 확인과 읽기는 메인 스레드 밖에서 합니다. `RemoteKineticaPlayer`는 회전한 뒤에도 처음부터 다시 재생하지 않고, 실행 중에 바뀐 '애니메이션 삭제' 설정을 따릅니다
- 여러 화면을 담은 번들(`SceneBundleCodec`, `RemoteSceneBundleLoader`, `RemoteKineticaPlayer(bundle, id)`)
- 숫자 데이터가 바뀌면 숫자가 올라가며 바뀌는 애니메이션(`numberAnimationMs`, `animateSceneNumbers`)과 재생기의 '애니메이션 삭제' 지원
- 장면 사이 전환 14종(`fade`, `morph`, `dissolve`, `slide`, `push`, `cover`, `uncover`, `wipe`, `iris`, `zoom`, `zoomBlur`, `rotate`, `flip`, `cube`). 장면 JSON 최상위의 `transition`에 종류, 방향, 시간, easing, 중심을 적고, 동작 문자열의 `transition=` 파라미터로 덮어쓸 수 있습니다. 스키마 버전은 1 그대로이고 예전 문서도 그대로 읽힙니다
- 문서가 바뀌면 전환하는 `AnimatedScene`(`forward = false`면 되감기, RTL과 '애니메이션 삭제' 지원), 진행도를 직접 넘기는 `SceneTransition(from, to, spec, progress)`, Compose 화면에 붙이는 `Modifier.sceneTransitionLayer`. `RemoteKineticaPlayer(bundle, sceneId)`는 `sceneId`가 바뀌면 화면 문서에 적힌 전환을 재생합니다(`transition`, `forward` 파라미터)
- `encode`는 잘못된 문서를 쓰지 않고 위반 코드를 알려 줍니다. 저장소는 이때 `SaveFailure.InvalidDocument`를 돌려줍니다. `SceneCodec.validate`로 미리 검사할 수도 있습니다

#### 그 밖

- `kinetica-java`: Java 호스트용 정적 진입점
- `kinetica-export-android`: 화면과 같은 그리기 코드로 만드는 PNG 내보내기
- 샘플 앱은 `sample-showcase` 하나입니다. 모양 시트 한 곳에서 표면 종류와 프리셋, 밝기, 디자인 언어를 고르고, UI 키트 허브(표면과 디자인, 앱 화면 예 14개, 컴포넌트, 모션 효과, 화면 이동 전환 22종, 장면 전환 14종)와 고급 기능(대시보드 보드, 화면 만들기, 서버 화면, XML 화면)을 엽니다
- `consumer-check`: 배포 artifact만으로 호스트 시나리오를 빌드하고 계측 테스트를 돌립니다. Material 3 앱 안의 디자인 언어, `PushNavigation` 전환과 예측형 뒤로 가기 취소, Navigation Compose `NavHost`와 `KNavTransitions`, 서버 번들 장면 전환, `KIcons`, 전화 키패드, 아일랜드 갱신 시나리오가 들어 있습니다

### 공개 전 스냅샷을 쓰던 호스트

mavenLocal 등으로 공개 전 빌드를 미리 쓰던 호스트만 보면 됩니다. 이번 버전에서 처음 쓰는 경우에는 건너뛰어도 됩니다.

#### 동작이 바뀐 것

- 대비: 밝은 표면의 `Tonal`, `Outlined`, `Text` 버튼 글자(배너 안 글자 버튼 포함)는 대비 4.5:1을 넘도록, 모자랄 때만 강조색을 필요한 만큼 어둡게 씁니다. 전에는 3:1 기준이라 기본 강조색이 3.6:1이었습니다
- 대비: 채운 버튼, 배지, 칩, 세그먼트 선택, 지도 묶음 핀처럼 흰 글자가 올라가는 채운 면은 4.5:1을 넘을 만큼만 진하게 칠합니다. 기본 강조색 #0A84FF는 #0975E2로, 빨강은 #DF342A, 초록은 #24883D가 됩니다. 글자, 테두리, 옅은 칠에 쓰는 강조색은 그대로입니다
- 글래스 `intensity`는 블러 반경을 바꾸지 않고, 흐린 배경을 덮는 정도(알파)만 바꿉니다. 움직이는 배경은 모달이 열려 있는 동안 멈춥니다(`shouldPauseBackground()`)
- `KChatInput`의 화면 키보드 Enter 키가 기본으로 보내기 키가 됩니다. 예전처럼 쓰려면 `imeSend = false`를 넘깁니다. 다이얼로그나 시트 안의 받은 말풍선은 그림자 없이 옅게 그립니다
- `KSearchBar`, `KSearchView`, `KTagInput`, `KChatInput`의 이름은 편집 노드의 contentDescription이 아니라 입력란 안 글자로 내보냅니다. 글을 쓰는 동안에도 투명하게 남겨 TalkBack이 계속 읽습니다. 테스트에서 이 입력란을 contentDescription으로 찾았다면 `hasSetTextAction()`이나 글자로 찾도록 바꿉니다
- `KSegmentedControl`(하나만 고르는 컨트롤)의 TalkBack 역할 기본값이 `Role.Tab`에서 `Role.RadioButton`으로 바뀌었습니다. 아래 내용을 통째로 바꾸는 탭처럼 쓴다면 `role = Role.Tab`을 넘깁니다. 이름은 기본으로 2줄까지 줄을 바꾸므로, 한 줄로 두려면 `maxLines = 1`을 넘깁니다
- `KSwitch`의 `accent` 기본값이 `Color.Unspecified`가 되었습니다. `Capsule` 모양에서는 전처럼 `positive` 색을 씁니다. `onCheckedChange`에 `null`을 넘기면 표시만 하는 스위치가 됩니다
- `KChipGroup`의 칩은 `KFilterChip`과 같은 모양으로 그립니다. 기본값(글래스 표면, `Accent` 톤)에서 고른 칩은 강조색으로 채우고, 글자는 대비에 맞춰 흰색이나 검은색으로 씁니다
- `KToggleGroup`의 이름은 큰 글자에서 말줄임 대신 두 줄까지 넘어가고, 모든 칸이 가장 높은 칸에 맞춰 높아집니다
- `KExpandHost`의 `cornerRadius` 기본값이 `24.dp`에서 `Dp.Unspecified`(디자인 언어의 card 모서리)가 되었습니다. 기본 디자인 언어에서는 그대로 24dp입니다
- `KIslandState.update`가 `Unit` 대신 `Boolean`을 돌려줍니다. `compactText`가 없는 내용으로 바꾸면 알림을 펼칩니다
- `KMiniPlayer`의 `collapsed`, `expanded` 슬롯이 진행도를 `() -> Float`로 받습니다
- `KImageViewer`가 열려 있는 동안 사진 목록이 비면 바로 닫고 `onDismiss`를 부릅니다
- `KineticaScaffold`의 `indication` 기본값은 `KineticaTheme`을 따릅니다. 테마에서 `indication = null`로 끄면 스캐폴드도 호스트 값을 건드리지 않습니다
- `KineticaBoardState.activeColumns`가 Compose 상태가 되었습니다. 컴포지션에서 읽으면 열 수가 바뀔 때 다시 그려집니다
- `SceneLayout`은 숨긴 노드(`visible = false`이거나 불투명도가 0인 노드, 또는 그런 노드의 자손) 안의 호스트 뷰를 컴포지션에 남겨 상태를 지킵니다(`HiddenSlotPolicy.Keep`). 숨긴 동안 비용을 줄이려면 `hiddenSlots = HiddenSlotPolicy.Dispose`를 넘깁니다
- 편집기 상단 도구 모음은 추가, 실행 취소, 보기 세 묶음의 캡슐로 바뀌었고, 레이어 패널의 표시와 잠금은 눈과 자물쇠 아이콘 토글로 바뀌었습니다

#### 바뀐 이름

UI 키트를 글래스 전용에서 표면을 고르는 키트로 바꾸면서 이름을 정리했습니다. 호환용 옛 이름은 남기지 않았습니다.
블러 효과 자체의 이름(`Modifier.glass`, `GlassStyle`, `GlassStyles`, `GlassBackdrop`, `glassBackdrop`, `rememberGlassBackdrop`, `LocalGlassBackdrop`, `LocalGlassStyle`)은 그대로입니다.

| 예전 이름 | 새 이름 |
| --- | --- |
| `GlassTheme`, `GlassScaffold`, `GlassColors` | `KineticaTheme`, `KineticaScaffold`, `KineticaColors` |
| `LocalGlassColors`, `LocalGlassContentColor`, `LocalGlassTextStyle` | `LocalKineticaColors`, `LocalKineticaContentColor`, `LocalKineticaTextStyle` |
| `GlassTheme.style` | 표면은 `KineticaTheme.surface`, 블러 기본 스타일은 `KineticaTheme.glassStyle` |
| 컴포넌트 `Glass*`(`GlassButton`, `GlassSheet`, `GlassDialog`, `GlassTabBar`, `GlassTextField`, `GlassSurface` 등) | `K*`(`KButton`, `KSheet`, `KDialog`, `KTabBar`, `KTextField`, `KSurface` 등) |
| 상태, 기본값, enum(`GlassSheetDefaults`, `GlassPosture`, `GlassWindowLayout` 등) | `KSheetDefaults`, `KPosture`, `KWindowLayout` 등 |
| `rememberGlass*State`, `rememberGlassWindowLayout` | `rememberK*State`, `rememberKWindowLayout` |
| `GlassIndication`, `Modifier.glassClickable`, `glassContextMenu` 등 | `KIndication`, `Modifier.kClickable`, `kCombinedClickable`, `kSelectable`, `kToggleable`, `kBadge`, `kContextMenu`, `kTooltip`, `kOrigin`, `kReadableWidth` |
| `GlassButtonKind.Filled`, `Tinted`, `Glass`, `Plain`과 버튼의 `kind`, `accent` | `KVariant.Filled`, `Tonal`, `Glass`, `Text`와 `variant`, `tone` |
| 컴포넌트의 `style: GlassStyle` 파라미터 | `surface: SurfaceStyle`(`SurfaceStyle.Glass(GlassStyles.X)` 또는 `SurfaceStyles.X`) |
| XML `GlassSheets`, `GlassDialogs`, `GlassToasts`, `GlassSurfaceView`, `GlassPopupOptions(style)`, `OnGlassDismissListener` | `KSheets`, `KDialogs`, `KToasts`, `KSurfaceView`, `KPopupOptions(surface)`, `OnPopupDismissListener` |
| XML `app:kinetica_glassStyle`, 테마 속성 `kinetica_glassSurfaceViewStyle`, `GlassSurfaceView.glassStyle` | `app:kinetica_surfaceStyle`(단색 `cleanLight`, `cleanDark`, `solidOneUi`, `solidMaterial`과 톤 `tonal` 등이 추가됨), `kinetica_surfaceViewStyle`, `KSurfaceView.surfaceStyle` |
| `KSwitchVariant.Ios`, `Material`, `OneUi` | `KSwitchVariant.Capsule`, `Check`, `Slim` |
| `KSlider`, `KRangeSlider`의 `activeColor`, `KSwitch`의 `onColor`, `KSlideToConfirm`의 `color` | `accent` |
| `KCalendar`의 `onSelect` | `onSelectionChange` |
| `animateNumberAsState`의 `target` | `targetValue` |
| `MiniPlayerState`, `DetentSheetState`, `TooltipState`, `TooltipPlacement`, `SlideToConfirmState`, `rememberLargeTitleState`와 각각의 `remember*` 함수 | 앞에 `K`를 붙인 이름(`KMiniPlayerState`, `KDetentSheetState`, `KTooltipState`, `KTooltipPlacement`, `KSlideToConfirmState`, `rememberKLargeTitleState` 등) |
| 아바타 데이터 클래스 `KAvatar` | `KAvatarData`. 컴포저블과 이름이 겹쳐서 바꿨고, 컴포저블은 `KAvatar(KAvatarData("민지"))`처럼 그대로 씁니다 |

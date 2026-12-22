# 35 — UI 키트 (`kinetica-ui`)

앱 화면에 바로 쓰는 Compose 컴포넌트와 모션 효과 모음이다. 버튼과 입력란부터 다이얼로그, 바텀 시트, 토스트, 차트, 채팅, 사진 뷰어까지 들어 있다.
모든 컴포넌트는 표면 스타일(`SurfaceStyle`)을 따른다. 배경이 비치는 글래스, 블러 없는 단색, 강조색을 옅게 섞은 톤 가운데 하나를 앱 전체에 정하고, 필요하면 컴포넌트마다 바꾼다.
다른 Kinetica 모듈 없이 이 모듈 하나만 써도 된다.

처음이라면 [36 빠른 시작](36-quick-start.md)을 먼저 보고, 여기서는 필요한 컴포넌트를 찾아 쓰면 된다.

**목차**

- [시작하기](#시작하기)
- [테마와 표면 스타일](#테마와-표면-스타일)
- [베리언트와 톤](#베리언트와-톤)
- [디자인 언어와 형태](#디자인-언어와-형태)
- [터치 피드백](#터치-피드백)
- [버튼, 입력, 선택](#버튼-입력-선택)
- [목록과 카드](#목록과-카드)
- [내비게이션과 앱 바](#내비게이션과-앱-바)
- [오버레이](#오버레이)
- [피드백과 로딩](#피드백과-로딩)
- [데이터 표시](#데이터-표시)
- [미디어와 소셜](#미디어와-소셜)
- [효과와 모션](#효과와-모션)
- [넓은 화면과 폴더블](#넓은-화면과-폴더블)
- [호스트 앱에서 쓸 때](#호스트-앱에서-쓸-때)
- [성능](#성능)
- [쇼케이스에서 확인하기](#쇼케이스에서-확인하기)

## 시작하기

```kotlin
implementation("com.naurylab:kinetica-ui:1.0.0-alpha06")
```

Compose foundation 위에 만들었고 Material 3에는 의존하지 않는다. Material 3 앱에 함께 넣어도 된다. 폴더블 정보를 읽으려고 `androidx.window`를 함께 가져온다.

1.0.0-alpha07 이후에 넣은 기능은 1.0.0-alpha08이 공개되기 전까지 개발 판에만 있다(미공개). 이 문서에서는 그런 절 머리에 "1.0.0-alpha08부터 들어간다(미공개)"를 적었고, 전체 목록은 [CHANGELOG](../CHANGELOG.md)에 있다.

이름은 다음 규칙을 따른다.

- 테마와 화면 골격: `KineticaTheme`, `KineticaScaffold`, `KineticaColors`, `LocalKinetica…`
- 컴포넌트: `K` 접두사(`KButton`, `KSheet`, `KDialog`, `KTabBar`, `KTextField`, `KSurface` 등). 상태와 기본값도 같은 규칙이다(`rememberKToastState`, `KSheetDefaults`).
- 수정자: `k`로 시작한다(`Modifier.kClickable`, `kBadge`, `kSurface`, `kContextMenu`).
- 블러 효과 자체를 가리키는 `Modifier.glass`, `GlassStyle`, `GlassStyles`, `GlassBackdrop`, `glassBackdrop`만 글래스라는 이름을 쓴다.

규칙의 예외(초기 이름): 아래 이름은 1.0.0-alpha06까지 이미 공개되어 바이너리 호환 때문에 그대로 둔다. 새 공개 이름은 이 목록에 더하지 않고 규칙을 따른다.
`kinetica-ui` 테스트 `ApiRulesTest`가 `api/kinetica-ui.api`를 읽어 새로 생긴 클래스, 반환값 없는 컴포저블, `remember…` 함수, `Modifier` 확장의 이름을 검사하고,
예외 목록(`kinetica-ui/src/test/resources/api-rules/`)에 있는 이름만 통과시킨다.

- 클래스: `ActivityRing`, `ChartSeries`, `ChartSlice`, `CoachMarkState`, `CoachStep`, `ConfettiState`, `Detent`, `FlipAxis`, `MeshGradients`, `MeshPalette`, `OnboardingPage`, `ParallaxState`, `ParticleFieldState`, `ParticlePreset`, `PasswordStrength`, `ReorderableListState`, `SignaturePadState`, `SurfaceStyle`, `SurfaceStyles`, `SwipeAction`, `SwipeActionsGroup`, `SwipeActionsState`, `SwipeCardStackState`, `SwipeDirection`
- 컴포저블: `ActivityRings`, `AuroraBackground`, `AvatarStack`, `BeforeAfterSlider`, `CoachMarkHost`, `ConfettiHost`, `FlipCard`, `FlipClock`, `FlipDigits`, `GradientText`, `LikeButton`, `MenuCloseIcon`, `MeshGradientBackground`, `MorphIcon`, `PaletteBackground`, `ParticleField`, `PlayPauseIcon`, `PlusCloseIcon`, `PushNavigation`, `ReorderableItem`, `RollingText`, `ScrambleText`, `ShimmerText`, `Sparkline`, `StarfieldBackground`, `SwipeActionsRow`, `SwipeCardStack`, `TypewriterText`
- 수정자: `borderSpinner`, `circularReveal`, `coachMarkTarget`, `commandPaletteShortcut`, `expandSource`, `floatUp`, `flyToSource`, `flyToTarget`, `glowBorder`, `holdToConfirm`, `holographic`, `horizontalFadingEdges`, `imageViewerSource`, `jellyPress`, `liquidMorph`, `magnetic`, `mapPinAnchor`, `motionTilt`, `parallaxScroll`, `reorderable`, `rippleDistortion`, `scrollEdgeBlur`, `scrollTransform`, `shake`, `skeleton`, `sparkle`, `spotlight`, `staggerIn`, `tiltOnPress`, `tooltipOnLongPress`, `verticalFadingEdges`
- 상태 함수: `rememberCoachMarkState`, `rememberConfettiState`, `rememberCountdown`, `rememberFabExpanded`, `rememberImagePalette`, `rememberParallaxState`, `rememberParticleFieldState`, `rememberReorderableListState`, `rememberSignaturePadState`, `rememberSwipeActionsGroup`, `rememberSwipeActionsState`, `rememberSwipeCardStackState`

### 시간 단위

시간 값은 밀리초 `Long`이고 이름은 `…Millis`로 끝난다(`intervalMillis`, `smoothingMillis`, `KSeekBar`의 `positionMillis`). 새 API에는 `Ms` 접미사와 `Int` 밀리초를 쓰지 않는다.
`ApiRulesTest`가 컴파일된 클래스의 Kotlin 메타데이터에서 공개 파라미터와 속성을 읽어, 이름이 `…Ms`로 끝나거나 밀리초 이름(`…Millis`, `interval`, `delay`, `duration`, `period`, `timeout`)이 `Int`이면 실패한다.
위치를 고르는 콜백은 Compose 관례대로 `onValueChange`, `onValueChangeFinished`다.

예외는 두 가지다.

- 초 단위로 화면에 보이는 값은 이름에 `Seconds`를 붙인다. `KThinkingIndicator`의 `elapsedSeconds: Int?`는 '생각 중 12초'처럼 초로 보이므로 초 단위 `Int`다.
- 1.0.0-alpha06까지 공개된 `…Ms` 이름은 그대로 둔다: `GradientText(periodMs)`, `KAnimatedBeam(periodMs)`, `KBeam(delayMs)`, `KBeam.delayMs`, `KBlurTextReveal(wordDelayMs)`, `KBlurTextReveal(wordDurationMs)`, `KCircularReveal(durationMs)`, `KCopyButton(holdMs)`, `KIslandState.show(durationMs)`, `KLiveWaveform(sampleIntervalMs)`, `KOrbit(periodMs)`, `KOrbit.periodMs`, `KSnackbarState.show(durationMs)`, `KStoryViewer(durationMs)`, `KToastState.show(durationMs)`, `KToasterState.show(durationMs)`, `KToasterState.update(durationMs)`, `KToasts.show(durationMs)`, `ScrambleText(durationMs)`, `ShimmerText(periodMs)`, `TypewriterText(charMs)`, `borderSpinner(periodMs)`, `glowBorder(periodMs)`, `holdToConfirm(durationMs)`, `rippleDistortion(durationMs)`, `shake(durationMs)`, `staggerIn(delayMs)`, `staggerIn(maxDelayMs)`.

알파 초기의 `Glass*` 이름에서 옮기는 방법은 [CHANGELOG의 이름 대응표](../CHANGELOG.md)에 있다.

### 화면 골격 `KineticaScaffold`

```kotlin
var selected by rememberSaveable { mutableIntStateOf(0) }
val listState = rememberLazyListState()
KineticaScaffold(
    background = { Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF8EC5FC), Color(0xFFE0C3FC))))) },
    topBar = { KTopAppBar("사진", state = rememberKTopAppBarState(listState)) },
    bottomBar = { KTabBar(listOf(KTab("홈", Icons.Rounded.Home), KTab("검색", Icons.Rounded.Search)), selected, onSelect = { selected = it }) },
) { padding ->
    LazyColumn(state = listState, contentPadding = padding) {
        items(30) { i -> KCard(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Text("사진 $i") } }
    }
}
```

- 콘텐츠는 바 아래까지 그려지므로 스크롤하면 바 뒤로 지나가는 모습이 보인다. 바 높이만큼의 여백은 `padding`으로 받는다.
- 상태 표시줄 아래로 들어간 콘텐츠는 `edgeFade`로 흐려지며 사라진다. 단색과 톤 표면에서는 바탕색으로 덮는다.
- 글래스 표면이면 화면을 배경, 배경과 콘텐츠, 화면 전체의 세 층으로 나눠 기록한다. 콘텐츠 안의 글래스는 배경을, 상단 바와 하단 바는 배경과 콘텐츠를,
  다이얼로그와 바텀 시트, 토스트는 화면 전체를 블러 처리해 비춘다. 그래서 글래스를 어디에 두어도 자기 자신을 비추지 않는다.
- 단색이나 톤 표면이면 배경을 기록하지 않고 기록용 레이어도 만들지 않는다. 블러 비용이 없고, 표면의 `background` 색을 바탕에 칠한다.
- 다이얼로그, 시트, 토스트는 `KineticaScaffold` 밖에서 불러도 동작한다. 차이는 [호스트 앱에서 쓸 때](#호스트-앱에서-쓸-때)에 있다.


화면 폭 전체 바에는 `SurfaceStyles.BarGlass`(어두운 화면은 `BarGlassDark`)를 권한다. `Liquid`처럼 옅게 덮고 굴절과 글로우 테두리가 있는 프리셋은 사진 격자 같은 복잡한 내용 위에서 제목과 버튼이 잘 읽히지 않는다. `BarGlass`는 색을 진하게 덮고 테두리와 그림자 없이 화면 가장자리와 이어진다.

바만 글래스로 블러하고 목록과 카드는 단색으로 두려면 `surface`에 글래스를, `contentSurface`에 단색을 준다. 콘텐츠 바탕은 단색 표면의 바탕색으로 칠하고, 위아래 바는 그 위로 지나가는 목록을 블러로 비춘다.

```kotlin
KineticaScaffold(
    surface = SurfaceStyles.BarGlass,          // 바와 스캐폴드 위층은 글래스
    contentSurface = SurfaceStyles.CleanLight, // 목록, 칩, 카드는 단색
    topBar = { KTopAppBar("갤러리") },
) { padding -> LazyColumn(contentPadding = padding) { … } }
```

## 테마와 표면 스타일

### `KineticaTheme`

표면 스타일, 강조색, 글꼴, 터치 피드백을 한 번에 정한다. 화면 루트에 한 번 감싸면 그 안의 `KineticaScaffold`와 모든 컴포넌트가 이 값을 기본값으로 쓴다.
컴포넌트에 직접 넘긴 값이 있으면 그 값이 우선한다.

```kotlin
MaterialTheme(colorScheme = scheme) {
    KineticaTheme(
        darkTheme = dark,
        surface = KAdaptiveSurfaces.Clean, // 밝으면 CleanLight, 어두우면 CleanDark (1.0.0-alpha08, 미공개)
        colors = KineticaColors.from(MaterialTheme.colorScheme),
        textStyle = MaterialTheme.typography.bodyLarge,
    ) { App() }
}
```

색을 직접 정할 때는 짝이 되는 글자 색과 함께 넘긴다. Material 다크 테마의 `error`(기본 #FFB4AB)는 어두운 `onError`와 짝을 이루는 옅은 색이다. `destructive`만 넘기면 채운 버튼이 기본 흰 글자와 대비 4.5:1을 맞추려고 색을 진하게 바꾸면서 탁한 분홍이 된다. `KineticaColors.from(colorScheme)`은 이 짝을 알아서 맞춘다([Material 테마와 함께 쓰기](#material-테마와-함께-쓰기)).

| 파라미터 | 뜻 |
| --- | --- |
| `darkTheme` | 기본값은 시스템 다크 모드. 앱이 다크 모드를 직접 정하면 그 값을 넘긴다. 안에서는 `KineticaTheme.isDarkTheme`으로 읽는다 |
| `surface` | 기본 표면 스타일. 주지 않으면 `darkTheme`에 따라 `SurfaceStyles.Liquid`나 `LiquidDark`를 쓴다. `KAdaptiveSurfaces.Clean`처럼 밝기 짝을 넘기면 `darkTheme`에 맞는 쪽을 쓴다(밝기 짝은 1.0.0-alpha08, 미공개) |
| `colors` | `KineticaColors(accent, onAccent, positive, destructive, onPositive, onDestructive)` |
| `textStyle` | 글꼴 관련 값(fontFamily 등)만 가져오고, 크기와 굵기, 줄 높이는 컴포넌트가 정한다 |
| `textScale` | 키트 글자 크기에 곱하는 배율. 기본값 1. 시스템 글꼴 크기 설정 위에 한 번 더 곱한다(1.0.0-alpha08, 미공개) |
| `indication` | 안쪽 `LocalIndication`. 기본값은 `KIndication()`이고, `null`이면 호스트 값을 그대로 둔다 |
| `design` | 컴포넌트 형태를 정하는 디자인 언어. [디자인 언어와 형태](#디자인-언어와-형태)에서 설명한다 |

`KineticaColors`의 `accent`는 버튼, 칩, 슬라이더, 진행 표시, 입력란 포커스, 달력 선택에 쓰인다. `positive`는 스위치와 밀어서 확인하기에,
`destructive`는 배지, 삭제 메뉴, 입력 오류에 쓰인다. `onPositive`와 `onDestructive`는 그 색으로 채운 버튼 위의 글자 색이다.

직접 만든 컴포넌트를 키트와 맞추려면 `KineticaTheme.surface`, `KineticaTheme.colors`, `KineticaTheme.textStyle`을 읽는다.
글자 크기는 `KineticaTheme.typography`의 단계를 쓴다. Material Typography 없이도 키트 컴포넌트와 같은 크기와 굵기가 된다.

| 단계 | 크기 | 쓰는 곳 |
| --- | --- | --- |
| `largeTitle` | 34sp, 제목 굵기 | 크게 접히는 제목 |
| `titleLarge` | 26sp | 큰 상단 바 제목 |
| `title` | 20sp | 다이얼로그, 시트, 빈 화면 제목 |
| `titleSmall` | 17sp | 접힌 상단 바 제목, 작은 판 제목 |
| `body` | 16sp | 목록 행 제목, 메뉴 항목, 입력란 |
| `bodySmall` | 15sp, 줄 높이 21sp | 다이얼로그와 빈 화면 본문 |
| `supporting` | 14sp, 줄 높이 19sp | 목록 보조 글, 툴팁, 스낵바 |
| `caption` | 13sp, 줄 높이 18sp | 묶음 아래 설명, 오류 글 |
| `captionSmall` | 12sp | 카드 머리말, 아이콘 아래 이름 |
| `micro` | 11sp | 탭 바 이름, 배지 |
| `labelLarge`, `label`, `labelSmall` | 18, 16, 14sp, 라벨 굵기 | 큰, 기본, 작은 버튼 글자 |

```kotlin
BasicText("내 프로젝트", style = KineticaTheme.typography.title.copy(color = KineticaTheme.surface.contentColor))
```

단계에는 `textStyle`의 글꼴과 디자인 언어의 `titleWeight`, `labelWeight`가 입혀 있고 색은 비어 있다. 표의 크기는 `textScale`을 곱하기 전 값이다.
`BasicText`로 직접 그리는 글자까지 배율을 맞추려면 `KineticaTheme.resolve(style)`에 넣는다. 키트 컴포넌트(`RollingText` 등)에 넘기는 스타일은 컴포넌트가 배율을 입히므로 그대로 넘긴다.

글자 체계는 이렇게 바꾼다.

| 바꿀 것 | 방법 |
| --- | --- |
| 글꼴 | `KineticaTheme(textStyle = TextStyle(fontFamily = brandFont))`. Material 앱이면 `MaterialTheme.typography.bodyLarge`를 그대로 넘겨도 글꼴만 가져온다 |
| 전체 크기 | `KineticaTheme(textScale = 1.1f)`. 버튼, 목록, 입력란, 시트처럼 글자를 그리는 컴포넌트 대부분이 따른다. 배지 숫자와 차트 눈금은 아직 따르지 않는다 |
| 단계마다 크기와 굵기 | 아직 지원하지 않는다. 단계는 읽기 전용이다 |

다음 판에서 할 일: 단계별 크기와 굵기를 테마로 덮어쓰는 `KineticaTypography` 생성 함수, 컴포넌트마다 고정 sp 대신 단계를 읽게 바꾸기, 배지 숫자와 차트 눈금처럼 직접 측정해 그리는 글자도 배율 따르기.

`Modifier.glass`의 기본 스타일은 `KineticaTheme.glassStyle`이고, 표면이 글래스가 아니면 표면 밝기에 맞춘 Liquid 스타일이다.

### Material 테마와 함께 쓰기

> 1.0.0-alpha08부터 들어간다(미공개).

Material 3 앱이면 색 체계(`ColorScheme`) 하나로 키트 색과 단색 표면을 만든다. 두 함수는 Material 3 타입을 받으므로 앱이 `androidx.compose.material3:material3`에 의존해야 하고, 키트 자체는 Material 3를 끌어오지 않는다.

| 함수 | 만드는 것 |
| --- | --- |
| `KineticaColors.from(colorScheme)` | `accent`/`onAccent` = `primary`/`onPrimary`, `destructive`/`onDestructive` = `error`/`onError`. `positive`는 Material 3에 없으므로 기본 초록이고 인자로 바꾼다 |
| `SurfaceStyles.material(colorScheme)` | 단색 표면. 카드는 `surfaceContainer`, 바탕은 `surface`, 글자는 `onSurface`, 보조 글자는 `onSurfaceVariant`, 트랙은 `surfaceContainerHighest`. 다크 색 체계를 넘기면 어두운 표면이 된다 |

Material 3의 색 짝은 밝은 테마와 다크 테마 모두 4.5:1을 넘으므로 채운 버튼이 색을 고치지 않고 그대로 칠한다. 직접 만든 색 체계라 짝이 4.5:1에 못 미치면 다른 색처럼 채운 면만 기준을 막 넘는 만큼 고친다(`LocalKineticaFillContrast`).

Android 12부터는 배경화면에서 뽑은 동적 색을 쓰고, 그 아래에서는 앱이 정한 기본 색을 쓴다.

```kotlin
val dark = isSystemInDarkTheme()
val context = LocalContext.current
val scheme = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    dark -> darkColorScheme(primary = Color(0xFF9ECAFF))
    else -> lightColorScheme(primary = Color(0xFF1565C0))
}
MaterialTheme(colorScheme = scheme) {
    KineticaTheme(
        darkTheme = dark,
        surface = SurfaceStyles.material(scheme),
        colors = KineticaColors.from(scheme),
        textStyle = MaterialTheme.typography.bodyLarge,
    ) { App() }
}
```

글래스 표면을 쓰려면 `surface`만 `KAdaptiveSurfaces.MaterialGlass`처럼 바꾸고 `colors`는 그대로 둔다. Kotlin에서 두 함수는 확장 함수라 `com.naury.kinetica.ui.from`, `com.naury.kinetica.ui.material`을 가져와야 한다(IDE가 자동으로 가져온다).

### 표면 스타일 `SurfaceStyle`

| 종류 | 그리는 방법 | 프리셋 |
| --- | --- | --- |
| `SurfaceStyle.Glass(style)` | 배경을 블러 처리해 비춘다. 블러 값은 `GlassStyle`이 정한다 | `SurfaceStyles.Liquid`, `LiquidDark`, `Acrylic`, `AcrylicDark`, `OneUiGlass`, `OneUiGlassDark`, `Vision`, `Frosted`, `Mica`, `MicaDark`, `MaterialGlass`, `MaterialGlassDark`, `HarmonyOs`, `Obsidian`, `Pastel`, 화면 폭 바 전용 `BarGlass`, `BarGlassDark` |
| `SurfaceStyle.Solid(color, contentColor, background, border, borderWidth, elevation, contentMuted, raised, sheen, borderEnd, shadowColor)` | 단색 표면. 테두리(`borderEnd`를 주면 위아래 두 색 그라디언트), 그림자(`shadowColor`로 색과 진하기), 위쪽 광택(`sheen`)을 줄 수 있다 | `SurfaceStyles.CleanLight`, `CleanDark`, `OneUi`, `OneUiDark`, `Material`, `MaterialDark`, `LiteGlass`, `LiteGlassDark` |
| `SurfaceStyle.Tonal(accent, dark, elevation)` | 강조색을 옅게 섞은 표면. 톤 표면끼리 겹쳐도 경계가 보이도록 옅은 강조색 테두리를 두른다 | `SurfaceStyles.Tonal`, `TonalDark`, `SurfaceStyles.tonal(색, dark)` |

단색과 톤 표면은 스스로 다크 모드를 따라가지 않는다. 다크 모드를 지원하는 앱은 밝은 판과 어두운 판을 짝지은 `KAdaptiveSurface`를 넘긴다(1.0.0-alpha08, 미공개).
`KineticaTheme(surface = KAdaptiveSurfaces.Clean)`이면 `darkTheme`에 따라 `CleanLight`나 `CleanDark`를 쓴다.
프리셋은 `Clean`, `OneUi`, `Material`, `LiteGlass`, `Tonal`, `Liquid`, `Acrylic`, `OneUiGlass`, `Mica`, `MaterialGlass`, `BarGlass`와 `KAdaptiveSurfaces.tonal(색)`이고,
직접 짝지을 때는 `KAdaptiveSurface(light, dark)`를 쓴다. 컴포넌트 하나나 `KineticaScaffold`에 줄 때는 `KAdaptiveSurfaces.Clean.current`처럼 지금 테마 밝기로 고른 값을 넘긴다.

```kotlin
// 컴포넌트 하나만 다른 표면으로
KSheet(open, onDismissRequest = { open = false }, surface = SurfaceStyles.tonal(Color(0xFF2E7D32))) { Text("배송 정보") }

// 직접 만든 요소도 같은 표면으로
Box(Modifier.kSurface(shape = RoundedCornerShape(20.dp)).padding(16.dp)) { Text("직접 만든 카드") }

// 프리셋에 없는 단색 표면
val paper = SurfaceStyle.Solid(
    color = Color.White, contentColor = Color(0xFF1B1E26), background = Color(0xFFF3F4F8),
    border = Color(0x14000000), borderWidth = 1.dp, elevation = 4.dp,
)
```

- 모든 컴포넌트는 `surface: SurfaceStyle = KineticaTheme.surface`를 받고, 표면은 `Modifier.kSurface(surface, shape)` 하나로 그린다. `kSurface`는 콘텐츠를 자르지 않으므로 터치 피드백까지 모양 안에 가두려면 `clip(shape)`을 이어 붙인다.
- 글자와 아이콘 색(`contentColor`, 컴포넌트 안에서는 `LocalKineticaContentColor`), 터치 피드백 색, 시스템 바 아이콘 밝기(`isDark`)는 표면 스타일에서 정해진다.
- `KineticaScaffold`는 단색과 톤 표면일 때 시스템 바 아이콘을 표면 밝기에 맞춘다(`systemBarIcons`). 글래스는 호스트 배경이 비치므로 아이콘을 호스트에 맡긴다.
- 다이얼로그와 바텀 시트는 `surface.forPopup()`을 쓴다. 글래스는 블러를 더 강하게, 색을 더 진하게 덮고, 단색과 톤은 그림자를 키운다. 어두운 단색은 판을 조금 밝혀 바탕과 구분한다.
- 다이얼로그나 시트 안에 놓인 표면(입력란, 칩)은 판과 같은 색으로 묻히지 않도록 판 위에 얹힌 옅은 한 겹으로 그린다.
- `SurfaceStyles.LiteGlass`와 `LiteGlassDark`는 블러 없는 가벼운 유리다. 반투명 채움, 위쪽 광택, 위아래 두 색 테두리, 그림자만으로 그려 배경을 기록하지 않으므로 API 26부터 같은 모양이고 그리기 비용이 단색과 같다([버전별 동작](platform-behavior.md)). 캔버스나 영상 위에 뜨는 되돌리기 묶음, 알약 버튼, 상단 바 버튼처럼 작은 요소에 쓴다. 밝은 캔버스 위에는 `LiteGlass`, 어두운 캔버스나 영상 위에는 `LiteGlassDark`를 쓴다. 직접 만들 때는 `SurfaceStyle.Solid`에 반투명 `color`와 `sheen`을 준다. `LiteGlass`의 테두리는 위쪽 흰색(알파 0.95)에서 아래쪽 옅은 검정(0.08)으로 바뀌어 흰 바탕 위에서도 아래 경계가 보이고, `LiteGlassDark`는 흰색 0.32에서 0.06으로 옅어진다.
- `SurfaceStyle.Solid`의 `borderEnd`를 주면 위 끝의 `border`에서 아래 끝의 `borderEnd`로 바뀌는 세로 그라디언트 테두리를 그린다. 기본값 `Color.Unspecified`면 전처럼 한 색이다. 디자인 언어의 깊이 표현이 `KDepth.Border`나 `KDepth.Offset`이면 디자인이 정한 한 색 테두리로 바뀐다.
- `shadowColor`는 그림자 색이고 알파가 진하기다. 기본값 `Color.Unspecified`면 검정을 밝은 표면은 0.10, 어두운 표면은 0.45로 쓴다. 반경은 `elevation`이 정하고, `forPopup()`으로 그림자를 키워도 같은 색과 진하기를 쓴다.

```kotlin
// 가벼운 유리를 조금 더 또렷하게
val pill = (SurfaceStyles.LiteGlass as SurfaceStyle.Solid).copy(shadowColor = Color.Black.copy(alpha = 0.18f))
```
- `SurfaceStyle.Solid`에 `contentMuted`(부제와 안내 글 같은 보조 글자색)와 `raised`(빈 트랙, 선택된 세그먼트, 작은 버튼 바탕처럼 한 단계 올라온 면의 색)를 주면 컴포넌트가 그 색을 그대로 쓴다. 주지 않으면 `contentColor`를 자리마다 알맞게 옅게 쓴다. 호스트 팔레트를 옮길 때 쓴다.

### 미리보기에서의 모습

> 1.0.0-alpha08부터 들어간다(미공개).

Android Studio 미리보기(`@Preview`, `LocalInspectionMode`가 true)는 배경 기록, RenderEffect 블러, AGSL 셰이더, 센서, 접힘 정보를 흉내 내지 못한다. 그래서 키트는 미리보기에서 다르게 그린다.

| 기기에서 | 미리보기에서 |
| --- | --- |
| 글래스가 배경을 블러로 비춘다(`KineticaScaffold`, `Modifier.glass`, `KGlassGroup`) | 배경을 기록하지 않고 `GlassStyle.fallback` 반투명 색으로 칠한다 |
| 렌즈, 물결, 메시 그라디언트, 흐림 글, 덩어리 합치기, 가장자리 블러가 셰이더나 블러를 쓴다 | 셰이더 없이 대체 모양으로 그린다. 가장자리 블러는 투명도로만 사라진다 |
| 반복 애니메이션이 돈다 | `isReducedMotion()`이 true라 첫 프레임에 멈춘다. `LocalKineticaReducedMotion`을 직접 주면 그 값을 따른다 |
| `motionTilt`, `holographic(useSensor = true)`가 기울기 센서를 받는다 | 센서를 등록하지 않는다 |
| 폴더블 접힘 정보를 읽는다(`rememberKWindowLayout`, `KListDetail`) | 평평한 화면으로 본다 |

미리보기 예는 저장소의 `kinetica-ui/src/debug/.../KineticaPreviews.kt`에 있다(debug 소스셋이라 배포 AAR에는 없다). 앱에서 미리보기를 만들 때도 화면을 `KineticaTheme`과 `KineticaScaffold`로 감싸면 기기와 같은 색과 모양이 나온다.

### 특정 이미지 위에 글래스 올리기

글래스는 기본으로 `KineticaScaffold`가 기록한 배경을 비춘다. 사진 한 장처럼 특정 요소를 비추려면 그 요소를 `glassBackdrop`으로 기록하고 글래스에 넘긴다.

```kotlin
val photo = rememberGlassBackdrop()
Box(Modifier.fillMaxWidth().height(240.dp)) {
    Image(painter, null, Modifier.fillMaxSize().glassBackdrop(photo), contentScale = ContentScale.Crop)
    KSurface(Modifier.align(Alignment.BottomCenter).padding(16.dp), surface = SurfaceStyles.Liquid, backdrop = photo) {
        Text("사진 위 글래스", Modifier.padding(16.dp))
    }
}
```

`GlassStyle`의 값은 `blur`, `saturation`, `brightness`, `tint`, `edgeLight`, `edgeWidth`, `shadow`, `grain`, `refraction`(API 33 이상에서 가장자리 굴절), `fallback`(블러를 쓸 수 없을 때 칠할 색), `onGlass`(글자 색)다.
`GlassStyles`에는 위 표의 글래스 프리셋과 함께, 색과 테두리 없이 블러만 주는 `Clear`가 있다(다이얼로그 뒤 배경을 흐릴 때 쓴다). 블러는 Android 12(API 31) 이상에서만 그려지고, 그 아래에서는 `fallback` 색을 칠한다. 버전마다 달라지는 모습은 [버전별 동작](platform-behavior.md)에 모아 두었다.

`KineticaScaffold` 콘텐츠 안의 글래스는 배경 블러를 한 번만 하고 함께 쓴다. 굴절도 화면에 있는 글래스 32개까지는 셰이더 하나가 한 번에 걸고, 그보다 많으면 넘친 글래스만 따로 건다. 그래서 움직이는 배경 위에 카드와 버튼이 많아도 배경이 바뀌는 프레임의 GPU 비용은 글래스 수와 거의 상관없다. 상단 바, 탭 바, 사진마다 따로 둔 `GlassBackdrop` 위 글래스는 비추는 대상이 달라 각자 블러를 건다.

### 글래스 효과

iOS 26의 Liquid Glass처럼 움직이는 유리 효과입니다. 셰이더를 쓰는 효과는 Android 13부터 보이고, 그 아래에서는 같은 자리에 단순한 반투명 판을 그립니다([버전별 동작](platform-behavior.md)).

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `Modifier.glassLens`, `KLensThumb` | 요소 위에 유리 방울 렌즈를 띄워 아래 트랙과 글자를 확대하고 가장자리를 굴절시킨다. 렌즈 크기 영역만 셰이더로 그리고, 진행이 0이면 아무것도 기록하지 않는다. 컨트롤에 붙일 때는 `KSlider`, `KSwitch`, `KSegmentedControl`, `KFloatingTabBar`의 `lens`를 쓴다 | `progress: () -> Float`, `center`, `size`, `zoom`, `refraction`, `tint` |
| `KGlassGroup`, `Modifier.glassId` | 그룹 안의 가까운 글래스 판끼리 액체처럼 녹아 붙고 멀어지면 갈라진다. 판은 8개(`MAX_GLASS_PLATES`)까지이고, 판이 움직일 때만 셰이더 값을 새로 올린다 | `style`, `melt`, `backdrop`, `glassId(id, cornerRadius)` |
| `Modifier.scrollEdgeBlur`, `KProgressiveBlur` | 스크롤 영역 끝에서 내용이 점점 흐려지며 사라지는 점진 블러. 띠만 절반 해상도로 3겹 블러하고, 더 스크롤할 수 없는 쪽은 흐리지 않는다. Android 12 아래에서는 투명도로만 사라진다([버전별 동작](platform-behavior.md)). 바 아래에 쓸 때는 `top`을 위쪽 패딩과 띠 높이의 합으로 준다 | `state`, `top`, `bottom`, `blur` |

### 치수 기준

| 항목 | 기준 |
| --- | --- |
| 터치 영역 | 44dp 이상, 목록 행과 탭은 48dp |
| 아이콘 버튼 | 지름 44dp, 아이콘 22dp |
| 글자 버튼 안 아이콘 | 20dp(Small 16dp, Large 22dp), 글자와 간격 8dp(Small 6dp). 아이콘 쪽 여백은 4dp 줄여 눈으로 보기에 가운데에 맞춘다 |
| 탭 바와 레일 아이콘 | 22~24dp, 이름과 간격 2~4dp |
| 안쪽 모서리 | 바깥 반지름에서 안쪽 여백을 뺀 값(최소 4dp). 예: 22dp 메뉴 안에 6dp 여백으로 놓인 항목은 16dp |

### 아이콘 `KIcons`

앱 화면에서 자주 쓰는 선 아이콘 69개를 `ImageVector`로 제공한다. 24 격자에 1.8 굵기 선으로 그렸고 기본 크기는 24dp다. 색은 쓰는 쪽의 글자 색이나 `tint`를 따르므로 `KIconButton`, `KButton`의 `icon`, `KListLeading.Icon`, `Icon`에 그대로 넘긴다. 방향이 있는 `ChevronBack`, `ChevronForward`, `ArrowBack`, `ArrowForward`, `Send`, `Undo`, `Redo`는 RTL에서 좌우가 뒤집힌다. 아이콘은 처음 읽을 때 한 번만 만든다. Material Icons를 함께 써도 된다.

| 묶음 | 아이콘 |
| --- | --- |
| 기본 동작 | `Home`, `Search`, `Settings`, `Plus`, `Minus`, `Close`, `Check`, `More`, `MoreVertical`, `Menu`, `Refresh`, `Filter` |
| 방향 | `ChevronBack`, `ChevronForward`, `ChevronUp`, `ChevronDown`, `ArrowBack`, `ArrowForward`, `ArrowUp`, `ArrowDown` |
| 편집과 공유 | `Share`, `Edit`, `Trash`, `Copy`, `Link`, `Download`, `Upload`, `Send`, `Bookmark`, `Heart`, `Star` |
| 상태 | `Eye`, `EyeOff`, `Lock`, `Bell`, `Info`, `Sun`, `Moon` |
| 소통 | `Mail`, `Message`, `Inbox`, `Archive`, `Call`, `CallEnd`, `Dialpad`, `Mic`, `MicOff`, `Video`, `VideoOff`, `Speaker` |
| 미디어와 일정 | `Camera`, `Image`, `File`, `Calendar`, `Clock`, `Location` |
| 사람과 쇼핑 | `Person`, `Users`, `Cart`, `Bag`, `Card`, `Grid`, `Chart` |

```kotlin
KIconButton(KIcons.Share, "공유", onClick = ::share)
KButton("장바구니에 담기", onClick = ::add, icon = KIcons.Cart)
```

이름과 아이콘 짝 목록은 `KIcons.all`에 있다. 아이콘 고르기 화면을 만들 때 쓴다.

## 베리언트와 톤

버튼, 아이콘 버튼, 칩, 카드, 누를 수 있는 `KSurface`는 모양(`variant: KVariant`)과 색 역할(`tone: KTone`)을 따로 고른다. 둘 다 표면 스타일과 독립이라 글래스 표면에서 `Outlined` 버튼을 쓰거나 단색 표면에서 `Glass` 카드를 써도 된다.

| `KVariant` | 모양 |
| --- | --- |
| `Filled` | 색 역할의 색으로 꽉 채운다. 그 위 글자와 대비가 4.5:1이 안 되면 채우는 색만 기준을 막 넘는 만큼 진하게 한다. 기본 강조색 #0A84FF는 #0975E2, 빨강은 #DF342A, 초록은 #24883D가 된다 |
| `Tonal` | 색 역할의 색을 옅게 깔고 글자를 그 색으로 쓴다 |
| `Outlined` | 배경 없이 테두리만 두른다 |
| `Text` | 배경과 테두리 없이 글자만 쓴다. 누르는 동안에만 옅은 배경이 보인다 |
| `Elevated` | 표면 스타일로 그리고 그림자를 키운다 |
| `Glass` | 표면 스타일 그대로 그린다. 글래스 표면이면 블러가 비치고 단색 표면이면 단색이다 |

`KTone`은 `Accent`(강조색), `Neutral`(표면 글자 색), `Destructive`(삭제처럼 되돌리기 어려운 동작), `Positive`(저장, 완료) 넷이고, 색은 `KineticaColors`에서 가져온다.
`Glass`와 `Elevated`는 표면 글자 색을 쓰고, `Destructive`와 `Positive`일 때만 그 색으로 글자를 칠한다.
배지, 칩, 세그먼트 선택처럼 흰 글자를 얹는 채운 면도 `Filled`와 같은 규칙으로 진하게 칠한다. 글자, 테두리, 옅은 칠에 쓰는 강조색은 바꾸지 않는다.

`Tonal`, `Outlined`, `Text`는 글자가 표면 위에 바로 놓인다. 이때 색 역할의 색과 바탕의 WCAG 대비가 4.5:1에 못 미치면 기준을 막 넘는 만큼만 고쳐 쓴다. 밝은 표면에서는 어둡게, 어두운 표면에서는 밝게 고친다. 글자 없는 아이콘 버튼과 FAB은 3:1을 기준으로 한다.
흰 표면 위 기본 강조색 `#0A84FF`(3.6:1)는 조금 짙은 파랑이 되고, 대비가 충분한 브랜드 색은 그대로 쓴다.

```kotlin
KButton("결제하기", onClick = ::pay)                                              // Filled + Accent
KButton("삭제", onClick = ::delete, variant = KVariant.Outlined, tone = KTone.Destructive)
KIconButton(Icons.Rounded.Share, "공유", onClick = ::share)                        // 기본값 Glass
KChipGroup(listOf("전체", "사진", "동영상"), filter, { filter = it }, variant = KVariant.Tonal)
KSurface(onClick = ::open, variant = KVariant.Elevated) { Text("열기", Modifier.padding(16.dp)) }
KButton("저장", onClick = { scope.launch { toast.show("저장했어요", tone = KTone.Positive) } }) // 글자 앞에 성공 아이콘
```

## 디자인 언어와 형태

표면 스타일이 색과 블러, 그림자를 정한다면 디자인 언어(`KineticaDesign`)는 컴포넌트의 형태를 정한다. 모서리 모양과 크기, 표면을 띄워 보이는 방식,
테두리 두께, 높이와 여백, 글자 굵기, 탭 인디케이터, 스위치와 슬라이더 손잡이 모양, 모션 성격이 함께 바뀐다. 두 값은 따로 고르므로
글래스 표면에 브루탈 형태를 얹거나 단색 표면에 One UI 형태를 쓸 수 있다.

```kotlin
KineticaTheme(surface = SurfaceStyles.CleanLight, design = KineticaDesigns.Material) { App() }

// 한 부분만 다른 형태로
KineticaTheme(design = KineticaDesigns.Brutal) { PromoBanner() }

// 프리셋을 고쳐 쓰기
val design = KineticaDesigns.Cupertino.copy(
    shapes = KineticaShapes(corner = KCornerStyle.Squircle, button = KShapeToken.Medium),
    indicator = KTabIndicator.Underline,
)
```

기본값은 `KineticaDesigns.Cupertino`이고, 디자인 언어가 생기기 전의 모양과 같다. 컴포넌트의 `shape`, `variant`, `thumb`, `indicator` 같은 파라미터에 값을 넘기면 그 값이 우선한다.

### 프리셋

| 프리셋 | 모서리 | 깊이 | 밀도 | 탭 인디케이터 | 목록 | 컨트롤 | 모션 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `Cupertino` | 캡슐 버튼과 칩, 24dp 카드, 32dp 시트 | 부드러운 그림자 | 보통 | 옅은 캡슐 | 판 하나, 글자 시작부터 구분선 | 캡슐 스위치, 가로 캡슐 손잡이 | 통통 튐 |
| `Material` | 캡슐 버튼, 8dp 칩, 12dp 카드, 4dp 입력란, 28dp 다이얼로그 | 평면(떠 있는 판만 그림자) | 보통 | 강조색 채움 | 행마다 따로 놓인 판, 2dp 틈 | 체크 스위치, 세로 막대 손잡이 | 빠르고 살짝 튐 |
| `OneUi` | 캡슐 버튼, 26dp 카드와 목록 판, 캡슐 입력란, 원 체크박스 | 평면 | 넉넉함 | 옅은 캡슐 | 판 하나 | 얇은 스위치, 원 손잡이 | 차분함 |
| `Fluent` | 4dp 버튼과 칩, 8dp 카드와 다이얼로그 | 테두리 | 조밀함 | 밑줄 | 판 하나, 끝에서 끝까지 구분선 | 테두리 스위치, 링 손잡이 | 빠름 |
| `Brutal` | 각진 모서리(아바타와 라디오만 원) | 글자 색 테두리와 단단한 오프셋 그림자 | 보통 | 강조색 채움 | 판 하나, 끝에서 끝까지 구분선 | 각진 스위치, 정사각형 손잡이 | 빠름 |
| `Soft` | 스쿼클, 12dp 버튼, 8dp 칩, 32dp 카드, 40dp 시트 | 부드러운 그림자 | 넉넉함 | 밝은 칸이 미끄러지는 트랙 | 구분선 없는 판 | 캡슐 스위치, 원 손잡이 | 차분함 |

`KineticaDesigns.all`은 이름과 프리셋 목록이라 고르기 화면에 그대로 늘어놓을 수 있다.

### 모양 토큰 `KineticaShapes`

모서리 체계(`corner`), 크기 단계(`extraSmall`, `small`, `medium`, `large`, `extraLarge`, `huge`), 컴포넌트 역할마다 쓸 단계(`KShapeToken`)를 담는다.
역할은 `button`, `chip`, `card`, `sheet`, `dialog`, `field`, `search`, `menu`, `toast`, `tabBar`, `indicator`, `listSection`, `avatar`, `checkbox`, `radio`, `badge`, `image`가 있다.

| `KCornerStyle` | 모양 |
| --- | --- |
| `Round` | 원호 모서리 |
| `Squircle` | 직선에서 서서히 휘는 연속 곡률 모서리. `KSquircleShape`로 직접 쓸 수도 있다 |
| `Cut` | 비스듬히 잘라 낸 모서리 |
| `Square` | 각진 모서리. 반지름을 무시한다 |

`KShapeSize.Full`은 짧은 변의 절반이라 버튼과 칩은 캡슐, 정사각형은 원이 된다. 역할 하나만 다른 모서리 모양을 쓰려면 `KShapeToken(KShapeSize.Full, KCornerStyle.Round)`처럼 준다.
직접 만든 컴포넌트는 `KineticaTheme.shapes.shape(KineticaTheme.shapes.card)`로 같은 모양을 얻고, 안쪽 요소는 `shapes.inner(token, inset)`으로 동심원 반지름을 맞춘다.

### 깊이, 밀도, 글자, 모션

- `KDepth.Shadow`는 표면 스타일 그대로 그림자를 그린다. `Border`는 그림자 대신 `borderWidth` 두께의 옅은 테두리를 두르고, `Flat`은 색 차이로만 구분한다. 둘 다 다이얼로그와 시트처럼 떠 있는 판에는 그림자를 남긴다. 글래스는 팝업도 같은 그림자를 쓰므로 그림자를 없애지 않고 줄인다.
- `KDepth.Offset`은 글자 색 테두리와 오른쪽 아래(RTL이면 왼쪽 아래)로 비낀 단단한 그림자를 그린다. `Filled`와 `Tonal` 버튼도 같은 테두리와 그림자를 둘러 카드와 형태가 맞는다.
- `KDensity`는 버튼, 칩, 입력란, 세그먼트, 탭 바, 목록 행의 높이와 카드, 다이얼로그, 시트의 안쪽 여백을 바꾼다. `Compact`는 데스크톱 앱처럼 촘촘한 화면에 쓰고, 이때 버튼 높이가 44dp 밑으로 내려가므로 주변 터치 여백을 둔다.
- `labelWeight`는 버튼, 칩, 탭 이름의 굵기이고, `titleWeight`는 다이얼로그와 앱 바 제목의 굵기다. 제목 굵기는 컴포넌트마다 다르므로, `titleWeight`가 기본값 Bold와 다른 만큼 각 제목의 굵기를 옮긴다.
- `KineticaMotion`은 인디케이터 이동, 스위치 손잡이, 다이얼로그 열림, 버튼 눌림 깊이에 쓰는 스프링이다. `Bouncy`면 컴포넌트마다 맞춰 둔 값을 그대로 쓴다. '애니메이션 삭제' 설정이면 어느 성격이든 바로 바뀐다.

### 컨트롤과 인디케이터

- `KineticaControls.switch`는 `KSwitch`와 스위치 행의 기본 모양이다. `KSwitchVariant`에는 `Capsule`, `Check`, `Slim`과 함께 `Outline`(테두리 트랙), `Block`(각진 트랙과 손잡이)이 있다. `KListTrailing.Switch`의 기본값 `Capsule`은 디자인 언어의 스위치를 따른다.
- `KineticaControls.sliderThumb`는 `KSlider`와 `KRangeSlider`의 손잡이 모양으로, `Pill`, `Circle`, `Bar`, `Ring`, `Square`가 있다. `Bar`는 손잡이 양옆을 비운 두꺼운 트랙을, `Square`는 테두리 두른 각진 트랙을 함께 그린다.
- 체크박스 상자는 `shapes.checkbox`를, 라디오 테두리는 `shapes.radio`를 따른다. `KCheckboxShape.Square`를 고르면 디자인 언어가 정한 상자 모양을 쓴다.
- `indicator`는 `KTopTabs`, `KTabBar`, `KFloatingTabBar`, `KSegmentedControl`의 선택 표시로, `KTabIndicator.Pill`, `Underline`, `Segmented`, `Filled`가 있다. 밑줄 모양에서는 고른 탭 글자를 강조색으로, 채움 모양에서는 강조색 위 글자 색으로 쓴다.
- `listSeparator`는 `KListSection`과 `kListSection` 행 사이를 나누는 방식이다(`Inset`, `Full`, `None`, `Gap`).

## 터치 피드백

키트의 누를 수 있는 요소는 사각 리플 대신 `KIndication`을 쓴다. 요소 모양으로 잘린 옅은 오버레이가 덮였다가 사라지고, 빠르게 탭해도 110ms는 보인다.
키보드 포커스와 마우스 호버도 옅게 표시한다. '애니메이션 삭제' 설정이 켜져 있으면 페이드 없이 바로 켜고 끈다.
오버레이 색을 주지 않으면 `LocalKineticaContentColor`를 보고 고른다. 밝은 표면처럼 글자가 어두우면 어두운 오버레이를, 어두운 표면이나 강조색 버튼처럼 글자가 밝으면 흰 오버레이를 쓴다.

`KineticaTheme`과 `KineticaScaffold`는 `LocalIndication`에 `KIndication()`을 넣는다. 그래서 그 안에서 호스트가 쓴 일반 `Modifier.clickable`도 회색 사각 리플 대신 이 표시가 나온다.
호스트 리플을 그대로 쓰려면 `KineticaTheme(indication = null)`을 넘긴다. 그 안의 `KineticaScaffold`도 테마를 따라 호스트 값을 둔다.
`KIndication()`은 모양을 모르면 요소의 사각 영역 전체를 칠한다. 모양을 넘기지 않은 `clickable`이나 `selectable`은 둥근 요소라도 사각 오버레이가 보이므로, `kClickable(shape)`처럼 모양을 함께 넘기거나 `indication = null`로 호스트 값을 둔다.

```kotlin
val shape = RoundedCornerShape(16.dp)
// 모양을 알려 주면 모서리 밖은 칠하지 않는다
Row(Modifier.clip(shape).kClickable(shape, onClickLabel = "열기") { open() }.padding(16.dp)) { Text("설정") }
Box(Modifier.size(48.dp).clickable(interactionSource = null, indication = KIndication(CircleShape)) { open() })

// 길게 누르기, 선택, 토글
Box(Modifier.kCombinedClickable(shape, onLongClick = ::showMenu) { open() })
Box(Modifier.kSelectable(selected = tab == 0, shape = CircleShape, role = Role.Tab) { tab = 0 })
Box(Modifier.kToggleable(checked, shape, role = Role.Checkbox) { checked = it })
```

- `KIndication(shape, color, pressedAlpha, pressedScale)`: `pressedAlpha` 기본값은 0.1이다. `pressedScale`은 수정자 체인에서 표시보다 뒤에 그려지는 내용만 줄이므로, 배경까지 함께 줄이려면 `Modifier.indication`을 배경보다 앞에 둔다.
- 카드처럼 통째로 눌리는 요소는 `KSurface(onClick = …, shape = …)`나 `KCard(onClick = …)`를 쓰면 모양에 맞는 터치 피드백이 붙는다.
- Material 3 컴포넌트와 함께 쓸 때 주의할 점은 [Material 3와 함께](#material-3와-함께)에 있다.

## 버튼, 입력, 선택

### 버튼

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KButton` | 누르면 젤리처럼 눌린다. `loading`이면 폭을 유지한 채 링이 돌고, `success`가 되면 원으로 줄며 체크 표시가 그려진다 | `variant`, `tone`, `size`(`Small`, `Medium`, `Large`), `icon`, `trailingIcon`, `loading`, `success`, `fullWidth`, `enabled` |
| `KIconButton` | 아이콘만 있는 버튼. 기본 지름 44dp 원 안에 22dp 아이콘을 그린다. 아이콘 대신 직접 그린 내용을 받는 `content` 슬롯 오버로드도 있다 | `contentDescription`, `variant`, `tone`, `size`(`KIconButtonSizes.Small` 36dp, `Medium` 44dp, `Large` 56dp), `shape`, `checked` |
| `KLabeledIconButton` | 아이콘이 위, 이름이 아래인 작은 동작 버튼. 편집기 하단 도구 줄처럼 동작 여럿을 나란히 놓는다. 바탕 없이 눌림 표시만 덮이고, TalkBack은 이름을 읽는다. `ImageVector`와 `Painter` 아이콘을 받는다 | `tint`(항목마다 색), `enabled`, `iconSize`, `shape`, `checked` |
| `KIconToggleButton` | 켜질 때 색이 가운데에서 퍼지고 아이콘이 `checkedIcon`으로 바뀐다. `ImageVector`와 `Painter` 아이콘을 받는다 | `checked`, `onCheckedChange`, `checkedIcon` |
| `KShapeMorphButton` | 누르는 동안 원이 둥근 사각형이나 쿠키 모양으로 이어서 바뀌는 아이콘 버튼 | `icon`, `contentDescription`, `onClick`, `shape`, `pressedShape`, `tone`, `size` |
| `KShapeToggle` | 켜면 색과 모양이 함께 바뀌는 토글. 모양은 `KMorphShape`(Circle, Square, Cookie4, Cookie6, Cookie9, Clover, Flower, `squircle()`, `cookie()`) | `checked`, `onCheckedChange`, `icon`, `checkedIcon`, `uncheckedShape`, `checkedShape` |
| `KFab`, `KExtendedFab` | 떠 있는 주 동작 버튼. 확장형에 `expanded = rememberFabExpanded(listState)`를 넘기면 목록을 내릴 때 아이콘만 남기고 접힌다 | `KFab`의 `size`(`KFabSize.Small`, `Regular`, `Large`), `KExtendedFab`의 `expanded` |
| `KSplitButton` | 주 동작과 꺾쇠 버튼을 붙인 분할 버튼. 꺾쇠를 누르면 `onMenuClick`이 불리고, `menuExpanded`면 꺾쇠 버튼이 원으로 바뀐다. 메뉴는 호출한 쪽이 띄운다 | `onMenuClick`, `menuExpanded` |
| `KButtonGroup`, `KToggleGroup` | 가로 버튼 묶음. 누르고 있는 칸이 넓어지고 양옆 칸이 비켜 주며, 묶음 전체 폭은 그대로다. `KToggleGroup`은 칸을 골라 켠다 | `style`(`KGroupStyle.Connected`, `Separated`), `KToggleGroup`의 `selection`(`KGroupSelection.Single`, `Multiple`) |
| `KBlobButton` | 누른 자리가 오목하게 들어갔다가 출렁이며 돌아오는 액체 버튼 | `color`, `contentColor` |

```kotlin
KButton("장바구니에 담기", onClick = ::add, loading = adding, success = added, fullWidth = true, size = KButtonSize.Large)
KIconToggleButton(liked, { liked = it }, Icons.Rounded.Heart, "좋아요", checkedIcon = Icons.Rounded.HeartFilled)
KExtendedFab("새 글", Icons.Rounded.Add, onClick = ::newPost, expanded = rememberFabExpanded(listState))
KToggleGroup(listOf(KGroupItem("일"), KGroupItem("주"), KGroupItem("월")), setOf(period), { period = it.first() }, Modifier.fillMaxWidth())
KLabeledIconButton(KIcons.Trash, "삭제", onClick = ::delete, tint = KineticaTheme.colors.destructive)
```

1.0.0-alpha08부터(미공개) `KIconButton`과 `KLabeledIconButton`은 `checked: Boolean?`를 받는다. null이 아니면 TalkBack이 켜고 끄는 버튼으로 읽어 '선택됨'이나 '선택 안 됨'을 붙이고, 누르면 다음 상태를 정하지 않고 그대로 `onClick`을 부른다. 모양은 바꾸지 않으므로 켜진 상태는 `tint`, `contentColor`, 아이콘으로 호스트가 보여 준다. 켜질 때 색이 차오르는 모양까지 원하면 `KIconToggleButton`을 쓴다. `KIconToggleButton`에는 `painterResource`로 읽은 drawable을 받는 `Painter` 오버로드가 생겼다.

`content` 슬롯 오버로드는 모양이 바뀌는 재생 아이콘처럼 직접 그리는 아이콘에 쓴다. 지름, 터치 영역, 눌림 표시, `checked` 규칙은 아이콘 버전과 같고 아이콘 색은 `LocalKineticaContentColor`로 받는다. 안쪽 내용은 TalkBack에 내보내지 않으므로 이름은 `contentDescription`으로 준다. 지름의 절반 크기로 그리면 다른 아이콘 버튼과 크기가 맞는다.

```kotlin
KIconButton(if (muted) KIcons.MicOff else KIcons.Mic, "음소거", onClick = { muted = !muted }, checked = muted)
KIconButton(if (playing) "일시 정지" else "재생", onClick = { playing = !playing }, size = 48.dp) {
    PlayPauseIcon(playing, Modifier.size(24.dp))
}
```

'애니메이션 삭제' 설정에서는 성공 표시, 토글 채우기, 선택 카드 체크, 확장 FAB 접기가 바로 끝나고 버튼 묶음은 비켜 주지 않는다.

### 선택 컨트롤

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KSwitch` | 기본 모양 `KSwitchVariant.Capsule`은 누르는 동안 손잡이가 늘어나고 출렁이며 넘어간다. `Check`는 켜지면 손잡이가 커지며 체크가 그려지고, `Slim`은 얇은 트랙에 테두리 두른 손잡이다. RTL에서는 켜진 손잡이가 왼쪽에 간다. `lens = true`면 누르는 동안 손잡이가 유리 렌즈로 부푼다 | `variant`, `accent`(주지 않으면 `Capsule`은 `positive`, 나머지는 `accent` 색). `onCheckedChange`가 `null`이면 표시만 한다 |
| `KCheckbox`, `KTriStateCheckbox` | 켜지면 상자가 튀듯 차오르고 체크 표시가 획 순서대로 그려진다. 미정 상태는 가로 막대다 | `shape`(`KCheckboxShape.Square`, `Circle`), 콜백이 `null`이면 표시만 |
| `KSelectionBadge` | 사진 썸네일 구석에 놓는 원형 선택 표시. `order`를 주면 고른 순서 번호를, `selected` 오버로드는 체크를 그린다. 흰 테두리와 옅은 어두운 테두리를 함께 그려 밝은 사진과 어두운 사진 위 모두에서 보이고, 고를 때 튀며 차오른다(움직임 줄이기면 바로). TalkBack은 '선택됨, 3번째'처럼 읽는다 | `order`(null이나 0 이하면 고르지 않음), `onClick`(주면 48dp 체크박스), `size`, `tone` |
| `KRadio`, `KRadioGroup` | 선택되면 가운데 점이 살짝 튀며 커진다. 묶음은 행 전체를 누를 수 있고 TalkBack이 한 묶음으로 읽는다 | `options`, `selectedIndex` |
| `KSegmentedControl` | 선택한 칸의 인디케이터가 늘어났다 줄어들며 이동한다. `KSegment`로 아이콘 칸을 만든다. `selected: Set<Int>`를 받는 오버로드는 여러 칸을 함께 켜고, 켠 칸에는 체크 표시가 밀려 들어온다. `lens = true`면 선택 인디케이터를 잡아 끌 수 있고, 끄는 동안 유리 렌즈가 되며 떼면 가까운 칸을 고른다 | `tone`(`Neutral`은 옅은 표면 글자 색, 나머지는 그 색으로 채움), `role`(기본 `Role.RadioButton`, 탭처럼 쓰면 `Role.Tab`), `maxLines`(기본 2), `sizing`(`KSegmentSizing.Proportional`이면 이름 길이에 비례), `requireSelection` |
| `KFilterChip`, `KInputChip`, `KAssistChip`, `KSuggestionChip` | 필터 칩은 켜면 체크가 그려지고, 입력 칩은 아바타와 지우기 버튼이 있다. 동작 칩은 앞 아이콘을 강조색으로, 제안 칩은 글자만 쓴다 | `variant`, `tone`, `leadingIcon` |
| `KToggleChip` | 기능 하나를 켜고 끄는 글자 칩. 스캐너의 '자동 촬영', '손전등'처럼 아이콘 없이 이름만 둔다. 체크 표시가 없는 대신 켜지면 `tone` 색으로 꽉 차고, 켜고 꺼도 칩 폭은 그대로다. 여러 값 가운데 고르는 필터에는 `KFilterChip`을 쓴다 | `checked`, `onCheckedChange`, `variant`, `tone`, `colors` |
| `KChipRow`, `KChipGroup` | `KChipRow`는 칩을 한 줄에 놓고 가로로 스크롤한다. `KChipGroup`은 이름 목록으로 필터 칩 묶음을 만든다. 고르면 체크가 그려지며 폭이 부드럽게 늘어난다 | `selection`(`KChipSelection.Single`, `Multiple`), `wrap`(`false`면 한 줄), `variant`(`Glass`, `Tonal`, `Outlined`), `colors`(`KChipColors`로 선택과 미선택 칩 색을 직접 지정), `scrollState`와 `fadeEdges`(한 줄일 때 스크롤 상태와 끝 흐림), `minTouchTarget`(칩마다 높이 48dp 이상), `shadowRoom`(한 줄일 때 그림자가 잘리지 않게 위아래에 6dp씩 두는 여유. 그림자 없는 칩이나 `minTouchTarget`과 함께 쓸 때 `false`로 끄면 줄 높이가 칩 높이와 같다. 줄을 넘기는 묶음에는 이 여유가 없다) |
| `KSlider` | 잡으면 트랙이 굵어지고 손잡이가 투명하게 커진다. 끝을 넘어 끌면 고무줄처럼 늘어났다가 튕겨 돌아온다. 가로로 움직여야 드래그로 보므로 세로 목록 스크롤을 막지 않는다. 방향키와 TalkBack으로도 조절한다. `snap = KSliderSnap(기준값, 거리)`를 주면 손으로 끈 값이 거리 안에서 기준값에 붙고 붙는 순간 햅틱이 한 번 난다. 두 번 탭하거나 TalkBack의 '초기화' 동작을 고르면 `resetValue`(없으면 스냅 기준값)로 돌아간다. `label`은 TalkBack 이름이고, `stateDescription`을 주면 퍼센트 대신 그 글자를 읽는다. 범위가 비었거나 유한하지 않으면 예외 없이 흐리게 그리고 입력을 받지 않는다. `lens = true`면 잡는 동안 손잡이가 아래 트랙을 확대하는 유리 렌즈로 부푼다. 쉬는 동안 원래 손잡이 모양을 두려면 `lensKeepsThumb = true` | `valueRange`, `steps`, `enabled`, `onValueChangeFinished`, `accent`, `snap`, `resetValue`, `valueBadge`와 `badgePosition`(`AboveThumb`, `End`, `Top`은 트랙 위 한 줄에 시작 쪽 `label`과 끝 쪽 배지), `inactiveTrackColor`, `excludeSystemGestures`(가장자리 뒤로 가기와 겹치지 않게), `rubberBand`(`false`면 끝에서 늘어나지 않음), `label`, `stateDescription`, `minHeight`(기본 44dp), `trackThickness`(기본 6dp), `labelTextStyle`(`Top` 줄 이름 글자, 기본 16sp SemiBold 위에 덮어씀), `labelSpacing`(`Top` 줄과 트랙 사이, 기본 4dp) |
| `KRangeSlider` | 손잡이 두 개짜리 범위 슬라이더. 잡으면 값 말풍선이 뜬다. `minRange`를 주면 두 손잡이가 그 간격보다 가까워지지 않는다. TalkBack은 손잡이마다 따로 읽고, `resetValue`를 주면 두 번 탭이나 '초기화' 동작으로 그 구간에 돌아간다. 배지, 이름 줄, 렌즈 손잡이는 `KSlider`와 같은 이름의 인자로 켠다 | `valueRange`, `steps`, `valueLabel`, `minRange`, `startLabel`, `endLabel`(손잡이 이름, 없으면 `label`을 '최솟값', '최댓값' 앞에 붙임), `label`, `resetValue`(범위 밖 끝은 가까운 끝으로 맞춤), `valueBadge`와 `badgePosition`(`AboveThumb`은 두 손잡이 가운데 위), `inactiveTrackColor`, `excludeSystemGestures`, `labelTextStyle`, `labelSpacing`, `lens`, `lensKeepsThumb` |
| `KDialSlider` | 사진 앱 보정처럼 가운데 기준선은 고정되고 눈금이 손가락을 따라 움직인다. 기준값부터 현재 값까지 강조색으로 칠하고, 세게 밀면 관성으로 미끄러진다. 눈금마다 톱니 햅틱이 나고, 기준값 근처에서 놓으면 붙고, 두 번 탭하면 기준값으로 돌아간다. `onValueChangeFinished`는 미끄러짐까지 끝난 뒤 한 번 불린다. 범위가 비었거나 유한하지 않거나 기준값이 범위 밖이면 예외 없이 흐리게 그리고 입력을 받지 않는다 | `label`, `resetValue`, `spacing`(값 1당 눈금 간격), `tickEvery`, `majorEvery`, `snapThreshold`, `formatValue`, `changedThreshold`(기준값에서 이만큼 벗어나야 강조색, 반올림해 보여 주면 0.5), `valueTextStyle`, `coerceResetValue`(`true`면 범위 밖 기준값을 가까운 끝값으로 맞춰 막지 않음) |
| `KCircularSlider` | 원형 트랙 위 손잡이 하나로 값을 고른다. 가운데에 큰 값을 두고, 눈금을 넘을 때 햅틱이 나며 끝에서 넘어가지 않는다. 방향키와 TalkBack으로도 조절한다. 시계 방향 고정이라 RTL에서도 뒤집지 않는다 | `value`, `onValueChange`, `label`, `valueRange`, `step`, `ticks`, `startAngle`, `sweepAngle`, `trackColors`(위치별 트랙 색, 색상환), `thumbShowsValueColor`, `content` |
| `KCircularRangeSlider` | 손잡이 둘로 시작과 끝을 고르는 원형 범위. 자정을 넘는 수면 시간도 고르고, 두 손잡이 사이 원호를 끌면 함께 옮겨 간다. TalkBack은 손잡이마다 따로 읽는다 | `start`, `end`, `onValueChange`, `startLabel`, `endLabel`, `step`, `ticks`, `startIcon`, `endIcon` |
| `KStepper` | −/+ 캡슐. 숫자가 굴러가며 바뀌고, 길게 누르면 점점 빨라진다. 끝에 닿으면 그쪽 버튼이 흐려진다 | `range`, `step` |
| `KQuantityStepper` | 쇼핑 수량. `KQuantityStyle.Outlined`(테두리 칸)와 `Collapsible`(0이면 + 하나만, 1에서 빼기가 휴지통) | `style`, `range` |
| `KRating` | 별점. `onRatingChange`가 `null`이면 표시만 | `max`, `allowHalf` |
| `KSlideToConfirm` | 손잡이를 끝까지 밀어야 확정되는 버튼(결제, 잠금 해제) | `onConfirm`, `confirmed` 또는 `rememberKSlideToConfirmState()` |

```kotlin
KSwitch(wifi, { wifi = it })
KSegmentedControl(listOf("지도", "위성"), mode, { mode = it })
KChipRow(contentPadding = PaddingValues(horizontal = 20.dp), fadeEdges = true) {
    tags.forEach { tag -> KFilterChip(tag, tag in picked, { on -> picked = if (on) picked + tag else picked - tag }) }
}
KSlider(volume, { volume = it }, Modifier.fillMaxWidth())
KSlider(
    exposure, { exposure = it }, valueRange = -1f..1f, label = "노출", stateDescription = { "%+.1f".format(it) },
    valueBadge = { Text("%+.1f".format(it)) }, badgePosition = KSliderBadgePosition.Top, minHeight = 48.dp,
)
KRangeSlider(price, { price = it }, valueRange = 0f..100f)
KRangeSlider(price, { price = it }, valueRange = 0f..100f, steps = 19, minRange = 10f)
KToggleChip("손전등", torch, { torch = it })
KDialSlider(exposure, { exposure = it }, label = "노출", onValueChangeFinished = ::commitExposure)
KQuantityStepper(count, { count = it }, style = KQuantityStyle.Collapsible)
```

1.0.0-alpha08부터(미공개) `KRangeSlider`의 `minRange`와 `KToggleChip`이 들어간다. `minRange`는 `valueRange`와 같은 값 단위이고 끌기, 탭, 키보드, TalkBack 값 설정 모두 이 간격에서 멈춘다. `steps`가 있으면 눈금 칸 수로 올림하므로 눈금 간격이 5일 때 7을 주면 10으로 본다. 범위 전체보다 크면 범위 전체로 줄어 두 손잡이가 양 끝에 고정되고, 음수나 NaN이면 `IllegalArgumentException`을 던진다. 움직인 손잡이가 범위 끝에 막혀 물러날 수 없으면 반대쪽 손잡이를 민다.

같은 판에서 `KRangeSlider`가 `KSlider`의 옵션을 같은 이름으로 받는다. `valueBadge`는 지금 구간을 받아 늘 보이고, 배지가 있거나 `lens`를 켜면 잡을 때 뜨는 말풍선은 그리지 않는다. `resetValue`는 범위, 눈금, `minRange`에 맞춘 뒤 쓰고, 끝이 NaN이나 무한대면 초기화가 없다.

```kotlin
KRangeSlider(
    hours, { hours = it }, valueRange = 0f..24f, steps = 23, minRange = 1f,
    label = "근무 시간", startLabel = "근무 시작", endLabel = "근무 끝", resetValue = 9f..18f,
    valueBadge = { Text("${it.start.roundToInt()}시부터 ${it.endInclusive.roundToInt()}시까지") },
    badgePosition = KSliderBadgePosition.Top, excludeSystemGestures = true, lens = true,
)
```

`KToggleChip`은 보이는 칩 높이는 다른 칩과 같고 누르는 영역은 가로세로 48dp 이상이며, TalkBack은 스위치로 읽는다.

### 글자 입력

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KTextField` | 포커스되면 라벨이 위로 떠오르고 강조색 테두리가 부드럽게 나타난다. 글자가 있으면 지우기 버튼이 나온다. 오류가 생기면 테두리가 빨개지며 한 번 흔들린다. 키보드가 올라오면 아래 문구까지 보이도록 스크롤한다 | `label`, `error`, `placeholder`, `supportingText`, `leadingIcon`, `trailingIcon`, `variant`, `prefix`, `suffix`, `maxLength`, `minLines`, `keyboardOptions` |
| `KTextArea` | 여러 줄 입력란. 최소 줄 수만큼 높이를 잡고 최대 줄 수까지 자란다 | `minLines`, `maxLines`, `maxLength`, `isError` |
| `KSearchBar` | 누르면 끝쪽에서 "취소" 버튼이 밀려 들어오고, 글자가 있으면 지우기 버튼이 나온다. 포커스를 받으면 강조색 테두리와 옅은 링이 나타난다 | `onSearch`, `showCancel` |
| `KSelect` | 입력란 모양의 선택 상자. 상자 폭과 같은 목록이 펼쳐지고 고른 항목에 체크가 붙는다. TalkBack은 고른 값을 상태로 읽는다 | `options`, `selectedIndex` |
| `KAutocomplete` | 글자를 치면 제안이 뜬다. 초점과 키보드는 입력란에 남고, 아래 방향키와 Enter로 고르며 Esc로 닫는다. 입력과 같은 부분은 굵게 보인다 | `suggestions`, `onSuggestionSelect` |
| `KCodeInput` | 한 칸에 한 자리씩 받는 인증번호, PIN 입력란. 붙여 넣기와 SMS 자동 채우기를 받고, `error`가 켜지면 칸이 빨개지며 흔들린다 | `length`, `mask`, `error`, `onComplete`, `imeAction` |
| `KTagInput` | 쉼표나 완료 키로 칩을 만든다. 같은 태그는 다시 넣지 않고 그 칩을 흔든다. 빈 입력란에서 지우기를 두 번 누르면 마지막 칩이 지워진다. 추천 목록은 아래 내용을 밀어내지 않고 겹쳐 뜨며, 아래 공간이 모자라면 입력란 위로 뜬다 | `suggestions`, `imeAction`, `keyboardActions`, `fieldModifier` |
| `KPasswordField` | 눈 아이콘으로 보이거나 숨긴다. 강도 막대가 약함, 보통, 강함 색으로 차오르고 조건 체크리스트를 보여 줄 수 있다. 강도만 필요하면 `passwordStrength(password)` | `showStrength`, `showChecklist`, `imeAction`, `fieldModifier` |
| `KAmountInput` | 키패드로만 입력하는 금액 입력. 통화 형식(천 단위, 기호 위치, 소수 자릿수)을 따르고 빠른 금액 칩(`KAmountPreset`)을 둔다. 값은 숫자 문자열이고 `KAmountDefaults.toBigDecimal`로 바꾼다 | `currency`, `presets`, `maxDigits` |
| `KKeypad`, `KPinDots` | 숫자 키패드(`KKeypadMode.Pin`, `Numeric`, `Decimal`, `Phone`)와 PIN 자리 점. 지우기 키를 길게 누르면 `onClear`가 불리고, PIN 모드 아래 줄 시작 칸은 생체 인증 버튼 자리(`extraKey`)다. `Phone`은 `*`, `0`, `#` 줄 아래 가운데에 통화 버튼 자리(`extraKey`)를 두고, 0을 길게 누르면 `+`를 넘긴다 | `mode`, `onClear`, `extraKey` |
| `KColorPicker` | 색조 고리, 채도와 명도 사각형, 투명도 슬라이더, HEX 입력란, 최근 색과 프리셋 칩이 있는 색 선택기. 색 바퀴는 최대 320dp다. 키보드로는 Tab으로 고리, 사각형, 슬라이더를 오가며 방향키로 조절한다 | `presets`, `showAlpha`, `showHexInput` |
| `KSignaturePad` | 속도에 따라 굵기가 바뀌는 서명란. 되돌리기와 지우기 버튼이 있고 `state.toImageBitmap()`이나 `state.toSvg()`로 내보낸다 | `state = rememberSignaturePadState()`, `inkColor`, `showControls` |

`KTextFieldVariant`는 `Surface`(기본, 표면 상자), `Outlined`(떠오른 라벨이 위 테두리에 걸치고 그 자리 테두리가 끊김), `Filled`(옅은 바탕과 아래 선), `Underline`(아래 선만),
`Inline`(라벨은 왼쪽에 고정되고 값은 오른쪽 정렬, 목록 섹션 행 안에 넣는다)이다. 접두와 접미 글자는 라벨이 떠오를 때 나타나고, `maxLength`를 주면 넘는 입력을 자르고 아래 끝에 글자 수를 보여 준다.

`KPasswordField`와 `KTagInput`의 `modifier`는 입력란과 칩, 강도 막대를 감싼 바깥 묶음에 붙는다. `testTag`나 `focusRequester`처럼 입력란 자체에 걸어야 하는 것은 `fieldModifier`로 준다.
`KCodeInput`은 `modifier`가 곧 입력란이다. `KTagInput`은 입력 중인 글자가 있으면 동작 키로 칩을 만들고, 빈 입력란에서 누르면 `keyboardActions`로 넘기므로 `imeAction = ImeAction.Next`로 두면 다음 입력란으로 갈 수 있다.

```kotlin
KTextField(email, { email = it }, "이메일", error = emailError, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
KTextField(price, { price = it }, "가격", variant = KTextFieldVariant.Outlined, prefix = "₩", maxLength = 10)
KPasswordField(password, { password = it }, "비밀번호", showChecklist = true)
KCodeInput(code, { code = it }, onComplete = ::verify)
KAmountInput(amount, { amount = it }, Currency.getInstance("KRW"), label = "보낼 금액")
```

1.0.0-alpha08부터(미공개) `KTextField`와 `KTextArea`의 `label`은 생략할 수 있고 `isError`가 생겼다. 두 입력란의 규칙은 같다. `label`을 주지 않으면 라벨 없이 `placeholder`가 이름이 되는 입력란이다. 안내 글은 비어 있는 동안 포커스와 상관없이 보이고, 글자는 입력란 세로 가운데에 놓이며, TalkBack은 글을 쓴 뒤에도 안내 글을 이름으로 읽는다. `label`과 `placeholder`가 모두 없으면 `IllegalArgumentException`을 던진다. 오류 문구를 화면 다른 곳에 따로 보여 준다면 `error` 대신 `isError = true`만 준다. 테두리와 라벨이 빨개지고 흔들리지만 아래 문구는 없고, TalkBack은 오류를 일반 문구('입력 오류')로 읽는다. `error`가 있으면 `isError`와 상관없이 오류 상태다.

```kotlin
KTextField(layerName, { layerName = it }, placeholder = "레이어 이름", isError = duplicated)
```

`KSearchBar`, `KSearchView`, `KTagInput`, `KChatInput`은 TalkBack이 읽을 입력란 이름을 편집 노드의 contentDescription이 아니라 입력란 안 글자로 내보낸다. 비어 있을 때는 안내 글로 보이고, 글을 쓰기 시작하면 투명하게 남아 TalkBack이 계속 이름으로 읽는다.
그래서 UI 테스트에서 이 입력란을 contentDescription으로 찾으면 안 된다. `hasSetTextAction()`이나 글자로 찾는다.

통화 화면처럼 자주 다시 그려지는 화면에서는 `KTextField`, `KTextArea`, `KChatInput`의 `TextFieldState` 오버로드를 쓴다. String 방식은 값이 늦게 돌아오면 입력 중인 글자를 잃을 수 있다. `TextFieldState` 쪽에서는 `maxLength`가 붙여 넣은 글의 넘치는 끝부분만 버리고, 호스트가 넘긴 `inputTransformation` 뒤에 이어서 적용된다.

```kotlin
val draft = rememberTextFieldState()
KChatInput(draft, onSend = { send(draft.text.toString()); draft.clearText() }, maxLength = 500, showCounter = true)
```

### 폼 검증

> 1.0.0-alpha08부터 들어간다(미공개).

`rememberKFormState`는 필드를 이름으로 등록하고 규칙을 붙이는 입력 검증 상태다. 값과 오류는 기존 입력란의 `value`, `onValueChange`, `error`에 그대로 넘기고,
`Modifier.kFormField(form, name)`을 붙여 포커스를 따라가게 한다. 입력 컴포넌트의 시그니처는 바뀌지 않는다.

```kotlin
val form = rememberKFormState {
    field("email", KFormRules.required(), KFormRules.email(), async = KFormAsyncRule { value, _ -> api.emailTaken(value)?.let { "이미 가입한 이메일입니다" } })
    field("password", KFormRules.required(), KFormRules.minLength(8), saveValue = false)
    field("confirm", KFormRules.sameAs("password"), saveValue = false)
}
KTextField(form["email"], { form["email"] = it }, "이메일", Modifier.kFormField(form, "email"), error = form.errorOf("email"))
KPasswordField(form["password"], { form["password"] = it }, "비밀번호", Modifier.kFormField(form, "password"), error = form.errorOf("password"))
KFormErrorSummary(form)
KButton("가입", onClick = { form.submit { values -> signUp(values) } }, loading = form.isSubmitting)
```

| 규칙 | 검사하는 것 |
| --- | --- |
| `KFormRules.required()` | 비었거나 공백뿐인 값 |
| `minLength(n)`, `maxLength(n)` | 글자 수. 이모지 하나를 한 글자로 센다 |
| `pattern(regex)` | 값 전체가 정규식과 맞는지 |
| `email()` | `이름@도메인.최상위` 꼴인지. 앞뒤 공백은 자르고 본다 |
| `numberRange(min, max)` | 숫자로 읽히는지와 범위. 기기 언어의 천 단위 구분 기호를 읽는다 |
| `sameAs(otherField)` | 다른 필드와 같은 값인지 |
| `phone()` | 그 나라 번호 길이에 맞는 전화번호인지. 국제 형식이 아니면 기기 지역 번호로 읽는다 |
| `check(message) { … }`, `KFormRule { value, context -> … }` | 직접 만든 검사. `context.valueOf(name)`으로 다른 필드를 읽는다 |
| `KFormAsyncRule { value, context -> … }` | 서버 확인처럼 오래 걸리는 검사. 동기 규칙을 모두 통과한 값만 묻는다 |

- 오류는 사용자가 그 입력란을 처음 떠난 뒤부터 입력할 때마다 바뀌어 보이고, `submit`이나 `validate`를 부른 뒤에는 모든 필드에 보인다. 처음 입력하는 동안에는 빨간 글이 나오지 않는다.
- `required`를 뺀 규칙은 빈 값을 통과시키므로 선택 입력란에도 붙인다. 여러 규칙에 걸리면 앞에 둔 규칙의 문구 하나만 보인다.
- 비동기 규칙은 입력이 멈추고 `asyncDelayMillis`(기본 400ms)가 지나면 부르고, 그 사이 값이 바뀌면 취소한다. 검사하는 동안 `isValidating(name)`이 true다. 제출할 때 아직 묻지 않은 값이면 그 자리에서 묻고 끝날 때까지 기다리고, 기다리는 동안 값을 고치면 고친 값으로 다시 묻는다. 빈 값은 묻지 않으므로 비어 있는 선택 입력란이 제출을 막지 않는다. 규칙이 예외를 던지면 제출을 막지 않는다.
- `submit`은 검사가 실패하면 등록 순서로 첫 오류 칸을 화면에 보이게 스크롤하고 포커스를 옮긴다. 그 칸의 오류 문구는 TalkBack이 바로 읽고, `KFormErrorSummary`를 두었으면 '확인할 항목 N개'를 한 번 더 알린다. 검사하는 동안 다시 눌러도 한 번만 넘긴다.
- 값, 떠남 여부, 제출 횟수, 저장한 값의 비동기 검사 결과는 화면 회전과 프로세스 종료 뒤에도 되살려 서버에 다시 묻지 않는다. `reset()`은 진행 중인 검사와 제출도 취소한다. 비밀번호처럼 기기에 남기면 안 되는 값은 `saveValue = false`로 둔다.
- 기본 문구는 기기 언어의 문자열 리소스다. 규칙마다 `message`로 바꾸거나, 폼 전체는 `rememberKFormState(messages = KFormDefaults.messages { required = "…" })`로 바꾼다. 뷰 모델처럼 구성 밖에서는 `KFormDefaults.messages(context)`로 만든다.
- `KPasswordField`, `KTagInput`처럼 `fieldModifier`가 따로 있는 컴포넌트는 `kFormField`를 바깥 묶음인 `modifier`에 붙여야 오류 문구까지 보이게 스크롤한다. `KCodeInput`은 `error`가 Boolean이라 `error = form.errorOf("code") != null`로 넘기고, 키패드로 받는 `KAmountInput`처럼 포커스가 없는 입력은 값을 고른 뒤 `form.markTouched(name)`을 부른다.

### 전화번호 입력

> 1.0.0-alpha08부터 들어간다(미공개).

`KPhoneInput`은 국가 선택이 붙은 전화번호 입력란이다. 앞쪽의 국기와 국가 번호를 누르면 국가 이름, 영어 이름, 지역 코드, 국가 번호로 검색하는 시트가 열린다.
값은 `KPhoneNumber`(국가와 국내 번호 숫자)이고, `e164`로 `+821012345678` 같은 값을 얻는다. 처음 국가는 `KPhoneNumber.empty()`가 기기 지역으로 정한다.

```kotlin
var phone by rememberSaveable(stateSaver = KPhoneNumber.Saver) { mutableStateOf(KPhoneNumber.empty()) }
KPhoneInput(phone, { phone = it; form["phone"] = it.e164 }, Modifier.kFormField(form, "phone"), error = form.errorOf("phone"))
```

- 주요 국가 50곳 가까이는 그 나라 자리 묶음으로 보인다(한국 `010-1234-5678`, 미국 `(415) 555-0100`, 영국 `07700 900123`). 나머지 나라는 숫자를 묶지 않는다. 값에는 숫자만 들어간다.
- 한국처럼 국내 접두 0을 붙여 쓰는 나라는 0을 친 그대로 보이고 `e164`에서는 뺀다. 미국에서 맨 앞에 1을 치면 `1 (415) …`처럼 띄워 보인다.
- `+82 10-1234-5678`처럼 `+`가 든 글을 붙여 넣거나 자동 채우기로 받으면 국가 번호를 읽어 국가도 바꾼다. 빈 입력란에 `+82`처럼 직접 쳐도 국가 번호를 다 친 순간 국가가 바뀌고, 숫자 뒤에 친 `+`는 무시한다. 코드에서는 `KPhoneNumber.parse(text, defaultCountry)`로 같은 해석을 쓴다(`00`으로 시작하는 국제 형식도 읽는다).
- 아랍-인도 숫자(`٠`~`٩`, `۰`~`۹`) 키보드로 친 숫자도 `0`~`9`로 받고, 번호와 국가 번호는 RTL 화면에서도 왼쪽에서 오른쪽으로 보인다.
- `isPossible`은 자릿수만 본다. 실제로 개통된 번호인지, 휴대폰인지는 알 수 없다. 번호 표는 라이브러리 안에 들어 있고 libphonenumber를 쓰지 않는다.
- 국가 이름은 `java.util.Locale`의 표시 이름이라 기기 언어를 따른다. `countries`로 시트에 보일 국가를 줄일 수 있다.

### 날짜와 시간

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KWheelPicker` | iOS 휠 피커. 원통에 붙은 것처럼 위아래 항목이 기울고, 항목을 지날 때마다 가볍게 진동하며 가운데에 맞춰 멈춘다 | `items`, `cyclic`, `visibleCount` |
| `KDatePicker`, `KTimePicker` | 휠로 만든 날짜, 시간 선택기. 연월일 순서와 오전, 오후 위치는 언어를 따른다 | `range`, `is24Hour` |
| `KCalendar` | 월 달력. 좌우로 넘기고, 하루(`KCalendarSelection.Single`)나 기간(`Range`)을 고르며, 날짜 아래에 일정 점을 찍는다 | `rememberKCalendarState(initialMonth, range)`, `events`, `colors` |
| `KWeekStrip` | 한 주를 한 줄로 보이고 좌우로 넘기는 주간 달력 띠. 일정 점은 3개까지 | `events`, `range` |
| `KDateRangeDialog`, `KTimeRangeDialog` | 빠른 선택(`KRangePresets.dates()`, `times()`)이 있는 기간, 시간 범위 다이얼로그. 적용을 눌러야 결과를 넘기고, 시간 범위가 밤을 넘기면 안내한다 | `presets`, `onConfirm` |

```kotlin
var selection by remember { mutableStateOf<KCalendarSelection>(KCalendarSelection.Range()) }
KCalendar(rememberKCalendarState(), selection, onSelectionChange = { selection = it })
KDatePicker(birthday, { birthday = it })
KDateRangeDialog(picking, { picking = false }, start, end, onConfirm = { s, e -> start = s; end = e })
```

### XML 화면 안에서 끌기

XML 화면의 `NestedScrollView`, `ViewPager2`, `RecyclerView` 안에 `ComposeView`로 넣어도 색상 고리와 사각형, 서명란은 끄는 동안 바깥 View가 터치를 가로채지 않는다.
투명도 슬라이더, `BeforeAfterSlider`, `FlipCard`는 자기 방향(가로 슬라이더는 가로)으로 끌 때만 붙잡고, 반대 방향으로 끌기 시작하면 바깥 스크롤에 넘긴다.

## 목록과 카드

### 목록 행과 섹션

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KListItem` | 1~3줄 목록 행. 끝쪽이 스위치, 체크박스, 라디오면 행 전체가 그 컨트롤 하나가 된다. `KListTrailing.Value`는 `color`로 글자 색을 바꿀 수 있다 | `supporting`, `overline`, `leading`(`KListLeading.Icon`, drawable 같은 `Painter`를 받는 `PainterIcon`, `Avatar`, `Thumbnail`, `Custom`), `trailing`(`KListTrailing.Value`, `Switch`, `Checkbox`, `Radio`, `Disclosure`, `Custom`), `onClick` |
| `KListSection` | 행 묶음. `InsetGrouped`는 표면 하나에 행을 담아 첫 행 위와 끝 행 아래만 둥글게 하고 터치 피드백도 그 모서리로 자른다. `Plain`은 표면 없이 놓는다. 행 사이 구분선은 행 글자가 시작하는 곳부터 긋는다 | `header`, `footer`, `style` |
| `LazyListScope.kListSection` | 행이 많을 때 `LazyColumn` 안에서 쓰는 섹션. 머리글, 행, 꼬리글이 각각 지연 항목이 된다 | `items`, `key`, `sectionKey` |
| `KSwitchRow`, `KCheckboxRow`, `KRadioRow`, `KValueRow`, `KDisclosureRow` | 설정 화면 행 프리셋. `KListItem` 위에 얹은 것이라 섹션 안에서 구분선과 모서리가 맞는다 | `subtitle`, `leading` |
| `KDivider`, `KVerticalDivider` | 기본 두께는 화면 픽셀 하나다 | `startInset`, `endInset` |
| `SwipeActionsRow` | 행을 밀면 뒤에서 동작 버튼(`SwipeAction`)이 드러나고, 끝까지 밀면 첫 동작이 바로 실행된다. `removesRow`면 행이 줄어들며 사라진다 | `endActions`, `startActions`, `fullSwipe`, `state = rememberSwipeActionsState(rememberSwipeActionsGroup())`(한 번에 한 행만 열기), `shape`(둥근 카드 행이면 같은 모양) |
| `ReorderableItem`, `Modifier.reorderable` | `LazyColumn`이나 `LazyRow`에서 길게 누르면 항목이 떠오르고 끌어서 순서를 바꾼다. 다른 항목은 비켜 주고 가장자리에서는 자동으로 스크롤한다. 세로 목록은 TalkBack의 '위로 이동', '아래로 이동' 동작과 Alt+위/아래로, 가로 목록은 '앞으로 옮기기', '뒤로 옮기기' 동작과 Alt+왼쪽/오른쪽으로 옮긴다 | `rememberReorderableListState(listState, onMove)`나 `rememberReorderableListState(listState, onMoveFinished, onMove)`, `key`, `enabled`, `contentActions`, `Modifier.kReorderableActions` |
| `KExpandable`, `KExpandableGroup` | 아코디언. 화살표가 돌고 내용 높이가 용수철로 펼쳐진다. 그룹은 `singleOpen`이면 한 번에 하나만 펼친다 | `rememberKExpandableGroupState(singleOpen)` |

```kotlin
KListSection(header = "연결", footer = "비행기 모드를 켜면 모든 무선 연결이 끊깁니다.") {
    item { KSwitchRow("비행기 모드", airplane, { airplane = it }, leading = KListLeading.Icon(Icons.Rounded.Plane, container = Color(0xFFFF9500))) }
    item { KDisclosureRow("Wi-Fi", onClick = ::openWifi, value = "Home") }
}

LazyColumn {
    kListSection(mails, key = { it.id }, header = "받은편지함") { mail ->
        SwipeActionsRow(endActions = listOf(SwipeAction("삭제", Color(0xFFFF3B30), removesRow = true) { delete(mail) })) {
            KListItem(mail.from, supporting = mail.subject, onClick = { open(mail) })
        }
    }
}

val reorder = rememberReorderableListState(listState) { from, to -> todos = todos.toMutableList().apply { add(to, removeAt(from)) } }
LazyColumn(state = listState) {
    items(todos, key = { it }) { todo -> ReorderableItem(reorder, key = todo) { dragging -> KListItem(todo) } }
}
```

1.0.0-alpha08부터(미공개) 같은 상태와 항목을 `LazyRow`에도 쓴다. 방향은 `listState`의 배치 방향으로 정하므로 따로 넘길 것이 없고, `reverseLayout`을 켠 목록은 지원하지 않는다. 가로 목록의 앞과 뒤는 읽는 순서를 따르므로 RTL에서는 '앞으로 옮기기'와 Alt+왼쪽이 항목을 오른쪽으로 옮긴다.

```kotlin
val rowState = rememberLazyListState()
val reorderRow = rememberReorderableListState(rowState) { from, to -> layers = layers.toMutableList().apply { add(to, removeAt(from)) } }
LazyRow(state = rowState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    items(layers, key = { it }) { layer -> ReorderableItem(reorderRow, key = layer) { KCard { Text(layer) } } }
}
```

같은 판에서 순서 편집을 켜고 끄는 `enabled`와 다 옮긴 뒤 한 번 받는 `onMoveFinished`가 들어간다. `enabled = false`인 항목은 끌 수 없고 TalkBack 이동 동작과 Alt+방향키도 없으며, 다른 항목도 그 항목과 자리를 바꾸지 않는다. `onMoveFinished`는 옮긴 항목의 key, 처음과 마지막 위치(`onMove`와 같은 목록 위치), 옮긴 방법 `KReorderSource`(`Drag`, `Accessibility`, `Keyboard`)를 받는다. 끌기는 손을 떼거나 취소될 때 한 번 부르고 자리를 한 번도 바꾸지 않았으면 부르지 않으며, TalkBack 동작과 Alt+방향키는 한 칸마다 부른다. 그래서 끌기 하나를 실행 취소 한 단계로 묶을 수 있다. `onMove`는 전처럼 자리를 바꿀 때마다 불린다.

항목을 눌러 고르는 목록이면 TalkBack이 고르기와 옮기기를 한 노드에서 알려 주도록 `contentActions = true`로 바깥 상자의 동작을 끄고, 안쪽의 선택이나 클릭 노드에 `Modifier.kReorderableActions`를 건다. 그 노드에 다른 사용자 지정 동작이 있으면 `extraActions`로 함께 넘긴다. 한 노드에 따로 두 번 달면 뒤의 것만 남기 때문이다. 이동 동작이 앞에 오고 합친 목록은 `KAccessibilityActions.MAX_PER_NODE`(32)개까지만 쓴다. Alt+방향키는 그대로 바깥 상자가 받는다.

```kotlin
val reorderPhotos = rememberReorderableListState(
    rowState,
    onMoveFinished = { _, from, to, _ -> if (from != to) undo.commit() },
) { from, to -> photos = photos.toMutableList().apply { add(to, removeAt(from)) } }
LazyRow(state = rowState) {
    items(photos, key = { it }) { photo ->
        ReorderableItem(reorderPhotos, photo, enabled = editing, contentActions = true) {
            KCard(
                Modifier
                    .selectable(photo == picked, onClick = { picked = photo })
                    .kReorderableActions(reorderPhotos, photo, enabled = editing, extraActions = listOf(deleteAction(photo))),
            ) { Text(photo) }
        }
    }
}
```

`kListSection`은 행마다 표면을 따로 그리되 이어지는 위아래 가장자리를 잘라 `KListSection`과 같은 모양을 만든다. 행 사이가 붙어야 하므로 그 `LazyColumn`에는 `verticalArrangement` 간격을 주지 않는다. `Arrangement.spacedBy(12.dp)`처럼 간격을 주면 행마다 표면이 끊겨 사이로 바탕이 비친다. 섹션 사이나 다른 카드 사이 여백이 필요하면 그 자리에 `item { Spacer(Modifier.height(12.dp)) }`를 넣는다.

```kotlin
LazyColumn(contentPadding = PaddingValues(16.dp)) { // verticalArrangement 간격은 주지 않는다
    item { SummaryCard() }
    item { Spacer(Modifier.height(16.dp)) }
    kListSection(mails, key = { it.id }, header = "받은편지함") { mail -> KListItem(mail.from) }
}
```

`KListSection`은 안의 행을 한꺼번에 구성하므로 행이 수십 개를 넘으면 `kListSection`을 쓴다.

### 카드

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KSurface` | 표면 하나. `onClick`을 주면 카드처럼 눌리고, 안쪽 글자 색은 `LocalKineticaContentColor`로 받는다 | `shape`, `variant`, `tone`, `backdrop` |
| `KCard` | `Glass`(기본), `Elevated`, `Filled`, `Tonal`, `Outlined`, `Text` 카드. `Filled`에 `KTone.Accent`를 주면 강조색으로 채운 판이 된다 | `onClick`, `variant`, `tone`, `contentPadding` |
| `KStackedCards` | 지갑 앱처럼 겹쳐 쌓였다가 누르면 펼쳐지고, 한 장을 고르면 그 카드만 앞으로 나오고 나머지는 아래로 접힌다. 뒤로 가기로 선택을 푼다 | `count`, `state = rememberKStackedCardsState()`, `cardHeight`, `peek`, `stackGap`, `maxStacked`, `content(index)` |
| `KScratchCard` | 긁어서 아래 내용을 드러내는 카드. 긁은 비율이 `threshold`를 넘으면 나머지가 사라지며 다 열린다. 카드 위에서는 어느 방향으로 끌어도 긁히므로 목록을 스크롤하려면 카드 밖을 끈다. TalkBack에서는 동작 하나로 바로 연다 | `state = rememberKScratchCardState()`, `threshold`, `brushSize`, `coverColor`, `coverBrush`, `cover`, `onRevealed` |
| `KSelectableCard` | 요금제, 배송 방법처럼 큰 선택지. 고르면 테두리가 굵어지고 위 끝 모서리에 체크 원이 튀어나온다. 하나만 고르면 `role = Role.RadioButton` | `selected`, `onSelectedChange`, `role` |
| `KMediaCard` | 사진 위 글자 카드. 아래쪽 스크림으로 흰 글자의 대비를 확보한다 | `image`, `title`, `subtitle`, `eyebrow`, `aspectRatio` |
| `KHorizontalCard` | 썸네일과 글자를 가로로 놓은 카드. 썸네일 모서리는 카드와 동심원으로 깎는다 | `thumbnail`, `trailing` |
| `KCarousel`, `KPageIndicator` | 옆 카드가 살짝 보이고 멀어질수록 작아지며 기우는 캐러셀. 점 인디케이터는 넘기는 동안 액체처럼 늘어난다 | `peek`, `pageSpacing`, `maxVisible` |
| `SwipeCardStack` | 틴더식 카드 더미. 끌면 기울며 따라오고 던지면 날아간다. `state.undo()`로 되돌린다 | `onSwipe`, `directions`, `overlay` |

```kotlin
KCard(onClick = ::openPlan, variant = KVariant.Elevated) { Text("이번 달 요약") }
KSelectableCard(plan == "yearly", { plan = "yearly" }, role = Role.RadioButton) { Text("연간 결제") }
val pager = rememberPagerState { 5 }
KCarousel(5, Modifier.height(180.dp), state = pager) { page -> KCard { Text("배너 $page") } }
KPageIndicator(pager)
```

### 아바타와 배지

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KAvatar` | 사람 한 명의 아바타. 데이터는 `KAvatarData(name, color, image)` 값으로 넘긴다 | `size`(`KAvatarSize`, 5단계), `shape`, `status`(`KAvatarStatus.Online` 등) |
| `AvatarStack` | 겹친 아바타와 "+N" | `max`, `size` |
| `Modifier.kBadge` | 다른 요소의 오른쪽 위(RTL이면 왼쪽 위)에 겹치는 배지. 숫자가 바뀌면 톡 튀고, 99를 넘으면 `99+` | `count`, `dot`, `max` |
| `KBadge` | 줄 안에 놓는 배지. `KBadge(count)`는 숫자, `KBadge("NEW")`는 글자 배지다 | `tone`, `variant` |
| `KStatusBadge` | 상태 배지 | `status`(`KStatus`), `dot` |

```kotlin
KAvatar(KAvatarData("민지"), size = KAvatarSize.Large, status = KAvatarStatus.Online)
AvatarStack(listOf(KAvatarData("민지"), KAvatarData("준호"), KAvatarData("서연")), max = 3)
KIconButton(Icons.Rounded.Bell, "알림", onClick = ::openInbox, modifier = Modifier.kBadge(unread))
KStatusBadge("배송 중", KStatus.Info)
```

### 목록 끝 자동 불러오기

> 1.0.0-alpha08부터 들어간다(미공개).

`rememberKLoadMoreState`는 `LazyColumn`, `LazyVerticalGrid`, `LazyVerticalStaggeredGrid`의 끝에서 `threshold`개 이하가 남으면 다음 쪽을 부른다. 목록 끝에는 `kLoadMoreFooter(state)`를 둔다.

```kotlin
val list = rememberLazyListState()
val more = rememberKLoadMoreState(list, threshold = 5) {
    val page = repository.next()
    items += page.items
    page.hasMore
}
LazyColumn(state = list) {
    items(items, key = { it.id }) { ItemRow(it) }
    kLoadMoreFooter(more, loading = { KSkeletonListItem() })
}
```

- `onLoadMore`는 다음 쪽을 목록에 더하고 더 있으면 true, 끝이면 false를 돌려준다. 예외를 던지면 바닥글에 '다시 시도' 버튼이 나오고, 누르기 전에는 다시 부르지 않는다.
- 한 번에 하나만 부른다. 스크롤이 끝을 여러 번 건드려도, `loadMore()`를 여러 번 불러도 겹치지 않는다.
- 불러온 뒤에도 화면이 덜 차면 찰 때까지 이어서 부른다. 그래서 빈 목록으로 시작해 첫 쪽도 이것으로 받을 수 있다. 끝 판단은 새 항목이 배치된 뒤에 하므로 같은 쪽을 두 번 부르지 않는다.
- 바닥글은 불러오는 중에 `KLoadingIndicator` 점 세 개를, 실패하면 안내와 다시 시도 버튼을, 끝이면 '모두 불러왔습니다'를 보인다. `loading`으로 스켈레톤을 넣고, `showEnd = false`나 `endText`로 끝 문구를 바꾼다. 격자에서는 한 줄을 모두 차지한다.
- 당겨서 새로 고침으로 처음부터 다시 받을 때는 목록을 비운 뒤 `state.reset()`을 부른다. 끝 상태와 실패 상태가 풀리고, 비어 있으면 첫 쪽을 다시 부른다.

## 내비게이션과 앱 바

### 앱 바와 탭

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KTopAppBar` | 상단 앱 바. `rememberKTopAppBarState(listState)`(격자는 `LazyGridState`, `LazyStaggeredGridState`, 그 밖은 `ScrollState`)를 넘기면 맨 위에서는 배경이 없다가 콘텐츠가 바 아래로 지나갈 때 배경과 경계선이 나타난다. 높이가 고정이라 콘텐츠 패딩이 바뀌지 않는다. `Medium`은 26sp 제목이 스크롤하면 접힌다. 제목 자리에 컴포저블을 받는 오버로드가 있고, 눌러서 목록을 펴는 제목은 `KTopAppBarDropdownTitle`로 만든다 | `variant`(`Small`, `CenterAligned`, `Medium`), `state`, `onBack`, `actions`, `title` 슬롯 |
| `KLargeTitleBar` | One UI와 iOS 스타일의 34sp 큰 제목. 목록을 스크롤하면 큰 제목이 줄어들며 위 바의 작은 제목으로 바뀌고, 접힌 바의 배경은 아래로 옅어진다. 목록에 `Modifier.nestedScroll(state.connection)`을 붙인다. `bottom`에 넣은 탭이나 검색창은 큰 제목과 함께 올라가 작은 바 밑에 붙는다 | `rememberKLargeTitleState()`, `bottom`, `contentMaxWidth` |
| `KBottomAppBar` | 화면 아래 도구 막대 | `actions`, `floatingActionButton` |
| `KFloatingToolbar` | 떠 있는 캡슐 도구 막대. `rememberKFloatingToolbarState()`의 `connection`을 목록에 붙이면 아래로 스크롤할 때 접히고 위로 스크롤하면 펼쳐진다. FAB는 캡슐 옆에 남는다 | `expanded`, `floatingActionButton` |
| `KTabBar` | 화면 아래에 떠 있는 탭 바. 선택한 탭의 인디케이터가 늘어났다 줄어들며 액체처럼 이동한다 | `tabs: List<KTab>`, `selectedIndex` |
| `KFloatingTabBar` | 목록에 `state.nestedScrollConnection`을 붙이면 아래로 스크롤할 때 선택한 탭 아이콘만 남은 캡슐로 줄어든다. `accessory`는 펼친 동안 탭 바 위에 붙어 있다가 접히면 캡슐 옆으로 내려온다. `lens = true`면 인디케이터를 손가락으로 끌어 옮기고, 끄는 동안 렌즈가 되며 떼면 가까운 탭에 붙는다 | `state = rememberKFloatingTabBarState()`, `accessory` |
| `KTopTabs` | 페이저를 넘기는 동안 인디케이터가 손가락을 따라 늘어났다 줄어드는 상단 탭 | `pagerState`, `indicator`(`KTabIndicator.Pill`, `Underline`, `Segmented`), `scrollable` |
| `KTab` | 탭 하나. 배지는 `KTabBar`와 `KFloatingTabBar`에서는 아이콘 모서리에, 아이콘 없는 탭과 `KTopTabs`에서는 이름 옆에 붙는다 | `label`, `icon`, `badge`, `dot` |

```kotlin
val bar = rememberKTopAppBarState(listState)
KTopAppBar("사진", state = bar, onBack = ::finish, actions = { KIconButton(Icons.Rounded.Share, "공유", onClick = ::share) })
KTopAppBar(title = { KTopAppBarDropdownTitle(album.name, expanded = picking, onClick = { picking = !picking }, onClickLabel = "앨범 고르기") })

val title = rememberKLargeTitleState()
Column {
    KLargeTitleBar(title, "설정", bottom = { KSearchBar(query, { query = it }, onSearch = {}) })
    LazyColumn(Modifier.nestedScroll(title.connection)) { items(40) { KListItem("항목 $it") } }
}

val pages = rememberPagerState { 3 }
KTopTabs(listOf(KTab("추천"), KTab("인기"), KTab("새 글", badge = 3)), pages, indicator = KTabIndicator.Underline)
```

`KLargeTitleBar`는 iOS와 One UI 화면처럼 큰 제목이 필요한 목록 화면에, `KTopAppBar`는 상세 화면이나 편집 화면에 쓴다.

`KTopAppBar`의 제목 슬롯은 TalkBack에서 제목(heading)으로 읽힌다. 슬롯 안에서 `clickable`처럼 의미를 묶는 노드를 만들면 그 노드에 `semantics { heading() }`을 함께 붙인다(`KTopAppBarDropdownTitle`은 이미 그렇게 한다). 슬롯은 `KTopAppBarTitleScope.textStyle`로 그 자리의 글자 모양을 받고, `Medium`에서는 큰 제목 줄과 위 줄에 한 번씩 그려지되 접힘 70%를 기준으로 한쪽만 놓이고 TalkBack에 남는다.

### 화면 이동

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `PushNavigation` | 화면 스택. 기본은 iOS식 push 전환이라 새 화면이 옆에서 들어오고 아래 화면은 조금 물러나며 어두워진다. `transition`으로 [화면 이동 전환](#화면-이동-전환)을 고른다. 왼쪽 가장자리에서 끌거나 예측 뒤로 가기 제스처를 하면 손가락을 따라 전환이 되감긴다 | `stack`, `onBack`, `swipeBack`, `transition`, `paneTitle` |
| `KExpandHost` + `Modifier.expandSource` | App Store 투데이 탭처럼 카드가 제자리에서 화면 가득 커지며 상세 화면이 된다. 배경은 흐려지고, 상세를 아래로 끌거나 예측 뒤로 가기 제스처를 하면 작아지면서 둥글어지며, 놓으면 원래 카드 위치로 돌아간다. `transform`으로 목록 행이나 플로팅 버튼에서 여는 모습을 고른다 | `rememberKExpandState()`, `state.expand(key)`, `cornerRadius`(기본은 디자인 언어의 card 모서리), `transform` |
| `KDrawer` | 가장자리에서 끌어 여는 서랍. `KDrawerMode.Push`(기본)는 뒤 화면을 밀어내며 작아지고 둥글어지게 하고, `Modal`은 뒤 화면을 그 자리에서 어둡게 덮는다 | `drawerContent`, `state = rememberKDrawerState()`, `mode` |
| `KSearchView` | 누르면 캡슐이 커져 검색 화면이 된다. 좁은 창은 화면 전체, 600dp 이상은 캡슐 자리에서 펼쳐지는 판(최대 720dp)이다. 비어 있으면 최근 검색, 글자가 있으면 제안을 보여 준다. 제안 끝의 화살표는 검색어 칸에만 채운다 | `suggestions`, `recent`, `onRemoveRecent`, `onClearRecent` |
| `KStepIndicator` | 단계 표시. `KStepStyle.Numbered`(번호 원과 이름), `Dots`(지금 단계 점이 캡슐로 늘어남), `Bar`(나눈 막대와 'n/전체') | `steps`, `current`, `onStepClick` |
| `KWizard` | 단계 표시, 넘어가는 내용, 이전과 다음 버튼을 묶은 마법사. 첫 단계가 아니면 뒤로 가기가 앞 단계로 돌아간다 | `rememberKWizardState(stepCount)`, `nextEnabled`, `indicator` |
| `KPagination` | `KPaginationStyle.Numbers`(칸 수가 늘 같아 폭이 바뀌지 않음)와 `Compact`(`5 / 20`). 폭이 모자라면 양옆 번호 수를 줄인다 | `style`, `siblings` |
| `KBreadcrumb` | 이동 경로. 마지막 항목은 지금 위치라 누를 수 없고, 길면 사이를 '…'으로 접었다가 누르면 펼친다 | `maxVisible` |
| `KIndexBar` | 연락처 색인 막대. 끌면 손가락 아래 글자마다 햅틱과 함께 `onSelect`가 불리고 큰 글자 말풍선이 따라온다. 자리가 모자라면 글자를 건너뛰고 점을 찍는다. TalkBack은 위아래로 쓸어 글자를 옮기고(`selected`를 넘겨야 지금 글자를 읽는다), 글자가 32개 이하면 글자마다 이동 동작도 준다 | `KIndexBarDefaults.Hangul`, `Latin`, `HangulAndLatin`, `keyOf("김민지")`(초성) |

```kotlin
var stack by rememberSaveable { mutableStateOf(listOf("home")) }
PushNavigation(stack, onBack = { stack = stack.dropLast(1) }) { screen ->
    when (screen) {
        "home" -> KButton("상세 열기", onClick = { stack = stack + "detail" })
        else -> Text("상세")
    }
}

val expand = rememberKExpandState()
KCard(Modifier.expandSource(expand, "today"), onClick = { expand.expand("today") }) { Text("오늘의 추천") }
KExpandHost(expand) { key -> Text("$key 상세", Modifier.statusBarsPadding()) }
```

`PushNavigation`은 아래 화면의 `rememberSaveable` 상태(스크롤 위치 등)를 유지하고, 스택에서 빠진 화면의 상태는 지운다. 같은 화면을 두 번 쌓을 수 없고,
호스트가 `onBack`에서 스택을 바꾸지 않으면 화면이 제자리로 돌아온다. RTL 언어에서는 방향이 반대다.
화면을 빼는 전환이 끝날 때까지 빠지는 화면도 `content`로 계속 그린다. 그래서 그 화면이 읽는 데이터를 스택에서 빼면서 함께 지우면, 빈 화면이 미끄러져 나간다. 화면에 필요한 값은 스택 항목에 담거나(`data class Screen.Detail(val photo: Photo)`), 마지막 값을 따로 기억해 두고 쓴다. 모든 화면이 같은 ViewModelStoreOwner를 쓰므로 화면별 ViewModel은 `viewModel(key = …)`로 나눈다.

예측 뒤로 가기에서 손가락을 따라 움직이는 미리보기는 Android 14부터 동작한다. targetSdk 36 이상인 앱은 기본으로 켜져 있고, 그보다 낮으면 manifest에 `android:enableOnBackInvokedCallback="true"`를 넣는다. 꺼져 있으면 뒤로 가기를 눌렀을 때 닫히는 애니메이션만 나온다([버전별 동작](platform-behavior.md)).

`KExpandHost`의 상세 화면은 상태 표시줄 뒤까지 그린다. 글자나 버튼이 상태 표시줄에 가리지 않게 상세 안의 해당 요소에 `Modifier.statusBarsPadding()`을 붙이고, 상세 배경이 어두우면 `KSystemBarIcons(light = true)`를 둔다.
상세 화면 위쪽을 카드와 똑같이 꾸미면 카드에서 상세로 끊김 없이 이어진다.

`KExpandHost`의 `transform`은 원래 요소에서 상세 화면으로 커지는 모습(Material container transform)을 정한다.

| 값 | 모습 | 어울리는 곳 |
| --- | --- | --- |
| `KContainerTransform.Card`(기본) | 상세 화면을 카드 너비로 줄여 그린 채 커진다 | 상세 위쪽이 카드와 같은 투데이 카드, 큰 배너 |
| `KContainerTransform.listRow(color)` | 행 자리에서 `color` 상자가 커지고, 상세 내용은 상자가 반쯤 커진 뒤 원래 크기로 나타난다 | 메일, 설정, 연락처 목록에서 상세로 |
| `KContainerTransform.fab(color)` | 동그란 버튼이 버튼 색 화면으로 커지며 모서리가 펴지고, 내용은 뒤따라 나타난다 | 새 글 쓰기, 새 항목 만들기 |

사진을 눌러 크게 보는 전환은 `KImageViewer`와 `Modifier.imageViewerSource`를 쓴다.

### 화면 이동 전환

`PushNavigation(transition = …)`과 `KTransitionContent(transition = …)`에 넣는 전환은 `KTransitions`에 있다. 모든 전환은 진행률 하나로
두 화면의 모습을 정하므로 뒤로 가기는 같은 전환을 되감고, 예측 뒤로 가기 제스처를 하면 손가락을 따라 되감긴다. 가로 방향은 RTL에서 뒤집히고,
'애니메이션 삭제' 설정이 켜져 있으면 전환 없이 바로 바뀐다. 진행률은 그리기 단계에서만 읽으므로 전환하는 동안 화면을 다시 구성하지 않는다.
전환하는 동안 가려지는 화면은 터치를 받지 않고 TalkBack에도 드러나지 않는다.

| 전환 | 모습 | 어울리는 곳 |
| --- | --- | --- |
| `Push`(기본), `push(parallax, dim, from)` | 새 화면이 옆에서 밀려 들어오고 아래 화면은 30% 물러나며 어두워진다 | iOS식 목록에서 상세 |
| `Parallax` | 아래 화면이 절반쯤 물러나며 작아지는 깊은 패럴랙스 | 사진, 쇼핑 상세 |
| `Slide`, `slide(from)` | 두 화면이 함께 밀린다 | 단계가 이어지는 가입 화면 |
| `Cover`, `cover(from)` | 새 화면이 덮고 아래 화면은 제자리에서 어두워진다. `cover(KTransitionEdge.Bottom)`은 전체 화면 다이얼로그처럼 아래에서 올라온다 | 작성 화면, 전체 화면 다이얼로그 |
| `Uncover`, `uncover(from)` | 기존 화면이 비켜나며 아래에 있던 새 화면을 드러낸다 | 온보딩을 마치고 홈으로 |
| `Zoom` | 새 화면이 조금 작은 크기에서 커지며 나타난다 | Android 시스템 앱 느낌 |
| `Fade`, `FadeThrough` | 크로스페이드, Material fade through | 서로 관련 없는 화면, 하단 탭 |
| `SharedAxisX`, `SharedAxisY`, `SharedAxisZ` | Material shared axis. 가로나 세로로 조금 밀리거나 앞으로 다가오며 바뀐다 | 단계, 위아래 순서, 목록에서 상세 |
| `TabSlide` | 너비의 4분의 1만 밀리며 겹쳐 바뀐다 | 상단 탭, 세그먼트 |
| `SheetStack` | 새 화면이 아래에서 올라오고 아래 화면은 작아지며 모서리가 둥글어지고 어두워진다 | iOS 모달 시트를 겹쳐 여는 흐름 |
| `CardStack` | 새 화면이 둥근 카드로 옆에서 들어오고 아래 화면은 작아지며 뒤로 물러난다 | 설정 하위 화면, 카드형 앱 |
| `Cube`, `Flip` | 정육면체의 이웃한 면처럼 돌거나, 카드를 뒤집듯 돌다가 반쯤 지나 새 화면이 나타난다 | 스토리, 게임 메뉴, 앞뒷면 카드 |
| `CircleReveal`, `reveal(shape, center)` | 원, 마름모, 별(`KRevealShape`) 모양이 퍼지며 새 화면을 드러낸다. `center`에 `Modifier.kOrigin`으로 얻은 위치를 주면 누른 자리에서 퍼진다 | 테마 전환, 검색, 축하 화면 |
| `BlurDissolve` | 기존 화면이 블러로 흐려지며 사라지고 새 화면이 선명해진다. Android 12 미만은 페이드만 한다([버전별 동작](platform-behavior.md)) | 미디어 앱, 잠금 해제 |
| `Wipe`, `wipe(from)` | 가장자리에서 경계선이 쓸고 지나간다 | 비교 화면, 게임 |
| `None` | 바로 바꾼다 | |

```kotlin
var buttonCenter by remember { mutableStateOf<Offset?>(null) }
PushNavigation(
    stack,
    onBack = { stack = stack.dropLast(1) },
    transition = KTransitions.reveal(KRevealShape.Circle) { buttonCenter },
    paneTitle = { screen -> screenTitle(screen) },   // 화면이 바뀌면 TalkBack이 새 화면 이름을 읽는다
) { screen -> … }

// 탭: 오른쪽 탭으로 가면 끝 쪽에서, 왼쪽 탭으로 가면 시작 쪽에서 들어온다
KTransitionContent(tab, transition = KTransitions.TabSlide, isForward = { from, to -> to > from }) { page -> TabPage(page) }
```

전환도 디자인 언어를 따른다. `SheetStack`은 sheet 모서리, `CardStack`과 `KExpandHost`의 카드는 card 모서리, `KFullScreenModal`을 끌 때 둥글어지는
모서리와 그래버는 sheet 모서리를 쓰고, 기본 스프링은 `KineticaMotion`에 맞춘다. 기본 디자인 언어(`Cupertino`)에서는 디자인 언어가 생기기 전과
같은 모양(스택 전환 20dp, 전체 화면 모달 28dp)이다. 시간을 직접 정한 전환과 `KNavTransitions`의 미리 만든 값은 디자인 언어와 상관없이 같다.

직접 만들려면 `KScreenTransition`을 상속해 `enter(frame, progress)`와 `exit(frame, progress)`에서 `KTransitionFrame`의 이동, 배율, 회전,
불투명도와 `dim`, `cornerRadius`, `blurRadius`를 정하거나 `clipTo`, `reveal`로 자른다. 진행률이 1일 때 들어온 화면이, 0일 때 가려질 화면이
원래 모습이어야 하고, 가로 값에는 `frame.endSign`을 곱해야 RTL에서 뒤집힌다. 디자인 언어의 모서리 크기는 `frame.shapes`에서 읽는다.

Navigation Compose의 `NavHost`나 Compose `AnimatedContent`에는 `KNavTransitions`의 묶음을 쓴다. `Push`, `Slide`, `SlideUp`, `SheetStack`,
`Zoom`, `Fade`, `FadeThrough`, `SharedAxisX`, `SharedAxisY`, `SharedAxisZ`, `None`이 있다. Compose 기본 전환으로 만들었으므로
navigation-compose의 예측 뒤로 가기 되감기를 그대로 따르지만, 화면을 어둡게 하거나 3D로 돌리거나 모양으로 드러내는 전환은 없다.
밀기 전환을 디자인 언어의 빠르기에 맞추려면 `KNavTransitions.push(KineticaTheme.design.motion)`처럼 `push`, `slide`, `slideUp`에
`KineticaMotion`을 넘긴다. 화면 가장자리가 넘쳐 틈이 보이지 않도록 빠르기(stiffness)만 따르고 튀지는 않는다.

```kotlin
val nav = rememberKNavTransition(KNavTransitions.Push)   // '애니메이션 삭제'면 None
NavHost(controller, "home", enterTransition = nav.enter, exitTransition = nav.exit,
    popEnterTransition = nav.popEnter, popExitTransition = nav.popExit) { … }

AnimatedContent(step, transitionSpec = { kTransform(KNavTransitions.SharedAxisX, forward = targetState > initialState) }) { … }
```

## 오버레이

### 다이얼로그와 시트

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KDialog` | 누른 버튼에서 패널이 튀어나오듯 커지고, 배경은 서서히 흐려지며 어두워진다. 바깥을 누르거나 뒤로 가기로 닫는다. 너비는 280~420dp | `origin`(`Modifier.kOrigin { origin = it }`로 얻음), `appearScale`(열리기 시작할 때 크기 배율, 기본 0.6), `title`(TalkBack이 읽는 창 이름), `contentWindowInsets`, `onDismissed` |
| `KAlertDialog` | 제목, 본문, 아이콘, 버튼. 짧은 두 버튼은 나란히 놓고(취소가 시작 쪽), 셋이거나 글자가 길면 세로로 쌓아 취소를 맨 아래에 둔다. 넷 이상이면 늘 쌓고, 버튼이 없으면 버튼 줄 없이 그린다. 본문과 버튼 사이에 입력란 같은 내용을 넣을 수 있고, 아래에서 올라오는 시트로도 띄운다 | `actions: List<KDialogAction>`(`KDialogActionStyle.Default`, `Preferred`, `Destructive`, `DestructiveTonal`, `Text`, `Cancel`, `dismissOnClick`), `stacked`, `keepActionOrder`, `iconTint`, `presentation`(`KDialogPresentation.Card`, `Sheet`, `Auto`), `onDismissed`, `dragToDismiss`(시트), `appearScale`(카드), `content` |
| `KSheet` | iOS 시트처럼 아래에서 올라오고 뒤쪽 콘텐츠는 조금 물러나며 모서리가 둥글어진다. 아래로 끌어 닫고, 덜 끌고 놓으면 던진 속도를 이어받아 제자리로 돌아온다. 넓은 화면에서는 `KSheetDefaults.MaxWidth`(640dp)를 넘지 않고 가운데에 놓인다 | `title`(TalkBack이 읽는 창 이름), `contentWindowInsets`, `onDismissed`, `dragToDismiss` |
| `KActionSheet` | iOS 동작 시트. 동작 판과 떨어진 취소 판이 있고, 아래로 끌어 닫는다. `KSheetPresentation.Auto`면 600dp 이상 창에서 버튼 옆 팝오버로 바뀐다(취소는 바깥 누르기로 대신) | `actions`, `title`, `message`, `presentation` |
| `KDetentSheet` | Apple 지도처럼 여러 높이(`Detent.Peek`, `Fraction`, `Full`)에 멈추는 바텀 시트. 안의 목록 스크롤과 이어지고, 손을 떼면 던진 속도를 보고 가까운 높이로 정착한다. 폴더블을 접고 펴도 같은 높이 단계를 유지한다. `floatingGlass = true`면 낮은 높이에서는 가장자리에서 떨어져 떠 있는 유리 판이고, 가장 높은 높이로 올리면 가장자리에 붙고 불투명해진다 | `rememberKDetentSheetState(detents, initialDetent, dismissible)`, `title`, `header` |
| `KFullScreenModal` | 아래에서 올라와 화면을 덮는 모달. 뒤 화면은 살짝 물러난다. 아래로 끌거나(안쪽 목록이 맨 위면 이어서) 던지면 닫히고, 덜 끌면 제자리로 정착한다 | `dragToDismiss`, `title` |

```kotlin
var origin by remember { mutableStateOf<Offset?>(null) }
KButton("주문", onClick = { confirm = true }, modifier = Modifier.kOrigin { origin = it })
KDialog(confirm, { confirm = false }, origin = origin) {
    Text("결제할까요?")
    KButton("결제", onClick = { confirm = false }, fullWidth = true)
}
KAlertDialog(asking, { asking = false }, "삭제할까요?", listOf(
    KDialogAction("취소", KDialogActionStyle.Cancel),
    KDialogAction("삭제", KDialogActionStyle.Destructive, onClick = ::delete),
))
KSheet(sharing, { sharing = false }, title = "공유") { KListItem("링크 복사", onClick = { sharing = false }) }

// 화면을 채우는 곳(스크롤 목록 밖)에 둔다
val places = rememberKDetentSheetState(listOf(Detent.Peek(120.dp), Detent.Fraction(0.5f), Detent.Full))
KDetentSheet(places, title = "주변 장소") { Text("카페 12곳") }
```

`KSheet`와 `KDialog`의 `title`은 화면에 보이는 제목이 아니라 TalkBack이 읽는 창 이름이다. 보이는 제목은 내용에 직접 넣는다.

`KAlertDialog`와 `KActionSheet`는 버튼을 누르면 `onDismissRequest`를 부른 뒤 그 버튼의 `onClick`을 실행한다. 닫기는 다이얼로그가 하므로 `onClick`에서 다시 닫지 않아도 되고, 닫기만 하는 취소 버튼은 `onClick`을 생략한다.

`KAlertDialog`에서 `dismissOnClick = false`인 버튼은 `onDismissRequest`를 부르지 않고 `onClick`만 실행한다. 입력 검증에 실패해 창을 남기거나, 녹음 중지처럼 결과를 같은 창에 보여 줄 때 쓴다. 닫을 때는 호출한 쪽이 `visible`을 false로 바꾼다.
`KActionSheet`는 고르면 끝나는 메뉴이므로 `dismissOnClick`과 상관없이 늘 닫는다.

`KAlertDialog`의 `presentation` 기본값은 `Card`(가운데 카드)다. `Auto`면 창 폭 600dp 미만에서는 `KSheet`처럼 아래에서 올라오고(손잡이와 내용을 끌어 닫기, 내비게이션 바와 키보드 피하기), 600dp 이상에서는 카드로 뜬다. 열린 채 폴더블을 접거나 펴면 그 자리에서 모양이 바뀌므로 `content`의 입력값은 호출한 쪽 상태에 둔다.
`content`를 주면 본문 전체가 세로로 스크롤되어, 키보드가 올라와 높이가 모자라도 입력란과 버튼이 가려지지 않는다. `iconTint`를 주지 않으면 아이콘은 위험 동작이 있을 때 빨강, 없으면 강조색이다.

버튼 모양은 `KDialogActionStyle`로 정한다. `Preferred`는 강조색, `Destructive`는 빨강으로 채우고, `Cancel`은 옅은 무채색이다. `DestructiveTonal`은 옅은 빨강 바탕에 빨간 글자로, "저장" 옆의 "버리기"처럼 권장 동작 곁에 놓는 위험 동작에 쓴다. `Text`는 바탕 없이 보조 글자색으로 쓰는 조용한 선택이다. `Default`가 혼자인지 셀 때 `Cancel`, `DestructiveTonal`, `Text`는 세지 않으므로, `Default` 하나와 `Text` 하나면 `Default`가 채운 버튼이 된다. `KActionSheet`에서는 `DestructiveTonal`도 `Destructive`처럼 빨간 글자, `Text`는 보조 글자색이다.

`actions` 개수에는 제한이 없다. 비어 있으면 버튼 줄 없이 그리고 바깥을 누르거나 뒤로 가기로만 닫힌다. 넷 이상이면 `stacked`와 상관없이 세로로 쌓는다. `keepActionOrder = true`면 취소를 옮기지 않고 넘긴 순서대로 놓는다(쌓으면 위에서 아래로).

`onDismissed`는 `visible`이 false가 되어 닫힘 애니메이션이 끝나고 창이 화면에서 사라진 뒤 한 번 불린다. 버튼, 바깥 누름, 뒤로 가기, 끌어 내리기 어느 쪽으로 닫아도 같고, 카드와 시트 모두, '애니메이션 삭제'가 켜져 있을 때도 불린다. 닫힌 뒤 다음 화면으로 넘어가거나 상태를 비울 때 쓴다. 열린 채 구성에서 빠지면 부르지 않는다. `KDialog`와 `KSheet`에도 같은 `onDismissed`가 있다.

`dragToDismiss = false`면 시트(`KSheet`, 시트로 뜬 `KAlertDialog`)를 끌어도 움직이지 않고 닫히지 않는다. 끌 수 없으니 손잡이도 그리지 않지만 그 자리는 비워 두어 내용 위치는 같다. 바깥 누름, 뒤로 가기, TalkBack 닫기 동작으로는 그대로 닫힌다. 카드로 뜰 때는 쓰지 않는다.

`appearScale`은 카드(`KDialog`, 카드로 뜬 `KAlertDialog`)가 열리기 시작할 때의 크기 배율이다. 기본값은 `KSheetDefaults.DialogAppearScale`(0.6)이고 0..1 밖의 값은 맞춘다. 배율은 카드 가운데를 기준으로 걸리고 위치는 `origin`에서 가운데로 따로 옮겨 가므로, 0.6이면 누른 버튼에서 튀어나오듯 커지고 0.94처럼 1에 가까우면 거의 제 크기로 `origin` 쪽에서 미끄러져 들어오며 나타난다. `origin`이 없으면 제자리에서 조금 커지며 나타난다.

```kotlin
KAlertDialog(
    leaving, { leaving = false }, "변경 사항을 버릴까요?",
    listOf(
        KDialogAction("저장", KDialogActionStyle.Preferred) { save() },
        KDialogAction("버리기", KDialogActionStyle.DestructiveTonal) { discard() },
        KDialogAction("계속 편집", KDialogActionStyle.Text),
    ),
    stacked = true,
    keepActionOrder = true,
    onDismissed = { if (discarded) navigateBack() },
)
```

```kotlin
var ratio by remember { mutableStateOf("") }
KAlertDialog(
    editing, { editing = false }, "비율 직접 입력",
    listOf(
        KDialogAction("취소", KDialogActionStyle.Cancel),
        // 잘못된 값이면 창을 남기고 오류만 보여 준다
        KDialogAction("적용", KDialogActionStyle.Preferred, dismissOnClick = false) {
            if (apply(ratio)) editing = false else error = true
        },
    ),
    presentation = KDialogPresentation.Auto,
) {
    KTextField(ratio, { ratio = it }, label = "가로:세로")
}
```

### 메뉴, 툴팁, 안내

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KDropdownMenu` | 버튼에 붙는 메뉴. 앵커 아래 공간이 모자라거나 키보드가 올라와 있으면 위로 뒤집고, 화면 가장자리에서는 안으로 밀어 넣는다. 키보드로 열면 첫 항목에 초점이 가고 방향키로 옮기며, 끝 방향키로 하위 메뉴에 들어가고 시작 방향키나 Esc로 나온다 | `entries`: `KMenuEntry.Action`(아이콘, 끝 글자, `destructive`), `Check`(메뉴를 연 채 켜고 끔), `Submenu`(같은 판 안에서 넘어감), `Section`, `Divider` |
| `KMorphMenu` | 칩 모양 메뉴 버튼. 누르면 칩이 그 자리에서 늘어나며 메뉴 판으로 모양이 바뀌고, 닫으면 같은 길로 칩으로 접힌다. 판 크기는 배치 단계에서만 바뀌어 애니메이션 동안 다시 구성하지 않는다. 항목과 키보드, TalkBack 동작은 `KDropdownMenu`와 같고 '애니메이션 삭제'면 바로 열고 닫는다 | `label`, `expanded`, `onExpandedChange`, `entries`, `icon`, `alignEnd`(화면 끝 쪽 칩) |
| `Modifier.kContextMenu` | 길게 누르면 햅틱과 함께 요소가 떠오르고 배경이 흐려지며, 요소 위나 아래에 메뉴가 뜬다. `destructive` 항목은 빨간 글자다. TalkBack에서는 사용자 정의 동작으로 제공한다 | `items: List<KMenuItem>` |
| `KSpeedDial` | 떠 있는 둥근 버튼. 누르면 +가 ×로 돌고 항목이 차례로 튀어 오르며 뒤가 흐려진다 | `items: List<KMenuItem>` |
| `Modifier.kTooltip`, `tooltipOnLongPress` | 화살표가 달린 말풍선 | `placement`(`KTooltipPlacement.Auto`, `Above`, `Below`) |
| `Modifier.kRichTooltip` | 제목, 설명, 글자 버튼이 있는 툴팁. 저절로 닫히지 않고 바깥이나 버튼을 누르면 닫힌다 | `title`, `actionLabel`, `onAction` |
| `CoachMarkHost` + `Modifier.coachMarkTarget` | 처음 쓰는 사람을 위한 기능 안내. 화면이 어두워지고 대상 둘레만 밝게 뚫린다 | `rememberCoachMarkState()`, `steps: List<CoachStep>`, `state.start()` |

```kotlin
Box {
    KIconButton(Icons.Rounded.More, "더 보기", onClick = { menu = true })
    KDropdownMenu(menu, { menu = false }, listOf(
        KMenuEntry.Check("숨긴 파일 보기", hidden) { hidden = it },
        KMenuEntry.Divider,
        KMenuEntry.Action("삭제", destructive = true) { delete() },
    ))
}
KMorphMenu("정렬: $order", sorting, { sorting = it }, listOf(
    KMenuEntry.Action("최신순") { order = "최신순" },
    KMenuEntry.Action("인기순") { order = "인기순" },
))
KCard(Modifier.kContextMenu(listOf(KMenuItem("공유") { share() }, KMenuItem("삭제", destructive = true) { delete() }))) { Text("사진") }
KIconButton(Icons.Rounded.Info, "도움말", onClick = {}, modifier = Modifier.tooltipOnLongPress("길게 누르면 설명이 보여요"))
```

`KDropdownMenu`, `KActionSheet`의 팝오버, `KSearchView`는 부른 자리의 부모 레이아웃을 앵커로 쓰므로 여는 버튼과 함께 `Box`로 감싼다. 보이는 동안 크기 0인 요소가 그 자리에 하나 놓인다.

### 공통 동작

**높이와 스크롤**

- 시트는 내용 높이에 맞추되 최대 높이는 위쪽 안전 영역에서 `KSheetDefaults.TopGap`(48dp) 아래까지다. 내용이 더 길면 시트 안에 `LazyColumn`이나 `verticalScroll`을 넣는다. 목록이 맨 위일 때 아래로 끌면 시트가 내려간다.
- 다이얼로그는 안전 영역 안쪽 28dp 여백까지 커진다. 안에서 `fillMaxSize`나 `weight`를 쓰면 그 최대 크기를 채운다.
- 시트, 다이얼로그, 여러 높이 시트, 서랍, 펼친 카드, 미니 플레이어 안에 `LazyColumn`을 넣어도 무한 높이 오류가 나지 않는다.
- `KDetentSheet`, `KMiniPlayer`, `KMiniPlayerFullScreen`은 부른 자리에 그리므로 화면을 채우는 `Box` 안에 둔다. `verticalScroll` 안에 넣으면 `Can't represent a width … and height` 오류가 난다.

**인셋(상태 표시줄, 내비게이션 바, 키보드, 컷아웃)**

- 시트, 다이얼로그, 여러 높이 시트는 `contentWindowInsets`로 스스로 피한다. 기본값은 시트가 `KSheetDefaults.windowInsets`(아래쪽과 양옆의 safeDrawing), 다이얼로그가 `WindowInsets.safeDrawing`이다.
  안에 입력란이 있으면 키보드가 올라올 때 함께 올라온다. 호스트가 직접 처리하려면 `contentWindowInsets = { WindowInsets(0) }`을 준다.
- 토스트와 아일랜드는 위쪽, 스낵바는 아래쪽(키보드 포함)과 양옆의 안전 영역을 피한다. 여러 높이 시트의 `Detent.Peek`, `Fraction` 높이는 내비게이션 바와 키보드 위에서 잰다.
- edge-to-edge를 쓰지 않는 화면에서는 인셋이 0이 되므로 여백이 두 번 들어가지 않는다.

**포커스와 TalkBack**

- 다이얼로그, 시트, 메뉴, 기능 안내, 서랍이 열리면 뒤 화면은 TalkBack에서 빠지고 키보드 Tab 이동도 모달 밖으로 나가지 않는다. 닫으면 연 버튼으로 포커스가 돌아온다.
- 포커스를 모달 안으로 옮기는 것은 키보드로 쓰는 중일 때뿐이다. 터치로 열었을 때는 시트 안 입력란이 저절로 키보드를 띄우지 않는다.
- 토스트, 스낵바, 툴팁은 뒤 화면을 가리지 않는다.
- 팝업 안 입력란이 포커스를 가진 채 닫히면 포커스를 거두고 키보드를 내린다.

**뒤로 가기**는 가장 안쪽이 먼저 받는다. 시트 안에 호스트가 `BackHandler`를 두면 그것이 먼저, 그다음 시트가 닫히고, 그다음 화면 순서다.

**팝업 안의 글래스.** 다이얼로그, 시트, 여러 높이 시트, 서랍, 미니 플레이어 안의 글래스(입력란, 칩, 버튼 등)는 판 뒤 화면을 다시 비추지 않고 판 위에 얹힌 한 겹으로 옅게 그린다. 다른 배경을 비추게 하려면 `backdrop`을 직접 넘긴다.

'애니메이션 삭제' 설정에서는 메뉴, 시트, 검색 화면, 모달이 바로 열리고 닫히며, 하위 메뉴와 세그먼트 체크도 움직이지 않고 바뀐다.

## 피드백과 로딩

알림 종류는 `KStatus`(`Neutral`, `Info`, `Success`, `Warning`, `Error`)로 고른다. 종류마다 `KStatusIcon`(원 안의 i, 체크, 느낌표, 둥근 삼각형 경고)과 색이 정해진다.

### 알림

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KToastHost` + `rememberKToastState()` | 위에서 미끄러져 내려오는 토스트. `show`는 suspend 함수이고, `tone`을 주면 상태 아이콘을 단다(`Positive`는 성공, `Destructive`는 오류, `Accent`는 정보) | `state.show(text, durationMs, tone)` |
| `KToaster` + `rememberKToasterState()` | 종류별 아이콘이 붙은 토스트를 위나 아래에 쌓는다. 새 토스트가 앞에 오고 뒤 토스트는 작아지며 끝만 비친다. 쌓인 토스트를 누르면 펼치고, 펼친 동안에는 사라지기 타이머가 멈춘다. 옆으로 쓸면 닫힌다 | `position`(`KToastPosition.Top`, `Bottom`), `maxVisible`(기본 3, 넘으면 앞의 것이 닫힐 때까지 기다림), `richColors`(바탕에 종류 색을 옅게) |
| `KSnackbarHost` + `rememberKSnackbarState()` | 아래에서 떠오르는 스낵바. 동작 버튼과 남은 시간을 보여 주는 링(닫기 버튼)이 있고 옆으로 쓸어 닫는다. 문구는 두 줄까지, 버튼 글자가 길거나 문구 자리가 좁으면 버튼을 아래 줄 끝으로 내린다. 결과를 `KSnackbarResult.Action`이나 `Dismissed`로 돌려준다 | `state.show(message, actionLabel, durationMs, status)`, `bottomOffset`, `inline`, `fillWidth`, `actionColor` |
| `KIslandHost` + `rememberKIslandState()` | 다이내믹 아일랜드식 알림. 작은 캡슐이 부풀어 알림이 되고, `compactText`가 있으면 좁은 캡슐(예: 타이머)로 시작해 누르면 펼쳐진다. 위로 쓸어 닫는다. 결과는 `KIslandResult.Clicked`, `Dismissed`, `TimedOut`. 통화 시간처럼 보이는 알림의 내용만 바꿀 때는 코루틴 없이 `state.update(…)`를 부른다(보여 주는 알림이 없으면 `false`) | `state.show(KIslandContent(…))`, `state.update(…)`, `alwaysVisible` |
| `KLiveActivityHost` + `rememberKLiveActivityState()` | 배달, 타이머, 녹음, 통화처럼 오래 떠 있는 활동. 하나면 좌우 슬롯으로 나뉜 캡슐이고, 둘이면 두 번째가 원으로 떨어져 나온다. 누르거나 길게 누르면 펼친 화면으로 모양이 이어서 바뀌고, 다시 누르거나 가장자리 쪽으로 밀면 접힌다. 화면 위(카메라 홀 자리)와 아래(Now Bar 같은 넓은 캡슐) 중 고르며, `KIslandHost`와 함께 쓸 때는 아래를 권한다. 세 번째 활동은 앞 활동이 끝나야 보인다 | `state.start(KLiveActivity(id, title, status, leading, trailing, expanded, minimal, progress))`, `update`, `end`, `expand`, `collapse`, `promote`, `position`, `edgePadding` |
| `KCountdownPill`, `KTimePill` | 남은 시간이 줄어들거나 흐른 시간이 올라가는 캡슐. 초가 바뀔 때 숫자가 굴러가고, 링이나 막대가 줄어든다. 라이브 활동 슬롯에 그대로 넣는다 | `targetMillis`, `totalMillis`, `progress`(`Ring`, `Bar`, `None`), `startMillis`, `dotColor`, `onFinished` |
| `KBanner` | 화면 위쪽에 머무는 배너. 저절로 사라지지 않고 레이아웃 안에 자리를 차지하며, `visible`이 바뀌면 높이가 펼쳐지고 접힌다 | `status`, `title`, `actions: List<KBannerAction>`, `onDismiss` |
| `KAlert` | 본문 안 알림 상자. 제목은 TalkBack에서 제목으로, 아이콘은 상태 이름으로 읽힌다 | `variant`(`KVariant.Tonal` 기본, `Outlined`, `Filled`, `Glass`), `action` |
| `KNoticeBar` | 한 줄 공지 막대. 글이 막대보다 길면 글의 방향으로 흘러가고 끝쪽 가장자리를 흐리게 지운다. 화면 밖에서는 멈춘다 | `scroll`(`false`거나 '애니메이션 삭제'면 줄을 바꿔 전부 보여 줌), `velocity` |

`KToasterState`의 `show`는 id를 돌려준다. `loading`은 돌아가는 아이콘이 붙고 저절로 사라지지 않으며, `update(id, …)`로 결과를 알린다.
`promise(loading, success, error) { … }`는 로딩 토스트를 띄우고 작업이 끝나면 같은 토스트를 성공이나 실패로 바꾼 뒤 `Result`를 돌려준다. `dismiss(id)`, `dismissAll()`로 닫는다.

```kotlin
val toast = rememberKToastState()
val toaster = rememberKToasterState()
val snackbar = rememberKSnackbarState()
KineticaScaffold { padding ->
    Column(Modifier.padding(padding)) {
        KBanner(offline, "인터넷에 연결되어 있지 않아요", status = KStatus.Warning, actions = listOf(KBannerAction("다시 시도", ::retry)))
        KButton("저장", onClick = { scope.launch { toast.show("저장했어요", tone = KTone.Positive) } })
        KButton("올리기", onClick = {
            scope.launch { toaster.promise("사진을 올리는 중…", success = { n: Int -> "사진 ${n}장을 올렸어요" }, error = { "올리지 못했어요" }) { upload() } }
        })
        KButton("삭제", onClick = {
            scope.launch { if (snackbar.show("메일을 삭제했어요", actionLabel = "되돌리기") == KSnackbarResult.Action) restore() }
        })
    }
    KToastHost(toast)
    KToaster(toaster)
    KSnackbarHost(snackbar)
}
```

`KineticaScaffold` 안이면 스낵바가 `bottomBar` 위에 저절로 뜬다. 밖에서 Material `NavigationBar`처럼 하단 막대가 있으면 `KSnackbarHost(state, bottomOffset = 80.dp)`로 그 높이를 준다.

1.0.0-alpha08부터(미공개) 스낵바를 화면 아래 끝이 아닌 곳에 띄울 수 있다. `KSnackbarHost(inline = true)`는 창이나 오버레이에 올리지 않고 호출한 자리에 그린다. 이때 `modifier`는 스낵바를 놓을 영역에 붙고, 스낵바는 그 영역 아래 가운데에서 솟아오르며 영역 밖으로는 그리지 않아 아래 패널을 덮지 않는다. 내비게이션 바와 키보드는 피하지 않고 가로 안전 영역만 피하므로, 영역이 화면 아래 끝에 닿으면 호스트가 `windowInsetsPadding`으로 여백을 준다. 보이는 스낵바가 없을 때 영역은 터치를 받지 않는다. 스낵바는 원래 내용 폭만큼만 차지하는데, `fillWidth = true`를 주면 양옆 16dp만 남기고 영역 폭을 채운다. 편집기 도구 패널처럼 폭이 정해진 자리에 맞출 때 쓰고, `inline`이 아니면 보지 않는다. 동작 버튼 글자색은 `actionColor`로 정하며 같은 색을 옅게 버튼 바탕에 깐다.

Material 3의 `SnackbarHostState`를 이미 쓰는 앱은 `KMaterialSnackbarHost(hostState)`를 Material `SnackbarHost` 자리에 둔다. 호스트 코드는 그대로 `showSnackbar`를 부르고 `SnackbarResult`를 받는다. 표시 시간은 `Short`가 4초, `Long`이 10초, `Indefinite`는 닫을 때까지이고 '조치를 취할 시간' 설정이 더 길면 그 값을 따른다. 닫기 링이 늘 있어 `withDismissAction`은 보지 않는다. `fillWidth`, `actionColor`도 `KSnackbarHost`와 같이 받는다. 상태 아이콘은 `statusOf`로 고르고, 직접 띄운 `KSnackbarState`의 결과는 `KSnackbarResult.toSnackbarResult()`로 Material 값으로 바꾼다. 이 두 함수를 부르려면 앱이 `material3`에 의존해야 한다.

```kotlin
Box(Modifier.fillMaxSize()) {
    EditorCanvas(Modifier.fillMaxSize())
    KSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = toolPanelHeight), inline = true)
}

val hostState = remember { SnackbarHostState() }
Scaffold(snackbarHost = { KMaterialSnackbarHost(hostState) }) { padding -> Content(padding) }
```

TalkBack은 토스트, 스낵바, 배너, 아일랜드가 나타나거나 내용이 바뀌면 읽어 준다. `KStatus.Error`는 읽던 것을 끊고 바로 읽고(assertive), 나머지는 읽던 것이 끝난 뒤 읽는다(polite).
토스트의 표시 시간은 접근성 설정의 '조치를 취할 시간'이 더 길면 그 값을 따른다. 펼친 토스트는 실제 높이로 늘어놓으므로 글자 2배와 RTL에서도 겹치지 않는다.

`KIslandState.show`에 `key`를 주면 같은 종류의 알림이 대기열에 쌓이지 않고 마지막 내용으로 바뀐다. `replaceShowing = true`면 지금 보이는 알림도 바꾸고 표시 시간을 다시 잰다. 아바타처럼 아이콘이 아닌 내용은 `KIslandContent(leading = { … })`로 넣는다.

같은 `KIslandState`를 앱 전체의 `KIslandHost`와 `KCallScreen(island)`처럼 여러 호스트에 넘겨도 알림은 한 번만 뜬다. 가장 나중에 들어온 호스트 하나만 그리고, 그 호스트가 사라지면 앞의 호스트가 이어서 그린다.

```kotlin
island.show(KIslandContent("민지", message, compactText = "새 메시지", leading = { KAvatar(minji) }), key = "chat", replaceShowing = true)
```

#### 라이브 활동을 시스템 알림으로도 보이기

> 1.0.0-alpha08부터 들어간다(미공개).

시스템 알림은 별도 모듈 `kinetica-ui-notifications`에 있다. 패키지는 `com.naury.kinetica.ui.notifications`다.

```kotlin
implementation("com.naurylab:kinetica-ui-notifications:<버전>")
```

`kinetica-ui`만 쓰는 앱은 `POST_NOTIFICATIONS`를 선언하지 않아도 된다. 이 모듈은 매니페스트에 `POST_NOTIFICATIONS`와 `POST_PROMOTED_NOTIFICATIONS`를 선언하므로, 넣으면 앱 매니페스트에 저절로 합쳐진다. Android lint의 `NotificationPermission` 검사가 라이브러리 바이트코드에서 알림을 올리는 호출을 찾으면, 그 기능을 실제로 쓰는지와 상관없이 앱 매니페스트에 이 권한이 있는지 보기 때문이다. 알림 코드를 `kinetica-ui`에서 떼어 낸 이유도 이것이다.

`KLiveActivityNotificationEffect`를 두면 `KLiveActivityState`의 활동이 상태 표시줄과 잠금 화면 알림으로도 보인다. 활동이 시작되면 알림이 뜨고, 끝나면 내려가거나 `onEnd`가 돌려준 마지막 알림(밀어서 지울 수 있음)으로 바뀐다. 진행 람다가 읽는 값까지 따라가지만 갱신은 `minIntervalMillis`(기본 1초)에 한 번으로 묶는다. 시작과 끝은 기다리지 않는다.

```kotlin
// 채널은 앱이 한 번 만든다. 기본은 소리와 진동이 없는 채널이다.
KLiveActivityNotifications.createChannel(context, "live", "진행 중인 활동")

KLiveActivityNotificationEffect(live, channelId = "live", enabled = showInStatusBar) { activity ->
    KLiveActivityNotifications.from(activity, R.drawable.ic_stat_delivery, openAppIntent).copy {
        shortText = "12분"
        segments = listOf(KLiveActivityNotification.Segment(1, pickupColor), KLiveActivityNotification.Segment(3, rideColor))
        points = listOf(KLiveActivityNotification.Point(0.25f, pickupColor))
    }
}
```

API 레벨마다 이렇게 보인다.

| API | 모양 |
| --- | --- |
| 36 이상(Android 16) | `Notification.ProgressStyle` 알림. 구간 색, 지점, 진행 추적 아이콘(`trackerIcon`)이 보이고, `requestPromoted`(기본 true)면 Live Update 승격을 요청한다. 승격되면 `shortText`가 상태 표시줄 칩에 보인다 |
| 26~35 | 같은 제목과 내용에 일반 진행 막대가 붙은 진행 중 알림. 구간, 지점, 아이콘, `shortText`는 보이지 않는다 |

타이머나 녹음처럼 시간이 흐르는 활동은 매초 알림을 다시 올리지 말고 `chronometerBaseMillis`(그리고 남은 시간이면 `countDown = true`)를 준다. 시스템이 시간을 센다. 동작 버튼은 `actions`로 셋까지 넣는다.

권한 선언은 이 모듈의 매니페스트에서 합쳐지지만 권한 요청은 하지 않는다. 호스트가 할 일은 다음과 같다.

- Android 13부터는 `POST_NOTIFICATIONS`를 실행 중에 요청한다. 허용되지 않았으면 알림을 올리지 않을 뿐 오류는 없다. 허용 여부는 `KLiveActivityNotifications.canPost(context, channelId)`로 본다.
- `POST_PROMOTED_NOTIFICATIONS`는 Android 16 QPR2(API 36.1)부터 쓰는 일반 권한이라 실행 중 요청이 없다. 승격을 쓰지 않으려면 앱 매니페스트에서 `tools:node="remove"`로 뺀다. 사용자가 앱의 승격을 껐는지는 `canPostPromoted(context)`로 보고, 설정 화면은 `promotionSettingsIntent(context)`로 연다.
- 승격되려면 채널 중요도가 `IMPORTANCE_MIN`보다 높아야 하고 제목이 비어 있으면 안 된다. 만든 알림이 조건을 갖췄는지는 `isPromotable(notification)`으로 확인한다.

`enabled`가 false가 되거나 효과가 컴포지션에서 빠지면 진행 중인 알림(`ongoing`이 true인 것)을 모두 내린다. 앱 안 상태가 사라진 뒤 지울 수 없는 알림이 남지 않게 하려는 것이다. `ongoing = false`로 준 알림은 사용자가 지울 수 있으므로 남긴다. 화면이 없어도 이어져야 하는 활동(배달 추적, 녹음)은 포그라운드 서비스에서 `KLiveActivityNotifications.build`나 `notify`, `cancel`을 직접 부른다. Compose 없이 상태를 따라가려면 코루틴에서 `KLiveActivityNotifications.sync(context, state, channelId) { … }`를 부른다.

`rememberKLiveActivityState`는 화면이 다시 만들어지면 활동 목록을 지키지 않는다. 회전이나 접기 뒤에도 활동과 알림이 이어지게 하려면 `KLiveActivityState`를 `ViewModel`처럼 화면보다 오래 사는 곳에 만들어 두고, 시작 시각 같은 값도 함께 둔다.

화면 회전이나 폴더블 접기로 액티비티가 다시 만들어질 때, 그리고 `channelId`, `minIntervalMillis`, `orphanTimeoutMillis`가 바뀔 때는 알림을 곧바로 내리지 않고 몇 초 기다린다. 새 화면의 효과가 같은 알림 id를 이어받으면 같은 알림을 그대로 쓰거나 갱신하므로 상태 표시줄 칩이 깜빡이지 않고, 중요도가 높은 채널이어도 헤드업 알림과 소리가 다시 나지 않는다.

앱 프로세스가 갑자기 죽으면 알림을 내릴 기회가 없다. 그래서 효과와 `sync`는 알림을 라이브러리 전용 tag로 올리고, 다음에 시작할 때 그 tag로 남은 진행 중 알림을 내린다. 앱을 다시 열지 않는 경우를 위해 진행 중 알림에는 `orphanTimeoutMillis`(기본 10분)를 시스템 제한 시간으로 붙이고, 살아 있는 동안은 그 절반마다 같은 내용으로 다시 올려 시간을 늘린다. 내용에 `timeoutMillis`를 직접 준 알림은 그 값을 쓰고, `orphanTimeoutMillis = 0`이면 끈다. tag가 다르므로 `KLiveActivityNotifications.notify`로 직접 올린 알림과 id가 같아도 서로 덮지 않는다.

`KLiveActivityNotification`은 공개 생성자 대신 `KLiveActivityNotification.Builder`로 만들고 값은 읽기 전용 속성이다. Kotlin에서는 `KLiveActivityNotification(smallIcon, title, text) { shortText = "12분" }`처럼 줄여 쓰고, 일부만 바꾼 값은 위 예처럼 `copy { … }`나 `toBuilder()`로 만든다. 나중 판에서 값이 늘면 빌더에 설정만 더해지므로 이미 컴파일된 호출자는 다시 컴파일하지 않아도 된다. 구조 분해(`val (title, text) = …`)는 쓸 수 없다.

Java에서는 빌더의 `set…` 메서드를 쓰고, 색은 `setColor(@ColorInt int)`와 `Segment(length, argb)`, `Point(position, argb)`로 준다. `build`, `notify`, `cancel`, `canPost`, `createChannel` 같은 `KLiveActivityNotifications`의 정적 메서드도 Java에서 부를 수 있다. `KLiveActivityNotificationEffect`, `sync`, `from`은 Compose 상태(`KLiveActivityState`, `KLiveActivity`)를 받으므로 Kotlin 전용이다.

```java
KLiveActivityNotification.Builder builder = new KLiveActivityNotification.Builder(R.drawable.ic_stat_delivery, "배달 중", "도착까지 12분");
builder.setShortText("12분");
builder.setProgress(0.4f);
builder.setColor(0xFF30D158);
KLiveActivityNotifications.notify(context, 7, "live", builder.build());
```

### 로딩과 진행

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KLoadingIndicator` | `KLoadingStyle.Dots`(점 튀기기), `Bars`(물결 막대), `Morph`(도형 모핑, 기본), `Orbit`(궤도), `Pulse`(퍼지는 고리). '애니메이션 삭제'면 멈춘 모래시계 아이콘과 "불러오는 중…" 글자로 바뀐다 | `style`, `contained`(표면 원판 위에 올림), `label` |
| `KProgressBar`, `KProgressRing` | 용수철로 따라가는 진행 표시. `wave`를 켜면 액체가 차오르듯 출렁이고, `progress = null`이면 진행 정도를 모르는 상태를 보여 준다 | `progress`, `wave`, `thickness` |
| `KWavyProgressBar`, `KWavyProgressRing` | 진행된 부분은 물결, 남은 트랙은 직선인 Material 3 Expressive 진행 표시. 진행이 1.5초 멈추거나 '애니메이션 삭제'면 물결이 잦아들어 평평해진다. 진행 값은 람다로 받아 그리기 단계에서만 읽고, 부드럽게 채우려면 `animateFloatAsState`로 넘긴다. `progress` 없는 오버로드는 진행 정도를 모를 때 쓴다 | `progress: () -> Float`, `color`, `trackColor`, `look = KWavyProgressLook`(`thickness`, `amplitude`, `wavelength`, `gap`), `stopIndicator` |
| `KSegmentedProgressBar`, `KBufferProgressBar`, `KStepProgressBar` | 스토리식 칸 막대, 미리 받은 구간이 보이는 막대, 단계 점이 있는 막대. 단계 막대는 TalkBack에서 "5단계 중 2단계"처럼 읽힌다. 모두 RTL에서 오른쪽부터 찬다 | `segments`, `buffer`, `steps` |
| `Modifier.borderSpinner` | 빛 한 줄기가 꼬리를 끌며 테두리를 따라 돈다. 둘레 길이를 따라 같은 속도로 움직여 긴 카드의 모서리에서 빨라지지 않는다. 꺼져 있으면 시계도 멈춘다 | `active`, `shape`, `periodMs` |
| `Modifier.skeleton`, `KSkeletonText` | 불러오는 동안 빛이 흐르는 자리 표시 | `visible`, `style`(`KSkeletonStyle.Shimmer`, `Pulse`) |
| `KSkeletonListItem`, `KSkeletonCard`, `KSkeletonAvatar` | 스켈레톤 프리셋. 목록 행 프리셋은 `KListItem`과 높이, 여백이 같아 불러온 뒤 내용이 튀지 않는다 | `leading`, `lines` |
| `KRefreshBox` | 맨 위에서 당기면 콘텐츠가 저항감 있게 내려오고 표시가 차오른다. 기준 거리를 넘으면 햅틱이 오고, 놓으면 새로 고친다. TalkBack에서는 "새로 고침" 동작으로 제공한다 | `indicator`(물방울 `KRefreshIndicator.Drop`이 기본, 원 화살표 `Arrow`, `Dots`), `threshold`, `indicatorTop` |

```kotlin
KRefreshBox(refreshing, onRefresh = ::reload) {
    LazyColumn {
        if (loading) items(6) { KSkeletonListItem() } else items(mails) { KListItem(it.subject) }
    }
}
KProgressRing(0.62f, Modifier.size(64.dp), wave = true) { Text("62%") }
KCard(Modifier.borderSpinner(active = syncing, shape = RoundedCornerShape(24.dp))) { Text("동기화 중") }
```

### 결과와 빈 화면

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KResultMark`, `KResultDialog` | `KResult.Loading`이면 링이 돌고, 결과로 바뀌면 원이 닫힌 뒤 체크, ×, 느낌표가 획 순서대로 그려진다. 성공이면 파티클이 튄다 | `state`(`Loading`, `Success`, `Failure`, `Warning`) |
| `KEmptyState`, `KEmptyIcon` | 빈 목록, 오프라인, 오류 화면. 원판 위 그림이 천천히 떠 있다 | `art = { KEmptyIcon(KEmptyIconKind.Offline) }`(`NoResults`, `Offline`, `EmptyInbox`, `Error`, `NoPermission`, `Search`, `Success`, `Maintenance`), `action` |
| `KPermissionPrompt` | 권한이 없어 기능을 쓸 수 없는 자리에 놓는 안내. `KEmptyState` 위에 상태에 맞는 문구와 버튼을 얹는다. 권한을 직접 요청하지 않고 버튼만 호스트에 알린다 | `status`(`KPermissionStatus`), `onRequest`, `onOpenSettings`, `title`, `message`, `alternativeLabel`, `onAlternative`, `compact` |
| `KHaptics`, `rememberKHaptics()` | 키트와 같은 규칙의 햅틱. 새 상수가 없는 옛 기기에서는 느낌이 비슷한 상수로 바꿔 낸다. `LocalKineticaHaptics provides false`로 앱 전체에서 끈다 | `perform(KHapticType.Selection, Tick, Success, Warning, Error, Edge, LongPress)` |

```kotlin
KResultDialog(paid, KResult.Success, "결제했어요", onDismissRequest = { paid = false })
KEmptyState("검색 결과가 없어요", message = "다른 단어로 찾아보세요", art = { KEmptyIcon(KEmptyIconKind.Search) })
val haptics = rememberKHaptics()
KButton("완료", onClick = { haptics.perform(KHapticType.Success) })
```

1.0.0-alpha08부터(미공개) `KPermissionPrompt`가 들어간다. 버튼은 상태마다 다르다. `NotRequested`와 `Denied`는 요청 버튼 하나, 시스템 창이 더는 뜨지 않는 `PermanentlyDenied`는 앱 설정 열기 버튼 하나, Android 14의 '선택한 사진만 허용' 같은 `Partial`은 요청과 설정 버튼 둘이고, `Granted`면 아무것도 그리지 않는다. 상태는 `KPermissionStatus.of(granted, requestedBefore, shouldShowRationale)`로 고른다. 요청한 적이 있는데 `shouldShowRationale`이 false면 `PermanentlyDenied`로 보므로, `requestedBefore`는 권한 창에서 실제로 거절 결과를 받았을 때만 true로 기록한다. 뒤로 가기로 창을 닫아도 rationale이 false로 올 수 있기 때문이다. `onOpenSettings`를 주지 않으면 `Context.kOpenAppSettings()`가 이 앱의 '앱 정보' 화면을 열고, 그 화면이 없는 기기에서는 시스템 설정 첫 화면을 연다. 둘 다 열지 못하면 false를 돌려준다. 인텐트만 필요하면 `kAppSettingsIntent(packageName)`을 쓴다. 기본 문구는 권한 종류를 모르는 일반 문장이라 '카메라'처럼 무엇인지 넣은 문구로 바꾸는 편이 좋다.

가로 화면의 낮은 시트처럼 세로 자리가 좁으면 `compact = true`를 준다. 그림을 빼고 글자와 간격을 줄이며, 버튼이 한 줄에 다 들어가면 주 버튼을 끝 쪽에 두고 나란히 놓는다. 다 들어가지 않으면 보통 크기처럼 세로로 쌓는다.

```kotlin
KPermissionPrompt(
    status = cameraStatus,
    onRequest = { launcher.launch(Manifest.permission.CAMERA) },
    title = "사진을 찍으려면 카메라가 필요해요",
    message = "문서를 찍어 바로 스캔해요. 찍은 사진은 기기에만 저장돼요.",
    alternativeLabel = "갤러리에서 고르기",
    onAlternative = ::pickFromGallery,
)
```

'애니메이션 삭제' 설정에서는 토스트와 배너가 바로 나타나고 사라지며, 로딩 표시는 멈춘 아이콘과 글자로, 테두리 로딩은 고르게 칠한 테두리로 바뀐다.

## 데이터 표시

### 차트

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KLineChart` | 선이 그려지며 나타나고, 손가락을 대고 옆으로 움직이면 값 말풍선이 따라온다. 데이터가 바뀌면 이전 모양에서 부드럽게 바뀐다. 채우기를 주면 영역처럼 보인다 | `points` 또는 `series: List<ChartSeries>`, `labels`, `fill`, `smooth`, `valueFormatter` |
| `KBarChart` | 막대가 차례로 자라고 누르면 강조된다 | `values`, `labels`, `orientation`(`KBarOrientation.Vertical`, `Horizontal`) |
| `KAreaChart` | 여러 계열 영역 차트. `stacked = true`(기본)면 아래부터 쌓고 띠 사이에 2dp 틈을 비우며, `false`면 계열마다 선 아래를 옅게 채워 겹친다 | `series`, `stacked` |
| `KMultiBarChart` | 여러 계열 막대. 음수 값은 `Grouped`에서만 그릴 수 있다 | `mode`(`KBarMode.Stacked`, `Grouped`) |
| `KDonutChart` | 조각을 누르면 튀어나오며 가운데에 값을 보여 준다 | `slices: List<ChartSlice>`, `center` |
| `KPieChart` | 조각 안에 8% 이상인 조각의 비율을 적고, 누르면 조각이 튀어나온다. 넓은 자리에서도 320dp를 넘지 않는다 | `showPercent`, `legend` |
| `Sparkline` | 줄 안에 넣는 작은 선 그래프 | `points`, `fill` |
| `ActivityRings` | Apple Watch식 활동 링. 목표를 넘으면 겹쳐 돈다 | `rings: List<ActivityRing>` |
| `KHeatmap`, `KCalendarHeatmap` | 행×열 격자 히트맵과 요일×주 달력 히트맵(잔디). 달력 히트맵은 기간이 길면 가로로 스크롤하고 처음에 최근 주를 보인다 | `colors`, `maxCell`, `legend` |
| `KGauge` | 반원(`KGaugeShape.Semicircle`)이나 270도 원호(`Arc`) 게이지. `KGaugeSegment`로 구간 색과 이름을 주면 트랙에 구간을 옅게 깔고 지금 구간 색으로 채운다. 360dp를 넘지 않는다 | `range`, `segments` |
| `KStatCard` | 제목, 큰 값, 변화율, 스파크라인을 담은 숫자 카드. 값은 자릿수가 굴러가며 바뀐다. 변화율에는 화살표와 부호를 붙이고, `increaseIsGood = false`면 오를 때 빨간색으로 칠한다 | `change`, `trend`, `caption`, `increaseIsGood` |

어느 차트를 쓸지 고를 때는 이렇게 나눈다. 계열 하나의 흐름은 `KLineChart`, 여러 계열의 합과 비중은 `KAreaChart`, 막대 하나짜리는 `KBarChart`, 여러 계열 막대는 `KMultiBarChart`다.
가운데에 합계를 크게 보일 때는 `KDonutChart`, 비율 자체가 중요하고 조각이 다섯 개 안팎이면 `KPieChart`를 쓴다. 모두 같은 `ChartSeries`와 `ChartSlice`를 받는다.

차트 색은 `KChartPalettes`를 앞에서부터 차례로 쓴다. `categorical(surface)`는 색각 이상에도 이웃 색이 구별되는 8색(밝은 표면, 어두운 표면 따로), `sequential(surface, levels)`는 크기 단계 색,
`Good`, `Warning`, `Serious`, `Critical`은 상태 색이다. 계열이 8개를 넘으면 돌려 쓰지 말고 작은 것을 '기타'로 묶는다. 계열이 둘 이상이면 범례가 붙어 색만으로 구별하지 않게 한다.
예전부터 있던 `KChartDefaults.Palette`도 그대로 쓸 수 있지만, 새 화면에는 표면 밝기에 맞춰 고르는 `KChartPalettes`를 권한다.

```kotlin
val colors = KChartPalettes.categorical(KineticaTheme.surface)
KLineChart(points = listOf(3f, 5f, 4f, 8f, 6f), Modifier.fillMaxWidth().height(160.dp), labels = listOf("월", "화", "수", "목", "금"))
KAreaChart(listOf(ChartSeries(app, colors[0], "앱"), ChartSeries(web, colors[1], "웹")), Modifier.height(200.dp), labels = days)
KMultiBarChart(listOf(ChartSeries(app, colors[0], "앱"), ChartSeries(web, colors[1], "웹")), Modifier.height(200.dp), labels = days, mode = KBarMode.Grouped)
KDonutChart(listOf(ChartSlice(42f, "식비", colors[0]), ChartSlice(18f, "교통", colors[1])), Modifier.size(200.dp))
KStatCard("이번 주 방문", "12,480", change = 0.124f, trend = app, caption = "지난주 대비")
KGauge(72f, label = "배터리", segments = listOf(KGaugeSegment(20f, KChartPalettes.Critical), KGaugeSegment(100f, KChartPalettes.Good)))
```

TalkBack은 차트를 표로 읽는다. 영역 차트와 여러 계열 막대는 가로 항목 하나를 한 행으로 두고 '1월: 앱 3, 웹 5, 합계 8'처럼 계열 값과 합계를 차례로 읽으며 행 번호를 알린다.
히트맵은 행과 열 번호가 있는 표로 읽고, 파이는 조각마다 값과 비율을 읽는다. 행에서 두 번 탭하면 그 항목의 말풍선을 연다.

아래 축 이름은 가장 긴 이름과 간격이 들어가도록 건너뛰며 놓는다. 그래서 600dp, 840dp 폭에서는 더 많은 이름이, 좁은 화면이나 글자 2배에서는 적은 이름이 보인다. 히트맵 칸은 폭에 맞춰 `maxCell`까지만 커진다.

RTL에서의 방향은 다음과 같다.

- 시간 축이 있는 차트(`KLineChart`, `KBarChart`, `KAreaChart`, `KMultiBarChart`, `KHeatmap`, `KCalendarHeatmap`)는 RTL에서도 왼쪽이 처음이고 오른쪽이 최근이다. 아랍어와 히브리어 앱의 시계열 그래프도 대부분 왼쪽에서 오른쪽으로 읽고, 숫자도 왼쪽부터 쓰기 때문이다. 범례와 말풍선 글자는 앱 방향을 따른다.
- 원 그래프(`KPieChart`, `KGauge`)는 시계와 계기판 관례대로 방향을 바꾸지 않는다.
- 단계의 흐름(`KTimeline` 가로, `KStepIndicator`, `KWizard`)과 달력(`KWeekStrip`, 기간 다이얼로그의 달력)은 읽는 방향을 따라 RTL에서 오른쪽부터 놓고, 마법사는 진행 방향 반대로 밀려 들어온다.
- 키패드 숫자 배치는 전화 키패드 관례대로 바꾸지 않고, 지우기 키 화살표만 뒤집는다.

### 차트 더 보기

> 1.0.0-alpha08부터 들어간다(미공개).

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KRadarChart` | 축 3~12개 방사형 차트. 계열마다 반투명 채움과 선, 눈금 고리, 축 이름. 축을 누르면 값 말풍선 | `axes`, `series: List<KRadarSeries>`, `maxValue`, `minValue`, `rings`, `onSelectAxis` |
| `KTreemap` | 값에 비례한 squarified 사각형 분할. 들어갈 때만 이름과 값, 누르기와 선택 강조 | `items: List<KTreemapItem>`, `selectedKey`, `onItemClick`, `colors`, `valueFormatter` |
| `KCandlestickChart` | 시가, 고가, 저가, 종가 캔들과 거래량. 가로로 옮기기, 두 손가락 확대, 길게 눌러 십자선 | `candles: List<KCandle>`, `state = rememberKCandlestickState()`, `showVolume`, `risingColor`, `fallingColor`, `priceFormatter` |
| `KReviewSummary` | 평균 별점, 리뷰 수, 점수별 분포 막대. 막대를 눌러 점수로 거르기 | `average`, `reviewCount`, `distribution`(높은 점수부터), `selectedStars`, `onFilter` |

- `KRadarChart`: 12시 방향부터 시계 방향으로 축을 놓는다(RTL에서도 같음). `maxValue`를 비우면 데이터 최댓값을 덮는 깔끔한 값으로 정한다.
  처음 보일 때 계열이 차례로 가운데에서 펼쳐지고, 값이 바뀌면 이전 모양에서 부드럽게 바뀐다. TalkBack은 요약 뒤에 계열마다 축별 값과 가장 높은 축을 읽는다.
- `KTreemap`: 항목은 `KTreemapItem(key, label, value, color)`. 선택은 키로 넘긴다(`selectedKey`). 0인 항목은 그리지도 읽지도 않는다.
  칸에 이름과 값이 다 들어가지 않으면 작은 이름만, 그것도 안 되면 비운다. RTL에서는 큰 항목이 오른쪽 위에 온다. TalkBack은 큰 항목부터 목록으로 '이름: 값, 비율'을 읽는다.
- `KCandlestickChart`: `KCandlestickState`가 보이는 범위를 기억한다(회전 뒤에도 유지, `scrollToEnd()`, `isAtEnd`). 처음에는 최근 기간이 오른쪽 끝에 붙고 새 기간이 오면 따라간다.
  그리기 비용은 보이는 기간 수에 비례하므로 수천 개도 괜찮다. 가격 눈금은 보이는 범위로 자동으로 고른다.
  TalkBack은 기간 요약을 읽고, 다음 칸의 '이전 항목', '다음 항목' 동작으로 기간을 하나씩 옮긴다(화면에도 십자선을 띄움).
  국내 주식처럼 오르면 빨강, 내리면 파랑으로 하려면 `risingColor`, `fallingColor`를 바꾼다(기본은 초록과 빨강).
- `KReviewSummary`: `distribution`은 높은 점수부터. 비율은 합이 100%가 되게 반올림한다. `onFilter`가 없으면 TalkBack이 한 번에 요약을 읽고,
  있으면 점수 줄마다 따로 읽으며 두 번 탭으로 거른다. 폭 300dp 미만이면 위아래, 넘으면 나란히 놓는다.

### 그 밖의 데이터 블록

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KTimeline` | 점과 선으로 잇는 타임라인. 지금 단계 점은 숨 쉬듯 퍼진다 | `items: List<KTimelineItem>`(`KTimelineStatus.Done`, `Current`, `Upcoming`, `Error`), `orientation`(`Vertical`, `Horizontal`) |
| `FlipDigits`, `FlipClock`, `rememberCountdown` | 기계식 플립 카드 숫자. 바뀐 자리만 위 반쪽이 접혀 내려간다. 남은 시간을 글자로 바꿀 때는 `countdownText(ms)` | `showSeconds`, `is24Hour` |
| `KProfileHeader` | 커버 위에 아바타를 겹친 프로필 머리. 숫자 칸과 버튼 줄이 있고 스크롤에 따라 접힌다 | `stats: List<KProfileStat>`, `actions`, `collapse` |
| `KPriceTag`, `KPricingCard`, `KBillingPeriodToggle` | 할인율과 취소선 정가가 있는 가격표, 추천 배지가 걸리는 요금제 카드(라디오), 월간과 연간 전환. `KPriceDefaults.format`, `discountPercent` 도우미가 있다 | `originalPrice`, `recommendedLabel`, `yearlyBadge` |

```kotlin
KTimeline(listOf(
    KTimelineItem("주문 접수", time = "10:02", status = KTimelineStatus.Done),
    KTimelineItem("배송 중", status = KTimelineStatus.Current),
    KTimelineItem("도착"),
))
val left by rememberCountdown(saleEndsAt)                       // 남은 ms
FlipDigits(countdownText(left))
KPricingCard("프로", "₩9,900", selected = plan == "pro", onSelect = { plan = "pro" }, period = "월", recommendedLabel = "추천")
```

'애니메이션 삭제' 설정에서는 차트가 처음부터 최종 모양을 그리고, 게이지와 단계 표시는 바로 옮겨 가며, 타임라인의 지금 단계 점과 금액 입력 커서는 움직이지 않는다. 마법사는 옅어지기만 한다.
반복 애니메이션(타임라인 점, 커서)은 화면에 보이는 동안만 돈다.

### 화면 구성과 데이터 표

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KBentoGrid`, `KBentoCell` | 1x1, 2x1, 1x2, 2x2처럼 크기가 다른 칸을 앞쪽 빈 자리부터 채우고, 남은 구멍은 옆 칸을 늘려 메우는 소개 격자. 받은 폭에 맞춰 열 수가 늘고 RTL에서는 좌우가 바뀐다. 칸마다 높이를 한 번 재므로 칸 안에 게으른 목록을 바로 넣지 않는다 | `columns`(null이면 폭에 맞춤), `minCellWidth`, `maxColumns`, `rowHeight`, `spacing`, `fillGaps`, `animateAppear`, 칸의 `span`(`KBentoSpan.Small`, `Wide`, `Tall`, `Large`), `onClick` |
| `KCommandPalette` | Ctrl+K로 여는 명령 검색 판. 묶음별 명령과 단축키 키캡, 최근 명령, 맞은 글자 강조, 한글 초성 검색(`ㅅㅈ`으로 `새 주문`), 방향키 이동과 Enter 실행, Esc 닫기, 결과 없음 화면이 있다. 넓은 창은 가운데, 좁은 창은 위쪽 판이다. TalkBack에는 결과 수를 알린다 | `state = rememberKCommandPaletteState()`, `sections: List<KCommandSection>`, `KCommand(id, title, onRun, subtitle, icon, shortcut, keywords, enabled)`, `Modifier.commandPaletteShortcut(state)`, `state.handleShortcut(event)` |
| `KDataTable` | 열 머리를 눌러 정렬하고, 첫 열을 고정한 채 나머지를 머리와 함께 가로로 밀며, 체크박스로 행을 고르는 데이터 표. 행은 지연 구성하므로 높이가 정해진 곳에 둔다. TalkBack은 표로 읽고 정렬 상태도 읽는다 | `rows`, `columns: List<KTableColumn<T>>`(`KTableColumn.text(...)`, `width`, `weight`, `numeric`, `comparator`, `cell`), `key`, `state = rememberKDataTableState()`, `selectable`, `frozenFirstColumn`, `onRowClick` |

### 업무 도구

> 1.0.0-alpha08부터 들어간다(미공개).

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KTreeView` + `rememberKTreeState` | 파일 탐색기 같은 계층 목록. 펼친 노드만 LazyColumn에 늘어놓고, 세 상태 체크박스와 키보드 탐색을 지원한다 | `roots`, `key`, `children`, `label`, `state`, `checkable`, `guides`, `toggleOnClick`, `onSelect`, `leading`, `trailing` |
| `KKanbanBoard` | 열을 가로로 늘어놓고 카드를 길게 눌러 같은 열 안이나 다른 열로 옮기는 칸반 보드 | `columns`(`KKanbanColumn`), `cardKey`, `onMove(cardKey, toColumn, toIndex)`, `columnWidth`, `onCardClick`, `cardShape`, `card` |
| `KDayTimeline` | 하루 일정 보기. 시간 눈금, 겹침 일정 나란히 놓기, 지금 시각 선, 빈 시간 길게 눌러 새 일정 | `events`(`KDayEvent`), `startHour`, `endHour`, `hourHeight`, `showNow`, `scrollToNow`, `onEventClick`, `onLongPressTime`, `clock` |
| `KMentionInput` + `rememberKMentionInputState` | @ 같은 트리거로 사람이나 주제 제안 팝업을 띄우고, 고른 멘션을 한 덩어리 토큰으로 넣는 입력란 | `state`, `suggestions(trigger, query)`, `triggers`, `placeholder`, `onMentionsChange`, `maxLines`, `maxSuggestions` |

**KTreeView.** 노드 타입은 자유롭다. `key`와 `children` 람다로 키와 자식을 꺼낸다. 펼침, 선택, 체크는 `KTreeState`가 키로 기억하고 회전 뒤에도 남으며, 트리에서 사라진 키는 다음 구성에서 지운다. 체크는 잎 노드 키만 저장하고 부모 상태(켜짐, 꺼짐, 일부)는 계산한다. 하드웨어 키보드는 목록에 초점을 두고 위아래로 옮기며, 오른쪽은 펼치기 또는 첫 자식, 왼쪽은 접기 또는 부모, Enter는 선택, 스페이스는 체크다(RTL에서는 좌우가 바뀐다). TalkBack은 행마다 '펼침, 수준 2, 3개 중 1번째'처럼 읽고 펼치기, 접기 동작을 준다. 높이가 정해진 곳에 둔다.

```kotlin
val tree = rememberKTreeState()
KTreeView(files, key = { it.path }, children = { it.children }, label = { it.name }, Modifier.height(400.dp), tree, onSelect = { open(it) })
```

**KKanbanBoard.** 보드는 데이터를 바꾸지 않는다. 놓으면 `onMove`를 한 번 부르고, `toIndex`는 옮긴 뒤 그 열 목록의 번호다. 끄는 동안 데이터는 그대로이고 떠 있는 사본과 강조색 놓을 자리 선만 그린다. 보드와 열 가장자리 가까이 끌면 자동 스크롤하고, 터치가 취소되면 원래 자리로 돌아간다. 카드마다 TalkBack 동작(왼쪽 열로, 오른쪽 열로, 위로, 아래로)과 Alt+방향키가 있다. 모든 열이 `columnWidth` 이상 들어가는 넓은 화면에서는 폭을 나눠 열을 다 보인다. 높이가 무한하면 480dp로 그린다.

**KDayTimeline.** 시간이 겹치는 일정은 겹침 묶음마다 열을 나눈다. 아주 짧은 일정도 최소 높이로 그리므로 겹침은 그려지는 높이로 판단한다. 지금 시각 선은 1분마다 옮기고 화면 밖이면 멈춘다. 빈 시간을 길게 누르면 15분 단위로 내린 시각을 주고, TalkBack에서는 시간 눈금마다 '9:00 AM에 새 일정' 동작이 있다. 자정을 넘는 일정은 그날 끝까지로 자르고, 0분 일정은 최소 높이로 그린다. 블록은 '제목, 오전 9:00부터 오전 10:30까지'처럼 읽으며 기기의 12시간, 24시간 설정을 따른다.

**KMentionInput.** 트리거는 글 맨 앞이나 공백 뒤에서만 열린다. 고른 멘션은 `@이름` 뒤에 공백을 붙여 넣고, 강조색 글과 옅은 바탕으로 칠한다. 지우기 키로 멘션을 건드리면 통째로 지워지고 안에 글을 넣으면 평범한 글이 된다. 팝업은 입력란 초점을 가져가지 않으며 키보드에서 위아래, Enter나 Tab, Esc가 된다. `modifier`는 입력란 자체에 붙는다.

## 미디어와 소셜

### 미디어

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KMiniPlayer` | 아래에 떠 있는 재생 막대를 누르거나 위로 끌면 전체 화면 플레이어로 커지고, 앨범 아트가 이어지며 커진다. 아래로 끌거나 뒤로 가기로 접는다 | `rememberKMiniPlayerState()`, `artwork`, `collapsed`, `expanded`(진행도 `() -> Float`를 받음), `barBottomPadding` |
| `KMiniPlayerBar`, `KMiniPlayerFullScreen` | 막대와 전체 화면을 나눈 미니 플레이어. 막대는 캡슐 없이 내용만 그리므로 `KFloatingTabBar`의 `accessory`처럼 다른 컴포넌트 안에 넣는다. 펼치면 막대가 놓인 자리에서 앨범 아트가 커지고, 접으면 그 자리로 돌아간다 | 같은 `KMiniPlayerState`를 함께 넘긴다 |
| `PlayPauseIcon`, `MenuCloseIcon`, `PlusCloseIcon` | 모양이 매끄럽게 바뀌는 아이콘 | `playing`, `open` |
| `KImageViewer` + `Modifier.imageViewerSource` | 전체 화면 사진 뷰어. 썸네일에서 커지며 열리고, 핀치로 1~5배 확대, 두 번 탭 확대, 위아래로 끌어 닫기를 지원한다. 확대한 사진이 가장자리에 닿은 뒤 바깥쪽으로 더 끌면 옆 사진으로 넘어간다 | `rememberKImageViewerState()`, `images: List<Painter>` 또는 `pageCount` + `content`, `caption`, `closeIcon`(`Close`, `Back`), `topActions`, `bottomBar` |
| `BeforeAfterSlider` | 두 이미지를 겹쳐 놓고 가운데 손잡이를 끌어 비교한다. 가로 드래그만 받아 세로 스크롤을 막지 않는다 | `initial` 또는 `position`과 `onPositionChange`(호스트가 위치를 들고 있을 때) |
| `KOnboarding` + `OnboardingPage` | 첫 실행 안내. 그림이 시차를 두고 따라오고 배경색이 섞이며, 마지막 페이지에서 버튼이 '시작하기'로 늘어난다 | `pages`, `onFinish` |
| `LikeButton`, `KRating` | 하트 좋아요는 누르면 하트가 튀며 입자가 터지고 숫자가 굴러간다 | `liked`, `count` |

`KImageViewer`의 Painter는 `intrinsicSize` 비율대로 맞춰 그리고, `BrushPainter`처럼 크기가 없으면 화면 전체를 채운다. 열린 채 목록이 비면 바로 닫히고, 상태 없는 버전(`KImageViewer(images, startIndex, onDismiss)`)은 `onDismiss`를 부른다.
`topActions`는 위 바 끝 쪽(선택 토글 등), `bottomBar`는 아래쪽 화면 폭 전체(필름 줄, 완료 버튼 등) 슬롯이고 둘 다 지금 페이지를 받는다. `bottomBar`를 주면 페이지 인디케이터는 빠지고, `caption`도 주면 설명 카드가 그 위에 놓인다. 두 슬롯은 한 번 탭으로 바를 숨기거나 끌어서 닫을 때 다른 바와 함께 옅어지고, 숨는 동안 터치와 TalkBack에서 빠진다. 슬롯 안 버튼에 `Modifier.viewerChrome(shape)`을 쓰면 닫기 버튼과 같은 글래스 면과 흰 사진 위 대비 처리를 받는다. 상태 없는 판은 사진만 받는 짧은 판이라 이 슬롯이 없다.
사진 뷰어, 펼친 미니 플레이어, 온보딩은 떠 있는 동안 시스템 바 아이콘을 배경에 맞게 바꾸고 닫으면 되돌린다.

```kotlin
val viewer = rememberKImageViewerState()
Row { photos.forEachIndexed { i, p -> Image(p, null, Modifier.size(96.dp).imageViewerSource(viewer, i).clickable { viewer.open(i) }) } }
KImageViewer(viewer, photos)

// 사진 고르기의 크게 보기: 뒤로 화살표, 위 바의 순서 표시, 아래 필름 줄과 완료 버튼
KImageViewer(
    viewer,
    photos,
    closeIcon = KImageViewerCloseIcon.Back,
    topActions = { page ->
        Box(Modifier.size(44.dp).viewerChrome(CircleShape), contentAlignment = Alignment.Center) {
            KSelectionBadge(orderOf(page), onClick = { toggle(page) })
        }
    },
    bottomBar = { page -> Filmstrip(page, onPick = viewer::open) },
)

val player = rememberKMiniPlayerState()
Box(Modifier.fillMaxSize()) {
    KMiniPlayer(
        player,
        artwork = { Box(Modifier.fillMaxSize().background(Color(0xFFFF7A45))) },
        collapsed = { Text("지금 재생 중") },
        expanded = { PlayPauseIcon(playing, Modifier.size(48.dp)) },
    )
}
```

### 사진 고르기 격자

> 1.0.0-alpha08부터 들어간다(미공개).

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KMediaGridCell` | 정사각형 썸네일 칸. 그림은 `thumbnail` 슬롯에 호스트가 그리므로 이미지 라이브러리에 기대지 않는다. 고르는 화면에서는 칸 전체가 체크박스가 되어 구석에 순서 번호나 체크를 그리고, 고르면 그림이 살짝 안으로 줄어든다 | `selected`, `order`, `selectionMode`, `blockedReason`, `onBlockedClick`, `onLongClick`, `blurred`, `durationMillis`, `favorite`, `typeIcon`, `typeLabel`, `accessory`, `onAccessoryClick`, `accessoryLabel`, `accessoryAlignment`, `accessibilityActions` |
| `KMediaGrid` | 날짜 머리글로 나눈 사진 격자. 열 수는 폭에 `minCellWidth` 칸이 들어가는 만큼이고 `minColumns`~`maxColumns`로 맞춰, 폰 세로는 3열이고 펼친 폴더블과 태블릿은 더 많다. 머리글은 위 여백 바로 아래에 붙고, 고르기를 켜면 길게 누른 채 끌어 여러 칸을 한꺼번에 고른다. 첫 묶음 앞과 마지막 묶음 뒤에 모든 열을 차지하는 칸을 둔다 | `sections`, `key`, `isSelected`, `onSelectedChange`, `stickyHeaders`, `sectionHeader`, `sectionSelectAll`, `selectionCapacity`, `onSelectAllLimited`, `header`, `footer`, `minCellWidth`, `minColumns`, `maxColumns` |
| `KMediaSection` | 격자의 한 묶음. `byDay`, `byMonth`가 찍은 시각으로 묶고, 머리글은 '오늘', '어제', '11월 28일 금요일', '2026년 11월'처럼 기기 언어로 만든다 | `key`, `items`, `dateMillis`, `dateUnit`(`KMediaDateUnit.Day`, `Month`), `title` |
| `KFilmStrip` | 크게 보는 화면 아래의 가로 썸네일 줄. 지금 항목을 테두리로 강조하고, `currentIndex`가 바뀌면 그 항목을 줄 가운데로 스크롤한다. RTL에서는 첫 항목이 오른쪽이다 | `count`, `currentIndex`, `onIndexClick`, `selectionOrder`, `isSelected`, `key`, `itemSize`, `currentScale` |
| `KMediaSelectionState`, `rememberKMediaSelectionState` | 고른 순서를 지키는 선택 상태. 푼 항목 뒤의 번호는 하나씩 당겨진다 | `limit`, `toggle`, `setSelected`, `orderOf`, `isFull`, `remaining`, `keys` |

```kotlin
val selection = rememberKMediaSelectionState<Long>(limit = 10)
KMediaGrid(
    KMediaSection.byDay(photos) { it.takenMillis },
    key = { it.id },
    contentPadding = PaddingValues(top = 56.dp),
    isSelected = { selection.isSelected(it.id) },
    onSelectedChange = { photo, on -> selection.setSelected(photo.id, on) },
    selectionCapacity = { selection.remaining },
    footer = { LoadMoreRow() },
) { photo ->
    KMediaGridCell(
        { selection.toggle(photo.id) },
        photo.label,
        selected = selection.isSelected(photo.id),
        order = selection.orderOf(photo.id),
        durationMillis = photo.videoMillis,
        blockedReason = if (selection.isFull) "10장까지 고를 수 있어요" else null,
        onAccessoryClick = { openViewer(photo) },
        accessoryLabel = "크게 보기",
        accessory = { ExpandMark() },
    ) {
        Image(photo.thumb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}
```

- 끌어 고르기는 누른 칸부터 손가락 아래 칸까지를 고르고, 누른 칸이 이미 골라져 있으면 한꺼번에 푼다. 끌다 되돌아오면 지나쳤던 칸은 원래대로 돌아가고, 격자 위아래 끝에서는 저절로 스크롤한다. 머리글에는 그 묶음 전체를 고르고 푸는 표시가 붙는다. 길게 누르기를 격자가 쓰므로 고르기를 켠 격자의 칸에는 `onLongClick`을 주지 않는다. 다 채워 더 고를 수 없을 때는 `onSelectedChange`에서 무시하면 되고, `KMediaSelectionState.setSelected`는 이때 바꾸지 않고 false를 돌려준다.
- `blockedReason`은 고르지 않은 칸만 흐리게 막고 TalkBack이 선택 상태 뒤에 그 까닭을 읽는다. 이미 고른 칸은 막지 않아 다 채운 뒤에도 풀 수 있다. `onBlockedClick`이 null이면 막힌 칸은 누를 수 없다. `blurred`는 Android 12 이상에서 블러로, 그 아래에서는 어두운 덮개로 내용을 가린다. `durationMillis`는 한 시간 미만이면 "1:05", 넘으면 "1:02:03"으로 쓴다.
- `stickyHeaders`가 켜져 있으면 지금 묶음의 머리글은 `contentPadding`의 위 여백 바로 아래에 붙고, 다음 묶음 머리글이 올라오면 밀려 올라간다. 반투명 상단 바를 격자 위에 겹쳐 그리고 바 높이만큼 위 여백을 주면 사진은 바 뒤로 지나가고 머리글은 바 아래에 남는다. 위아래 끝에서 저절로 스크롤하는 띠도 여백 안쪽에서 잰다. `modifier`는 격자와 붙은 머리글을 함께 감싼 틀에 붙는다.
- `header`와 `footer`는 모든 열을 차지하는 칸이라 최근 앨범 줄이나 더 불러오기 표시를 둔다. 묶음 머리글을 직접 그릴 때는 `sectionHeader`를 쓴다.
- 머리글의 모두 고르기는 고르지 않은 항목을 앞에서부터 `selectionCapacity`만큼만 고른다. `KMediaSelectionState.remaining`을 넘기면 된다. 다 고르지 못하면 `onSelectAllLimited(selected, skipped)`를 부르고, 이 콜백이 없으면 TalkBack에 고른 수와 더 고를 수 없다는 말을 알린다. `sectionSelectAll = false`면 모두 고르기 표시를 붙이지 않는다.
- `accessory`와 `onAccessoryClick`을 함께 주면 칸 구석(기본은 아래 끝)에 작은 단추를 둔다. 보이는 크기와 상관없이 누르는 자리는 48dp이고, 눌러도 칸을 고르지 않으며 막힌 칸에서도 눌린다. TalkBack은 단추에 따로 멈추지 않고 칸의 사용자 정의 동작(`accessoryLabel`, 기본 '더보기')으로 같은 일을 한다. `accessibilityActions`로 동작을 더 달 수 있고, 모두 합쳐 32개를 넘는 동작은 버린다. 아래 구석에 단추가 있으면 동영상 길이와 즐겨찾기 표시는 그 자리를 비켜 그린다.
- `KFilmStrip(currentScale = 1.2f)`는 지금 보는 항목을 그만큼 키운다(1.0~1.5). 키운 몫만큼 간격과 줄 높이를 미리 넓혀 두어 지금 항목이 바뀌어도 이웃이 밀리지 않고, '애니메이션 삭제'가 켜져 있으면 움직임 없이 바뀐다.
- TalkBack은 칸을 `contentDescription` 뒤에 '선택됨, 2번째'나 '선택 안 됨'으로, 필름 줄 항목은 '12개 중 3번째'와 지금 보는 항목인지까지 읽는다. `selectionMode = false`면 칸은 보통 버튼으로 읽힌다.
- 항목 키, 묶음 키, `rememberKMediaSelectionState`의 키는 문자열이나 숫자처럼 Bundle에 담을 수 있는 값이어야 한다. 그러면 회전이나 접고 펴기 뒤에도 고른 순서가 남는다. 담을 수 없는 키라면 `KMediaSelectionState`를 ViewModel 같은 곳에 직접 만들어 둔다. `limit`이 1보다 작으면 `IllegalArgumentException`을 던진다.

### 사진 편집, 문서 스캐너, 탐색 막대

> 1.0.0-alpha08부터 들어간다(미공개).

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KImageCropper` + `rememberKCropState` | 이미지 자르기. 꼭짓점과 변 손잡이로 틀을 바꾸고, 틀 안이나 밖을 끌어 옮기고, 두 손가락으로 확대한다. 사진은 늘 틀을 덮고, 끄는 동안 넘어간 만큼은 놓으면 용수철처럼 돌아온다. 틀을 줄이고 놓으면 틀이 다시 화면에 꽉 차게 커진다. 끄는 동안 3분할 격자가 진해지고 틀 밖은 어둡게 덮는다 | `image`(`Painter` 또는 `ImageBitmap`), `guidelines`, `frameColor`, `scrimColor`, `contentPadding` |
| `KCropControls` | 자르기 도구 모음. 기울기 다이얼(±45°, `KDialSlider`), 왼쪽으로 90° 돌리기, 비율 칩, 좌우 뒤집기, 되돌리기 | `aspects`(기본 `KCropAspect.Defaults`), `showAngle` |
| `KScannerOverlay` | 카메라 미리 보기 위에 얹는 문서 표시 덮개. 호스트가 넘긴 네 꼭짓점을 반투명 채움, 3dp 테두리, 꼭짓점 점으로 그린다. 그림만 그려 터치는 아래로 지나가고 TalkBack에서도 숨는다 | `quad`(정규화 좌표, null이면 안 그림), `frameAspect`, `scale`(`Fit`, `Fill`), `locked`, `progress`, `smoothingMillis`, `guide` |
| `KQuadEditor` | 찍은 뒤 문서 꼭짓점을 손으로 맞추는 편집기. 끄는 동안 손가락 위에 돋보기가 뜨고, 볼록한 사각형을 꼬이거나 오목하게 만드는 이동은 받지 않는다. 처음부터 잘못 찾은 오목한 모양은 바로잡을 수 있게 어떤 이동이든 받는다. `KZoomCanvas` 안에 두면 확대해도 손잡이와 돋보기가 화면에서 같은 크기다 | `image`, `quad`, `onQuadChange`, `onQuadChangeFinished`, `magnifier` |
| `KSeekBar` | 영상·음악 탐색 막대. 재생 위치와 버퍼, 구간 경계 틈, 경과·남은 시간과 지금 구간 이름을 보여 준다. 끄는 동안 막대가 굵어지고 손잡이 위에 미리 보기가 뜬다 | `positionMillis`, `durationMillis`, `onValueChange`, `onSeekStart`, `onValueChangeFinished`, `bufferedMillis`, `chapters`, `thumbnail`, `stateDescription` |

자르기 상태는 화면 크기와 상관없이 원본 픽셀 좌표로 기억하므로 회전, 접기·펴기, 창 크기 변경 뒤에도 같은 영역이 그대로 보이고, `rememberKCropState`는 프로세스가 다시 시작돼도 남는다. 결과 `KCropResult`는 원본 좌표 `rect`, 90° 회전 수 `quarterTurns`, 미세 회전 `angle`, `flipped`로 이뤄지고, 원본 크기로 나눈 `normalizedRect`도 준다. 다른 해상도 원본에는 `KCropResult.fromNormalized`로 옮긴다. 비트맵은 `ImageBitmap.cropTo(result)`로 자르며, 미리 보기는 작은 판으로 하고 저장할 때 원본을 넘기면 배율에 맞춰 자른다. 결과 픽셀 크기는 안쪽으로 내려서 영역이 원본 끝에 붙어도 가장자리가 투명해지지 않는다. `KCropAspect.ratio`는 약분해 두므로 `ratio(2, 2)`와 `ratio(1, 1)`은 같은 비율이다. 직접 자르려면 `result.mapToOutput(point)`와 같은 변환(가운데를 축으로 90° 회전, 뒤집기, 미세 회전 순서)을 쓰면 된다.
틀 양옆 손잡이 자리는 시스템 제스처에서 빼 두어 화면 가장자리 손잡이를 끌어도 뒤로 가기가 먼저 반응하지 않는다. 키보드는 방향키로 영역을 옮기고 +, - 키로 확대·축소하며, TalkBack은 같은 일과 돌리기, 뒤집기, 초기화를 사용자 정의 동작으로 한다. 자르기 화면은 세로로 끌어도 사진을 옮기므로 세로 목록 안에 두면 그 자리에서는 목록이 스크롤되지 않는다. 목록 안에는 `enabled = false`로 미리 보기만 두고 편집은 `KFullScreenModal`처럼 따로 띄운 화면에서 하는 편이 낫다. 끄는 도중 `enabled`가 꺼지거나 화면이 사라져도 영역은 원본 안으로 맞춰 둔다.

`KScannerOverlay`는 카메라와 인식을 하지 않는다. `quad`는 왼쪽 위, 오른쪽 위, 오른쪽 아래, 왼쪽 아래 순서로, 카메라 프레임을 0..1로 정규화한 좌표다. `frameAspect`와 `scale`을 미리 보기와 같게 주면(CameraX `PreviewView` 기본이면 `Fill`) 덮개가 같은 영역 계산을 해서 문서 위에 겹친다. 호스트가 이미 꼭짓점을 부드럽게 다듬었다면 `smoothingMillis = 0`으로 두 번 늦어지지 않게 한다. 안내 문구, 셔터, 플래시 연출은 호스트가 따로 둔다. '애니메이션 삭제'면 따라가기, 붙기, 색 바뀜이 모두 바로 바뀐다.

`KSeekBar`의 시간은 모두 밀리초 `Long`이다. 끌기 한 번은 `onSeekStart` 한 번, `onValueChange` 여러 번, `onValueChangeFinished` 한 번으로 알리고, 탭과 키보드, TalkBack도 같은 순서로 한 번씩 부르므로 `onSeekStart`에서 재생을 멈추고 끝에서 다시 틀면 된다. 장면 시작 시각 목록은 `KSeekChapter.starts(listOf(0L, 12_000L, 40_000L))`로 바로 구간이 된다. 키보드 좌우 방향키는 `keyStepMillis`(기본 5초)씩, Home과 End는 처음과 끝으로 옮긴다. 위아래 방향키는 값을 바꾸지 않고 초점 이동에 넘긴다. 끄는 도중 `enabled`가 꺼지거나 길이가 0이 되어도 `onValueChangeFinished`를 한 번 불러 짝을 맞춘다. 손을 뗀 뒤에는 플레이어가 고른 위치 가까이(1초 안) 넘길 때까지 고른 위치를 그리고, 1.5초 안에 오지 않으면 받은 위치로 돌아간다. 상태 글자는 초가 바뀔 때만 다시 만든다. 길이가 20초보다 짧으면 길이의 1/20 단위로 촘촘하게 만들되, 재생 중에는 초가 바뀔 때만, 사용자가 옮기거나 위치가 멈추면 그 위치로 바뀐다. TalkBack은 "1분 20초 / 3분"처럼 읽고(`stateDescription`으로 바꿀 수 있다) 구간이 있으면 이전·다음 구간 동작이 붙는다. 터치 높이는 48dp이고 막대는 시스템 제스처에서 빠진다.

```kotlin
val crop = rememberKCropState(IntSize(photo.width, photo.height), KCropAspect.ratio(4, 3))
Column {
    KImageCropper(crop, photo, "프로필 사진", Modifier.fillMaxWidth().weight(1f))
    KCropControls(crop)
}
// 저장할 때: 메인 스레드 밖에서
val cropped = fullResolution.cropTo(crop.result)

Box {
    CameraPreview(Modifier.matchParentSize())
    KScannerOverlay(detected?.quad, frameAspect = 3f / 4f, Modifier.matchParentSize(), locked = stable, progress = countdown, smoothingMillis = 0)
}

KSeekBar(
    player.positionMillis, player.durationMillis, { scrub = it },
    onSeekStart = player::pause,
    onValueChangeFinished = { player.seekTo(scrub); player.play() },
    bufferedMillis = player.bufferedMillis,
    chapters = KSeekChapter.starts(sceneStarts),
    thumbnail = { ms -> Image(frameAt(ms), null, Modifier.size(96.dp, 54.dp)) },
)
```

### 레이어 편집 캔버스와 도구 줄

> 1.0.0-alpha08부터 들어간다(미공개).

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KZoomCanvas` + `rememberKZoomCanvasState` | 편집 화면을 두 손가락으로 확대하고 옮기는 캔버스. 내용은 `contentSize`로 배치해 여백 안에 꼭 맞춰 그리고 그 위에서 확대한다. 두 번 탭하면 `doubleTapScale`배로 커지거나 맞춘 크기로 돌아온다. 맞춘 크기에서 한 손가락 끌기는 바깥 스크롤에 넘긴다. 항목을 끄는 도중 빈 곳에 두 번째 손가락이 닿으면 확대로 넘겨받는다 | `contentSize`, `contentPadding`, `doubleTapScale`, `onTap`, `onSingleTap`, `onLongPress`, `singleFingerPan`, `pinchTakesOver`, `overlay`, `enabled` |
| `KTransformBox`, `KTransform` | 스티커, 글자, 이미지 층 하나의 변환 상자. 몸체를 끌면 옮기고 두 손가락으로 크기와 회전을 함께 바꾸며, 돌릴 때 90도 배수 가까이에서 멈춘다. 선택되면 틀과 손잡이 넷(시작 쪽 위 지우기, 끝 쪽 위 돌리기, 끝 쪽 아래 크기, 시작 쪽 아래 복제)을 띄우고, `KResizeMode.Free`면 네 변 가운데에 변 손잡이가 더 생긴다. 손잡이는 화면에 보이는 영역 안으로 당겨 놓는다 | `transform`, `onTransform`, `selected`, `onSelect`, `onTransformFinished`, `onDelete`, `onDuplicate`, `onTap`, `onDoubleTap`, `resizeHandles`, `pinchToScale`, `rotateHandle`, `pinchToRotate`, `resizeMode`, `minScale`, `maxScale`, `hitSlop`, `handleInsets`, `extraActions` |
| `KToolStrip`, `KToolItem` | 사진, 영상 편집기 아래 도구 줄. 아이콘이 위, 이름이 아래인 버튼을 늘어놓는다. 좁으면 한 줄로 가로 스크롤하며 가려진 쪽 끝을 흐리고 화살표를 띄우고, 넓으면 같은 폭 칸으로 줄을 넘긴다 | `items`, `onItemClick`, `selectedKey`, `layout`(`KToolStripLayout.Auto`, `Scroll`, `Wrap`), `arrangement`, `columns`, `cellWidth`, `labelMaxLines`, `selectedColor` |

```kotlin
val zoom = rememberKZoomCanvasState(maxScale = 6f)
var sticker by rememberSaveable(stateSaver = KTransform.Saver) { mutableStateOf(KTransform(Offset(300f, 400f))) }
Column {
    KZoomCanvas(zoom, Modifier.fillMaxWidth().weight(1f), contentSize = DpSize(360.dp, 480.dp), onTap = { selected = false }) {
        Image(photo, null, Modifier.fillMaxSize())
        KTransformBox(sticker, { sticker = it }, "하트 스티커", Modifier.fillMaxSize(), selected = selected, onSelect = { selected = true }) {
            Image(heart, null, Modifier.size(96.dp))
        }
    }
    KToolStrip(
        listOf(KToolItem("crop", "자르기", KIcons.Crop), KToolItem("rotate", "회전", KIcons.Rotate), KToolItem("delete", "삭제", KIcons.Trash, tint = KineticaTheme.colors.destructive)),
        onItemClick = { openTool = it.key },
        selectedKey = openTool,
    )
}
```

- `onTap`은 두 번 탭의 첫 탭에도 바로 불리므로 선택 풀기처럼 두 번 불려도 괜찮은 일에 쓴다. 두 번 탭이 아닐 때만 알려야 하면 `onSingleTap`을 쓴다. 이 콜백은 두 번 탭 대기 시간 뒤에 불리고, `doubleTapScale = null`이면 기다리지 않는다. `onLongPress`는 빈 곳을 움직이지 않고 길게 누른 자리를 내용 좌표로 알리고, 그 누름은 탭으로 치지 않는다.
- 좌표는 두 가지다. 내용 좌표는 확대하기 전 내용의 왼쪽 위를 원점으로 한 px이고, `KTransform.offset`(항목 가운데)은 이 좌표로 둔다. 화면 좌표는 캔버스 왼쪽 위 기준 px다. `contentToScreen`, `screenToContent`가 둘을 바꾸고, `canvasScale`은 화면 px 대 내용 px 비율이다. `scale`은 맞춘 크기를 1로 본 배율이라 접고 펴거나 회전해도 배율과 보던 곳이 그대로 남는다.
- `KZoomCanvasState`의 `minScale`이 0 이하이거나 `maxScale`이 `minScale`보다 작으면 `IllegalArgumentException`을 던진다. `KTransformBox`의 `minScale`, `maxScale`도 같은 조건이고 기본은 0.1~10배, `onTransform`이 받는 회전은 -180 이상 180 미만이다.
- 캔버스는 안쪽 편집 제스처에 손을 양보한다. `KTransformBox`와 `KQuadEditor`는 끄는 동안 캔버스가 움직이지 않게 저절로 손을 잡고, 직접 만든 편집 요소는 `childGestureStarted`, `childGestureEnded`를 짝지어 부른다. `pinchTakesOver`(기본 켬)면 안쪽 제스처 도중 안쪽 요소가 받지 않은 곳에 두 번째 손가락이 닿을 때 캔버스가 넘겨받아 확대하고, `childGestureStarted(onCancel)`에 준 `onCancel`을 부른다. 상자는 그때까지 바꾼 값으로 끌기를 끝내고 `onTransformFinished`를 부른다. 글자나 스티커 도구처럼 한 손가락을 다른 일에 쓸 때는 `singleFingerPan = false`로 확대한 화면도 한 손가락으로는 옮기지 않게 한다. 상자의 손잡이, 선 굵기, 누르는 자리(48dp)는 캔버스 배율로 나눠 그려 확대와 상관없이 화면에서 같은 크기다. 확대되지 않아야 하는 돋보기나 배지는 `overlay` 층에 두고 자리를 `contentToScreen`으로 잡는다.
- 상자는 부모를 다 차지하지만 손을 받는 곳은 항목과 손잡이뿐이라 빈 곳 터치는 아래 항목이나 캔버스로 간다. 겹친 항목은 위에 그린 것이 먼저 받는다. `content`는 본래 크기로 재므로 `Modifier.size`처럼 스스로 크기를 정해야 한다. 내보낼 때는 `KTransform.toMatrix(itemSize)`로 같은 변환을 쓴다. 작은 스티커는 `hitSlop`(예: 12.dp)으로 몸체 둘레를 넓혀 잡기 쉽게 한다.
- 크기와 회전은 손잡이와 두 손가락을 따로 끈다. `resizeHandles = false`면 크기 손잡이 없이 두 손가락으로만 키우고, `pinchToScale = false`면 두 손가락으로 키우지 않는다. 둘 다 끄면 키보드와 TalkBack의 크기 동작도 없다. 회전도 `rotateHandle`, `pinchToRotate`로 같게 나눈다. `pinchToScale`과 `pinchToRotate`를 모두 끄면 상자는 두 번째 손가락을 받지 않아 캔버스가 확대로 넘겨받는다.
- `KTransform`은 가로 `scaleX`와 세로 `scaleY`를 따로 갖는다. `KTransform(offset, scale, rotation)`은 두 축이 같은 변환이고, `scale`은 두 축이 같으면 그 배율, 다르면 기하 평균이다. `copy(scale = …)`는 가로세로 비율을 지킨 채 키우고, 한 축만 바꾸려면 `withAxisScale`을 쓴다. `resizeMode = KResizeMode.Free`면 변 손잡이는 그 축만, 크기 손잡이는 두 축을 함께 늘이며 맞은편 변이나 꼭짓점이 제자리에 남는다. 두 손가락과 크게, 작게 동작은 비율을 지키고, TalkBack에는 넓게, 좁게, 높게, 낮게 동작이 더해진다. 화면에서 변이 짧아 모서리 손잡이와 겹치면 변 손잡이는 숨긴다.
- 손잡이는 보이는 영역 안으로 당겨 놓는다. 보이는 영역은 캔버스 안이면 화면에 보이는 캔버스 부분이고, 밖이면 상자 자신이다. 캔버스 위에 떠 있는 버튼이 있으면 `handleInsets = PaddingValues(top = 56.dp)`처럼 그만큼 비워 둔다. 항목이 아주 작고 화면 구석 밖에 걸치면 손잡이가 한데 모일 수 있다.
- `onTap`은 이미 선택된 항목의 몸체를 움직이지 않고 탭할 때 불린다. 선택된 글자를 다시 눌러 고치는 화면을 여는 데 쓴다. 선택되지 않은 항목을 탭하면 `onSelect`만 부른다. `onDoubleTap`을 주면 두 번 탭을 알리고, 이때 `onTap`은 두 번 탭이 아닐 때만 두 번 탭 대기 시간 뒤에 불린다. 탭은 끌기 시작을 늦추지 않는다.
- `extraActions`로 다음 항목, 글자 고치기, 앞으로 가져오기 같은 호스트 동작을 몸체의 TalkBack 메뉴에 더한다. 호스트 동작이 앞에 오고, 노드 하나의 한도 32개를 넘으면 옮기기, 크기, 돌리기, 복제, 지우기 같은 상자 동작은 남기고 호스트 목록의 끝을 버린다.
- 키보드로 캔버스는 +, - 키로 확대와 축소, 0 키로 맞춘 크기, 방향키로 옮긴다. 상자는 방향키로 옮기고(Shift는 10배) +, - 키로 크기, [ ] 키로 돌리기, Delete로 지우기, Ctrl+D로 복제한다. TalkBack은 같은 일을 사용자 정의 동작으로 한다.
- `KToolStrip`의 `Auto`는 창 폭이 600dp 이상이고 줄 폭도 480dp 이상이면 `Wrap`, 아니면 `Scroll`이다. 도구는 탭이 아니라 버튼이라 TalkBack은 '버튼'으로 읽고 열린 도구에 '선택됨'을 붙인다. `KToolItem`에는 `icon`이나 `painter` 중 하나가 있어야 하고, `items`의 `key`가 겹치면 `IllegalArgumentException`을 던진다. `badge`는 숫자, `dot`은 점 배지다.
- `KToolItem.key`는 `Any`라 문자열 말고 enum이나 데이터 클래스도 된다. 겹침 검사와 `selectedKey` 비교는 `equals`로 한다.
- 도구가 줄 폭보다 좁을 때 남는 자리는 `arrangement`가 나눈다. `KToolStripArrangement.Start`(기본)는 시작 쪽부터 붙이고, `Center`는 묶어서 가운데에 두고, `Spread`는 도구 사이와 양 끝에 고르게 나눈다. 넘쳐서 스크롤할 때는 늘 시작 쪽부터 놓고, `Wrap`에서는 줄마다 따로 나눈다.
- `Wrap`의 칸 폭은 기본 72dp이고 `cellWidth`로 바꾼다. 넓은 화면 옆 패널처럼 줄당 칸 수를 고정하려면 `columns`를 준다. 줄 폭에서 간격을 빼고 칸 수로 나눈 폭이 칸 폭이 되며 `cellWidth`는 보지 않는다. `columns`가 1 미만이거나 `cellWidth`가 0dp 이하이면 `IllegalArgumentException`을 던진다.
- 독일어나 러시아어처럼 번역이 길어 이름이 잘리면 `labelMaxLines = 2`를 준다. 1과 2 사이로 맞추고, 한 줄에 놓인 도구는 이름 줄 수와 상관없이 높이가 같다. 스크롤할 때는 도구 폭이 이름에 맞춰 늘어나므로 이름이 줄 바꿈되는 것은 주로 `Wrap`의 정해진 칸에서다.

### 셔터와 녹음 버튼

> 1.0.0-alpha08부터 들어간다(미공개).

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KShutterButton` + `rememberKShutterCountdown` | 카메라 셔터. 링 안의 판이 누르면 살짝 줄어든다. `Countdown` 단계면 링에 자동 촬영까지 찬 몫을 그리고, `Capturing`이면 판이 줄고 링에 도는 호를 그린다. 찍은 뒤 문서를 펴거나 저장하는 동안은 `Processing`으로 두면 판이 더 작고 흐려지며 호가 늘었다 줄었다 하며 돈다. 기본 72dp이고 미리 보기 위에 올리는 것을 생각해 기본 색은 흰색이다 | `phase`(`KShutterPhase.Idle`, `Countdown`, `Capturing`, `Processing`, `Disabled`), `progress`, `remainingMillis`, `label`, `stateDescription`, `color`, `progressColor` |
| `KRecordButton` | 눌러서 켜고 다시 눌러 끄는 녹음 토글. 꺼지면 빨간 점, 켜지면 빨간 원 안 정지 사각형이고, 녹음 중에는 소리 크기 링이 둘레로 번진다. `elapsedMillis`를 주면 아래에 'MM:SS'를 보인다. 녹음 중에 `paused`를 켜면 원이 흐려지고 일시 정지 막대로 바뀌며 링이 멈춘다. 기본 72dp | `recording`, `onRecordingChange`, `paused`, `level`, `elapsedMillis`, `label`, `color` |
| `KHoldToRecordButton` + `rememberKHoldToRecordState` | 누르는 동안 녹음하는 무전기식 버튼. 누르자마자 시작하고 떼면 보낸다. 위로 밀면 잠가 손을 떼도 이어지고, 시작 쪽으로 밀면 취소한다. 기본 56dp | `onStart`(시작하면 true), `onSend(durationMillis)`, `onLock`, `onCancel(reason)`, `interruption`, `level`, `state` |

```kotlin
val countdown = rememberKShutterCountdown(onFinish = camera::capture)
KShutterButton(
    onClick = { countdown.cancel(); camera.capture() },
    phase = when {
        camera.busy -> KShutterPhase.Capturing
        countdown.isRunning -> KShutterPhase.Countdown
        else -> KShutterPhase.Idle
    },
    progress = countdown::progress,
    remainingMillis = countdown::remainingMillis,
)
KRecordButton(recorder.isRecording, { if (it) recorder.start() else recorder.stop() }, level = recorder::level, elapsedMillis = recorder::elapsedMillis)
KHoldToRecordButton(onStart = mic::tryStart, onSend = { ms -> mic.finish(ms) }, onCancel = mic::discard, level = mic::level)
```

- 셋 모두 실제 촬영이나 녹음은 하지 않고 상태만 그린다. `progress`, `level`은 0..1이고 넘으면 잘라 쓰며 그리기 단계에서만 읽는다. 시간은 모두 밀리초다. '애니메이션 삭제'면 모양이 바로 바뀌고 호가 돌거나 링이 번지지 않는다.
- `rememberKShutterCountdown`의 `start(durationMillis)`는 0 이하면 `IllegalArgumentException`을 던진다. 돌고 있으면 처음부터 다시 세고, `cancel`로 멈추면 `onFinish`를 부르지 않는다. 시간은 프레임 시각으로 재고 카운트다운을 부른 컴포저블이 화면에 있는 동안만 돈다. 회전 같은 설정 변경에서는 지키지 않는다. 셔터는 `Capturing`, `Processing`, `Disabled`에서 `onClick`을 부르지 않는다.
- `KRecordButton`은 링을, `KHoldToRecordButton`은 위쪽 잠금 레일과 시작 쪽 '밀어서 취소' 안내를 버튼 크기 밖에 그리므로 그쪽에 자리를 둔다. RTL에서는 오른쪽이 시작 쪽이다.
- `KHoldToRecordButton`은 잠그거나 취소한 뒤 같은 손가락을 계속 대고 있어도 다시 녹음하지 않고, 모든 손가락을 뗀 다음 누르기부터 받는다. 권한이 없거나 마이크를 쓸 수 없으면 `onStart`에서 false를 돌려준다. 그러면 녹음 단계로 들어가지 않고 진동도 없다.
- `onCancel`은 까닭(`KHoldCancelReason`)을 받는다. 밀어서 취소하면 `Slide`, 부모 스크롤이나 시스템 제스처, 알림 창이 터치를 가져가면 `Interrupted`, 녹음 중에 버튼이 화면에서 빠지거나 `enabled`가 false가 되면 `Removed`, TalkBack이나 키보드의 취소 동작이나 `state.cancel()`이면 `Action`이다. 터치를 빼앗겼을 때 녹음을 살리려면 `interruption = KHoldInterruption.Send`를 준다. 그러면 손가락을 뗀 것처럼 그때까지 녹음한 것을 `onSend`로 보낸다.
- 회전 같은 설정 변경으로 액티비티를 다시 만들면 버튼이 빠지므로 `onCancel(KHoldCancelReason.ConfigurationChange)`가 온다. `interruption`이 `Send`여도 보내지 않으니 녹음을 살리려면 호스트가 이 까닭을 보고 직접 마무리한다. 버튼이 액티비티를 찾지 못하는 곳에 있으면 같은 경우가 `Removed`로 온다.
- 호스트 화면의 취소, 보내기 버튼은 `state.cancel()`, `state.send()`를 부르고, 흐른 시간은 `state.elapsedMillis()`로 읽는다. 길게 눌러야 시작하는 메신저식 버튼이 필요하면 `KVoiceRecorderButton`을 쓴다.
- TalkBack에서 셔터는 카운트다운 중에 '자동 촬영 3초 전' 같은 상태를 정중한 live region으로 알린다. 남은 초가 바뀔 때만, `remainingMillis`가 없으면 진행이 25%씩 넘어갈 때만 바꾸고 1초에 한 번을 넘지 않는다. `KRecordButton`은 켜고 끄는 버튼으로 '녹음 중', '일시 정지됨', '녹음 안 함'을 읽는다. 셔터는 `Capturing`이면 '촬영 중', `Processing`이면 '처리 중'으로 읽고, `stateDescription`을 주면 어느 단계에서든 그 문구로 읽는다. `KHoldToRecordButton`은 누르고 있을 수 없는 TalkBack 사용자를 위해 두 번 탭으로 잠긴 녹음을 시작하고 다시 두 번 탭으로 보내며, 시작, 잠그기, 멈추고 보내기, 취소를 단계에 맞는 사용자 정의 동작으로 내보낸다. 키보드 Enter와 Space도 두 번 탭과 같다.

### 채팅과 소셜

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KChatBubble` | 보낸 말풍선(`KChatSide.Sent`)은 강조색으로 채우고 끝 쪽에, 받은 말풍선은 표면 스타일로 시작 쪽에 붙는다. 묶음 안쪽 모서리를 작게 깎고 마지막 말풍선에만 꼬리를 단다(RTL에서는 반대). 폭은 받은 폭의 78%를 넘지 않아 글자를 키워도 비율이 그대로다. `time`, `status`(보내는 중, 보냄, 전달됨, 읽음, 실패)는 내용 아래에 작게 붙고 TalkBack은 상태로 읽는다 | `position = chatGroupPosition(앞과 같은 사람, 뒤와 같은 사람)`, `time`, `status`, `maxWidthFraction` |
| `KTypingIndicator` | 받은 말풍선 모양 안에서 점 세 개가 차례로 튄다. 나타나면 TalkBack이 '입력 중'을 알린다 | `bubble` |
| `KChatInput` | 첨부 버튼, `maxLines`줄까지 높아지는 입력란, 보내기 버튼. 글자가 없으면 마이크 버튼(`onVoice`)이고 글자를 치면 강조색 원이 차오르며 위 화살표로 바뀐다. 하드웨어 키보드에서는 Enter로 보내고 Shift+Enter로 줄을 바꾼다. `voiceButton`을 주면 마이크 자리에 그 버튼(예: `KVoiceRecorderButton`)을 둔다 | `onSend`, `onAttach`, `onVoice` |
| `KVoiceRecorderButton` + `rememberKVoiceRecorderState()` | 메신저식 녹음 버튼. 길게 눌러 녹음하고, 위로 밀면 잠그고, 시작 쪽으로 밀면 취소하고, 떼면 보낸다. 실제 녹음은 하지 않고 콜백만 부른다. 잠금 레일이 버튼 위 약 130dp까지 올라오므로 부모가 자르지 않게 둔다. TalkBack에서는 두 번 탭으로 시작과 보내기를 한다 | `onStart`, `onSend(durationMs)`, `onLock`, `onCancel`, `level`, `state` |
| `KVoiceRecordingBar` | 녹음 중 입력란 자리에 겹쳐 놓는 줄. 깜박이는 점과 녹음 시간, 소리 막대, 밀어서 취소 안내 | `state`, `level` |
| `KLiveWaveform`, `KWaveform` | 실시간 소리 크기 막대와 재생 위치 파형. 재생 파형은 누르거나 끌어서 위치를 옮기고 방향키로 5%씩 움직인다 | `level`, `active`, `samples`, `progress`, `onSeek`, `durationMillis`, `label` |
| `KStoryRing` | 아바타 둘레 스토리 링. 안 본 스토리는 그라디언트, 본 스토리는 가는 회색 링이며, `loading`이면 점선으로 나뉘어 돈다 | `seen`, `loading`, `colors`(`KStoryRingDefaults.Colors`, `CloseFriends`) |
| `KStoryViewer` | 전체 화면 스토리 뷰어. 분할 진행 막대, 시작 쪽 3분의 1을 누르면 이전, 나머지는 다음(RTL은 반대), 길게 누르면 멈춤, 아래로 끌거나 예측 뒤로 가기로 닫기 | `rememberKStoryViewerState(pageCount)`, `durationMs`, `header`, `footer` |
| `KAttachmentChip` | 첨부 파일 한 개. 올리는 중이면 바탕이 진행률만큼 차고 끝 취소 버튼 둘레에 진행 링이 돈다. 실패하면 다시 시도 버튼으로 바뀐다. 긴 이름은 가운데를 줄여 확장자를 남긴다 | `status`(`KAttachmentStatus.Ready`, `Uploading`, `Failed`), `progress`, `onRemove`, `onRetry` |
| `KFileDropZone` | 점선 테두리의 파일 영역. 누르면 `onClick`(파일 선택기), `onDrop`을 주면 분할 화면이나 데스크톱 모드에서 다른 앱 파일을 끌어 놓을 수 있다. 끌어 온 파일이 위에 있으면 테두리가 강조색 실선이 된다 | `onDrop`, `mimeTypes` |
| `KMapPin` | 지도 핀. `label`이면 가격 태그, `count`가 2 이상이면 묶음 핀, 그 밖은 물방울 핀. 처음 나타날 때 떨어지며 튀고 고르면 커진다. 아래 가운데가 지도 좌표다. 지도와 같은 크기의 `Box` 안에서 `Modifier.mapPinAnchor { 좌표 }`를 붙이면 꼬리 끝이 그 좌표에 놓인다 | `label`, `count`, `selected`, `dropIn` |

```kotlin
KChatBubble("내일 몇 시에 볼까요?", KChatSide.Received, position = chatGroupPosition(sameAsPrevious = false, sameAsNext = true))
KChatBubble("2시 어때요?", KChatSide.Sent, time = "오후 2:14", status = KChatStatus.Read)
KTypingIndicator()
KChatInput(draft, { draft = it }, onSend = { draft = "" }, onAttach = ::pickFile, onVoice = ::record)
KStoryRing(seen = false, onClick = { story = true }) { KAvatar(KAvatarData("민지"), size = KAvatarSize.Large) }
KAttachmentChip("견적서_최종.pdf", detail = "2.4MB", status = KAttachmentStatus.Uploading, progress = 0.4f, onRemove = {})
KMapPin(label = "₩12,000", selected = true, modifier = Modifier.mapPinAnchor { projection.toScreen(store.latLng) })
```

구글 지도처럼 SurfaceView로 그리는 지도 위에서는 글래스가 지도를 블러로 비추지 못하므로 `KMapPin`에 단색 표면을 쓴다.
'애니메이션 삭제' 설정에서는 스토리 뷰어가 바로 바뀌고 핀은 떨어지지 않는다. 스토리 자동 넘김은 그대로이며 '조치를 취할 시간' 접근성 설정만큼 늘어난다.

`KChatInput`은 화면 키보드의 Enter 키가 기본으로 보내기 키다(`imeSend = true`). 줄 바꿈 키로 두려면 `imeSend = false`를 넘긴다. 하드웨어 키보드에서는 이 값과 상관없이 Enter가 보내고 Shift+Enter가 줄을 바꾼다.

글자 수는 `showCounter = true`면 늘 보이고, `counterThreshold = 50`을 주면 남은 글자가 50자 이하가 될 때부터 보인다.
TalkBack은 `label`을 입력란 이름으로 읽는다. `label`이 없으면 `placeholder`를, 그것도 없으면 '메시지'를 읽는다. 이름은 입력란 안 글자로 내보내므로 글을 쓰기 시작해 안내 글이 사라져도 남고, `label`과 `placeholder`가 같은 말이면 한 번만 읽는다.

```kotlin
KChatInput(draft, { draft = it }, onSend = { draft = "" }, placeholder = "메시지 보내기", label = "민지에게 메시지", maxLength = 500, counterThreshold = 50)
```

다이얼로그나 바텀 시트 안에서 받은 말풍선은 그림자 없이 옅게 그린다. 판 위에서도 떠 보이게 하려면 `variant = KVariant.Elevated`를 넘긴다.

### 대화 목록과 이모지

> 1.0.0-alpha08부터 들어간다(미공개).

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KChatThread` + `rememberKChatThreadState()` | `KChatBubble`, `KTypingIndicator`, `KChatReplyPreview`를 엮은 메신저 대화 목록. 아래가 가장 새 메시지이고 날이 바뀌면 구분선을 넣는다. 같은 사람이 3분 안에 이어 보낸 메시지는 묶어서 아바타는 묶음 끝에, 이름은 묶음 처음에 둔다 | `messages`(오래된 것부터), `input`, `showSenderNames`, `typing`, `onLoadEarlier`, `loadingEarlier`, `onMessageLongClick`, `onRetry`, `bubbleContent` |
| `KChatReplyPreview` | 입력줄 위 답장 인용. `KChatThread`는 `input`이 있으면 알아서 그리므로 입력줄을 따로 배치할 때만 쓴다 | `quote`, `onCancel` |
| `KEmojiPicker` + `rememberKEmojiPickerState()` | 검색창, 분류 탭, 이모지 격자. 격자를 스크롤하면 탭이 따라가고 탭을 누르면 그 분류로 옮긴다. 손과 사람 이모지는 길게 눌러 피부색을 고른다 | `onSelect`, `state`, `searchable`, `cellSize`, `filter` |
| `KEmojiPickerState` | 최근 목록, 피부색, 검색어, 격자 스크롤 자리. 생성자로 ViewModel에 만들면 선택판을 닫았다 열어도 남는다 | `recent`, `skinTone`, `recentChanges`, `skinToneChanges`, `Saver` |
| `KEmojis` | 내장 이모지 표(자주 쓰는 약 650개). 분류별 목록, 이름 검색, 피부색을 입힌 글자로 찾기, 언어별 이름 | `all`, `inCategory`, `search`, `find`, `names` |
| `KEmojiNames`, `rememberKEmojiNames()` | 화면 언어의 이모지 이름. 호스트가 반응 목록처럼 자기 화면에서 이모지 이름을 읽힐 때 쓴다 | `names[emoji]`, `languageTag` |

메시지는 호스트 데이터를 그대로 넘기지 않고 `KChatMessage`에 화면에 필요한 값만 옮겨 담는다. `key`는 `LazyColumn` 키로 쓰므로 String이나 Long처럼 `Bundle`에 넣을 수 있는 값이어야 한다.
`text`는 사진처럼 다른 내용을 `bubbleContent`로 그릴 때도 TalkBack과 답장 인용이 읽으므로 '사진' 같은 설명을 넣는다.

```kotlin
val thread = rememberKChatThreadState()
val draft = rememberTextFieldState()
KChatThread(
    messages = chat.map { KChatMessage(it.id, KChatSender(it.userId, KAvatarData(it.userName)), it.side, it.sentAt, it.text, it.status, it.quote) },
    modifier = Modifier.fillMaxSize().imePadding(),
    state = thread,
    showSenderNames = true,
    onLoadEarlier = if (hasMore) ::loadEarlier else null,
    loadingEarlier = loading,
    onMessageLongClick = ::openReactions,
    onRetry = ::resend,
    input = {
        KChatInput(draft, onSend = {
            send(draft.text.toString(), replyTo = thread.replyTo?.toQuote())
            draft.clearText()
            thread.cancelReply()
        })
    },
)
```

- 말풍선을 끝 방향(LTR이면 오른쪽)으로 밀면 답장 아이콘이 드러나고, 끝까지 밀면 진동이 한 번 울린다. 그 상태로 손을 떼면 `thread.replyTo`가 정해지고 입력줄 위에 인용이 나타난다. 보낸 뒤에는 `thread.cancelReply()`로 지운다.
- 맨 아래를 보고 있거나 내가 보낸 메시지가 붙으면 목록이 맨 아래로 따라간다. 위로 올려 둔 동안 받은 메시지는 `thread.newMessageCount`로 세고 '새 메시지 N개' 버튼을 띄운다. 누르면 맨 아래로 가고 0이 된다. 임시 키를 서버 키로 바꾸는 것처럼 같은 메시지의 키만 바뀐 것은 새 메시지로 세지 않는다. 스크롤 자리, 답장 대상, 새 메시지 수는 화면을 회전하거나 프로세스가 다시 만들어져도 유지된다.
- `onLoadEarlier`는 위 끝에서 5행 안쪽까지 올라오면 한 번 부르고, 가장 오래된 메시지가 바뀔 때까지 다시 부르지 않는다. `loadingEarlier`가 켜졌다가 메시지가 늘지 않은 채 꺼지면 실패로 보고, 사용자가 위 끝에서 벗어났다가 다시 올라올 때 다시 부른다. 더 불러올 메시지가 없으면 null을 넘긴다.
- 인용(`KChatQuote`)은 원래 메시지의 이름과 글을 함께 들고 있어 원래 메시지가 아직 불러오지 않은 오래된 것이어도 그대로 그린다. 인용을 누르면 원래 메시지가 목록에 있을 때 그 자리로 스크롤한다.
- 넓은 화면에서는 대화가 `maxContentWidth`(기본 640dp) 폭으로 가운데에 모이고, 말풍선은 그 폭의 78%를 넘지 않는다.
- TalkBack은 메시지 하나를 '민지, 내일 몇 시에 볼까요?, 오후 2:14'처럼 보낸 사람, 내용, 시각, 상태 순서로 한 번에 읽는다. 답장, 인용한 메시지로 이동, 옵션 더보기, 다시 보내기는 사용자 정의 동작이다. 날짜 구분선은 제목이라 제목 단위로 건너뛸 수 있다.

`KEmojiPicker`는 격자라서 높이가 정해진 자리에 넣는다. 바텀 시트 안이면 `Modifier.height(360.dp)`처럼 높이를 주고, 입력줄 아래에 붙이면 키보드 높이쯤으로 둔다.
`rememberKEmojiPickerState()`는 화면 회전에는 남지만 선택판을 담은 시트를 닫는 것처럼 부른 자리가 구성에서 빠지면 사라진다.
열고 닫아도 최근 목록과 피부색을 지키려면 `KEmojiPickerState`를 ViewModel에 만들어 넘기고, 앱을 다시 켜도 남기려면 바뀔 때 저장했다가 생성자로 돌려준다.

```kotlin
class ChatViewModel(private val prefs: EmojiPrefs) : ViewModel() {
    val emoji = KEmojiPickerState(initialRecent = prefs.recent, skinTone = prefs.skinTone)

    init {
        // 두 흐름은 모으기 시작할 때 지금 값을 먼저 내보내므로 첫 값은 건너뛴다.
        viewModelScope.launch { emoji.recentChanges.drop(1).collect { prefs.recent = it } }
        viewModelScope.launch { emoji.skinToneChanges.drop(1).collect { prefs.skinTone = it } }
    }
}

KEmojiPicker(
    onSelect = { emoji -> draft.edit { insert(selection.start, emoji) } },
    modifier = Modifier.fillMaxWidth().height(300.dp),
    state = viewModel.emoji,
    filter = { it.category != KEmojiCategory.Flags },
)
```

- `filter`가 false를 돌려준 이모지는 분류, 검색 결과, 최근 목록 어디에도 나오지 않는다. 남은 이모지가 없는 분류는 탭과 머리글이 없어진다. 표에 없는 글자를 최근 목록에 넣었다면 거르지 않는다.
- `KEmojiPickerState.Saver`는 `rememberSaveable`이나 `SavedStateHandle`에 상태를 직접 넣을 때 쓴다. 최근 목록, 최대 개수, 피부색, 검색어, 격자 스크롤 자리를 남긴다.
- 검색은 화면 언어 이름과 영어 이름을 함께 찾고 대소문자와 띄어쓰기를 가리지 않는다. 한국어 화면이면 한국어 이름을 찾는다. 이모지 글자를 그대로 넣어도 찾는다. `KEmojis.search(query)`처럼 `names`를 주지 않으면 영어와 한국어 이름을 찾는다.
- 손과 사람 이모지는 칸 아래 끝에 작은 삼각형이 있다. 길게 눌러 피부색을 고르면 그 색이 `skinTone`이 되어 다음부터는 그냥 눌러도 그 색으로 고른다. TalkBack에서는 길게 누르기 동작('피부색 선택')으로 연다. 분류 탭이 화면 폭에 다 들어가지 않으면 탭마다 48dp를 지키고 탭 줄을 가로로 스크롤한다.
- TalkBack은 칸마다 이모지 이름을 화면 언어로 읽는다. 한국어와 영어는 내장 이름이고 일본어, 중국어 간체와 번체, 독일어, 스페인어, 프랑스어, 포르투갈어(브라질), 러시아어, 인도네시아어, 태국어, 베트남어는 유니코드 CLDR 49의 짧은 이름이다. 중국어는 번체 글자이거나 대만, 홍콩, 마카오 지역이면 번체를 쓴다. 지역이 맞는 이름이 없으면 언어 이름을, 언어 이름도 없으면 영어 이름을 읽는다.
- 언어별 이름은 `kinetica-ui` AAR의 `assets/kinetica_emoji/<언어>.txt`에 있고 그 언어가 처음 필요할 때 한 번만 읽는다. 11개 언어 파일과 라이선스 문구를 합쳐 AAR이 약 48KB 커지고(풀면 약 135KB), 앱 메모리에는 쓰는 언어만 올라간다. assets는 R8이 지우지 않으므로 선택판을 쓰지 않는 앱은 `androidResources.ignoreAssetsPattern`으로 `kinetica_emoji`를 뺄 수 있고, 그러면 이름은 영어로 물러난다. 이름 파일은 `kinetica-ui/tools/generate_emoji_names.py`가 CLDR JSON 묶음(`cldr-annotations-full`, `cldr-annotations-derived-full` 49.0.0)에서 만든다.
- CLDR 자료는 Unicode License v3를 따른다. 저작권과 허가 문구는 같은 폴더의 `LICENSE-unicode.txt`로 AAR에 함께 들어가 앱에도 실리고, 저장소 `NOTICE`에도 적었다. 앱의 오픈 소스 고지 화면에 넣을 때는 이 파일을 쓴다.
- 내장 표는 리소스 크기를 줄이려고 유니코드 15 전체가 아니라 자주 쓰는 대표 세트만 담았다. 더 많은 이모지가 필요하면 `KReactionPicker`처럼 직접 고른 목록을 쓰거나 표에 없는 글자를 입력란에 그대로 넣는다.

### AI 채팅

> 1.0.0-alpha08부터 들어간다(미공개).

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KMarkdownText` | 마크다운 일부(제목, 강조, 인라인 코드, 링크, 목록 2단계, 인용, 수평선, 코드 블록)를 그린다. 스트리밍 중에도 깨지지 않고 끝난 앞 블록은 다시 파싱하지 않는다 | `markdown`, `streaming`(생성 중일 때만 true), `onLinkClick`, `style`, `color`, `codeDark`, `codeLineNumbers` |
| `KCodeBlock` | 언어 이름, 복사 버튼, 구문 강조(Kotlin, Java, JS, TS, JSON, Python, Shell), 줄 번호, 가로 스크롤이나 줄 접기가 있는 코드 블록 | `code`, `language`, `showLineNumbers`, `wrapLines`, `dark`, `copyable`, `onCopy`, `fontSize` |
| `KPromptInput` | 첨부 칩 줄, 여러 줄 입력란, 앞쪽 도구 슬롯, 보내기와 멈춤 사이를 모핑하는 버튼이 있는 AI 프롬프트 입력창. 생성 중에는 테두리에 빛이 돈다 | `state` 또는 `value`, `onSend`, `generating`, `onStop`, `attachments`, `onRemoveAttachment`, `leading`, `maxLines`, `imeSend` |
| `KThinkingIndicator` | '생각 중'과 경과 시간을 반짝이는 글자로 보여 주고, 끝나면 '12초 동안 생각함'으로 접힌다. 눌러 추론 단계 목록을 펼친다 | `thinking`, `steps`(`KThinkingStep`), `elapsedSeconds`, `initiallyExpanded` |

AI 답변 화면은 네 부품으로 만든다. 질문을 보내면 `KThinkingIndicator(thinking = true, steps = …)`를 먼저 두고, 답이 오기 시작하면
`KMarkdownText(answer)`에 받은 글을 그대로 넘긴다. 글이 뒤로만 늘어나면 앞에서 끝난 블록은 다시 파싱하지 않고 마지막 블록만 다시 그리므로,
조각이 올 때마다 전체 문자열을 넘겨도 된다. 생성 중에는 `streaming = true`를 넘긴다. 그동안 마지막 블록의 닫히지 않은 코드 울타리와 `**`는 끝까지 열린 것으로 그리고, 다 받은 글에서는 짝 없는 기호를 글자 그대로 둔다.

```kotlin
val prompt = rememberTextFieldState()
LazyColumn {
    items(turns, key = { it.id }) { turn ->
        KThinkingIndicator(thinking = turn.thinking, steps = turn.steps)
        KMarkdownText(turn.answer, streaming = turn.generating, onLinkClick = ::openUrl)
    }
}
KPromptInput(
    prompt,
    onSend = { ask(prompt.text.toString()); prompt.clearText() },
    generating = busy,
    onStop = ::cancel,
    attachments = files,
    onRemoveAttachment = { files.remove(it) },
    leading = { KMorphMenu(model, open, { open = it }, models) },
)
```

- `KMarkdownText`는 `Column`이라 `LazyColumn`의 `item` 하나에 넣어도 된다. 글을 고르게 하려면 `SelectionContainer`로 감싼다.
- 링크는 `LinkAnnotation`으로 붙어 TalkBack이 링크로 읽는다. `onLinkClick`이 null이면 시스템이 주소를 연다.
- `KCodeBlock`은 TalkBack이 '언어 코드'와 코드 전체를 한 번에 읽고, 복사는 사용자 정의 동작으로 한다. 코드는 RTL 화면에서도 왼쪽에서 오른쪽이다.
- `KPromptInput`은 하드웨어 키보드 Enter로 보내고 Shift+Enter로 줄을 바꾼다. 생성 중에는 Enter로 보내지 않는다.
- `KThinkingIndicator`는 `elapsedSeconds`를 주지 않으면 생각하는 동안 스스로 1초씩 센다. 반짝임은 화면 밖이거나 '애니메이션 삭제'면 멈춘다.

## 효과와 모션

여기 있는 효과는 키트 컴포넌트뿐 아니라 Material `Button`, `Card`, `Image`, `LazyColumn` 항목 같은 호스트 Composable에도 그대로 붙는다. 터치를 소비하지 않으므로 클릭, 리플, TalkBack 역할은 그대로다.
리플, 버스트, 하트비트처럼 누를 때 효과와 등장, 반복 애니메이션 프리셋은 `kinetica-render-compose`의 `Modifier.kineticaEffects`가 맡는다([33 모션 효과](33-effects.md)).

### 효과 수정자

| 효과 | 사용법 |
| --- | --- |
| 글로우 테두리 | `Modifier.glowBorder(shape, colors, width, glow)`. Siri와 Apple Intelligence처럼 색이 가장자리를 따라 돈다. 화면 전체에 붙이면 "듣는 중" 효과가 된다 |
| 젤리 누름 | `Modifier.jellyPress()`. 납작해졌다가 출렁이며 돌아온다 |
| 자석 | `Modifier.magnetic(strength)`. 끌면 손가락을 따라오다가 놓으면 튕기며 제자리로 돌아온다 |
| 기울이면 3D | `Modifier.motionTilt(maxDegrees, shine)`. 중력 센서로 기기 기울기를 읽어 요소가 따라 기울고 빛이 흐른다 |
| 누르면 기울기 | `Modifier.tiltOnPress()`. 누른 쪽으로 기운다 |
| 홀로그램 | `Modifier.holographic(shape, useSensor)`. 누른 위치나 기기 기울기에 따라 무지개빛 광택이 움직인다 |
| 흔들기 | `Modifier.shake(trigger)`. `trigger`가 바뀔 때마다 좌우로 흔든다(오류 표시) |
| 반짝이 | `Modifier.sparkle()`. 요소 주위에 작은 별이 반짝였다 사라진다 |
| 스크롤 시차 | `Modifier.parallaxScroll(scrollState 또는 listState, rate, pullState)`. 헤더가 느리게 움직이고, `rememberParallaxState()`를 넘기면 맨 위에서 당길 때 커진다 |
| 스포트라이트 | `Modifier.spotlight(shape = …)`. 손가락을 대고 움직이면 그 자리에 빛이 따라다니고 테두리가 빛난다 |
| 물결 왜곡 | `Modifier.rippleDistortion(strength, wavelength)`. 누른 자리에서 물결이 퍼지며 내용이 굴절된다. Android 13 이상은 AGSL 셰이더로, 그 아래에서는 밝은 고리로 대신한다([버전별 동작](platform-behavior.md)). 물결은 최대 4개까지 겹친다 |
| 액체 모양 | `Modifier.liquidMorph(color)`. 누른 자리가 오목하게 들어갔다가 출렁이며 돌아온다. 버튼으로는 `KBlobButton` |
| 방울 묶음 | `KBlobGroup { Box(Modifier.blob()) }`. 가까운 방울끼리 메타볼처럼 녹아 붙는다. Android 12 이상에서 이어지고, 그 아래에서는 따로 그린다([버전별 동작](platform-behavior.md)). 방울은 `Modifier.offset { }`처럼 배치를 바꾸는 방법으로 움직여야 한다 |
| 길게 눌러 확인 | `Modifier.holdToConfirm(onConfirm)`. 누르고 있는 동안 테두리를 따라 선이 그려지고 다 차야 실행한다. TalkBack에서는 두 번 탭으로 바로 실행한다 |
| +1 떠오르기 | `Modifier.floatUp(state)` + `rememberKFloatUpState().emit("+1")`. 요소 위로 글자가 톡 튀어나와 떠오른다 |

`glowBorder`를 부모가 clip하는 요소 안에 두면 바깥 번짐이 잘리고 안쪽에 얼룩이 남는다. 자르지 않는 부모 안에 두거나 사방에 `glow`만큼 여백을 둔다. 켜고 끌 때 진하기(`intensity`)를 람다로 넘기면 다시 구성하지 않고 서서히 나타난다.

```kotlin
val level by animateFloatAsState(if (speaking) 1f else 0f, label = "glow")
Box(Modifier.glowBorder({ level }, RoundedCornerShape(24.dp)))
```

### 글자, 배경, 파티클

| 효과 | 사용법 |
| --- | --- |
| 숫자 롤링 | `RollingText("1,284,000원")`. 바뀐 자릿수만 위아래로 굴러가고, 굴러가는 중에 값이 또 바뀌면 지금 위치에서 이어 굴러간다 |
| 타자기 | `TypewriterText("…")`. 깜박이는 커서와 함께 한 글자씩 나타난다 |
| 글자 효과 | `ShimmerText`(빛이 흐르는 글자), `GradientText`(색이 흐르는 글자), `ScrambleText`(뒤섞였다 맞춰지는 글자) |
| 컨페티 | `ConfettiHost(state)` + `rememberConfettiState().burst(origin)` |
| 파티클 | `ParticleField(ParticlePreset.Snow)`. 프리셋은 `Snow`, `Fireworks`, `Bubbles`, `Sparks`. `rememberParticleFieldState()`의 `launch(at)`으로 원하는 자리에서 터뜨린다 |
| 메시 그라디언트 배경 | `MeshGradientBackground(palette = MeshGradients.Sunset)`. 색 덩어리가 천천히 떠다니며 섞인다(API 33 이상은 AGSL 셰이더, [버전별 동작](platform-behavior.md)). 프리셋은 `Sunset`, `Ocean`, `Aurora`, `Candy`, `Midnight`이고 `MeshPalette`로 직접 만들 수 있다 |
| 하늘 배경 | `AuroraBackground`(오로라 띠), `StarfieldBackground`(반짝이는 별과 가끔 별똥별) |
| 이미지 대표색 | `rememberImagePalette(image)`, `imagePaletteOf(image)`로 `dominant`, `vibrant`, `muted`, `dark` 색을 뽑고, `PaletteBackground(palette)`로 그 색에 물든 배경을 그린다 |
| 뒤집는 카드 | `FlipCard(flipped, onFlippedChange, front = { … }, back = { … })`. 끌면 손을 따라 돌고, 놓으면 속도와 각도를 보고 가까운 면에 멈춘다. `axis`로 가로축, 세로축을 고른다. 기본으로는 보이지 않는 면을 컴포지션에서 빼므로 그 면의 상태가 뒤집을 때 처음으로 돌아간다. `keepBothFaces = true`면 두 면을 모두 남겨 상태를 유지하고, 보이지 않는 면은 그리지도 터치나 TalkBack에 드러내지도 않는다 |
| 모핑 아이콘 | `MorphIcon(from, to, atEnd)`. `KMorphIcons`의 다섯 쌍(`Search`↔`Close`, `Plus`↔`Check`, `Menu`↔`ArrowBack`, `Heart`↔`HeartFilled`, `VolumeLow`↔`VolumeHigh`)과 직접 만든 `KMorphGlyph`를 쓴다. 진행을 직접 정하는 `progress` 오버로드도 있다 |
| 복사 버튼 | `KCopyButton(text)`. 클립보드에 복사하고 아이콘이 체크로 바뀌며, TalkBack이 '복사됨'을 알린다 |

### 움직이는 컴포넌트

계속 움직이는 컴포넌트는 화면 밖에 있거나 '애니메이션 삭제'가 켜져 있으면 멈추거나 정지한 모양으로 그립니다.

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KBlurTextReveal` | 단어마다 블러가 풀리며 떠오르듯 나타나는 글. 글이 늘어나면 새 단어만 이어서 나타나 스트리밍 답변에 쓴다. Android 12 아래에서는 투명도와 이동만 쓴다([버전별 동작](platform-behavior.md)) | `text`, `wordDelayMs`, `wordDurationMs`, `blur`, `rise` |
| `KBubblePicker` | 떠 있는 둥근 거품을 눌러 여러 개 고르는 선택기. 고른 거품이 커지며 둘레를 밀어내고, 다 자리를 잡으면 계산을 멈춘다. TalkBack은 체크박스로 읽는다 | `items`, `selected`, `onSelectedChange`, `bubbleSize`, `selectedScale`, `colors` |
| `KMarquee` | 아무 내용이나 끝없이 흘려 보내는 띠. 반복해 그린 부분은 누를 수 없다 | `direction`(`KMarqueeDirection.Start`, `End`), `speed`(dp/s), `gap`, `edgeFade`, `pauseOnTouch`, `paused` |
| `KAnimatedBeam` | `Modifier.beamAnchor(id)`로 등록한 두 요소 사이 곡선을 따라 빛이 흐른다 | `beams`(`KBeam(from, to, curvature, reverse, delayMs)`), `color`, `tailColor`, `periodMs`, `tail` |
| `KDock` | 손가락이나 마우스가 가까운 아이콘이 커지는 독. 훑다가 뗀 곳의 아이콘을 실행하고, 실행 중인 앱에는 점을 찍는다 | `items`(`KDockItem(label, running, onClick, icon)`), `iconSize`, `magnification`, `reach`, `showLabels` |
| `KOrbitingIcons` | 가운데 요소 둘레를 여러 궤도의 아이콘이 돈다. 장식이라 TalkBack은 가운데 요소만 읽는다 | `orbits`(`KOrbit(radius, periodMs, reverse, showPath, icons)`), `pathColor`, `center` |

### 화면 연출

> 1.0.0-alpha08부터 들어간다(미공개).

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KStretchyHeader` | 목록 맨 위 대표 이미지 헤더. 당기면 위쪽 고정으로 늘어나며 확대, 올리면 패럴랙스로 사라지고 제목이 바로 넘어감 | `state`, `title`, `subtitle`, `height`, `parallax`, `scrim`, `image` |
| `KStretchyHeaderBar` | 헤더 위에 겹치는 상단 바. 헤더가 다 접히면 배경이 차오르고 제목이 나타남 | `state`, `title`, `onBack`, `actions(contentColor)`, `overImageColor`, `windowInsets` |
| `KNotificationStack` | 같은 앱 알림을 겹쳐 쌓은 묶음. 눌러 펼치기, '간단히'로 접기, 밀어 지우기, 모두 지우기 | `appName`, `notifications`, `onDismiss`, `onDismissAll`, `onClick`, `state`, `icon` |
| `KWordRotate` | 문장 속 한 단어가 주기적으로 바뀌는 머리글. 아래에서 올라오며 흐림이 풀리고 폭이 부드럽게 변함 | `words`, `prefix`, `suffix`, `style`, `wordColor`, `intervalMillis`, `description` |
| `KShineButton` | 빛 띠가 주기적으로 지나가고 테두리가 은은히 빛나는 주 동작 버튼. KButton과 같은 크기와 톤 | `text`, `onClick`, `tone`, `size`, `loading`, `success`, `periodMillis`, `shineColor` |

**늘어나는 헤더.** `rememberKStretchyHeaderState(listState)`나 `rememberKStretchyHeaderState(scrollState)`로 상태를 만들고, 목록 부모에 `Modifier.nestedScroll(state.connection)`을 붙인다.
헤더는 `LazyColumn`의 첫 항목이나 `Column(verticalScroll)`의 맨 위에 두고, `KStretchyHeaderBar`는 목록과 같은 `Box`에서 목록 위에 겹친다.
바는 `KTopAppBar`를 바탕으로 하며, 이미지 위에서는 `overImageColor`로 버튼을 그리다가 배경이 반쯤 차면 표면 글자 색으로 바뀐다. `actions`는 지금 쓸 글자 색을 받는다.
제목은 접힘 0.8을 넘으면 바로 넘어가며, TalkBack 제목(heading)도 그때 바 쪽으로 옮겨 한 번만 읽힌다.

**알림 묶음.** `KNotification(id, title, text, time)` 목록을 넘긴다. 첫 항목이 맨 앞 카드다. 지우기는 카드가 날아간 뒤 `onDismiss(id)`나 `onDismissAll()`로 알리므로 목록에서 빼는 일은 호스트가 한다.
접힌 묶음을 밀면 묶음 전체를, 펼친 카드를 밀면 그 알림만 지운다. 취소된 끌기는 지우지 않는다. 펼침은 `rememberKNotificationStackState()`로 회전 뒤에도 유지되고 알림이 하나 이하로 줄면 저절로 접힌다.
TalkBack: 접힌 묶음은 '메시지 알림 5개. 맨 앞 알림'으로 읽고 두 번 탭은 '펼치기', 사용자 정의 동작 '모두 지우기'. 펼친 목록은 CollectionInfo, 카드마다 '지우기' 동작.

**단어 회전 문구와 빛나는 버튼.** 둘 다 LoopClock 기반이라 화면 밖이면 멈추고, '애니메이션 삭제'면 단어는 첫 단어에 멈추고 버튼은 빛 띠 없이 테두리 빛만 고정한다.
KWordRotate는 live region을 쓰지 않고 앞 글, 단어 목록, 뒤 글을 한 번에 읽는다. KShineButton은 Filled 변형 하나이며 누르면 `KIndication.BUTTON_PRESSED_SCALE`로 눌린다. KButton의 젤리 눌림과는 조금 다르다.

### 화면 전환과 목록 모션

| API | 쓰임 |
| --- | --- |
| `KCircularReveal`, `Modifier.circularReveal` | `origin`(화면 좌표, `Modifier.kOrigin`으로 얻음)에서 원이 퍼지며 드러난다. `onBack`을 주면 뒤로 가기 제스처 동안 원이 줄어든다 |
| `KSharedTransitionHost`, `Modifier.kSharedElement`, `kSharedBounds` | Compose `SharedTransitionLayout`을 감싼 공유 요소 전환. `onBack`과 `backTarget`을 주면 뒤로 가기 제스처 동안 전환을 되감는다 |
| `Modifier.staggerIn(index, state)` | 항목이 순서대로 떠오르며 등장한다. `rememberKStaggerState()`를 넘기면 지연 목록에서 다시 들어온 항목은 등장 애니메이션을 하지 않는다 |
| `Modifier.scrollTransform(listState, index, effect)` | 지연 목록 가장자리 항목에 `KScrollEffect.ScaleFade`, `Wheel`, `TopStack` 효과를 준다 |
| `KFlyToHost`, `Modifier.flyToSource`, `flyToTarget` | `rememberKFlyToState().launch(key) { 썸네일 }`로 상품이 포물선을 그리며 장바구니로 날아가고, 도착하면 장바구니가 튄다 |

화면 전환은 모두 예측 뒤로 가기 제스처를 따라간다. `KFullScreenModal`, `PushNavigation`, `KExpandHost`는 [오버레이](#오버레이)와 [내비게이션과 앱 바](#내비게이션과-앱-바)에 있고, 전환 종류는 [화면 이동 전환](#화면-이동-전환)에 정리했다.

```kotlin
KButton("구매", onClick = ::buy, modifier = Modifier.jellyPress().glowBorder(CircleShape))
RollingText("₩$total", style = TextStyle(fontSize = 32.sp))
ShimmerText("새 기능이 생겼어요")

val confetti = rememberConfettiState()
Box(Modifier.fillMaxSize()) {
    MeshGradientBackground(Modifier.fillMaxSize(), palette = MeshGradients.Ocean)
    KButton("축하하기", onClick = { confetti.burst(Offset(540f, 1200f)) })
    ConfettiHost(confetti, Modifier.fillMaxSize())
}

val stagger = rememberKStaggerState()
LazyColumn(state = listState) {
    itemsIndexed(todos) { i, todo -> KListItem(todo, Modifier.staggerIn(i, stagger).scrollTransform(listState, i)) }
}
```

### 수정자 순서

순서를 바꿔도 클릭은 동작한다. 다만 아래 순서를 따라야 움직임이 배경과 리플까지 함께 적용되고, 겉에 그리는 효과가 잘리지 않는다.

```kotlin
val shape = RoundedCornerShape(20.dp)
Box(
    Modifier
        .jellyPress()          // 1. 움직임: jellyPress, magnetic, motionTilt, shake, kineticaEffects
        .glowBorder(shape)     // 2. 겉에 그리는 효과: glowBorder, sparkle, kBadge, skeleton. 잘리지 않게 clip보다 앞에 둔다
        .glass(shape = shape)  // 3. 배경: glass, kSurface, background
        .clip(shape)           // 4. 자르기
        .clickable { open() }  // 5. 입력: clickable, kClickable, kContextMenu, tooltipOnLongPress
        .padding(16.dp),
) { Text("항목") }
```

움직임 효과를 `background` 뒤에 두면 배경은 그대로 있고 안쪽 내용만 움직인다. `expandSource`, `imageViewerSource`, `coachMarkTarget`, `flyToSource`는 위치만 알리므로 어디에 두어도 된다.

### 애니메이션을 멈추는 때

- 시스템의 '애니메이션 삭제' 설정이 켜져 있으면 반복, 기울기, 컨페티 효과는 모두 멈춘다. 모달, 원형 드러내기, 공유 요소 전환은 바로 바뀌고, 차례 등장과 +1 떠오름, 날아가기는 생략한다.
- 반복 효과(`glowBorder`, `sparkle`, `skeleton`, 글자 효과, 움직이는 배경, 로딩 링, 입력 중 점, 스토리 링 회전)는 요소가 창 밖으로 스크롤되어 나가 있는 동안 멈춘다.
- 배경 효과는 앱이 백그라운드로 가면(Lifecycle STARTED 미만) 멈추고, `motionTilt`는 센서를 놓는다.

움직이는 배경(`MeshGradientBackground`, `AuroraBackground`)은 시트나 다이얼로그가 열려 있는 동안 멈춘다. 뒤 화면은 블러에 가려 움직임이 보이지 않으므로, 블러를 매 프레임 다시 하지 않으려는 것이다. 직접 만든 움직이는 배경도 같은 규칙을 따르게 하려면 `KineticaScaffold`의 `background` 안에서 `shouldPauseBackground()`를 읽어 시계를 멈춘다.

## 넓은 화면과 폴더블

화면 폭에 따라 배치를 바꾸는 컴포넌트와 창 정보 도우미다. 두 칸으로 나누는 기준 폭은 `KAdaptiveDefaults.TwoPaneMinWidth`(600dp)이고, 컴포저블이 받은 폭으로 판단하므로 멀티 윈도우에서도 맞게 동작한다.

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KListDetail` | 좁으면 상세가 옆에서 밀려 들어오고, 넓으면 목록과 상세를 두 칸으로 놓는다. 반쯤 접은 폴더블에서는 두 칸 경계를 힌지에 맞춘다. 접고 펼쳐도 선택과 스크롤 위치가 유지된다 | `selected`, `onBack`, `listWidth`(기본 360dp), `emptyDetail`, `detailBackground` |
| `KNavigationRail` | 화면 시작 쪽에 세우는 내비게이션 레일. 인디케이터가 세로로 늘어났다 줄며 이동한다 | `items`, `header` |
| `KAdaptiveNavigation` | 좁으면 아래 탭 바, 넓으면 레일로 바꾼다. 바뀌어도 내용을 다시 만들지 않으므로 스크롤 위치가 그대로다 | `tabs`, `railHeader` |
| `KTabletopLayout` | 탁자 모드(가로로 반쯤 접음)일 때 `top`을 접힌 선 위에, `bottom`을 아래에 놓는다. 영상과 조작부처럼 보는 내용과 만지는 내용을 나눌 때 쓴다. 탁자 모드가 아니면 `top`을 내용 높이대로 위에 두고 `bottom`이 나머지를 채운다 | `minPaneHeight` |
| `rememberKWindowLayout()` | 지금 창의 폭과 높이, 폭 구간(`KWindowWidth.Compact`, `Medium`, `Expanded`), 자세(`KPosture.Flat`, `Book`, `Tabletop`), 힌지 위치를 돌려준다. `columns(minCellWidth, maxColumns)`로 격자 열 수를 구한다 | `KWindowDefaults.MediumMinWidth`(600dp), `ExpandedMinWidth`(840dp) |
| `Modifier.kReadableWidth()` | 글, 입력 양식, 설정 카드처럼 한 줄로 읽는 내용이 넓은 화면에서 끝없이 늘어나지 않게 폭을 줄여 가운데에 둔다 | `maxWidth`(기본 `KWindowDefaults.ReadingMaxWidth`, 640dp) |

```kotlin
var open by rememberSaveable { mutableStateOf<String?>(null) }
KListDetail(open, onBack = { open = null }, list = {
    LazyColumn { items(mails) { KListItem(it.subject, onClick = { open = it.id }) } }
}) { id -> Text("메일 $id", Modifier.kReadableWidth()) }

val window = rememberKWindowLayout()
LazyVerticalGrid(GridCells.Fixed(window.columns(minCellWidth = 320.dp))) { items(20) { KCard { Text("카드 $it") } } }
```

- `KListDetail`의 상세 상태는 지금 고른 항목 것만 기억하므로 예전 항목을 다시 고르면 처음 상태로 열린다. 두 칸 전환에 쓰려고 붙들어 두는 상세 내용도 최근 8개 항목까지다.
  `detailBackground`에 목록과 같은 배경을 한 번 주면 상세마다 배경을 칠하지 않아도 된다. 두 칸 배치에서는 상세가 바뀌어도 배경이 그대로 있고, 좁은 화면에서는 상세와 함께 밀려 들어온다.
- `KSheet`는 넓은 화면에서 640dp 폭으로 가운데에 놓이고, 세로로 반쯤 접은 폴더블(책 모드)에서는 접힌 선 시작 쪽 칸에 놓인다.
- 펼친 `KMiniPlayer`는 탁자 모드에서 앨범 아트를 접힌 선 위, 조작부를 아래에 둔다. 넓고 낮은 화면에서는 아트와 조작부를 옆으로 놓는다.
- `rememberKWindowLayout()`은 창 크기를 읽으므로 계측 테스트에서 넓은 화면을 흉내 낼 때는 `ForcedSize`가 아니라 `WindowSize`로 창 크기를 바꿔 시험한다.

쇼케이스의 메일 앱(앱 화면 예 → 메일)이 `KListDetail`을, 음악 앱이 `KFloatingTabBar`와 그 `accessory`에 넣은 `KMiniPlayerBar`를 쓴다.

## 호스트 앱에서 쓸 때

### Material 3와 함께

- Material 3 `Card(onClick)`, `Surface(onClick)`, `Button`, `ListItem`은 누를 때 `LocalIndication`이 아니라 컴포넌트가 직접 만든 `ripple()`을 쓴다. 그래서 `KineticaTheme` 안에서도 리플이 나온다.
  리플 없이 쓰려면 `onClick` 없는 `Card` 안에 `Modifier.kClickable(shape)`을 붙이거나 `KSurface(onClick = …)`, `KCard(onClick = …)`를 쓴다.
- `MaterialTheme`은 `LocalIndication`을 리플로 다시 넣는다. 그래서 `KineticaTheme` 안쪽에서 `MaterialTheme`을 다시 감싸면 그 아래는 리플로 돌아간다.
  `MaterialTheme`은 늘 `KineticaTheme` 바깥에 두고, 화면 일부만 Material 색을 바꿀 때는 `MaterialTheme` 바로 안에 `KineticaTheme`을 한 번 더 감싼다.
- Material `Card`에 `Modifier.glass()`를 붙이면 `Card`가 자기 배경색으로 덮어 글래스가 보이지 않는다. `CardDefaults.cardColors(containerColor = Color.Transparent)`를 주거나 `Box`에 붙인다.
- `KineticaEditor`는 편집기 색을 쓰려고 안에서 `MaterialTheme`을 다시 감싸지만 바깥의 `LocalIndication`을 다시 넣는다. 그래서 `toolbarEnd`나 슬롯에 넣은 호스트 버튼은 편집기 밖과 같은 터치 피드백을 쓴다.

### 다른 SDK 안에서 쓸 때

Kinetica를 안에 넣어 배포하는 SDK는 호스트 앱이 준 설정을 아래 값으로 넘긴다. 모두 `CompositionLocalProvider`로 화면 루트에 넣는다.

| 값 | 뜻 |
| --- | --- |
| `LocalKineticaHaptics` | `false`면 이 키트의 모든 컴포넌트와 `KHaptics`가 진동을 내지 않는다. 기본값은 `true` |
| `LocalKineticaReducedMotion` | `true`나 `false`를 주면 시스템 '애니메이션 삭제' 설정 대신 이 값을 따른다. 기본값 `null`은 시스템 설정. 같은 기준은 `isReducedMotion()`으로 읽어 직접 만든 애니메이션에도 쓴다 |
| `LocalKineticaFillContrast` | 채운 버튼, 배지, 선택된 칩이 지킬 글자 명암비. 기본값은 4.5이고, 못 미치면 강조색을 진하게 고친다. 브랜드 색을 그대로 써야 하면 3.0(굵은 큰 글자 기준)이나 1 이하(고치지 않음)를 준다 |

```kotlin
CompositionLocalProvider(
    LocalKineticaHaptics provides config.enableHaptics,
    LocalKineticaReducedMotion provides config.reduceMotion,   // 호스트가 정하지 않으면 null
    LocalKineticaFillContrast provides 3f,
) {
    KineticaTheme(surface = hostSurface, colors = hostColors) { Editor() }
}
```

### 언어

kinetica-ui의 TalkBack 라벨과 화면 글자는 영어, 한국어, 일본어, 중국어(간체, 번체), 베트남어, 태국어, 인도네시아어, 러시아어, 스페인어, 포르투갈어(브라질), 프랑스어, 독일어로 나온다.
앱이 이보다 적은 언어만 지원하면, 앱이 지원하지 않는 언어의 기기에서 앱 문구는 기본 언어로, Kinetica 문구는 기기 언어로 섞여 나온다. 앱이 지원하는 언어만 남기려면 앱 모듈에 `localeFilters`를 둔다.

```kotlin
// app/build.gradle.kts
android {
    androidResources {
        localeFilters += listOf("en", "ko")
    }
}
```

### `KineticaScaffold` 밖에서 부를 때

`KineticaScaffold` 안에서 부르면 다이얼로그, 시트, 메뉴, 토스트가 스캐폴드 위층에 그려지고 뒤 화면 전체를 블러로 비춘다.
호스트의 Material `Scaffold`나 그냥 `Column` 안에서 불러도 된다. 이때 다이얼로그, 시트, 메뉴, 펼침 메뉴, 기능 안내, 펼친 카드는 전체 화면 Dialog 창으로,
토스트, 스낵바, 아일랜드는 뒤 화면 터치를 막지 않는 Popup 창으로 뜨므로 부른 자리의 배치를 깨뜨리지 않는다.

별도 창으로 뜬 다이얼로그와 시트는 호스트 화면을 기록할 수 없으므로 Android 12 이상에서 시스템 창 블러(`blurBehindRadius`)로 뒤를 흐린다.
기기 설정이나 절전 모드로 창 블러가 꺼져 있으면(일부 기기는 기본으로 꺼져 있다) 블러 없이 어둡게만 하고, 판은 뒤 아이콘이 비치지 않는 불투명한 색으로 칠한다([버전별 동작](platform-behavior.md)).
뒤 화면까지 같은 글래스 느낌을 내려면 화면을 `KineticaScaffold`로 감싼다.

### 직접 만든 글래스 판 안에 글래스 놓기

호스트가 `Modifier.glass`나 `Modifier.kSurface`로 직접 만든 판 안에 글래스 카드를 놓으면, 카드는 판을 건너뛰고 판 뒤 배경을 비춰 판에 구멍이 난 것처럼 보인다.
판 안쪽 내용을 `KGlassLayer { }`로 감싸면 키트 팝업과 같이 판 위 한 겹으로 그린다. 판 자신의 수정자는 `KGlassLayer` 바깥에 둔다.

```kotlin
Box(Modifier.glass(shape = RoundedCornerShape(28.dp)).padding(16.dp)) {
    KGlassLayer {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.glass(shape = RoundedCornerShape(16.dp)).padding(12.dp)) { Text("카드") }
            KSegmentedControl(listOf("켜기", "끄기"), mode, { mode = it })
        }
    }
}
```

### 영상, 지도, 호스트 View 위의 글래스

`AndroidView`로 넣은 EditText, RecyclerView, ScrollView, WebView, TextureView는 글래스 안에서 터치, 스크롤, 입력이 그대로 동작하고, 배경에 두면 블러로 비친다.
SurfaceView(지도, 영상, 카메라)는 창과 다른 표면에 그려져 기록되지 않는다. 그 위의 글래스는 블러 없이 색만 덮이므로, 블러가 필요하면 TextureView를 쓰거나 `backdrop = null`로 fallback 색을 쓴다. 지도 위 핀처럼 블러가 필요 없으면 단색 표면이 낫다.

### 시스템 바 아이콘

- `KineticaScaffold`는 단색과 톤 표면일 때 상태 표시줄과 내비게이션 바 아이콘을 표면 밝기에 맞춘다(`systemBarIcons`).
- 바텀 시트가 열려 콘텐츠가 뒤로 물러나면 `KineticaScaffold`의 `backdropColor`(기본 검정)가 상태 표시줄 뒤에 드러난다. 콘텐츠가 절반 넘게 물러난 동안에는 `systemBarIcons` 값과 상관없이 상태 표시줄 아이콘을 `backdropColor` 밝기에 맞추고, 시트가 내려가면 되돌린다.
  내비게이션 바 아이콘은 건드리지 않는다. `backdropColor`가 투명에 가까우면(알파 0.5 미만) 무엇이 비칠지 모르므로 바꾸지 않는다.
- 사진 뷰어, 펼친 미니 플레이어, 온보딩은 떠 있는 동안 아이콘을 바꾸고 닫으면 되돌린다. 별도 창으로 뜨면 그 창에 적용한다. 배경을 호스트가 정하는 화면(`KExpandHost` 상세 등)에는 `KSystemBarIcons(light = true)`를 둔다.
- 요청이 걸려 있는 동안 호스트가 창의 아이콘 설정을 직접 바꾸면, 요청이 빠질 때 처음 기억한 값으로 덮어쓰지 않고 호스트 값을 둔다.
- 삼성 같은 일부 기기에서는 기본 `enableEdgeToEdge()`가 제스처 내비게이션에서도 반투명 막을 깔아 화면 아래에 흰 띠가 보인다. `enableEdgeToEdge(navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT))`로 부르고 API 29 이상에서 `window.isNavigationBarContrastEnforced = false`로 둔다.

### TalkBack 사용자 정의 동작

> 1.0.0-alpha08부터 들어간다(미공개).

Android는 노드 하나에 사용자 정의 동작을 `KAccessibilityActions.MAX_PER_NODE`(32)개까지만 받고, 넘기면 Compose가 TalkBack 노드 정보를 만들다 앱이 멈춘다. 데이터 수만큼 동작을 만드는 화면에서는 `Modifier.kCustomActions(actions)`로 붙이거나 목록에 `kFitted()`를 불러 앞에서부터 32개만 남긴다. 넘친 동작은 버려지므로 자주 쓰는 동작을 앞에 두고, 잘릴 수 있는 동작은 화면의 버튼이나 메뉴로도 할 수 있게 한다. 빈 목록이면 아무것도 달지 않는다.

```kotlin
Row(Modifier.kCustomActions(listOf(CustomAccessibilityAction("삭제") { delete(); true }) + moveActions)) { Text("항목") }
```

### XML(View) 화면

Compose 코드 없이 `com.naury.kinetica.ui.view`의 진입점을 쓴다.

```kotlin
val sheet = KSheets.show(this, R.layout.sheet_share, KPopupOptions(title = "공유"))
sheet.contentView?.findViewById<Button>(R.id.close)?.setOnClickListener { sheet.dismiss() }
KDialogs.show(this, confirmView)
KToasts.show(this, "저장했습니다")
```
```java
KPopupHandle sheet = KSheets.show(this, R.layout.sheet_share);
sheet.setOnDismissListener(() -> refresh());
```
```xml
<com.naury.kinetica.ui.view.KSurfaceView
    android:layout_width="wrap_content" android:layout_height="wrap_content"
    app:kinetica_surfaceStyle="cleanLight" app:kinetica_cornerRadius="20dp"> … </com.naury.kinetica.ui.view.KSurfaceView>
```

- 액티비티는 `ComponentActivity`(AppCompatActivity, FragmentActivity 포함)여야 한다. Fragment에서는 `requireActivity()`와 `KPopupOptions(lifecycleOwner = viewLifecycleOwner)`를 넘긴다.
- `KPopupOptions`로 표면(`surface`), TalkBack 창 이름(`title`), 뒤로 가기로 닫을지(`cancelable`), lifecycle 소유자를 정한다.
- 시트와 다이얼로그는 액티비티 화면 위에 겹친 레이어에 그려지고 그 아래 View를 블러로 비춘다(API 31 이상, [버전별 동작](platform-behavior.md)). 키보드가 올라오면 함께 올라오고, 뒤로 가기로 닫힌다(`cancelable = false`면 닫히지 않음).
- 화면 회전 등으로 액티비티가 다시 만들어지면 열린 창은 애니메이션 없이 정리된다. 회전 뒤에도 열어 두려면 `onSaveInstanceState`에 열림 여부를 저장했다가 다시 띄운다.
- 메인 스레드에서만 부른다.
- `KSurfaceView`의 `app:kinetica_surfaceStyle`은 글래스 값(`liquid`, `acrylic` 등)과 함께 `cleanLight`, `cleanDark`, `solidOneUi`, `solidOneUiDark`, `solidMaterial`, `solidMaterialDark`, `tonal`, `tonalDark`를 받는다.
  코드에서는 `surfaceStyle = SurfaceStyles.CleanLight`처럼 넘긴다. 안쪽 글자 색은 `contentColor`와 `setOnContentColorChangeListener`로 받는다. 앱 테마에서 기본 스타일을 정하려면 `kinetica_surfaceViewStyle` 속성을 쓴다.

## 성능

실기기(Galaxy Z Fold7 메인 화면, 1968×2184, 120Hz, release 빌드)에서 쇼케이스 화면을 위아래로 스크롤하며 잰 값이다. 측정은 글래스 표면에서 했고, 단색과 톤 표면은 배경을 기록하지 않으므로 이보다 가볍다.

| 화면 | 프레임 p50 | p90 | 끊김(기한 놓침) |
| --- | --- | --- | --- |
| 첫 화면(글래스 카드 9개, 움직이는 배경) | 13 ms | 14 ms | 0.34% |
| UI 키트(바, 탭 바, 카드, 사진 위 글래스) | 13 ms | 15 ms | 0.22% |
| 모션 효과 | 12 ms | 14 ms | 0.22% |
| 컴포넌트(컨트롤 30여 개, 휠 피커, 캐러셀) | 13 ms | 17 ms | 0.39% |
| 컴포넌트 효과 탭 스크롤 | 12 ms | 14 ms | 0.09% |
| 물결 왜곡을 누른 채 끌기 | 12 ms | 12 ms | 0% |
| 파티클(눈, 불꽃놀이, 거품, 불꽃) | 13 ms | 13~14 ms | 0% |
| 방울 묶음 펼치기와 접기 | 13 ms | 13 ms | 0% |
| 홀로그램 카드를 끄는 중 | 17 ms | 18 ms | 0~0.45% |
| 앱 화면 예(음악, 건강) | 7~13 ms | 9~14 ms | 0~0.11% |
| 메일 두 칸(목록, 본문 스크롤) | 17 ms | 18~19 ms | 0~0.08% |

p50이 120Hz 한 프레임(8.3 ms)보다 큰 것은 입력부터 화면 표시까지 걸린 시간이라서다. 위 측정에서 모두 초당 118프레임 안팎으로 그렸다.
메일 두 칸과 홀로그램 카드는 GPU 시간 p50이 11~12 ms로 다른 화면보다 길지만, 앞 프레임과 겹쳐 그려지므로 끊김으로 이어지지 않았다.

- 글래스는 배경을 블러 반경에 맞춰 낮은 해상도로 기록해 흐린 뒤 늘려 그린다(블러 12px 미만은 원래 해상도, 48px 미만은 1/2, 그 이상은 1/3). 흐린 결과라 화질 차이는 거의 없고,
  목록에 글래스가 많을 때 새 항목이 들어오며 생기던 GPU 메모리 할당이 줄어 컴포넌트 화면 끊김이 5.15%에서 0.1% 안팎으로 줄었다.
- 페이저, 지연 목록, 이동 애니메이션은 글래스를 다시 그리지 않고 부모 레이어만 옮긴다. 글래스는 위치가 바뀌면 배경 레이어의 이동량만 고쳐서, 다시 그리지 않고도 놓인 자리의 배경을 비춘다.
- 그래도 글래스 하나마다 블러 층을 하나 더 그리므로, 작은 버튼마다 글래스를 쓰기보다 큰 카드나 바에 쓰는 편이 낫다. 버튼은 `Filled`나 `Tonal` 베리언트를 권한다.
- 효과 값은 그리기 단계에서 읽으므로 애니메이션 중에 재구성하지 않는다. `LazyColumn` 300행에 효과, 글래스, 배지, 로딩 표시, 차트, 말풍선 등을 놓아도 애니메이션 중에 행을 다시 구성하지 않는 것을
  `HostUsageTest`, `KFormsTest`, `KButtonsChipsCardsTest`, `KFeedbackTest`, `KDataChartsTest`, `KMotionExtrasTest`가 확인한다.
- 소프트웨어 렌더러(SwiftShader 에뮬레이터)에서는 블러가 매우 느리다. 에뮬레이터는 `-gpu host`로 실행한다.

### 영상 위 글래스

영상 통화처럼 `background`에 TextureView 영상을 두고 그 위에 글래스 바를 띄우면, 블러는 영상 프레임이 바뀔 때만 다시 한다(30fps 영상이면 120Hz 화면에서 네 프레임에 한 번).

- 글래스는 배경 기록과 자기 레이어 크기가 그대로면 레이어를 다시 기록하지 않는다. 바 위 숫자 굴림이나 테두리 애니메이션 때문에 글래스가 다시 그려져도 HWUI가 지난 블러 결과를 그대로 쓴다.
  배경을 기록하는 요소도 자기 레이어에 두어, 형제나 부모가 다시 그려질 때 배경 기록을 같은 내용으로 다시 하지 않는다(`GlassRedrawCostTest`).
- 바는 기본으로 배경과 콘텐츠를 함께 비춘다. 그래서 콘텐츠 안에서 매 프레임 움직이는 요소(말하는 사람 테두리 등)가 있으면 바 블러도 매 프레임 다시 한다.
  바 뒤로 보일 것이 영상뿐이면 바에 `LocalScaffoldBackground`를 비추게 한다. 스타일이 같으면 콘텐츠 글래스와 블러 기록 하나를 함께 쓴다.

```kotlin
bottomBar = {
    CompositionLocalProvider(LocalGlassBackdrop provides LocalScaffoldBackground.current) { CallDock() }
}
```

- 블러 반경은 모양을 보고 고르면 된다. Fold7 영상 통화 화면에서 바 블러를 12, 18, 24, 32dp로 바꿔 재도 프레임 p50 9~11 ms, p90 13~16 ms로 차이가 없었다.
  기록 해상도는 반경에 맞춰 알아서 낮춘다(밀도 2.6 기준 약 5dp 미만은 원래 해상도, 18dp 미만은 1/2, 그 이상은 1/3). 비용을 가르는 것은 반경이 아니라 블러를 몇 프레임마다 다시 하느냐다.
- `background` 칸 안의 무엇이든 바뀌면 배경 기록 전체가 다시 그려진 것으로 처리되어, 그 프레임에 모든 글래스 블러를 다시 한다. 말하는 사람 테두리나 말하기 고리처럼 매 프레임 움직이는 장식은 `background`가 아니라 `content` 층에 같은 자리로 올린다. `background`에는 영상과 정적인 바탕만 둔다.
- 블러를 몇 프레임에 한 번으로 솎지 않는다. 배경을 초당 30번만 바꾸게 했더니 블러가 바뀌는 프레임에 비용이 몰려 그 프레임이 마감을 놓쳤다(Fold7 스크롤 끊김 0.1%에서 8~13%로 늘었다).

## 통화

영상 통화와 음성 통화 화면을 만드는 부품과, 그 부품만으로 만든 완성 화면이다. 키트는 UI와 상호작용만 맡고 영상과 오디오는 다루지 않는다. 영상은 호스트가 슬롯에 `AndroidView`(TextureView, SurfaceView)나 Compose 렌더러로 넣는다.

부품은 호스트 상태(`StateFlow`)를 키트 데이터 클래스로 바꾸지 않고 원시 값, 람다, 슬롯으로 받는다. 완성 화면 `KCallScreen`만 상태 하나(`KCallState`)와 콜백 묶음(`KCallActions`)을 받는다.

### 부품

| 컴포넌트 | 하는 일 | 주요 파라미터 |
| --- | --- | --- |
| `KCallControlButton` | 원 안 아이콘과 아래 이름표. 켜짐은 원을 채우고, 진행 중은 둘레가 맥박처럼 뛰고, 끊기와 받기는 늘 그 색으로 채운다. TalkBack은 '마이크, 꺼짐, 새 항목 2개'처럼 한 번에 읽는다. 상태 문구에 개수를 이미 넣었다면 `badgeDescription = ""`로 배지를 따로 읽지 않게 한다 | `checked`(null이면 상태 없는 버튼), `checkedIcon`, `tone`, `pending`, `badge`, `badgeDescription`, `size`, `showLabel` |
| `KCallDock` | 버튼 막대. 폭이 모자라면 원을 48dp로 줄이고, 그래도 넘치면 필수가 아닌 버튼을 끊기 앞 '더보기'로 접는다. '더보기' 배지는 접힌 버튼 배지의 합이다 | `items: List<KCallDockItem>`, `onMore`(null이면 시트를 직접 연다), `onItemPositioned`(버튼 위치), `vertical`. 버튼을 직접 넣는 `KCallDock { }`도 있다 |
| `KCallTopBar` | 제목, 연결 품질, 통화 시간, 인원, 녹화와 암호화 배지를 담은 상태 캡슐과 앞뒤 버튼. 글자가 커져도 끝 버튼은 밀려나지 않고, 부가 칩은 다 들어갈 때만 보인다 | `startedAtMillis`, `participantCount`, `quality`, `navigation`, `chips`, `actions` |
| `KParticipantTile` | 영상 슬롯, 카메라가 꺼지면 아바타와 말하기 물결, 이름표, 마이크 꺼짐과 손 들기와 약한 연결 표시, 말하는 동안 글로우 테두리. 누르면 `onClick`, 길게 누르면 고정한다 | `video`, `speaking`, `audioLevel: () -> Float`, `mirror`, `screenShare`, `nameTag`, `layer` |
| `KParticipantGrid` | 인원과 화면 비율에 맞춘 격자(세로 폰은 3~4명 2×2, 5~6명 2×3, 가로 화면은 6명 3×2), 1:1 전체 화면과 내 작은 창, 크게 보기와 한 줄 띠, 9명이 넘으면 쪽 넘김(덜 찬 마지막 쪽도 같은 칸 크기로 가운데). 보이는 칸 근처만 그린다 | `participants`와 `key`(호스트 목록 그대로), `focusKey`, `selfKey`, `contentPadding`, `columns`(열 수를 직접 정할 때), `layer`, `tile` |
| `KSelfView` | 끌어서 놓으면 붙는 내 영상 창. 던진 속도로 0.1초 더 미끄러진 자리에서 가까운 모서리를 고르고 그 속도를 이어받아 붙는다. '애니메이션 삭제'면 바로 붙고, 화면을 돌리거나 접었다 펴도 같은 모서리에 남는다 | `rememberKSelfViewState()`, `size`, `contentPadding` |
| `KCallStatusView` | 연결 중, 호출 중, 대기, 재연결, 종료, 실패 화면. 펄스 링과 아바타, 문구(바뀌면 TalkBack이 읽는다), 단계에 맞는 버튼 | `status`, `title`, `message`, `detail`, `onCancel`, `onRetry`, `onClose`, `summary` |
| `KIncomingCall`, `KIncomingCallScreen` | 걸려 온 전화. 버튼 방식과 밀어서 받기 방식, 영상 통화의 음성과 영상 받기, 빠른 답장 시트 | `onAccept`, `onDecline`, `onAcceptVideo`, `onMessage`, `quickReplies`, `style` |
| `KCallBanner`, `KCallBubble`, `KRaisedHandPill` | 화면 공유 경고와 오류 배너, 버튼 위에 꼬리를 단 말풍선, 손 든 동안의 캡슐 | `liveRegion`, `anchor`(`onItemPositioned` 값), `durationMillis` |
| `KReactionOverlay`, `KReactionPicker` | 아래에서 떠오르는 이모지 반응(최대 8개)과 반응 고르기. `confetti`에 넣은 반응(예: 🎉)이 오면 그 자리에서 색종이(`ConfettiHost`)도 터뜨린다. 기본은 끔이고 '애니메이션 삭제'면 터뜨리지 않는다 | `rememberKReactionState().send(emoji, from)`, `confetti` |
| `KParticipantRow`, `KAudioRouteList` | 참가자 목록 행(상태를 글자로도 쓴다)과 오디오 출력 고르기 | `onPin`, `onMute`, `onRemove`, `routes`, `selectedId` |
| `KAudioLevelIndicator`, `KNetworkQualityIndicator`, `KCallTimer`, `KOngoingCallPill` | 소리 크기 막대와 고리, 연결 품질 막대, 굴러가는 통화 시간, 다른 화면 위 통화 캡슐 | `level: () -> Float`, `quality`, `startedAtMillis` |
| `rememberKCallChromeState`, `Modifier.kCallChromeTouches` | 영상 통화의 바 자동 숨김. 마지막 터치 뒤 4초(접근성 권장 시간이 더 길면 그 값), TalkBack이 켜져 있으면 숨기지 않는다 | `autoHide`, `holdVisible`, `timeoutMillis` |
| `rememberKStableSpeaker` | 발표자 보기에서 1.5초 넘게 말해야 큰 화면을 바꾼다 | `speakingKey`, `delayMillis` |

### 완성 화면

```kotlin
KCallScreen(
    state = KCallState(
        phase = KCallPhase.Connected,
        participants = people.map { KCallParticipant(it.id, it.name, isLocal = it.isLocal, isMuted = it.muted, isVideoOn = it.cameraOn, isSpeaking = it.speaking) },
        startedAtMillis = call.connectedAt,
    ),
    actions = KCallActions(onEnd = vm::hangUp, onToggleMute = vm::toggleMute, onToggleCamera = vm::toggleCamera, onShareScreen = ::requestShare),
    video = { p -> VideoRenderer(p.id) },
    audioLevel = { id -> levels.value[id] ?: 0f },
)
```

넘기지 않은 콜백의 버튼은 화면에 없다. `KCallState.isVideoCall`이 false면 음성 화면을 그리고, 참가자 수에 따라 1:1 배치와 그룹 배치를 고른다. 참가자, 오디오 출력, 반응, 더보기 시트가 들어 있고, 입퇴장과 손 들기는 `island`로 알린다. `confettiReactions`(기본 🎉)에 든 반응이 오면 색종이도 함께 터진다.

가로로 눕혀 높이가 480dp보다 낮으면 조작 막대가 끝 쪽 세로 막대로 옮겨 간다. RTL이면 왼쪽이다. 무대는 그 폭만큼 끝 쪽을 비우고, 막대가 숨을 때는 옆으로 빠진다.

일부만 바꾸려면 `dock`, `extraDockItems`, `topBarActions`, `nameTag`, `gridColumns`를 쓴다. `dock`은 기본 버튼 목록과 세로 자리인지를 함께 받는 슬롯이고, `gridColumns`는 영상 격자 열 수로 `KParticipantGrid`의 `columns`와 같다. 화면 속 화면(PiP) 창에서는 `pictureInPicture = true`로 한 사람만 그린다.
소리 크기는 초당 수십 번 바뀐다. 이 값 때문에 화면 전체를 다시 구성하지 않도록 데이터 클래스가 아니라 `audioLevel` 람다로 받는다.

이 밖에 입장 전 화면 `KCallLobby`(미리보기 슬롯, 마이크 소리 크기, 마이크와 카메라 켜고 끄기, 이름, 참여 버튼)와 걸려 온 전화 화면 `KIncomingCallScreen`이 있다.

### 부품으로 직접 조합하기

영상은 `background`에, 이름표와 글로우 테두리는 `content`에 같은 자리로 그린다. 같은 `KParticipantGridState`를 두 층에 넘기면 타일이 같은 자리로 함께 움직인다. 바는 `LocalScaffoldBackground`를 비춰 영상만 블러한다([영상 위 글래스](#영상-위-글래스)).

```kotlin
val chrome = rememberKCallChromeState(autoHide = isVideo, holdVisible = sheetOpen || reconnecting || sharing)
val grid = rememberKParticipantGridState()
val tiles = @Composable { layer: KCallLayer ->
    KParticipantGrid(people, key = { it.id }, state = grid, focusKey = pinnedId, selfKey = me.id, contentPadding = stagePadding, layer = layer) { p, _ ->
        KParticipantTile(p.name, video = if (p.cameraOn) ({ VideoRenderer(p.id) }) else null, speaking = p.speaking,
            audioLevel = { levels.value[p.id] ?: 0f }, onClick = { if (chrome.isVisible) pin(p.id) else chrome.show() }, layer = layer)
    }
}
KineticaScaffold(
    Modifier.kCallChromeTouches(chrome),
    background = { tiles(KCallLayer.Video) },
    bottomBar = {
        CompositionLocalProvider(LocalGlassBackdrop provides LocalScaffoldBackground.current) {
            AnimatedVisibility(chrome.isVisible) { KCallDock(dockItems, onItemPositioned = { key, rect -> if (key == "audio") audioAnchor = rect }) }
        }
    },
) { tiles(KCallLayer.Overlay) }
```

영상 View는 Compose 위에 그려질 수 있으므로 상단 배너가 있으면 그 높이만큼 `contentPadding`의 위쪽을 늘려 무대를 내린다. 숨김을 막아야 하는 조건(시트, 재연결, 미디어 오류, 내 화면 공유, 다른 통화가 오디오를 가져감, 말풍선 표시, 상대 없음)은 모두 `holdVisible`에 넣는다.

### 통화 화면 성능

- 소리 크기, 글로우 테두리, 말하기 물결은 그리기 단계에서 읽으므로 매 프레임 바뀌어도 다시 구성하지 않는다. 소리 크기는 늘 람다로 넘긴다.
- 띠와 쪽 넘김은 보이는 칸 근처의 타일만 컴포지션에 남겨 영상 렌더러 수를 보이는 만큼으로 줄인다. 보이는 칸이 바뀔 때만 다시 구성한다.
- 바 자동 숨김은 터치마다 상태를 바꾸지 않고 숨김 시계만 다시 시작하므로, 만지는 동안 화면을 다시 구성하지 않는다.
- `KCallScreen`은 영상 위 표면으로 테마 표면의 어두운 짝(`surface` 기본값)을 써 글자 대비를 지킨다.

## 쇼케이스에서 확인하기

`sample-showcase` 첫 화면은 UI 키트를 가장 크게 두고, 그 아래에 고급 기능(대시보드 보드, 화면 만들기, 서버 화면, XML 화면)을 작게 둔다. 표면 종류와 프리셋, 밝기, 형태(디자인 언어)는 모든 화면 상단 바의 모양 버튼이 여는 시트 한 곳에서 고르고, 모든 데모가 그 값을 따른다. UI 키트를 누르면 분류별 허브가 열린다.

- **표면과 디자인**: 같은 컴포넌트를 글래스, 단색, 톤 프리셋마다 나란히 그려 비교하고, '형태' 줄에서는 지금 표면 그대로 디자인 언어 6종을 나란히 그린다. 프리셋이나 형태의 적용 버튼을 누르면 앱 전체 모양이 그 값으로 바뀐다. 아래에서 다이얼로그, 바텀 시트, 토스트, 탭 바, 컨트롤, 당겨서 새로 고침을 직접 눌러 본다.
- **앱 화면 예**: 컴포넌트를 조합해 만든 실제 앱 같은 화면 14개다. 형태는 늘 모양 설정을 따르고, 표면은 기본으로 설정을 따르되 목록 위의 '앱 추천'을 고르면 앱마다 추천하는 표면을 쓴다. 칸 오른쪽 위에 앱의 추천 표면을 적어 두었다. 사진이 주인공인 소셜 피드는 표면이 화면 설계의 일부라 단색으로 고정했다. 전화 앱의 걸려 온 전화와 음성 통화는 완성 컴포넌트로 만들었고, 영상 통화는 상단 버튼으로 `KCallScreen` 판과 부품을 직접 조합한 판을 바꿔 볼 수 있다.
- **컴포넌트**: 이 문서의 컴포넌트가 모두 탭 10개에 나뉘어 있다. 탭 이름은 '기본', '입력', '미디어', '효과', '버튼·칩·카드', '내비게이션·오버레이', '피드백·로딩', '데이터·도메인', '소셜·모션', '통화'다. 허브에서 종류를 누르면 그 탭으로 열린다.
- **모션과 화면 전환**: 모션 효과(효과 수정자와 [33 모션 효과](33-effects.md)의 프리셋), 화면 이동, 장면 전환.
  - 화면 이동: 전환 22종을 칩으로 골라 목록에서 상세, 더 깊은 화면까지 쌓아 본다. 쇼핑 상세(Push, Parallax), 설정 하위 화면(CardStack), 새 글(SheetStack 두 겹), 전체 화면 다이얼로그(`cover(Bottom)`), 온보딩에서 홈(Uncover), 앱 열기(Zoom), 스토리(Cube), 카드(Flip), 보정 전후(Wipe), 미디어(BlurDissolve), 누른 버튼에서 퍼지는 테마 전환(원 reveal)과 축하 화면(별 reveal) 예가 있다. 그 아래에서 `KTransitionContent` 탭 전환(TabSlide, SharedAxisX, FadeThrough)과 컨테이너 변환(Card, `listRow`, `fab`, 사진에서 `KImageViewer`)을 본다.
  - 장면 전환: 홈, 상품, 결제 세 화면 번들을 `RemoteKineticaPlayer(bundle, sceneId)`로 재생하며 전환 14종과 방향을 고른다. 뒤로 가기는 `forward = false`다. 중간 프레임 탭에서는 `SceneTransition(from, to, spec, progress)`를 슬라이더로 멈춰 본다.

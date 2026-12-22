# 35 — UI kit (`kinetica-ui`)

> Summary of the Korean [35-ui-kit.md](../35-ui-kit.md) at commit `367a320` (2026-11-20). If the two differ, the Korean version is current.
> This page covers the overview, installation, theme, surface styles, and a component index. Every option, parameter table, and caveat lives in the Korean guide; each section below links to it.

Compose components and motion effects you can drop straight into app screens: buttons and text fields, dialogs, bottom sheets, toasts, charts, chat, photo viewer, and more.
Every component follows a surface style (`SurfaceStyle`). Pick one for the whole app — see-through glass, solid without blur, or a tonal surface lightly tinted with the accent color — and override it per component when needed.
This module works on its own, without the other Kinetica modules.

If you are new, start with the [Quick start](36-quick-start.md) and come back here to find components.

## Installation

```kotlin
implementation("com.naurylab:kinetica-ui:1.0.0-alpha06")
```

Built on Compose foundation; it does not depend on Material 3 and works next to it. It brings in `androidx.window` to read foldable state.

Features added after 1.0.0-alpha06 are only in the development build until 1.0.0-alpha08 is published (unreleased). They are marked "1.0.0-alpha08, unreleased" below; the full list is in the [CHANGELOG](../../CHANGELOG.md).

Naming rules:

- Theme and scaffold: `KineticaTheme`, `KineticaScaffold`, `KineticaColors`, `LocalKinetica…`
- Components: the `K` prefix (`KButton`, `KSheet`, `KDialog`, `KTabBar`, `KTextField`, `KSurface`, …). State holders and defaults follow the same rule (`rememberKToastState`, `KSheetDefaults`).
- Modifiers: start with `k` (`Modifier.kClickable`, `kBadge`, `kSurface`, `kContextMenu`).
- Only the blur effect itself uses the word glass: `Modifier.glass`, `GlassStyle`, `GlassStyles`, `GlassBackdrop`, `glassBackdrop`.

## Scaffold

```kotlin
var selected by rememberSaveable { mutableIntStateOf(0) }
val listState = rememberLazyListState()
KineticaScaffold(
    background = { Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF8EC5FC), Color(0xFFE0C3FC))))) },
    topBar = { KTopAppBar("Photos", state = rememberKTopAppBarState(listState)) },
    bottomBar = { KTabBar(listOf(KTab("Home", Icons.Rounded.Home), KTab("Search", Icons.Rounded.Search)), selected, onSelect = { selected = it }) },
) { padding ->
    LazyColumn(state = listState, contentPadding = padding) {
        items(30) { i -> KCard(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Text("Photo $i") } }
    }
}
```

Content draws under the bars, so it scrolls visibly behind them; take the bar insets from `padding`. On a glass surface the scaffold records the screen in layers so that glass never blurs itself: content glass shows the background, the bars show background and content, and dialogs, sheets, and toasts show the whole screen. Solid and tonal surfaces record nothing and have no blur cost.
For full-width bars, prefer `SurfaceStyles.BarGlass` (`BarGlassDark` on dark screens). To blur only the bars and keep lists solid, pass glass to `surface` and a solid style to `contentSurface`.
Details: [Scaffold](../35-ui-kit.md#화면-골격-kineticascaffold).

## Theme

`KineticaTheme` sets the surface style, accent colors, font, and touch feedback at once. Wrap the screen root once; components use these values unless you pass something directly.

```kotlin
MaterialTheme(colorScheme = scheme) {
    KineticaTheme(
        darkTheme = dark,
        surface = KAdaptiveSurfaces.Clean, // CleanLight when light, CleanDark when dark (1.0.0-alpha08, unreleased)
        colors = KineticaColors.from(MaterialTheme.colorScheme),
        textStyle = MaterialTheme.typography.bodyLarge,
    ) { App() }
}
```

When you set colors yourself, pass each color with its matching content color. Material's dark `error` (#FFB4AB by default) is a light color meant for a dark `onError`; passing only `destructive` makes filled buttons darken it to reach 4.5:1 contrast with white text, which turns it a muddy pink. `KineticaColors.from(colorScheme)` pairs them for you ([With Material themes](#with-material-themes)).

| Parameter | Meaning |
| --- | --- |
| `darkTheme` | Defaults to the system dark mode. Pass your own value if the app controls dark mode. Read it inside with `KineticaTheme.isDarkTheme` |
| `surface` | Default surface style. Without it, `SurfaceStyles.Liquid` or `LiquidDark` depending on `darkTheme`. A light/dark pair such as `KAdaptiveSurfaces.Clean` uses the side that matches `darkTheme` (pairs are 1.0.0-alpha08, unreleased) |
| `colors` | `KineticaColors(accent, onAccent, positive, destructive, onPositive, onDestructive)` |
| `textStyle` | Only font settings (fontFamily, …) are taken; components set size, weight, and line height |
| `textScale` | Multiplier for kit text sizes. Defaults to 1 and applies on top of the system font scale (1.0.0-alpha08, unreleased) |
| `indication` | The inner `LocalIndication`. Defaults to `KIndication()`; `null` keeps the host's value |
| `design` | The design language that sets component form (see below) |

For your own components, read `KineticaTheme.surface`, `KineticaTheme.colors`, `KineticaTheme.textStyle`, and the type scale `KineticaTheme.typography` (`largeTitle` 34sp down to `micro` 11sp).
Details: [KineticaTheme](../35-ui-kit.md#kineticatheme).

### With Material themes

(1.0.0-alpha08, unreleased)

In a Material 3 app, one `ColorScheme` gives you both the kit colors and a solid surface. Both functions take Material 3 types, so the app must depend on `androidx.compose.material3:material3`; the kit itself does not pull in Material 3.

| Function | What it builds |
| --- | --- |
| `KineticaColors.from(colorScheme)` | `accent`/`onAccent` = `primary`/`onPrimary`, `destructive`/`onDestructive` = `error`/`onError`. `positive` is not in Material 3, so it stays the default green; pass it as an argument to change it |
| `SurfaceStyles.material(colorScheme)` | A solid surface: cards use `surfaceContainer`, the background `surface`, text `onSurface`, secondary text `onSurfaceVariant`, tracks `surfaceContainerHighest`. A dark scheme gives a dark surface |

Dynamic color (Android 12+) works as is: pass `dynamicLightColorScheme(context)` or `dynamicDarkColorScheme(context)` as the scheme. For a glass surface, change only `surface` (for example `KAdaptiveSurfaces.MaterialGlass`) and keep `colors`. In Kotlin both functions are extensions, so import `com.naury.kinetica.ui.from` and `com.naury.kinetica.ui.material` (the IDE does this for you). Details: [Material themes](../35-ui-kit.md#material-테마와-함께-쓰기).

## Surface styles

| Kind | How it draws | Presets |
| --- | --- | --- |
| `SurfaceStyle.Glass(style)` | Blurs and shows the background. `GlassStyle` sets the blur | `SurfaceStyles.Liquid`, `LiquidDark`, `Acrylic`, `AcrylicDark`, `OneUiGlass`, `OneUiGlassDark`, `Vision`, `Frosted`, `Mica`, `MicaDark`, `MaterialGlass`, `MaterialGlassDark`, `HarmonyOs`, `Obsidian`, `Pastel`, and full-width bar styles `BarGlass`, `BarGlassDark` |
| `SurfaceStyle.Solid(…)` | Solid color, with optional border (two-color gradient with `borderEnd`), shadow (`shadowColor`), and top sheen (`sheen`) | `SurfaceStyles.CleanLight`, `CleanDark`, `OneUi`, `OneUiDark`, `Material`, `MaterialDark`, `LiteGlass`, `LiteGlassDark` |
| `SurfaceStyle.Tonal(accent, dark, elevation)` | Lightly tinted with the accent color, with a faint accent border so stacked tonal surfaces stay distinct | `SurfaceStyles.Tonal`, `TonalDark`, `SurfaceStyles.tonal(color, dark)` |

```kotlin
// A different surface for one component
KSheet(open, onDismissRequest = { open = false }, surface = SurfaceStyles.tonal(Color(0xFF2E7D32))) { Text("Shipping info") }

// Your own element on the same surface
Box(Modifier.kSurface(shape = RoundedCornerShape(20.dp)).padding(16.dp)) { Text("Custom card") }
```

- Every component takes `surface: SurfaceStyle = KineticaTheme.surface` and draws with `Modifier.kSurface(surface, shape)`. `kSurface` does not clip; add `clip(shape)` to keep touch feedback inside the shape.
- Content color, touch feedback color, and system bar icon brightness come from the surface style.
- Dialogs and sheets use `surface.forPopup()`: stronger blur and denser tint for glass, a larger shadow for solid and tonal.
- `LiteGlass` and `LiteGlassDark` are lightweight glass without blur: translucent fill, sheen, gradient border, and shadow only. They look the same from API 26 and cost the same as solid. Use them for small elements floating over a canvas or video.
- `contentMuted` and `raised` on `SurfaceStyle.Solid` let you bring a host palette's secondary text color and raised surface color.
- Solid and tonal surfaces do not follow dark mode by themselves. Pass a light/dark pair `KAdaptiveSurface` instead (1.0.0-alpha08, unreleased): `KineticaTheme(surface = KAdaptiveSurfaces.Clean)` uses `CleanLight` or `CleanDark` depending on `darkTheme`. Presets are `Clean`, `OneUi`, `Material`, `LiteGlass`, `Tonal`, `Liquid`, `Acrylic`, `OneUiGlass`, `Mica`, `MaterialGlass`, `BarGlass`, and `KAdaptiveSurfaces.tonal(color)`; build your own with `KAdaptiveSurface(light, dark)`. For a single component or `KineticaScaffold`, pass the side for the current theme, such as `KAdaptiveSurfaces.Clean.current`.

Details: [Surface styles](../35-ui-kit.md#표면-스타일-surfacestyle), [Glass over a specific image](../35-ui-kit.md#특정-이미지-위에-글래스-올리기), [Glass effects](../35-ui-kit.md#글래스-효과), [Dimensions](../35-ui-kit.md#치수-기준), [Icons](../35-ui-kit.md#아이콘-kicons).

## Variants, tones, and design languages

- **Variants and tones**: `KVariant` (`Filled`, `Tonal`, `Outlined`, `Text`, `Elevated`, `Glass`) sets the shape; `KTone` (`Accent`, `Neutral`, `Destructive`, `Positive`) sets the color role. Both are independent of the surface style, and text colors are corrected to reach 4.5:1 contrast. [Details](../35-ui-kit.md#베리언트와-톤)
- **Design language**: `design = KineticaDesigns.Cupertino` (default), `Material`, `OneUi`, `Fluent`, `Brutal`, `Soft`. It sets corners (`KineticaShapes`, `KSquircleShape`), depth (`KDepth`), density (`KDensity`), type weights, motion (`KineticaMotion`), and control shapes (`KineticaControls`). Change part of a preset with `copy(…)`. [Details](../35-ui-kit.md#디자인-언어와-형태)
- **Touch feedback**: `KIndication` instead of the rectangular ripple; `Modifier.kClickable(shape)` for your own elements. [Details](../35-ui-kit.md#터치-피드백)

## Component index

Names grouped by section, with a one-line description. Each heading links to the Korean section with parameters and examples.

### [Buttons](../35-ui-kit.md#버튼)

| Components | Description |
| --- | --- |
| `KButton`, `KIconButton`, `KLabeledIconButton`, `KIconToggleButton` | Text, icon, labeled icon, and toggle buttons in every variant and tone. Icon and labeled icon buttons take `checked` so TalkBack reads them as toggles, `KIconButton` has a content slot overload, and `KIconToggleButton` takes a `Painter` (1.0.0-alpha08, unreleased) |
| `KFab`, `KExtendedFab` | Floating action buttons |
| `KSplitButton` | Main action joined with a chevron that opens a menu |
| `KButtonGroup`, `KToggleGroup` | Connected button groups with single or multiple selection |
| `KShapeMorphButton`, `KShapeToggle` | Icon buttons whose shape morphs while pressed or when toggled |
| `KBlobButton` | Liquid button that dents where pressed and wobbles back |
| `KShineButton` | Button with a sweeping highlight (1.0.0-alpha08, unreleased) |

### [Selection controls](../35-ui-kit.md#선택-컨트롤)

| Components | Description |
| --- | --- |
| `KCheckbox`, `KTriStateCheckbox`, `KRadio`, `KRadioGroup`, `KSwitch` | Checkbox, radio, and switch |
| `KSelectionBadge` | Numbered badge showing selection order |
| `KSegmentedControl` | Segmented control with a draggable indicator and optional glass lens |
| `KFilterChip`, `KInputChip`, `KAssistChip`, `KSuggestionChip`, `KChipRow`, `KChipGroup` | Chips and chip rows with single or multiple selection |
| `KToggleChip` | Text chip that turns one feature on and off, filled when on (1.0.0-alpha08, unreleased) |
| `KSlider`, `KRangeSlider`, `KDialSlider` | Sliders with snap, reset value, value badge, and a tick dial. `KRangeSlider(minRange)` keeps a minimum gap between the thumbs (1.0.0-alpha08, unreleased) |
| `KCircularSlider`, `KCircularRangeSlider` | Circular sliders with color rings |
| `KStepper`, `KQuantityStepper` | Numeric steppers |
| `KRating` | Star rating |
| `KSlideToConfirm` | Slide all the way to confirm (payment, unlock) |

### [Text input](../35-ui-kit.md#글자-입력), [forms](../35-ui-kit.md#폼-검증), [phone numbers](../35-ui-kit.md#전화번호-입력), [date and time](../35-ui-kit.md#날짜와-시간)

| Components | Description |
| --- | --- |
| `KTextField`, `KTextArea`, `KPasswordField` | Single-line, multi-line, and password fields. `KTextField` and `KTextArea` can drop the label and use the placeholder as its name, and `isError` shows the error state without a message (1.0.0-alpha08, unreleased) |
| `KSearchBar`, `KSearchView` | Search bar and full-screen search |
| `KSelect`, `KAutocomplete` | Dropdown select and autocomplete |
| `KCodeInput`, `KPinDots`, `KKeypad` | One-time code input, PIN dots, and number keypad |
| `KTagInput`, `KAmountInput` | Tag input and currency amount input with presets |
| `KColorPicker`, `KSignaturePad` | Color picker and signature pad |
| `KChatInput` | Chat message input |
| `rememberKFormState`, `KFormRules`, `Modifier.kFormField`, `KFormErrorSummary` | Form validation rules (sync and async), focus on the first error, and error summary (1.0.0-alpha08, unreleased) |
| `KPhoneInput` | Phone number input with country code (1.0.0-alpha08, unreleased) |
| `KWheelPicker`, `KDatePicker`, `KTimePicker` | Wheel, date, and time pickers |
| `KCalendar`, `KWeekStrip` | Month calendar with single or range selection, and a week strip |
| `KDateRangeDialog`, `KTimeRangeDialog` | Date and time range dialogs with presets |

### [Lists](../35-ui-kit.md#목록-행과-섹션), [cards](../35-ui-kit.md#카드), [avatars and badges](../35-ui-kit.md#아바타와-배지)

| Components | Description |
| --- | --- |
| `KListItem`, `KListSection` | List row and grouped section |
| `KSwitchRow`, `KCheckboxRow`, `KRadioRow`, `KValueRow`, `KDisclosureRow` | Rows with a control, value, or chevron |
| `KDivider`, `KVerticalDivider` | Dividers |
| `SwipeActionsRow` | Row that reveals actions when swiped |
| `ReorderableItem`, `Modifier.reorderable` | Long-press drag to reorder in a `LazyColumn`, or in a `LazyRow` with RTL support (1.0.0-alpha08, unreleased) |
| `KExpandable`, `KExpandableGroup` | Expandable sections and accordions |
| `KCard`, `KSelectableCard`, `KMediaCard`, `KHorizontalCard` | Cards |
| `KCarousel`, `KPageIndicator` | Carousel and page indicator |
| `KStackedCards`, `SwipeCardStack` | Stacked cards and a swipe-away card stack |
| `KScratchCard` | Scratch to reveal the content underneath |
| `KAvatar`, `KBadge`, `KStatusBadge` | Avatar with status, badge, and status badge |
| `KLoadingIndicator` | Loading indicator |
| `rememberKLoadMoreState`, `kLoadMoreFooter` | Load the next page at the end of a lazy list or grid (1.0.0-alpha08, unreleased) |

### [App bars and tabs](../35-ui-kit.md#앱-바와-탭), [navigation](../35-ui-kit.md#화면-이동), [transitions](../35-ui-kit.md#화면-이동-전환)

| Components | Description |
| --- | --- |
| `KTopAppBar`, `KTopAppBarDropdownTitle`, `KLargeTitleBar` | Top app bars that collapse on scroll |
| `KTabBar`, `KFloatingTabBar`, `KTopTabs` | Bottom tab bar, floating tab bar, and top tabs |
| `KBottomAppBar`, `KFloatingToolbar` | Bottom app bar and a floating toolbar that collapses on scroll |
| `PushNavigation` | Stack navigation with edge swipe and predictive back; screens below keep their state |
| `KExpandHost`, `KContainerTransform` | Card that grows into a detail screen |
| `KDrawer` | Navigation drawer |
| `KStepIndicator`, `KWizard` | Step indicator and multi-step wizard |
| `KPagination`, `KBreadcrumb` | Pagination and breadcrumb |
| `KIndexBar` | Contacts index bar with haptics |
| `KTransitionContent`, `KTransitions`, `KNavTransitions`, `KFullScreenModal` | Screen transitions for content, `NavHost`, and modals; they reverse on back and follow predictive back |

### [Dialogs and sheets](../35-ui-kit.md#다이얼로그와-시트), [menus and tooltips](../35-ui-kit.md#메뉴-툴팁-안내)

| Components | Description |
| --- | --- |
| `KDialog`, `KAlertDialog` | Dialog and alert with actions, presented as a card or a sheet |
| `KSheet`, `KActionSheet` | Modal bottom sheet and action sheet |
| `KDetentSheet` | Sheet that rests at several heights, like in maps apps |
| `KDropdownMenu`, `KMorphMenu` | Dropdown menu, and a chip that morphs into a menu |
| `KSpeedDial` | Floating button that fans out actions |
| `Modifier.kContextMenu`, `tooltipOnLongPress`, coach marks | Context menu, tooltip, and onboarding hints |

### [Notifications](../35-ui-kit.md#알림), [loading](../35-ui-kit.md#로딩과-진행), [results](../35-ui-kit.md#결과와-빈-화면)

| Components | Description |
| --- | --- |
| `KToastHost`, `KToaster` | Toast and stacked toasts |
| `KSnackbarHost`, `KMaterialSnackbarHost` | Snackbar with action. `inline = true` draws it inside a given area (`fillWidth` fills its width), `actionColor` colors the action button, and `KMaterialSnackbarHost` shows Material 3 `SnackbarHostState` snackbars in the kit style (1.0.0-alpha08, unreleased) |
| `KIslandHost` | Dynamic Island style notification |
| `KLiveActivityHost`, `KCountdownPill`, `KTimePill` | Live activity capsule with countdown and elapsed-time pills; can be mirrored to system notifications with `kinetica-ui-notifications` (1.0.0-alpha08, unreleased) ([details](../35-ui-kit.md#라이브-활동을-시스템-알림으로도-보이기)) |
| `KBanner`, `KAlert`, `KNoticeBar` | Banner, inline alert, and scrolling one-line notice |
| `KProgressBar`, `KProgressRing`, `KWavyProgressBar`, `KWavyProgressRing` | Linear, circular, and wavy progress |
| `KSegmentedProgressBar`, `KBufferProgressBar`, `KStepProgressBar` | Segmented, buffered, and step progress |
| `KSkeletonText`, `KSkeletonListItem`, `KSkeletonCard`, `KSkeletonAvatar` | Skeleton placeholders |
| `KRefreshBox` | Pull to refresh |
| `KResultMark`, `KResultDialog`, `KEmptyState` | Animated success and failure marks, and empty states |
| `KPermissionPrompt`, `KPermissionStatus`, `kOpenAppSettings` | Permission explainer with the right button for each status, and a helper that opens the app settings (1.0.0-alpha08, unreleased) |

### [Charts](../35-ui-kit.md#차트), [more charts](../35-ui-kit.md#차트-더-보기), [data blocks](../35-ui-kit.md#그-밖의-데이터-블록), [layout and tables](../35-ui-kit.md#화면-구성과-데이터-표), [productivity](../35-ui-kit.md#업무-도구)

| Components | Description |
| --- | --- |
| `KLineChart`, `KAreaChart`, `KBarChart`, `KMultiBarChart` | Line, area, bar, and grouped or stacked bar charts |
| `KDonutChart`, `KPieChart`, `KGauge` | Donut, pie, and gauge |
| `KHeatmap`, `KCalendarHeatmap` | Heatmaps |
| `KRadarChart`, `KTreemap`, `KCandlestickChart` | Radar chart, treemap, and candlestick chart with drag inspection (1.0.0-alpha08, unreleased) |
| `KReviewSummary`, `KStatCard` | Rating summary (1.0.0-alpha08, unreleased) and stat card |
| `KTimeline`, `KProfileHeader`, `KPriceTag`, `KPricingCard` | Timeline, profile header, price tag, and pricing card |
| `KBentoGrid` | Bento grid with mixed cell sizes |
| `KCommandPalette` | Ctrl+K command palette with shortcuts, recent commands, and Korean initial-consonant search |
| `KDataTable` | Data table with sortable columns, a pinned first column, and row selection |
| `KTreeView`, `KKanbanBoard`, `KDayTimeline`, `KMentionInput` | Tree view, kanban board, day timeline, and @mention input (1.0.0-alpha08, unreleased) |

### [Media](../35-ui-kit.md#미디어), [photo grid](../35-ui-kit.md#사진-고르기-격자), [photo editing and scanner](../35-ui-kit.md#사진-편집-문서-스캐너-탐색-막대), [layer canvas](../35-ui-kit.md#레이어-편집-캔버스와-도구-줄), [shutter and record](../35-ui-kit.md#셔터와-녹음-버튼), [chat and social](../35-ui-kit.md#채팅과-소셜), [threads and emoji](../35-ui-kit.md#대화-목록과-이모지), [AI chat](../35-ui-kit.md#ai-채팅)

| Components | Description |
| --- | --- |
| `KImageViewer` | Photo viewer with zoom and drag to dismiss |
| `KMiniPlayer`, `KMiniPlayerBar` | Mini player that expands to full screen |
| `KOnboarding` | Onboarding pager |
| `KImageCropper`, `KScannerOverlay`, `KQuadEditor` | Image cropper, document scanner overlay, and corner editor (1.0.0-alpha08, unreleased) |
| `KSeekBar` | Seek bar with chapters (1.0.0-alpha08, unreleased) |
| `KMediaGrid`, `KMediaGridCell`, `KMediaSection`, `KFilmStrip`, `KMediaSelectionState` | Photo grid with date headers pinned below the top padding, drag selection, capacity-aware select-all, and full-width header and footer slots; thumbnail cell with order badge and a corner accessory button; film strip that can enlarge the current item; and an ordered selection that survives rotation (1.0.0-alpha08, unreleased) |
| `KZoomCanvas`, `KTransformBox`, `KTransform` | Pinch-zoom editing canvas and a move, scale, rotate box for stickers and text layers, with free X/Y resizing, tap callbacks, and handles kept inside the visible area (1.0.0-alpha08, unreleased) |
| `KToolStrip`, `KToolItem` | Editor tool strip that scrolls on phones and wraps on wide screens. `arrangement` (Start, Center, Spread), `columns` or `cellWidth` for a grid, `labelMaxLines` up to 2, and keys of any type (1.0.0-alpha08, unreleased) |
| `KShutterButton`, `KRecordButton`, `KHoldToRecordButton` | Camera shutter with countdown ring, record toggle, and push-to-talk button (1.0.0-alpha08, unreleased) |
| `KChatBubble`, `KChatThread`, `KTypingIndicator` | Chat bubbles, thread (1.0.0-alpha08, unreleased), and typing indicator |
| `KVoiceRecorderButton`, `KWaveform`, `KLiveWaveform` | Voice recording button and waveforms |
| `KStoryRing`, `KStoryViewer` | Story ring and story viewer |
| `KAttachmentChip`, `KFileDropZone`, `KMapPin` | Attachment chip, file drop zone, and map pin |
| `KEmojiPicker`, `KReactionPicker` | Emoji (1.0.0-alpha08, unreleased) and reaction pickers |
| `KMarkdownText`, `KCodeBlock`, `KPromptInput`, `KThinkingIndicator` | Streaming Markdown, syntax-highlighted code block, prompt input, and thinking indicator (1.0.0-alpha08, unreleased) |

### [Effects and motion](../35-ui-kit.md#효과와-모션)

| Components | Description |
| --- | --- |
| `Modifier.jellyPress`, `magnetic`, `motionTilt`, `glowBorder`, `sparkle`, `shake` | Effect modifiers ([details](../35-ui-kit.md#효과-수정자)) |
| `Modifier.glassLens`, `KGlassGroup`, `Modifier.scrollEdgeBlur` | Glass lens, liquid-merging glass panels, and progressive edge blur ([details](../35-ui-kit.md#글래스-효과)) |
| `RollingText`, `TypewriterText`, `ConfettiHost`, `KCopyButton`, morph icons | Rolling numbers, typewriter text, confetti, copy button, and icon morphs ([details](../35-ui-kit.md#글자-배경-파티클)) |
| `KBlurTextReveal`, `KBubblePicker`, `KMarquee`, `KAnimatedBeam`, `KDock`, `KOrbitingIcons` | Animated components ([details](../35-ui-kit.md#움직이는-컴포넌트)) |
| `KStretchyHeader`, `KNotificationStack`, `KWordRotate` | Stretchy header, notification stack, and rotating words (1.0.0-alpha08, unreleased) ([details](../35-ui-kit.md#화면-연출)) |
| `KCircularReveal`, `KSharedTransitionHost`, `Modifier.scrollTransform`, `KFlyToHost` | Reveal, shared element, list scroll effects, and fly-to-cart ([details](../35-ui-kit.md#화면-전환과-목록-모션)) |

### [Large screens and foldables](../35-ui-kit.md#넓은-화면과-폴더블)

| Components | Description |
| --- | --- |
| `KListDetail` | List-detail layout that becomes two panes on wide screens |
| `KNavigationRail`, `KAdaptiveNavigation` | Navigation rail, and navigation that switches between tab bar and rail |
| `KTabletopLayout` | Splits content above and below the fold in tabletop posture |

### [Calls](../35-ui-kit.md#통화)

| Components | Description |
| --- | --- |
| `KCallScreen`, `KIncomingCallScreen`, `KCallLobby` | Complete call, incoming call, and pre-join screens |
| `KCallDock`, `KCallTopBar`, `KCallControlButton` | Call controls and top bar |
| `KParticipantGrid`, `KParticipantTile`, `KSelfView` | Participant grid with paging and pinning, tiles, and self view |
| `KIncomingCall`, `KCallBanner`, `KCallBubble`, `KOngoingCallPill` | Incoming call card, banner, floating bubble, and ongoing call pill |
| `KRaisedHandPill`, `KReactionOverlay`, `KAudioRouteList` | Raised hand, reactions, and audio route list |
| `KAudioLevelIndicator`, `KNetworkQualityIndicator`, `KCallTimer` | Audio level, network quality, and call timer |

## Using it in a host app

The Korean guide covers these topics:

- [With Material 3](../35-ui-kit.md#material-3와-함께)
- [Inside another SDK](../35-ui-kit.md#다른-sdk-안에서-쓸-때) (haptics, reduced motion, contrast, host palette)
- [Languages](../35-ui-kit.md#언어) (13 languages, `localeFilters`)
- [Calling outside `KineticaScaffold`](../35-ui-kit.md#kineticascaffold-밖에서-부를-때) (dialogs and notifications in separate windows)
- [Glass inside your own glass panel](../35-ui-kit.md#직접-만든-글래스-판-안에-글래스-놓기), [glass over video, maps, and host views](../35-ui-kit.md#영상-지도-호스트-view-위의-글래스)
- [System bar icons](../35-ui-kit.md#시스템-바-아이콘), [TalkBack custom actions](../35-ui-kit.md#talkback-사용자-정의-동작) (`Modifier.kCustomActions` keeps at most 32 per node), [XML (View) screens](../35-ui-kit.md#xmlview-화면)
- [Performance](../35-ui-kit.md#성능), [Modifier order](../35-ui-kit.md#수정자-순서), [When animations stop](../35-ui-kit.md#애니메이션을-멈추는-때)
- [Try it in the showcase](../35-ui-kit.md#쇼케이스에서-확인하기)

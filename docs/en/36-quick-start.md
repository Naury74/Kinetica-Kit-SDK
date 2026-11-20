# 36 — Quick start

> Translated from the Korean [36-quick-start.md](../36-quick-start.md) at commit `08d09f7` (2026-11-20). If the two differ, the Korean version is current.

The fastest way to add the Kinetica UI kit and effects to a Compose app. The full component list is in the [UI kit](35-ui-kit.md) guide; press and appear effects are in [33 Effects](../33-effects.md) (Korean).

## 1. Dependencies

```kotlin
dependencies {
    implementation("com.naurylab:kinetica-ui:1.0.0-alpha06")             // UI components and effect modifiers. Usually all you need
    implementation("com.naurylab:kinetica-render-compose:1.0.0-alpha06") // Optional: Modifier.kineticaEffects, screen transitions, number animation
    implementation("com.naurylab:kinetica-presets:1.0.0-alpha06")        // Optional: EffectPresets
}
```

`kinetica-ui` is built on Compose foundation and does not depend on Material 3. It works fine next to Material 3 in the same app.

If you use several modules, write the version once with the BOM (from 1.0.0-alpha08, unreleased). Every module also carries the same BOM, so if Kinetica module versions get mixed in the dependency graph, Gradle aligns them all to the higher one.

```kotlin
dependencies {
    implementation(platform("com.naurylab:kinetica-bom:1.0.0-alpha08"))
    implementation("com.naurylab:kinetica-ui")
    implementation("com.naurylab:kinetica-board-compose")
    androidTestImplementation("com.naurylab:kinetica-ui-testing")
}
```

The app needs compileSdk 36, Kotlin 2.2, Android Gradle Plugin 9.0, and Compose 1.10 (BOM `2025.12.00`) or later. Kinetica does not raise the app's Compose version. See [Versions and compatibility](../compatibility.md) (Korean) for the full range.

Features added after 1.0.0-alpha06 (AI chat, productivity tools, form validation, chat threads, the notification module, Material integration, and so on) are only in the development build until 1.0.0-alpha08 is published (unreleased). See the [CHANGELOG](../../CHANGELOG.md) for what they include.

## 2. Theme and surface style

Wrap the screen root in `KineticaTheme` once. Match the accent color and font to your app here, and pick a surface style.

```kotlin
MaterialTheme(colorScheme = scheme, typography = typography) {
    KineticaTheme(
        surface = SurfaceStyles.material(MaterialTheme.colorScheme), // Follows the scheme's brightness
        colors = KineticaColors.from(MaterialTheme.colorScheme), // Pairs primary with onPrimary, error with onError
        textStyle = MaterialTheme.typography.bodyLarge, // Only the font is taken
    ) { App() }
}
```

Dynamic color (Android 12+) works too: put `dynamicLightColorScheme(context)` or `dynamicDarkColorScheme(context)` in `scheme`. See [With Material themes](35-ui-kit.md#with-material-themes) for an example.
Without Material 3, pass colors directly, as in `colors = KineticaColors(accent = brandColor)`.
`SurfaceStyles.material`, `KineticaColors.from`, `KAdaptiveSurfaces`, and `textScale` arrive in 1.0.0-alpha08 (unreleased). On 1.0.0-alpha06, pass `KineticaColors(accent = …)` and choose between `SurfaceStyles.CleanLight` and `CleanDark` with `isSystemInDarkTheme()`.

Without `surface`, the theme uses the `SurfaceStyles.Liquid` or `LiquidDark` glass surface depending on dark mode. For another look, pass one of these values. Values in `KAdaptiveSurfaces` pick the light or dark side for you based on dark mode.

| Look | `KineticaTheme(surface = …)` |
| --- | --- |
| Glass that shows the background | `KAdaptiveSurfaces.Liquid`, `Acrylic`, `OneUiGlass`, and others. For a single brightness, `SurfaceStyles.Liquid`, `LiquidDark`, `Vision` |
| Clean solid | `KAdaptiveSurfaces.Clean`, `OneUi`, `Material`. In a Material 3 app, `SurfaceStyles.material(colorScheme)` |
| Tonal, lightly tinted with a brand color | `KAdaptiveSurfaces.tonal(brandColor)` |

To scale text across the kit, pass `KineticaTheme(textScale = 1.1f)`.

To have dialogs, bottom sheets, and toasts blur the background behind them on a glass surface, wrap the screen in `KineticaScaffold`. Without it they still work, but draw a translucent color in a separate window.

```kotlin
KineticaScaffold(background = { Image(painterResource(R.drawable.photo), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }) { padding ->
    LazyColumn(contentPadding = padding) { /* … */ }
}
```

### Choosing a form

The surface style sets color and blur; the design language `design` sets form: corners, depth, density, and control shapes. You choose the two separately.
The default is `KineticaDesigns.Cupertino`.

```kotlin
KineticaTheme(surface = SurfaceStyles.CleanLight, design = KineticaDesigns.Fluent) { App() }
```

There are six presets: `Cupertino`, `Material`, `OneUi`, `Fluent`, `Brutal`, and `Soft`. Use `KineticaDesigns.Cupertino.copy(…)` to change only part of one.
A `shape` passed directly to a component wins over the design language. Details are in [Design languages and form](../35-ui-kit.md#디자인-언어와-형태) (Korean).

### Choosing a screen transition

| Where | Value |
| --- | --- |
| Stacking screens with `PushNavigation` | `transition = KTransitions.Push` (default), `CardStack`, `SheetStack`, `Zoom`, `cover(KTransitionEdge.Bottom)`, and others |
| Swapping content only, such as tabs or steps | `KTransitionContent(tab, transition = KTransitions.TabSlide, isForward = { a, b -> b > a })` |
| Navigation Compose `NavHost` | `enter`, `exit`, `popEnter`, `popExit` from `rememberKNavTransition(KNavTransitions.Push)` |
| A card growing into a detail screen | `KExpandHost(transform = KContainerTransform.Card)` |
| Between server scenes | `transition` in the scene JSON, or `RemoteKineticaPlayer(bundle, sceneId, transition = …, forward = …)` |

Every transition plays in reverse when going back and follows the predictive back gesture. When the "Remove animations" setting is on, screens change instantly. The full lists are in
[Screen transitions](../35-ui-kit.md#화면-이동-전환) and [Scene transitions](../34-scene-json.md#장면-전환-transition) (Korean).

## 3. Common examples

**Adding effects.** One modifier works on any composable. Clicks and scrolling keep working.

```kotlin
Button(onClick = ::buy, modifier = Modifier.kineticaEffects(EffectPresets.button, CircleShape)) { Text("Buy") }
Card(Modifier.jellyPress().kBadge(unread)) { /* … */ }
Image(painter, null, Modifier.motionTilt().glowBorder(RoundedCornerShape(16.dp)))
```

**Bottom sheet.**

```kotlin
var open by remember { mutableStateOf(false) }
KSheet(open, onDismissRequest = { open = false }, title = "Share") {
    Text("Copy link")
}
```

**Dialog.** `title` is not shown on screen; TalkBack reads it as the window name. Put the visible title in the content yourself.

```kotlin
KDialog(visible = confirm, onDismissRequest = { confirm = false }, title = "Confirm order") {
    Text("Pay now?")
    KButton("Pay", onClick = { confirm = false })
}
```

**Toast.** `show` is a suspend function.

```kotlin
val toast = rememberKToastState()
val scope = rememberCoroutineScope()
KToastHost(toast)
KButton("Save", onClick = { scope.launch { toast.show("Saved") } })
```

**Tab bar.**

```kotlin
var tab by rememberSaveable { mutableIntStateOf(0) }
KTabBar(listOf(KTab("Home", Icons.Default.Home), KTab("Search", Icons.Default.Search)), tab, onSelect = { tab = it })
```

**Slider.**

```kotlin
var volume by remember { mutableFloatStateOf(0.4f) }
KSlider(volume, onValueChange = { volume = it }, Modifier.fillMaxWidth())
```

An adjustment slider with a reference value can snap to it and reset on double tap. For a photo-app style dial with ticks, use `KDialSlider`.

```kotlin
KSlider(
    brightness, { brightness = it }, Modifier.fillMaxWidth(), valueRange = -1f..1f,
    snap = KSliderSnap(0f, range = 0.04f), resetValue = 0f, label = "Brightness", badgePosition = KSliderBadgePosition.Top,
    valueBadge = { Text("${(it * 100).roundToInt()}") },
)
KDialSlider(angle, { angle = it }, label = "Tilt", valueRange = -45f..45f, formatValue = { "%.1f°".format(it) })
```

**Chip menu.** Tapping the chip morphs it in place into a menu panel. Items are the same `KMenuEntry` used by `KDropdownMenu`.

```kotlin
var sorting by remember { mutableStateOf(false) }
KMorphMenu("Sort: $order", sorting, { sorting = it }, listOf(
    KMenuEntry.Action("Newest") { order = "Newest" },
    KMenuEntry.Action("Popular") { order = "Popular" },
))
```

**Glass lens thumb.** With `lens = true` on a slider, switch, segmented control, or floating tab bar, the thumb becomes a magnifying glass drop while held. Segmented controls and tab bars also let you drag the indicator.

```kotlin
KSlider(volume, { volume = it }, Modifier.fillMaxWidth(), lens = true)
KSegmentedControl(listOf("Day", "Week", "Month"), range, { range = it }, lens = true)
```

**Live activity.** Shows a long-running activity, such as a delivery or timer, as a capsule. Tapping it morphs into the expanded view. When used together with Dynamic Island style notifications (`KIslandHost`), place it at the bottom of the screen.

```kotlin
val live = rememberKLiveActivityState()
KLiveActivityHost(live, position = KLiveActivityPosition.Bottom)
KButton("Start timer", onClick = {
    live.start(KLiveActivity(
        "timer", "Timer", "5 min",
        leading = { Text("⏱") },
        trailing = { KCountdownPill(endsAt, 5 * 60_000L) },
        expanded = { Text("5-minute timer") },
    ))
})
```

**AI answers.** Pass the received text as is and it renders as Markdown with code blocks. While generating, pass `streaming = true`; the input turns into a stop button.

```kotlin
KThinkingIndicator(thinking = thinking, steps = steps)
KMarkdownText(answer, streaming = generating, onLinkClick = ::openUrl)
KPromptInput(prompt, onSend = ::ask, generating = generating, onStop = ::cancel)
```

**Chart.**

```kotlin
KLineChart(points = listOf(3f, 5f, 4f, 8f, 6f), Modifier.fillMaxWidth().height(160.dp), labels = listOf("Mon", "Tue", "Wed", "Thu", "Fri"))
```

**Calendar.**

```kotlin
var selection by remember { mutableStateOf<KCalendarSelection>(KCalendarSelection.Single()) }
KCalendar(rememberKCalendarState(), selection, onSelectionChange = { selection = it })
```

**Swipe row.** Swiping left reveals action buttons; swiping all the way runs the first action.

```kotlin
SwipeActionsRow(endActions = listOf(SwipeAction("Delete", Color.Red, removesRow = true) { delete(mail) })) {
    MailRow(mail)
}
```

**Bottom sheet with multiple heights.** Always floats at the bottom of the screen, like in a maps app. Its size is based on the screen height, so place it at the screen root, not inside a scrolling list.

```kotlin
val sheet = rememberKDetentSheetState(listOf(Detent.Peek(120.dp), Detent.Fraction(0.5f), Detent.Full))
KDetentSheet(sheet, title = "Nearby places") { PlaceList() }
```

**Call screen.** Compose it from parts, or pass `KCallState` and `KCallActions` to the complete `KCallScreen`. The host puts its video renderer in the `video` slot. Buttons whose callbacks are not passed in `KCallActions` are not shown. Pass `audioLevel` as a lambda so level changes do not recompose the whole screen. The parts list and a hand-assembled example are in [Calls](../35-ui-kit.md#통화) (Korean).

```kotlin
KCallScreen(
    state = KCallState(KCallPhase.Connected, participants, startedAtMillis = connectedAt),
    actions = KCallActions(onEnd = vm::hangUp, onToggleMute = vm::toggleMute, onToggleCamera = vm::toggleCamera),
    video = { p -> VideoRenderer(p.id) },
    audioLevel = { id -> levels.value[id] ?: 0f },
)
```

### Using it inside another SDK

If you ship Kinetica inside your own SDK, pass the host's settings through these values: `LocalKineticaHaptics` (haptics), `LocalKineticaReducedMotion` (reduce motion, read with `isReducedMotion()`), `LocalKineticaFillContrast` (contrast target for filled buttons), and `SurfaceStyle.Solid(contentMuted, raised)` (secondary text color and raised surface from the host palette). To keep Kinetica types out of your public API, depend on it with `implementation`. This, together with how to keep only the languages your app supports, is covered in [Using it inside another SDK](../35-ui-kit.md#다른-sdk-안에서-쓸-때) (Korean).

## 4. Recommended modifier order

Clicks work in any order. Following this order keeps the background and ripple moving with the effect, and keeps effects drawn outside the bounds from being clipped.

```kotlin
val shape = RoundedCornerShape(20.dp)
Box(
    Modifier
        .kineticaEffects(EffectPresets.card, shape) // 1. Motion: kineticaEffects, jellyPress, magnetic, motionTilt, shake
        .glowBorder(shape)                          // 2. Drawn outside: glowBorder, sparkle, kBadge, skeleton
        .glass(shape = shape)                       // 3. Background: glass, kSurface, background
        .clip(shape)                                // 4. Clip
        .clickable { open(item) }                   // 5. Input: clickable, kClickable, kContextMenu, tooltipOnLongPress
        .padding(16.dp),
) { Text(item.title) }
```

`expandSource` and `coachMarkTarget` only report a position, so they can go anywhere.

## 5. Common mistakes

| Symptom | Cause and fix |
| --- | --- |
| Glass has no blur and looks like a translucent color | There is nothing behind it to show. Put a photo or gradient in `KineticaScaffold`'s `background`. Devices below Android 12 cannot blur and always draw a translucent color. |
| `Modifier.glass()` on a Material `Card` shows no glass | `Card` paints its own background over the glass. Pass `CardDefaults.cardColors(containerColor = Color.Transparent)` or apply it to a `Box`. |
| Surfaces stay light in dark mode | The screen is not wrapped in `KineticaTheme`, or a light surface was passed to `KineticaTheme(surface = …)` or `KineticaScaffold(surface = …)`. Solid and tonal surfaces such as `CleanLight` do not follow dark mode on their own, so pass a light/dark pair such as `KineticaTheme(surface = KAdaptiveSurfaces.Clean)`, or `KAdaptiveSurfaces.Clean.current` to `KineticaScaffold`. |
| Button colors differ from the app's colors | In a Material 3 app use `KineticaTheme(colors = KineticaColors.from(MaterialTheme.colorScheme))`; otherwise `KineticaColors(accent = …)`. You can also change the color role per component, such as `tone = KTone.Destructive`. |
| A Material `Card(onClick)` shows a ripple | Material components use their own ripple instead of `LocalIndication`. Use `KSurface(onClick = …)` or `Modifier.kClickable(shape)` instead. Wrapping `MaterialTheme` again inside `KineticaTheme` also brings the ripple back, so always keep `MaterialTheme` outside. |
| Part of a badge or sparkle is cut off | These effects draw outside the element. Put them before `clip` and give the parent enough room so it does not clip them. |
| Items lower in a list appear late | You passed the item's position in the whole list to `EffectPresets.listItem(index)`. Pass the order in which items first become visible, or use `listItem(0)`. |
| The effect moves but the background stays still | The effect comes after `background` or `glass`. Move it in front. |
| A test times out waiting because animations never stop | Looping effects are infinite animations. Set `compose.mainClock.autoAdvance = false` and advance time with `advanceTimeBy`. |
| `Can't represent a width … and height of 2147483639` error | A component sized from the screen height, such as `KDetentSheet`, is inside `verticalScroll`. Move it out of the scrolling list. |
| A white band appears where the navigation bar is | On some devices, such as Samsung, the default `enableEdgeToEdge()` adds a translucent scrim even with gesture navigation. Call `enableEdgeToEdge(navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT))` and set `window.isNavigationBarContrastEnforced = false` on API 29+. |
| No animation moves at all | When the device's "Remove animations" accessibility setting is on, looping effects stop on purpose. |

## 6. Layout tips

- **Snackbars and bottom bars**: inside `KineticaScaffold`, snackbars appear above `bottomBar` automatically. With a Material `NavigationBar`, pass the bar height, such as `KSnackbarHost(state, bottomOffset = 80.dp)`.
- **Cards expanded with `KExpandHost`**: the detail screen draws behind the status bar so the top photo reaches the screen edge. To keep text and buttons from being covered by the status bar, add `Modifier.statusBarsPadding()` to those elements.
- **Mini player together with a multi-height sheet**: when the sheet sits at its lowest `Detent.Peek` height, the player bar covers the sheet title. Lift the bar above the sheet with `KMiniPlayer(barBottomPadding = peekHeight)`, or hide the player while the sheet is expanded.
- **`title` of `KSheet` and `KDialog`**: this is the window name TalkBack reads, not a visible title. Put the visible title in the content.

## 7. Testing

- Toasts, snackbars, and islands measure their display time with the Compose clock. `waitForIdle()` or `waitUntil` let the clock run to the end, so the display time passes immediately. Pause the clock with `compose.mainClock.autoAdvance = false` and step through time with `advanceTimeBy(ms)`.
- If you change state while the clock is paused, call `compose.waitForIdle()` to finish recomposition first, then call `advanceTimeBy`.
- With the clock paused, press a snackbar action with `performSemanticsAction(SemanticsActions.OnClick)` instead of `performClick()`.
- A `testTag` inside the `KMiniPlayer` bar does not appear in the merged tree; find it with `onNodeWithTag(tag, useUnmergedTree = true)`.
- Dialogs and sheets opened outside `KineticaScaffold` appear in a separate window. Compose UI tests search nodes across windows, so functions like `onNodeWithText` work as is.
- Screens using `rememberKWindowLayout()` read the window size. To simulate a large screen in instrumented tests, change the size with `WindowSize`, not `ForcedSize`.

For helpers that find and drive Kinetica components in tests, see [UI testing helpers](37-ui-testing.md).

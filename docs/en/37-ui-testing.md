# 37 — UI testing helpers

> Translated from the Korean [37-ui-testing.md](../37-ui-testing.md) at commit `08d09f7` (2026-11-20). If the two differ, the Korean version is current.

`kinetica-ui-testing` helps apps that use Kinetica UI find and drive Kinetica components in their own Compose tests. It works in both Robolectric tests (`src/test`) and instrumented tests (`src/androidTest`). The app chooses the test rule (`createComposeRule`, `createAndroidComposeRule`).

## Installation

```kotlin
dependencies {
    implementation("com.naurylab:kinetica-ui:<version>")
    testImplementation("com.naurylab:kinetica-ui-testing:<version>")        // Robolectric
    androidTestImplementation("com.naurylab:kinetica-ui-testing:<version>") // Instrumented tests
    debugImplementation("androidx.compose.ui:ui-test-manifest")             // Empty activity for createComposeRule
}
```

Use the same version as `kinetica-ui`; with `kinetica-bom` you can leave the version out. The module is new in 1.0.0-alpha08 and is not on Maven Central yet (unreleased).
It brings in `kinetica-ui`, `androidx.compose.ui:ui-test`, and `androidx.compose.ui:ui-test-junit4`. The Compose test library versions follow the app's Compose BOM; Kinetica only declares minimum versions.

## Example

```kotlin
@get:Rule
val compose = createComposeRule()

@Test
fun opensAndClosesShareSheet() {
    var open by mutableStateOf(false)
    compose.setKContent { // setContent wrapped in KineticaTestTheme
        KineticaScaffold {
            KButton("Share", onClick = { open = true })
            KSheet(open, onDismissRequest = { open = false }, title = "Share with") { KListItem("Copy link") }
        }
    }
    compose.onNodeWithText("Share").performClick()
    compose.assertKSheetShown("Share with")
    compose.dismissKSheet()
    compose.assertNoKSheet()
}

@Test
fun changesVolume() {
    var volume by mutableFloatStateOf(20f)
    compose.setKContent { KSlider(volume, { volume = it }, valueRange = 0f..100f, label = "Volume") }
    compose.onKSlider("Volume").performKSetValue(65f).assertKValue(65f)
}
```

## Helpers

| Task | Functions |
| --- | --- |
| Test theme | `KineticaTestTheme { }`, `compose.setKContent { }` |
| Find floating components | `onKSheet(title)`, `onKDetentSheet(title)`, `onKDialog(title)`, `onKToast(text)`, `onKSnackbar(text)`, `onKIsland(text)` |
| Assert shown or not | `assertKSheetShown`, `assertNoKSheet`, `assertKDialogShown`, `assertNoKDialog`, `assertKToastShown`, `assertNoKToast`, `assertKSnackbarShown`, `assertNoKSnackbar`, `assertKIslandShown`, `assertNoKIsland` |
| Dismiss | `performKDismiss()`, `dismissKSheet(title)`, `dismissKDialog(title)` |
| Matchers to combine | `isKSheet()`, `isKDetentSheet()`, `isKDialog()`, `isKToast()`, `isKSnackbar()`, `isKIsland()`, `isKSlider()`, `hasKText(text)` |
| Slider value | `onKSlider(label)`, `performKSetValue(value)`, `kValue()`, `assertKValue(expected)` |
| Toggle and select | `onKToggle(label)`, `toggleK(label)`, `onKOption(label)`, `selectK(label)` |
| Clock | `advanceKTime(ms, stepMillis)`, `withKPausedClock { }` |
| TalkBack output | `kSpokenText()`, `kTalkBackStops()`, `assertKReadOnce(text)` |

- Sheets (`onKSheet`, `isKSheet`, `assertNoKSheet`) are the modal sheets that open and close: `KSheet`, `KActionSheet`, and `KAlertDialog` presented as a sheet. `KDetentSheet`, which can stay attached to the screen, is found separately with `onKDetentSheet` and `isKDetentSheet` and is not counted as a sheet. So with a `KSheet` open over it, `onKSheet()` matches exactly one, and `assertNoKSheet()` passes after closing it. Dialogs are `KDialog` and `KAlertDialog` presented as a card. Both are found inside `KineticaScaffold` and outside it (in a separate window).
- `Modifier.testTag` on a component still works. You can mix them, as in `onNode(isKSheet() and hasTestTag("share"))`.
- `performKDismiss()` sends the TalkBack dismiss action. `onDismissRequest` is called as if the user tapped outside or pressed back.
- `performKSetValue` takes a value in `valueRange` units. With `steps`, it snaps to the nearest step. It fails with `AssertionError` if the slider is disabled (`enabled = false`) or the set-value action rejects the value. For two-thumb `KCircularSlider` and `KRangeSlider`, pick one with `onAllNodes(isKSlider())[i]`.
- The `label` of `onKToggle` and `onKOption` is the text of the control or the row that groups it, or its contentDescription. Check state with Compose's `assertIsOn()` and `assertIsSelected()`.

## Test theme

`KineticaTestTheme` adds two things to `KineticaTheme`.

- The surface is solid (`SurfaceStyles.CleanLight`, or `CleanDark` with `darkTheme = true`). Glass blur is not recorded, so tests are faster and screenshot comparisons do not vary with the background.
- `LocalKineticaReducedMotion` is true. Sheets and dialogs open and close instantly, and press, appear, and looping effects behave as with "Remove animations", regardless of device settings.

To test the motion itself, use `KineticaTestTheme(reducedMotion = false)`. A `surface` passed directly to a component still wins.

## Clock

With the auto-advancing clock (the default), virtual time runs up to the timeout while `waitForIdle()` waits. Snackbars and island notifications can close before you check them, and screens with looping animations or a clock that ticks every second can wait a long time. In these cases, pause the clock and advance only as much as you need.

```kotlin
compose.withKPausedClock {
    compose.setKContent { MyScreenWithSnackbar() }
    compose.advanceKTime(500)
    compose.assertKSnackbarShown("Moved to archive")
    compose.onKSnackbar().performKDismiss()
    compose.advanceKTime(1_000)
    compose.assertNoKSnackbar()
}
```

`advanceKTime` first finishes pending recomposition, then advances one frame (16 ms) at a time and waits each time. A final remainder shorter than 16 ms is not rounded up, so `advanceKTime(10)` advances exactly 10 ms. Because it calls `waitForIdle()` at every step, long durations are slow. If you advance more than 10 seconds and do not need every frame in between, use a larger step, such as `advanceKTime(60_000, stepMillis = 1_000)`. Animations started by state changed just before are computed from the start, and window cleanup after a notification closes runs in the same call. `withKPausedClock` restores automatic clock advance when it ends.

## TalkBack output

- `kSpokenText()`: what is read when the node gets focus. It joins the merged node's contentDescription, text, editable text, and state description with ", " in that order. Role and action hints are not included.
- `kTalkBackStops()`: returns the text read at each stop when swiping through the screen, in order. Separate windows (sheets, dialogs, popups) are appended.
- `assertKReadOnce(text)`: checks that `text` is read only once. Catches defects where a name and its merged text are read together, or where an unmerged node stops a second time.

```kotlin
compose.setKContent {
    Column {
        Text("Settings")
        KSwitchRow("Wi-Fi", checked = false, onCheckedChange = {})
        RollingText("1:47")
    }
}
compose.assertKReadOnce("1:47")
assertThat(compose.kTalkBackStops()).hasSize(3) // "Settings", "Wi-Fi, …", "1:47"
```

Stops follow the rules Compose uses to expose screen reader focus targets. A node that merges its children (including clickable elements) stops if it has something to read or can be operated. An unmerged node stops if it is a leaf that is clickable, has something to read, or can be operated. "Can be operated" means text input (including an empty field), set value (including a slider without a name), or a toggle state; with no text to read, it is added as an empty string. Nodes that only take keyboard focus are not TalkBack stops and are not included. An unmerged node with only a name and children is skipped.

## Caveats

- Order among siblings is `traversalIndex`, then top, then left. In overlapping layouts it can differ from real TalkBack order, and it does not replace checking on a device.
- The markers used to find sheets and notifications are internal values that components leave in semantics. They are not exported as accessibility nodes, so TalkBack is unaffected. Use it with the same version of `kinetica-ui`.
- Nodes remain while a close animation runs. With a paused clock, advance well past the close duration before calling `assertNoKSheet()`. With the automatic clock, it finishes while waiting.
- Window-level behavior, such as closing with the system back button in instrumented tests, should be tested with Espresso or UiAutomator. This module only covers Compose semantics.

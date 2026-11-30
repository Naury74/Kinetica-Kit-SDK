<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/logo-dark.png">
    <img src="docs/images/logo-light.png" alt="Kinetica" width="420">
  </picture>
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/com.naurylab/kinetica-ui"><img src="https://img.shields.io/maven-central/v/com.naurylab/kinetica-ui?label=Maven%20Central&color=D6338A" alt="Maven Central"></a>
  <img src="https://img.shields.io/badge/minSdk-26-3DDC84" alt="minSdk 26">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-blue" alt="License"></a>
</p>

<p align="center"><b>English</b> | <a href="README.md">한국어</a></p>

> Translated from the Korean [README.md](README.md) at commit `367a320` (2026-11-20). If the two differ, the Korean version is current.

**Kinetica** is a UI kit for Jetpack Compose.
It ships more than 240 components, from buttons and dialogs to charts, chat, and video call screens, and every press, swipe, and screen change is animated.

Pick one surface style and the whole app follows it: see-through glass, clean solid, or a tonal surface tinted with your brand color.

<table>
  <tr>
    <td align="center" width="25%"><img src="docs/images/showcase-videocall.png" width="200" alt="Video call"><br><b>Video call</b></td>
    <td align="center" width="25%"><img src="docs/images/showcase-bank.png" width="200" alt="Banking app"><br><b>Banking</b></td>
    <td align="center" width="25%"><img src="docs/images/showcase-music.png" width="200" alt="Music app"><br><b>Music</b></td>
    <td align="center" width="25%"><img src="docs/images/showcase-health.png" width="200" alt="Health app"><br><b>Health</b></td>
  </tr>
</table>

## Features

- **Components**: inputs, selection, lists, cards, bottom sheets, dialogs, toasts, notifications, live activities, data tables, candlestick charts, kanban boards, day timelines, photo viewer, video call screens, and more (240+)
- **Glass effects**: thumbs that turn into a glass lens while dragged, glass panels that merge like liquid, progressive blur, chips that morph into menus
- **AI chat UI**: streaming Markdown, syntax-highlighted code blocks, prompt input, thinking indicator
- **Surface styles**: glass, solid, or tonal; every component follows the choice
- **Design languages**: Cupertino, Material, One UI, Fluent, Brutal, Soft
- **Motion and transitions**: press effects, appear animations, push navigation, shared element transitions, 22 transitions in total
- **Editing controls**: tick dial, slider that snaps to a reference value, selection order badges, lightweight glass without blur, zoom canvas and transform box, photo grid, shutter and record buttons
- **Widget board, screen editor, server-driven UI**: add only the modules you need
- **Accessibility and localization**: TalkBack, keyboard, RTL, large fonts, the "Remove animations" setting, 13 languages
- **Foldables, tablets, and XML (View) screens**

## Screenshots

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/images/showcase-design-material.png" width="220" alt="Health app in the Material design language"><br><b>Material</b></td>
    <td align="center" width="33%"><img src="docs/images/showcase-design-oneui.png" width="220" alt="Settings app in the One UI design language"><br><b>One UI</b></td>
    <td align="center" width="33%"><img src="docs/images/showcase-design-brutal.png" width="220" alt="Flight search in the Brutal design language"><br><b>Brutal</b></td>
  </tr>
  <tr>
    <td align="center" width="33%"><img src="docs/images/showcase-surface-glass.png" width="220" alt="Banking app on a glass surface"><br><b>Glass</b></td>
    <td align="center" width="33%"><img src="docs/images/showcase-solid.png" width="220" alt="Banking app on a solid surface"><br><b>Solid</b></td>
    <td align="center" width="33%"><img src="docs/images/showcase-tonal.png" width="220" alt="Banking app on a tonal surface"><br><b>Tonal</b></td>
  </tr>
  <tr>
    <td align="center" width="33%"><img src="docs/images/showcase-delivery.png" width="220" alt="Food delivery app"><br><b>Food delivery</b></td>
    <td align="center" width="33%"><img src="docs/images/showcase-smarthome.png" width="220" alt="Smart home app"><br><b>Smart home</b></td>
    <td align="center" width="33%"><img src="docs/images/showcase-tasks.png" width="220" alt="To-do app"><br><b>To-do</b></td>
  </tr>
  <tr>
    <td align="center" width="33%"><img src="docs/images/showcase-chat.png" width="220" alt="Messenger app"><br><b>Messenger</b></td>
    <td align="center" width="33%"><img src="docs/images/showcase-travel.png" width="220" alt="Travel booking app"><br><b>Travel booking</b></td>
    <td align="center" width="33%"><img src="docs/images/showcase-settings.png" width="220" alt="Settings app"><br><b>Settings</b></td>
  </tr>
</table>

<table>
  <tr>
    <td align="center" width="50%"><img src="docs/images/showcase-fold-mail.png" width="360" alt="Mail app on an unfolded foldable"><br><b>Foldable: mail</b></td>
    <td align="center" width="50%"><img src="docs/images/showcase-fold-player.png" width="360" alt="Music player on an unfolded foldable"><br><b>Foldable: music player</b></td>
  </tr>
</table>

The sample app UI is in Korean.

## Sample app

[Download the sample app (kinetica-showcase.apk)](https://github.com/Naury74/Kinetica-Kit-SDK/releases/latest/download/kinetica-showcase.apk) · Android 8.0+

## Installation

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

// app/build.gradle.kts
dependencies {
    implementation("com.naurylab:kinetica-ui:1.0.0-alpha06")
}
```

For the UI kit, `kinetica-ui` is all you need. Add other modules only for the features you use. If you use several modules, a BOM lets you write the version once (from 1.0.0-alpha08, unreleased): `implementation(platform("com.naurylab:kinetica-bom:1.0.0-alpha08"))`, then `implementation("com.naurylab:kinetica-ui")` without a version. See the [quick start](docs/en/36-quick-start.md#1-dependencies).

| Module | Purpose |
| --- | --- |
| `kinetica-ui` | Components, surface styles, design languages, motion |
| `kinetica-ui-notifications` | Mirror live activities to system notifications. The notification permissions are merged into the app manifest. From 1.0.0-alpha08, unreleased |
| `kinetica-ui-testing` | Helpers for finding and driving kit components in the app's Compose tests. Add it only with `testImplementation` or `androidTestImplementation`. From 1.0.0-alpha08, unreleased |
| `kinetica-render-compose`, `kinetica-presets` | The `Modifier.kineticaEffects` effect modifier and presets |
| `kinetica-board-compose` | Widget board |
| `kinetica-player-compose`, `kinetica-serialization` | Animation player, server-driven UI |
| `kinetica-editor-compose` | Screen editor |
| `kinetica-export-android`, `kinetica-java` | PNG export, Java entry points |

minSdk 26, compileSdk 36, Kotlin 2.2, AGP 9.0, Compose 1.10 or later. Works with or without Material 3. The full range and API promises are in [Versions and compatibility](docs/compatibility.md) (Korean).

## Usage

Wrap the outermost screen in `KineticaTheme` and pick a surface style; every component inside follows it.

```kotlin
setContent {
    KineticaTheme(
        // Solid surface that follows dark mode. In a Material 3 app use SurfaceStyles.material(colorScheme)
        surface = KAdaptiveSurfaces.Clean,
        colors = KineticaColors(accent = Color(0xFF3B5BDB)),
        design = KineticaDesigns.Material,
    ) {
        var sharing by remember { mutableStateOf(false) }
        KineticaScaffold { padding ->
            Column(Modifier.padding(padding).padding(24.dp)) {
                KButton("Share", onClick = { sharing = true }, fullWidth = true)
            }
            KSheet(sharing, onDismissRequest = { sharing = false }) {
                KListItem("Copy link", onClick = { sharing = false })
                KListItem("Send as message", onClick = { sharing = false })
            }
        }
    }
}
```

| Learn more | Document |
| --- | --- |
| Matching a Material 3 theme, common component examples | [Quick start](docs/en/36-quick-start.md) |
| Surface styles, the component list, options | [UI kit](docs/en/35-ui-kit.md) |
| Finding and driving sheets, notifications, and sliders in Compose tests | [UI testing helpers](docs/en/37-ui-testing.md) |
| API reference (generated by Dokka) | [API reference](docs/publishing.md#api-레퍼런스) |

Other documents (effects, widget board, screen editor, scene JSON, architecture) are in Korean under [docs](docs). The API reference is generated from KDoc, which is written in Korean; English KDoc is on the roadmap.

## Notes

- Glass blur is visible on Android 12+. Older versions draw a translucent color instead.
- Component strings ship in 13 languages. To keep only your app's languages, use `androidResources.localeFilters`.
- The library requests no network permission and sends nothing off the device. See [SECURITY.md](SECURITY.md).

## Documents

[Changelog](CHANGELOG.md) · [Contributing](CONTRIBUTING.md) · [Publishing](docs/publishing.md) · [All documents (Korean)](docs)

## License

Apache License 2.0. [LICENSE](LICENSE)

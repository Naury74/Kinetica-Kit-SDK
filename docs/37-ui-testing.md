# 37 — UI 테스트 도우미

`kinetica-ui-testing`은 Kinetica UI를 쓰는 앱이 자기 Compose 테스트에서 Kinetica 컴포넌트를 찾고 조작하게 돕는 모듈입니다. Robolectric 테스트(`src/test`)와 기기 계측 테스트(`src/androidTest`) 모두에서 씁니다. 테스트 규칙(`createComposeRule`, `createAndroidComposeRule`)은 앱이 고릅니다.

## 설치

```kotlin
dependencies {
    implementation("com.naurylab:kinetica-ui:<버전>")
    testImplementation("com.naurylab:kinetica-ui-testing:<버전>")        // Robolectric
    androidTestImplementation("com.naurylab:kinetica-ui-testing:<버전>") // 계측 테스트
    debugImplementation("androidx.compose.ui:ui-test-manifest")          // createComposeRule의 빈 활동
}
```

`kinetica-ui`와 같은 버전을 씁니다. `kinetica-bom`을 쓰면 버전을 적지 않아도 됩니다. 1.0.0-alpha08부터 들어가며, 아직 Maven Central에 공개되지 않았습니다(미공개).
이 모듈은 `kinetica-ui`, `androidx.compose.ui:ui-test`, `androidx.compose.ui:ui-test-junit4`를 함께 가져옵니다. Compose 테스트 라이브러리 버전은 앱이 정한 Compose BOM을 따르고, Kinetica는 최소 버전만 적습니다.

## 예

```kotlin
@get:Rule
val compose = createComposeRule()

@Test
fun 공유_시트를_열고_닫는다() {
    var open by mutableStateOf(false)
    compose.setKContent { // KineticaTestTheme으로 감싼 setContent
        KineticaScaffold {
            KButton("공유", onClick = { open = true })
            KSheet(open, onDismissRequest = { open = false }, title = "공유하기") { KListItem("링크 복사") }
        }
    }
    compose.onNodeWithText("공유").performClick()
    compose.assertKSheetShown("공유하기")
    compose.dismissKSheet()
    compose.assertNoKSheet()
}

@Test
fun 음량을_바꾼다() {
    var volume by mutableFloatStateOf(20f)
    compose.setKContent { KSlider(volume, { volume = it }, valueRange = 0f..100f, label = "음량") }
    compose.onKSlider("음량").performKSetValue(65f).assertKValue(65f)
}
```

## 도우미

| 하는 일 | 함수 |
| --- | --- |
| 테스트용 테마 | `KineticaTestTheme { }`, `compose.setKContent { }` |
| 떠 있는 컴포넌트 찾기 | `onKSheet(title)`, `onKDetentSheet(title)`, `onKDialog(title)`, `onKToast(text)`, `onKSnackbar(text)`, `onKIsland(text)` |
| 떠 있는지 확인 | `assertKSheetShown`, `assertNoKSheet`, `assertKDialogShown`, `assertNoKDialog`, `assertKToastShown`, `assertNoKToast`, `assertKSnackbarShown`, `assertNoKSnackbar`, `assertKIslandShown`, `assertNoKIsland` |
| 닫기 | `performKDismiss()`, `dismissKSheet(title)`, `dismissKDialog(title)` |
| 직접 조합하는 조건 | `isKSheet()`, `isKDetentSheet()`, `isKDialog()`, `isKToast()`, `isKSnackbar()`, `isKIsland()`, `isKSlider()`, `hasKText(text)` |
| 슬라이더 값 | `onKSlider(label)`, `performKSetValue(value)`, `kValue()`, `assertKValue(expected)` |
| 켜고 끄기, 고르기 | `onKToggle(label)`, `toggleK(label)`, `onKOption(label)`, `selectK(label)` |
| 시계 | `advanceKTime(ms, stepMillis)`, `withKPausedClock { }` |
| TalkBack 읽기 | `kSpokenText()`, `kTalkBackStops()`, `assertKReadOnce(text)` |

- 시트(`onKSheet`, `isKSheet`, `assertNoKSheet`)는 열고 닫는 모달 시트인 `KSheet`, `KActionSheet`, 시트로 뜬 `KAlertDialog`입니다. 화면에 늘 붙어 있을 수 있는 `KDetentSheet`는 따로 `onKDetentSheet`, `isKDetentSheet`로 찾고 시트로 세지 않으므로, 그 위에 `KSheet`를 띄워도 `onKSheet()`는 하나만 맞고 닫은 뒤 `assertNoKSheet()`도 통과합니다. 다이얼로그는 `KDialog`와 카드로 뜬 `KAlertDialog`입니다. `KineticaScaffold` 안이든 밖(별도 창)이든 찾습니다.
- 컴포넌트에 붙인 `Modifier.testTag`는 그대로 쓸 수 있습니다. `onNode(isKSheet() and hasTestTag("share"))`처럼 섞어도 됩니다.
- `performKDismiss()`는 TalkBack 닫기 동작을 보냅니다. 바깥을 누르거나 뒤로 가기를 누른 것처럼 `onDismissRequest`가 불립니다.
- `performKSetValue`는 `valueRange` 단위 값을 받습니다. 단계(`steps`)가 있으면 가까운 단계로 맞춥니다. 비활성(`enabled = false`) 슬라이더이거나 값 설정 동작이 값을 받아들이지 않으면 `AssertionError`로 실패합니다. 손잡이가 둘인 `KCircularSlider`와 `KRangeSlider`는 `onAllNodes(isKSlider())[i]`로 고릅니다.
- `onKToggle`과 `onKOption`의 `label`은 컨트롤이나 그것을 묶은 행의 글자, 또는 contentDescription입니다. 상태는 Compose의 `assertIsOn()`, `assertIsSelected()`로 확인합니다.

## 테스트 테마

`KineticaTestTheme`은 `KineticaTheme`에 두 가지를 더합니다.

- 표면을 단색(`SurfaceStyles.CleanLight`, `darkTheme = true`면 `CleanDark`)으로 둡니다. 글래스 블러를 기록하지 않아 빠르고, 스크린숏 비교에서 배경 때문에 달라지지 않습니다.
- `LocalKineticaReducedMotion`을 true로 둡니다. 시트와 다이얼로그는 바로 열리고 닫히며, 눌림과 등장, 반복 효과도 '애니메이션 삭제'처럼 동작합니다. 기기 설정과 상관없이 같습니다.

움직임 자체를 시험하려면 `KineticaTestTheme(reducedMotion = false)`를 씁니다. 컴포넌트에 `surface`를 직접 넘긴 곳은 그 값이 이깁니다.

## 시계

자동으로 흐르는 시계(기본값)에서는 `waitForIdle()`이 기다리는 동안 가상 시간이 시간 제한 끝까지 흐릅니다. 그래서 스낵바나 아일랜드 알림이 확인하기도 전에 닫히고, 반복 애니메이션이나 매초 바뀌는 시계가 있는 화면은 기다림이 길어질 수 있습니다. 이럴 때는 시계를 멈추고 필요한 만큼만 넘깁니다.

```kotlin
compose.withKPausedClock {
    compose.setKContent { MyScreenWithSnackbar() }
    compose.advanceKTime(500)
    compose.assertKSnackbarShown("보관함으로 옮김")
    compose.onKSnackbar().performKDismiss()
    compose.advanceKTime(1_000)
    compose.assertNoKSnackbar()
}
```

`advanceKTime`은 먼저 밀린 재구성을 끝낸 뒤, 한 프레임(16ms)씩 넘기며 매번 기다립니다. 마지막에 16ms보다 짧게 남은 조각도 올려 잡지 않으므로 `advanceKTime(10)`은 정확히 10ms를 넘깁니다. 단계마다 `waitForIdle()`을 부르므로 긴 시간은 느립니다. 10초를 넘기면서 그 사이를 프레임마다 볼 필요가 없으면 `advanceKTime(60_000, stepMillis = 1_000)`처럼 단계를 키웁니다. 바로 전에 바꾼 상태에서 시작한 애니메이션도 처음부터 계산되고, 알림이 닫힌 뒤 창을 정리하는 일까지 한 번에 이어집니다. `withKPausedClock`은 끝나면 시계 자동 진행을 원래대로 돌립니다.

## TalkBack 읽기

- `kSpokenText()`: 노드에 초점이 갔을 때 읽힐 문구입니다. 묶인 노드의 contentDescription, 글자, 입력란 글자, 상태 설명을 이 순서로 ", "로 잇습니다. 역할과 동작 안내는 넣지 않습니다.
- `kTalkBackStops()`: 화면을 쓸어 넘길 때 멈추는 노드마다 읽을 문구를 순서대로 돌려줍니다. 별도 창(시트, 다이얼로그, 팝업)도 이어서 넣습니다.
- `assertKReadOnce(text)`: `text`가 한 번만 읽히는지 봅니다. 이름과 묶인 글자를 함께 읽거나, 묶지 않아 따로 한 번 더 멈추는 결함을 잡습니다.

```kotlin
compose.setKContent {
    Column {
        Text("설정")
        KSwitchRow("와이파이", checked = false, onCheckedChange = {})
        RollingText("1:47")
    }
}
compose.assertKReadOnce("1:47")
assertThat(compose.kTalkBackStops()).hasSize(3) // "설정", "와이파이, …", "1:47"
```

멈추는 노드는 Compose가 화면 낭독기 초점 대상으로 내보내는 규칙을 따릅니다. 자식을 묶은 노드(누를 수 있는 요소 포함)는 읽을 것이 있거나 조작할 수 있으면 멈추고, 묶지 않은 노드는 누를 수 있거나 읽을 것이 있거나 조작할 수 있는 잎일 때 멈춥니다. 조작할 수 있다는 것은 글 입력(빈 입력란 포함), 값 설정(이름 없는 슬라이더 포함), 켜고 끄기 상태가 있다는 뜻이고, 읽을 글이 없으면 빈 문구로 넣습니다. 키보드 포커스만 받는 노드는 TalkBack이 멈추지 않으므로 넣지 않습니다. 묶지 않은 노드에 이름만 붙이고 자식이 있으면 건너뜁니다.

## 주의

- 순서는 형제 사이에서 `traversalIndex`, 위쪽, 왼쪽 순으로 정합니다. 겹치는 배치에서는 실제 TalkBack 순서와 다를 수 있고, 실기기 확인을 대신하지 않습니다.
- 시트와 알림을 찾는 표식은 컴포넌트가 semantics에 남기는 내부 값입니다. 접근성 노드로 나가지 않아 TalkBack에는 영향이 없습니다. 같은 버전의 `kinetica-ui`와 함께 써야 맞습니다.
- 닫힘 애니메이션이 도는 동안에는 노드가 남아 있습니다. 멈춘 시계에서 `assertNoKSheet()`를 부르기 전에는 닫힘 시간보다 넉넉히 넘깁니다. 자동 시계에서는 기다리는 동안 끝납니다.
- 계측 테스트에서 시스템 뒤로 가기로 닫는 경우처럼 창 단위 동작은 Espresso나 UiAutomator로 시험합니다. 이 모듈은 Compose semantics만 다룹니다.

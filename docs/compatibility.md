# 버전과 호환

Kinetica를 넣을 앱이 맞춰야 할 도구 버전, 알파 기간에 공개 API를 어떻게 바꾸는지, 1.0까지 남은 조건을 정리합니다. 배포 절차는 [배포](publishing.md)에 있습니다.

## 지원 범위

| 항목 | 최소 | Kinetica를 빌드하고 시험한 버전 | 근거 |
| --- | --- | --- | --- |
| Jetpack Compose | 1.10.0 (BOM `2025.12.00`) | 1.12.1 (BOM `2026.09.00`) | 공유 요소 전환 API가 1.10에서 실험 표시를 벗었고, 그보다 낮으면 `kinetica-ui`가 컴파일되지 않습니다 |
| Material 3 | 1.4.0 | 1.4.0 | `kinetica-board-compose`와 `kinetica-editor-compose`만 씁니다. `kinetica-ui`는 Material 3 없이 들어갑니다 |
| Kotlin | 2.2 (2.2.10에서 확인) | 2.4.21 | SDK를 언어 버전 2.2, 표준 라이브러리 2.2.0으로 컴파일합니다. 다만 kotlinx-serialization 1.11이 표준 라이브러리를 2.3.20으로 올리는데, Kotlin 2.2.10 컴파일러가 이를 읽고 빌드하는 것까지 확인했습니다 |
| Android Gradle Plugin | 9.0.0에서 확인 | 9.4.1 | 의존성 AAR이 요구하는 최저는 8.9.1입니다. 8.x는 시험하지 않았습니다 |
| compileSdk | 36 | 37 | AAR 메타데이터의 `minCompileSdk`. `androidx.activity` 1.13과 `androidx.core` 1.18이 36을 요구합니다 |
| minSdk | 26 | 26 | |
| JDK | 17 | 25 (Android Studio JBR) | 바이트코드는 Java 17 대상입니다 |

"최소"는 아래 [최소 조합 확인](#최소-조합-확인) 빌드로 실제로 컴파일하고 R8까지 통과시킨 값입니다(2026-11-20). 이때 앱의 런타임 클래스패스에는 Compose 1.10.0, Material 3 1.4.0, `androidx.core` 1.18.0, `androidx.lifecycle` 2.10.0이 그대로 남아, Kinetica가 이보다 높은 판을 끌어오지 않는 것도 확인했습니다. 그보다 높은 버전은 따로 막지 않습니다.

### Compose 버전을 정하는 방식

Kinetica의 배포 메타데이터(POM과 Gradle 모듈 파일)에는 Compose BOM이 없고 각 Compose 라이브러리의 최소 버전만 적혀 있습니다. Gradle은 같은 라이브러리의 버전이 여럿이면 높은 쪽을 고르므로, 앱이 BOM `2026.11.01`을 쓰면 그 버전으로, BOM `2025.12.00`을 쓰면 1.10으로 빌드됩니다. Kinetica가 앱의 Compose를 끌어올리지 않습니다.

1.0.0-alpha07까지는 BOM을 `api(platform(...))`로 내보내서, Kinetica를 넣는 순간 앱의 Compose가 Kinetica를 빌드한 BOM 버전으로 올라갔습니다. 빌드한 버전을 그대로 적는 방식(`versionMapping`의 `fromResolutionResult`)도 결과가 같아서 쓰지 않았습니다.

Kinetica 자체는 늘 최신 BOM으로 빌드하고 시험합니다. 그래서 1.10에 없는 API를 실수로 쓸 수 있는데, 이것은 하한 BOM으로 SDK를 다시 컴파일하는 아래 명령이 잡습니다.

### 최소 조합 확인

```bash
export ANDROID_HOME=~/Library/Android/sdk

# SDK를 하한 Compose로 컴파일. BOM을 강제하므로 lifecycle 같은 다른 라이브러리가 끌어올린 Compose도 1.10으로 내려갑니다.
./gradlew compileReleaseKotlin -Pkinetica.composeBom=2025.12.00

# AGP 9.0.0, Kotlin 2.2.10, Compose BOM 2025.12.00, compileSdk 36인 호스트 앱을 배포 artifact로 빌드(R8 포함)
./gradlew publishToMavenLocal -PKINETICA_VERSION=1.0.0-alpha08-floor --max-workers=1
./gradlew -p consumer-check :floor:assembleRelease -Pkinetica.floor=true -PKINETICA_VERSION=1.0.0-alpha08-floor
```

두 번째 빌드는 `consumer-check/floor` 앱이 모든 Android 모듈(UI 키트, 알림, 보드, 플레이어, 에디터, PNG 저장, Java 진입점)을 넣고 Material 3와 함께 쓰는 화면을 컴파일합니다. 최소 버전을 바꿀 때는 `gradle/libs.versions.toml`의 `composeMin`, `minCompileSdk`와 위 명령의 값을 함께 고칩니다.

## 알파 기간의 공개 API 약속

1.0 전까지 공개 API는 바뀔 수 있습니다. 다만 다른 SDK가 Kinetica를 안에 넣어 배포하고 있어서, 알파 기간에도 아래 약속을 지킵니다.

- 공개 클래스, 함수, 파라미터의 이름을 바로 바꾸거나 지우지 않습니다. 옛 이름은 `@Deprecated(ReplaceWith(...))`를 달고 남겨 두므로, IDE의 빠른 수정으로 새 이름으로 옮길 수 있습니다.
- 파라미터는 기본값을 둔 채 끝에 더합니다. 기존 위치 인자의 순서는 바꾸지 않습니다.
- 시그니처가 바뀐 함수의 옛 형태는 숨긴 오버로드(`DeprecationLevel.HIDDEN`)로 남겨, 앞 버전으로 컴파일된 라이브러리가 새 Kinetica와 함께 돌아도 `NoSuchMethodError`가 나지 않게 합니다.
- 기본 동작이 눈에 띄게 바뀌면 [CHANGELOG](../CHANGELOG.md)의 "바뀐 것"에 적고, 코드를 고쳐야 하면 "업그레이드할 때 할 일"에 적습니다.
- 이 약속을 지킬 수 없는 변경은 CHANGELOG에 따로 표시하고 미리 알립니다.

배포하는 쪽에서 보는 같은 규칙은 [배포: 알파 기간의 공개 API 약속](publishing.md#알파-기간의-공개-api-약속)에 있습니다.

### Deprecation 주기

- 알파 기간: 이름을 바꾸면 옛 이름에 `@Deprecated(level = WARNING)`를 달아 적어도 다음 알파 버전까지 그대로 동작하게 둡니다. 그 뒤에 지우거나, 바이너리 호환이 필요하면 `HIDDEN`으로 숨깁니다. beta로 넘어갈 때 남은 옛 이름을 모두 정리합니다.
- 1.0 뒤: [유의적 버전](https://semver.org/lang/ko/)을 따릅니다. 옛 이름은 `WARNING`으로 시작해 다음 부 버전에서 `ERROR`가 되고, 지우는 것은 다음 주 버전에서만 합니다. 부 버전과 수 버전은 소스와 바이너리 호환을 지킵니다.

### ABI dump 검사

모든 배포 모듈은 공개 API를 `<모듈>/api/<모듈>.api` 파일로 저장소에 둡니다. `./gradlew check`가 지금 코드의 공개 API와 이 파일을 비교하므로, 공개 시그니처가 바뀌면 빌드가 실패하고 `./gradlew updateKotlinAbi`로 파일을 고쳐 같은 커밋에 넣어야 합니다. 리뷰에서는 이 파일의 diff로 API 변경을 봅니다. 숨긴 오버로드는 사라진 것으로 치지 않습니다. 자세한 방식은 [ADR-0005](adr/0005-abi-dumps.md)에 있습니다.

## 1.0 안정화 조건 (초안)

아래는 알파를 끝내는 기준의 초안입니다.

**beta로 넘어가는 조건**

- 공개 API 이름 정리를 마치고, `@Deprecated`로 남긴 옛 이름을 모두 지운다.
- 실험적인 API는 `@RequiresOptIn` 표시로 따로 묶고, 나머지는 beta 동안 이름과 시그니처를 바꾸지 않는다.
- 이 문서의 최소 조합 확인을 CI에서 돌린다.
- Kinetica를 쓰는 다른 SDK(FrameKit, Voxera)가 beta 후보로 전체 검사를 통과한다.

**rc로 넘어가는 조건**

- beta 기간에 공개 API 변경이 없다(ABI dump diff가 비어 있다).
- 실기기 두 종 이상(폴더블 포함)과 Android 8, Android 16에서 계측 테스트를 통과한다.
- 알려진 크래시와 데이터 손실 결함이 없다.
- 영어 문서와 API 레퍼런스를 배포한다.

**1.0.0**

- rc를 받은 프로젝트가 정해진 기간 동안 막는 결함을 보고하지 않는다.

## 플랫폼 지원과 계획

| 주제 | 상태 |
| --- | --- |
| 16 KB 메모리 페이지 | 해당 없음. Kinetica에는 네이티브 라이브러리(`.so`)가 없습니다. 배포 모듈 16개의 AAR과 jar를 열어 `.so`가 하나도 없음을 확인했습니다. 블러와 굴절은 플랫폼 `RenderEffect`와 AGSL 셰이더로 그립니다 |
| Android 16 큰 화면 | targetSdk 36부터 폭 600dp 이상 화면에서 앱의 방향 고정과 크기 조절 막기가 무시됩니다. Kinetica 컴포넌트는 창 크기만 보고 배치하고 방향을 고정하지 않으므로 따로 할 일은 없습니다. 폴더블 접기와 펴기, 탁자 모드에서 상태가 유지되는지는 폴드 에뮬레이터와 실기기에서 확인합니다([UI 키트: 넓은 화면과 폴더블](35-ui-kit.md#넓은-화면과-폴더블)) |
| edge-to-edge | targetSdk 35부터 edge-to-edge가 강제됩니다. `KineticaScaffold`와 시트, 다이얼로그는 시스템 바와 키보드 인셋을 스스로 피하고, edge-to-edge를 쓰지 않는 화면에서는 인셋이 0이라 여백이 두 번 들어가지 않습니다. `consumer-check`가 두 경우를 모두 계측 테스트로 확인합니다 |
| 예측 뒤로 가기 | `PushNavigation`, `KExpandHost`, 공유 요소 전환, `KDrawer`, `KFullScreenModal`, 스토리 뷰어는 `PredictiveBackHandler`로 손가락을 따라 되감깁니다. 시트, 다이얼로그, 메뉴 같은 나머지 겹침은 뒤로 가기에 닫힙니다. 손가락을 따르는 미리보기는 Android 14 이상에서 동작하고, targetSdk 36 이상이면 기본으로 켜져 있습니다. 그보다 낮으면 매니페스트에 `android:enableOnBackInvokedCallback="true"`를 넣습니다 |
| Compose Multiplatform, iOS | 지금은 하지 않습니다. 아래를 보세요 |

### Compose Multiplatform을 하지 않는 이유

`kinetica-ui`의 글래스 표면, 굴절 렌즈, 흐림 효과는 Android의 `RenderEffect`와 AGSL `RuntimeShader`에 묶여 있고, 시트와 알림은 Android 창과 접근성 API를 직접 다룹니다. 이것을 iOS로 옮기려면 Skia 셰이더로 다시 쓰고 플랫폼별 구현을 따로 둬야 해서, 지금 단계에서는 Android 품질을 높이는 쪽이 낫다고 판단했습니다.

`kinetica-core`, `kinetica-motion`, `kinetica-serialization`, `kinetica-history`, `kinetica-guides`, `kinetica-presets`는 Android API를 쓰지 않는 Kotlin/JVM 모듈이라, 나중에 Kotlin Multiplatform으로 옮길 첫 후보입니다. `java.nio` 파일 캐시처럼 JVM에 묶인 부분만 플랫폼별로 나누면 됩니다. 장면 문서와 애니메이션 계산을 iOS나 서버와 공유하자는 요청이 생기면 이 모듈부터 다시 검토합니다.

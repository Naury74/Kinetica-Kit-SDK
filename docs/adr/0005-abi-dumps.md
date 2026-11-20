# ADR-0005: 공개 API dump는 Kotlin 내장 ABI 검사로 관리한다

상태: 채택

## 배경

docs 03은 공개 API의 바이너리 호환성 dump를 두라고 한다. Kotlin 2.4에는 ABI 검사(`abiValidation`)가 들어 있어
binary-compatibility-validator 같은 별도 Gradle 플러그인이 필요 없다.

## 결정

- JVM 라이브러리 convention 플러그인에서 `abiValidation`을 켠다. 모듈마다 `api/<모듈>.api`를 기준으로 삼고, `check`가 `checkKotlinAbi`를 실행한다.
- 공개 API를 바꾸면 `./gradlew updateKotlinAbi`로 dump를 갱신해 같은 커밋에 넣는다. 리뷰어는 dump diff로 API 변경을 본다.
- Android 라이브러리(ui, ui-testing, ui-notifications, render, board, gestures, editor, player, export)는 AGP 9에 내장된 Kotlin에서 이 기능이 동작하지 않는다(`Cannot query the value of this provider`).
  그래서 Android convention 플러그인이 같은 이름의 `checkKotlinAbi`와 `updateKotlinAbi`를 직접 등록한다. release AAR의 classes.jar를
  binary-compatibility-validator 라이브러리로 읽어 같은 형식의 `api/<모듈>.api`를 만든다(build-logic `AndroidAbi.kt`).
  Compose 컴파일러가 만드는 `ComposableSingletons` 클래스는 이름에 해시가 들어가 빌드마다 바뀌므로 뺀다.
- 검사가 실패하면 없어진 선언과 새 선언을 나눠 보여 준다. `DeprecationLevel.HIDDEN`으로 숨긴 오버로드는 synthetic이 붙을 뿐 바이너리 호환이 유지되므로 없어진 것으로 치지 않는다.
- `kinetica-bom`은 클래스가 없는 java-platform이라 dump를 두지 않는다. BOM이 담는 모듈 목록은 루트 `build.gradle.kts`의 `sdkModules`에서 만들고, `centralBundle`이 묶음에 모든 모듈의 POM이 있는지 확인한다.
- AGP나 Kotlin이 Android 모듈의 abiValidation을 지원하게 되면 직접 만든 작업을 지우고 내장 기능으로 옮긴다.

## 결과

- core, history, motion, guides, presets, serialization, java 모듈에서 의도하지 않은 API 변경이 생기면 CI가 실패한다.
- Android 모듈도 같은 방식으로 `check`가 공개 API 변경을 잡는다. 처음 dump를 만들 때 Maven Central의 1.0.0-alpha06과 비교했고, 없어진 선언은 0개였다(숨긴 오버로드 2개는 synthetic으로만 바뀜).

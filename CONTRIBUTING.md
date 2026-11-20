# Contributing

## 빌드

JDK 25가 필요합니다. Android Studio에 들어 있는 JBR을 그대로 써도 됩니다.

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew check :sample-showcase:assembleDebug :sample-showcase:assembleRelease
```

PR을 올리기 전에 이 명령이 통과해야 합니다. CI(`.github/workflows/ci.yml`)도 같은 명령을 돌린 뒤, 배포 artifact만 쓰는 소비자 앱이 release로 빌드되는지 확인합니다. 로컬에서 같은 확인을 하려면 다음을 실행합니다.

```bash
./gradlew publishToMavenLocal && ./gradlew -p consumer-check :app:assembleRelease
```

소비자 앱의 계측 테스트는 에뮬레이터가 필요해 PR마다 돌리지 않습니다. `.github/workflows/instrumented.yml`이 매일 밤과 수동 실행(Actions 탭의 Run workflow)으로 API 26과 API 36 에뮬레이터에서 돌립니다. 로컬에서는 에뮬레이터를 하나 띄우고 다음을 실행합니다.

```bash
./gradlew publishToMavenLocal && ANDROID_SERIAL=emulator-5554 ./gradlew -p consumer-check :app:connectedDebugAndroidTest
```

코드 형식은 `./gradlew ktlintFormat`으로 맞춥니다.

- 배포 모듈은 라이브러리 16개(JVM 7개, Android 9개)와 BOM(`kinetica-bom`)입니다. 새 SDK 모듈은 루트 `build.gradle.kts`의 `sdkModules`에 넣어야 배포, BOM 제약, Central 묶음 검사에 함께 들어갑니다.
- 모든 SDK 모듈(JVM과 Android)의 공개 ABI는 `<모듈>/api/<모듈>.api`에 고정되어 있고 `check`가 비교합니다. 의도해서 바꾼 것이라면 `./gradlew updateKotlinAbi`로 파일을 갱신해 함께 커밋하고 CHANGELOG에도 적습니다.
- 공개 컴포넌트를 크게 바꾸거나 새로 더했으면(첫 화면 구성, 그리는 경로, 자주 쓰는 컴포넌트) Baseline Profile을 다시 만들어 함께 커밋합니다. 명령과 기기 준비는 [docs/evaluation.md](docs/evaluation.md#시작-시간과-baseline-profile)에 있습니다. 쇼케이스 화면 글자를 바꿨다면 `baselineprofile/` 시나리오가 그 글자를 찾는지도 확인합니다.
- 재생기(`kinetica-player-compose`)의 release 런타임 클래스패스에는 재생에 필요한 render, motion, serialization, core 모듈만 들어가야 합니다. `check`에 포함된 `verifyReleaseClasspath`가 이를 검사합니다.

## 작업 흐름

1. `main`에서 티켓마다 브랜치를 만듭니다. 예: `feat/KIN-105-pointer-fsm`, `fix/KIN-503-json-depth`
2. 커밋 하나에는 변경 의도 하나만 담습니다. [Conventional Commits](https://www.conventionalcommits.org/) 형식을 따르고, 제목은 한국어로, scope는 모듈 이름으로 씁니다.

```text
feat(core): 회전한 도형 hit test
fix(serialization): 깊은 JSON 중첩 거부
test(motion): seek 경계 확인
build: Kotlin 2.4.21로 올림
```

| scope | 모듈 |
| --- | --- |
| `core`, `history`, `motion`, `guides`, `presets`, `serialization`, `java` | `kinetica-*` JVM 모듈 |
| `ui`, `ui-testing`, `ui-notifications`, `board`, `render`, `gestures`, `editor`, `player`, `export` | Android 모듈 |
| `sample` | sample-showcase |
| `build`, `ci` | 빌드 설정, CI, BOM(`kinetica-bom`) |

## 규칙

- core, history, motion, guides, presets, serialization 모듈에는 Android나 Compose 타입을 넣지 않습니다. 모듈 의존 방향은 [docs/architecture.md](docs/architecture.md)에 있습니다.
- 장면 문서는 명령으로만 바꾸고, 명령을 적용한 결과는 전체 검증을 통과해야 합니다. 검증에서 거부되면 문서는 그대로 둡니다.
- 제스처 하나가 트랜잭션 하나, 즉 실행 취소 한 단계입니다. 프레임마다 기록을 쌓지 않습니다.
- 애니메이션 값은 상태 없이 시각만으로 계산합니다. 프레임마다 값을 누적하지 않습니다.
- 밖에서 들어온 문서는 믿지 않습니다. 새 필드를 읽을 때는 상한, 유한한 숫자인지, 형식을 확인하고 적대적 입력 테스트를 추가합니다.
- 주석과 KDoc은 한국어로 씁니다. KDoc은 공개 API 계약에만 달고 단위, 범위, 실패 조건을 적습니다. 그 밖의 주석에는 코드만 보고는 알 수 없는 이유만 적습니다.
- 티켓 번호와 제거 조건이 없는 `TODO`, `FIXME`는 남기지 않습니다. 눌러도 아무 일이 없는 버튼이나 성공한 척하는 stub도 두지 않습니다.
- 의존성 버전은 `gradle/libs.versions.toml`에서만 관리하고, 버전을 올리는 커밋은 기능 변경 커밋과 나눕니다.
- 모듈 사이에 의존성을 추가하거나 detekt, lint 규칙을 완화할 때는 `docs/adr`에 이유를 남깁니다.
- 로그와 오류 메시지에 장면의 텍스트, 이름, URI를 넣지 않습니다.
- 기기에서 직접 확인하지 않은 동작을 "검증 완료"라고 적지 않습니다.

## 저장소에 넣지 않는 것

빌드 산출물, APK와 AAB, keystore와 서명 정보, `local.properties` 같은 로컬 설정, 테스트와 lint 리포트, IDE 설정은 커밋하지 않습니다.

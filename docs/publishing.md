# Maven Central 배포

Kinetica SDK 라이브러리 모듈 16개와 BOM(`kinetica-bom`)을 `com.naurylab:<모듈>:<버전>` 좌표로 Maven Central에 올리는 방법입니다. `sample-showcase`, `benchmarks`, `consumer-check`는 배포하지 않습니다.

빌드 설정은 이미 들어 있습니다. FrameKit과 같은 `com.naurylab` 네임스페이스, 서명 키, 토큰을 쓰므로 FrameKit을 배포해 본 컴퓨터라면 [처음 한 번 준비](#처음-한-번-준비)를 건너뛰고 [배포하기](#배포하기)부터 보면 됩니다.

## 처음 한 번 준비

1. https://central.sonatype.com 에 가입하고 도메인 TXT 레코드로 `com.naurylab` 네임스페이스를 인증합니다.
2. 서명 키(GPG)를 만들고 공개 키를 키 서버에 올립니다.

   ```bash
   brew install gnupg
   gpg --full-generate-key
   gpg --list-secret-keys --keyid-format=long
   gpg --keyserver keyserver.ubuntu.com --send-keys <키ID>
   ```

3. 포털의 계정 메뉴에서 **View Account** → **Generate User Token**을 눌러 배포용 토큰을 만듭니다.
4. 토큰과 키 정보를 `~/.gradle/gradle.properties`에 넣습니다. 저장소 밖에 있는 파일이라 커밋되지 않습니다.

   ```properties
   centralPortalUsername=<토큰 사용자명>
   centralPortalPassword=<토큰 비밀번호>
   signing.gnupg.keyName=<키ID>
   signing.gnupg.passphrase=<키 비밀번호>
   ```

   gpg가 없는 CI에서는 ASCII armor 비밀 키 내용을 `signingInMemoryKey`와 `signingInMemoryKeyPassword`로 넘깁니다. 환경 변수라면 `ORG_GRADLE_PROJECT_signingInMemoryKey`처럼 앞에 `ORG_GRADLE_PROJECT_`를 붙입니다. 두 방식이 다 있으면 `signingInMemoryKey`를 씁니다.

서명 키가 있으면 `publishToMavenLocal` 결과에도 서명이 붙습니다. 키가 없으면 서명 없이 로컬 저장소에 올라가므로, 키가 없는 CI에서도 consumer-check 빌드는 그대로 돕니다.

## 배포하기

명령 예는 셸 변수 하나로 버전을 적습니다. 이번에 낼 버전으로 바꿔 씁니다.

```bash
VERSION=1.0.0-alpha08
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export ANDROID_HOME=~/Library/Android/sdk   # consumer-check는 저장소 밖 빌드라 local.properties가 없어서 꼭 필요하다
```

### 배포 체크리스트

1. **버전 올리기.** 루트 `gradle.properties`의 `KINETICA_VERSION`을 `$VERSION`으로, `KINETICA_DEV_VERSION`은 그다음 버전의 `-SNAPSHOT`으로 바꿉니다.
2. **CHANGELOG.** 맨 위 제목 `## $VERSION (개발 중)`에서 "(개발 중)"을 뗍니다. 붙어 있으면 아래 `gh release`의 awk가 Release 본문을 찾지 못합니다. 공개하지 못한 판(예: 1.0.0-alpha07)의 절이 있으면 이번 판 절로 합칩니다.
3. **설치 버전과 미공개 표시.** README.md, README.en.md, docs/35, 36, 37과 docs/en의 같은 문서에서 설치 예의 버전을 `$VERSION`으로 바꾸고, "1.0.0-alpha08부터 들어간다(미공개)", "unreleased" 같은 공개 전 표시를 지웁니다. 영어 문서 머리말의 기준 커밋도 갱신합니다.
4. **숫자.** README 기능 소개의 컴포넌트 수(POM 설명 `sdkModules`의 "N여 개"와 같게), docs/36 빠른 시작, docs/evaluation.md의 테스트 수와 모듈 수를 지금 값으로 맞춥니다. 공개 컴포저블 수는 `api/kinetica-ui.api`에서 `Composer`를 받는 대문자 함수 이름을 세면 됩니다.
5. **배포 전 검사.** 위 2~4를 기계로 확인합니다. 통과할 때까지 고칩니다.

   ```bash
   ./gradlew verifyRelease
   ```

   - 설치 버전 문자열(`com.naurylab:kinetica-…:<버전>`)이 모두 `KINETICA_VERSION`인지, "미공개"/"unreleased" 표시가 남지 않았는지, CHANGELOG 맨 위 제목이 `## <KINETICA_VERSION>` 그대로인지, README 두 판의 컴포넌트 수가 POM 설명과 같은지 봅니다.
   - `centralBundle`과 `publishToCentral`이 먼저 돌리므로 빠뜨려도 묶음을 만들지 않습니다. SNAPSHOT 버전과 `publishDev`에서는 돌지 않습니다.
6. **검사와 호스트 빌드.**

   ```bash
   ./gradlew check :sample-showcase:assembleDebug :sample-showcase:assembleRelease
   ./gradlew publishToMavenLocal
   ./gradlew -p consumer-check :app:assembleRelease :app:lintDebug :notifications:assembleRelease :nomaterial:assembleRelease
   ./gradlew -p consumer-check :floor:assembleRelease -Pkinetica.floor=true
   ```

   에뮬레이터가 있으면 계측 테스트도 돌립니다([docs/evaluation.md](evaluation.md)).
7. **묶음과 업로드.**

   ```bash
   ./gradlew publishToCentral --no-configuration-cache --max-workers=1
   ```

   - `-q`를 붙이지 않습니다. 업로드가 끝나면 배포 ID가 로그에 나오고, 포털에서 같은 묶음이 두 번 올라갔을 때 어느 것을 Drop할지 이 ID로 고릅니다.
   - `--max-workers=1`은 gpg가 여러 모듈을 동시에 서명하다 실패하는 것을 막습니다.
   - `publishToCentral`은 `verifyRelease`와 `centralBundle`을 거쳐, 임시 저장소를 비우고 17개 배포 모듈(라이브러리 16개와 BOM)에 서명해 `build/central-bundle.zip`으로 묶은 뒤 Central Portal에 올립니다. 서명되지 않은 파일, 빠진 모듈, 예상하지 않은 classifier(예: test-fixtures)가 하나라도 있으면 올리지 않고 멈춥니다.
   - 기본은 검증 후 대기(`USER_MANAGED`)입니다. https://central.sonatype.com/publishing/deployments 에서 Validated 상태를 확인하고 **Publish**를 눌러야 공개됩니다. 문제가 있으면 **Drop**하고 고쳐서 다시 올립니다.
   - 확인 없이 바로 공개하려면 `-PcentralAutoPublish=true`를 붙입니다. 공개는 되돌릴 수 없습니다.
   - 공개한 뒤 search.maven.org에서 검색되기까지 보통 10~30분 걸립니다.
8. **태그와 Release.** 배포한 커밋에 태그를 달고 push합니다. README의 내려받기 링크가 `releases/latest/download/kinetica-showcase.apk`를 가리키므로, 샘플 앱 APK를 이 이름으로 GitHub Release에 함께 올립니다.

   ```bash
   git tag v$VERSION
   git push origin main v$VERSION
   cp sample-showcase/build/outputs/apk/release/sample-showcase-release.apk build/kinetica-showcase.apk
   gh release create v$VERSION build/kinetica-showcase.apk --title "$VERSION" \
     --notes-file <(awk -v v="## $VERSION" '/^## /{if (p) exit; if ($0 == v) {p = 1; next}} p' CHANGELOG.md)
   ```

9. Kinetica를 쓰는 프로젝트(FrameKit, Voxera)에 버전과 커밋을 알립니다.

### 묶음만 만들어 보기

올리지 않고 묶음만 만들어 내용을 보려면 아래를 실행합니다. 공개 전 표시가 남은 개발 중 판에서는 `verifyRelease`가 막으므로 `-PskipVerifyRelease=true`로 그 검사만 건너뜁니다(`publishToCentral`은 이 속성과 관계없이 늘 검사합니다).

```bash
./gradlew centralBundle --no-configuration-cache --max-workers=1 -PskipVerifyRelease=true
```

- `centralBundle`은 먼저 `cleanCentralStaging`으로 임시 저장소(`build/central-staging`)를 비우고, 묶음에는 이번 `KINETICA_VERSION` 경로만 담습니다. 예전 버전이 남아 있어도 섞이지 않습니다.
- javadoc jar에 담는 Dokka HTML 레퍼런스는 `centralBundle`과 `publishToCentral`을 실행할 때만 만듭니다. `publishToMavenLocal`과 `publishDev`의 javadoc jar에는 온라인 레퍼런스 주소를 적은 안내 파일만 들어 있어서 Dokka를 기다리지 않습니다. mavenLocal에도 Dokka 판이 필요하면 `-PkineticaDokkaJavadoc=true`를 붙입니다.

번들에는 Central이 요구하는 파일만 넣습니다. 체크섬은 md5와 sha1만 넣고, 서명 파일(.asc)에는 체크섬을 붙이지 않습니다. 조직에 월 파일 수 한도가 있어서 이렇게 줄입니다. 번들을 만들면 파일 수가 로그에 나옵니다.

| 모듈 | 배포 파일 | 묶음 파일 수 |
| --- | --- | --- |
| 라이브러리 16개 | aar 또는 jar, `-sources.jar`, `-javadoc.jar`, `.pom`, `.module` 5개에 각각 `.asc`, `.md5`, `.sha1` | 16 × 20 = 320 |
| `kinetica-bom` | `.pom`, `.module` 2개에 각각 `.asc`, `.md5`, `.sha1` | 8 |
| 합계 | | 328 |

sha256과 sha512, 서명의 체크섬까지 넣으면 한 판이 700개를 넘습니다.

## 배포 전에 다른 프로젝트에서 시험하기

공식 배포 없이 고친 판을 다른 프로젝트에서 바로 받아 보려면 개발 판을 씁니다. mavenLocal과 따로 두는 파일 저장소라서, 받는 쪽이 켰을 때만 쓰이고 올리는 즉시 반영됩니다.

```bash
./gradlew publishDev                    # 커밋한 상태에서만 올린다
./gradlew publishDev -PallowDirty=true  # 커밋하지 않은 변경도 올린다
```

- 라이브러리 16개와 BOM을 `gradle.properties`의 `KINETICA_DEV_VERSION`(예: `1.0.0-alpha08-SNAPSHOT`)으로 `~/.naurylab/dev-repo`에 서명 없이 올립니다. 위치는 `-PnaurylabDevRepo=<경로>`로 바꿉니다. javadoc jar는 안내 파일만 담으므로 Dokka를 돌리지 않습니다.
- 어느 커밋에서 올렸는지 저장소 맨 위의 `kinetica-dev.txt`에 남습니다. 커밋하지 않은 변경을 올렸다면 커밋 뒤에 `-dirty`가 붙습니다.

받는 쪽 프로젝트에는 한 번만 아래처럼 적어 둡니다. `-PnaurylabDev=true`를 줄 때만 개발 판 저장소를 보고, 그 저장소에서는 `com.naurylab` 묶음만 받습니다.

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        if (providers.gradleProperty("naurylabDev").orNull == "true") {
            maven {
                url = uri("${System.getProperty("user.home")}/.naurylab/dev-repo")
                content { includeGroup("com.naurylab") }
            }
        }
        google()
        mavenCentral()
    }
}

// app/build.gradle.kts
val kineticaVersion = providers.gradleProperty("kineticaVersion").getOrElse("1.0.0-alpha06")
dependencies {
    implementation("com.naurylab:kinetica-ui:$kineticaVersion")
}
```

```bash
./gradlew :app:assembleDebug -PnaurylabDev=true -PkineticaVersion=1.0.0-alpha08-SNAPSHOT
```

플래그를 빼면 Maven Central의 정식 판으로 돌아갑니다. 파일 저장소는 Gradle이 캐시하지 않으므로 `--refresh-dependencies` 없이도 새로 올린 판을 받습니다.

## API 레퍼런스

KDoc으로 만든 HTML API 레퍼런스는 [Dokka](https://kotlinlang.org/docs/dokka-introduction.html) 2(Gradle 플러그인 v2 모드)로 만듭니다. KDoc을 한국어로 쓰므로 레퍼런스도 한국어입니다. 영어 KDoc은 로드맵에 있습니다.

```bash
./gradlew :dokkaGenerate                                 # 라이브러리 16개를 한 사이트로 모은다 → build/dokka/html/index.html
./gradlew :kinetica-ui:dokkaGeneratePublicationHtml      # 모듈 하나만 → kinetica-ui/build/dokka/html
```

- `check`에는 넣지 않았습니다. 전체 사이트는 처음 한 번 몇 분 걸리고, 그 뒤에는 바뀐 모듈만 다시 만듭니다.
- 모듈 첫 화면 글은 POM 설명과 같은 `build.gradle.kts`의 `sdkModules` 문구로 만들고, 소스 링크는 GitHub `main` 브랜치를 가리킵니다.
- KDoc의 `[이름]` 링크가 풀리지 않으면 Dokka가 `Couldn't resolve link` 경고를 냅니다. 빌드는 실패하지 않습니다.

**javadoc jar.** Maven Central은 모듈마다 `-javadoc.jar`를 요구합니다. 각 모듈의 `centralJavadocJar`는 `centralBundle`이나 `publishToCentral`을 실행할 때 그 모듈의 Dokka HTML(`dokkaGeneratePublicationHtml` 결과)을 담고, 그 밖의 배포(`publishToMavenLocal`, `publishDev`)에서는 레퍼런스 주소를 적은 안내 파일을 담습니다. `-PkineticaDokkaJavadoc=true`면 늘 Dokka를 씁니다. BOM에는 javadoc jar가 없습니다.

**GitHub Pages.** `.github/workflows/docs.yml`은 `main`에 push하거나 Actions에서 직접 실행하면 `./gradlew :dokkaGenerate`로 사이트를 만들어 Pages에 올립니다. 쓰려면 저장소 **Settings → Pages → Build and deployment → Source**를 **GitHub Actions**로 바꿉니다. 이 설정 전에는 배포 단계가 실패하고 다른 작업에는 영향이 없습니다. 올라간 주소는 `https://naury74.github.io/Kinetica-Kit-SDK/`입니다.

## 버전 규칙

[Semantic Versioning](https://semver.org/lang/ko/)을 따릅니다. 버전은 `주.부.수` 형식입니다.

| 바뀐 내용 | 올리는 자리 | 예 |
| --- | --- | --- |
| 호스트 코드를 고쳐야 하는 API 변경 | 주 | 1.4.2 → 2.0.0 |
| 기존 코드가 그대로 도는 기능 추가 | 부 | 1.4.2 → 1.5.0 |
| 버그 수정 | 수 | 1.4.2 → 1.4.3 |

- 정식 버전 전에는 `-alpha01`, `-beta01`, `-rc01`을 붙입니다. 알파 기간에는 공개 API가 바뀔 수 있습니다.
- Maven Central에 한 번 올린 버전은 **지우거나 덮어쓸 수 없습니다.** 잘못 올렸다면 고쳐서 다음 번호로 올립니다.
- 모든 모듈은 `KINETICA_VERSION` 하나를 쓰고, 늘 같은 버전으로 함께 배포합니다. 모듈마다 `kinetica-bom`을 품고 있어 호스트 의존성 그래프에서 Kinetica 모듈 버전이 섞이면 Gradle이 한 버전으로 맞춥니다.
- 장면 JSON의 스키마 버전(`schemaVersion`)은 SDK 버전과 따로 관리합니다.

### 알파 기간의 공개 API 약속

다른 SDK가 Kinetica를 안에 넣어 배포하므로, 알파 기간에도 공개 API는 아래처럼 바꿉니다.

- 공개 클래스, 함수, 파라미터의 이름을 바꾸거나 지우지 않고, 옛 이름을 `@Deprecated(ReplaceWith(...))`로 남긴 채 새 이름을 더합니다. 옛 이름은 적어도 다음 알파 버전까지 그대로 동작하고, 그 뒤에 지웁니다.
- 파라미터는 기본값을 둔 채 맨 뒤에 더하거나, 기존 위치 인자의 순서를 바꾸지 않는 이름 있는 인자로만 더합니다.
- 기본 동작이 눈에 띄게 바뀌면 CHANGELOG의 해당 버전 "바뀐 것"에 적습니다.
- 위 약속을 지킬 수 없는 변경은 CHANGELOG에 따로 표시하고, Kinetica를 쓰는 프로젝트에 먼저 알립니다.

### 배포 주기

정해진 주기 없이, 다른 프로젝트가 정식 판으로 받아야 할 변경이 생기면 그때 배포합니다. 그전까지는 개발 판(`publishDev`)으로 주고받습니다.

## 문제 해결

| 증상 | 원인과 해결 방법 |
| --- | --- |
| `서명되지 않은 파일이 있습니다` | `~/.gradle/gradle.properties`에 서명 설정이 없거나 틀렸습니다. `gpg --list-secret-keys`로 키ID를 확인합니다 |
| `centralPortalUsername / centralPortalPassword가 없습니다` | `~/.gradle/gradle.properties`에 토큰을 넣지 않았습니다 |
| 업로드 401/403 | 토큰이 틀렸거나 토큰 대신 계정 비밀번호를 넣었습니다. 포털에서 User Token을 다시 만듭니다 |
| 검증 실패: namespace not verified | `com.naurylab` 네임스페이스 인증이 아직 끝나지 않았습니다 |
| 검증 실패: invalid signature | 공개 키를 키 서버에 올리지 않았습니다 |
| 검증 실패: version already exists | 이미 올린 버전입니다. `KINETICA_VERSION`을 올려서 다시 배포합니다 |
| `Publishing blocked: your organization has reached its monthly file count limit` | 조직의 월 파일 수 한도를 넘었습니다. 다음 달 1일에 초기화되면 다시 올립니다. 사용량은 포털의 Publishing > Usage에서 봅니다 |
| `배포 전 검사 실패 N건` | `verifyRelease`가 찾은 줄을 고칩니다. 묶음 내용만 보려면 `centralBundle`에 `-PskipVerifyRelease=true`를 붙입니다 |
| `묶음에 예상하지 않은 파일이 있습니다` | 배포 컴포넌트에 test-fixtures 같은 변형이 새로 실렸습니다. 해당 모듈에서 `withVariantsFromConfiguration(…) { skip() }`으로 뺍니다 |
| gpg 서명이 간헐적으로 실패한다 | 여러 모듈을 동시에 서명할 때 생깁니다. `--max-workers=1`로 다시 실행합니다 |

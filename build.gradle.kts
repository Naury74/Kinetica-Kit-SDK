plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.androidx.baselineprofile) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    // 루트는 배포 모듈의 Dokka 결과를 모아 API 레퍼런스 사이트 하나(build/dokka/html)를 만든다.
    alias(libs.plugins.dokka)
}

// SDK 모듈은 같은 좌표·POM으로 배포한다. 샘플·측정 도구는 배포하지 않는다.
val sdkModules = mapOf(
    "kinetica-core" to "장면 문서 모델, 좌표 계산, 편집 명령과 검증 (Kotlin JVM)",
    "kinetica-history" to "트랜잭션 단위 실행 취소와 편집 세션 (Kotlin JVM)",
    "kinetica-motion" to "키프레임 평가, easing, 재생 제어, 장면 전환 진행률 (Kotlin JVM)",
    "kinetica-guides" to "옮길 때 붙는 안내선 스냅 (Kotlin JVM)",
    "kinetica-presets" to "효과 프리셋, 편집기 기본 UI 키트, 모션 프리셋",
    "kinetica-serialization" to "장면 JSON 읽기와 쓰기, 마이그레이션, 파일 저장소, 서버 문서 받기",
    "kinetica-java" to "Java 호스트용 정적 진입점",
    "kinetica-render-compose" to "Compose 장면 렌더러와 누를 때, 등장, 반복 효과 Modifier.kineticaEffects",
    "kinetica-gestures" to "캔버스 포인터 입력 처리",
    "kinetica-editor-compose" to "앱 안에서 화면을 만드는 편집기 KineticaEditor",
    "kinetica-player-compose" to "장면 재생기, 서버 주도 화면 RemoteKineticaPlayer, 장면 전환",
    "kinetica-board-compose" to "사용자가 위젯을 옮기고 크기를 바꾸는 홈 화면 보드",
    "kinetica-export-android" to "장면을 PNG로 내보내기",
    "kinetica-ui" to "Compose UI와 모션 키트: 글래스, 단색, 톤 표면의 컴포넌트 240여 개와 효과",
    "kinetica-ui-testing" to "kinetica-ui 컴포넌트를 호스트 앱의 Compose 테스트에서 찾고 조작하는 도우미",
    "kinetica-ui-notifications" to "kinetica-ui 라이브 활동을 시스템 알림(Android 16 Live Update 포함)으로 내보내기",
)

// 모든 모듈의 버전을 맞추는 BOM. 코드가 없어 Dokka, sources, javadoc 없이 POM과 Gradle 모듈 메타데이터만 배포한다.
val bomModule = "kinetica-bom"
val bomSummary = "Kinetica 모듈 전체의 버전을 맞추는 BOM"

val projectUrl = "https://github.com/Naury74/Kinetica-Kit-SDK"

// Maven Central 업로드 묶음을 만들 임시 저장소. 서명·체크섬이 붙은 배포 파일이 모듈별로 모인다.
val centralStaging = layout.buildDirectory.dir("central-staging")

// 공식 배포 없이 다른 프로젝트가 받아 보는 개발 판 저장소. mavenLocal과 따로 둬서, 받는 쪽이 켰을 때만 쓰이게 한다.
val devRepo = providers.gradleProperty("naurylabDevRepo").orNull
    ?: "${System.getProperty("user.home")}/.naurylab/dev-repo"

fun requested(task: String) = gradle.startParameter.taskNames.any { it == task || it.endsWith(":$task") }

// publishDev를 실행할 때만 개발 판 버전으로 바꾸고 서명하지 않는다.
val publishingDev = requested("publishDev")

// Dokka는 kinetica-ui 하나에 몇 분 걸리므로 Central 묶음을 만들 때만 javadoc jar에 담는다.
// publishToMavenLocal, publishDev는 레퍼런스 주소만 적은 안내 파일을 담는다. -PkineticaDokkaJavadoc=true면 늘 Dokka를 쓴다.
val dokkaJavadoc = requested("centralBundle") || requested("publishToCentral") ||
    providers.gradleProperty("kineticaDokkaJavadoc").orNull == "true"

/** POM 공통 내용. 모듈 설명만 다르다. */
fun MavenPom.kinetica(moduleName: String, summary: String) {
    name.set(moduleName)
    description.set(summary)
    url.set(projectUrl)
    licenses {
        license {
            name.set("The Apache License, Version 2.0")
            url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
            distribution.set("repo")
        }
    }
    developers {
        developer {
            id.set("Naury74")
            name.set("Naury74")
        }
    }
    scm {
        url.set(projectUrl)
        connection.set("scm:git:$projectUrl.git")
        developerConnection.set("scm:git:ssh://git@github.com/Naury74/Kinetica-Kit-SDK.git")
    }
    issueManagement {
        system.set("GitHub")
        url.set("$projectUrl/issues")
    }
}

/** Central 임시 저장소와 개발 판 저장소를 더한다. */
fun PublishingExtension.kineticaRepositories() {
    repositories {
        maven {
            name = "CentralStaging"
            url = uri(centralStaging)
        }
        maven {
            name = "NaurylabDev"
            url = uri(devRepo)
        }
    }
}

subprojects {
    val summary = sdkModules[name] ?: (if (name == bomModule) bomSummary else null) ?: return@subprojects
    apply(plugin = "maven-publish")
    apply(plugin = "signing")
    group = providers.gradleProperty("KINETICA_GROUP").get()
    version = providers.gradleProperty(if (publishingDev) "KINETICA_DEV_VERSION" else "KINETICA_VERSION").get()
    // 묶음은 이번 판만 담으므로, 임시 저장소를 비우는 일이 있으면 그 뒤에 올린다.
    tasks.matching { it.name == "publishReleasePublicationToCentralStagingRepository" }.configureEach {
        mustRunAfter(":cleanCentralStaging")
    }

    if (name == bomModule) {
        pluginManager.withPlugin("java-platform") {
            dependencies {
                constraints { sdkModules.keys.forEach { "api"(project(":$it")) } }
            }
            extensions.configure<PublishingExtension> {
                publications {
                    create<MavenPublication>("release") {
                        from(components["javaPlatform"])
                        artifactId = project.name
                        pom { kinetica(project.name, summary) }
                    }
                }
                kineticaRepositories()
            }
            configureSigning()
        }
        return@subprojects
    }

    // 모듈마다 BOM을 품어, 앱이 Kinetica 모듈을 서로 다른 버전으로 적어도 Gradle이 한 버전으로 맞춘다.
    // BOM은 제약만 있고 의존이 아니라서 순환이 생기지 않는다(Gradle의 "Aligning versions natively" 방식).
    plugins.withId("com.android.library") { dependencies { "api"(platform(project(":$bomModule"))) } }
    plugins.withId("org.jetbrains.kotlin.jvm") { dependencies { "api"(platform(project(":$bomModule"))) } }

    plugins.withId("com.android.library") {
        extensions.configure<com.android.build.api.dsl.LibraryExtension> {
            publishing {
                singleVariant("release") { withSourcesJar() }
            }
        }
    }
    plugins.withId("org.jetbrains.kotlin.jvm") {
        extensions.configure<JavaPluginExtension> { withSourcesJar() }
    }

    // 레퍼런스의 모듈 첫 화면 글은 POM 설명과 같은 sdkModules 문구로 만든다.
    val moduleDoc = tasks.register("dokkaModuleDoc") {
        val out = layout.buildDirectory.file("dokka-includes/module.md")
        val moduleTitle = project.name
        outputs.file(out)
        inputs.property("summary", summary)
        doLast { out.get().asFile.writeText("# Module $moduleTitle\n\n$summary\n") }
    }

    apply(plugin = "org.jetbrains.dokka")
    extensions.configure<org.jetbrains.dokka.gradle.DokkaExtension> {
        moduleName.set(project.name)
        dokkaSourceSets.configureEach {
            includes.from(moduleDoc)
            sourceLink {
                localDirectory.set(project.file("src/main/kotlin"))
                remoteUrl("$projectUrl/blob/main/${project.name}/src/main/kotlin")
                remoteLineSuffix.set("#L")
            }
        }
    }
    // AGP 9의 내장 Kotlin은 Dokka가 소스 집합을 찾지 못하므로, release 컴파일 클래스패스로 main 소스 집합을 직접 만든다.
    plugins.withId("com.android.library") {
        val androidComponents = extensions.getByType<com.android.build.api.variant.LibraryAndroidComponentsExtension>()
        val compileClasspath = files()
        androidComponents.onVariants(androidComponents.selector().withBuildType("release")) { variant ->
            compileClasspath.from(variant.compileClasspath)
        }
        extensions.configure<org.jetbrains.dokka.gradle.DokkaExtension> {
            dokkaSourceSets.register("main") {
                analysisPlatform.set(org.jetbrains.dokka.gradle.engine.parameters.KotlinPlatform.AndroidJVM)
                sourceRoots.from(project.file("src/main/kotlin"))
                classpath.from(compileClasspath, androidComponents.sdkComponents.bootClasspath)
                jdkVersion.set(17)
            }
        }
    }

    // Maven Central은 javadoc jar를 요구한다. Central 묶음에는 모듈의 Dokka HTML 레퍼런스를,
    // mavenLocal과 개발 판에는 레퍼런스를 보는 방법을 적은 안내 파일을 담는다.
    val javadocNote = tasks.register("javadocNote") {
        val out = layout.buildDirectory.file("javadoc-note/README.txt")
        val text = "${project.name}: Maven Central 판의 javadoc jar에 Dokka HTML API 레퍼런스가 들어 있습니다.\n" +
            "직접 만들려면 저장소에서 ./gradlew :dokkaGenerate 를 실행하세요: $projectUrl\n"
        inputs.property("text", text)
        outputs.file(out)
        doLast { out.get().asFile.writeText(text) }
    }
    val javadocJar = tasks.register<Jar>("centralJavadocJar") {
        archiveClassifier.set("javadoc")
        if (dokkaJavadoc) {
            from(tasks.named<org.jetbrains.dokka.gradle.tasks.DokkaGenerateTask>("dokkaGeneratePublicationHtml").flatMap { it.outputDirectory })
        } else {
            from(javadocNote)
        }
    }

    // AGP는 평가가 끝난 뒤에 컴포넌트를 만들므로, 컴포넌트가 생길 때 publication을 만든다.
    components.configureEach {
        val component = this
        val wanted = if (plugins.hasPlugin("com.android.library")) "release" else "java"
        if (component.name != wanted) return@configureEach
        extensions.configure<PublishingExtension> {
            publications {
                create<MavenPublication>("release") {
                    from(component)
                    artifact(javadocJar)
                    artifactId = project.name
                    pom { kinetica(project.name, summary) }
                }
            }
            kineticaRepositories()
        }
        configureSigning()
    }
}

/**
 * 서명 키가 있으면 배포 파일에 서명한다. 키는 저장소에 두지 않고 `~/.gradle/gradle.properties`나 환경 변수에서 읽는다.
 *
 * - `signingInMemoryKey` / `signingInMemoryKeyPassword`: ASCII armor 비밀 키와 비밀번호(CI에 알맞음).
 * - `signing.gnupg.keyName` (+ `signing.gnupg.passphrase`): 설치된 gpg로 서명(개인 컴퓨터에 알맞음).
 *
 * 키가 없으면 서명하지 않으므로 `publishToMavenLocal`은 그대로 동작한다. Central 묶음을 만들 때는 서명이 필수다.
 */
fun Project.configureSigning() {
    if (publishingDev) return
    val inMemoryKey = providers.gradleProperty("signingInMemoryKey").orNull?.trim()?.takeIf { it.isNotEmpty() }
    val useGpg = providers.gradleProperty("signing.gnupg.keyName").isPresent
    if (inMemoryKey == null && !useGpg) return
    extensions.configure<SigningExtension> {
        if (inMemoryKey != null) {
            useInMemoryPgpKeys(inMemoryKey, providers.gradleProperty("signingInMemoryKeyPassword").orNull?.trim())
        } else {
            useGpgCmd()
        }
        sign(extensions.getByType<PublishingExtension>().publications)
    }
}

val sdkProjects = subprojects.filter { it.name in sdkModules }
// 배포하는 프로젝트 전체: SDK 모듈과 BOM.
val publishedProjects = sdkProjects + project(":$bomModule")

// 배포 모듈 전체의 API 레퍼런스를 한 사이트로 모은다: ./gradlew dokkaGenerate → build/dokka/html/index.html
val dokkaIndexDoc = tasks.register("dokkaIndexDoc") {
    val out = layout.buildDirectory.file("dokka-includes/index.md")
    val text = """
        |# Kinetica
        |
        |Kinetica SDK의 API 레퍼런스입니다. KDoc을 한국어로 쓰므로 설명도 한국어입니다(영어 KDoc은 로드맵에 있습니다).
        |API reference for the Kinetica SDK. KDoc is written in Korean; English KDoc is on the roadmap.
        |
        |사용법과 예제는 [README]($projectUrl#readme)와 [docs]($projectUrl/tree/main/docs)를 보세요.
        |
    """.trimMargin()
    inputs.property("text", text)
    outputs.file(out)
    doLast { out.get().asFile.writeText(text) }
}

dokka {
    moduleName.set("Kinetica")
    dokkaPublications.html {
        includes.from(dokkaIndexDoc)
    }
}
dependencies {
    sdkProjects.forEach { dokka(project(it.path)) }
}

val releaseVersion = providers.gradleProperty("KINETICA_VERSION")

/**
 * 배포 전 문서와 CHANGELOG를 검사한다. centralBundle과 publishToCentral이 먼저 돌린다.
 *
 * - README, README.en, docs/35·36·37과 영어판의 설치 버전(`com.naurylab:kinetica-…:<버전>`)이 모두 `KINETICA_VERSION`인가
 * - "미공개", "unreleased" 같은 공개 전 표시가 남지 않았는가
 * - CHANGELOG 맨 위 버전 제목이 `## <KINETICA_VERSION>` 그대로인가("(개발 중)"이 붙으면 Release 본문을 못 뽑는다)
 * - POM 설명(sdkModules)의 컴포넌트 수가 README 두 판과 같은가
 *
 * SNAPSHOT 버전에서는 건너뛴다. `-PskipVerifyRelease=true`면 centralBundle이 이 검사 없이 돈다(묶음 내용만 볼 때).
 * `-PverifyReleaseRoot=<폴더>`를 주면 그 폴더의 같은 경로 파일을 검사한다(검사 자체를 시험할 때).
 */
val verifyRelease = tasks.register("verifyRelease") {
    group = "publishing"
    description = "배포 전에 문서의 설치 버전, 미공개 표시, CHANGELOG 제목, 컴포넌트 수를 검사한다."
    val root = providers.gradleProperty("verifyReleaseRoot").map { java.io.File(it) }.orElse(layout.projectDirectory.asFile)
    val version = releaseVersion
    val uiSummary = sdkModules.getValue("kinetica-ui")
    val docs = listOf(
        "README.md", "README.en.md",
        "docs/35-ui-kit.md", "docs/36-quick-start.md", "docs/37-ui-testing.md",
        "docs/en/35-ui-kit.md", "docs/en/36-quick-start.md", "docs/en/37-ui-testing.md",
    )
    inputs.property("version", version)
    inputs.property("uiSummary", uiSummary)
    onlyIf("SNAPSHOT은 배포 전 검사를 하지 않는다") { !version.get().endsWith("SNAPSHOT") }
    doLast {
        val base = root.get()
        val v = version.get()
        val problems = mutableListOf<String>()
        val install = Regex("""com\.naurylab:(kinetica-[a-z-]+):(\d[0-9A-Za-z.\-]*)""")
        val unreleased = Regex("""미공개|공개되지 않았|unreleased|not on Maven Central yet""", RegexOption.IGNORE_CASE)
        docs.forEach { path ->
            val f = base.resolve(path)
            if (!f.isFile) {
                problems += "$path: 파일이 없습니다"
                return@forEach
            }
            f.readLines().forEachIndexed { i, line ->
                install.findAll(line).filter { it.groupValues[2] != v }.forEach {
                    problems += "$path:${i + 1}: 설치 버전 ${it.groupValues[1]}:${it.groupValues[2]} (기대 $v)"
                }
                unreleased.find(line)?.let { problems += "$path:${i + 1}: 공개 전 표시 '${it.value}'가 남았습니다" }
            }
        }
        val heading = base.resolve("CHANGELOG.md").readLines().firstOrNull { it.startsWith("## ") }
        if (heading != "## $v") problems += "CHANGELOG.md: 맨 위 제목이 '$heading'입니다(기대 '## $v')"

        val count = Regex("""(\d+)여 개""").find(uiSummary)?.groupValues?.get(1)
        if (count == null) {
            problems += "sdkModules의 kinetica-ui 설명에 'N여 개' 컴포넌트 수가 없습니다"
        } else {
            val ko = base.resolve("README.md").readText()
            val en = base.resolve("README.en.md").readText()
            if ("${count}여 개" !in ko || "${count}개가 넘는" !in ko) problems += "README.md: 컴포넌트 수가 POM 설명(${count}여 개)과 다릅니다"
            if ("$count+" !in en || "more than $count" !in en) problems += "README.en.md: 컴포넌트 수가 POM 설명($count+)과 다릅니다"
        }
        if (problems.isNotEmpty()) {
            throw GradleException("배포 전 검사 실패 ${problems.size}건(docs/publishing.md 배포 체크리스트):\n" + problems.joinToString("\n") { "- $it" })
        }
        logger.lifecycle("배포 전 검사 통과: $v")
    }
}

val cleanCentralStaging = tasks.register("cleanCentralStaging") {
    group = "publishing"
    description = "이전 버전이 섞이지 않도록 Central 임시 저장소를 비운다."
    val dir = centralStaging
    doLast { dir.get().asFile.deleteRecursively() }
}

/** 모든 배포 모듈을 서명해 임시 저장소에 모으고 Central Portal 업로드용 zip을 만든다. 이번 KINETICA_VERSION만 담는다. */
val centralBundle = tasks.register<Zip>("centralBundle") {
    group = "publishing"
    description = "Maven Central 업로드 묶음(build/central-bundle.zip)을 만든다."
    dependsOn(cleanCentralStaging)
    dependsOn(publishedProjects.map { "${it.path}:publishReleasePublicationToCentralStagingRepository" })
    if (providers.gradleProperty("skipVerifyRelease").orNull != "true") dependsOn(verifyRelease)
    val version = releaseVersion.get()
    val group = providers.gradleProperty("KINETICA_GROUP").get()
    val artifacts = publishedProjects.map { it.name }
    doFirst {
        val root = centralStaging.get().asFile
        val files = root.walkTopDown().filter { it.isFile && "/$version/" in it.invariantSeparatorsPath }.toList()
        val unsigned = files.filter { it.extension in setOf("aar", "jar", "pom", "module") }
            .filter { !java.io.File(it.path + ".asc").exists() }
        check(unsigned.isEmpty()) { "서명되지 않은 파일이 있습니다. 서명 키 설정(~/.gradle/gradle.properties)을 확인하세요: ${unsigned.take(3)}" }
        // test-fixtures처럼 의도하지 않은 classifier가 끼면 Central에 그대로 공개되므로 막는다.
        val v = Regex.escape(version)
        val names = artifacts.joinToString("|") { Regex.escape(it) }
        val allowed = Regex("""($names)-$v(-sources|-javadoc)?\.(aar|jar|pom|module)(\.asc)?(\.md5|\.sha1|\.sha256|\.sha512)?""")
        val unexpected = files.map { it.name }.filter { !it.startsWith("maven-metadata") && !allowed.matches(it) }
        check(unexpected.isEmpty()) { "묶음에 예상하지 않은 파일이 있습니다: ${unexpected.take(5)}" }
        val missing = artifacts.filter { a -> files.none { it.name == "$a-$version.pom" } }
        check(missing.isEmpty()) { "묶음에 빠진 모듈이 있습니다: $missing" }
    }
    // 이번 판의 경로만 담는다. 임시 저장소에 다른 버전이 남아 있어도 섞이지 않는다.
    from(centralStaging) {
        include("${group.replace('.', '/')}/*/$version/**")
        // Central은 md5와 sha1만 요구하고 서명(.asc)에는 체크섬을 요구하지 않는다.
        // 조직 월 파일 수 한도가 있어 요구하지 않는 파일은 묶음에서 뺀다.
        exclude("**/maven-metadata*", "**/*.sha256", "**/*.sha512", "**/*.asc.md5", "**/*.asc.sha1")
    }
    archiveFileName.set("central-bundle.zip")
    val bundleFile = layout.buildDirectory.file("central-bundle.zip")
    doLast { logger.lifecycle("묶음 파일 수: ${java.util.zip.ZipFile(bundleFile.get().asFile).use { zip -> zip.entries().asSequence().count { !it.isDirectory } }}") }
    destinationDirectory.set(layout.buildDirectory)
    notCompatibleWithConfigurationCache("임시 저장소 내용을 실행 시점에 검사한다")
}

/**
 * 묶음을 Central Portal에 올린다. 기본은 검증 후 대기(USER_MANAGED)라 포털에서 내용을 확인하고 직접 Publish를 누른다.
 * 자격 증명은 Central Portal에서 만든 사용자 토큰(`centralPortalUsername` / `centralPortalPassword`)이다.
 * `-PcentralAutoPublish=true`를 주면 검증이 끝나는 대로 바로 공개한다(되돌릴 수 없다).
 */
tasks.register("publishToCentral") {
    group = "publishing"
    description = "build/central-bundle.zip을 Maven Central(Central Portal)에 업로드한다."
    dependsOn(verifyRelease, centralBundle)
    notCompatibleWithConfigurationCache("업로드는 네트워크 작업이다")
    doLast {
        // 복사해 붙여 넣으며 생긴 앞뒤 공백이 토큰에 섞이면 인증이 실패하므로 잘라 낸다.
        val user = providers.gradleProperty("centralPortalUsername").orNull?.trim()?.takeIf { it.isNotEmpty() }
        val password = providers.gradleProperty("centralPortalPassword").orNull?.trim()?.takeIf { it.isNotEmpty() }
        check(user != null && password != null) { "centralPortalUsername / centralPortalPassword가 없습니다. ~/.gradle/gradle.properties에 넣으세요." }
        val bundle = layout.buildDirectory.file("central-bundle.zip").get().asFile
        val auto = providers.gradleProperty("centralAutoPublish").orNull == "true"
        val token = java.util.Base64.getEncoder().encodeToString("$user:$password".toByteArray())
        val boundary = "----Kinetica${System.currentTimeMillis()}"
        val head = "--$boundary\r\nContent-Disposition: form-data; name=\"bundle\"; filename=\"${bundle.name}\"\r\n" +
            "Content-Type: application/octet-stream\r\n\r\n"
        val body = head.toByteArray() + bundle.readBytes() + "\r\n--$boundary--\r\n".toByteArray()
        val name = java.net.URLEncoder.encode("${project.property("KINETICA_GROUP")}:kinetica:${project.property("KINETICA_VERSION")}", "UTF-8")
        val type = if (auto) "AUTOMATIC" else "USER_MANAGED"
        val request = java.net.http.HttpRequest.newBuilder(
            uri("https://central.sonatype.com/api/v1/publisher/upload?publishingType=$type&name=$name"),
        )
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "multipart/form-data; boundary=$boundary")
            .POST(java.net.http.HttpRequest.BodyPublishers.ofByteArray(body))
            .build()
        val response = java.net.http.HttpClient.newHttpClient().send(request, java.net.http.HttpResponse.BodyHandlers.ofString())
        check(response.statusCode() in 200..299) { "업로드 실패(${response.statusCode()}): ${response.body()}" }
        logger.lifecycle("업로드 완료. 배포 ID: ${response.body()}")
        logger.lifecycle(if (auto) "검증이 끝나면 자동으로 공개됩니다." else "https://central.sonatype.com/publishing/deployments 에서 확인 후 Publish를 누르세요.")
    }
}

// Baseline Profile을 실을 Android 라이브러리 모듈과 그 패키지 경로. JVM 모듈(jar)은 프로파일을 실을 수 없어
// 앱 프로파일(sample-showcase)과 호스트 앱이 만든 프로파일에만 들어간다.
val baselineProfilePackages = mapOf(
    "kinetica-ui" to "com/naury/kinetica/ui/",
    "kinetica-ui-notifications" to "com/naury/kinetica/ui/notifications/",
    "kinetica-render-compose" to "com/naury/kinetica/render/",
    "kinetica-player-compose" to "com/naury/kinetica/player/",
    "kinetica-board-compose" to "com/naury/kinetica/board/",
    "kinetica-editor-compose" to "com/naury/kinetica/editor/",
    "kinetica-gestures" to "com/naury/kinetica/gestures/",
    "kinetica-export-android" to "com/naury/kinetica/export/",
)

/**
 * sample-showcase가 만든 앱 프로파일에서 SDK 규칙만 골라 모듈마다 `src/main/baseline-prof.txt`에 쓴다.
 * AGP는 라이브러리의 이 파일을 aar에 담고, 호스트 앱을 빌드할 때 앱 프로파일에 합친다. 기기 없이 돈다.
 */
val splitBaselineProfiles = tasks.register("splitBaselineProfiles") {
    group = "baseline profile"
    description = "sample-showcase 프로파일을 SDK 라이브러리 모듈별 src/main/baseline-prof.txt로 나눈다."
    val source = layout.projectDirectory.file("sample-showcase/src/main/generated/baselineProfiles/baseline-prof.txt")
    val targets = baselineProfilePackages.mapKeys { (module, _) -> layout.projectDirectory.file("$module/src/main/baseline-prof.txt").asFile }
    inputs.file(source)
    outputs.files(targets.keys)
    val root = rootDir
    doLast {
        // 규칙은 플래그(H, S, P) 뒤에 L로 시작하는 클래스 서술자가 온다. 가장 긴 패키지 경로가 맞는 모듈에 넣는다.
        val rules = source.asFile.readLines().filter { it.isNotBlank() }
        val byModule = rules.groupBy { rule ->
            val descriptor = rule.trimStart('H', 'S', 'P').removePrefix("L")
            targets.entries.filter { descriptor.startsWith(it.value) }.maxByOrNull { it.value.length }?.key
        }
        targets.keys.forEach { file ->
            val own = byModule[file].orEmpty()
            if (own.isEmpty()) {
                file.delete()
            } else {
                file.writeText(own.joinToString("\n", postfix = "\n"))
                logger.lifecycle("${file.relativeTo(root)}: ${own.size}줄")
            }
        }
    }
}

/** 연결된 기기에서 프로파일을 새로 만들고 라이브러리 몫을 나눈다. ANDROID_SERIAL로 기기를 고른다(docs/evaluation.md). */
tasks.register("updateBaselineProfiles") {
    group = "baseline profile"
    description = "기기에서 sample-showcase 프로파일을 만들고 SDK 모듈별 baseline-prof.txt를 갱신한다."
    dependsOn(":sample-showcase:generateBaselineProfile")
    finalizedBy(splitBaselineProfiles)
}

/**
 * 공식 배포 없이 다른 프로젝트에서 바로 시험할 개발 판을 올린다. 모든 SDK 모듈을 `KINETICA_DEV_VERSION`으로
 * 개발 판 저장소(기본 `~/.naurylab/dev-repo`, `-PnaurylabDevRepo`로 바꿈)에 서명 없이 올리고,
 * 어느 커밋에서 올렸는지 `kinetica-dev.txt`에 남긴다. 커밋하지 않은 변경이 있으면 멈추고, `-PallowDirty=true`면 그대로 올린다.
 */
tasks.register("publishDev") {
    group = "publishing"
    description = "개발 판(KINETICA_DEV_VERSION)을 개발 판 저장소에 올린다."
    dependsOn(publishedProjects.map { "${it.path}:publishReleasePublicationToNaurylabDevRepository" })
    val repo = devRepo
    val devVersion = providers.gradleProperty("KINETICA_DEV_VERSION")
    val allowDirty = providers.gradleProperty("allowDirty").orNull == "true"
    val commit = providers.exec { commandLine("git", "rev-parse", "--short", "HEAD") }.standardOutput.asText.map { it.trim() }
    val status = providers.exec { commandLine("git", "status", "--porcelain") }.standardOutput.asText.map { it.trim() }
    doFirst {
        check(allowDirty || status.get().isEmpty()) {
            "커밋하지 않은 변경이 있습니다. 커밋한 뒤 올리거나 -PallowDirty=true를 붙이세요."
        }
    }
    doLast {
        val dirty = status.get().isNotEmpty()
        val info = buildString {
            appendLine("version=${devVersion.get()}")
            appendLine("commit=${commit.get()}${if (dirty) "-dirty" else ""}")
            appendLine("time=${java.time.OffsetDateTime.now().withNano(0)}")
        }
        java.io.File(repo, "kinetica-dev.txt").writeText(info)
        logger.lifecycle("개발 판을 올렸습니다: $repo\n$info")
    }
}

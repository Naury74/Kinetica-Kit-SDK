import java.util.Properties

// Material 3를 쓰지 않는 호스트 앱. kinetica-ui는 Material 3를 compileOnly로만 보므로
// 이 앱의 런타임에는 Material 3가 없어야 하고, R8은 consumer-rules의 -dontwarn으로 누락 참조를 넘겨야 한다.
// 또 일부러 kinetica-presets를 Maven Central의 옛 판(1.0.0-alpha06)으로 적어, kinetica-ui가 품은 BOM이 그 버전을 맞추는지 본다.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.nomaterial"
    compileSdk = libs.versions.compileSdk.get().toInt()
    defaultConfig {
        applicationId = "com.example.nomaterial"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
    }
    buildTypes {
        release {
            optimization { enable = true }
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}

val kineticaVersion: String = providers.gradleProperty("KINETICA_VERSION").orNull
    ?: Properties().apply { rootDir.resolve("../gradle.properties").inputStream().use { load(it) } }.getProperty("KINETICA_VERSION")

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation("com.naurylab:kinetica-ui:$kineticaVersion")
    // BOM 정렬 확인용으로 옛 판을 적는다. 아래 verifyHostClasspath가 실제로 고른 버전을 본다.
    implementation("com.naurylab:kinetica-presets:1.0.0-alpha06")
}

// 런타임 클래스패스에 Material 3가 없고, Kinetica 모듈이 모두 같은 버전으로 맞춰졌는지 본다.
val verifyHostClasspath = tasks.register("verifyHostClasspath") {
    val root = configurations.named("releaseRuntimeClasspath").flatMap { it.incoming.resolutionResult.rootComponent }
    val expected = kineticaVersion
    doLast {
        val seen = mutableSetOf<org.gradle.api.artifacts.result.ResolvedComponentResult>()
        fun walk(c: org.gradle.api.artifacts.result.ResolvedComponentResult) {
            if (!seen.add(c)) return
            c.dependencies.filterIsInstance<org.gradle.api.artifacts.result.ResolvedDependencyResult>().forEach { walk(it.selected) }
        }
        walk(root.get())
        val modules = seen.mapNotNull { it.moduleVersion }
        val material3 = modules.filter { it.group == "androidx.compose.material3" }
        check(material3.isEmpty()) { "Material 3가 런타임에 들어왔습니다: $material3" }
        val kinetica = modules.filter { it.group == "com.naurylab" }
        val mismatched = kinetica.filter { it.version != expected }
        check(mismatched.isEmpty()) { "Kinetica 모듈 버전이 맞춰지지 않았습니다(기대 $expected): $mismatched" }
        check(kinetica.any { it.name == "kinetica-presets" }) { "kinetica-presets가 클래스패스에 없습니다" }
        logger.lifecycle("Material 3 없음, Kinetica ${kinetica.size}개 모듈 모두 $expected")
    }
}
tasks.named { it == "assembleRelease" }.configureEach { dependsOn(verifyHostClasspath) }

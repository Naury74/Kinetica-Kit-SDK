import java.util.Properties

// 최소 지원 조합으로 빌드하는 호스트 앱. settings.gradle.kts가 -Pkinetica.floor=true일 때만 넣고,
// 그때 카탈로그의 AGP, Kotlin, Compose BOM, compileSdk가 docs/compatibility.md의 하한으로 바뀐다.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.floor"
    compileSdk = libs.versions.compileSdk.get().toInt()
    defaultConfig {
        applicationId = "com.example.floor"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
    }
    buildTypes {
        release {
            // AGP 9.0의 optimization DSL은 따로 켜야 하는 실험 기능이라 옛 방식으로 R8을 켠다.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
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
    // 호스트가 고른 BOM. 이 조합에서는 Kinetica가 적은 최소 버전과 같은 Compose 1.10이다.
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    listOf("ui", "ui-notifications", "board-compose", "player-compose", "editor-compose", "presets", "export-android", "java")
        .forEach { implementation("com.naurylab:kinetica-$it:$kineticaVersion") }
}

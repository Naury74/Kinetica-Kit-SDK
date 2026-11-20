plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// 맛(flavor)마다 넣는 Kinetica 모듈과 쓰는 코드가 다르다. 크기 차이는 measure.sh가 base와 비교해 계산한다.
//  base          Kinetica 없음. Compose 글자 하나
//  ui            kinetica-ui를 넣고 KineticaTheme과 KButton만 씀
//  ui10          kinetica-ui 대표 컴포넌트 10개
//  board 등      ui10에 그 모듈 하나를 더하고 대표 진입점을 씀
//  all           ui10 + board + player + editor
val flavorsWithKit = listOf("ui10", "board", "player", "editor", "notifications", "all")

android {
    namespace = "com.example.size"
    compileSdk = libs.versions.compileSdk.get().toInt()
    defaultConfig {
        applicationId = "com.example.size"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
    }
    flavorDimensions += "kit"
    productFlavors {
        listOf("base", "ui", "ui10", "board", "player", "editor", "notifications", "all").forEach { create(it) { dimension = "kit" } }
    }
    sourceSets {
        flavorsWithKit.forEach { named(it) { kotlin.srcDir("src/kit/kotlin") } }
        listOf("player", "editor", "all").forEach { named(it) { kotlin.srcDir("src/scene/kotlin") } }
    }
    buildTypes {
        release {
            optimization { enable = true }
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    // -Psize.locales=en,ko 처럼 주면 그 언어 리소스만 남긴다. 주지 않으면 라이브러리의 모든 언어가 들어간다.
    providers.gradleProperty("size.locales").orNull?.let { locales ->
        androidResources { localeFilters += locales.split(",").map { it.trim() } }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}

val kineticaVersion: String = providers.gradleProperty("KINETICA_VERSION").get()
fun kinetica(module: String) = "com.naurylab:kinetica-$module:$kineticaVersion"

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.foundation)

    listOf("ui", "ui10", "board", "player", "editor", "notifications", "all").forEach { "${it}Implementation"(kinetica("ui")) }
    "boardImplementation"(kinetica("board-compose"))
    "playerImplementation"(kinetica("player-compose"))
    "editorImplementation"(kinetica("editor-compose"))
    "notificationsImplementation"(kinetica("ui-notifications"))
    "allImplementation"(kinetica("board-compose"))
    "allImplementation"(kinetica("player-compose"))
    "allImplementation"(kinetica("editor-compose"))
}

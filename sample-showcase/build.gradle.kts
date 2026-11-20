plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kinetica.quality)
    alias(libs.plugins.androidx.baselineprofile)
}

android {
    namespace = "com.naury.kinetica.showcase"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.naury.kinetica.showcase"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        // 샘플 앱은 SDK와 같은 버전으로 배포한다.
        versionName = providers.gradleProperty("KINETICA_VERSION").get()
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
            // R8을 거친 결과를 별도 키 없이 설치해 확인할 수 있도록 debug 서명을 사용한다.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
    testOptions.unitTests {
        isIncludeAndroidResources = true
        all {
            // Robolectric은 JDK 내부 API로 FileDescriptor를 다루는데, JDK 17+는 이를 기본으로 export하지 않는다.
            it.jvmArgs("--add-exports=java.base/jdk.internal.access=ALL-UNNAMED", "--enable-native-access=ALL-UNNAMED")
        }
    }
}

dependencies {
    // 한 앱에서 SDK 전체를 보여 준다: 글래스 UI, 움직임 효과, 보드, 서버 화면, 편집기.
    implementation(project(":kinetica-ui"))
    implementation(project(":kinetica-ui-notifications"))
    implementation(project(":kinetica-board-compose"))
    implementation(project(":kinetica-presets"))
    implementation(project(":kinetica-player-compose"))
    implementation(project(":kinetica-editor-compose"))
    implementation(project(":kinetica-export-android"))

    // 사이드로드 설치(adb, APK 내려받기)에서도 Baseline Profile이 적용되게 한다. Play 설치는 클라우드 프로파일을 쓴다.
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":baselineprofile"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)

    testImplementation(libs.junit4)
    testImplementation(libs.truth)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    // 앱 모듈의 Robolectric 테스트는 테스트용 빈 액티비티가 debug 매니페스트에 있어야 띄울 수 있다.
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// 프로파일 생성용 nonMinifiedRelease는 release를 본떠 플러그인이 만든다. 플러그인은 옛 isMinifyEnabled만 끄고
// AGP 9의 optimization.enable은 그대로 두어, 그대로면 이름이 난독화된 규칙이 나온다. 플러그인 뒤에 돌도록 여기서 끈다.
androidComponents {
    finalizeDsl { android ->
        android.buildTypes.findByName("nonMinifiedRelease")?.optimization { enable = false }
    }
}

// 앱 프로파일은 src/main/generated/baselineProfiles에 둔다. 라이브러리 몫은 루트 splitBaselineProfiles가 나눠 담는다.
baselineProfile {
    mergeIntoMain = true
    // 생성은 기기가 필요해 빌드할 때 자동으로 돌리지 않는다. 갱신 명령은 docs/evaluation.md.
    automaticGenerationDuringBuild = false
}

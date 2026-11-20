plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.androidx.baselineprofile)
    alias(libs.plugins.kinetica.quality)
}

// 배포하지 않는 측정 모듈. sample-showcase를 기기에서 움직여 Baseline Profile을 만들고(BaselineProfileGenerator),
// 같은 시나리오로 시작 시간과 프레임 시간을 잰다(StartupBenchmark, InteractionBenchmark).
// 모든 테스트가 기기를 요구하므로 check에는 들어가지 않는다. 실행 명령은 docs/evaluation.md.
android {
    namespace = "com.naury.kinetica.baselineprofile"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        // 프로파일 생성은 API 28 이상, 루트 없는 기기는 API 33 이상에서 된다. 측정 대상 앱의 minSdk와는 따로 둔다.
        minSdk = 28
        targetSdk = libs.versions.targetSdk.get().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // 에뮬레이터 수치는 참고용이다. 실기기에서 잴 때도 이 인자는 경고를 오류로 바꾸지 않을 뿐 결과에는 영향이 없다.
        testInstrumentationRunnerArguments["androidx.benchmark.suppressErrors"] = "EMULATOR,LOW-BATTERY,DEBUGGABLE"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    targetProjectPath = ":sample-showcase"
}

baselineProfile {
    // Gradle Managed Device 대신 연결된 기기(ANDROID_SERIAL로 고른 에뮬레이터나 실기기)를 쓴다.
    useConnectedDevices = true
}

dependencies {
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.test.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
}

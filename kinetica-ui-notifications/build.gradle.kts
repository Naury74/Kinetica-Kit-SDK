plugins {
    alias(libs.plugins.kinetica.android.library)
    alias(libs.plugins.kinetica.android.compose)
}

android {
    namespace = "com.naury.kinetica.ui.notifications"
}

dependencies {
    // 효과와 sync가 KLiveActivityState와 KLiveActivity를 받는다.
    api(project(":kinetica-ui"))
    implementation(libs.kotlinx.coroutines.android)
    // 라이브 활동을 시스템 알림(Android 16 ProgressStyle과 Live Update 포함)으로 내보낸다.
    implementation(libs.androidx.core.ktx)

    testImplementation(libs.robolectric)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.compose.ui.test.manifest)
}

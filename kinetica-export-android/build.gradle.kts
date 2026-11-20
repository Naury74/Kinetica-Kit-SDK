plugins {
    alias(libs.plugins.kinetica.android.library)
    alias(libs.plugins.kinetica.android.compose)
}

android {
    namespace = "com.naury.kinetica.export"
}

dependencies {
    api(project(":kinetica-render-compose"))
    implementation(project(":kinetica-motion"))
    implementation(libs.kotlinx.coroutines.android)
    // 공개 생성자가 CoroutineDispatcher를 받는다. Compose 런타임을 거쳐서도 오지만 직접 적어 둔다.
    api(libs.kotlinx.coroutines.core)

    testImplementation(testFixtures(project(":kinetica-core")))
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
}

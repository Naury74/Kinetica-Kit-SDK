plugins {
    alias(libs.plugins.kinetica.android.library)
    alias(libs.plugins.kinetica.android.compose)
}

android {
    namespace = "com.naury.kinetica.render"
}

dependencies {
    api(project(":kinetica-core"))
    api(libs.androidx.compose.ui)
    // ContentTransitions가 ContentTransform을 공개 API로 돌려준다.
    api(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.kotlinx.coroutines.android)
    // 공개 생성자가 CoroutineDispatcher를 받는다. Compose 런타임을 거쳐서도 오지만 직접 적어 둔다.
    api(libs.kotlinx.coroutines.core)
    // API 26·27에서 사진의 EXIF 회전을 읽는다(28부터는 ImageDecoder가 반영한다).
    implementation(libs.androidx.exifinterface)

    testImplementation(testFixtures(project(":kinetica-core")))
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(libs.kotlinx.coroutines.test)
    // XML 호스트 구성(목록, 페이저, Fragment, CoordinatorLayout)에 넣었을 때의 동작을 시험한다.
    testImplementation(libs.androidx.recyclerview)
}

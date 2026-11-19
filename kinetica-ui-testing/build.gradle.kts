plugins {
    alias(libs.plugins.kinetica.android.library)
    alias(libs.plugins.kinetica.android.compose)
}

android {
    namespace = "com.naury.kinetica.ui.testing"
}

dependencies {
    api(project(":kinetica-ui"))
    // 도우미가 SemanticsMatcher와 SemanticsNodeInteraction을 받고 돌려준다.
    api(libs.androidx.compose.ui.test)
    // ComposeTestRule 확장(시계 멈추고 넘기기, 테마를 씌운 setContent)을 쓰므로 JUnit4 규칙도 함께 내보낸다.
    api(libs.androidx.compose.ui.test.junit4)

    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(libs.androidx.compose.material3)
}

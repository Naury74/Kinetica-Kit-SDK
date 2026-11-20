import java.util.concurrent.Callable

plugins {
    alias(libs.plugins.kinetica.android.library)
    alias(libs.plugins.kinetica.android.compose)
}

android {
    namespace = "com.naury.kinetica.ui"
    defaultConfig {
        consumerProguardFiles("consumer-rules.pro")
    }
}

dependencies {
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.animation)
    implementation(libs.kotlinx.coroutines.android)
    // 팝업·시트를 뒤로 가기로 닫는다.
    implementation(libs.androidx.activity.compose)
    // 폴더블 힌지 위치를 읽어 목록-상세 두 칸 경계를 맞춘다.
    implementation(libs.androidx.window)
    // KineticaColors.from(colorScheme)와 SurfaceStyles.material(colorScheme)만 Material 3 타입을 받는다.
    // 키트가 Material 3를 끌어오지 않도록 컴파일할 때만 보고, 부르는 호스트가 직접 의존한다.
    compileOnly(libs.androidx.compose.material3)
    // Android Studio 미리보기(src/debug). 배포하는 release AAR에는 들어가지 않는다.
    debugImplementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.compose.ui.test.manifest)
    // 호스트 앱처럼 Material 3 컴포넌트에 효과를 붙여 시험한다.
    testImplementation(libs.androidx.compose.material3)
    // XML 호스트 구성(목록, 페이저, Fragment, CoordinatorLayout)에 넣었을 때의 동작을 시험한다.
    testImplementation(libs.androidx.recyclerview)
    testImplementation(libs.androidx.viewpager2)
    testImplementation(libs.androidx.fragment.ktx)
    // 폴더블 힌지를 테스트에서 주입한다.
    testImplementation(libs.androidx.window.testing)
    // 공개 API 이름과 시간 단위 규칙 검사(ApiRulesTest)가 컴파일된 클래스의 Kotlin 메타데이터에서 파라미터 이름과 타입을 읽는다.
    testImplementation(libs.kotlin.metadata.jvm)
}

// lint의 NotificationPermission은 라이브러리 바이트코드에서 알림을 올리는 호출을 찾으면, 그 기능을 쓰지 않는 앱에도
// POST_NOTIFICATIONS 선언을 요구한다. 그래서 알림 코드는 kinetica-ui-notifications에만 두고 여기서는 막는다.
tasks.register("verifyNoNotificationPosting") {
    group = "verification"
    description = "kinetica-ui release 클래스가 NotificationManager나 NotificationManagerCompat을 쓰지 않는지 확인한다."
    val releaseClasses = files(Callable { tasks.getByName("compileReleaseKotlin") })
    inputs.files(releaseClasses)
    doLast {
        val banned = listOf("android/app/NotificationManager", "androidx/core/app/NotificationManagerCompat")
        val found = releaseClasses.asFileTree.matching { include("**/*.class") }.files.filter { file ->
            val text = file.readBytes().toString(Charsets.ISO_8859_1)
            banned.any { it in text }
        }
        check(found.isEmpty()) {
            "kinetica-ui가 시스템 알림 API를 씁니다. 알림 코드는 kinetica-ui-notifications로 옮기세요: ${found.map { it.name }}"
        }
    }
}
tasks.named("check") { dependsOn("verifyNoNotificationPosting") }

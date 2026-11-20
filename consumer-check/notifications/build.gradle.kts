import java.util.Properties

// 알림 모듈만 더한 호스트 앱. 앱 매니페스트에는 권한을 적지 않고, kinetica-ui-notifications 매니페스트의
// POST_NOTIFICATIONS와 POST_PROMOTED_NOTIFICATIONS가 병합 결과에 들어오는지 본다. 의존성은 BOM으로 버전을 한 번만 적는다.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.notifications"
    compileSdk = libs.versions.compileSdk.get().toInt()
    defaultConfig {
        applicationId = "com.example.notifications"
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
    lint {
        // 권한이 모듈 매니페스트에서 합쳐지므로 앱이 따로 선언하지 않아도 이 검사를 통과해야 한다.
        fatal += "NotificationPermission"
    }
}

val kineticaVersion: String = providers.gradleProperty("KINETICA_VERSION").orNull
    ?: Properties().apply { rootDir.resolve("../gradle.properties").inputStream().use { load(it) } }.getProperty("KINETICA_VERSION")

dependencies {
    implementation(platform("com.naurylab:kinetica-bom:$kineticaVersion"))
    implementation("com.naurylab:kinetica-ui-notifications")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
}

/** 병합한 release 매니페스트에 알림 권한이 들어왔는지 확인한다. */
abstract class VerifyMergedPermissions : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

    @get:Input
    abstract val required: ListProperty<String>

    @TaskAction
    fun verify() {
        val text = manifest.get().asFile.readText()
        val missing = required.get().filter { "\"$it\"" !in text }
        check(missing.isEmpty()) { "병합한 매니페스트에 권한이 없습니다: $missing" }
        logger.lifecycle("병합한 매니페스트의 알림 권한 확인: ${required.get()}")
    }
}

androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        val verify = tasks.register<VerifyMergedPermissions>("verify${variant.name.replaceFirstChar { it.uppercase() }}NotificationPermissions") {
            manifest.set(variant.artifacts.get(com.android.build.api.artifact.SingleArtifact.MERGED_MANIFEST))
            required.set(listOf("android.permission.POST_NOTIFICATIONS", "android.permission.POST_PROMOTED_NOTIFICATIONS"))
        }
        tasks.named { it == "assembleRelease" }.configureEach { dependsOn(verify) }
    }
}

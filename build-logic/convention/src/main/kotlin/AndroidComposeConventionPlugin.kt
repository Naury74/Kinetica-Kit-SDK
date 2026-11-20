import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType

class AndroidComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
            extensions.getByType<CommonExtension>().buildFeatures.compose = true

            // BOM은 이 모듈을 빌드하고 시험할 때만 쓴다. api나 implementation에 넣으면 배포 메타데이터에 실려
            // 호스트 앱의 Compose까지 BOM 버전으로 끌어올린다. 배포되는 의존성에는 카탈로그에 적은 최소 버전만 남는다
            // (docs/compatibility.md). -Pkinetica.composeBom=<BOM 버전>을 주면 그 BOM으로 빌드해 하한을 확인할 수 있다.
            val bomVersion = providers.gradleProperty("kinetica.composeBom").orNull
            val bom = libs.library("androidx-compose-bom").get().module.toString() +
                ":" + (bomVersion ?: libs.version("androidxComposeBom"))
            // 하한 확인 빌드에서는 lifecycle 같은 다른 AndroidX가 끌어올린 Compose도 그 BOM 버전으로 내려야 하므로 BOM을 강제한다.
            val platform = if (bomVersion != null) dependencies.enforcedPlatform(bom) else dependencies.platform(bom)
            // AGP가 클래스패스의 extendsFrom을 다시 정하므로 해석할 때 의존성을 더한다.
            // 본 변형의 런타임 클래스패스(releaseRuntimeClasspath 등)는 AGP가 배포용 런타임 변형의 부모로 쓰므로 빼고,
            // 컴파일 클래스패스와 테스트 런타임 클래스패스에만 넣는다.
            configurations.configureEach {
                val testRuntime = name.endsWith("RuntimeClasspath") && name.contains("Test")
                if (name.endsWith("CompileClasspath") || testRuntime) {
                    withDependencies { add(platform) }
                }
            }
        }
    }
}

plugins {
    `kotlin-dsl`
}

dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.compose.compiler.gradle.plugin)
    // Android 모듈 공개 API dump(ADR-0005). 검사기는 ASM과 Kotlin 메타데이터 읽기를 런타임에 함께 받아야 한다.
    implementation(libs.binary.compatibility.validator)
    implementation(libs.kotlin.metadata.jvm)
    implementation(libs.asm.tree)
}

gradlePlugin {
    plugins {
        register("jvmLibrary") {
            id = "kinetica.jvm.library"
            implementationClass = "JvmLibraryConventionPlugin"
        }
        register("androidLibrary") {
            id = "kinetica.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
        register("quality") {
            id = "kinetica.quality"
            implementationClass = "QualityConventionPlugin"
        }
        register("androidCompose") {
            id = "kinetica.android.compose"
            implementationClass = "AndroidComposeConventionPlugin"
        }
    }
}

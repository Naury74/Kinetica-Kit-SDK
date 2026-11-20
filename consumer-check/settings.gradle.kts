// 배포된 artifact만 쓰는 독립 소비자 빌드(docs 16·20 Journey C). 이 저장소의 모듈을 project로 참조하지 않는다.
// 실행: ./gradlew publishToMavenLocal && ./gradlew -p consumer-check :app:assembleRelease
// 최소 지원 조합(-Pkinetica.floor=true): 루트 카탈로그의 도구와 Compose 버전을 docs/compatibility.md의 하한으로 바꾸고
// :floor 앱만 빌드한다. ./gradlew -p consumer-check :floor:assembleRelease -Pkinetica.floor=true
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
val floor = providers.gradleProperty("kinetica.floor").orNull == "true"
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenLocal {
            content { includeGroup("com.naurylab") }
        }
        google()
        mavenCentral()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
            if (floor) {
                version("androidGradlePlugin", "9.0.0")
                version("kotlin", "2.2.10")
                version("androidxComposeBom", "2025.12.00")
                version("compileSdk", "36")
                version("targetSdk", "36")
            }
        }
    }
}

rootProject.name = "kinetica-consumer-check"
include(if (floor) ":floor" else ":app")

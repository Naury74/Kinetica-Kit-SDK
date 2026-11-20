// 앱 크기 측정 빌드. consumer-check처럼 배포된 artifact(mavenLocal)만 쓰고 이 저장소의 모듈을 project로 참조하지 않는다.
// 실행과 결과 읽는 법은 measure.sh와 docs/evaluation.md의 "앱 크기" 절.
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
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
        create("libs") { from(files("../gradle/libs.versions.toml")) }
    }
}

rootProject.name = "kinetica-size-check"
include(":app")

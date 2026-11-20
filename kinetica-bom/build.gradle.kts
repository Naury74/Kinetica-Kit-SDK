// Kinetica 모듈 전체의 버전을 한 곳에 적는 BOM. 모듈 목록 제약은 루트 build.gradle.kts가 sdkModules로 채운다.
// 호스트는 platform(...)으로 버전을 한 번만 적고, 각 모듈도 이 BOM을 api platform으로 품으므로
// 서로 다른 Kinetica 모듈 버전이 섞이면 Gradle이 모두 높은 쪽 버전으로 맞춘다.
plugins {
    `java-platform`
}

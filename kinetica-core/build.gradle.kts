plugins {
    alias(libs.plugins.kinetica.jvm.library)
    `java-test-fixtures`
}

dependencies {
    testFixturesImplementation(libs.junit4)
}

// test fixtures는 이 저장소의 테스트끼리만 나눠 쓴다. 배포물에 test-fixtures jar와 junit 선택 의존이 실리지 않게 뺀다.
val javaComponent = components["java"] as AdhocComponentWithVariants
listOf("testFixturesApiElements", "testFixturesRuntimeElements").forEach {
    javaComponent.withVariantsFromConfiguration(configurations[it]) { skip() }
}

import kotlinx.validation.api.dump
import kotlinx.validation.api.filterOutNonPublic
import kotlinx.validation.api.loadApiFromJvmClasses
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register
import java.io.File
import java.util.jar.JarFile
import java.util.zip.ZipFile

/** release AAR의 classes.jar에서 공개 API dump를 만든다. 형식은 JVM 모듈의 Kotlin 내장 ABI dump와 같다. */
@CacheableTask
abstract class AndroidAbiDumpTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val aar: RegularFileProperty

    @get:OutputFile
    abstract val dump: RegularFileProperty

    @TaskAction
    fun run() {
        val classes = File(temporaryDir, "classes.jar")
        ZipFile(aar.get().asFile).use { zip ->
            val entry = zip.getEntry("classes.jar") ?: throw GradleException("AAR에 classes.jar가 없습니다: ${aar.get().asFile}")
            zip.getInputStream(entry).use { input -> classes.outputStream().use { input.copyTo(it) } }
        }
        val text = JarFile(classes).use { jar ->
            // Compose 컴파일러가 만드는 람다 보관 클래스는 이름에 해시가 들어가 빌드마다 바뀌고, 호출자가 직접 쓰지 않는다.
            val generated = jar.entries().asSequence().map { it.name }
                .filter { it.endsWith(".class") && "/ComposableSingletons$" in it }
                .map { it.removeSuffix(".class").replace('/', '.') }.toList()
            jar.loadApiFromJvmClasses().filterOutNonPublic(nonPublicClasses = generated).dump(StringBuilder())
        }
        dump.get().asFile.writeText(text.toString())
    }
}

/** 새로 만든 dump가 저장소의 api/<모듈>.api와 다르면 실패한다. 없어진 줄은 바이너리 호환이 깨지는 변경이다. */
abstract class AndroidAbiCheckTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val actual: RegularFileProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val expected: RegularFileProperty

    @TaskAction
    fun run() {
        val expectedFile = expected.get().asFile
        if (!expectedFile.exists()) {
            throw GradleException("dump 파일이 없습니다: $expectedFile. ./gradlew updateKotlinAbi로 만들어 함께 커밋하세요.")
        }
        val want = expectedFile.readLines()
        val got = actual.get().asFile.readLines()
        if (want == got) return
        // DeprecationLevel.HIDDEN 오버로드는 synthetic이 붙을 뿐 컴파일된 호출자는 그대로 부를 수 있으므로 없어진 것으로 치지 않는다.
        val kept = got.mapTo(HashSet()) { it.withoutSynthetic() }
        val removed = want.filter { it.isNotBlank() && it.withoutSynthetic() !in kept }
        val added = got.filter { it.isNotBlank() && it !in want.toSet() }
        val report = buildString {
            appendLine("공개 API가 저장된 dump(${expectedFile.name})와 다릅니다.")
            if (removed.isNotEmpty()) {
                appendLine("없어진 선언 ${removed.size}개(바이너리 호환이 깨집니다. 숨긴 오버로드로 남기세요):")
                removed.take(REPORT_LIMIT).forEach { appendLine("  - ${it.trim()}") }
            }
            if (added.isNotEmpty()) {
                appendLine("새 선언 ${added.size}개:")
                added.take(REPORT_LIMIT).forEach { appendLine("  + ${it.trim()}") }
            }
            append("의도한 변경이면 ./gradlew updateKotlinAbi로 dump를 갱신해 같은 커밋에 넣으세요.")
        }
        throw GradleException(report)
    }

    private fun String.withoutSynthetic() = replace(" synthetic ", " ")

    private companion object {
        const val REPORT_LIMIT = 40
    }
}

/**
 * AGP 9 내장 Kotlin에서는 Kotlin abiValidation이 동작하지 않아 Android 모듈은 같은 이름의 작업을 직접 등록한다.
 * `checkKotlinAbi`는 check에 걸리고, `updateKotlinAbi`는 api/<모듈>.api를 다시 쓴다.
 */
internal fun Project.configureAndroidAbi() {
    val expected = layout.projectDirectory.file("api/$name.api")
    val dump = tasks.register<AndroidAbiDumpTask>("dumpAndroidAbi") {
        aar.fileProvider(tasks.named("bundleReleaseAar").map { it.outputs.files.singleFile })
        this.dump.set(layout.buildDirectory.file("abi/$name.api"))
    }
    tasks.register<AndroidAbiCheckTask>("checkKotlinAbi") {
        group = "verification"
        description = "공개 API가 api/$name.api와 같은지 확인한다."
        actual.set(dump.flatMap { it.dump })
        this.expected.set(expected)
    }
    tasks.register("updateKotlinAbi") {
        group = "verification"
        description = "api/$name.api를 지금 공개 API로 갱신한다."
        val source = dump.flatMap { it.dump }
        val target = expected.asFile
        inputs.file(source)
        doLast { source.get().asFile.copyTo(target, overwrite = true) }
    }
}

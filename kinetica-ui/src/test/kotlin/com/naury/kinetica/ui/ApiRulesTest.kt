package com.naury.kinetica.ui

import com.google.common.truth.Truth.assertWithMessage
import java.io.File
import kotlin.metadata.KmClassifier
import kotlin.metadata.KmFunction
import kotlin.metadata.KmProperty
import kotlin.metadata.KmType
import kotlin.metadata.KmValueParameter
import kotlin.metadata.Visibility
import kotlin.metadata.jvm.KotlinClassMetadata
import kotlin.metadata.visibility
import org.junit.Test

/**
 * 공개 API가 이름과 시간 단위 규칙(docs/35 '이름 규칙', '시간 단위')을 지키는지 본다. 새로 생긴 선언이 규칙을 어기면 실패한다.
 *
 * - 이름: `api/kinetica-ui.api`에서 공개 클래스, 반환값 없는 컴포저블, `remember…` 함수, `Modifier` 확장을 읽는다.
 *   클래스와 컴포저블은 `K`, `remember` 함수는 `rememberK`, 수정자는 `k`로 시작해야 한다.
 * - 시간 단위: 컴파일된 클래스의 Kotlin 메타데이터에서 공개 파라미터와 속성 이름, 타입을 읽는다. 이름이 `…Ms`로 끝나면 안 되고,
 *   밀리초 이름(`…Millis`, `interval`, `delay`, `duration`, `period`, `timeout`으로 끝나는 것)은 `Int`이면 안 된다(`Long`을 쓴다).
 *
 * 1.0.0-alpha06까지 공개된 선언은 바이너리 호환 때문에 바꾸지 않으므로 `src/test/resources/api-rules/`의 허용 목록에 둔다.
 * 허용 목록에 있는데 더는 없는 선언도 실패로 알려 목록이 실제와 어긋나지 않게 한다.
 */
class ApiRulesTest {
    private val dump = File("api/kinetica-ui.api")

    @Test
    fun `새 공개 이름은 K와 k 규칙을 따른다`() {
        val found = namingViolations(dump.readLines())
        check(found, allowed("naming-exceptions.txt"), "이름 규칙(docs/35)")
    }

    @Test
    fun `새 공개 시간 값은 Millis 이름과 Long 타입을 쓴다`() {
        val classes = dump.readLines().mapNotNull { CLASS_LINE.find(it)?.groupValues?.get(1) }
        val found = classes.flatMapTo(sortedSetOf()) { unitViolations(it) }
        check(found, allowed("time-unit-exceptions.txt"), "시간 단위 규칙(docs/35)")
    }

    private fun check(found: Set<String>, allowed: Set<String>, rule: String) {
        assertWithMessage("$rule 을 어긴 새 공개 선언입니다. 이름이나 단위를 고치세요").that(found - allowed).isEmpty()
        assertWithMessage("허용 목록에 있지만 공개 API에 더는 없는 선언입니다. 목록에서 지우세요").that(allowed - found).isEmpty()
    }

    private fun allowed(name: String): Set<String> = File("src/test/resources/api-rules/$name").readLines()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .toSet()

    private fun namingViolations(lines: List<String>): Set<String> {
        val found = sortedSetOf<String>()
        var owner = ""
        for (line in lines) {
            CLASS_LINE.find(line)?.let { match ->
                owner = match.groupValues[1]
                classViolation(owner.substringAfterLast('/'))?.let(found::add)
            }
            val function = FUNCTION_LINE.find(line)
            if (owner.endsWith("Kt") && function != null) functionViolation(function)?.let(found::add)
        }
        return found
    }

    private fun classViolation(simple: String): String? {
        val skipped = '$' in simple || simple.endsWith("Kt") || LISTENER.matches(simple)
        return if (skipped || simple.startsWith("K")) null else "class $simple"
    }

    private fun functionViolation(function: MatchResult): String? {
        val name = function.groupValues[1].substringBefore('-')
        val params = function.groupValues[2]
        val returns = function.groupValues[3]
        return when {
            name.startsWith("remember") -> "remember $name".takeUnless { name.startsWith("rememberK") }
            params.startsWith(MODIFIER) && returns == MODIFIER -> "modifier $name".takeUnless { name.startsWith("k") }
            COMPOSER in params && returns == "V" -> "composable $name".takeUnless { name.startsWith("K") }
            else -> null
        }
    }

    private fun unitViolations(internalName: String): List<String> {
        val type = Class.forName(internalName.replace('/', '.'), false, javaClass.classLoader)
        val metadata = type.getAnnotation(Metadata::class.java) ?: return emptyList()
        val owner = internalName.substringAfterLast('/').replace('$', '.')
        return when (val read = KotlinClassMetadata.readLenient(metadata)) {
            // 중첩 클래스와 동반 객체는 dump에 따로 공개 클래스로 나오므로 여기서는 이 클래스의 선언만 본다.
            is KotlinClassMetadata.Class -> {
                val kmClass = read.kmClass
                val constructors = kmClass.constructors.filter { it.visibility.isPublic() }
                constructors.flatMap { ctor -> ctor.valueParameters.mapNotNull { check(owner, "<init>", it) } } +
                    kmClass.functions.flatMap { check(owner, it) } +
                    kmClass.properties.mapNotNull { check(owner, it) }
            }

            is KotlinClassMetadata.FileFacade ->
                read.kmPackage.functions.flatMap { check(owner, it) } + read.kmPackage.properties.mapNotNull { check(owner, it) }

            is KotlinClassMetadata.MultiFileClassPart ->
                read.kmPackage.functions.flatMap { check(owner, it) } + read.kmPackage.properties.mapNotNull { check(owner, it) }

            else -> emptyList()
        }
    }

    private fun check(owner: String, function: KmFunction): List<String> =
        if (function.visibility.isPublic()) function.valueParameters.mapNotNull { check(owner, function.name, it) } else emptyList()

    private fun check(owner: String, member: String, parameter: KmValueParameter): String? =
        violation(parameter.name, parameter.type)?.let { "$it $owner.$member(${parameter.name})" }

    private fun check(owner: String, property: KmProperty): String? =
        if (property.visibility.isPublic()) violation(property.name, property.returnType)?.let { "$it $owner.${property.name}" } else null

    private fun violation(name: String, type: KmType): String? = when {
        MS_SUFFIX.matches(name) -> "ms"
        MILLIS_NAME.matches(name) && (type.classifier as? KmClassifier.Class)?.name == "kotlin/Int" -> "int"
        else -> null
    }

    private fun Visibility.isPublic() = this == Visibility.PUBLIC || this == Visibility.PROTECTED

    private companion object {
        const val MODIFIER = "Landroidx/compose/ui/Modifier;"
        const val COMPOSER = "Landroidx/compose/runtime/Composer;"
        val CLASS_LINE = Regex("""^public .*?(?:class|interface) (com/naury/kinetica/ui/[\w/$]+)""")
        val FUNCTION_LINE = Regex("""^\tpublic static (?:final )?fun ([\w$-]+) \((.*)\)(\S+)$""")
        val LISTENER = Regex("""On\w+Listener""")
        val MS_SUFFIX = Regex("""\w*[a-z0-9]Ms""")
        val MILLIS_NAME = Regex("""(?i)\w*(millis|interval|delay|duration|period|timeout)""")
    }
}

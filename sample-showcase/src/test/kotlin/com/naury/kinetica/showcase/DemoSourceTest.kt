package com.naury.kinetica.showcase

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import java.io.File
import org.junit.Test

/** 데모 카드의 "코드 보기"가 여는 파일 이름이 실제 소스 파일과 같은지 본다. 파일 이름을 바꾸고 상수를 놓치면 깨진 링크가 된다. */
class DemoSourceTest {
    private val sources = File("src/main/kotlin/com/naury/kinetica/showcase")

    @Test
    fun `데모 카드를 쓰는 파일은 모두 자기 파일 이름을 DEMO_SOURCE로 둔다`() {
        val files = sources.listFiles { f -> f.extension == "kt" && f.name != "ShowcaseKit.kt" }.orEmpty()
        assertThat(files).isNotEmpty()
        val users = files.filter { CALL.containsMatchIn(it.readText()) }
        assertThat(users).isNotEmpty()
        users.forEach { file ->
            val declared = SOURCE.find(file.readText())?.groupValues?.get(1)
            assertWithMessage(file.name).that(declared).isEqualTo(file.name)
        }
    }

    @Test
    fun `복붙용 화면 파일은 Kinetica와 Compose 말고는 아무것도 가져오지 않는다`() {
        val starters = File(sources, "starter").listFiles { f -> f.extension == "kt" }.orEmpty()
        val names = starters.map { it.name }
        assertThat(names).containsAtLeast("LoginStarter.kt", "SettingsStarter.kt", "ListDetailStarter.kt", "CheckoutStarter.kt")
        starters.forEach { file ->
            val text = file.readText()
            assertWithMessage(file.name).that(text).contains("package com.naury.kinetica.showcase.starter")
            // 그 파일만 복사해도 빌드되어야 하므로 쇼케이스 코드, 리소스, 다른 시작 화면을 쓰지 않는다.
            IMPORT.findAll(text).map { it.groupValues[1] }.forEach { imported ->
                assertWithMessage("${file.name}: $imported").that(ALLOWED.any { imported.startsWith(it) }).isTrue()
            }
            assertWithMessage(file.name).that(text).doesNotContainMatch("""\bR\.""")
        }
    }

    private companion object {
        val CALL = Regex("""(?<![\w.])DemoCard\(""")
        val SOURCE = Regex("""private const val DEMO_SOURCE = "([^"]+)"""")
        val IMPORT = Regex("""^import (\S+)""", RegexOption.MULTILINE)
        val ALLOWED = listOf("androidx.compose.", "com.naury.kinetica.ui.", "kotlinx.coroutines.")
    }
}

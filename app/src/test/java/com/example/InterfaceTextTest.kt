package com.example

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** Chữ hiện trên màn hình không được dùng các từ bị cấm trong docs/spec/copy.md. */
class InterfaceTextTest {
    private val banned = listOf(
        "Liquid Glass", "kính lỏng", "pha lê", "quang học", "siêu", "cực", "tuyệt đối", "chuẩn Gboard", "chuẩn Laban",
        "thông minh", "chuyên sâu", "Pro", "hệ sinh thái", "lá chắn", "1 chạm", "trải nghiệm", "tối ưu"
    ).map { Regex("(?<![\\p{L}\\p{N}_])${Regex.escape(it)}(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) }
    private val symbols = Regex(" & |[•·✨]")
    private val literal = Regex("\"((?:\\\\.|[^\"\\\\])*)\"")
    private val vietnamese = Regex("[àáảãạăắằẳẵặâấầẩẫậđèéẻẽẹêếềểễệìíỉĩịòóỏõọôốồổỗộơớờởỡợùúủũụưứừửữựỳýỷỹỵ]", RegexOption.IGNORE_CASE)

    @Test
    fun interfaceStringsAvoidBannedWords() {
        val root = File("src/main/java/com/example")
        val found = listOf("ui", "ime", "data", "viewmodel", "voice", "ai").flatMap { folder ->
            File(root, folder).walk().filter { it.extension == "kt" }.flatMap { file ->
                file.readLines().asSequence().withIndex().flatMap { (index, line) ->
                    val code = line.trim()
                    if (code.startsWith("//") || code.startsWith("*") || code.startsWith("/*") || "Log." in code || "testTag" in code) {
                        emptySequence()
                    } else {
                        literal.findAll(code).map { it.groupValues[1] }
                            // Tên riêng của phông chữ được giữ nguyên.
                            .filter { it != "Be Vietnam Pro" }
                            // Mã nội bộ (khóa, tên trường) không có dấu cách hay dấu tiếng Việt.
                            .filter { it.contains(' ') || vietnamese.containsMatchIn(it) }
                            .filter { text -> banned.any { it.containsMatchIn(text) } || symbols.containsMatchIn(text) }
                            .map { "${file.name}:${index + 1}: $it" }
                    }
                }
            }.toList()
        } + File("src/main/res/values/strings.xml").takeIf { it.exists() }?.let { xml ->
            val stringTag = Regex("<string\\s+name=\"[^\"]+\">([^<]+)</string>")
            xml.readLines().withIndex().flatMap { (index, line) ->
                stringTag.findAll(line).map { it.groupValues[1] }
                    .filter { text -> banned.any { it.containsMatchIn(text) } || symbols.containsMatchIn(text) }
                    .map { "strings.xml:${index + 1}: $it" }
                    .toList()
            }
        }.orEmpty()
        assertTrue("Chữ cần sửa theo copy.md:\n" + found.joinToString("\n"), found.isEmpty())
    }
}

package com.equipo.ecoquiz.core.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class StringsI18nParityTest {

    private fun resolveResFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("app", relativePath)
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Could not locate $relativePath from working dir ${File(".").absolutePath}")
    }

    private fun parseStringResources(file: File): Map<String, String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string")
        val result = LinkedHashMap<String, String>()
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as Element
            val name = el.getAttribute("name").trim()
            assertTrue("Empty string name in ${file.path}", name.isNotEmpty())
            assertTrue("Duplicate string key '$name' in ${file.path}", !result.containsKey(name))
            val value = el.textContent.orEmpty().trim()
            assertTrue("Blank translation for '$name' in ${file.path}", value.isNotEmpty())
            result[name] = value
        }
        return result
    }

    private fun extractPlaceholders(value: String): List<String> =
        Regex("""%\d+\$[sdf]""").findAll(value).map { it.value }.sorted().toList()

    @Test
    fun `spanish and english string resources have identical keys and format placeholders`() {
        val esStrings = parseStringResources(resolveResFile("src/main/res/values/strings.xml"))
        val enStrings = parseStringResources(resolveResFile("src/main/res/values-en/strings.xml"))

        val missingInEn = esStrings.keys - enStrings.keys
        val missingInEs = enStrings.keys - esStrings.keys
        assertEquals("Keys missing in values-en/strings.xml: $missingInEn", emptySet<String>(), missingInEn)
        assertEquals("Keys missing in values/strings.xml: $missingInEs", emptySet<String>(), missingInEs)

        for ((key, esValue) in esStrings) {
            val enValue = enStrings.getValue(key)
            assertEquals(
                "Format placeholder mismatch for key '$key'",
                extractPlaceholders(esValue),
                extractPlaceholders(enValue)
            )
        }
    }
}

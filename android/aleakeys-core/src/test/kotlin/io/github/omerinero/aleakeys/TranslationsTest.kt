package io.github.omerinero.aleakeys

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class TranslationsTest {
    private val folders = File("src/main/res").listFiles { file -> file.name.startsWith("values") }!!.associateBy { it.name }

    @Test
    fun everyLanguageHasEveryString() {
        val languages = listOf(
            "ca", "es", "fr", "de", "it", "pt", "nl", "pl", "tr", "ru", "uk", "ar", "hi", "ja", "ko", "b+zh+Hans",
        )
        assertEquals(languages.map { "values-$it" }.toSet() + "values", folders.keys)
        val source = strings("values")
        assertEquals(14, source.size)
        for (folder in folders.keys) {
            val translation = strings(folder)
            assertEquals(folder, source.keys, translation.keys)
            for ((name, text) in translation) {
                assertTrue("$folder $name", text.isNotBlank())
                assertEquals("$folder $name", placeholders(source.getValue(name)), placeholders(text))
            }
        }
    }

    private fun strings(folder: String): Map<String, String> {
        val file = File(folders.getValue(folder), "strings.xml")
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getElementsByTagName("string")
        return List(nodes.length) { nodes.item(it) }
            .associate { it.attributes.getNamedItem("name").nodeValue to it.textContent }
    }

    private fun placeholders(text: String) = Regex("%[^ ]*?[ds]").findAll(text).map { it.value }.sorted().toList()
}

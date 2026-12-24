package com.ls.entertainment.puzzleidol

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/** A translation that drops a key or a %1$d only shows up on a phone set to that language. */
class TranslationsTest {
    private class Entry(val translatable: Boolean, val plural: Boolean, val texts: Map<String, String>)

    private val res = File("src/main/res")
    private val placeholder = Regex("""%\d\$[ds]""")

    private fun placeholders(text: String) = placeholder.findAll(text).map { it.value }.toSet()

    private fun read(folder: String): Map<String, Entry> {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File(res, "$folder/strings.xml")).documentElement
        return (0 until root.childNodes.length).mapNotNull { root.childNodes.item(it) as? Element }
            .associate { element ->
                val plural = element.tagName == "plurals"
                val items = element.getElementsByTagName("item")
                val texts = if (plural) {
                    (0 until items.length).map { items.item(it) as Element }
                        .associate { it.getAttribute("quantity") to it.textContent }
                } else {
                    mapOf("other" to element.textContent)
                }
                element.getAttribute("name") to
                    Entry(element.getAttribute("translatable") != "false", plural, texts)
            }
    }

    @Test
    fun everyLanguage_hasEveryString_withTheSamePlaceholders() {
        val source = read("values").filterValues { it.translatable }
        val languages = res.list()!!.filter { it.startsWith("values-") && File(res, "$it/strings.xml").exists() }
        assertTrue("only ${languages.size} languages", languages.size >= 36)

        val problems = mutableListOf<String>()
        for (language in languages.sorted()) {
            val translated = read(language)
            (source.keys - translated.keys).takeIf { it.isNotEmpty() }
                ?.let { problems += "$language misses ${it.size}: ${it.take(3)}" }
            (translated.keys - source.keys).takeIf { it.isNotEmpty() }
                ?.let { problems += "$language has extra $it" }
            for ((name, entry) in translated) {
                val original = source[name] ?: continue
                if (entry.plural != original.plural) problems += "$language $name: string/plurals mismatch"
                val wanted = placeholders(original.texts.getValue("other"))
                for ((quantity, text) in entry.texts) {
                    val found = placeholders(text)
                    // "one coin" may be written without the digit; the general form may not.
                    val ok = if (quantity == "other") found == wanted else wanted.containsAll(found)
                    if (!ok) problems += "$language $name[$quantity]: $found, wants $wanted"
                    if (Regex("""(?<!\\)['"]""").containsMatchIn(text)) problems += "$language $name: unescaped quote"
                }
            }
        }
        assertEquals("", problems.joinToString("\n"))
    }
}

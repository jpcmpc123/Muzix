package com.maxrave.simpmusic.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StringResourcesFormattingTest {
    private fun findComposeResourcesDir(): File {
        val candidates =
            listOf(
                File("src/commonMain/composeResources"),
                File("composeApp/src/commonMain/composeResources"),
            )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("Could not locate composeResources directory from ${candidates.map { it.absolutePath }}")
    }

    @Test
    fun noStringsXmlContainsLiteralBackslashEscapedQuotes() {
        val resDir = findComposeResourcesDir()
        val xmlFiles =
            resDir
                .listFiles()
                ?.filter { it.isDirectory && it.name.startsWith("values") }
                ?.mapNotNull { File(it, "strings.xml").takeIf(File::isFile) }
                .orEmpty()
        assertTrue(xmlFiles.isNotEmpty(), "Expected at least one strings.xml in ${resDir.path}")

        for (file in xmlFiles) {
            val badLines =
                file
                    .readLines()
                    .withIndex()
                    .filter { (_, line) -> line.contains("\\\"") }
                    .map { (idx, line) -> "${file.parentFile.name}/strings.xml:${idx + 1}: $line" }
            assertTrue(
                badLines.isEmpty(),
                "Compose Resources renders \\\" literally; replace with plain \":\n${badLines.joinToString("\n")}",
            )
        }
    }

    @Test
    fun downloadConfirmBodyStringsIncludeTitlePlaceholder() {
        val resDir = findComposeResourcesDir()
        val locales = listOf("values", "values-pt")
        for (locale in locales) {
            val text = File(resDir, "$locale/strings.xml").readText()
            for (key in listOf("cancel_download_confirm_body", "remove_collection_download_confirm_body")) {
                val match = Regex("""<string name="$key">(.*?)</string>""").find(text)
                assertTrue(match != null, "Missing $key in $locale/strings.xml")
                val value = match.groupValues[1]
                assertTrue(value.contains("%1\$s"), "$key in $locale/strings.xml must include %1\$s, got: $value")
                assertFalse(value.contains("\\\""), "$key in $locale/strings.xml must not contain literal \\\"")
            }
        }
    }
}

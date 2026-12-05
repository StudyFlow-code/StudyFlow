package com.studyflow.app.architecture

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Executable architecture rules. They read the source files and fail the build if a layer
 * imports something it must not know about, so the layering cannot erode unnoticed.
 *
 *   ui  ->  domain  <-  data      (domain depends on neither ui nor data)
 *
 * Gradle runs unit tests with the module directory (app/) as the working directory.
 */
class ArchitectureRulesTest {

    private val sourceRoot = File("src/main/java/com/studyflow/app")

    private fun importsOf(layer: String): List<Pair<String, String>> {
        val dir = File(sourceRoot, layer)
        assertTrue("Layer directory not found: ${dir.absolutePath}", dir.isDirectory)
        val files = dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue("No Kotlin files found in layer '$layer'", files.isNotEmpty())
        return files.flatMap { file ->
            file.readLines()
                .map { it.trim() }
                .filter { it.startsWith("import ") }
                .map { file.name to it.removePrefix("import ") }
        }
    }

    private fun assertNoImports(layer: String, forbiddenPrefixes: List<String>) {
        val violations = importsOf(layer).filter { (_, import) ->
            forbiddenPrefixes.any { import.startsWith(it) }
        }
        assertTrue(
            "Layer '$layer' has forbidden imports: $violations",
            violations.isEmpty(),
        )
    }

    @Test
    fun domainLayerIsFreeOfAndroidAndComposeImports() {
        assertNoImports("domain", listOf("android.", "androidx."))
    }

    @Test
    fun domainLayerDoesNotDependOnDataOrUi() {
        assertNoImports("domain", listOf("com.studyflow.app.data", "com.studyflow.app.ui"))
    }

    @Test
    fun dataLayerDoesNotDependOnUi() {
        assertNoImports("data", listOf("com.studyflow.app.ui", "androidx.compose"))
    }

    /**
     * Free and Plus users get identical visual quality, so the design system must not know about
     * plans at all. This guards the theme (and, once it exists, the shared components folder).
     */
    @Test
    fun designSystemKnowsNothingAboutPlansOrTiers() {
        val forbidden = Regex("""\b(plus|premium|tier|subscription|entitlement|billing|paywall|isPro)\b""", RegexOption.IGNORE_CASE)
        val dirs = listOf("ui/theme", "ui/components").map { File(sourceRoot, it) }.filter { it.isDirectory }
        assertTrue("Design-system directories not found", dirs.isNotEmpty())
        val violations = dirs.flatMap { dir ->
            dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.flatMap { file ->
                file.readLines().withIndex()
                    .filter { forbidden.containsMatchIn(it.value) }
                    .map { "${file.name}:${it.index + 1}" }
            }.toList()
        }
        assertTrue("Design system references plans or tiers: $violations", violations.isEmpty())
    }
}

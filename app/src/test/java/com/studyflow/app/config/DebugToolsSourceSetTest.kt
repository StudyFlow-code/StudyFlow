package com.studyflow.app.config

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** Keeps debug-only UI out of the main (shared) and release source sets. CI also inspects the built APKs. */
class DebugToolsSourceSetTest {

    private val marker = "DEBUG language"

    @Test
    fun theDebugPanelLivesOnlyInTheDebugSourceSet() {
        val debug = File("src/debug/java/com/studyflow/app/ui/debug/DebugLanguagePanel.kt")
        assertTrue("Debug panel missing", debug.isFile && debug.readText().contains(marker))
    }

    @Test
    fun mainAndReleaseSourcesContainNoDebugPanel() {
        listOf("src/main", "src/release").map(::File).filter { it.isDirectory }.forEach { root ->
            val offenders = root.walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .filter { it.readText().contains(marker) || it.name == "DebugLanguagePanel.kt" }
                .map { it.path }
                .toList()
            assertTrue("Debug UI found in ${root.path}: $offenders", offenders.isEmpty())
        }
    }

    @Test
    fun releaseProvidesAnEmptyOverlayWithTheSameSignatureAsDebug() {
        val release = File("src/release/java/com/studyflow/app/ui/debug/DebugOverlay.kt")
        assertTrue("Release overlay stub missing", release.isFile)
        val text = release.readText()
        assertTrue(text.contains("fun DebugOverlay("))
        assertTrue(text.contains(") = Unit"))
    }
}

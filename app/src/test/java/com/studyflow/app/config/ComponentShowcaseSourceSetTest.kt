package com.studyflow.app.config

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Keeps the debug component showcase out of the main (shared) and release source sets. CI also inspects the APKs. */
class ComponentShowcaseSourceSetTest {

    private val markers = listOf("DEBUG component showcase", "ComponentShowcase", "ShowcaseCopy", "ShowcaseSpecimens", "MotionDemo", "DEBUG motion demonstration")

    @Test
    fun theShowcaseLivesInTheDebugSourceSet() {
        val dir = File("src/debug/java/com/studyflow/app/ui/debug/showcase")
        listOf("ComponentShowcase.kt", "ShowcaseSpecimens.kt", "ShowcaseCopy.kt", "MotionDemo.kt").forEach {
            assertTrue("$it missing from the debug source set", File(dir, it).isFile)
        }
        assertTrue(File(dir, "ComponentShowcase.kt").readText().contains("DEBUG component showcase"))
        assertTrue(File(dir, "MotionDemo.kt").readText().contains("DEBUG motion demonstration"))
    }

    @Test
    fun mainAndReleaseSourcesContainNoShowcase() {
        listOf("src/main", "src/release").map(::File).filter { it.isDirectory }.forEach { root ->
            val offenders = root.walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .filter { file -> markers.any { file.readText().contains(it) } }
                .map { it.path }
                .toList()
            assertTrue("Showcase code found in ${root.path}: $offenders", offenders.isEmpty())
        }
        assertFalse("No showcase package may exist outside debug", File("src/main/java/com/studyflow/app/ui/debug").exists())
    }

    @Test
    fun theReleaseOverlayStaysAnEmptyStub() {
        val text = File("src/release/java/com/studyflow/app/ui/debug/DebugOverlay.kt").readText()
        assertTrue(text.contains(") = Unit"))
        assertFalse(text.contains("Showcase"))
    }

    @Test
    fun noDebugOnlyAssetsAreShippedInMain() {
        val offenders = File("src/main").walkTopDown().filter { it.isFile && it.path.contains("showcase", ignoreCase = true) }.toList()
        assertTrue("Showcase assets in main: $offenders", offenders.isEmpty())
    }
}

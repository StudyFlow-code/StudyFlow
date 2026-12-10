package com.studyflow.app.ui.debug.showcase

import com.studyflow.app.domain.model.AppLanguage
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Keeps the Compose showcase and the Python preview simulator describing the same thing: every
 * (component, state) in `tools/showcase/manifest.json` has a specimen in `Specimens`, and the other way round
 * (67 pairs, 16 components, pinned). This checks names and states only; the Python tests (`tools/showcase/parity.py`)
 * additionally compare each specimen's parameters, read from the Kotlin source.
 * Pure JVM, no Compose runtime, no emulator. Lives in `testDebug` because the showcase is debug-only.
 */
class ComponentShowcaseParityTest {

    private val manifest = File("../tools/showcase/manifest.json").readText()

    private fun manifestPairs(): List<Pair<String, String>> {
        val components = manifest.substringAfter("\"components\"").substringBefore("\"placement\"")
        val block = Regex("\"name\"\\s*:\\s*\"(\\w+)\".*?\"states\"\\s*:\\s*\\[(.*?)]", RegexOption.DOT_MATCHES_ALL)
        return block.findAll(components).flatMap { m ->
            Regex("\"([^\"]+)\"").findAll(m.groupValues[2]).map { m.groupValues[1] to it.groupValues[1] }
        }.toList()
    }

    @Test
    fun manifestListsAllSixteenComponentsAndSixtySevenStates() {
        val pairs = manifestPairs()
        assertEquals(16, pairs.map { it.first }.distinct().size)
        assertEquals(67, pairs.size)
        assertEquals("a (component, state) is listed twice", pairs.size, pairs.toSet().size)
    }

    @Test
    fun theShowcaseHasExactlySixtySevenSpecimens() {
        assertEquals(67, Specimens.size)
        assertEquals(16, Specimens.map { it.component }.distinct().size)
    }

    @Test
    fun everyManifestStateHasASpecimenAndNothingIsExtra() {
        val expected = manifestPairs().sortedBy { "${it.first}/${it.second}" }
        val actual = Specimens.map { it.component to it.state }.sortedBy { "${it.first}/${it.second}" }
        assertTrue("manifest is empty", expected.isNotEmpty())
        assertEquals(expected, actual)
    }

    @Test
    fun specimenKeysAreUniqueAndSectionsAreKnown() {
        val keys = Specimens.map { "${it.component}/${it.state}" }
        assertEquals(keys.size, keys.toSet().size)
        val sections = ShowcaseSections.map { it.first }.toSet()
        assertTrue(Specimens.all { it.section in sections })
    }

    @Test
    fun everyLanguageHasTheSameCopyKeys() {
        val english = File("src/debug/java/com/studyflow/app/ui/debug/showcase/ShowcaseCopy.kt").readText()
        fun keys(map: String) = Regex("^\\s+\"(\\w+)\" to ", RegexOption.MULTILINE)
            .findAll(english.substringAfter("private val $map: Map").substringBefore("\n)\n")).map { it.groupValues[1] }.toSet()
        val en = keys("EN")
        assertTrue(en.isNotEmpty())
        assertEquals(en, keys("FR"))
        assertEquals(en, keys("AR"))
        AppLanguage.entries.forEach { language ->
            val copy = ShowcaseCopy.of(language)
            en.forEach { assertTrue("${language.languageTag}/$it is blank", copy[it].isNotBlank()) }
            assertEquals(8, copy.subjects.size)
        }
    }
}

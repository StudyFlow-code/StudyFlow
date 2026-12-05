package com.studyflow.app.config

import java.io.File
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the bundled fonts: exactly the two approved files, within the size budget, unmodified
 * (checked against the SHA-256 recorded in THIRD_PARTY_LICENSES.md), with their license texts shipped.
 * Gradle runs unit tests with the module directory (app/) as the working directory.
 */
class FontResourcesTest {

    private val fontDir = File("src/main/res/font")
    private val licenses = File("../THIRD_PARTY_LICENSES.md").readText()

    private fun sha256(file: File): String =
        MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }

    @Test
    fun onlyTheTwoApprovedFontFilesAreBundled() {
        val names = fontDir.listFiles().orEmpty().map { it.name }.sorted()
        assertEquals(listOf("manrope_variable.ttf", "vazirmatn_variable.ttf"), names)
        val strayFonts = File("src/main").walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in setOf("ttf", "otf", "woff", "woff2", "ttc") }
            .filter { it.parentFile.absolutePath != fontDir.absolutePath }
            .toList()
        assertTrue("Unexpected font files: $strayFonts", strayFonts.isEmpty())
    }

    @Test
    fun fontFilesAreRealTrueTypeFontsWithinTheSizeBudget() {
        var total = 0L
        fontDir.listFiles().orEmpty().forEach { file ->
            val header = file.readBytes().take(4)
            assertEquals("${file.name} is not a TrueType font", listOf<Byte>(0, 1, 0, 0), header)
            total += file.length()
        }
        // Budget agreed for Milestone 3: about 395 KB raw. Fail loudly before it quietly grows.
        assertTrue("Fonts total $total bytes", total <= 450_000)
    }

    @Test
    fun fontFilesMatchTheChecksumsRecordedInTheLicenseFile() {
        fontDir.listFiles().orEmpty().forEach { file ->
            assertTrue("SHA-256 of ${file.name} not recorded in THIRD_PARTY_LICENSES.md", licenses.contains(sha256(file)))
        }
    }

    @Test
    fun bothFontsAreListedWithTheirLicense() {
        listOf("Manrope", "Vazirmatn").forEach {
            assertTrue("$it missing from THIRD_PARTY_LICENSES.md", licenses.contains(it))
        }
        assertTrue(licenses.contains("SIL Open Font License"))
    }

    @Test
    fun licenseTextsShipInsideTheApp() {
        listOf("OFL-Manrope.txt", "OFL-Vazirmatn.txt").forEach { name ->
            val file = File("src/main/assets/licenses/$name")
            assertTrue("$name missing", file.isFile)
            assertTrue(file.readText().contains("SIL OPEN FONT LICENSE Version 1.1"))
            assertTrue(file.readText().contains("Copyright"))
        }
    }

    @Test
    fun noFontDeclaresAReservedFontNameThatWeWouldViolate() {
        // Both fonts are used unmodified; this also records that neither license reserves a name.
        listOf("OFL-Manrope.txt", "OFL-Vazirmatn.txt").forEach { name ->
            val firstLines = File("src/main/assets/licenses/$name").readLines().take(3).joinToString(" ")
            assertTrue("$name declares a reserved name: $firstLines", !firstLines.contains("with Reserved Font Name"))
        }
    }
}

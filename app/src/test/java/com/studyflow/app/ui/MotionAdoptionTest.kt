package com.studyflow.app.ui

import androidx.compose.ui.graphics.Color
import com.studyflow.app.ui.components.withHue
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Source-level checks that every motion in the app goes through the shared policy, and that the loading button
 * keeps its size. Compose UI measurement needs Robolectric or a device, neither of which this project uses, so
 * the button's layout is checked by structure here and still needs a look on a device.
 */
class MotionAdoptionTest {

    private val uiDir = File("src/main/java/com/studyflow/app/ui")
    private val uiFiles = uiDir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    private fun code(file: File): String = file.readLines().filterNot { it.trim().startsWith("*") || it.trim().startsWith("/") }.joinToString("\n")

    @Test
    fun noScreenOrComponentUsesAMaterialSpinnerOrItsOwnAnimationClock() {
        val forbidden = Regex("""CircularProgressIndicator|LinearProgressIndicator|animate\w*AsState|\bAnimatable\b|updateTransition|AnimatedVisibility|AnimatedContent|Crossfade""")
        val allowed = setOf("Motion.kt")
        val found = uiFiles.filter { it.name !in allowed && forbidden.containsMatchIn(code(it)) }.map { it.name }
        assertEquals(emptyList<String>(), found)
    }

    @Test
    fun theOnlyInfiniteTransitionIsTheLoadingDotsAndAsksThePolicy() {
        val loops = uiFiles.filter { code(it).contains("rememberInfiniteTransition") }
        assertEquals(listOf("Progress.kt"), loops.map { it.name })
        assertTrue(code(loops.single()).contains("allows(MotionKind.Loop)"))
    }

    @Test
    fun theHomeScreenLoadingStateUsesTheLoadingDots() {
        val text = File(uiDir, "home/HomeScreen.kt").readText()
        assertTrue(text.contains("StudyFlowLoadingIndicator"))
    }

    @Test
    fun theBackdropStaysStatic() {
        val text = code(File(uiDir, "components/Atmosphere.kt"))
        assertTrue(!Regex("""LocalMotionPolicy|motion\w*\(|rememberInfiniteTransition|animate""").containsMatchIn(text))
    }

    @Test
    fun theLoadingButtonAlwaysComposesItsLabelAndIconsSoItsSizeNeverChanges() {
        val text = code(File(uiDir, "components/Buttons.kt"))
        // Label and icons are plain calls, not inside a loading branch ...
        assertTrue(text.contains("\n            leadingContent?.invoke(this)\n"))
        assertTrue(text.contains("\n            trailingContent?.invoke(this)\n"))
        assertTrue("the label must not depend on loading", !Regex("""(if|when)\s*\(!?loading\)[^\n]*(Text|invoke)""").containsMatchIn(text))
        assertTrue("no icon may be removed while loading", !text.contains("!loading &&"))
        // ... and the dots are an overlay in the same Box, not one more Row child.
        val loadingBranches = Regex("""if \(loading\)""").findAll(text).count()
        assertEquals("exactly one loading branch: the overlay", 1, loadingBranches)
        assertTrue(text.indexOf("if (loading)") > text.indexOf("trailingContent?.invoke(this)"))
        assertTrue(text.contains("contentAlignment = Alignment.Center"))
    }

    @Test
    fun theSettingsSourceUnregistersEverythingItRegisters() {
        val text = File(uiDir, "theme/SystemMotionSettings.kt").readText()
        assertEquals(1, Regex("""(?<!un)registerContentObserver\(""").findAll(text).count())
        assertEquals(1, Regex("""unregisterContentObserver\(""").findAll(text).count())
        assertEquals(1, Regex("""ContextCompat\.registerReceiver\(""").findAll(text).count())
        assertEquals(1, Regex("""unregisterReceiver\(""").findAll(text).count())
        assertTrue("the policy is only watched while the app is visible", text.contains("collectAsStateWithLifecycle"))
    }

    @Test
    fun transparentIsAnimatedAsTheSameHueAtZeroOpacity() {
        val hue = Color(0.2f, 0.4f, 0.8f, 1f)
        val faded = Color.Transparent.withHue(hue)
        assertEquals(0f, faded.alpha, 0f)
        assertEquals(hue.red, faded.red, 0.001f)
        assertEquals(hue.blue, faded.blue, 0.001f)
        val tint = hue.copy(alpha = 0.14f)
        assertEquals(tint, tint.withHue(Color.Red))
    }
}

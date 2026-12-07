package com.studyflow.app.config

import com.studyflow.app.ui.theme.DarkStudyFlowColors
import com.studyflow.app.ui.theme.LightStudyFlowColors
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * Guards the launcher icon and logo vectors (Milestone 4): the adaptive icon is wired up, the symbol stays
 * inside Android's safe zone, colors come from the design tokens, and the files stay small.
 * These are file checks on the XML, not an Android runtime test. Gradle runs unit tests in app/.
 */
class LauncherIconResourcesTest {

    private val res = File("src/main/res")
    private val drawable = File(res, "drawable")

    private fun xml(file: File): Element {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = false }
        return factory.newDocumentBuilder().parse(file).documentElement
    }

    private fun vector(name: String) = xml(File(drawable, "$name.xml"))

    private fun Element.pathElements(): List<Element> {
        val list = getElementsByTagName("path")
        return (0 until list.length).map { list.item(it) as Element }
    }

    private fun Element.gradientColors(): List<String> {
        val items = getElementsByTagName("item")
        return (0 until items.length).map { (items.item(it) as Element).getAttribute("android:color").uppercase() }
    }

    private fun hex(argb: Int) = "#%06X".format(argb and 0xFFFFFF)

    private fun luminance(rgb: Int): Double {
        fun ch(v: Int): Double {
            val c = v / 255.0
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * ch(rgb shr 16 and 0xFF) + 0.7152 * ch(rgb shr 8 and 0xFF) + 0.0722 * ch(rgb and 0xFF)
    }

    private fun contrast(a: String, b: String): Double {
        val la = luminance(a.removePrefix("#").toInt(16))
        val lb = luminance(b.removePrefix("#").toInt(16))
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    /** Points along an absolute `M ... C ...` path (the only commands the generated symbol uses). */
    private fun samplePath(d: String): List<Pair<Double, Double>> {
        val points = mutableListOf<Pair<Double, Double>>()
        var current = 0.0 to 0.0
        Regex("([MCZ])([^MCZ]*)").findAll(d).forEach { m ->
            val nums = Regex("-?\\d+(?:\\.\\d+)?").findAll(m.groupValues[2]).map { it.value.toDouble() }.toList()
            when (m.groupValues[1]) {
                "M" -> { current = nums[0] to nums[1]; points += current }
                "C" -> nums.chunked(6).forEach { c ->
                    val (p0, p1, p2, p3) = listOf(current, c[0] to c[1], c[2] to c[3], c[4] to c[5])
                    for (i in 1..40) {
                        val t = i / 40.0
                        val u = 1 - t
                        points += (u.pow(3) * p0.first + 3 * u * u * t * p1.first + 3 * u * t * t * p2.first + t.pow(3) * p3.first) to
                            (u.pow(3) * p0.second + 3 * u * u * t * p1.second + 3 * u * t * t * p2.second + t.pow(3) * p3.second)
                    }
                    current = p3
                }
            }
        }
        return points
    }

    private val symbolFiles = listOf(
        "ic_launcher_background", "ic_launcher_foreground", "ic_launcher_monochrome",
        "logo_symbol_on_dark", "logo_symbol_on_light", "logo_primary_on_dark", "logo_primary_on_light",
    )

    @Test
    fun manifestPointsAtTheAdaptiveLauncherIcon() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("android:icon=\"@mipmap/ic_launcher\""))
        assertTrue(File(res, "mipmap-anydpi/ic_launcher.xml").exists())
    }

    @Test
    fun adaptiveIconHasBackgroundForegroundAndMonochromeLayers() {
        val icon = xml(File(res, "mipmap-anydpi/ic_launcher.xml"))
        assertEquals("adaptive-icon", icon.tagName)
        val layers = listOf("background", "foreground", "monochrome").associateWith { tag ->
            val nodes = icon.getElementsByTagName(tag)
            assertEquals("Expected exactly one <$tag>", 1, nodes.length)
            (nodes.item(0) as Element).getAttribute("android:drawable")
        }
        assertEquals("@drawable/ic_launcher_background", layers["background"])
        assertEquals("@drawable/ic_launcher_foreground", layers["foreground"])
        assertEquals("@drawable/ic_launcher_monochrome", layers["monochrome"])
        layers.values.forEach { ref ->
            assertTrue("$ref does not exist", File(drawable, ref.removePrefix("@drawable/") + ".xml").exists())
        }
    }

    @Test
    fun noBrandFileReferencesAMissingResource() {
        symbolFiles.forEach { name ->
            Regex("@(drawable|color|mipmap)/([a-z0-9_]+)").findAll(File(drawable, "$name.xml").readText()).forEach { ref ->
                val dir = if (ref.groupValues[1] == "mipmap") "mipmap-anydpi" else ref.groupValues[1]
                assertTrue("$name references missing ${ref.value}", File(res, "$dir/${ref.groupValues[2]}.xml").exists())
            }
        }
    }

    @Test
    fun thePhase0PlaceholderBackgroundColorIsGone() {
        assertFalse(File(res, "values/ic_launcher_background.xml").exists())
    }

    @Test
    fun backgroundFillsTheWholeCanvas() {
        val bg = vector("ic_launcher_background")
        assertEquals("108", bg.getAttribute("android:viewportWidth"))
        assertEquals("108", bg.getAttribute("android:viewportHeight"))
        assertEquals("M0,0H108V108H0Z", bg.pathElements().single().getAttribute("android:pathData"))
    }

    @Test
    fun foregroundAndMonochromeStayInsideTheSafeZone() {
        val safeRadius = 66.0 / 2
        listOf("ic_launcher_foreground", "ic_launcher_monochrome").forEach { name ->
            val paths = vector(name).pathElements()
            assertEquals("$name should draw the stroke and the node", 2, paths.size)
            paths.forEach { p ->
                // The stroke extends half its width beyond the centerline.
                val half = p.getAttribute("android:strokeWidth").takeIf { it.isNotEmpty() }?.toDouble()?.div(2) ?: 0.0
                val points = samplePath(p.getAttribute("android:pathData"))
                val farthest = points.maxOf { hypot(it.first - 54.0, it.second - 54.0) } + half
                assertTrue("$name reaches ${"%.2f".format(farthest)} dp from the center (limit $safeRadius)", farthest <= safeRadius)
            }
            // The symbol must also be big enough to be the icon (not a tiny mark in a big field).
            val all = paths.flatMap { samplePath(it.getAttribute("android:pathData")) }
            val height = all.maxOf { it.second } - all.minOf { it.second }
            assertTrue("$name symbol is only $height dp tall", height >= 50.0)
        }
    }

    @Test
    fun monochromeLayerHasTheSameShapeAsTheForegroundAndOneFlatColor() {
        val fg = vector("ic_launcher_foreground").pathElements().map { it.getAttribute("android:pathData") }
        val mono = vector("ic_launcher_monochrome")
        assertEquals(fg, mono.pathElements().map { it.getAttribute("android:pathData") })
        val text = File(drawable, "ic_launcher_monochrome.xml").readText()
        assertFalse("monochrome must not use gradients", text.contains("<gradient") || text.contains("aapt:attr name"))
        Regex("#[0-9A-Fa-f]{6,8}").findAll(text).forEach { assertEquals("#000000", it.value.lowercase()) }
    }

    @Test
    fun launcherColorsMatchTheDesignTokens() {
        val dark = DarkStudyFlowColors
        val tokens = listOf(dark.brandGradientStart, dark.brandGradientEnd).map { hex((it.value shr 32).toInt()) }
        val fg = vector("ic_launcher_foreground")
        assertEquals(tokens, fg.gradientColors())
        assertTrue(File(drawable, "ic_launcher_foreground.xml").readText().contains("#FFFFFF"))

        val lightTokens = listOf(LightStudyFlowColors.primary, LightStudyFlowColors.accent).map { hex((it.value shr 32).toInt()) }
        assertEquals(lightTokens, vector("logo_symbol_on_light").gradientColors())
        assertEquals(tokens, vector("logo_symbol_on_dark").gradientColors())
        val lightText = hex((LightStudyFlowColors.textPrimary.value shr 32).toInt())
        assertTrue(File(drawable, "logo_primary_on_light.xml").readText().uppercase().contains(lightText))
        val darkText = hex((dark.textPrimary.value shr 32).toInt())
        assertTrue(File(drawable, "logo_primary_on_dark.xml").readText().uppercase().contains(darkText))
    }

    @Test
    fun logoColorsAreVisibleOnTheirBackgrounds() {
        val dark = DarkStudyFlowColors
        val darkBg = hex((dark.background.value shr 32).toInt())
        vector("logo_symbol_on_dark").gradientColors().forEach {
            assertTrue("$it on $darkBg", contrast(it, darkBg) >= 3.0)
        }
        // The launcher gradient stops must also stand out from both ends of the icon background.
        val iconBg = vector("ic_launcher_background").gradientColors()
        vector("ic_launcher_foreground").gradientColors().forEach { c ->
            iconBg.forEach { b -> assertTrue("$c on $b", contrast(c, b) >= 3.0) }
        }
        val lightBg = hex((LightStudyFlowColors.background.value shr 32).toInt())
        vector("logo_symbol_on_light").gradientColors().forEach {
            assertTrue("$it on $lightBg", contrast(it, lightBg) >= 3.0)
        }
        assertTrue(contrast("#FFFFFF", iconBg.last()) >= 7.0)
        assertTrue(contrast("#0E1535", lightBg) >= 7.0)
    }

    @Test
    fun brandVectorsStayLightweight() {
        var total = 0L
        symbolFiles.forEach { name ->
            val size = File(drawable, "$name.xml").length()
            assertTrue("$name.xml is $size bytes", size <= 8_000)
            total += size
        }
        assertTrue("Brand vectors total $total bytes", total <= 30_000)
        assertEquals(
            "No raster launcher icons expected (minSdk 26 uses the adaptive icon)",
            emptyList<String>(),
            res.listFiles().orEmpty().filter { it.name.startsWith("mipmap-") && it.name != "mipmap-anydpi" }.map { it.name },
        )
    }

    @Test
    fun svgMastersAndDocsExistAndLicenseIsRecorded() {
        listOf(
            "app-icon.svg", "logo-symbol-on-dark.svg", "logo-symbol-on-light.svg",
            "logo-primary-on-dark.svg", "logo-primary-on-light.svg",
        ).forEach { assertTrue("docs/brand/$it missing", File("../docs/brand/$it").exists()) }
        assertTrue(File("../docs/brand-identity.md").exists())
        val licenses = File("../THIRD_PARTY_LICENSES.md").readText()
        assertTrue("Logo and wordmark origin must be recorded", licenses.contains("StudyFlow logo"))
    }
}

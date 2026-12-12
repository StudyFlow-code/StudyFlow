package com.studyflow.app.ui.components

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Source rules for `ui/components`, enforced by reading the files (the same idea as ArchitectureRulesTest).
 * They keep the library consistent: tokens instead of raw values, start/end instead of left/right,
 * content-sized layouts, no hidden business logic or text. Gradle runs unit tests with app/ as the working directory.
 */
class ComponentSourceRulesTest {

    private val dir = File("src/main/java/com/studyflow/app/ui/components")
    private val files = dir.listFiles().orEmpty().filter { it.extension == "kt" }.sortedBy { it.name }

    /** Code lines only: comments and KDoc are skipped so documentation can use any word. */
    private fun codeLines(file: File): List<Pair<Int, String>> {
        var inBlock = false
        return file.readLines().withIndex().mapNotNull { (index, raw) ->
            val line = raw.trim()
            when {
                inBlock -> { if (line.contains("*/")) inBlock = false; null }
                line.startsWith("/*") -> { if (!line.contains("*/")) inBlock = true; null }
                line.startsWith("//") || line.isEmpty() -> null
                else -> (index + 1) to line.substringBefore(" // ")
            }
        }
    }

    private fun violations(rule: Regex): List<String> =
        files.flatMap { f -> codeLines(f).filter { rule.containsMatchIn(it.second) }.map { "${f.name}:${it.first}" } }

    @Test
    fun theLibraryHasFilesToCheck() {
        assertTrue(files.size >= 5)
    }

    @Test
    fun noRawColorsOrFontSizes() {
        assertEquals(emptyList<String>(), violations(Regex("""Color\(\s*0x|Color\.(Red|Green|Blue|White|Black|Gray|Yellow)\b|\bfontSize\b|\d\.sp\b""")))
    }

    @Test
    fun usesStudyFlowTokensNotMaterialThemeValues() {
        assertEquals(emptyList<String>(), violations(Regex("""MaterialTheme\.(colorScheme|typography|shapes)""")))
    }

    @Test
    fun layoutsUseStartAndEndSoRtlMirrors() {
        assertEquals(
            emptyList<String>(),
            violations(Regex("""\b(left|right|Left|Right)\b|CenterLeft|CenterRight|TopLeft|TopRight""")),
        )
    }

    @Test
    fun everySizeIsANamedConstant() {
        // Dimensions live in ComponentSizes (ComponentSpecs.kt) or come from the spacing tokens, never as literals.
        val literal = Regex("""\b\d+(\.\d+)?\.dp\b""")
        val found = files.filter { it.name != "ComponentSpecs.kt" }
            .flatMap { f -> codeLines(f).filter { literal.containsMatchIn(it.second) }.map { "${f.name}:${it.first}" } }
        assertEquals(emptyList<String>(), found)
    }

    @Test
    fun noFixedHeightsOrWidthsThatCouldClipText() {
        assertEquals(emptyList<String>(), violations(Regex("""\.(height|width)\(\s*\d+(\.\d+)?\.dp\s*\)""")))
    }

    @Test
    fun noLocaleDependentNumberFormatting() {
        // String.format and friends would print Arabic-Indic digits on an Arabic phone. Digits stay 0-9.
        assertEquals(emptyList<String>(), violations(Regex("""String\.format|\.format\(|NumberFormat|DecimalFormat""")))
    }

    @Test
    fun componentsAreIndependentOfDataDomainAndTranslatedStrings() {
        assertEquals(
            emptyList<String>(),
            violations(Regex("""import com\.studyflow\.app\.(data|domain|R\b)|stringResource""")),
        )
    }

    @Test
    fun everyPublicComponentIsDocumentedAndTakesAModifier() {
        val expected = setOf(
            "StudyFlowButton", "StudyFlowCard", "StudyFlowIconTile", "StudyFlowDivider", "SectionHeader",
            "StudyFlowTextField", "SubjectChip", "StudyFlowProgressBar", "StudyFlowProgressRing",
            "StudyFlowProgressCard", "StudyFlowLoadingIndicator", "StudyFlowEmptyState", "StudyFlowIcon",
            "StudyFlowHeroCard", "StudyFlowBackdrop", "StudyFlowEmptyIllustration",
        )
        val found = mutableSetOf<String>()
        for (file in files) {
            val text = file.readText()
            Regex("""(/\*\*(?:(?!\*/).)*\*/\s*)?@Composable\s+fun\s+(\w+)\(([^{]*?)\)\s*\{""", RegexOption.DOT_MATCHES_ALL)
                .findAll(text).forEach { m ->
                    val name = m.groupValues[2]
                    found += name
                    assertTrue("$name needs a KDoc comment", m.groupValues[1].isNotBlank())
                    assertTrue("$name needs `modifier: Modifier = Modifier`", m.groupValues[3].contains("modifier: Modifier = Modifier"))
                }
        }
        assertEquals("The component list is agreed per milestone; update it (and the docs) on purpose.", expected, found)
    }

    @Test
    fun theOnlyLoopIsTheLoadingDotsAndItAsksThePolicy() {
        val looping = files.filter { it.readText().contains("rememberInfiniteTransition") }
        assertEquals(listOf("Progress.kt"), looping.map { it.name })
        val text = looping.single().readText()
        assertTrue(text.contains("allows(MotionKind.Loop)"))
        assertEquals("one loop only", 1, Regex("""rememberInfiniteTransition\(""").findAll(text).count())
    }

    @Test
    fun finiteAnimationsGoThroughTheMotionHelpers() {
        // A direct animate*AsState or Animatable would skip the motion policy.
        val direct = Regex("""\banimate\w*AsState\b|\bAnimatable\b|updateTransition|AnimatedVisibility|AnimatedContent|Crossfade|animateContentSize""")
        val found = violations(direct).filterNot { it.startsWith("Motion.kt:") }
        assertEquals(emptyList<String>(), found)
    }

    @Test
    fun durationsComeFromTheTokens() {
        assertEquals(emptyList<String>(), violations(Regex("""(tween|delay)\(\s*\d|durationMillis\s*=\s*[1-9]""")))
    }

    @Test
    fun theComponentsNeverReadPhoneSettingsThemselves() {
        assertEquals(emptyList<String>(), violations(Regex("""ANIMATOR_DURATION_SCALE|isPowerSaveMode|PowerManager""")))
    }

    @Test
    fun buttonsAndTappableCardsAnswerAPressAndKeepRippleAndFocus() {
        listOf("Buttons.kt", "Surfaces.kt").forEach { name ->
            val text = files.single { it.name == name }.readText()
            listOf(".pressScale(interactionSource)", "indication = LocalIndication.current", "collectIsFocusedAsState").forEach {
                assertTrue("$name lost $it", text.contains(it))
            }
        }
    }

    @Test
    fun progressTellsScreenReadersTheRealValueNotTheAnimatedOne() {
        val text = files.single { it.name == "Progress.kt" }.readText()
        assertEquals(2, Regex("""progressBarRangeInfo = ProgressBarRangeInfo\(fraction, """).findAll(text).count())
        assertEquals(2, Regex("""stateDescription = "[$]percent%""").findAll(text).count())
    }

    @Test
    fun noSystemSpinnerAndNoWebViewInTheLibrary() {
        assertEquals(emptyList<String>(), violations(Regex("""CircularProgressIndicator|LinearProgressIndicator|WebView|AndroidView""")))
    }

    @Test
    fun iconsAreDrawnFromGeneratedPathDataOnly() {
        // GlyphPaths.kt is generated from the vendored Lucide SVGs; nothing else may hold path strings.
        val others = files.filter { it.name != "GlyphPaths.kt" }
        others.forEach { f ->
            assertTrue("${f.name} must not embed SVG path data", !Regex(""""M-?\d+[ ,.]""").containsMatchIn(f.readText()))
        }
    }

    @Test
    fun backgroundsAndCardsCacheTheirBrushesAndPaths() {
        listOf("Atmosphere.kt", "Surfaces.kt").forEach { name ->
            val text = files.single { it.name == name }.readText()
            assertTrue("$name should build brushes and paths once per size with drawWithCache", text.contains("drawWithCache"))
            assertTrue("$name should not rebuild them on every frame with drawBehind", !text.contains("drawBehind"))
        }
    }

    @Test
    fun longTextWrapsInsideButtonsAndChipsInsteadOfPushingContentOut() {
        listOf("Buttons.kt", "Chips.kt").forEach { name ->
            assertTrue("$name label needs weight(1f, fill = false)", files.single { it.name == name }.readText().contains("weight(1f, fill = false)"))
        }
    }

    @Test
    fun ringAndProgressCardAreAnnouncedOnceByScreenReaders() {
        val text = files.single { it.name == "Progress.kt" }.readText()
        assertTrue("the ring and the card's bar must hide their inner semantics", Regex("clearAndSetSemantics").findAll(text).count() >= 2)
    }
}

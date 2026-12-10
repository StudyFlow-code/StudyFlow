package com.studyflow.app.ui.debug.showcase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.studyflow.app.ui.components.ButtonVariant
import com.studyflow.app.ui.components.ComponentSizes
import com.studyflow.app.ui.components.SectionHeader
import com.studyflow.app.ui.components.StudyFlowBackdrop
import com.studyflow.app.ui.components.StudyFlowButton
import com.studyflow.app.ui.components.StudyFlowCard
import com.studyflow.app.ui.components.StudyFlowDivider
import com.studyflow.app.ui.components.StudyFlowEmptyIllustration
import com.studyflow.app.ui.components.StudyFlowEmptyState
import com.studyflow.app.ui.components.StudyFlowGlyph
import com.studyflow.app.ui.components.StudyFlowHeroCard
import com.studyflow.app.ui.components.StudyFlowIcon
import com.studyflow.app.ui.components.StudyFlowIconTile
import com.studyflow.app.ui.components.StudyFlowLoadingIndicator
import com.studyflow.app.ui.components.StudyFlowProgressBar
import com.studyflow.app.ui.components.StudyFlowProgressCard
import com.studyflow.app.ui.components.StudyFlowProgressRing
import com.studyflow.app.ui.components.StudyFlowTextField
import com.studyflow.app.ui.components.SubjectChip
import com.studyflow.app.ui.theme.StudyFlowTheme
import com.studyflow.app.ui.theme.SubjectColors

/**
 * One showcase entry. [component] and [state] must match `tools/showcase/manifest.json`, which the Python
 * previews are built from; a unit test compares the two lists so neither side can drift.
 */
internal class Specimen(
    val component: String,
    val state: String,
    val section: String,
    val content: @Composable (ShowcaseCopy) -> Unit,
)

private fun subject(index: Int): Color = SubjectColors[index % SubjectColors.size]

private val noop: () -> Unit = {}

/** Every specimen of the showcase, in manifest order. */
internal val Specimens: List<Specimen> = buildList {
    fun entry(section: String, component: String, state: String, content: @Composable (ShowcaseCopy) -> Unit) {
        add(Specimen(component, state, section, content))
    }

    // ---- Buttons ----------------------------------------------------------------------------------------
    val variants = listOf(
        "primary" to ButtonVariant.Primary,
        "secondary" to ButtonVariant.Secondary,
        "outlined" to ButtonVariant.Outlined,
        "text" to ButtonVariant.Text,
    )
    variants.forEach { (name, variant) ->
        entry("buttons", "StudyFlowButton", "$name/normal") { c ->
            StudyFlowButton(c["btn_$name"], noop, variant = variant)
        }
        entry("buttons", "StudyFlowButton", "$name/disabled") { c ->
            StudyFlowButton(c["btn_$name"], noop, variant = variant, enabled = false)
        }
        entry("buttons", "StudyFlowButton", "$name/loading") { c ->
            StudyFlowButton(c["btn_$name"], noop, variant = variant, loading = true, loadingDescription = c["saving"])
        }
    }
    entry("buttons", "StudyFlowButton", "with-icons") { c ->
        StudyFlowButton(
            c["start"], noop,
            leadingContent = { StudyFlowIcon(StudyFlowGlyph.Add, tint = Color.White) },
            trailingContent = { StudyFlowIcon(StudyFlowGlyph.Arrow, tint = Color.White) },
        )
    }
    entry("buttons", "StudyFlowButton", "full-width") { c ->
        StudyFlowButton(c["add_subject"], noop, modifier = Modifier.fillMaxWidth())
    }
    entry("buttons", "StudyFlowButton", "long-label") { c ->
        StudyFlowButton(c["long_button"], noop, modifier = Modifier.fillMaxWidth())
    }

    // ---- Cards ------------------------------------------------------------------------------------------
    entry("cards", "StudyFlowHeroCard", "default") { c -> HeroBody(c, c["hero_next"]) }
    entry("cards", "StudyFlowHeroCard", "long-content") { c -> HeroBody(c, c["long_card"]) }
    entry("cards", "StudyFlowCard", "ordinary") { c -> CardBody(c, c["card_title"], c["card_body"], quiet = false) }
    entry("cards", "StudyFlowCard", "quiet") { c -> CardBody(c, c["quiet_title"], c["quiet_body"], quiet = true) }
    entry("cards", "StudyFlowCard", "tappable") { c ->
        StudyFlowCard(modifier = Modifier.fillMaxWidth(), onClick = noop) {
            Row(horizontalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.sm)) {
                StudyFlowIconTile { StudyFlowIcon(StudyFlowGlyph.Document, tint = StudyFlowTheme.colors.primary) }
                Column(Modifier.weight(1f)) {
                    Text(c["card_title"], style = StudyFlowTheme.typography.sectionHeading, color = StudyFlowTheme.colors.textPrimary)
                    Text(c["card_body"], style = StudyFlowTheme.typography.bodySecondary, color = StudyFlowTheme.colors.textSecondary)
                }
                StudyFlowIcon(StudyFlowGlyph.Chevron, tint = StudyFlowTheme.colors.textSecondary)
            }
        }
    }
    entry("cards", "StudyFlowCard", "long-content") { c -> CardBody(c, c["card_title"], c["long_card"], quiet = false) }

    // ---- Text fields ------------------------------------------------------------------------------------
    entry("inputs", "StudyFlowTextField", "idle") { c ->
        var v by remember { mutableStateOf("") }
        StudyFlowTextField(v, { v = it }, c["f_label"], Modifier.fillMaxWidth(), placeholder = c["f_ph"], supportingText = c["f_hint"])
    }
    entry("inputs", "StudyFlowTextField", "filled-clearable") { c ->
        var v by remember { mutableStateOf(c["f_value"]) }
        StudyFlowTextField(
            v, { v = it }, c["f_label"], Modifier.fillMaxWidth(),
            onClear = { v = "" }, clearDescription = c["btn_text"],
        )
    }
    entry("inputs", "StudyFlowTextField", "focused") { c ->
        var v by remember { mutableStateOf(c["f_value"]) }
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.requestFocus() }
        StudyFlowTextField(v, { v = it }, c["f_label"], Modifier.fillMaxWidth().focusRequester(focus))
    }
    entry("inputs", "StudyFlowTextField", "error") { c ->
        StudyFlowTextField("", {}, c["f_date"], Modifier.fillMaxWidth(), placeholder = c["f_date_ph"], errorText = c["f_date_err"])
    }
    entry("inputs", "StudyFlowTextField", "disabled") { c ->
        StudyFlowTextField(c["f_dis_value"], {}, c["f_dis_label"], Modifier.fillMaxWidth(), enabled = false)
    }
    entry("inputs", "StudyFlowTextField", "multi-line") { c ->
        var v by remember { mutableStateOf(c["f_multi"]) }
        StudyFlowTextField(v, { v = it }, c["f_notes"], Modifier.fillMaxWidth(), singleLine = false)
    }
    entry("inputs", "StudyFlowTextField", "leading-icon") { c ->
        var v by remember { mutableStateOf("") }
        StudyFlowTextField(
            v, { v = it }, c["f_search"], Modifier.fillMaxWidth(), placeholder = c["f_search_ph"],
            leadingContent = { StudyFlowIcon(StudyFlowGlyph.Book, tint = StudyFlowTheme.colors.textSecondary) },
        )
    }
    entry("inputs", "StudyFlowTextField", "long-value") { c ->
        var v by remember { mutableStateOf(c["f_long"]) }
        StudyFlowTextField(v, { v = it }, c["f_label"], Modifier.fillMaxWidth())
    }

    // ---- Subject chips ----------------------------------------------------------------------------------
    entry("chips", "SubjectChip", "unselected") { c -> SubjectChip(c.subjects[0], subject(0), onClick = noop) }
    entry("chips", "SubjectChip", "selected") { c -> SubjectChip(c.subjects[0], subject(0), selected = true, onClick = noop) }
    entry("chips", "SubjectChip", "disabled") { c -> SubjectChip(c.subjects[1], subject(1), enabled = false, onClick = noop) }
    entry("chips", "SubjectChip", "static-label") { c -> SubjectChip(c.subjects[2], subject(2)) }
    entry("chips", "SubjectChip", "all-subject-colors") { c -> AllChips(c) }
    entry("chips", "SubjectChip", "long-label") { c -> SubjectChip(c["long_chip"], subject(3), selected = true, onClick = noop) }

    // ---- Progress ---------------------------------------------------------------------------------------
    entry("progress", "StudyFlowProgressBar", "empty") { StudyFlowProgressBar(0f) }
    entry("progress", "StudyFlowProgressBar", "partial") { StudyFlowProgressBar(0.62f) }
    entry("progress", "StudyFlowProgressBar", "complete") { StudyFlowProgressBar(1f) }
    entry("progress", "StudyFlowProgressBar", "subject-color") { StudyFlowProgressBar(0.45f, color = subject(2)) }
    entry("progress", "StudyFlowProgressBar", "out-of-range") {
        Column(verticalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.xs)) {
            StudyFlowProgressBar(-0.5f)
            StudyFlowProgressBar(1.7f)
            StudyFlowProgressBar(Float.NaN)
        }
    }
    entry("progress", "StudyFlowProgressRing", "empty") { StudyFlowProgressRing(0f) }
    entry("progress", "StudyFlowProgressRing", "partial") { StudyFlowProgressRing(0.72f) }
    entry("progress", "StudyFlowProgressRing", "complete") { StudyFlowProgressRing(1f) }
    entry("progress", "StudyFlowProgressRing", "custom-center") {
        StudyFlowProgressRing(0.35f) {
            StudyFlowIcon(StudyFlowGlyph.Trophy, tint = StudyFlowTheme.colors.primary, size = ComponentSizes.IconTile / 2 + 6.dp)
        }
    }
    entry("progress", "StudyFlowProgressCard", "with-icon") { c ->
        StudyFlowProgressCard(
            c["p_title"], 0.62f, Modifier.fillMaxWidth(), supportingText = c["p_sub"], accentColor = subject(0),
            icon = { StudyFlowIcon(StudyFlowGlyph.Book, tint = subject(0)) },
        )
    }
    entry("progress", "StudyFlowProgressCard", "no-icon") { c ->
        StudyFlowProgressCard(c["p2_title"], 0.4f, Modifier.fillMaxWidth(), supportingText = c["p2_sub"], accentColor = subject(1))
    }
    entry("progress", "StudyFlowProgressCard", "tappable") { c ->
        StudyFlowProgressCard(
            c["p2_title"], 0.4f, Modifier.fillMaxWidth(), supportingText = c["p2_sub"], accentColor = subject(2),
            icon = { StudyFlowIcon(StudyFlowGlyph.Focus, tint = subject(2)) }, onClick = noop,
        )
    }
    entry("progress", "StudyFlowProgressCard", "long-title") { c ->
        StudyFlowProgressCard(c["p_long"], 0.3f, Modifier.fillMaxWidth(), supportingText = c["p_long_sub"], accentColor = subject(3))
    }

    // ---- Empty and loading ------------------------------------------------------------------------------
    entry("feedback", "StudyFlowLoadingIndicator", "default") { c -> StudyFlowLoadingIndicator(c["loading"]) }
    entry("feedback", "StudyFlowLoadingIndicator", "with-label") { c -> StudyFlowLoadingIndicator(c["loading"], label = c["loading"]) }
    entry("feedback", "StudyFlowEmptyState", "illustration-action") { c ->
        StudyFlowEmptyState(
            c["e_title"], c["e_msg"], Modifier.fillMaxWidth(),
            illustration = { StudyFlowEmptyIllustration() },
            action = { StudyFlowButton(c["e_cta"], noop) },
        )
    }
    entry("feedback", "StudyFlowEmptyState", "icon-tile") { c ->
        StudyFlowEmptyState(
            c["e2_title"], c["e2_msg"], Modifier.fillMaxWidth(),
            icon = { StudyFlowIconTile(large = true) { StudyFlowIcon(StudyFlowGlyph.Plan, tint = StudyFlowTheme.colors.primary) } },
        )
    }
    entry("feedback", "StudyFlowEmptyState", "long-copy") { c ->
        StudyFlowEmptyState(
            c["e_title"], c["e_long"], Modifier.fillMaxWidth(),
            illustration = { StudyFlowEmptyIllustration() },
        )
    }
    entry("feedback", "StudyFlowEmptyIllustration", "default") { StudyFlowEmptyIllustration() }

    // ---- Icons and tiles --------------------------------------------------------------------------------
    entry("icons", "StudyFlowIcon", "all-glyphs") { GlyphGrid() }
    entry("icons", "StudyFlowIcon", "rtl-mirroring") {
        Row(horizontalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.md)) {
            StudyFlowGlyph.entries.filter { it.mirrorsInRtl }.forEach { StudyFlowIcon(it, size = ComponentSizes.IconTile / 2) }
            StudyFlowGlyph.entries.filter { !it.mirrorsInRtl }.take(2).forEach { StudyFlowIcon(it, size = ComponentSizes.IconTile / 2) }
        }
    }
    entry("icons", "StudyFlowIcon", "sizes-and-tints") {
        Row(horizontalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.md)) {
            StudyFlowIcon(StudyFlowGlyph.Trophy, size = ComponentSizes.IconSmall, tint = subject(0))
            StudyFlowIcon(StudyFlowGlyph.Trophy, size = ComponentSizes.IconMedium, tint = subject(1))
            StudyFlowIcon(StudyFlowGlyph.Trophy, size = ComponentSizes.IconTile / 2, tint = subject(2))
            StudyFlowIcon(StudyFlowGlyph.Trophy, size = ComponentSizes.IconTile, tint = StudyFlowTheme.colors.primary)
        }
    }
    entry("icons", "StudyFlowIconTile", "default") {
        StudyFlowIconTile { StudyFlowIcon(StudyFlowGlyph.Bell, tint = StudyFlowTheme.colors.primary) }
    }
    entry("icons", "StudyFlowIconTile", "large") {
        StudyFlowIconTile(large = true) { StudyFlowIcon(StudyFlowGlyph.Timer, tint = StudyFlowTheme.colors.primary, size = ComponentSizes.IconTile / 2) }
    }
    entry("icons", "StudyFlowIconTile", "subject-tints") {
        Row(horizontalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.sm)) {
            StudyFlowIconTile(tint = subject(0)) { StudyFlowIcon(StudyFlowGlyph.Book, tint = subject(0)) }
            StudyFlowIconTile(tint = subject(1)) { StudyFlowIcon(StudyFlowGlyph.Trending, tint = subject(1)) }
            StudyFlowIconTile(tint = subject(2)) { StudyFlowIcon(StudyFlowGlyph.Achieve, tint = subject(2)) }
            StudyFlowIconTile(tint = subject(3)) { StudyFlowIcon(StudyFlowGlyph.Plan, tint = subject(3)) }
        }
    }

    // ---- Structure --------------------------------------------------------------------------------------
    entry("structure", "SectionHeader", "title-only") { c -> SectionHeader(c["h_title"], Modifier.fillMaxWidth()) }
    entry("structure", "SectionHeader", "with-subtitle") { c -> SectionHeader(c["h_title"], Modifier.fillMaxWidth(), subtitle = c["h_sub"]) }
    entry("structure", "SectionHeader", "with-action") { c ->
        SectionHeader(c["h_title"], Modifier.fillMaxWidth(), subtitle = c["h_sub"], action = { StudyFlowButton(c["see_all"], noop, variant = ButtonVariant.Text) })
    }
    entry("structure", "SectionHeader", "long-title") { c ->
        SectionHeader(c["h_long"], Modifier.fillMaxWidth(), subtitle = c["h_sub"], action = { StudyFlowButton(c["see_all"], noop, variant = ButtonVariant.Text) })
    }
    entry("structure", "StudyFlowDivider", "default") { c -> Rows(c, startInset = ComponentSizes.NoInset) }
    entry("structure", "StudyFlowDivider", "start-inset") { c ->
        Rows(c, startInset = ComponentSizes.IconTile + StudyFlowTheme.spacing.sm)
    }
    entry("structure", "StudyFlowBackdrop", "sample") { c ->
        StudyFlowBackdrop(Modifier.fillMaxWidth().height(BACKDROP_SAMPLE_HEIGHT)) {
            Column(Modifier.padding(StudyFlowTheme.spacing.lg)) {
                Text(c["bd_title"], style = StudyFlowTheme.typography.screenTitle, color = StudyFlowTheme.colors.textPrimary)
                Text(c["bd_body"], style = StudyFlowTheme.typography.bodySecondary, color = StudyFlowTheme.colors.textSecondary)
            }
        }
    }
}

private val BACKDROP_SAMPLE_HEIGHT = 200.dp

@Composable
private fun HeroBody(c: ShowcaseCopy, body: String) {
    val colors = StudyFlowTheme.colors
    val type = StudyFlowTheme.typography
    StudyFlowHeroCard(Modifier.fillMaxWidth()) {
        Text(c["hero_label"], style = type.label, color = colors.textSecondary)
        Text(c["hero_title"], style = type.numberLarge, color = colors.textPrimary)
        Text(body, style = type.bodySecondary, color = colors.textSecondary)
    }
}

@Composable
private fun CardBody(c: ShowcaseCopy, title: String, body: String, quiet: Boolean) {
    val colors = StudyFlowTheme.colors
    val type = StudyFlowTheme.typography
    StudyFlowCard(Modifier.fillMaxWidth(), quiet = quiet) {
        Text(title, style = if (quiet) type.label else type.sectionHeading, color = if (quiet) colors.textSecondary else colors.textPrimary)
        Text(body, style = type.bodySecondary, color = colors.textSecondary)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AllChips(c: ShowcaseCopy) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.xs),
    ) {
        c.subjects.forEachIndexed { i, name -> SubjectChip(name, subject(i), onClick = noop) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlyphGrid() {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.md),
    ) {
        StudyFlowGlyph.entries.forEach { StudyFlowIcon(it, size = ComponentSizes.IconTile / 2) }
    }
}

@Composable
private fun Rows(c: ShowcaseCopy, startInset: Dp) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.sm)) {
        ListRow(c["row1"], StudyFlowGlyph.Book, 0)
        StudyFlowDivider(startInset = startInset)
        ListRow(c["row2"], StudyFlowGlyph.Focus, 1)
        StudyFlowDivider(startInset = startInset)
        ListRow(c["row3"], StudyFlowGlyph.Document, 2)
    }
}

@Composable
private fun ListRow(text: String, glyph: StudyFlowGlyph, subjectIndex: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.sm)) {
        StudyFlowIconTile(tint = subject(subjectIndex)) { StudyFlowIcon(glyph, tint = subject(subjectIndex)) }
        Text(text, style = StudyFlowTheme.typography.body, color = StudyFlowTheme.colors.textPrimary)
    }
}

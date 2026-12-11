package com.studyflow.app.ui.debug.showcase

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.studyflow.app.domain.model.AppLanguage
import com.studyflow.app.domain.model.ThemeMode
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * DEBUG component showcase. Lives only in the `debug` source set, so release builds do not contain it.
 *
 * It shows every reusable StudyFlow component in every state, using the real composables, with a switch for
 * dark/light and for English/French/Arabic (Arabic flips the layout direction to RTL). The same specimens are
 * simulated as PNGs by `tools/showcase`, for reviewing without an Android device.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ComponentShowcase(onClose: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onClose)
    var dark by rememberSaveable { mutableStateOf(true) }
    var languageTag by rememberSaveable { mutableStateOf(AppLanguage.English.languageTag) }
    var sectionId by rememberSaveable { mutableStateOf<String?>(null) }
    var motionDemo by rememberSaveable { mutableStateOf(false) }
    val language = AppLanguage.fromTag(languageTag) ?: AppLanguage.Fallback
    val themeMode = if (dark) ThemeMode.Dark else ThemeMode.Light
    val direction = if (language == AppLanguage.Arabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    // The controls are page chrome: they keep the app's own theme and direction, whatever is being previewed.
    Column(modifier.fillMaxSize().background(StudyFlowTheme.colors.background).safeDrawingPadding()) {
        Column(Modifier.padding(StudyFlowTheme.spacing.md), verticalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.xs)) {
            Text("DEBUG component showcase", style = StudyFlowTheme.typography.title, color = StudyFlowTheme.colors.textPrimary)
            Text(
                "Real components. Debug builds only. Sample copy, not product text.",
                style = StudyFlowTheme.typography.caption,
                color = StudyFlowTheme.colors.textSecondary,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.xs)) {
                FilterChip(selected = dark, onClick = { dark = true }, label = { Text("Dark") })
                FilterChip(selected = !dark, onClick = { dark = false }, label = { Text("Light") })
                AppLanguage.entries.forEach {
                    FilterChip(selected = it == language, onClick = { languageTag = it.languageTag }, label = { Text(it.languageTag.uppercase()) })
                }
                // Not a section: the demo is separate from the checked specimens.
                FilterChip(selected = motionDemo, onClick = { motionDemo = !motionDemo }, label = { Text("Motion demo") })
                OutlinedButton(onClick = onClose) { Text("Close") }
            }
            if (!motionDemo) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.xs)) {
                    FilterChip(selected = sectionId == null, onClick = { sectionId = null }, label = { Text("All") })
                    ShowcaseSections.forEach { (id, title) ->
                        FilterChip(selected = sectionId == id, onClick = { sectionId = id }, label = { Text(title) })
                    }
                }
            }
        }

        StudyFlowTheme(themeMode = themeMode, language = language) {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                val copy = ShowcaseCopy.of(language)
                val shown = Specimens.filter { sectionId == null || it.section == sectionId }
                Box(Modifier.fillMaxSize().background(StudyFlowTheme.colors.background)) {
                    if (motionDemo) MotionDemo(copy) else LazyColumn(
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(StudyFlowTheme.spacing.md),
                        verticalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.lg),
                    ) {
                        items(shown, key = { "${it.component}/${it.state}" }) { specimen ->
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.xs)) {
                                Text(
                                    "${specimen.component} · ${specimen.state}",
                                    style = StudyFlowTheme.typography.micro,
                                    color = StudyFlowTheme.colors.textSecondary,
                                )
                                specimen.content(copy)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Section ids and titles, matching `sections` in `tools/showcase/manifest.json` (the edge cases live inside them). */
internal val ShowcaseSections: List<Pair<String, String>> = listOf(
    "buttons" to "Buttons",
    "cards" to "Cards",
    "inputs" to "Text fields",
    "chips" to "Subject chips",
    "progress" to "Progress",
    "feedback" to "Empty and loading",
    "icons" to "Icons and tiles",
    "structure" to "Structure",
)

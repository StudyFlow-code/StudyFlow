package com.studyflow.app.ui.debug

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.studyflow.app.domain.model.AppLanguage
import com.studyflow.app.domain.repository.LanguageRepository
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * TEMPORARY. Lives in the `debug` source set, so it is not part of release builds at all.
 * Lets the owner exercise per-app language switching on a phone before
 * the real Settings screen exists (it waits for the navigation decision). It is not translated on
 * purpose and is replaced by the reusable language picker in a later Phase 1 milestone.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DebugLanguagePanel(
    repository: LanguageRepository,
    onOpenShowcase: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = StudyFlowTheme.colors
    val spacing = StudyFlowTheme.spacing
    val chosen = repository.chosenLanguage()
    val effective = repository.effectiveLanguage()
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) "RTL" else "LTR"
    val localeTag = LocalConfiguration.current.locales[0]?.toLanguageTag()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .safeDrawingPadding()
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Text(
            text = "DEBUG language · chosen: ${chosen?.languageTag ?: "none (follow device)"}" +
                " · effective: ${effective.languageTag} · locale: $localeTag · layout: $direction",
            color = colors.textSecondary,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
            AppLanguage.entries.forEach { language ->
                OutlinedButton(
                    onClick = { repository.chooseLanguage(language) },
                    border = BorderStroke(StudyFlowTheme.elevation.hairline, colors.outline),
                ) { Text(language.nativeName()) }
            }
            OutlinedButton(
                onClick = { repository.chooseLanguage(null) },
                border = BorderStroke(StudyFlowTheme.elevation.hairline, colors.outline),
            ) { Text("Follow device") }
            OutlinedButton(
                onClick = onOpenShowcase,
                border = BorderStroke(StudyFlowTheme.elevation.hairline, colors.outline),
            ) { Text("Component showcase") }
        }
    }
}

// Language names written in their own language, so they never need translating.
private fun AppLanguage.nativeName(): String = when (this) {
    AppLanguage.English -> "English"
    AppLanguage.French -> "Français"
    AppLanguage.Arabic -> "العربية"
}

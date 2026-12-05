package com.studyflow.app.ui.debug

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.studyflow.app.domain.repository.LanguageRepository

/**
 * Debug builds: tools drawn on top of the app. Release builds get an empty version of this function
 * from `src/release`, so `MainActivity` compiles in both variants and no debug UI ships.
 */
@Composable
fun DebugOverlay(
    languageRepository: LanguageRepository,
    modifier: Modifier = Modifier,
) {
    DebugLanguagePanel(repository = languageRepository, modifier = modifier)
}

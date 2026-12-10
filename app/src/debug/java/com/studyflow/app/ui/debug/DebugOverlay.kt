package com.studyflow.app.ui.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.studyflow.app.domain.repository.LanguageRepository
import com.studyflow.app.ui.debug.showcase.ComponentShowcase
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * Debug builds: tools drawn on top of the app. Release builds get an empty version of this function
 * from `src/release`, so `MainActivity` compiles in both variants and no debug UI ships.
 */
@Composable
fun DebugOverlay(
    languageRepository: LanguageRepository,
    modifier: Modifier = Modifier,
) {
    var showcaseOpen by rememberSaveable { mutableStateOf(false) }
    if (showcaseOpen) {
        Box(Modifier.fillMaxSize().background(StudyFlowTheme.colors.background)) {
            ComponentShowcase(onClose = { showcaseOpen = false })
        }
    } else {
        DebugLanguagePanel(
            repository = languageRepository,
            onOpenShowcase = { showcaseOpen = true },
            modifier = modifier,
        )
    }
}

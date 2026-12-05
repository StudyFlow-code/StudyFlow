package com.studyflow.app.ui.debug

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.studyflow.app.domain.repository.LanguageRepository

/** Release builds: intentionally empty. The real overlay exists only in `src/debug`. */
@Suppress("UNUSED_PARAMETER")
@Composable
fun DebugOverlay(
    languageRepository: LanguageRepository,
    modifier: Modifier = Modifier,
) = Unit

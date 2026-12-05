package com.studyflow.app.domain.repository

import com.studyflow.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.StateFlow

/** Stores the user's theme choice. [themeMode] always has a value, so the first frame is already correct. */
interface ThemePreferenceRepository {
    val themeMode: StateFlow<ThemeMode>

    /** Cheap and non-blocking: the value is visible in [themeMode] immediately and saved in the background. */
    fun setThemeMode(mode: ThemeMode)
}

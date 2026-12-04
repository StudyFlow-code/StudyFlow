package com.studyflow.app.data.repository

import android.content.SharedPreferences
import com.studyflow.app.domain.model.ThemeMode
import com.studyflow.app.domain.repository.ThemePreferenceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Keeps the theme choice in platform SharedPreferences (no extra dependency, see Phase 1 decisions).
 * Unknown or missing stored values fall back to [ThemeMode.Default].
 */
class SharedPreferencesThemePreferenceRepository(
    private val preferences: SharedPreferences,
) : ThemePreferenceRepository {

    private val mutableMode = MutableStateFlow(read())

    override val themeMode: StateFlow<ThemeMode> = mutableMode.asStateFlow()

    override fun setThemeMode(mode: ThemeMode) {
        mutableMode.value = mode
        preferences.edit().putString(KEY_THEME_MODE, mode.storageValue()).apply()
    }

    private fun read(): ThemeMode = when (preferences.getString(KEY_THEME_MODE, null)) {
        "dark" -> ThemeMode.Dark
        "light" -> ThemeMode.Light
        "system" -> ThemeMode.System
        else -> ThemeMode.Default
    }

    // Explicit strings, so renaming an enum entry later can never silently change saved data.
    private fun ThemeMode.storageValue(): String = when (this) {
        ThemeMode.Dark -> "dark"
        ThemeMode.Light -> "light"
        ThemeMode.System -> "system"
    }

    companion object {
        const val PREFERENCES_NAME = "studyflow_settings"
        const val KEY_THEME_MODE = "theme_mode"
    }
}

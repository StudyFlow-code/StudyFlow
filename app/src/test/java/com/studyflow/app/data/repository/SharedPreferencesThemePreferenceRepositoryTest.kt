package com.studyflow.app.data.repository

import com.studyflow.app.data.repository.SharedPreferencesThemePreferenceRepository.Companion.KEY_THEME_MODE
import com.studyflow.app.domain.model.ThemeMode
import com.studyflow.app.testing.FakeSharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Test

class SharedPreferencesThemePreferenceRepositoryTest {

    @Test
    fun startsWithDarkWhenNothingIsSaved() {
        val repository = SharedPreferencesThemePreferenceRepository(FakeSharedPreferences())

        assertEquals(ThemeMode.Dark, repository.themeMode.value)
    }

    @Test
    fun savesAndPublishesTheNewMode() {
        val prefs = FakeSharedPreferences()
        val repository = SharedPreferencesThemePreferenceRepository(prefs)

        repository.setThemeMode(ThemeMode.Light)

        assertEquals(ThemeMode.Light, repository.themeMode.value)
        assertEquals("light", prefs.values[KEY_THEME_MODE])
    }

    @Test
    fun aNewInstanceReadsTheSavedChoice() {
        val prefs = FakeSharedPreferences()
        ThemeMode.entries.forEach { mode ->
            SharedPreferencesThemePreferenceRepository(prefs).setThemeMode(mode)

            assertEquals(mode, SharedPreferencesThemePreferenceRepository(prefs).themeMode.value)
        }
    }

    @Test
    fun unknownSavedValueFallsBackToDark() {
        val prefs = FakeSharedPreferences(mapOf(KEY_THEME_MODE to "purple"))

        assertEquals(ThemeMode.Dark, SharedPreferencesThemePreferenceRepository(prefs).themeMode.value)
    }
}

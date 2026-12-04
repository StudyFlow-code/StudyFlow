package com.studyflow.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {

    @Test
    fun darkNavyIsTheDefault() {
        assertEquals(ThemeMode.Dark, ThemeMode.Default)
    }

    @Test
    fun darkAndLightIgnoreThePhoneSetting() {
        assertTrue(ThemeMode.Dark.isDark(systemIsDark = false))
        assertTrue(ThemeMode.Dark.isDark(systemIsDark = true))
        assertFalse(ThemeMode.Light.isDark(systemIsDark = false))
        assertFalse(ThemeMode.Light.isDark(systemIsDark = true))
    }

    @Test
    fun systemFollowsThePhoneSetting() {
        assertTrue(ThemeMode.System.isDark(systemIsDark = true))
        assertFalse(ThemeMode.System.isDark(systemIsDark = false))
    }
}

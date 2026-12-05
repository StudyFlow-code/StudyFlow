package com.studyflow.app.di

import com.studyflow.app.domain.model.AppInfo
import com.studyflow.app.domain.model.ThemeMode
import com.studyflow.app.testing.FakeLanguageRepository
import com.studyflow.app.testing.InMemoryThemePreferenceRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class AppContainerTest {

    @Test
    fun wiresARepositoryThatServesTheGivenAppInfo() = runTest {
        val info = AppInfo(versionName = "9.9.9", versionCode = 99L, isDebugBuild = true)

        val container: AppContainer = DefaultAppContainer(info, InMemoryThemePreferenceRepository(), FakeLanguageRepository())

        assertEquals(info, container.appInfoRepository.observeAppInfo().first())
    }

    @Test
    fun reusesTheSameRepositoryInstance() {
        val container = DefaultAppContainer(AppInfo("1.0", 1L, false), InMemoryThemePreferenceRepository(), FakeLanguageRepository())

        assertSame(container.appInfoRepository, container.appInfoRepository)
    }

    @Test
    fun exposesTheGivenThemePreferenceRepository() {
        val themes = InMemoryThemePreferenceRepository(ThemeMode.Light)

        val container = DefaultAppContainer(AppInfo("1.0", 1L, false), themes, FakeLanguageRepository())

        assertSame(themes, container.themePreferenceRepository)
    }

    @Test
    fun exposesTheGivenLanguageRepository() {
        val languages = FakeLanguageRepository()

        val container = DefaultAppContainer(AppInfo("1.0", 1L, false), InMemoryThemePreferenceRepository(), languages)

        assertSame(languages, container.languageRepository)
    }
}

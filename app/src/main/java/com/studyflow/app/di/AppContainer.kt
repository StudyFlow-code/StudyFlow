package com.studyflow.app.di

import com.studyflow.app.data.repository.DefaultAppInfoRepository
import com.studyflow.app.domain.model.AppInfo
import com.studyflow.app.domain.repository.AppInfoRepository
import com.studyflow.app.domain.repository.LanguageRepository
import com.studyflow.app.domain.repository.ThemePreferenceRepository

/**
 * Manual dependency injection: one object that builds and owns the app's dependencies.
 *
 * Screens ask the container for repositories and never construct data classes themselves.
 * Tests can implement this interface with fakes. A DI framework (Hilt, Koin) is
 * intentionally not used yet, see docs/adr/0001-android-foundation.md.
 */
interface AppContainer {
    val appInfoRepository: AppInfoRepository
    val themePreferenceRepository: ThemePreferenceRepository
    val languageRepository: LanguageRepository
}

class DefaultAppContainer(
    appInfo: AppInfo,
    override val themePreferenceRepository: ThemePreferenceRepository,
    override val languageRepository: LanguageRepository,
) : AppContainer {
    override val appInfoRepository: AppInfoRepository = DefaultAppInfoRepository(appInfo)
}

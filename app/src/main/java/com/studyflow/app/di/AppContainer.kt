package com.studyflow.app.di

import com.studyflow.app.data.repository.DefaultAppInfoRepository
import com.studyflow.app.domain.model.AppInfo
import com.studyflow.app.domain.repository.AppInfoRepository

/**
 * Manual dependency injection: one object that builds and owns the app's dependencies.
 *
 * Screens ask the container for repositories and never construct data classes themselves.
 * Tests can implement this interface with fakes. A DI framework (Hilt, Koin) is
 * intentionally not used yet, see docs/adr/0001-android-foundation.md.
 */
interface AppContainer {
    val appInfoRepository: AppInfoRepository
}

class DefaultAppContainer(appInfo: AppInfo) : AppContainer {
    override val appInfoRepository: AppInfoRepository = DefaultAppInfoRepository(appInfo)
}

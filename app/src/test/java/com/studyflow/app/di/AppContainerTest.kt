package com.studyflow.app.di

import com.studyflow.app.domain.model.AppInfo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class AppContainerTest {

    @Test
    fun wiresARepositoryThatServesTheGivenAppInfo() = runTest {
        val info = AppInfo(versionName = "9.9.9", versionCode = 99L, isDebugBuild = true)

        val container: AppContainer = DefaultAppContainer(info)

        assertEquals(info, container.appInfoRepository.observeAppInfo().first())
    }

    @Test
    fun reusesTheSameRepositoryInstance() {
        val container = DefaultAppContainer(AppInfo("1.0", 1L, false))

        assertSame(container.appInfoRepository, container.appInfoRepository)
    }
}

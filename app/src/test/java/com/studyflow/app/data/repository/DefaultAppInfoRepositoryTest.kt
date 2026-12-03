package com.studyflow.app.data.repository

import com.studyflow.app.domain.model.AppInfo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DefaultAppInfoRepositoryTest {

    @Test
    fun emitsTheAppInfoItWasCreatedWith() = runTest {
        val info = AppInfo(versionName = "0.1.0", versionCode = 1L, isDebugBuild = false)

        val result = DefaultAppInfoRepository(info).observeAppInfo().first()

        assertEquals(info, result)
    }
}

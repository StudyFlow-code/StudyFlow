package com.studyflow.app.data.repository

import com.studyflow.app.domain.model.AppInfo
import com.studyflow.app.domain.repository.AppInfoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Serves the [AppInfo] it was given at construction time. */
class DefaultAppInfoRepository(
    private val appInfo: AppInfo,
) : AppInfoRepository {
    override fun observeAppInfo(): Flow<AppInfo> = flowOf(appInfo)
}

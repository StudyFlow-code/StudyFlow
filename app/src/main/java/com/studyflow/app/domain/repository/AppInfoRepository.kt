package com.studyflow.app.domain.repository

import com.studyflow.app.domain.model.AppInfo
import kotlinx.coroutines.flow.Flow

/**
 * Repository contract for [AppInfo].
 *
 * The UI only knows this interface. Where the data really comes from (BuildConfig today,
 * Room or a remote service in later phases) is hidden in the data layer, so the source can
 * change without touching any screen. This is the pattern every future repository follows.
 */
interface AppInfoRepository {
    fun observeAppInfo(): Flow<AppInfo>
}

package com.studyflow.app

import android.app.Application
import com.studyflow.app.di.AppContainer
import com.studyflow.app.di.DefaultAppContainer
import com.studyflow.app.domain.model.AppInfo

/** Creates the dependency container once, when the process starts. */
class StudyFlowApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(
            AppInfo(
                versionName = BuildConfig.VERSION_NAME,
                versionCode = BuildConfig.VERSION_CODE.toLong(),
                isDebugBuild = BuildConfig.DEBUG,
            ),
        )
    }
}

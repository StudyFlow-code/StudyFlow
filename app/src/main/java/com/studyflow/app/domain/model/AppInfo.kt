package com.studyflow.app.domain.model

/**
 * Basic facts about the running build of the app.
 *
 * This is a plain Kotlin class on purpose: the domain layer must not depend on
 * Android or Compose, so it can be tested on a normal JVM and survive framework changes.
 */
data class AppInfo(
    val versionName: String,
    val versionCode: Long,
    val isDebugBuild: Boolean,
)

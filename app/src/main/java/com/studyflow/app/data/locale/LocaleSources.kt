package com.studyflow.app.data.locale

/** The language tags the app has been asked to use (the per-app setting). Empty means "follow the device". */
interface ApplicationLocaleStore {
    fun get(): List<String>

    /** Must be called on the main thread: it can recreate the visible activity. */
    fun set(languageTags: List<String>)
}

/** The phone's own language list, in priority order, ignoring any per-app override. */
interface SystemLocaleSource {
    fun languageTags(): List<String>
}

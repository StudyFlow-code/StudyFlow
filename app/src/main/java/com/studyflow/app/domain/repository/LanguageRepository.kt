package com.studyflow.app.domain.repository

import com.studyflow.app.domain.model.AppLanguage

/**
 * The app's language. When the user has not chosen one, the app follows the device language if it
 * is supported and uses English otherwise. Any picker UI talks to this interface.
 *
 * Changing the language recreates the visible activity, so screens simply read the new value.
 */
interface LanguageRepository {
    /** The language the user picked, or null while the app follows the device language. */
    fun chosenLanguage(): AppLanguage?

    /** The language the app actually uses right now. */
    fun effectiveLanguage(): AppLanguage

    /** Picks [language], or goes back to following the device when it is null. Call on the main thread. */
    fun chooseLanguage(language: AppLanguage?)
}

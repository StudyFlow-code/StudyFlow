package com.studyflow.app.data.repository

import com.studyflow.app.data.locale.ApplicationLocaleStore
import com.studyflow.app.data.locale.SystemLocaleSource
import com.studyflow.app.domain.model.AppLanguage
import com.studyflow.app.domain.repository.LanguageRepository

/**
 * Stores nothing itself: the per-app locale lives in [ApplicationLocaleStore] (AppCompat / the system),
 * which survives app restarts. Unsupported or unknown stored values are treated as "not chosen".
 */
class DefaultLanguageRepository(
    private val store: ApplicationLocaleStore,
    private val systemLocales: SystemLocaleSource,
) : LanguageRepository {

    override fun chosenLanguage(): AppLanguage? = store.get().firstNotNullOfOrNull { AppLanguage.fromTag(it) }

    override fun effectiveLanguage(): AppLanguage =
        chosenLanguage() ?: AppLanguage.fromDeviceLocales(systemLocales.languageTags())

    override fun chooseLanguage(language: AppLanguage?) {
        store.set(listOfNotNull(language?.languageTag))
    }
}

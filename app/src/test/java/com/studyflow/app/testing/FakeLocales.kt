package com.studyflow.app.testing

import com.studyflow.app.data.locale.ApplicationLocaleStore
import com.studyflow.app.data.locale.SystemLocaleSource
import com.studyflow.app.domain.model.AppLanguage
import com.studyflow.app.domain.repository.LanguageRepository

class FakeApplicationLocaleStore(var tags: List<String> = emptyList()) : ApplicationLocaleStore {
    override fun get(): List<String> = tags
    override fun set(languageTags: List<String>) {
        tags = languageTags
    }
}

class FakeSystemLocaleSource(var tags: List<String> = listOf("en-US")) : SystemLocaleSource {
    override fun languageTags(): List<String> = tags
}

class FakeLanguageRepository(private var chosen: AppLanguage? = null) : LanguageRepository {
    override fun chosenLanguage(): AppLanguage? = chosen
    override fun effectiveLanguage(): AppLanguage = chosen ?: AppLanguage.Fallback
    override fun chooseLanguage(language: AppLanguage?) {
        chosen = language
    }
}

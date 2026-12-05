package com.studyflow.app.data.repository

import com.studyflow.app.domain.model.AppLanguage
import com.studyflow.app.testing.FakeApplicationLocaleStore
import com.studyflow.app.testing.FakeSystemLocaleSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DefaultLanguageRepositoryTest {

    private val store = FakeApplicationLocaleStore()
    private val system = FakeSystemLocaleSource()
    private val repository = DefaultLanguageRepository(store, system)

    @Test
    fun followsASupportedDeviceLanguageUntilTheUserChooses() {
        system.tags = listOf("fr-FR", "en-US")

        assertNull(repository.chosenLanguage())
        assertEquals(AppLanguage.French, repository.effectiveLanguage())
    }

    @Test
    fun usesEnglishWhenTheDeviceLanguageIsNotSupported() {
        system.tags = listOf("de-DE", "es-ES")

        assertNull(repository.chosenLanguage())
        assertEquals(AppLanguage.English, repository.effectiveLanguage())
    }

    @Test
    fun choosingALanguageStoresItsTagAndOverridesTheDevice() {
        system.tags = listOf("fr-FR")

        repository.chooseLanguage(AppLanguage.Arabic)

        assertEquals(listOf("ar"), store.tags)
        assertEquals(AppLanguage.Arabic, repository.chosenLanguage())
        assertEquals(AppLanguage.Arabic, repository.effectiveLanguage())
    }

    @Test
    fun choosingNullGoesBackToFollowingTheDevice() {
        system.tags = listOf("fr-FR")
        repository.chooseLanguage(AppLanguage.English)

        repository.chooseLanguage(null)

        assertEquals(emptyList<String>(), store.tags)
        assertNull(repository.chosenLanguage())
        assertEquals(AppLanguage.French, repository.effectiveLanguage())
    }

    @Test
    fun aChoiceSurvivesANewRepositoryOverTheSameStore() {
        repository.chooseLanguage(AppLanguage.French)

        val afterRestart = DefaultLanguageRepository(store, system)

        assertEquals(AppLanguage.French, afterRestart.chosenLanguage())
    }

    @Test
    fun anUnsupportedStoredLanguageCountsAsNotChosen() {
        store.tags = listOf("de")
        system.tags = listOf("ar-MA")

        assertNull(repository.chosenLanguage())
        assertEquals(AppLanguage.Arabic, repository.effectiveLanguage())
    }

    @Test
    fun usesTheFirstSupportedStoredLanguage() {
        store.tags = listOf("de", "fr-CA", "ar")

        assertEquals(AppLanguage.French, repository.chosenLanguage())
    }
}

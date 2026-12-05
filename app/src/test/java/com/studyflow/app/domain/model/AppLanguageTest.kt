package com.studyflow.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppLanguageTest {

    @Test
    fun supportsExactlyEnglishFrenchAndArabic() {
        assertEquals(listOf("en", "fr", "ar"), AppLanguage.entries.map { it.languageTag })
    }

    @Test
    fun englishIsTheFallback() {
        assertEquals(AppLanguage.English, AppLanguage.Fallback)
    }

    @Test
    fun readsPlainAndRegionalTags() {
        assertEquals(AppLanguage.English, AppLanguage.fromTag("en"))
        assertEquals(AppLanguage.English, AppLanguage.fromTag("en-US"))
        assertEquals(AppLanguage.French, AppLanguage.fromTag("fr-MA"))
        assertEquals(AppLanguage.French, AppLanguage.fromTag("fr_CA"))
        assertEquals(AppLanguage.Arabic, AppLanguage.fromTag("ar"))
        assertEquals(AppLanguage.Arabic, AppLanguage.fromTag("ar-MA"))
    }

    @Test
    fun ignoresCaseAndSpaces() {
        assertEquals(AppLanguage.Arabic, AppLanguage.fromTag(" AR-ma "))
    }

    @Test
    fun rejectsUnsupportedOrEmptyTags() {
        assertNull(AppLanguage.fromTag("de"))
        assertNull(AppLanguage.fromTag("es-ES"))
        assertNull(AppLanguage.fromTag(""))
        assertNull(AppLanguage.fromTag("english"))
    }

    @Test
    fun deviceLanguageIsUsedWhenSupported() {
        assertEquals(AppLanguage.French, AppLanguage.fromDeviceLocales(listOf("fr-FR")))
        assertEquals(AppLanguage.Arabic, AppLanguage.fromDeviceLocales(listOf("ar-MA", "en")))
    }

    @Test
    fun usesTheFirstSupportedDeviceLanguageInPriorityOrder() {
        assertEquals(AppLanguage.French, AppLanguage.fromDeviceLocales(listOf("de-DE", "fr-CA", "en-US")))
        assertEquals(AppLanguage.English, AppLanguage.fromDeviceLocales(listOf("en-GB", "fr")))
    }

    @Test
    fun fallsBackToEnglishWhenNothingIsSupportedOrKnown() {
        assertEquals(AppLanguage.English, AppLanguage.fromDeviceLocales(listOf("de-DE", "es", "zh-CN")))
        assertEquals(AppLanguage.English, AppLanguage.fromDeviceLocales(emptyList()))
    }
}

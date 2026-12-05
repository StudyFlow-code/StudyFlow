package com.studyflow.app.domain.model

/**
 * The languages StudyFlow supports. English is the fallback for anything else.
 * Pure Kotlin on purpose: the selection rules are unit-tested without Android.
 */
enum class AppLanguage(val languageTag: String) {
    English("en"),
    French("fr"),
    Arabic("ar"),
    ;

    companion object {
        val Fallback: AppLanguage = English

        /** Maps a BCP-47 tag such as "fr", "fr-MA" or "ar_MA" to a supported language, or null. */
        fun fromTag(tag: String): AppLanguage? {
            val language = tag.trim().substringBefore('-').substringBefore('_').lowercase()
            return entries.firstOrNull { it.languageTag == language }
        }

        /**
         * Picks the language to show when the user has not chosen one: the first device language
         * (in the phone's priority order) that StudyFlow supports, otherwise English.
         */
        fun fromDeviceLocales(deviceLanguageTags: List<String>): AppLanguage =
            deviceLanguageTags.firstNotNullOfOrNull(::fromTag) ?: Fallback
    }
}

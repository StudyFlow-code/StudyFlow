package com.studyflow.app.data.locale

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.LocaleManagerCompat
import androidx.core.os.LocaleListCompat

/**
 * Uses AppCompat's documented per-app language API. On Android 13+ it forwards to the system
 * LocaleManager; on Android 8-12 AppCompat applies and (via `autoStoreLocales`) saves the choice.
 */
object AppCompatApplicationLocaleStore : ApplicationLocaleStore {
    override fun get(): List<String> = AppCompatDelegate.getApplicationLocales().toTags()

    override fun set(languageTags: List<String>) {
        AppCompatDelegate.setApplicationLocales(
            LocaleListCompat.forLanguageTags(languageTags.joinToString(",")),
        )
    }
}

class AndroidSystemLocaleSource(private val context: Context) : SystemLocaleSource {
    override fun languageTags(): List<String> =
        LocaleManagerCompat.getSystemLocales(context).toTags()
}

private fun LocaleListCompat.toTags(): List<String> =
    (0 until size()).mapNotNull { get(it)?.toLanguageTag() }

package com.studyflow.app.config

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Cheap guards for the build/manifest settings that per-app language depends on. The CI workflow
 * additionally checks the locale config that the build really generates.
 * Gradle runs unit tests with the module directory (app/) as the working directory.
 */
class LanguageConfigurationTest {

    private fun text(path: String): String = File(path).also { assertTrue("Missing $path", it.isFile) }.readText()

    @Test
    fun manifestEnablesAutoStoreLocalesForAndroid12AndLower() {
        val manifest = text("src/main/AndroidManifest.xml")

        assertTrue(manifest.contains("androidx.appcompat.app.AppLocalesMetadataHolderService"))
        assertTrue(Regex("""android:name="autoStoreLocales"\s+android:value="true"""").containsMatchIn(manifest))
    }

    @Test
    fun localeConfigIsGeneratedForEnglishFrenchAndArabic() {
        val gradle = text("build.gradle.kts")

        assertTrue(gradle.contains("generateLocaleConfig = true"))
        assertTrue(gradle.contains("""localeFilters += listOf("en", "fr", "ar")"""))
        assertTrue(text("src/main/res/resources.properties").contains("unqualifiedResLocale=en-US"))
    }

    @Test
    fun frenchAndArabicResourceFoldersExistSoTheyAppearInTheGeneratedLocaleConfig() {
        listOf("fr", "ar").forEach {
            assertTrue(text("src/main/res/values-$it/strings.xml").contains("""name="app_name">StudyFlow<"""))
        }
    }

    @Test
    fun noManualLocaleConfigExistsBecauseItBreaksTheGeneratedOne() {
        assertTrue(!File("src/main/res/xml/locale_config.xml").exists())
        assertTrue(!text("src/main/AndroidManifest.xml").contains("android:localeConfig"))
    }

    @Test
    fun mainActivityExtendsAppCompatActivity() {
        val activity = text("src/main/java/com/studyflow/app/MainActivity.kt")

        assertTrue(activity.contains("class MainActivity : AppCompatActivity()"))
    }

    @Test
    fun activityThemeDescendsFromAnAppCompatTheme() {
        listOf("src/main/res/values/themes.xml", "src/main/res/values-night/themes.xml").forEach {
            assertTrue("$it must use an AppCompat parent", text(it).contains("parent=\"Theme.AppCompat."))
        }
    }
}

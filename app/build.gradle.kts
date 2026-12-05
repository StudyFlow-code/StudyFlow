plugins {
    alias(libs.plugins.android.application)
    // AGP 9 has built-in Kotlin support, so no separate kotlin-android plugin is applied.
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.studyflow.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.studyflow.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            // Phase 0 never produces a release build. Shrinking is enabled so the
            // release configuration is exercised early. No signing is configured:
            // signing belongs to Phase 6 and needs the project owner's approval.
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        // The system language picker (Android 13+) lists the languages found in the app's resources.
        generateLocaleConfig = true
        // StudyFlow supports English, French and Arabic. Filtering also drops unused library translations.
        localeFilters += listOf("en", "fr", "ar")
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    // Required by Android's documented per-app language support (AppCompatDelegate.setApplicationLocales),
    // see docs/adr/0002-per-app-language.md.
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

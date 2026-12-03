// Top-level build file. Plugins are declared here (apply false) so that every
// module uses the same version, which comes from gradle/libs.versions.toml.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

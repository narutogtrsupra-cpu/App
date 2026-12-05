// Top-level build file. Plugins are declared here (apply false) so every module
// resolves the same versions from gradle/libs.versions.toml.
//
// NOTE: AGP 9 has built-in Kotlin, so there is intentionally NO
// org.jetbrains.kotlin.android plugin here.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
}

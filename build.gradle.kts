// The root build file only declares which plugins the modules may use.
// "apply false" means: put them on the classpath, but do not apply them here.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

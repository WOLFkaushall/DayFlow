// Project-level build.gradle.kts
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    // ADD THIS LINE:
    id("com.google.gms.google-services") version "4.4.0" apply false
}
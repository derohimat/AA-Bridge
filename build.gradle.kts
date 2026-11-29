plugins {
    id("com.android.application") version "9.5.3" apply false
    id("com.android.library") version "9.5.3" apply false
    // AGP 9 compiles Kotlin itself (built-in Kotlin); this plugin pins the Kotlin/Compose compiler version.
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}

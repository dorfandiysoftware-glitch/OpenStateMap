buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        // Same pin as our other Compose + Material 3 Expressive apps: AGP 8.7.3's bundled R8 mis-compiles some large classes.
        classpath("com.android.tools:r8:8.9.35")
    }
}

plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
}

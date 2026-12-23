plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.multiplatformWatchos)
}

// Test-only: the fakes and fixtures of the book episodes that every module's tests share. Depend on it from a test source set.
kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.episodes.testing"
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            api(projects.core.episodes)
            implementation(projects.core.model)
            implementation(projects.core.utils)

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}

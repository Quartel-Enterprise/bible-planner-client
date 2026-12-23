plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.multiplatformWatchos)
}

// Test-only: the fake episode player and its session that every module's tests share. Depend on it from a test source set.
kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.chapterlistening.testing"
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            api(projects.core.chapterListening)
            implementation(projects.core.episodes)
            implementation(projects.core.episodes.testing)
            implementation(projects.core.model)
            implementation(projects.core.utils)

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}

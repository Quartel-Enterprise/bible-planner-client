plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.multiplatformWatchos)
}

// Test-only: in-memory fakes of the sync pipeline that every module's tests share. Depend on it from
// a test source set.
kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.sync.testing"
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            api(projects.core.sync)

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}

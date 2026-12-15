plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
}

// Test-only: ViewModelTestStore, which clears the ViewModels and waits for their work before the main dispatcher is
// reset (see docs/testing/fakes-and-coroutines.md). Depend on it from a test source set.
kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.presentation.testing"
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.test)
            api(libs.androidx.lifecycle.viewmodel)
        }
    }
}

plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.multiplatformWatchos)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.presentation"
        withHostTest {}
    }
    jvm()
    sourceSets {
        commonMain.dependencies {
            api(libs.androidx.lifecycle.viewmodel)
            api(libs.kotlinx.coroutines.core)
            // Why: UiEvent carries its EventAnalytics, and TrackedViewModel tracks it through TrackEvent.
            api(projects.core.provider.analytics)
            implementation(libs.kermit)
            // Why: getSavedStateHandleOrEmpty, the Koin helper of the ViewModels that keep a saved state.
            api(libs.androidx.lifecycle.viewmodelSavedstate)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

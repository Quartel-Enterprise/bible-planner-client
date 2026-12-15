plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.verse.annotations"
        withHostTest {}
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.utils)
            // Why: the stateWatcher and actionWatcher the SwiftUI screen and the React web app observe.
            api(projects.core.presentation)

            // Core
            implementation(projects.core.books)
            implementation(projects.core.date)
            implementation(projects.core.model)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.platform)
            implementation(projects.core.verseAnnotations)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)

            // Date
            implementation(libs.kotlinx.datetime)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

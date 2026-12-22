plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.verse.addnote"
        withHostTest {}
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Why: the stateWatcher the SwiftUI note sheet observes, see native-ui-migration.md.
            api(projects.core.presentation)

            // Core
            implementation(projects.core.books)
            implementation(projects.core.model)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.utils)
            implementation(projects.core.verseAnnotations)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)

            implementation(libs.kotlinx.coroutines.core)

            // Logger
            implementation(libs.kermit)
        }

        commonTest.dependencies {
            implementation(projects.core.presentation.testing)
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

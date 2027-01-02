plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.chapterstudy"
        withHostTest {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Why: the stateWatcher the SwiftUI and React chapter studies observe, see native-ui-migration.md.
            api(projects.core.presentation)

            // Core
            implementation(projects.core.aiContentReport)
            implementation(projects.core.chapterStudy)
            implementation(projects.core.books)
            api(projects.core.connection)
            implementation(projects.core.model)
            implementation(projects.core.utils)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.billing)
            implementation(projects.core.provider.platform)
            implementation(projects.core.user)
            implementation(projects.core.studyUnlock)

            // Connectivity
            implementation(libs.quare.connectivity)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)

            // Shared fakes
            implementation(projects.core.chapterStudy.testing)
        }
    }
}

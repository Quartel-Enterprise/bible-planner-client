
plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.bundledStrings)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.daystudy"
        withHostTest {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Why: the stateWatcher and actionWatcher the SwiftUI and React day studies observe, see native-ui-migration.md.
            api(projects.core.presentation)

            // Core
            implementation(projects.core.aiContentReport)
            implementation(projects.core.chapterStudy)
            implementation(projects.core.dayStudy)
            api(projects.core.connection)
            implementation(projects.core.model)
            implementation(projects.core.utils)
            implementation(projects.core.books)
            implementation(projects.core.plan)
            implementation(projects.core.user)
            implementation(projects.core.provider.dataStore)
            implementation(projects.core.provider.billing)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.platform)
            implementation(projects.core.remoteConfig)
            implementation(projects.core.studyUnlock)

            // Connectivity
            implementation(libs.quare.connectivity)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)

            // Logging
            implementation(libs.kermit)
        }

        commonTest.dependencies {
            // Why: ViewModelTestStore, for the ViewModel tests.
            implementation(projects.core.presentation.testing)
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.kotlinx.datetime)
            implementation(projects.core.date)
            implementation(projects.core.provider.language)

            // Shared fakes
            implementation(projects.core.books.testing)
            implementation(projects.core.dayStudy.testing)
            implementation(projects.core.plan.testing)
        }
    }
}

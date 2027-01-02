
plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.bibleplanner.kotlin.bundledStrings)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.chat"
        withHostTest {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Why: the stateWatcher and actionWatcher the SwiftUI chat and the React web app (through ChatPresenter)
            // observe, see native-ui-migration.md.
            api(projects.core.presentation)

            // Core
            api(projects.core.connection)
            implementation(projects.core.aiContentReport)
            implementation(projects.core.clear)
            implementation(projects.core.model)
            implementation(projects.core.utils)
            implementation(projects.core.books)
            implementation(projects.core.date)
            implementation(projects.core.dayStudy)
            implementation(projects.core.sync)
            implementation(projects.core.user)
            implementation(projects.core.provider.language)
            implementation(projects.core.provider.dataStore)
            implementation(projects.core.provider.room)
            implementation(projects.core.provider.supabase)
            implementation(projects.core.provider.billing)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.platform)

            // DataStore
            implementation(libs.datastore)
            implementation(libs.datastore.preferences)

            // Supabase
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.functions)
            implementation(libs.supabase.postgrest)
            implementation(libs.supabase.realtime)

            // Ktor
            implementation(libs.ktor.client.core)

            // Serialization
            implementation(libs.kotlinx.serialization.json)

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
            implementation(projects.core.plan)
            implementation(libs.kotlinx.coroutines.test)

            // Shared fakes
            implementation(projects.core.books.testing)
            implementation(projects.core.dayStudy.testing)
            implementation(projects.core.plan.testing)
            implementation(projects.core.provider.supabase.testing)
        }
    }
}

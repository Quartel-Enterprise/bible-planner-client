plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.multiplatformWatchos)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.episodes"
        withHostTest {}
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            implementation(projects.core.clear)
            implementation(projects.core.connection)
            implementation(projects.core.date)
            implementation(projects.core.model)
            implementation(projects.core.proStatus)
            implementation(projects.core.remoteConfig)
            implementation(projects.core.sync)
            implementation(projects.core.user)
            implementation(projects.core.utils)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.appCheck)
            implementation(projects.core.provider.dataStore)
            implementation(projects.core.provider.room)
            implementation(projects.core.provider.supabase)

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)

            // Supabase, for the episode access function and the synced listening progress
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.functions)
            implementation(libs.supabase.postgrest)
            implementation(libs.supabase.realtime)

            // Connectivity, to tell a device with no network from a server that does not answer
            implementation(libs.quare.connectivity)

            // Network, for the timeline the Worker serves
            implementation(libs.ktor.client.core)
            implementation(libs.kotlinx.serialization.json)

            // Files, for the episodes downloaded for offline
            implementation(libs.kotlinx.io.core)

            // DataStore, for a vote kept while the person signs in
            implementation(libs.datastore.preferences)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)

            // Logging
            implementation(libs.kermit)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)

            // Shared fakes
            implementation(projects.core.episodes.testing)
            implementation(projects.core.provider.dataStore.testing)
            implementation(projects.core.provider.room.testing)
        }

        androidMain.dependencies {
            implementation(libs.koin.android)
        }

        jvmTest.dependencies {
            // A Supabase client and the Worker requests over a mock engine
            implementation(libs.ktor.client.mock)
            implementation(libs.supabase.auth)

            // Shared fakes
            implementation(projects.core.provider.supabase.testing)
        }
    }
}

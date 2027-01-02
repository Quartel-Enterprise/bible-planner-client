plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.multiplatformWatchos)
}

// The watch screens' logic, shared by Wear OS and watchOS. No ViewModel types here: each app wraps the presenters.
kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.watch"
        withHostTest {}
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            implementation(projects.core.model)
            implementation(projects.core.books)
            implementation(projects.core.chapterListening)
            implementation(projects.core.plan)
            implementation(projects.core.date)
            implementation(projects.core.dayStudy)
            implementation(projects.core.devices)
            // Why: the connect screen's state lists the test accounts, which both watch apps draw.
            api(projects.core.devSignIn)
            implementation(projects.core.episodes)
            implementation(projects.core.proStatus)
            api(projects.core.sync)
            implementation(projects.core.todayReading)
            implementation(projects.core.user)
            implementation(projects.core.utils)
            implementation(projects.core.watchLink)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.language)
            implementation(projects.core.provider.room)

            // Connectivity
            implementation(libs.quare.connectivity)

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)

            // Date
            implementation(libs.kotlinx.datetime)

            // Supabase
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.auth)
            implementation(libs.supabase.realtime)

            // DataStore
            implementation(libs.datastore)
            implementation(libs.datastore.preferences)

            // Logging
            implementation(libs.kermit)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)

            // Shared fakes
            implementation(projects.core.books.testing)
            implementation(projects.core.chapterListening.testing)
            implementation(projects.core.episodes.testing)
            implementation(projects.core.plan.testing)
            implementation(projects.core.sync.testing)
            implementation(projects.core.provider.dataStore.testing)
        }

        jvmTest.dependencies {
            // A Supabase client over a mock engine
            implementation(libs.ktor.client.mock)
        }
    }
}

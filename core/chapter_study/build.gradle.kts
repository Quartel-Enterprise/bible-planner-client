plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.chapterstudy"
        withHostTest {}
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            implementation(projects.core.backgroundWork)
            implementation(projects.core.books)
            implementation(projects.core.clear)
            implementation(projects.core.dayStudy)
            api(projects.core.connection)
            implementation(projects.core.model)
            implementation(projects.core.proStatus)
            implementation(projects.core.user)
            implementation(projects.core.utils)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.dataStore)
            implementation(projects.core.provider.language)
            implementation(projects.core.provider.room)
            implementation(projects.core.provider.supabase)

            // DataStore
            implementation(libs.datastore.preferences)

            // Connectivity
            implementation(libs.quare.connectivity)

            // Supabase
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.functions)

            // Serialization
            implementation(libs.kotlinx.serialization.json)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)

            // Logging
            implementation(libs.kermit)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)

            // Shared fakes
            implementation(projects.core.books.testing)
            implementation(projects.core.chapterStudy.testing)
            implementation(projects.core.provider.dataStore.testing)
            implementation(projects.core.provider.supabase.testing)
        }
        jvmTest.dependencies {
            implementation(libs.androidx.room.runtime)
            implementation(libs.androidx.sqlite.bundled)
        }
    }
}

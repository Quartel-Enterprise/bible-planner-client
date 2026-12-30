plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.testertools"
        withHostTest {}
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            implementation(projects.core.model)
            api(projects.core.presentation)
            implementation(projects.core.chapterListening)
            implementation(projects.core.clear)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.supabase)
            implementation(projects.core.user)
            implementation(projects.core.utils)

            // Connectivity
            implementation(libs.quare.connectivity)

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)

            // Supabase
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.functions)

            // Ktor
            implementation(libs.ktor.client.core)

            // Serialization
            implementation(libs.kotlinx.serialization.json)

            // Logging
            implementation(libs.kermit)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)

            // The clock ListeningDateProvider takes
            implementation(projects.core.date)
            implementation(libs.kotlinx.datetime)
        }

        jvmTest.dependencies {
            // A Supabase client over a mock engine
            implementation(libs.ktor.client.mock)

            // The session FreshSessionRunner renews
            implementation(libs.supabase.auth)
        }
    }
}

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.covers"
        withHostTest {}
    }

    jvm()

    // Why: Android and the JVM compress the files with the same classes of Java.
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("jvmAndAndroid") {
                withJvm()
                withCompilations { compilation -> compilation.target.name == "android" }
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            // Core
            api(projects.core.books)
            api(projects.core.model)
            implementation(projects.core.date)
            // Why: the slug each book's files are named by, which the episodes read too.
            implementation(projects.core.episodes)
            implementation(projects.core.remoteConfig)
            implementation(projects.core.utils)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.appCheck)
            implementation(projects.core.provider.dataStore)
            implementation(projects.core.provider.room)
            implementation(projects.core.provider.supabase)

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)

            // Supabase, for the function that says where the files are
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.functions)

            // Network, for the files the Worker serves
            implementation(libs.ktor.client.core)
            implementation(libs.kotlinx.serialization.json)

            // Files, for the covers kept on the device
            implementation(libs.kotlinx.io.core)

            // DataStore, for the animations' switch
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
            implementation(projects.core.books.testing)
            implementation(projects.core.covers.testing)
            implementation(projects.core.provider.dataStore.testing)
            implementation(projects.core.provider.room.testing)
        }

        androidMain.dependencies {
            implementation(libs.koin.android)
        }

        jvmTest.dependencies {
            // The function and the Worker over a mock engine
            implementation(libs.ktor.client.mock)
            implementation(libs.supabase.auth)

            // Shared fakes
            implementation(projects.core.provider.supabase.testing)
        }
    }
}

import com.bibleplanner.buildlogic.addWatchosTargets
import com.bibleplanner.buildlogic.configureKotlinJvmTarget

// The Kotlin framework of the Apple Watch app: see docs/architecture/watchos-app.md.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    addWatchosTargets(project).forEach { watchTarget ->
        watchTarget.binaries.framework {
            baseName = "WatchShared"
            isStatic = true
        }
    }

    // Why: only for the test of the Koin graph, which reads the constructors by reflection.
    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            implementation(projects.core.books)
            implementation(projects.core.chapterListening)
            implementation(projects.core.date)
            implementation(projects.core.dayStudy)
            implementation(projects.core.devices)
            implementation(projects.core.episodes)
            implementation(projects.core.model)
            implementation(projects.core.network)
            implementation(projects.core.plan)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.appCheck)
            implementation(projects.core.provider.crashlytics)
            implementation(projects.core.provider.dataStore)
            implementation(projects.core.provider.language)
            implementation(projects.core.provider.room)
            implementation(projects.core.provider.supabase)
            implementation(projects.core.remoteConfig)
            implementation(projects.core.search)
            implementation(projects.core.sync)
            implementation(projects.core.user)
            implementation(projects.core.utils)
            implementation(projects.core.utils.jsonReader)
            implementation(projects.core.watch)
            implementation(projects.core.watchLink)
            implementation(libs.quare.connectivity)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
        }

        watchosMain.dependencies {
            // The database's builder
            implementation(libs.androidx.room.runtime)

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)

            // Logging
            implementation(libs.kermit)
        }

        jvmTest.dependencies {
            implementation(libs.kotlin.test.junit)
            implementation(libs.koin.test)
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.functions)
            implementation(libs.androidx.room.runtime)
            implementation(libs.ktor.client.core)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.io.core)
        }
    }
}

configureKotlinJvmTarget()

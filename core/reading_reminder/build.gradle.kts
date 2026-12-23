plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.readingreminder"
        withHostTest {}
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            implementation(projects.core.books)
            implementation(projects.core.date)
            implementation(projects.core.model)
            implementation(projects.core.plan)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.dataStore)
            implementation(projects.core.provider.language)
            api(projects.core.provider.platform)
            implementation(projects.core.utils)

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)

            // Data Store
            implementation(libs.datastore)
            implementation(libs.datastore.preferences)

            // Date
            implementation(libs.kotlinx.datetime)

            // Logging
            implementation(libs.kermit)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)

            // Shared fakes
            implementation(projects.core.books.testing)
            implementation(projects.core.plan.testing)
            implementation(projects.core.provider.dataStore.testing)
        }
        jvmTest.dependencies {
            // The DAOs behind UpdateDayReadStatusUseCase, which has no interface to fake
            implementation(projects.core.provider.room)
        }
    }
}

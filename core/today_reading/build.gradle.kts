plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.multiplatformWatchos)
}

// The day's reading as a glance shows it, with no screen of its own: the watches' tiles and complications, and the widgets.
kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.todayreading"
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

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)

            // Date
            implementation(libs.kotlinx.datetime)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)

            // Shared fakes
            implementation(projects.core.books.testing)
            implementation(projects.core.plan.testing)
            implementation(projects.core.provider.dataStore.testing)
        }
    }
}

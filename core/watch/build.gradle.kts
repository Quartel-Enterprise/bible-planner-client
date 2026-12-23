plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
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
            implementation(projects.core.plan)
            implementation(projects.core.date)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.room)

            // Connectivity
            implementation(libs.quare.connectivity)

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
        }
    }
}

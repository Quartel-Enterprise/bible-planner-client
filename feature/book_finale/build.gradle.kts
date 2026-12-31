plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.bookfinale"
        withHostTest {}
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            implementation(projects.core.books)
            implementation(projects.core.covers)
            implementation(projects.core.model)
            api(projects.core.presentation)
            implementation(projects.core.provider.analytics)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)

            // The scope the finale is stored as seen in
            implementation(projects.core.utils)

            // Shared fakes
            implementation(projects.core.books.testing)
            implementation(projects.core.covers.testing)
            implementation(projects.core.presentation.testing)
        }
    }
}

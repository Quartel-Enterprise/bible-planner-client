plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.bundledStrings)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.episodes"
        withHostTest {}
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            api(projects.core.connection)
            implementation(projects.core.books)
            api(projects.core.search)
            implementation(projects.core.chapterListening)
            implementation(projects.core.covers)
            implementation(projects.core.episodes)
            implementation(projects.core.model)
            implementation(projects.core.plan)
            api(projects.core.presentation)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.billing)
            implementation(projects.core.provider.language)
            implementation(projects.core.provider.platform)
            implementation(projects.core.user)
            implementation(projects.core.utils)

            // Coroutines
            implementation(libs.kermit)
            implementation(libs.kotlinx.coroutines.core)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)
        }
        commonTest.dependencies {
            // Why: ViewModelTestStore, for the ViewModel tests.
            implementation(projects.core.presentation.testing)
            implementation(projects.core.books.testing)
            implementation(projects.core.chapterListening.testing)
            implementation(projects.core.episodes.testing)
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

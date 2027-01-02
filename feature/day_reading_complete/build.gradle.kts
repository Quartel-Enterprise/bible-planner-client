plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.dayreadingcomplete"
        withHostTest {}
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            implementation(projects.core.books)
            implementation(projects.core.plan)
            implementation(projects.core.model)
            api(projects.core.presentation)
            implementation(projects.core.dayStudy)
            implementation(projects.core.preferences.studySuggestion)
            implementation(projects.core.utils)
            implementation(projects.core.date)
            implementation(projects.core.user)
            implementation(projects.core.provider.language)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.billing)
            implementation(projects.core.provider.platform)
            implementation(projects.core.readingReminder)
            implementation(projects.core.review)
            implementation(projects.core.studyUnlock)

            // Connectivity
            implementation(libs.quare.connectivity)

            // Logging
            implementation(libs.kermit)

            // DateTime
            implementation(libs.kotlinx.datetime)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(projects.core.remoteConfig)

            // Shared fakes
            implementation(projects.core.books.testing)
            implementation(projects.core.dayStudy.testing)
        }
    }
}

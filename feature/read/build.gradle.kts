plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.read"
        withHostTest {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            api(projects.core.books)
            api(projects.core.connection)
            implementation(projects.core.covers)
            implementation(projects.core.model)
            api(projects.core.presentation)
            implementation(projects.core.plan)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.platform)
            implementation(projects.core.provider.room)
            implementation(projects.core.loginNudge)
            implementation(projects.core.review)
            implementation(projects.core.provider.dataStore)
            implementation(projects.core.verseAnnotations)
            implementation(projects.core.utils)
            implementation(projects.core.dayStudy)
            implementation(projects.core.chapterStudy)
            implementation(projects.core.studyUnlock)
            implementation(projects.core.chapterListening)
            implementation(projects.core.user)
            implementation(projects.core.sync)
            implementation(projects.core.preferences.studySuggestion)

            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)

            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kermit)

            // DataStore
            implementation(libs.datastore.preferences)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(projects.core.date)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.kotlinx.datetime)

            // Shared fakes
            implementation(projects.core.books.testing)
            implementation(projects.core.covers.testing)
            implementation(projects.core.plan.testing)
            implementation(projects.core.provider.dataStore.testing)
            implementation(projects.core.provider.room.testing)
            implementation(projects.core.chapterStudy.testing)
        }
    }
}

plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.day"
        withHostTest {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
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
            implementation(projects.core.utils)
            implementation(projects.core.date)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.platform)
            implementation(projects.core.provider.room)
            implementation(projects.core.provider.billing)
            implementation(projects.core.loginNudge)

            // DateTime
            implementation(libs.kotlinx.datetime)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)

            // Kermit
            implementation(libs.kermit)
        }
        commonTest.dependencies {
            // Why: ViewModelTestStore, for the ViewModel tests.
            implementation(projects.core.presentation.testing)
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(projects.core.remoteConfig)

            // Shared fakes
            implementation(projects.core.books.testing)
            implementation(projects.core.dayStudy.testing)
            implementation(projects.core.plan.testing)
        }

        jvmTest.dependencies {
            implementation(libs.androidx.room.runtime)
            implementation(libs.androidx.sqlite.bundled)
        }
    }
}

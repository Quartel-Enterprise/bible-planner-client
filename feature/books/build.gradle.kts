plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.books"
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
            implementation(projects.core.covers)
            api(projects.core.search)
            implementation(projects.core.model)
            api(projects.core.presentation)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.loginNudge)
            implementation(projects.core.provider.language)
            implementation(projects.core.utils)

            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)

            // Shared fakes
            implementation(projects.core.books.testing)
            implementation(projects.core.covers.testing)
        }
    }
}

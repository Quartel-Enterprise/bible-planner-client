plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.bundledFiles)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.verse.share"
        withHostTest {}
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            implementation(projects.core.books)
            implementation(projects.core.image)
            implementation(projects.core.model)
            api(projects.core.presentation)
            implementation(projects.core.plan)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.billing)
            implementation(projects.core.provider.platform)
            implementation(projects.core.utils)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)

            implementation(libs.kotlinx.coroutines.core)

            // FileKit
            implementation(libs.filekit.core)
        }

        iosMain.dependencies {
            // Why: ShareImageGallery saves the share card to the photo library.
            implementation(libs.filekit.dialogs)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

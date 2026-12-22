plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.bundledFiles)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.mobileapp"
        withHostTest {}
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.model)
            api(projects.core.presentation)
            implementation(projects.core.provider.analytics)
            api(projects.core.provider.platform)

            implementation(libs.kotlinx.coroutines.core)

            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(projects.core.provider.language)
            implementation(projects.core.utils)
        }
    }
}

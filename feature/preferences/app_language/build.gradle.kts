plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.applanguage"
        withHostTest {}
    }

    jvm()

    sourceSets {
        androidMain.dependencies {
            // Why: ComponentActivity, which a language change recreates.
            implementation(libs.androidx.activity.ktx)
        }

        commonMain.dependencies {
            // Core
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.platform)
            implementation(projects.core.provider.language)
            implementation(projects.core.model)
            api(projects.core.presentation)
            implementation(projects.core.user)
            implementation(projects.core.utils)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)

            // Data Store
            implementation(libs.datastore)
            implementation(libs.datastore.preferences)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

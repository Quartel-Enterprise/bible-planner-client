plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.bundledStrings)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.reportaicontent"
        withHostTest {}
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            // Why: the report's reasons and failures are in the state every UI draws.
            api(projects.core.aiContentReport)
            api(projects.core.presentation)
            implementation(projects.core.model)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.utils)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)
        }

        commonTest.dependencies {
            implementation(projects.core.presentation.testing)
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

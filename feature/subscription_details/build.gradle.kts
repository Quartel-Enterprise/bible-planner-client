plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.subscriptiondetails"
        withHostTest {}
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.date)
            implementation(projects.core.model)
            api(projects.core.presentation)
            implementation(projects.core.provider.ads)
            implementation(projects.core.provider.billing)
            implementation(projects.core.provider.platform)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)

            implementation(libs.quare.connectivity)

            // Date
            implementation(libs.kotlinx.datetime)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(projects.core.provider.ads.testing)
        }
    }
}

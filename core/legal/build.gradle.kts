plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.legal"
        withHostTest {}
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            api(projects.core.model)
            api(projects.core.utils)
            implementation(projects.core.date)
            implementation(projects.core.provider.language)
            implementation(projects.core.provider.platform)

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)

            // Network, for the Markdown the site serves
            implementation(libs.ktor.client.core)
            implementation(libs.kotlinx.serialization.json)

            // Files, for the texts kept on the device
            implementation(libs.kotlinx.io.core)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)

            // Logging
            implementation(libs.kermit)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }

        androidMain.dependencies {
            implementation(libs.koin.android)
        }

        jvmTest.dependencies {
            // The site over a mock engine
            implementation(libs.ktor.client.mock)
        }
    }
}

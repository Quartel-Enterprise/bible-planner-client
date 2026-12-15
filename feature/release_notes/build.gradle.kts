import com.codingfeline.buildkonfig.compiler.FieldSpec

plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.bundledFiles)
    alias(libs.plugins.buildkonfig)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.release_notes"
        withHostTest {}
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            api(projects.core.presentation)
            implementation(projects.core.model)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.language)
            implementation(projects.core.provider.platform)
            implementation(projects.core.provider.room)
            implementation(projects.core.utils)
            implementation(projects.core.utils.jsonReader)
            implementation(projects.core.date)

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)

            // DateTime
            implementation(libs.kotlinx.datetime)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)

            // Ktor
            implementation(libs.ktor.client.core)

            // Room
            implementation(libs.androidx.room.runtime)

            // Serialization
            implementation(libs.kotlinx.serialization.json)

            // Logging
            implementation(libs.kermit)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(projects.core.provider.room.testing)
        }

        jvmTest.dependencies {
            implementation(libs.ktor.client.mock)
        }
    }
}

buildkonfig {
    packageName = "com.quare.bibleplanner.feature.releasenotes.generated"
    objectName = "ReleaseNotesBuildKonfig"

    defaultConfigs {
        buildConfigField(
            type = FieldSpec.Type.STRING,
            name = "APP_VERSION",
            value = project.property("versionName").toString(),
        )
    }
}

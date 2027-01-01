import com.codingfeline.buildkonfig.compiler.FieldSpec

plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.buildkonfig)
    alias(libs.plugins.bibleplanner.kotlin.bundledStrings)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.contactsupport"
        withHostTest {}
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            implementation(projects.core.model)
            api(projects.core.presentation)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.utils)
            implementation(projects.core.provider.platform)
            implementation(projects.core.provider.billing)
            implementation(projects.core.provider.language)
            implementation(projects.core.remoteConfig)
            implementation(projects.core.user)

            // Features

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)

            // Supabase (SessionStatus type)
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.auth)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

buildkonfig {
    packageName = "com.quare.bibleplanner.feature.contactsupport.generated"
    objectName = "ContactSupportBuildKonfig"

    defaultConfigs {
        buildConfigField(FieldSpec.Type.STRING, "APP_VERSION", project.property("versionName").toString())
    }
}

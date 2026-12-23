plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.multiplatformWatchos)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.provider.crashlytics"
        withHostTest {}
    }

    jvm()

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach {}

    sourceSets {
        commonMain.dependencies {
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.kermit)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }

        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.firebase.crashlytics)
            implementation(libs.koin.android)
        }

        // Why: the iOS and Mac apps report through Firebase Crashlytics, which their Swift code configures. Not in
        // appleMain: the watch app doesn't link it.
        iosMain.dependencies {
            implementation(libs.crashkios.crashlytics)
        }

        macosMain.dependencies {
            implementation(libs.crashkios.crashlytics)
        }
    }
}

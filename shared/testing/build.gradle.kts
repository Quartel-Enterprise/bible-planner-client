import com.bibleplanner.buildlogic.configureKotlinJvmTarget
import com.bibleplanner.buildlogic.getAndroidSdkVersions

// Why: Android only, without the convention plugin's Apple and JS targets, which no consumer links. It declares no
// composable, so it needs no Compose plugin either.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlinMultiplatformLibrary)
}

val androidSdkVersions = getAndroidSdkVersions()

kotlin {
    android {
        namespace = "com.quare.bibleplanner.shared.testing"
        compileSdk {
            version = release(androidSdkVersions.compileSdk) { minorApiLevel = androidSdkVersions.compileSdkMinor }
        }
        minSdk = androidSdkVersions.minSdk
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.shared)
            // Why: the flows drive the native Compose root with Compose's ui-test, wait on coroutines and own ViewModels.
            api(libs.androidx.compose.ui.testJunit4Android)
            api(libs.kotlinx.coroutines.test)
            api(libs.androidx.lifecycle.viewmodel)
            implementation(projects.core.date)
            implementation(projects.core.provider.dataStore)

            implementation(libs.ktor.client.mock)
            implementation(projects.core.provider.supabase.testing)
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.auth)
            implementation(libs.supabase.functions)
            implementation(libs.supabase.postgrest)
            implementation(libs.supabase.realtime)
            implementation(libs.supabase.storage)
            implementation(libs.kotlinx.serialization.json)

            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)

            // Connectivity
            implementation(libs.quare.connectivity)
        }
        androidMain.dependencies {
            implementation(libs.koin.android)
            implementation(libs.androidx.room.runtime)
            implementation(libs.androidx.sqlite.framework)
            implementation(libs.androidx.core.ktx)
            // The device platform launches MainActivity and turns the device through the instrumentation.
            implementation(libs.androidx.compose.ui.testJunit4Android)
            // Why: Compose's ui-test pulls an Espresso that calls InputManager.getInstance, which Android 16 removed;
            // 3.7 no longer does. The device-test convention adds it only to modules with an androidDeviceTest.
            implementation(libs.androidx.test.espresso.core)
        }
    }
}

configureKotlinJvmTarget()

plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.login"
        withHostTest {}
    }

    jvm()

    sourceSets {
        androidMain.dependencies {
            // NoCredentialException, which AndroidIsGoogleCredentialUnavailable reads to tell a Google
            // credential the platform could not provide from any other sign-in failure.
            implementation(libs.androidx.credentials)
            // Why: androidContext(), for AndroidAddGoogleAccountLauncher.
            implementation(libs.koin.android)
        }
        jvmMain.dependencies {
            // Desktop-only: needed by JvmGoogleSignInStarter to render the OAuth success
            // page using the user's selected theme and language instead of the browser's.
            implementation(projects.core.provider.language)
            implementation(projects.core.preferences.themeSelection)
        }
        jvmTest.dependencies {
            implementation(libs.ktor.client.mock)
        }
        webMain.dependencies {
            implementation(libs.kotlinx.browser)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
        commonMain.dependencies {
            // Core
            implementation(projects.core.connection)
            api(projects.core.devSignIn)
            implementation(projects.core.model)
            api(projects.core.presentation)
            implementation(projects.core.user)
            implementation(projects.core.utils)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.platform)

            // Ktor (HttpRequestTimeoutException, used to map login failures to a friendly message)
            implementation(libs.ktor.client.core)

            // Supabase
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.auth)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.core.viewmodel)
        }
    }
}

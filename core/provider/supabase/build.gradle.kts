import com.bibleplanner.buildlogic.dependJsMainOnWebMain
import com.bibleplanner.buildlogic.dependWatchosMainOn
import com.codingfeline.buildkonfig.compiler.FieldSpec
import java.util.Properties

plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.multiplatformWatchos)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.buildkonfig)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.provider.supabase"
        withHostTest {}
    }
    jvm()
    sourceSets {
        commonMain.dependencies {
            // Core
            implementation(projects.core.connection)
            implementation(projects.core.date)
            implementation(projects.core.network)
            implementation(projects.core.provider.appCheck)
            implementation(projects.core.provider.dataStore)
            implementation(projects.core.utils)

            // DataStore
            implementation(libs.datastore)
            implementation(libs.datastore.preferences)

            // Supabase
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.auth)
            implementation(libs.supabase.storage)
            implementation(libs.supabase.postgrest)
            implementation(libs.supabase.realtime)
            implementation(libs.supabase.functions)

            // Ktor
            implementation(libs.ktor.client.core)

            // Serialization
            implementation(libs.kotlinx.serialization.json)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)

            // Logging
            implementation(libs.kermit)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)

            // The edge function headers checked on a mock engine
            implementation(libs.ktor.client.mock)

            // Shared fakes
            implementation(projects.core.provider.dataStore.testing)
            implementation(projects.core.provider.supabase.testing)
        }

        // Why: Android and the JVM tell a certificate's dates with the same classes of Java.
        val jvmAndAndroidMain = create("jvmAndAndroidMain") {
            dependsOn(commonMain.get())
        }
        androidMain {
            dependsOn(jvmAndAndroidMain)
            dependencies {
                implementation(libs.ktor.client.okhttp)
                // Why: only Android signs in with compose-auth's native Google and Apple sheets (installNativeSignIn).
                implementation(libs.supabase.compose.auth)
            }
        }
        // Why: iOS and macOS sign in with SwiftUI's ID token, the desktop and the web through the browser, so none of
        // them installs a native sign-in.
        val nonAndroidMain = create("nonAndroidMain") {
            dependsOn(commonMain.get())
        }
        // Why: iOS and macOS share the Darwin HTTP engine and the session storage.
        appleMain {
            dependsOn(commonMain.get())
            dependencies {
                implementation(libs.ktor.client.darwin)
            }
        }
        iosMain {
            dependsOn(nonAndroidMain)
            dependsOn(appleMain.get())
        }
        iosArm64Main {
            dependsOn(iosMain.get())
        }
        iosSimulatorArm64Main {
            dependsOn(iosMain.get())
        }
        webMain {
            dependsOn(nonAndroidMain)
            dependencies {
                implementation(libs.ktor.client.js)
            }
        }
        macosMain {
            dependsOn(nonAndroidMain)
            dependsOn(appleMain.get())
        }
        macosArm64Main {
            dependsOn(macosMain.get())
        }
        jvmMain {
            dependsOn(jvmAndAndroidMain)
            dependsOn(nonAndroidMain)
            dependencies {
                implementation(libs.ktor.client.cio)
            }
        }
    }

    // Why: the dependsOn edges above turn off the default hierarchy.
    dependJsMainOnWebMain()
    dependWatchosMainOn(sourceSets["nonAndroidMain"], sourceSets.appleMain.get())
}

buildkonfig {
    packageName = "com.quare.bibleplanner.core.provider.supabase.generated"
    objectName = "SupabaseBuildKonfig"

    defaultConfigs {
        val properties = Properties()
        val localPropertiesFile = rootProject.file("local.properties")
        if (localPropertiesFile.exists()) {
            properties.load(localPropertiesFile.inputStream())
        }
        val propertiesKeys = listOf("SUPABASE_URL", "SUPABASE_API_KEY", "SUPABASE_GOOGLE_WEB_CLIENT_ID")
        propertiesKeys.forEach { propertyKey ->
            val propertyValue = properties.getProperty(propertyKey).orEmpty()
            if (propertyValue.isBlank()) {
                logger.warn("⚠️ $propertyKey not found in local.properties.")
            }
            buildConfigField(FieldSpec.Type.STRING, propertyKey, propertyValue)
        }
        buildConfigField(FieldSpec.Type.STRING, "APP_VERSION", project.property("versionName").toString())
    }
}

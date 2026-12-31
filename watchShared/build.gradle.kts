import com.bibleplanner.buildlogic.addWatchosTargets
import com.bibleplanner.buildlogic.configureKotlinJvmTarget
import com.codingfeline.buildkonfig.compiler.FieldSpec
import java.util.Properties

// The Kotlin framework of the Apple Watch app: see docs/architecture/watchos-app.md.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.buildkonfig)
}

// Why: the sample reading of the Apple Watch's App Store screenshots and the README's image
// (docs/store-listing-screenshots.md#apple-watch-captures) is compiled only into the framework of an Xcode Debug build,
// which passes this, as :shared's seed is.
val includesStoreScreenshots = providers.gradleProperty("bibleplanner.storeScreenshots").orNull == "true"

kotlin {
    addWatchosTargets().forEach { watchTarget ->
        watchTarget.binaries.framework {
            baseName = "WatchShared"
            isStatic = true

            // Why: Swift reads these modules' types by their own names, without a module prefix.
            export(projects.core.model)
            export(projects.core.presentation)
            export(projects.core.provider.crashlytics)
            export(projects.core.watch)
            export(projects.core.devSignIn)
        }
    }

    // Why: only for the test of the Koin graph, which reads the constructors by reflection.
    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            implementation(projects.core.books)
            implementation(projects.core.chapterListening)
            implementation(projects.core.date)
            implementation(projects.core.devices)
            // Why: the SwiftUI connect screen draws a button per test account.
            api(projects.core.devSignIn)
            implementation(projects.core.episodes)
            api(projects.core.model)
            implementation(projects.core.network)
            implementation(projects.core.plan)
            api(projects.core.presentation)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.appCheck)
            api(projects.core.provider.crashlytics)
            implementation(projects.core.provider.dataStore)
            implementation(projects.core.provider.language)
            implementation(projects.core.provider.measurementProtocol)
            implementation(projects.core.provider.room)
            implementation(projects.core.provider.supabase)
            implementation(projects.core.remoteConfig)
            implementation(projects.core.search)
            implementation(projects.core.sync)
            implementation(projects.core.user)
            implementation(projects.core.utils)
            implementation(projects.core.utils.jsonReader)
            api(projects.core.watch)
            implementation(projects.core.watchLink)
            implementation(libs.quare.connectivity)

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)

            // Logging
            implementation(libs.kermit)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
        }

        watchosMain.dependencies {
            // The database's builder
            implementation(libs.androidx.room.runtime)
        }

        watchosMain {
            if (includesStoreScreenshots) {
                kotlin.srcDir("src/watchosStoreScreenshots/kotlin")
                // Why: the plan, the days read and the storage are the other devices' own files, so the image shows one reading.
                kotlin.srcDir("../shared/src/storeScreenshotsReading/kotlin")
                kotlin.srcDir("../shared/src/appleStoreScreenshotsStorage/kotlin")
                // Why: the other screens of the App Store's screenshots, as Google Play's show them on Wear OS.
                kotlin.srcDir("../core/watch/src/storeScreenshots/kotlin")
                dependencies {
                    implementation(projects.core.provider.supabase.testing)
                    implementation(libs.androidx.sqlite.bundled)
                    implementation(libs.datastore)
                    implementation(libs.datastore.preferences)
                }
            } else {
                kotlin.srcDir("src/watchosStoreScreenshotsOff/kotlin")
            }
        }

        jvmTest.dependencies {
            implementation(libs.kotlin.test.junit)
            implementation(libs.koin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.functions)
            implementation(libs.androidx.room.runtime)
            implementation(libs.ktor.client.core)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.io.core)
        }
    }
}

configureKotlinJvmTarget()

// Why: only the watch's framework carries these keys, which the other apps don't use. Without them it sends no event.
buildkonfig {
    packageName = "com.quare.bibleplanner.watch.generated"
    objectName = "WatchBuildKonfig"

    defaultConfigs {
        val properties = Properties()
        val localPropertiesFile = rootProject.file("local.properties")
        if (localPropertiesFile.exists()) {
            localPropertiesFile.inputStream().use(properties::load)
        }
        listOf("GA_MEASUREMENT_ID", "GA_MEASUREMENT_API_SECRET").forEach { key ->
            val value = properties.getProperty(key).orEmpty().trim()
            if (value.isBlank()) {
                logger.warn("⚠️ $key not found in local.properties. The Apple Watch app will send no analytics.")
            }
            buildConfigField(
                type = FieldSpec.Type.STRING,
                name = key,
                value = value,
            )
        }
    }
}

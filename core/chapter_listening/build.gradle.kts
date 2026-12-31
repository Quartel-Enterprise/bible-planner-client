import com.bibleplanner.buildlogic.dependWatchosMainOn

plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.multiplatformWatchos)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.chapterlistening"
        withHostTest {
            // Why: without the module's resources on the Robolectric classpath the service can't read its strings.
            isIncludeAndroidResources = true
        }
    }

    jvm()

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach {}

    sourceSets {
        commonMain.dependencies {
            // Core
            implementation(projects.core.backgroundWork)
            implementation(projects.core.books)
            implementation(projects.core.date)
            implementation(projects.core.episodes)
            implementation(projects.core.dayStudy)
            implementation(projects.core.model)
            implementation(projects.core.plan)
            implementation(projects.core.proStatus)
            implementation(projects.core.remoteConfig)
            implementation(projects.core.user)
            implementation(projects.core.utils)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.dataStore)
            implementation(projects.core.provider.supabase)

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)

            // Supabase, for the chapter audio function and the signed-in user's token
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.auth)
            implementation(libs.supabase.functions)

            // Network and files, for downloading and caching the chapter audio
            implementation(libs.ktor.client.core)
            implementation(libs.kotlinx.io.core)
            implementation(libs.kotlinx.serialization.json)

            // DataStore
            implementation(libs.datastore.preferences)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)

            // Logging
            implementation(libs.kermit)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)

            // Shared fakes
            implementation(projects.core.books.testing)
            implementation(projects.core.chapterListening.testing)
            implementation(projects.core.episodes.testing)
            implementation(projects.core.plan.testing)
            implementation(projects.core.provider.dataStore.testing)
        }

        jvmTest.dependencies {
            // A Supabase client and the chapter audio downloads over a mock engine
            implementation(libs.ktor.client.mock)
        }

        jvmMain.dependencies {
            // MP3 decoding, for playing the chapter audio on desktop
            implementation(libs.javazoom.jlayer)
        }

        // Why: AVFoundation plays the chapter audio on every Apple platform; the Mac alone has no audio session.
        appleMain {
            dependsOn(commonMain.get())
        }
        val iosAndWatchosMain = create("iosAndWatchosMain") {
            dependsOn(appleMain.get())
        }
        iosMain {
            dependsOn(iosAndWatchosMain)
        }
        macosMain {
            dependsOn(appleMain.get())
        }
        macosArm64Main {
            dependsOn(macosMain.get())
        }
        iosArm64Main {
            dependsOn(iosMain.get())
        }
        iosSimulatorArm64Main {
            dependsOn(iosMain.get())
        }

        androidMain.dependencies {
            implementation(libs.androidx.media3.exoplayer)
            implementation(libs.androidx.media3.session)
            implementation(libs.koin.android)
        }

        getByName("androidHostTest").dependencies {
            // The media service, started as the system starts it
            implementation(libs.robolectric)
        }
    }

    // Why: the dependsOn edges above turn off the default hierarchy.
    dependWatchosMainOn(sourceSets["iosAndWatchosMain"])
}

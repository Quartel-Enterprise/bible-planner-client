import com.bibleplanner.buildlogic.configureKotlinJvmTarget
import com.bibleplanner.buildlogic.getAndroidSdkVersions
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlinMultiplatformLibrary)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.bibleplanner.kotlin.bundledStrings)
}

// Why: MainActivity draws the native Android root with Jetpack Compose; every other target here has no composable.
composeCompiler {
    targetKotlinPlatforms.set(setOf(KotlinPlatformType.androidJvm))
}

// Why: the store captures' seed (docs/store-listing-screenshots.md) is compiled only into the framework of an Xcode
// Debug build, the JS library scripts/readme-hero builds and the debug APK the store video records
// (docs/store-video.md), which pass this; every other build, a release's and the deployed site's included, gets its
// no-op twin.
val includesStoreScreenshots = providers.gradleProperty("bibleplanner.storeScreenshots").orNull == "true"

// The platform's seed (<platform>StoreScreenshots) with the flag, or its twin without.
fun getStoreScreenshotsSourceDir(platform: String): String = if (includesStoreScreenshots) {
    "src/${platform}StoreScreenshots/kotlin"
} else {
    "src/${platform}StoreScreenshotsOff/kotlin"
}

kotlin {
    val androidSdkVersions = getAndroidSdkVersions()
    android {
        compileSdk {
            version = release(androidSdkVersions.compileSdk) { minorApiLevel = androidSdkVersions.compileSdkMinor }
        }
        minSdk = androidSdkVersions.minSdk
        namespace = "com.quare.bibleplanner.shared"
        experimentalProperties["android.experimental.kmp.enableAndroidResources"] = true
    }

    // Why: NativeViewController is an expect class, the platform view controller the SwiftUI screen bridges name.
    compilerOptions.freeCompilerArgs.add("-Xexpect-actual-classes")

    // Why: the native macOS app shares the iOS app's SwiftUI screens, so it links the same framework.
    listOf(
        iosArm64(),
        iosSimulatorArm64(),
        macosArm64(),
    ).forEach { appleTarget ->
        appleTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
            export(projects.core.remoteConfig)
            export(projects.core.provider.analytics)
            export(projects.core.provider.crashlytics)
            export(projects.core.provider.ads)
            export(projects.core.model)
            export(projects.core.presentation)
            export(projects.feature.readingPlan)
            export(projects.feature.books)
            export(projects.feature.read)
            export(projects.core.chapterListening)
            export(projects.core.episodes)
            export(projects.core.legal)
            export(projects.core.provider.appCheck)
            export(projects.core.verseAnnotations)
            export(projects.feature.main)
            export(projects.core.profile)
            export(projects.core.books)
            export(projects.core.search)
            export(projects.feature.day)
            export(projects.feature.releaseNotes)
            export(projects.feature.legal)
            export(projects.feature.profile)
            export(projects.feature.preferences.themeSelection)
            export(projects.feature.preferences.appLanguage)
            export(projects.feature.contactSupport)
            export(projects.core.provider.billing)
            export(projects.core.provider.platform)
            export(projects.core.preferences.studySuggestion)
            export(projects.core.readingReminder)
            export(projects.core.utils)
            export(projects.feature.login)
            export(projects.core.devSignIn)
            export(projects.feature.loginWarning)
            export(projects.feature.loginSyncNudge)
            export(projects.feature.notificationPermission)
            export(projects.feature.preferences.bibleVersion)
            export(projects.feature.preferences.editPlanStartDate)
            export(projects.feature.preferences.readingReminder)
            export(projects.feature.preferences.studySuggestion)
            export(projects.feature.paywall)
            export(projects.feature.paywallTeaser)
            export(projects.feature.subscriptionDetails)
            export(projects.feature.donation)
            export(projects.feature.donation.pixQr)
            export(projects.feature.mobileApp)
            export(projects.feature.studyUnlock)
            export(projects.feature.addNotesFreeWarning)
            export(projects.feature.congrats)
            export(projects.feature.syncStatus)
            export(projects.feature.accountDetails)
            export(projects.feature.connectWatch)
            export(projects.feature.reportAiContent)
            export(projects.core.aiContentReport)
            export(projects.feature.editProfile)
            export(projects.feature.logout)
            export(projects.feature.deleteAccount)
            export(projects.feature.deleteProgress)
            export(projects.core.date)
            export(projects.core.devices)
            export(projects.feature.verse.selectionMenu)
            export(projects.feature.verse.share)
            export(projects.feature.bookDetails)
            export(projects.feature.episodes)
            export(projects.feature.dayReadingComplete)
            export(projects.feature.inAppUpdate)
            export(projects.feature.verse.annotations)
            export(projects.feature.verse.addNote)
            export(projects.feature.chapterStudy)
            export(projects.feature.dayStudy)
            export(projects.core.chapterStudy)
            export(projects.core.dayStudy)
            export(projects.feature.chat)
            export(projects.feature.deleteNotes)
            export(projects.feature.deleteVersion)
        }
    }

    jvm()

    // Why: the React web app imports the ViewModels from this library, see docs/architecture/native-ui-migration.md.
    js {
        outputModuleName = "shared"
        browser()
        // Why: ES modules give the React app plain named exports and keep import.meta.url (the Room worker).
        useEsModules()
        binaries.library()
        generateTypeScriptDefinitions()
    }

    sourceSets {
        androidMain.dependencies {
            implementation(projects.core.notification)
            implementation(libs.androidx.activity.compose)
            implementation(project.dependencies.platform(libs.androidx.compose.bom))
            implementation(libs.androidx.compose.runtime)
            implementation(libs.androidx.compose.foundation)
            implementation(libs.androidx.compose.material3)
            implementation(libs.androidx.compose.ui.core)

            // Koin
            implementation(libs.koin.android)

            // WorkManager
            implementation(libs.androidx.work.runtime.ktx)

            implementation(libs.kermit)

            // Room: framework SQLite driver, so the Android app does not ship the
            // bundled libsqliteJni.so native library (missing-ABI-split crashes).
            implementation(libs.androidx.sqlite.framework)
        }

        androidMain {
            kotlin.srcDir(getStoreScreenshotsSourceDir("android"))
            if (includesStoreScreenshots) {
                kotlin.srcDir("src/storeScreenshots/kotlin")
                kotlin.srcDir("src/storeScreenshotsReading/kotlin")
                dependencies {
                    // Why: the seed runs on a DataStore of its own, and writes studies, chats and episodes.
                    implementation(projects.core.provider.dataStore)
                    implementation(projects.core.chapterStudy)
                    implementation(projects.core.dayStudy)
                    implementation(projects.core.date)
                    addStoreScreenshotsSeedDependencies()
                }
            }
        }

        // Why: the iOS and the macOS app start the store captures' seed, and the React app's library starts it for the
        // README's image; see docs/store-listing-screenshots.md.
        appleMain {
            kotlin.srcDir(getStoreScreenshotsSourceDir("apple"))
            if (includesStoreScreenshots) {
                kotlin.srcDir("src/storeScreenshots/kotlin")
                kotlin.srcDir("src/storeScreenshotsReading/kotlin")
                kotlin.srcDir("src/appleStoreScreenshotsStorage/kotlin")
                dependencies {
                    // Why: the seed runs on a DataStore of its own.
                    implementation(projects.core.provider.dataStore)
                    addStoreScreenshotsSeedDependencies()
                }
            }
        }
        jsMain {
            kotlin.srcDir(getStoreScreenshotsSourceDir("js"))
            if (includesStoreScreenshots) {
                kotlin.srcDir("src/storeScreenshots/kotlin")
                kotlin.srcDir("src/storeScreenshotsReading/kotlin")
                dependencies { addStoreScreenshotsSeedDependencies() }
            }
        }

        appleMain.dependencies {
            implementation(libs.androidx.sqlite.bundled)
            implementation(libs.quare.loadable)

            // Why: the SwiftUI Profile tab and the contact support sheet reach their ViewModels through the framework.
            api(projects.feature.profile)
            api(projects.feature.contactSupport)
            // Why: the SwiftUI account screens reach these modules' types through the Shared framework.
            api(projects.feature.accountDetails)
            api(projects.feature.connectWatch)
            api(projects.feature.editProfile)
            api(projects.core.date)
            // Why: the SwiftUI annotations screen and verse note sheet reach their ViewModels through the framework.
            api(projects.feature.verse.annotations)
            api(projects.feature.verse.addNote)
            // Why: the SwiftUI chapter and day studies reach their ViewModels and study models through the framework.
            api(projects.feature.chapterStudy)
            api(projects.feature.dayStudy)
            api(projects.core.chapterStudy)
            api(projects.core.dayStudy)
            // Why: the SwiftUI chat reaches its ViewModel and the send failure model through the framework.
            api(projects.feature.chat)
            // Why: the SwiftUI report sheet reaches its ViewModel and the report's reasons and failures.
            api(projects.feature.reportAiContent)
            api(projects.core.aiContentReport)
            // Why: the delete notes and delete Bible version alerts reach their ViewModels through the framework.
            api(projects.feature.deleteNotes)
            api(projects.feature.deleteVersion)
            // Why: the SwiftUI login draws a button per test account, and a launch names one (TestAccountLaunch).
            api(projects.core.devSignIn)
            // Why: the SwiftUI crop screen reads the picked photo's size and the cropper's cover scale (NativeCropPhoto).
            implementation(projects.core.image)
        }

        // Why: the bridge package exports the presenters React uses, see docs/architecture/native-ui-migration.md.
        jsMain {
            languageSettings.optIn("kotlin.js.ExperimentalJsExport")
            dependencies {
                // Why: the delete notes dialog the React day opens.
                implementation(projects.feature.deleteNotes)
                // Why: the reader's header keeps its Bible version abbreviation in a Loadable, which ReadJsMapping unwraps.
                implementation(libs.quare.loadable)
                // Why: the Profile tab and the contact support sheet it opens.
                implementation(projects.feature.profile)
                implementation(projects.feature.contactSupport)
                // Why: the signed in user the contact support state carries.
                implementation(projects.core.user)
                // Why: the release notes' relative dates, and the study suggestion's settings, also a Loadable (above).
                implementation(projects.core.date)
                // Why: the annotations route the Profile tab opens.
                implementation(projects.feature.verse.annotations)
                // Why: the verse note editor the reader and the annotations open.
                implementation(projects.feature.verse.addNote)
                // Why: the delete Bible version confirmation the React Bible version sheet opens.
                implementation(projects.feature.deleteVersion)
                // Why: the chapter and day study routes.
                implementation(projects.feature.chapterStudy)
                implementation(projects.feature.dayStudy)
                implementation(projects.core.chapterStudy)
                implementation(projects.core.dayStudy)
                // Why: the AI chat route.
                implementation(projects.feature.chat)
                // Why: the login warning and the login sync nudge.
                implementation(projects.feature.loginWarning)
                implementation(projects.feature.loginSyncNudge)
                // Why: the back stack a web sign-in saves before the page leaves for the provider (SignInReturnStack).
                implementation(libs.kotlinx.serialization.json)
                // Why: the account details and edit profile routes.
                implementation(projects.feature.accountDetails)
                implementation(projects.feature.editProfile)
                // Why: the connect watch route.
                implementation(projects.feature.connectWatch)
                // Why: the browser's photo reader and cropper the crop route uses on JS (image/BrowserPhotos.kt).
                implementation(projects.core.image)
            }
        }

        jvmMain.dependencies {
            implementation(libs.androidx.sqlite.bundled)
        }
        commonMain.dependencies {
            // Why: whether the phone is signed in, for "Open on phone" on the watch.
            implementation(projects.core.user)
            implementation(projects.core.watchLink)
            // Feature
            api(projects.feature.materialYou)
            api(projects.feature.inAppUpdate)
            api(projects.feature.notificationPermission)
            api(projects.feature.preferences.themeSelection)
            api(projects.feature.preferences.readingReminder)
            api(projects.feature.preferences.studySuggestion)
            api(projects.feature.readingPlan)
            api(projects.feature.books)
            api(projects.feature.read)
            api(projects.core.chapterListening)
            api(projects.core.episodes)
            api(projects.core.legal)
            api(projects.core.provider.appCheck)
            api(projects.core.verseAnnotations)
            api(projects.feature.main)
            api(projects.core.profile)
            api(projects.feature.day)
            api(projects.feature.releaseNotes)
            api(projects.feature.legal)
            api(projects.feature.deleteProgress)
            api(projects.feature.deleteAccount)
            api(projects.feature.login)
            api(projects.feature.logout)
            api(projects.feature.preferences.editPlanStartDate)
            api(projects.feature.preferences.bibleVersion)
            api(projects.feature.preferences.appLanguage)
            api(projects.feature.bookDetails)
            api(projects.feature.episodes)
            api(projects.feature.dayReadingComplete)
            api(projects.feature.loginWarning)
            api(projects.feature.loginSyncNudge)
            api(projects.feature.paywall)
            api(projects.feature.paywallTeaser)
            api(projects.feature.subscriptionDetails)
            api(projects.feature.donation)
            api(projects.feature.donation.pixQr)
            api(projects.feature.mobileApp)
            api(projects.feature.studyUnlock)
            api(projects.feature.addNotesFreeWarning)
            api(projects.feature.congrats)
            api(projects.feature.syncStatus)
            api(projects.feature.verse.selectionMenu)
            api(projects.feature.verse.share)

            // Core
            api(projects.core.books)
            api(projects.core.search)
            api(projects.core.model)
            api(projects.core.plan)
            api(projects.core.preferences.materialYou)
            api(projects.core.preferences.themeSelection)
            api(projects.core.preferences.studySuggestion)
            api(projects.core.readingReminder)
            api(projects.core.inAppUpdate)
            api(projects.core.sync)
            api(projects.core.remoteConfig)
            api(projects.core.provider.koin)
            api(projects.core.provider.language)
            api(projects.core.provider.platform)
            api(projects.core.provider.room)
            api(projects.core.provider.supabase)
            api(projects.core.provider.billing)
            api(projects.core.provider.analytics)
            api(projects.core.provider.crashlytics)
            api(projects.core.provider.ads)
            api(projects.core.presentation)
            implementation(projects.core.studyUnlock)
            api(projects.core.utils)
            api(projects.core.devices)
            implementation(projects.core.installAttribution)
            implementation(projects.core.review)
            implementation(projects.core.mobileApp)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            // Why: viewModelOf, for the app-wide ViewModels the native roots create, with no Compose.
            implementation(libs.koin.core.viewmodel)

            // Room
            implementation(libs.androidx.room.runtime)

            // Date
            implementation(libs.kotlinx.datetime)
        }
    }
}

configureKotlinJvmTarget()

/*
 * Why: the seed runs signed out, on a Supabase session kept in memory, against a fake Supabase that serves the reader's
 * verses and the study (StoreScreenshotsServer), as the end-to-end tests' does.
 */
fun org.jetbrains.kotlin.gradle.plugin.KotlinDependencyHandler.addStoreScreenshotsSeedDependencies() {
    implementation(project.dependencies.platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.ktor.client.mock)
    implementation(libs.kotlinx.serialization.json)
    implementation(projects.core.provider.supabase.testing)
}

plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

/*
 * The JS library the React app in web/ imports, as the package bibleplanner-shared: the presenters that hand the shared
 * ViewModels to TypeScript. See docs/architecture/native-ui-migration.md, "Making a screen reachable from React".
 * It is a module of its own, as the Windows app's bridge is, so a change to it builds no Apple app. Its folder stands
 * beside shared/, not inside web/: the library's source maps reach the Kotlin files by that depth, and npm installs
 * nothing for a linked folder outside the project.
 *
 * Why the flag: the sample reading of the README's image (scripts/readme-hero) is compiled only into the library it
 * builds; every other build, the deployed site's included, gets the twin that refuses. The seed is the other apps' own
 * files, so every image shows one reading. See docs/store-listing-screenshots.md.
 */
val includesStoreScreenshots = providers.gradleProperty("bibleplanner.storeScreenshots").orNull == "true"

kotlin {
    js {
        // Why: the name the package's files keep from when :shared built it, which web/ and its source maps read.
        outputModuleName = "shared"
        browser()
        // Why: ES modules give the React app plain named exports and keep import.meta.url (the Room worker).
        useEsModules()
        binaries.library()
        generateTypeScriptDefinitions()
    }

    sourceSets {
        jsMain {
            languageSettings.optIn("kotlin.js.ExperimentalJsExport")
            if (includesStoreScreenshots) {
                kotlin.srcDir("src/storeScreenshots/kotlin")
                kotlin.srcDir("../shared/src/storeScreenshots/kotlin")
                kotlin.srcDir("../shared/src/storeScreenshotsReading/kotlin")
                dependencies {
                    // Why: the seed runs signed out, on a Supabase session kept in memory, against a fake Supabase
                    // that serves the reader's verses and the study (StoreScreenshotsServer).
                    implementation(project.dependencies.platform(libs.supabase.bom))
                    implementation(libs.supabase.auth)
                    implementation(libs.ktor.client.mock)
                    implementation(projects.core.provider.supabase.testing)
                    // Why: what the seed sets beyond the reading: the ads consent it skips and the callout it dismisses.
                    implementation(projects.core.studyUnlock)
                    implementation(projects.core.mobileApp)
                }
            } else {
                kotlin.srcDir("src/storeScreenshotsOff/kotlin")
            }
            dependencies {
                // Why: the Koin graph, the app's start and the back stack's host, with every screen it wires.
                implementation(projects.shared)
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

                implementation(project.dependencies.platform(libs.koin.bom))
                implementation(libs.koin.core)
                implementation(libs.kotlinx.datetime)
            }
        }
    }
}

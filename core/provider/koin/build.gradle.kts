plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.provider.koin"
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            implementation(projects.core.provider.dataStore)
            implementation(projects.core.provider.platform)
            implementation(projects.core.provider.room)
            implementation(projects.core.provider.billing)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.appCheck)
            implementation(projects.core.provider.crashlytics)
            implementation(projects.core.provider.ads)
            implementation(projects.core.remoteConfig)
            implementation(projects.core.books)
            implementation(projects.core.search)
            implementation(projects.core.plan)
            implementation(projects.core.image)
            implementation(projects.core.clear.impl)
            implementation(projects.core.sync)
            implementation(projects.core.verseAnnotations)
            implementation(projects.feature.verse.share)
            implementation(projects.feature.verse.annotations)
            implementation(projects.feature.verse.addNote)
            implementation(projects.feature.verse.selectionMenu)
            implementation(projects.core.utils)
            implementation(projects.core.utils.jsonReader)
            implementation(projects.core.connection)
            implementation(projects.core.date)
            implementation(projects.core.provider.supabase)
            implementation(projects.core.network)
            implementation(projects.core.user)
            implementation(projects.core.devices)
            implementation(projects.core.watchLink)
            implementation(projects.core.aiContentReport)
            implementation(projects.core.installAttribution)
            implementation(projects.core.mobileApp)
            implementation(projects.core.profile)
            implementation(projects.feature.editProfile)
            implementation(projects.core.model)
            implementation(projects.core.devSignIn)
            implementation(projects.core.loginNudge)
            implementation(projects.core.review)

            // Connectivity
            implementation(libs.quare.connectivity)

            // Features
            implementation(projects.feature.books)
            implementation(projects.feature.login)
            implementation(projects.feature.loginWarning)
            implementation(projects.feature.connectionTrouble)
            implementation(projects.feature.loginSyncNudge)
            implementation(projects.feature.paymentFailed)
            implementation(projects.feature.logout)
            implementation(projects.feature.bookDetails)
            implementation(projects.feature.bookFinale)
            implementation(projects.feature.episodes)
            implementation(projects.feature.addNotesFreeWarning)
            implementation(projects.feature.readingPlan)
            implementation(projects.feature.deleteProgress)
            implementation(projects.feature.deleteAccount)
            implementation(projects.feature.connectWatch)
            implementation(projects.feature.testerTools)
            implementation(projects.feature.deleteVersion)
            implementation(projects.feature.preferences.themeSelection)
            implementation(projects.feature.preferences.readingReminder)
            implementation(projects.feature.preferences.studySuggestion)
            implementation(projects.feature.materialYou)
            implementation(projects.core.preferences.materialYou)
            implementation(projects.core.preferences.themeSelection)
            implementation(projects.core.preferences.studySuggestion)
            implementation(projects.core.readingReminder)
            implementation(projects.core.todayReading)
            implementation(projects.feature.day)
            implementation(projects.feature.dayStudy)
            implementation(projects.core.dayStudy)
            implementation(projects.feature.chapterStudy)
            implementation(projects.core.chapterStudy)
            implementation(projects.core.studyUnlock)
            implementation(projects.core.chapterListening)
            implementation(projects.core.episodes)
            implementation(projects.core.legal)
            implementation(projects.core.covers)
            implementation(projects.feature.dayReadingComplete)
            implementation(projects.feature.chat)
            implementation(projects.feature.preferences.editPlanStartDate)
            implementation(projects.feature.paywall)
            implementation(projects.feature.paywallTeaser)
            implementation(projects.feature.studyUnlock)
            implementation(projects.feature.deleteNotes)
            implementation(projects.feature.main)
            implementation(projects.feature.congrats)
            implementation(projects.feature.syncStatus)
            implementation(projects.feature.subscriptionDetails)
            implementation(projects.feature.accountDetails)
            implementation(projects.feature.contactSupport)
            implementation(projects.feature.reportAiContent)
            implementation(projects.feature.profile)
            implementation(projects.feature.releaseNotes)
            implementation(projects.feature.legal)
            implementation(projects.feature.donation)
            implementation(projects.feature.donation.pixQr)
            implementation(projects.feature.mobileApp)
            implementation(projects.feature.preferences.bibleVersion)
            implementation(projects.feature.preferences.appLanguage)
            implementation(projects.feature.read)
            implementation(projects.feature.notificationPermission)
            implementation(projects.feature.inAppUpdate)
            implementation(projects.core.inAppUpdate)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
        }

        jvmTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.koin.test)

            // The desktop platform modules the app starts Koin with, and the types it binds itself
            implementation(projects.core.provider.language)
            implementation(libs.androidx.room.runtime)
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.functions)
            implementation(libs.kotlinx.io.core)
        }
    }
}

// Why: WebTypeNamesTest reads other modules' sources, which a test task doesn't track: without them as inputs, a run
// would be skipped or taken from the build cache after a change that adds a name twice. The test takes the same folders
// from here, with the repository's root relative to this module, so the build cache stays relocatable.
val webModuleFolders = listOf("core", "feature", "shared", "webBridge")

// Why: storeScreenshotsOff is jsMain's in every build but the README captures', whose twins declare the same names.
val webSourceSets = listOf("commonMain", "webMain", "jsMain", "nonAndroidMain", "nonMobileMain", "storeScreenshotsOff")

tasks.named<Test>("jvmTest") {
    inputs
        .files(
            webModuleFolders.map { folder ->
                rootProject.fileTree(folder) {
                    webSourceSets.forEach { sourceSet -> include("**/src/$sourceSet/**/*.kt") }
                    // Why: a tree that reaches the build folders reads what other tasks write.
                    exclude("**/build/**")
                    // Why: the fakes of the :testing modules reach no app, and the test skips them.
                    exclude("**/testing/src/**")
                }
            },
        ).withPropertyName("webSources")
        .withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("webTypeNames.root", rootDir.toRelativeString(projectDir))
    systemProperty("webTypeNames.folders", webModuleFolders.joinToString(","))
    systemProperty("webTypeNames.sourceSets", webSourceSets.joinToString(","))
}

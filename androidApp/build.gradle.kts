import com.bibleplanner.buildlogic.loadAppCheckDebugToken
import com.bibleplanner.buildlogic.loadDevSignInSecret
import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
    alias(libs.plugins.androidx.baselineprofile)
}

/*
 * Populated only by the release workflow, which exports it after decoding the keystore from GitHub
 * secrets. Every other release build (build-and-test, local runs) is a compile check nobody ships.
 */
val releaseKeystorePath: String? = System.getenv("ANDROID_KEYSTORE_PATH")

/*
 * The Google Mobile Ads SDK refuses to start without an AdMob App ID in the manifest. It is not a
 * secret: it ships inside every APK. Debug builds still only request Google's test ad units (see
 * core/provider/ads).
 */
val admobAppId = "ca-app-pub-9748272108340789~1160645135"

/*
 * The end-to-end flows on the native root (src/androidTest) are named with backticked sentences, and D8 accepts a
 * space in a method name only from the DEX format of API 30 on. So a build that asks for the device tests raises the
 * minSdk, and only that build: the app still supports the lower minSdk everywhere else. Only this module's tasks
 * count: the benchmarks
 * (:tools:baseline-profile:connectedBenchmarkReleaseAndroidTest) must measure the app at its shipped minSdk.
 */
val isBuildingDeviceTests = gradle.startParameter.taskNames.any { taskName ->
    val isThisModulesTask = !taskName.startsWith(":") || taskName.startsWith("${project.path}:")
    isThisModulesTask && taskName.endsWith("AndroidTest")
}
// The catalog's device test minSdk.
val deviceTestMinSdk = libs.versions.android.deviceTestMinSdk
    .get()
    .toInt()

android {
    namespace = "com.quare.bibleplanner"
    buildFeatures {
        // Why: the App Check debug token and the test accounts' secret reach the debug build as string resources.
        resValues = true
    }
    compileSdk {
        version = release(
            libs.versions.android.compileSdk
                .get()
                .toInt(),
        ) {
            minorApiLevel = libs.versions.android.compileSdkMinor
                .get()
                .toInt()
        }
    }
    defaultConfig {
        applicationId = "com.quare.bibleplanner"
        minSdk = if (isBuildingDeviceTests) {
            deviceTestMinSdk
        } else {
            libs.versions.android.minSdk
                .get()
                .toInt()
        }
        targetSdk = libs.versions.android.targetSdk
            .get()
            .toInt()
        versionCode = project.property("versionCode").toString().toInt()
        versionName = project.property("versionName").toString()
        manifestPlaceholders["admobAppId"] = admobAppId
        // Why: only the debug build type below carries the token, so a shipped build never does.
        resValue("string", "app_check_debug_token", "")
        resValue("string", "dev_sign_in_secret", "")
        // Why: MainApplication starts Koin itself, and each end-to-end flow starts its own graph.
        testInstrumentationRunner = "com.quare.bibleplanner.e2e.E2eTestRunner"
    }

    // Why: the JVM target of the shared and android/* modules (build-logic's JvmTarget.kt), so their inline
    // functions inline here.
    compileOptions {
        sourceCompatibility = JavaVersion.toVersion(libs.versions.jvmTarget.get())
        targetCompatibility = JavaVersion.toVersion(libs.versions.jvmTarget.get())
    }

    testOptions {
        // Why: the unit tests only build the native entries; any android.* stub they touch returns a default.
        unitTests.isReturnDefaultValues = true
        // Why: without the app's resources on the Robolectric classpath its strings render empty.
        unitTests.isIncludeAndroidResources = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    bundle {
        language {
            // Why: the app has its own language setting, and a split installs only the phone's languages.
            enableSplit = false
        }
    }
    signingConfigs {
        create("release") {
            if (releaseKeystorePath != null) {
                storeFile = file(releaseKeystorePath)
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_KEY_ALIAS")
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        getByName("debug") {
            resValue("string", "app_check_debug_token", loadAppCheckDebugToken())
            resValue("string", "dev_sign_in_secret", loadDevSignInSecret())
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (releaseKeystorePath != null) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            /*
             * Only a shipped build needs its crashes tied back to a mapping file and a commit. Both
             * change on every build (the mapping file id is random, the commit is the pull request's
             * merge commit) and both land in the resources R8 shrinks, so leaving them in the
             * builds nobody ships would keep R8 — most of the build job — from ever coming from
             * the build cache. It also stops those builds from uploading their mapping files.
             */
            vcsInfo {
                include = releaseKeystorePath != null
            }
            configure<CrashlyticsExtension> {
                mappingFileUploadEnabled = releaseKeystorePath != null
            }
            /*
             * Bundle native debug symbols into the AAB so Google Play can
             * symbolicate native crash stack traces. Stripped from the user
             * download, so it has no impact on the delivered app size.
             */
            ndk {
                debugSymbolLevel = "FULL"
            }
        }
        /*
         * The Baseline Profile plugin derives nonMinifiedRelease and benchmarkRelease from release,
         * but not its Crashlytics setting: without this, every benchmark run would upload its
         * mapping file to the production project. Neither build type is ever shipped.
         */
        configureEach {
            if (name != "release") {
                configure<CrashlyticsExtension> {
                    mappingFileUploadEnabled = false
                }
            }
        }
    }
}

// The profile is generated by :tools:baseline-profile on a device and committed under
// src/main/generated/baselineProfiles, so a plain build packages it without a device attached.
baselineProfile {
    automaticGenerationDuringBuild = false
    saveInSrc = true
    mergeIntoMain = true
    // Also writes a startup profile, which R8 uses to lay out the classes a cold start loads in the
    // primary dex file
    dexLayoutOptimization = true
}

dependencies {
    implementation(projects.shared)

    // Native Android UI
    implementation(projects.android.designsystem)
    implementation(projects.android.navigation)
    // Why: settings.gradle.kts includes every native screen module, so adding one edits no shared file.
    rootProject.subprojects
        .filter { module -> module.path.startsWith(":android:feature:") }
        .forEach { module -> implementation(module) }

    // Features
    implementation(projects.feature.materialYou)
    implementation(projects.feature.preferences.themeSelection)
    implementation(projects.feature.preferences.appLanguage)
    implementation(projects.feature.readingPlan)
    implementation(projects.feature.day)
    implementation(projects.feature.deleteProgress)
    implementation(projects.feature.preferences.editPlanStartDate)
    implementation(projects.feature.login)
    implementation(projects.feature.dayStudy)
    implementation(projects.core.connection)
    implementation(projects.feature.connectionTrouble)
    implementation(projects.feature.syncStatus)

    // Core
    implementation(projects.core.books)
    implementation(projects.core.model)
    implementation(projects.core.provider.koin)
    implementation(projects.core.provider.language)
    implementation(projects.core.provider.room)
    implementation(projects.core.utils)
    implementation(projects.core.provider.analytics)
    implementation(projects.core.watchLink)
    implementation(projects.core.date)
    implementation(projects.core.provider.appCheck)
    // The App Check debug provider, only in debug builds (core/provider/app_check finds it by name)
    debugImplementation(project.dependencies.platform(libs.firebase.bom))
    debugImplementation(libs.firebase.appcheck.debug)
    implementation(projects.core.plan)
    implementation(projects.core.readingReminder)
    implementation(projects.core.todayReading)
    implementation(projects.core.sync)
    implementation(projects.core.preferences.themeSelection)
    implementation(projects.core.preferences.materialYou)
    implementation(projects.core.provider.dataStore)
    implementation(projects.core.provider.platform)

    // DB
    implementation(libs.androidx.room.runtime)

    // Koin
    implementation(project.dependencies.platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.compose.viewmodel)

    // Data Layer: the paired watch asks this app for the account
    implementation(libs.play.services.wearable)
    implementation(libs.kotlinx.coroutines.playServices)

    // Logging
    implementation(libs.kermit)

    // The home screen widget
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)

    // WorkManager
    implementation(libs.androidx.work.runtime.ktx)

    // Installs the Baseline Profile where the Play Store did not, such as a sideloaded APK
    implementation(libs.androidx.profileinstaller)
    baselineProfile(projects.tools.baselineProfile)

    // Compose: the app's own Android code takes it from androidx, as the native screens do
    implementation(project.dependencies.platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.materialIconsCore)
    implementation(libs.androidx.compose.ui.core)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtimeCompose)

    // Unit tests
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.kotlin.reflect)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.kotlinx.datetime)
    testImplementation(libs.androidx.glance.appwidgetTesting)

    // The end-to-end flows on the native root, on a device (src/androidTest, docs/testing/end-to-end-tests.md)
    androidTestImplementation(projects.android.noteDrawing)
    androidTestImplementation(libs.androidx.ink.geometry)
    androidTestImplementation(libs.androidx.ink.strokes)
    androidTestImplementation(projects.shared.testing)
    androidTestImplementation(libs.kotlin.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
    // Why: Compose's ui-test pulls an Espresso that calls InputManager.getInstance, which Android 16 removed.
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(project.dependencies.platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.testJunit4Android)
    // Why: E2eTestApplication turns Crashlytics' collection off, as MainApplication does on a debug build.
    androidTestImplementation(project.dependencies.platform(libs.firebase.bom))
    androidTestImplementation(libs.firebase.crashlytics)
    // Why: runComposeUiTest hosts its content in this manifest's ComponentActivity, which must be in the app under test.
    debugImplementation(libs.androidx.compose.ui.testManifest)
}

tasks.withType<KotlinJvmCompile>().configureEach {
    compilerOptions.jvmTarget.set(JvmTarget.fromTarget(libs.versions.jvmTarget.get()))
}

// Why: BaselineProfileClassesTest reads the committed profile, which is no input of the unit tests by itself. Without
// this, a change to the profile alone would leave them up to date, or bring their last result from the build cache.
tasks.withType<Test>().configureEach {
    inputs
        .dir("src/main/generated/baselineProfiles")
        .withPropertyName("baselineProfiles")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}

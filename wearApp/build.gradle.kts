import com.bibleplanner.buildlogic.CheckForbiddenDependenciesTask
import com.bibleplanner.buildlogic.StoreScreenshotsSeedPart
import com.bibleplanner.buildlogic.configureKotlinJvmTarget
import com.bibleplanner.buildlogic.configurePlayArtTests
import com.bibleplanner.buildlogic.getAndroidSdkVersions
import com.bibleplanner.buildlogic.getStoreScreenshotsSeedFolder
import com.bibleplanner.buildlogic.javaVersion
import com.bibleplanner.buildlogic.loadAppCheckDebugToken
import com.bibleplanner.buildlogic.loadDevSignInSecret
import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import com.google.gms.googleservices.GoogleServicesTask

// The Wear OS app: see docs/architecture/wear-app.md.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

// Set only by the release workflow, as in androidApp/build.gradle.kts.
val releaseKeystorePath: String? = System.getenv("ANDROID_KEYSTORE_PATH")

/*
 * Google Play wants a version code of its own for each bundle of one application, across the phone and the watch.
 * Both come from version.xcconfig: the phone's build 66 is the watch's 1000066, so the two never meet and the watch's
 * always tells which phone build it shipped with.
 */
val wearVersionCodeOffset = 1_000_000

val sdkVersions = getAndroidSdkVersions()

android {
    namespace = "com.quare.bibleplanner.wear"
    buildFeatures {
        // Why: the App Check debug token and the test accounts' secret reach the debug build as string resources.
        resValues = true
    }
    compileSdk {
        version = release(sdkVersions.compileSdk) { minorApiLevel = sdkVersions.compileSdkMinor }
    }
    defaultConfig {
        // Why: the phone's id, so Google Play treats both as one application and the Data Layer connects them.
        applicationId = "com.quare.bibleplanner"
        minSdk = libs.versions.android.wearMinSdk
            .get()
            .toInt()
        targetSdk = sdkVersions.targetSdk
        versionCode = wearVersionCodeOffset + project.property("versionCode").toString().toInt()
        versionName = project.property("versionName").toString()
        // Why: only the debug build type below carries the token, so a shipped build never does.
        resValue("string", "app_check_debug_token", "")
        resValue("string", "dev_sign_in_secret", "")
    }
    compileOptions {
        sourceCompatibility = javaVersion
        targetCompatibility = javaVersion
    }
    // Why: the store screenshots of both watches draw the same sample reading.
    sourceSets
        .getByName("test")
        .kotlin
        .srcDir(getStoreScreenshotsSeedFolder(StoreScreenshotsSeedPart.WATCH_SCREENS))

    testOptions {
        // Why: the screens' tests run under Robolectric, where the strings render empty without the module's resources.
        unitTests.isIncludeAndroidResources = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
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
            signingConfig = signingConfigs.getByName(if (releaseKeystorePath != null) "release" else "debug")
            // Why: only a shipped build needs these two, and both keep R8 from the build cache (androidApp's script).
            vcsInfo {
                include = releaseKeystorePath != null
            }
            configure<CrashlyticsExtension> {
                mappingFileUploadEnabled = releaseKeystorePath != null
            }
            ndk {
                debugSymbolLevel = "FULL"
            }
        }
    }
}

configureKotlinJvmTarget()
configurePlayArtTests()

/*
 * Why: the watch is the same Firebase app as the phone (same application id), so both read one file. Set per variant,
 * after the plugin registered its task: the plugin's own value, this module's folder, would win over a configureEach.
 */
androidComponents {
    onVariants { variant ->
        val variantName = variant.name.replaceFirstChar { char -> char.uppercase() }
        tasks.named<GoogleServicesTask>("process${variantName}GoogleServices") {
            googleServicesJsonFiles.set(listOf(rootProject.file("androidApp/google-services.json")))
        }
    }
}

val checkForbiddenDependencies = tasks.register<CheckForbiddenDependenciesTask>("checkForbiddenDependencies") {
    group = "verification"
    description = "Fails when the watch app would ship the ads, the store billing or a phone screen."
    rootComponent.set(
        configurations.named("releaseRuntimeClasspath").flatMap { classpath ->
            classpath.incoming.resolutionResult.rootComponent
        },
    )
    forbiddenPrefixes.set(
        setOf(
            "com.android.billingclient:",
            "com.google.android.gms:play-services-ads:",
            "com.google.android.ump:",
            "com.revenuecat.purchases:",
            ":android:",
            ":core:provider:ads:",
            ":core:provider:billing:",
            ":core:provider:koin:",
            ":feature:",
            ":shared:",
        ),
    )
}

tasks.named { taskName -> taskName == "preReleaseBuild" || taskName == "check" }.configureEach {
    dependsOn(checkForbiddenDependencies)
}

dependencies {
    // Core
    implementation(projects.core.books)
    implementation(projects.core.chapterListening)
    implementation(projects.core.connection)
    implementation(projects.core.date)
    implementation(projects.core.devices)
    implementation(projects.core.devSignIn)
    implementation(projects.core.episodes)
    implementation(projects.core.model)
    implementation(projects.core.network)
    implementation(projects.core.plan)
    implementation(projects.core.todayReading)
    implementation(projects.core.watch)
    implementation(projects.core.watchLink)
    implementation(projects.core.provider.analytics)
    implementation(projects.core.provider.appCheck)
    implementation(projects.core.provider.crashlytics)
    implementation(projects.core.provider.dataStore)
    implementation(projects.core.provider.language)
    implementation(projects.core.provider.room)
    implementation(projects.core.provider.supabase)
    implementation(projects.core.remoteConfig)
    implementation(projects.core.search)
    implementation(projects.core.sync)
    implementation(projects.core.user)
    implementation(projects.core.utils)
    implementation(projects.core.utils.jsonReader)
    implementation(libs.quare.connectivity)
    // The App Check debug provider, only in debug builds (core/provider/app_check finds it by name)
    debugImplementation(project.dependencies.platform(libs.firebase.bom))
    debugImplementation(libs.firebase.appcheck.debug)

    // DB
    implementation(libs.androidx.room.runtime)

    // The episodes' and the series' pictures
    implementation(libs.coil.compose)
    implementation(libs.coil.network.ktor)

    // Logging
    implementation(libs.kermit)

    // Tile and complications
    implementation(libs.androidx.wear.complications.dataSourceKtx)
    implementation(libs.androidx.wear.protolayout.material3)
    implementation(libs.androidx.wear.tiles)

    // The way back to the player from the watch face and the recents
    implementation(libs.androidx.wear.ongoing)

    // Background sync
    implementation(libs.androidx.work.runtime.ktx)

    // The paired phone: the Data Layer to ask it for the account, and links to open on it
    implementation(libs.play.services.wearable)
    implementation(libs.kotlinx.coroutines.playServices)
    implementation(libs.androidx.wear.remoteInteractions)
    implementation(libs.androidx.concurrent.futuresKtx)

    // Koin
    implementation(project.dependencies.platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.compose.viewmodel)

    // Wear Compose, on the phone's Compose BOM
    implementation(project.dependencies.platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.materialIconsExtended)
    implementation(libs.androidx.compose.ui.core)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.wear.compose.foundation)
    implementation(libs.androidx.wear.compose.material3)
    implementation(libs.androidx.wear.compose.navigation3)
    implementation(libs.androidx.lifecycle.runtimeCompose)
    implementation(libs.androidx.lifecycle.viewmodelNavigation3)
    implementation(libs.navigation3.runtime)
    implementation(libs.navigation3.ui)

    // Why: the screens' tests start its empty activity, which an application only finds in its own debug manifest.
    debugImplementation(libs.androidx.compose.ui.testManifest)

    // Why: draws the Tile of the store screenshots (WearPlayArtCaptures). A library only the tests have gets no R class in
    // an application's unit tests, and the renderer needs its own.
    debugImplementation(libs.androidx.wear.tiles.renderer)

    // Unit tests
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.koin.test)
    testImplementation(libs.androidx.compose.ui.testJunit4Android)
    testImplementation(libs.robolectric)
    testImplementation(projects.android.screenshots.testing)
    testImplementation(project.dependencies.platform(libs.firebase.bom))
    testImplementation(libs.firebase.analytics)
    testImplementation(project.dependencies.platform(libs.supabase.bom))
    testImplementation(libs.supabase.functions)
    testImplementation(libs.ktor.client.core)
    testImplementation(libs.kotlinx.io.core)
}

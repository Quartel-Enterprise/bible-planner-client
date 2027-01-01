package com.bibleplanner.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType
import java.io.File

// The Google Play art of a native Android screen: the module's unit tests draw its android/* screen under
// Robolectric as a bare PNG per device and language (*PlayArtCaptures, from :android:screenshots:testing), which
// scripts/store-screenshots/listing-art/compose.mjs lays out, and the README's opening image (scripts/readme-hero)
// takes the English phone's plan and the English watch's Today from (-PreadmeHero). Nothing is framed here. See
// docs/store-listing-screenshots.md.
private const val PLAY_ART_ROOT = "outputs/play-art-captures"
private const val PLAY_ART_OUTPUT_PROPERTY = "playArt.outputDir"
private const val PLAY_ART_EPISODES_PROPERTY = "playArt.episodesDir"
private const val PLAY_ART_LOCALES_PROPERTY = "playArt.locales"
private const val PLAY_ART_DEVICES_PROPERTY = "playArt.devices"
private const val PLAY_ART_GRADLE_PROPERTY = "playArt"
private const val README_HERO_GRADLE_PROPERTY = "readmeHero"
private const val README_HERO_LOCALE = "en-US"
private const val README_HERO_DEVICE = "playphone"
private const val PLAY_ART_CLASS_PATTERN = "*PlayArtCaptures"
private const val ART_LOCALES_VARIABLE = "ART_LOCALES"
private const val LOCALES_TABLE = "scripts/store-screenshots/locales.tsv"
private const val EPISODE_PICTURES = "scripts/store-screenshots/episodes"
private const val PREPARED_PICTURES = "store-screenshots/pictures"
private const val PREPARE_PICTURES_SCRIPT = "scripts/store-screenshots/prepare-pictures.mjs"
private const val SCREENSHOT_TESTING_MODULE = ":android:screenshots:testing"

/**
 * Wires a native screen module's Play art captures (*PlayArtCaptures over :android:screenshots:testing), with
 * [configurePlayArtTests].
 */
fun Project.configurePlayStoreScreenshots() {
    extensions.configure<LibraryExtension> {
        // Why: without the module's resources on the Robolectric classpath its strings render empty.
        testOptions.unitTests.isIncludeAndroidResources = true
    }

    dependencies {
        add("testImplementation", libs.findLibrary("androidx-compose-ui-testManifest").get())
        // Why: the same Robolectric and Compose test versions the shared modules' tests resolve, and the
        // PlayArtCaptures base.
        add("testImplementation", project(SCREENSHOT_TESTING_MODULE))
    }

    configurePlayArtTests()
}

/**
 * Hands the unit tests what the Play art captures draw with. An ordinary unit test run draws them too, so a screen that
 * stops rendering fails CI's build job; `-PplayArt` runs them alone. ART_LOCALES narrows them to some listing languages,
 * and `-PreadmeHero` to the English phone and watch that scripts/readme-hero takes. :wearApp calls it on its own: its
 * captures (WearPlayArtCaptures) have a device and a base of their own.
 */
fun Project.configurePlayArtTests() {
    val playArtDir = rootProject.layout.buildDirectory
        .dir(PLAY_ART_ROOT)
        .get()
        .asFile
    val localesTable = rootProject.file(LOCALES_TABLE)
    val drawsReadmeHero = providers.gradleProperty(README_HERO_GRADLE_PROPERTY).isPresent
    val locales = readPlayArtLocales(
        table = localesTable,
        wanted = if (drawsReadmeHero) {
            README_HERO_LOCALE
        } else {
            providers.environmentVariable(ART_LOCALES_VARIABLE).orNull
        },
    )
    val generatesPlayArtAlone = providers.gradleProperty(PLAY_ART_GRADLE_PROPERTY).isPresent || drawsReadmeHero
    // Why: what prepare-pictures.mjs put together, the covers and drawings of a private repository among it; a checkout
    // without them, CI's, draws the versioned pictures and no books' covers.
    val preparedPictures = rootProject.layout.buildDirectory
        .dir(PREPARED_PICTURES)
        .get()
        .asFile
    val arePicturesPrepared = preparedPictures.isDirectory
    val pictures = if (arePicturesPrepared) preparedPictures else rootProject.file(EPISODE_PICTURES)
    val drawsListing = providers.gradleProperty(PLAY_ART_GRADLE_PROPERTY).isPresent
    configureRobolectricTests()
    tasks.withType<Test>().configureEach {
        if (generatesPlayArtAlone) filter.includeTestsMatching(PLAY_ART_CLASS_PATTERN)
        systemProperty(PLAY_ART_OUTPUT_PROPERTY, playArtDir.absolutePath)
        systemProperty(PLAY_ART_LOCALES_PROPERTY, locales.joinToString(","))
        systemProperty(PLAY_ART_DEVICES_PROPERTY, if (drawsReadmeHero) README_HERO_DEVICE else "")
        systemProperty(PLAY_ART_EPISODES_PROPERTY, pictures.absolutePath)
        inputs.file(localesTable)
        inputs.dir(pictures)
        doFirst {
            // Why: a listing made without them would go out with the old pictures, and nothing would say so.
            check(!drawsListing || arePicturesPrepared) {
                "The listing's captures need the covers: run node $PREPARE_PICTURES_SCRIPT first"
            }
        }
        // Why: the captures are no declared output, since every module writes into the one folder compose.mjs reads,
        // so a run asked for them always draws them. A build cache hit would restore the test results without them,
        // so it is no more allowed than an up-to-date skip.
        if (generatesPlayArtAlone) {
            outputs.upToDateWhen { false }
            outputs.cacheIf { false }
        }
    }
}

// The listing tags of locales.tsv, or those of them ART_LOCALES names. A tag the table hasn't fails the build, which
// would otherwise draw nothing for it and pass.
private fun readPlayArtLocales(
    table: File,
    wanted: String?,
): List<String> {
    val tags = readListingLocales(table).map { locale -> locale.tag }
    val asked = wanted
        ?.split(',')
        ?.map { tag -> tag.trim() }
        ?.filter { tag -> tag.isNotEmpty() }
        .orEmpty()
    val unknown = asked.filterNot { tag -> tag in tags }
    check(unknown.isEmpty()) { "$ART_LOCALES_VARIABLE names ${unknown.joinToString()}, which locales.tsv hasn't" }
    return if (asked.isEmpty()) tags else tags.filter { tag -> tag in asked }
}

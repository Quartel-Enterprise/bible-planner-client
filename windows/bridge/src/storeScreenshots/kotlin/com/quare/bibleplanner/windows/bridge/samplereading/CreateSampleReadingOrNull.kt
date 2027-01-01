package com.quare.bibleplanner.windows.bridge.samplereading

import com.quare.bibleplanner.storescreenshots.StoreScreenshotsClock
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsMedia
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsNarration
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsReader
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsRun
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsScreen
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsSeed
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsTimeline
import com.quare.bibleplanner.storescreenshots.createSilentAudio
import com.quare.bibleplanner.storescreenshots.createStoreScreenshotsModule
import com.quare.bibleplanner.storescreenshots.getSampleLanguage
import org.koin.core.Koin
import org.koin.core.module.Module
import java.io.File

private const val THEME_VARIABLE = "BIBLE_PLANNER_SAMPLE_READING"
private const val LANGUAGE_VARIABLE = "BIBLE_PLANNER_SAMPLE_LANGUAGE"
private const val PICTURES_VARIABLE = "BIBLE_PLANNER_SAMPLE_PICTURES"
private const val COVERS_SERVER_VARIABLE = "BIBLE_PLANNER_SAMPLE_COVERS_SERVER"
private const val LISTING_VARIABLE = "BIBLE_PLANNER_SAMPLE_LISTING"
private const val DEFAULT_LANGUAGE_TAG = "en-US"
private const val DARK_THEME = "dark"
private const val LIGHT_THEME = "light"
private const val DATA_MARKER = "sample-reading"
private const val PREFERENCES_FACTORY_PROPERTY = "java.util.prefs.PreferencesFactory"

/*
 * Why: only a build with -Pbibleplanner.storeScreenshots=true compiles this file; every other one gets the twin in
 * storeScreenshotsOff. The variable is the theme, `dark` or `light`. scripts/readme-hero/capture-windows.ps1 sets it alone,
 * for the plan in English; scripts/store-screenshots/capture-windows.ps1 adds the language, the episodes' pictures
 * (scripts/store-screenshots/episodes), the address of the Supabase project the books' covers come from and, when it
 * walks past the plan, what the listing's other screens show.
 */
internal fun createSampleReadingOrNull(): SampleReading? {
    val theme = System.getenv(THEME_VARIABLE) ?: return null
    check(theme == DARK_THEME || theme == LIGHT_THEME) {
        "$THEME_VARIABLE is $DARK_THEME or $LIGHT_THEME, not $theme"
    }
    // Why: the seed marks days as read, which must never reach the plan of whoever runs it. Only the script marks folders.
    check(listOf("APPDATA", "LOCALAPPDATA").all(::isMarked)) {
        "The sample reading needs data folders of its own: run a capture-windows.ps1 of scripts"
    }
    System.setProperty(PREFERENCES_FACTORY_PROPERTY, InMemoryPreferencesFactory::class.java.name)
    return StoreScreenshotsReadingOnWindows(
        picturesFolder = System.getenv(PICTURES_VARIABLE)?.let(::File),
        coversServer = System.getenv(COVERS_SERVER_VARIABLE),
        hasListingScreens = System.getenv(LISTING_VARIABLE).toBoolean(),
        languageTag = System.getenv(LANGUAGE_VARIABLE) ?: DEFAULT_LANGUAGE_TAG,
        isDark = theme == DARK_THEME,
    )
}

private fun isMarked(variable: String): Boolean {
    val folder = System.getenv(variable).orEmpty()
    return folder.isNotBlank() && File(folder, DATA_MARKER).exists()
}

private class StoreScreenshotsReadingOnWindows(
    private val picturesFolder: File?,
    private val coversServer: String?,
    private val hasListingScreens: Boolean,
    languageTag: String,
    isDark: Boolean,
) : SampleReading {
    private val run = StoreScreenshotsRun(
        languageTag = languageTag,
        isDark = isDark,
        screen = StoreScreenshotsScreen.PLAN,
    )
    private val clock = StoreScreenshotsClock()

    // Why: the app opens once per language and the script walks through it, so every screen's part is there at once.
    private val listingScreens = listOf(
        StoreScreenshotsScreen.EPISODES,
        StoreScreenshotsScreen.ANNOTATIONS,
        StoreScreenshotsScreen.CHAT,
    )

    override val modules: List<Module> = listOfNotNull(
        picturesFolder?.let(::createMediaModule),
        createStoreScreenshotsModule(
            run = run,
            clock = clock,
            coversAccess = coversServer?.let(::SupabaseCoversAccess),
        ),
    )

    override suspend fun seed(koin: Koin) {
        val seed = StoreScreenshotsSeed(
            koin = koin,
            clock = clock,
            reader = StoreScreenshotsReader.WEEKS_IN,
        )
        seed.seedReading(run)
        if (hasListingScreens) {
            listingScreens.forEach { screen -> seed.seedScreen(run.copy(screen = screen)) }
        }
    }

    private fun createMediaModule(picturesFolder: File): Module = StoreScreenshotsMedia(
        language = getSampleLanguage(run.languageTag),
        // Why: escaped, with the slash before the drive that a file:// address takes, so a # or % in the path holds.
        picturesDirectory = picturesFolder.absoluteFile
            .toURI()
            .rawPath
            .trimEnd('/'),
        silentAudioPath = writeSilentAudio(),
        narrationVerses = StoreScreenshotsNarration.createStillVerses(),
        introductionTimeline = StoreScreenshotsTimeline.STILL,
    ).createModule()

    private fun writeSilentAudio(): String = File(System.getenv("LOCALAPPDATA"), "silence.wav")
        .apply { writeBytes(createSilentAudio()) }
        .path
}

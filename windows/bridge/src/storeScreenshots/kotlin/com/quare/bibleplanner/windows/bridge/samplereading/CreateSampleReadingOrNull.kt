package com.quare.bibleplanner.windows.bridge.samplereading

import com.quare.bibleplanner.storescreenshots.StoreScreenshotsClock
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsReader
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsRun
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsScreen
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsSeed
import com.quare.bibleplanner.storescreenshots.createStoreScreenshotsModule
import org.koin.core.Koin
import org.koin.core.module.Module
import java.io.File

private const val THEME_VARIABLE = "BIBLE_PLANNER_SAMPLE_READING"
private const val DATA_MARKER = "sample-reading"
private const val PREFERENCES_FACTORY_PROPERTY = "java.util.prefs.PreferencesFactory"

/*
 * Why: only a build with -Pbibleplanner.storeScreenshots=true compiles this file; every other one gets the twin in
 * storeScreenshotsOff. The variable is the theme, `dark` or `light`, and scripts/readme-hero/capture-windows.ps1 sets it.
 */
internal fun createSampleReadingOrNull(): SampleReading? {
    val theme = System.getenv(THEME_VARIABLE) ?: return null
    // Why: the seed marks days as read, which must never reach the plan of whoever runs it. Only the script marks a folder.
    val data = System.getenv("APPDATA").orEmpty()
    check(data.isNotBlank() && File(data, DATA_MARKER).exists()) {
        "The sample reading needs a data folder of its own: run scripts/readme-hero/capture-windows.ps1"
    }
    System.setProperty(PREFERENCES_FACTORY_PROPERTY, InMemoryPreferencesFactory::class.java.name)
    return StoreScreenshotsReadingOnWindows(isDark = theme == "dark")
}

private class StoreScreenshotsReadingOnWindows(
    isDark: Boolean,
) : SampleReading {
    private val run = StoreScreenshotsRun(
        languageTag = "en-US",
        isDark = isDark,
        screen = StoreScreenshotsScreen.PLAN,
    )
    private val clock = StoreScreenshotsClock()

    override val modules: List<Module> = listOf(
        createStoreScreenshotsModule(
            run = run,
            clock = clock,
        ),
    )

    override suspend fun seed(koin: Koin) {
        StoreScreenshotsSeed(
            koin = koin,
            clock = clock,
            reader = StoreScreenshotsReader.WEEKS_IN,
        ).seed(run)
    }
}

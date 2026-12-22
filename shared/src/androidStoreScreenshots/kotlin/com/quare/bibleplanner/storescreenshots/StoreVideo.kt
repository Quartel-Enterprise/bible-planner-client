package com.quare.bibleplanner.storescreenshots

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.AndroidSQLiteDriver
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.datastore.DataStoreFactory
import com.quare.bibleplanner.core.datastore.createCommonDataStore
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.MainTabRequests
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import com.quare.bibleplanner.core.utils.isDebuggable
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.applanguage.presentation.utils.applyAppLanguageLocale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.mp.KoinPlatform
import java.io.File

/*
 * Why: the Play preview video (docs/store-video.md) records the real Android app on the store captures' sample reading.
 * A debug build starts on it when files/store-video, which scripts/store-video/record.py writes with run-as, holds a
 * language tag, `dark` or `light`, and the code of the screen to open (StoreScreenshotsScreen). It runs on a Room and a
 * DataStore of its own, so the developer's data outlives a run. Only a build with
 * -Pbibleplanner.storeScreenshots=true compiles this file; every other one gets the twin in androidStoreScreenshotsOff.
 */
object StoreVideo {
    private const val FLAG = "store-video"
    private const val FLAG_PARTS = 3
    private const val READY = "store-video.ready"
    private const val DATABASE = "store-video.db"
    private const val DATA_DIRECTORY = "store-video-data"
    private const val PICTURES_DIRECTORY = "store-video-pictures"

    private var session: Session? = null

    // Why: read before Koin starts, whose graph these replace parts of; empty when nobody asked for the sample reading.
    fun createModules(context: Context): List<Module> {
        val flag = File(context.filesDir, FLAG)
        if (!context.isDebuggable() || !flag.exists()) return emptyList()
        val run = readRun(flag) ?: return emptyList()
        val language = getSampleLanguage(run.languageTag)
        val session = Session(
            run = run,
            clock = StoreScreenshotsClock(),
            ready = File(context.filesDir, READY),
        )
        this.session = session
        val data = File(context.filesDir, DATA_DIRECTORY)
        if (!session.ready.exists()) {
            context.deleteDatabase(DATABASE)
            data.deleteRecursively()
        }
        data.mkdirs()
        /*
         * Why: the activity reads its language before Koin's is known, from the app's preferences; record.py puts the
         * developer's back.
         */
        context.applyAppLanguageLocale(language)
        val silence = File(data, "silence.wav").apply { if (!exists()) writeBytes(createSilentAudio()) }
        return listOf(
            StoreScreenshotsMedia(
                language = language,
                picturesDirectory = File(context.filesDir, PICTURES_DIRECTORY).absolutePath,
                silentAudioPath = silence.absolutePath,
                narrationVerses = StoreScreenshotsNarration.createSpokenVerses(
                    StoreScreenshotsBible.sampleVersesOf(StoreScreenshotsBible.versionIdOf(language)),
                ),
                introductionTimeline = StoreScreenshotsTimeline.PLAYING,
            ).createModule(),
            createStoreScreenshotsModule(
                run = session.run,
                clock = session.clock,
            ),
            module {
                single<RoomDatabase.Builder<AppDatabase>> {
                    Room
                        .databaseBuilder<AppDatabase>(
                            context = context,
                            name = context.getDatabasePath(DATABASE).absolutePath,
                        ).setDriver(AndroidSQLiteDriver())
                }
                single<DataStoreFactory> {
                    DataStoreFactory { name, _ ->
                        createCommonDataStore(name) { fileName -> File(data, fileName).absolutePath }
                    }
                }
            },
        )
    }

    /*
     * Why: the first launch writes the sample reading in the background, since seeding on the main thread makes a slow
     * emulator kill the app, and marks it ready. record.py waits for that mark and launches the app again for each
     * scene, which then opens its screen on the finished reading. A seed that fails says why in logcat.
     */
    fun seedOrOpen() {
        val session = session ?: return
        val koin = KoinPlatform.getKoin()
        if (session.ready.exists()) {
            session.run.screen.tab
                ?.let(koin.get<MainTabRequests>()::request)
            session.run.screen.route
                ?.let(koin.get<Navigator>()::navigate)
            return
        }
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            suspendRunCatching {
                val seed = StoreScreenshotsSeed(
                    koin = koin,
                    clock = session.clock,
                    reader = StoreScreenshotsReader.FIRST_DAY,
                )
                seed.seedReading(session.run)
                getSeededScreens(session.run).forEach { screen -> seed.seedScreen(session.run.copy(screen = screen)) }
            }.onSuccess { session.ready.writeText("") }
                .onFailure { error -> Logger.e(error) { "Seeding the store video's sample reading failed" } }
        }
    }

    // Why: a flag a failed recording left half written would stop the app at every launch, so it is dropped.
    private fun readRun(flag: File): StoreScreenshotsRun? {
        val content = flag.readText().trim()
        val parts = content.split(' ')
        val screen = StoreScreenshotsScreen.entries.firstOrNull { it.code == parts.last() }
        if (parts.size != FLAG_PARTS || screen == null) {
            Logger.e { "Ignoring files/$FLAG, which names no screen of the sample reading: $content" }
            flag.delete()
            return null
        }
        return StoreScreenshotsRun(
            languageTag = parts[0],
            isDark = parts[1] == "dark",
            screen = screen,
        )
    }

    // Why: highlights and notes stand in for the narration in Spanish, which the app narrates no version of.
    private fun getSeededScreens(run: StoreScreenshotsRun): List<StoreScreenshotsScreen> = listOf(
        if (getSampleLanguage(run.languageTag) == Language.SPANISH) {
            StoreScreenshotsScreen.ANNOTATIONS
        } else {
            StoreScreenshotsScreen.READ
        },
        StoreScreenshotsScreen.CHAT,
    )

    private class Session(
        val run: StoreScreenshotsRun,
        val clock: StoreScreenshotsClock,
        val ready: File,
    )
}

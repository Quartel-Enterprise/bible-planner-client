package com.quare.bibleplanner.storescreenshots

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.quare.bibleplanner.core.chapterlistening.domain.controller.ChapterListeningController
import com.quare.bibleplanner.core.chapterlistening.domain.model.ReaderSidePanel
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ReaderSidePanelRepository
import com.quare.bibleplanner.core.datastore.DataStoreFactory
import com.quare.bibleplanner.core.datastore.createCommonDataStore
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.navigation.MainTabRequests
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.mp.KoinPlatform
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.create
import platform.Foundation.writeToFile

/*
 * Why: the App Store captures (docs/store-listing-screenshots.md) launch a Debug build with the -StoreScreenshots*
 * arguments. Every launch then runs on a database and a DataStore of its own, made fresh, and on a fake Supabase
 * (StoreScreenshotsServer), seeded with the sample reading before the first screen reads it, and opens the screen
 * asked for. The iOS app's launches come from a UI test, the Mac app's from capture-mac.sh. Only a Debug Xcode build
 * compiles this file (-Pbibleplanner.storeScreenshots=true); every other framework gets the no-op twin in
 * appleStoreScreenshotsOff.
 */
object StoreScreenshots {
    private const val DIRECTORY_NAME = "store-screenshots"
    private const val DATABASE_FILE_NAME = "store-screenshots.db"

    private var run: StoreScreenshotsRun? = null
    private var directory: String? = null
    private var media: StoreScreenshotsMedia? = null
    private val clock = StoreScreenshotsClock()

    /*
     * Why: before initializeKoinForIos or initializeKoinForMacos, which read the overrides createStoreScreenshotsModules
     * returns.
     */
    fun prepare(
        languageTag: String,
        isDark: Boolean,
        screenCode: String?,
        picturesDirectory: String?,
    ) {
        run = StoreScreenshotsRun(
            languageTag = languageTag,
            isDark = isDark,
            screen = StoreScreenshotsScreen.fromCode(screenCode),
        )
        val freshDirectory = createFreshDirectory()
        directory = freshDirectory
        media = StoreScreenshotsMedia(
            language = getSampleLanguage(languageTag),
            picturesDirectory = checkNotNull(picturesDirectory) {
                "-StoreScreenshotsPictures names the folder of scripts/store-screenshots/episodes"
            },
            silentAudioPath = writeSilentAudio(freshDirectory),
            narrationVerses = StoreScreenshotsNarration.createStillVerses(),
            introductionTimeline = StoreScreenshotsTimeline.STILL,
        )
    }

    // Why: blocks the launch until the reading is there, off the main thread, so no seed step waits on it.
    fun seedAndOpen() {
        val run = run ?: return
        val koin = KoinPlatform.getKoin()
        runBlocking(Dispatchers.Default) {
            StoreScreenshotsSeed(
                koin = koin,
                clock = clock,
                reader = StoreScreenshotsReader.WEEKS_IN,
            ).seed(run)
            // Why: beside a wide reader, the narration's shot shows its player and not the chapter's study.
            if (run.screen == StoreScreenshotsScreen.LISTENING) {
                koin.get<ReaderSidePanelRepository>().set(ReaderSidePanel.LISTEN)
            }
        }
        run.screen.tab?.let(koin.get<MainTabRequests>()::request)
        run.screen.route?.let(koin.get<Navigator>()::navigate)
        if (run.screen == StoreScreenshotsScreen.LISTENING) {
            koin.get<ChapterListeningController>().startChapter(
                chapter = ChapterLocationModel(
                    bookId = BookId.GEN,
                    chapterNumber = 1,
                ),
                shouldForceCanonOrder = false,
            )
        }
    }

    internal fun createModules(): List<Module> {
        val run = run ?: return emptyList()
        val directory = directory ?: return emptyList()
        val media = media ?: return emptyList()
        return listOf(
            media.createModule(),
            createStoreScreenshotsModule(
                run = run,
                clock = clock,
            ),
            module {
                single<RoomDatabase.Builder<AppDatabase>> {
                    Room
                        .databaseBuilder<AppDatabase>(name = "$directory/$DATABASE_FILE_NAME")
                        .setDriver(BundledSQLiteDriver())
                }
                single<DataStoreFactory> {
                    DataStoreFactory { name, _ ->
                        createCommonDataStore(name) { fileName -> "$directory/$fileName" }
                    }
                }
            },
        )
    }

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    private fun writeSilentAudio(directory: String): String {
        val path = "$directory/silence.wav"
        val bytes = createSilentAudio()
        val isWritten = bytes.usePinned { pinned ->
            NSData
                .create(
                    bytes = pinned.addressOf(0),
                    length = bytes.size.toULong(),
                ).writeToFile(
                    path = path,
                    atomically = true,
                )
        }
        check(isWritten) { "Couldn't write $path" }
        return path
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun createFreshDirectory(): String {
        val directory = NSTemporaryDirectory() + DIRECTORY_NAME
        val fileManager = NSFileManager.defaultManager
        fileManager.removeItemAtPath(
            path = directory,
            error = null,
        )
        fileManager.createDirectoryAtPath(
            path = directory,
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )
        return directory
    }
}

internal fun createStoreScreenshotsModules(): List<Module> = StoreScreenshots.createModules()

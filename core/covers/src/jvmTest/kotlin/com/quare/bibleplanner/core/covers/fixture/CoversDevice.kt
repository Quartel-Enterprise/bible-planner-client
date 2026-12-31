package com.quare.bibleplanner.core.covers.fixture

import com.quare.bibleplanner.core.covers.data.datasource.CoverDownloader
import com.quare.bibleplanner.core.covers.data.datasource.CoverFilesLocator
import com.quare.bibleplanner.core.covers.data.datasource.CoverLibrary
import com.quare.bibleplanner.core.covers.data.datasource.CoverStore
import com.quare.bibleplanner.core.covers.data.datasource.CoversRemoteDataSourceImpl
import com.quare.bibleplanner.core.covers.data.datasource.FileCoverStore
import com.quare.bibleplanner.core.covers.data.datasource.GzipCoverTextCompressor
import com.quare.bibleplanner.core.covers.data.mapper.CoverGreyMaker
import com.quare.bibleplanner.core.covers.data.mapper.createCoversJson
import com.quare.bibleplanner.core.covers.data.model.CoverDirectory
import com.quare.bibleplanner.core.covers.data.repository.CoverRepositoryImpl
import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.io.IOException
import kotlinx.io.files.Path
import java.io.File
import kotlin.time.Duration

// Why: a device with its own storage and clock, which the app can be started on again. Everything but the server is real.
@OptIn(ExperimentalCoroutinesApi::class)
internal class CoversDevice(
    private val testScope: TestScope,
    private val root: File,
) {
    private val dispatcher = StandardTestDispatcher(testScope.testScheduler)
    private val json = createCoversJson()
    val server = CoversServer(dispatcher)
    var now = 1_765_100_000_000L
        private set
    var isStorageFull = false
    var isStorageFailing = false
    lateinit var repository: CoverRepositoryImpl
        private set

    init {
        restart()
    }

    fun restart() {
        val fileStore = FileCoverStore(
            directory = CoverDirectory(Path(root.path)),
            compressor = GzipCoverTextCompressor(),
            dispatcher = dispatcher,
        )
        val library = CoverLibrary(
            store = object : CoverStore by fileStore {
                override suspend fun readTextOrNull(path: String): String? =
                    if (isStorageFailing) null else fileStore.readTextOrNull(path)

                override suspend fun delete(path: String) {
                    if (isStorageFailing) throw IOException("The storage doesn't answer")
                    fileStore.delete(path)
                }

                override suspend fun writeText(
                    path: String,
                    text: String,
                ) {
                    if (isStorageFull) throw IOException("No space left on device")
                    fileStore.writeText(
                        path = path,
                        text = text,
                    )
                }
            },
            json = json,
        )
        val locator = CoverFilesLocator(
            source = server.source,
            currentTimestampProvider = { now },
        )
        repository = CoverRepositoryImpl(
            library = library,
            locator = locator,
            downloader = CoverDownloader(
                remote = CoversRemoteDataSourceImpl(server.httpClient),
                locator = locator,
                library = library,
                greyMaker = CoverGreyMaker(),
                json = json,
            ),
            getBookSlug = bookSlugs::getValue,
            currentTimestampProvider = { now },
            applicationScope = ApplicationScope(CoroutineScope(SupervisorJob() + dispatcher)),
            dispatcher = dispatcher,
        )
    }

    fun passTime(duration: Duration) {
        now += duration.inWholeMilliseconds
    }

    // Why: every value a screen gets, the later ones too, as it keeps observing until the test ends.
    fun observe(
        bookId: BookId,
        kind: CoverKind,
    ): List<CoverAnimation?> {
        val covers = mutableListOf<CoverAnimation?>()
        testScope.backgroundScope.launch {
            repository
                .observeCover(
                    bookId = bookId,
                    kind = kind,
                ).collect(covers::add)
        }
        testScope.runCurrent()
        return covers
    }

    fun publishedCover(
        kind: CoverKind,
        book: String,
        version: String = "v3",
    ): CoverAnimation = CoverAnimation(
        coloredJson = server.coverOf(
            kind = kind,
            book = book,
            version = version,
        ),
        greyJson = if (kind == CoverKind.SERIES) {
            null
        } else {
            server.greyOf(
                kind = kind,
                book = book,
                version = version,
            )
        },
    )

    fun folders(): Set<String> = root
        .listFiles()
        .orEmpty()
        .filter(File::isDirectory)
        .map(File::getName)
        .toSet()

    // Why: a file as another version of the app could have left it.
    fun replaceFile(
        path: String,
        text: String,
    ) {
        File(
            root,
            "$path.z",
        ).also { it.parentFile.mkdirs() }.writeBytes(GzipCoverTextCompressor().toCompressedBytes(text))
    }

    fun deleteFile(path: String) {
        check(File(root, "$path.z").delete()) { "There was no $path to delete" }
    }
}

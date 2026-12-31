package com.quare.bibleplanner.core.covers.data.repository

import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.covers.fixture.CoversDevice
import com.quare.bibleplanner.core.model.book.BookId
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

internal class CoverRepositoryImplFailureTest {
    private val noCover = listOf<CoverAnimation?>(null)
    private lateinit var root: File
    private lateinit var device: CoversDevice

    @BeforeTest
    fun setUp() {
        root = createTempDirectory("covers").toFile()
    }

    @AfterTest
    fun tearDown() {
        root.deleteRecursively()
    }

    @Test
    fun `GIVEN no way to the files WHEN observing a cover THEN there is none and no file is asked for`() = runTest {
        // Given
        prepareScenario()
        device.server.isOffline = true

        // When
        val covers = device.observe(BookId.RUT, CoverKind.BOOK)

        // Then
        assertEquals(noCover, covers)
        assertEquals(emptyList(), device.server.requests)
    }

    @Test
    fun `GIVEN a stream that breaks WHEN downloading the first covers THEN there are none`() = runTest {
        // Given
        prepareScenario()
        device.server.cutStream(
            path = BOOK_PACK,
            part = device.server.coverOf(CoverKind.BOOK, "judges") + "\n",
        )

        // When
        val covers = device.observe(BookId.JDG, CoverKind.BOOK)

        // Then
        assertEquals(noCover, covers)
    }

    @Test
    fun `GIVEN a pack with fewer covers than the index WHEN downloading it THEN there are none`() = runTest {
        // Given
        prepareScenario()
        device.server.answer(
            path = BOOK_PACK,
            body = packLines().dropLast(1).joinToString("\n"),
        )

        // When
        val covers = device.observe(BookId.JDG, CoverKind.BOOK)

        // Then
        assertEquals(noCover, covers)
    }

    @Test
    fun `GIVEN a pack with more covers than the index WHEN downloading it THEN there are none`() = runTest {
        // Given
        prepareScenario()
        device.server.answer(
            path = BOOK_PACK,
            body = (packLines() + packLines().first()).joinToString("\n"),
        )

        // When
        val covers = device.observe(BookId.JDG, CoverKind.BOOK)

        // Then
        assertEquals(noCover, covers)
    }

    @Test
    fun `GIVEN a pack whose last cover is cut WHEN downloading it THEN there are none`() = runTest {
        // Given
        prepareScenario()
        device.server.answer(
            path = BOOK_PACK,
            body = device.server.packOf(CoverKind.BOOK).dropLast(20),
        )

        // When
        val covers = device.observe(BookId.JDG, CoverKind.BOOK)

        // Then
        assertEquals(noCover, covers)
    }

    @Test
    fun `GIVEN an upright cover that is no Lottie file WHEN downloading its pack THEN there are none`() = runTest {
        // Given
        prepareScenario()
        device.server.answer(
            path = BOOK_PACK,
            body = (packLines().dropLast(1) + NOT_LOTTIE).joinToString("\n"),
        )

        // When
        val covers = device.observe(BookId.AMO, CoverKind.BOOK)

        // Then
        assertEquals(noCover, covers)
    }

    @Test
    fun `GIVEN a wide cover that is no Lottie file WHEN downloading it THEN there is none`() = runTest {
        // Given
        prepareScenario()
        device.server.answer(
            path = RUTH_HEADER,
            body = NOT_LOTTIE,
        )

        // When
        val covers = device.observe(BookId.RUT, CoverKind.BOOK_HEADER)

        // Then
        assertEquals(noCover, covers)
    }

    @Test
    fun `GIVEN a series cover that is no Lottie file WHEN downloading its pack THEN there are none`() = runTest {
        // Given
        prepareScenario()
        device.server.answer(
            path = SERIES_PACK,
            body = List(3) { NOT_LOTTIE }.joinToString("\n"),
        )

        // When
        val covers = device.observe(BookId.RUT, CoverKind.SERIES)

        // Then
        assertEquals(noCover, covers)
    }

    @Test
    fun `GIVEN a full storage WHEN downloading the first covers THEN there are none`() = runTest {
        // Given
        prepareScenario()
        device.isStorageFull = true

        // When
        val covers = device.observe(BookId.RUT, CoverKind.BOOK)

        // Then
        assertEquals(noCover, covers)
    }

    @Test
    fun `GIVEN a first download that broke WHEN trying a minute later THEN the waiting screen gets its cover`() =
        runTest {
            // Given
            prepareScenario()
            device.server.cutStream(
                path = BOOK_PACK,
                part = packLines().first() + "\n",
            )
            val covers = device.observe(BookId.RUT, CoverKind.BOOK)
            device.server.restore()

            // When
            device.passTime(1.minutes)
            device.repository.refresh()
            device.observe(BookId.RUT, CoverKind.BOOK)

            // Then
            assertEquals(listOf(null, device.publishedCover(CoverKind.BOOK, "ruth")), covers)
        }

    @Test
    fun `GIVEN a failed download WHEN other covers are observed within the minute THEN asks for nothing`() = runTest {
        // Given
        prepareScenario()
        device.server.isOffline = true
        device.observe(BookId.RUT, CoverKind.BOOK)

        // When
        device.passTime(59.seconds)
        device.observe(BookId.RUT, CoverKind.BOOK)
        device.observe(BookId.AMO, CoverKind.BOOK)
        device.repository.refresh()

        // Then
        assertEquals(1, device.server.locationRequests)
    }

    @Test
    fun `GIVEN a start offline WHEN a wide or a series cover is observed within the minute THEN asks for nothing`() =
        runTest {
            // Given
            prepareScenario()
            device.server.isOffline = true
            device.repository.refresh()

            // When
            device.observe(BookId.RUT, CoverKind.BOOK_HEADER)
            device.observe(BookId.AMO, CoverKind.SERIES)

            // Then
            assertEquals(1, device.server.locationRequests)
        }

    @Test
    fun `GIVEN an index whose book is a path WHEN downloading THEN writes nothing`() = runTest {
        // Given
        prepareScenario()
        device.server.answer(
            path = "v3/index.json",
            body = """{"books":[{"book":"../../state","scene":[],"finale":[]}]}""",
        )

        // When
        val covers = device.observe(BookId.RUT, CoverKind.BOOK)

        // Then
        assertEquals(noCover, covers)
        assertEquals(emptySet(), device.folders())
    }

    @Test
    fun `GIVEN an index that names a book twice WHEN downloading THEN there are no covers`() = runTest {
        // Given
        prepareScenario()
        val ruth = """{"book":"ruth","scene":[],"finale":[]}"""
        device.server.answer(
            path = "v3/index.json",
            body = """{"books":[$ruth,$ruth]}""",
        )

        // When
        val covers = device.observe(BookId.RUT, CoverKind.BOOK)

        // Then
        assertEquals(noCover, covers)
    }

    @Test
    fun `GIVEN a kept index that cannot be read WHEN its verses are observed THEN the covers download again`() =
        runTest {
            // Given
            prepareScenario()
            device.repository.refresh()
            device.replaceFile(
                path = "v3/index.json",
                text = """{"books":[{"book":"ruth"}]}""",
            )

            // When
            val verses = device.repository.observeVerses(BookId.RUT).first()
            device.passTime(1.minutes)
            device.repository.refresh()

            // Then
            assertNull(verses)
            assertEquals(2, device.server.countOf(BOOK_PACK))
        }

    @Test
    fun `GIVEN a wide cover gone from the storage WHEN it is observed again THEN only it downloads again`() = runTest {
        // Given
        prepareScenario()
        device.observe(BookId.RUT, CoverKind.SERIES)
        device.observe(BookId.RUT, CoverKind.BOOK_HEADER)
        device.deleteFile("v3/book-headers/ruth.json")
        device.restart()
        device.observe(BookId.RUT, CoverKind.BOOK_HEADER)

        // When
        val covers = device.observe(BookId.RUT, CoverKind.BOOK_HEADER)

        // Then
        assertEquals(device.publishedCover(CoverKind.BOOK_HEADER, "ruth"), covers.last())
        assertEquals(listOf(2, 1, 1), listOf(RUTH_HEADER, BOOK_PACK, SERIES_PACK).map(device.server::countOf))
    }

    @Test
    fun `GIVEN a cover that goes missing twice WHEN observed within the minute THEN downloads again only once`() =
        runTest {
            // Given
            prepareScenario()
            device.repository.refresh()
            repeat(2) {
                device.deleteFile("v3/book-covers/ruth.json")
                device.observe(BookId.RUT, CoverKind.BOOK)
                device.observe(BookId.RUT, CoverKind.BOOK)
            }

            // When
            device.observe(BookId.RUT, CoverKind.BOOK)

            // Then
            assertEquals(2, device.server.countOf(BOOK_PACK))
        }

    @Test
    fun `GIVEN a state cleared during a download WHEN it ends THEN is not written back`() = runTest {
        // Given
        prepareScenario()
        device.repository.refresh()
        device.server.answerWith(RUTH_HEADER) {
            device.deleteFile("state.json")
            respond(
                device.server.coverOf(
                    kind = CoverKind.BOOK_HEADER,
                    book = "ruth",
                ),
            )
        }

        // When
        val covers = device.observe(BookId.RUT, CoverKind.BOOK_HEADER)

        // Then
        assertEquals(noCover, covers.distinct())
        assertEquals(setOf(null), device.observe(BookId.AMO, CoverKind.BOOK).toSet())
    }

    @Test
    fun `GIVEN a storage that stops answering WHEN a cover is observed THEN there is none and no failure`() = runTest {
        // Given
        prepareScenario()
        device.repository.refresh()
        device.isStorageFailing = true

        // When
        val covers = device.observe(BookId.RUT, CoverKind.BOOK)

        // Then
        assertEquals(setOf(null), covers.toSet())
    }

    @Test
    fun `GIVEN a wide cover that failed WHEN observing within the minute THEN only another book is asked for`() =
        runTest {
            // Given
            prepareScenario()
            device.server.answer(
                path = RUTH_HEADER,
                body = "{",
            )
            device.observe(BookId.RUT, CoverKind.BOOK_HEADER)
            device.server.restore()

            // When
            val ruth = device.observe(BookId.RUT, CoverKind.BOOK_HEADER)
            val judges = device.observe(BookId.JDG, CoverKind.BOOK_HEADER)

            // Then
            assertEquals(noCover, ruth)
            assertEquals(device.publishedCover(CoverKind.BOOK_HEADER, "judges"), judges.last())
            assertEquals(1, device.server.countOf(RUTH_HEADER))
        }

    @Test
    fun `GIVEN a series pack that fails WHEN observing the other covers THEN they are there`() = runTest {
        // Given
        prepareScenario()
        device.server.answer(
            path = SERIES_PACK,
            body = "{",
        )
        val series = device.observe(BookId.RUT, CoverKind.SERIES)

        // When
        val upright = device.observe(BookId.RUT, CoverKind.BOOK)

        // Then
        assertEquals(noCover, series)
        assertEquals(listOf<CoverAnimation?>(device.publishedCover(CoverKind.BOOK, "ruth")), upright)
    }

    @Test
    fun `GIVEN a series pack that failed WHEN observing a minute later THEN brings it`() = runTest {
        // Given
        prepareScenario()
        device.server.answer(
            path = SERIES_PACK,
            body = "{",
        )
        device.observe(BookId.RUT, CoverKind.SERIES)
        device.server.restore()

        // When
        device.passTime(1.minutes)
        val series = device.observe(BookId.RUT, CoverKind.SERIES)

        // Then
        assertEquals(device.publishedCover(CoverKind.SERIES, "ruth"), series.last())
    }

    private fun packLines(): List<String> = device.server.packOf(CoverKind.BOOK).lines()

    private fun TestScope.prepareScenario() {
        device = CoversDevice(
            testScope = this,
            root = root,
        )
    }

    private companion object {
        const val BOOK_PACK = "v3/book-covers.txt"
        const val SERIES_PACK = "v3/covers.txt"
        const val RUTH_HEADER = "v3/book-headers/ruth.json"

        // Why: valid JSON, which a parser alone lets through.
        const val NOT_LOTTIE = "[]"
    }
}

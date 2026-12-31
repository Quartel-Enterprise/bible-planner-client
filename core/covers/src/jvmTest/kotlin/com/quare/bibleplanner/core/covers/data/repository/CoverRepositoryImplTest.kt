package com.quare.bibleplanner.core.covers.data.repository

import com.quare.bibleplanner.core.covers.domain.model.BookCoverVerses
import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.covers.domain.model.CoverVerses
import com.quare.bibleplanner.core.covers.fixture.CoversDevice
import com.quare.bibleplanner.core.model.book.BookId
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
internal class CoverRepositoryImplTest {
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
    fun `GIVEN an empty device WHEN observing a cover THEN gives null and then the colored and grey files`() = runTest {
        // Given
        prepareScenario()

        // When
        val covers = device.observe(BookId.RUT, CoverKind.BOOK)

        // Then
        assertEquals(listOf(null, device.publishedCover(CoverKind.BOOK, "ruth")), covers)
    }

    @Test
    fun `GIVEN an empty device WHEN refreshing THEN asks only for the index and the upright covers`() = runTest {
        // Given
        prepareScenario()

        // When
        device.repository.refresh()

        // Then
        assertEquals(
            listOf("/art/v3/index.json", "/art/v3/book-covers.txt"),
            device.server.requests.map { it.encodedPath },
        )
        assertEquals(listOf<String?>("grant-1", "grant-1"), device.server.requests.map { it.parameters["grant"] })
    }

    @Test
    fun `GIVEN an empty device WHEN several covers are observed at once THEN downloads them once`() = runTest {
        // Given
        prepareScenario()
        val covers = mutableMapOf<BookId, CoverAnimation?>()

        // When
        listOf(BookId.JDG, BookId.RUT, BookId.AMO).forEach { bookId ->
            backgroundScope.launch {
                device.repository.observeCover(bookId, CoverKind.BOOK).collect { covers[bookId] = it }
            }
        }
        backgroundScope.launch { device.repository.refresh() }
        runCurrent()

        // Then
        assertEquals(
            mapOf<BookId, CoverAnimation?>(
                BookId.JDG to device.publishedCover(CoverKind.BOOK, "judges"),
                BookId.RUT to device.publishedCover(CoverKind.BOOK, "ruth"),
                BookId.AMO to device.publishedCover(CoverKind.BOOK, "amos"),
            ),
            covers,
        )
        assertEquals(1, device.server.locationRequests)
        assertEquals(2, device.server.requests.size)
    }

    @Test
    fun `GIVEN the upright covers WHEN series covers are observed THEN brings their pack once and with no grey`() =
        runTest {
            // Given
            prepareScenario()
            device.repository.refresh()

            // When
            val ruth = device.observe(BookId.RUT, CoverKind.SERIES)
            val amos = device.observe(BookId.AMO, CoverKind.SERIES)

            // Then
            assertEquals(device.publishedCover(CoverKind.SERIES, "ruth"), ruth.last())
            assertEquals(device.publishedCover(CoverKind.SERIES, "amos"), amos.last())
            assertEquals(1, device.server.countOf("v3/covers.txt"))
            assertEquals(1, device.server.countOf("v3/book-covers.txt"))
        }

    @Test
    fun `GIVEN an empty device WHEN a wide cover is observed first THEN brings it with the upright ones`() = runTest {
        // Given
        prepareScenario()

        // When
        val covers = device.observe(BookId.RUT, CoverKind.BOOK_HEADER)

        // Then
        assertEquals(device.publishedCover(CoverKind.BOOK_HEADER, "ruth"), covers.last())
        assertEquals(1, device.server.countOf("v3/book-covers.txt"))
        assertEquals(0, device.server.countOf("v3/covers.txt"))
    }

    @Test
    fun `GIVEN a wide cover on the device WHEN observing it again THEN asks for nothing`() = runTest {
        // Given
        prepareScenario()
        device.observe(BookId.RUT, CoverKind.BOOK_HEADER)
        val requestsBefore = device.server.requests.size

        // When
        val covers = device.observe(BookId.RUT, CoverKind.BOOK_HEADER)

        // Then
        assertEquals(listOf<CoverAnimation?>(device.publishedCover(CoverKind.BOOK_HEADER, "ruth")), covers)
        assertEquals(requestsBefore, device.server.requests.size)
    }

    @Test
    fun `GIVEN a grant that lasts WHEN several wide covers are observed THEN they share it`() = runTest {
        // Given
        prepareScenario()
        device.server.expiresAt = device.now + 1.hours.inWholeMilliseconds
        device.observe(BookId.RUT, CoverKind.BOOK_HEADER)

        // When
        device.passTime(30.minutes)
        val covers = device.observe(BookId.JDG, CoverKind.BOOK_HEADER)

        // Then
        assertEquals(device.publishedCover(CoverKind.BOOK_HEADER, "judges"), covers.last())
        assertEquals(1, device.server.locationRequests)
    }

    @Test
    fun `GIVEN an expired grant WHEN another wide cover is observed THEN asks for a new one`() = runTest {
        // Given
        prepareScenario()
        device.server.expiresAt = device.now + 1.hours.inWholeMilliseconds
        device.observe(BookId.RUT, CoverKind.BOOK_HEADER)
        device.server.grant = "grant-2"

        // When
        device.passTime(2.hours)
        device.observe(BookId.JDG, CoverKind.BOOK_HEADER)

        // Then
        assertEquals(2, device.server.locationRequests)
        assertEquals(
            "grant-2",
            device.server.requests
                .last()
                .parameters["grant"],
        )
    }

    @Test
    fun `GIVEN a public address WHEN wide covers are observed THEN the addresses carry no grant`() = runTest {
        // Given
        prepareScenario()
        device.server.grant = null

        // When
        device.observe(BookId.RUT, CoverKind.BOOK_HEADER)
        device.observe(BookId.JDG, CoverKind.BOOK_HEADER)

        // Then
        assertEquals(emptyList(), device.server.requests.filter { "grant" in it.parameters })
        assertEquals(1, device.server.locationRequests)
    }

    @Test
    fun `GIVEN every kind on the device WHEN the app restarts offline THEN reads them all at once`() = runTest {
        // Given
        prepareScenario()
        CoverKind.entries.forEach { kind -> device.observe(BookId.RUT, kind) }
        device.server.isOffline = true
        device.passTime(48.hours)

        // When
        device.restart()
        val covers = CoverKind.entries.map { kind -> device.observe(BookId.RUT, kind) }

        // Then
        assertEquals(
            CoverKind.entries.map { kind -> listOf<CoverAnimation?>(device.publishedCover(kind, "ruth")) },
            covers,
        )
    }

    @Test
    fun `GIVEN a cover that scrolls out of view WHEN its download goes on THEN the device keeps the covers`() =
        runTest {
            // Given
            prepareScenario()
            val gate = CompletableDeferred<Unit>()
            val pack = device.server.packOf(CoverKind.BOOK)
            device.server.answerWith("v3/book-covers.txt") {
                gate.await()
                respond(pack)
            }
            val collector = backgroundScope.launch {
                device.repository.observeCover(BookId.RUT, CoverKind.BOOK).collect {}
            }
            runCurrent()

            // When
            collector.cancel()
            gate.complete(Unit)
            runCurrent()

            // Then
            device.server.isOffline = true
            assertEquals(
                listOf<CoverAnimation?>(device.publishedCover(CoverKind.BOOK, "ruth")),
                device.observe(BookId.RUT, CoverKind.BOOK),
            )
        }

    @Test
    fun `GIVEN the covers on the device WHEN observing the verses THEN keeps the finale apart from the scene`() =
        runTest {
            // Given
            prepareScenario()
            device.repository.refresh()

            // When
            val verses = device.repository.observeVerses(BookId.JDG).first()

            // Then
            assertEquals(
                BookCoverVerses(
                    scene = listOf(verses(6, 36..38)),
                    finale = listOf(verses(6, 39..40)),
                ),
                verses,
            )
        }

    @Test
    fun `GIVEN an empty device WHEN observing the verses THEN gives null`() = runTest {
        // Given
        prepareScenario()

        // When
        val verses = device.repository.observeVerses(BookId.JDG).first()

        // Then
        assertNull(verses)
    }

    @Test
    fun `GIVEN a file gone from the storage WHEN its cover is observed THEN the covers download again`() = runTest {
        // Given
        prepareScenario()
        device.repository.refresh()
        device.deleteFile("v3/book-covers/ruth.json")
        device.restart()
        val firstTry = device.observe(BookId.RUT, CoverKind.BOOK)

        // When
        val secondTry = device.observe(BookId.RUT, CoverKind.BOOK)

        // Then
        assertNull(firstTry.first())
        assertEquals(device.publishedCover(CoverKind.BOOK, "ruth"), secondTry.last())
        assertEquals(2, device.server.countOf("v3/book-covers.txt"))
    }

    @Test
    fun `GIVEN a grey copy gone from the storage WHEN the app restarts THEN the covers download again`() = runTest {
        // Given
        prepareScenario()
        device.repository.refresh()
        device.deleteFile("v3/book-covers/ruth.grey.json")
        device.observe(BookId.RUT, CoverKind.BOOK)

        // When
        device.restart()
        val covers = device.observe(BookId.RUT, CoverKind.BOOK)

        // Then
        assertEquals(device.publishedCover(CoverKind.BOOK, "ruth"), covers.last())
        assertEquals(2, device.server.countOf("v3/book-covers.txt"))
    }

    @Test
    fun `GIVEN a book the index leaves out WHEN its cover is observed THEN keeps the covers of the others`() = runTest {
        // Given
        prepareScenario()
        device.repository.refresh()

        // When
        val missing = device.observe(BookId.GEN, CoverKind.BOOK)
        val covers = device.observe(BookId.RUT, CoverKind.BOOK)

        // Then
        assertEquals(listOf(null), missing)
        assertEquals(device.publishedCover(CoverKind.BOOK, "ruth"), covers.last())
        assertEquals(1, device.server.countOf("v3/book-covers.txt"))
    }

    private fun verses(
        chapter: Int,
        range: IntRange,
    ): CoverVerses = CoverVerses(
        chapterNumber = chapter,
        startVerse = range.first,
        endVerse = range.last,
    )

    private fun TestScope.prepareScenario() {
        device = CoversDevice(
            testScope = this,
            root = root,
        )
    }
}

package com.quare.bibleplanner.core.covers.data.repository

import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.covers.fixture.CoversDevice
import com.quare.bibleplanner.core.model.book.BookId
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
internal class CoverRepositoryImplNewVersionTest {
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
    fun `GIVEN covers checked less than a day ago WHEN refreshing THEN looks for no new version`() = runTest {
        // Given
        prepareScenario()
        device.passTime(23.hours)

        // When
        device.repository.refresh()

        // Then
        assertEquals(1, device.server.locationRequests)
    }

    @Test
    fun `GIVEN the same version a day later WHEN refreshing twice THEN checks once and downloads nothing`() = runTest {
        // Given
        prepareScenario()
        device.server.version = "v3"
        device.passTime(24.hours)
        val requestsBefore = device.server.requests.size

        // When
        device.repository.refresh()
        device.repository.refresh()

        // Then
        assertEquals(2, device.server.locationRequests)
        assertEquals(requestsBefore, device.server.requests.size)
    }

    @Test
    fun `GIVEN a new version a day later WHEN refreshing THEN the screens move to it`() = runTest {
        // Given
        prepareScenario()
        val covers = device.observe(BookId.RUT, CoverKind.BOOK)
        device.passTime(24.hours)

        // When
        device.repository.refresh()
        runCurrent()

        // Then
        assertEquals(
            listOf<CoverAnimation?>(
                device.publishedCover(CoverKind.BOOK, "ruth"),
                newCover(CoverKind.BOOK),
            ),
            covers,
        )
    }

    @Test
    fun `GIVEN a new version WHEN it is whole THEN deletes the old one`() = runTest {
        // Given
        prepareScenario()
        device.passTime(24.hours)

        // When
        device.repository.refresh()

        // Then
        assertEquals(setOf("v4"), device.folders())
    }

    @Test
    fun `GIVEN only the upright covers WHEN a new version comes THEN asks for no other`() = runTest {
        // Given
        prepareScenario()
        device.passTime(24.hours)

        // When
        device.repository.refresh()

        // Then
        assertEquals(
            listOf("/art/v4/index.json", "/art/v4/book-covers.txt"),
            device.server.requests
                .map { it.encodedPath }
                .filter { it.startsWith("/art/v4/") },
        )
    }

    @Test
    fun `GIVEN series and wide covers WHEN a new version comes THEN brings theirs before it switches`() = runTest {
        // Given
        prepareScenario()
        device.observe(BookId.RUT, CoverKind.SERIES)
        device.observe(BookId.RUT, CoverKind.BOOK_HEADER)
        device.passTime(24.hours)

        // When
        device.repository.refresh()
        device.server.isOffline = true
        device.restart()

        // Then
        assertEquals(
            CoverKind.entries.map { kind -> listOf<CoverAnimation?>(newCover(kind)) },
            CoverKind.entries.map { kind -> device.observe(BookId.RUT, kind) },
        )
        assertEquals(0, device.server.countOf("v4/book-headers/judges.json"))
    }

    @Test
    fun `GIVEN a new version half way WHEN a cover is observed THEN reads the old one`() = runTest {
        // Given
        prepareScenario()
        device.passTime(24.hours)
        val gate = CompletableDeferred<Unit>()
        val pack = device.server.packOf(CoverKind.BOOK, "v4")
        device.server.answerWith("v4/book-covers.txt") {
            gate.await()
            respond(pack)
        }
        backgroundScope.launch { device.repository.refresh() }
        runCurrent()

        // When
        val covers = device.observe(BookId.RUT, CoverKind.BOOK)

        // Then
        assertEquals(listOf<CoverAnimation?>(device.publishedCover(CoverKind.BOOK, "ruth")), covers)
        assertEquals(setOf("v3", "v4"), device.folders())
    }

    @Test
    fun `GIVEN a grant that ends during a new version WHEN the next file is asked for THEN gets another`() = runTest {
        // Given
        prepareScenario()
        device.observe(BookId.RUT, CoverKind.SERIES)
        device.passTime(24.hours)
        device.server.version = "v4"
        device.server.expiresAt = device.now + 1.hours.inWholeMilliseconds
        device.server.answerWith("v4/book-covers.txt") {
            device.passTime(2.hours)
            device.server.expiresAt = null
            device.server.grant = "grant-2"
            respond(device.server.packOf(CoverKind.BOOK, "v4"))
        }

        // When
        device.repository.refresh()

        // Then
        assertEquals(setOf("v4"), device.folders())
        val seriesRequest = device.server.requests.last { it.encodedPath == "/art/v4/covers.txt" }
        assertEquals("grant-2", seriesRequest.parameters["grant"])
    }

    @Test
    fun `GIVEN an old version left behind WHEN checking the same one a day later THEN deletes it`() = runTest {
        // Given
        prepareScenario()
        device.server.version = "v3"
        device.replaceFile(
            path = "v2/index.json",
            text = "{}",
        )
        device.passTime(24.hours)

        // When
        device.repository.refresh()

        // Then
        assertEquals(setOf("v3"), device.folders())
    }

    @Test
    fun `GIVEN a clock set back WHEN refreshing THEN still looks for a new version`() = runTest {
        // Given
        prepareScenario()
        device.passTime(-(48.hours))

        // When
        device.repository.refresh()

        // Then
        assertEquals(setOf("v4"), device.folders())
    }

    @Test
    fun `GIVEN a new version cut half way WHEN refreshing THEN keeps the old one readable after a restart`() = runTest {
        // Given
        prepareScenario()
        device.passTime(24.hours)
        device.server.cutStream(
            path = "v4/book-covers.txt",
            part = device.server
                .packOf(CoverKind.BOOK, "v4")
                .lines()
                .first() + "\n",
        )

        // When
        device.repository.refresh()
        device.restart()

        // Then
        assertEquals(
            listOf<CoverAnimation?>(device.publishedCover(CoverKind.BOOK, "ruth")),
            device.observe(BookId.RUT, CoverKind.BOOK),
        )
    }

    @Test
    fun `GIVEN a new version whose series pack fails WHEN refreshing THEN stays on the old one`() = runTest {
        // Given
        prepareScenario()
        device.observe(BookId.RUT, CoverKind.SERIES)
        device.passTime(24.hours)
        device.server.answer(
            path = "v4/covers.txt",
            body = device.server
                .packOf(CoverKind.SERIES, "v4")
                .lines()
                .first(),
        )

        // When
        device.repository.refresh()

        // Then
        assertEquals(
            listOf(CoverKind.BOOK, CoverKind.SERIES).map { kind ->
                listOf<CoverAnimation?>(device.publishedCover(kind, "ruth"))
            },
            listOf(CoverKind.BOOK, CoverKind.SERIES).map { kind -> device.observe(BookId.RUT, kind) },
        )
        assertEquals(setOf("v3"), device.folders())
    }

    @Test
    fun `GIVEN a full storage WHEN a new version comes THEN keeps the old one`() = runTest {
        // Given
        prepareScenario()
        device.passTime(24.hours)
        device.isStorageFull = true

        // When
        device.repository.refresh()

        // Then
        assertEquals(
            listOf<CoverAnimation?>(device.publishedCover(CoverKind.BOOK, "ruth")),
            device.observe(BookId.RUT, CoverKind.BOOK),
        )
    }

    @Test
    fun `GIVEN a new version that failed WHEN refreshing a minute later THEN switches to it`() = runTest {
        // Given
        prepareScenario()
        device.passTime(24.hours)
        device.isStorageFull = true
        device.repository.refresh()
        device.isStorageFull = false

        // When
        device.passTime(1.minutes)
        device.repository.refresh()

        // Then
        assertEquals(
            listOf<CoverAnimation?>(newCover(CoverKind.BOOK)),
            device.observe(BookId.RUT, CoverKind.BOOK),
        )
        assertEquals(setOf("v4"), device.folders())
    }

    private fun newCover(kind: CoverKind): CoverAnimation = device.publishedCover(
        kind = kind,
        book = "ruth",
        version = "v4",
    )

    // Why: the device has the upright covers of v3, and v4 is published right after.
    private suspend fun TestScope.prepareScenario() {
        device = CoversDevice(
            testScope = this,
            root = root,
        )
        device.repository.refresh()
        device.server.version = "v4"
    }
}

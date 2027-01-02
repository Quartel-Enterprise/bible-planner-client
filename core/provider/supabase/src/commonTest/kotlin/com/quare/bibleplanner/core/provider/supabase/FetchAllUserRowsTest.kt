package com.quare.bibleplanner.core.provider.supabase

import com.quare.bibleplanner.core.provider.supabase.testing.FakePostgrestServer
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class FetchAllUserRowsTest {
    private lateinit var server: FakePostgrestServer

    @Test
    fun `GIVEN an empty table WHEN fetching THEN returns no rows after one request`() = runTest {
        // Given
        prepareScenario(
            rows = emptyList(),
            maxRows = 3,
        )

        // When
        val fetched = fetchVerses()

        // Then
        assertSameRows(
            expected = emptyList(),
            actual = fetched,
        )
        assertEquals(
            expected = 1,
            actual = server.requests.size,
        )
    }

    @Test
    fun `GIVEN a limit that goes down between two pages WHEN fetching THEN returns every row once`() = runTest {
        // Given
        val verses = createVerses(count = 10)
        prepareScenario(
            rows = verses,
            maxRows = 4,
        )
        server.beforeRequest = { request -> if (request > 0) server.maxRows = 2 }

        // When
        val fetched = fetchVerses()

        // Then
        assertSameRows(
            expected = verses,
            actual = fetched,
        )
    }

    @Test
    fun `GIVEN a limit that goes up between two pages WHEN fetching THEN returns every row once`() = runTest {
        // Given
        val verses = createVerses(count = 10)
        prepareScenario(
            rows = verses,
            maxRows = 2,
        )
        server.beforeRequest = { request -> if (request > 0) server.maxRows = 5 }

        // When
        val fetched = fetchVerses()

        // Then
        assertSameRows(
            expected = verses,
            actual = fetched,
        )
    }

    // Why: a limit of one row makes every row the end of a page, so each step between two keys is taken.
    @Test
    fun `GIVEN a key of text and integers WHEN each page ends in another row THEN returns every row once`() = runTest {
        // Given
        val verses = listOf("GEN", "EXO").flatMap { book ->
            listOf(10, 2, 1).flatMap { chapter ->
                listOf(10, 9, 2).map { verse ->
                    createVerse(
                        book = book,
                        chapter = chapter,
                        verse = verse,
                    )
                }
            }
        }
        prepareScenario(
            rows = verses,
            maxRows = 1,
        )

        // When
        val fetched = fetchVerses()

        // Then
        assertSameRows(
            expected = verses,
            actual = fetched,
        )
    }

    @Test
    fun `GIVEN a key of one column WHEN the rows need several pages THEN returns every row once`() = runTest {
        // Given
        val devices = List(7) { index -> createDevice("device-$index") }
        prepareScenario(
            rows = devices,
            maxRows = 3,
        )

        // When
        val fetched = fetchDevices()

        // Then
        assertSameRows(
            expected = devices,
            actual = fetched,
        )
    }

    @Test
    fun `GIVEN a key of one column with special characters WHEN fetching THEN returns every row once`() = runTest {
        // Given
        val devices = (separatorTexts + quoteTexts).map(::createDevice)
        prepareScenario(
            rows = devices,
            maxRows = 1,
        )

        // When
        val fetched = fetchDevices()

        // Then
        assertSameRows(
            expected = devices,
            actual = fetched,
        )
    }

    @Test
    fun `GIVEN a key of several columns with separators in its text WHEN fetching THEN returns every row once`() =
        runTest {
            // Given
            val verses = createVersesOfBooks(separatorTexts)
            prepareScenario(
                rows = verses,
                maxRows = 1,
            )

            // When
            val fetched = fetchVerses()

            // Then
            assertSameRows(
                expected = verses,
                actual = fetched,
            )
        }

    @Test
    fun `GIVEN a key of several columns with quotes in its text WHEN fetching THEN returns every row once`() = runTest {
        // Given
        val verses = createVersesOfBooks(listOf("say \"hi\" now", "\"quoted\""))
        prepareScenario(
            rows = verses,
            maxRows = 1,
        )

        // When
        val fetched = fetchVerses()

        // Then
        assertSameRows(
            expected = verses,
            actual = fetched,
        )
    }

    @Test
    fun `GIVEN a key of several columns with backslashes in its text WHEN fetching THEN returns every row once`() =
        runTest {
            // Given
            val verses = createVersesOfBooks(listOf("back\\slash", "ends with\\"))
            prepareScenario(
                rows = verses,
                maxRows = 1,
            )

            // When
            val fetched = fetchVerses()

            // Then
            assertSameRows(
                expected = verses,
                actual = fetched,
            )
        }

    @Test
    fun `GIVEN rows of another user WHEN fetching several pages THEN returns only the rows of the user`() = runTest {
        // Given
        val verses = createVerses(count = 7)
        val otherUserVerses = verses.map { verse -> JsonObject(verse + ("user_id" to JsonPrimitive("user-2"))) }
        prepareScenario(
            rows = otherUserVerses + verses,
            maxRows = 2,
        )

        // When
        val fetched = fetchVerses()

        // Then
        assertSameRows(
            expected = verses,
            actual = fetched,
        )
    }

    @Test
    fun `GIVEN rows inserted around the last received one WHEN fetching on THEN skips and repeats nothing`() = runTest {
        // Given
        val verses = createVerses(count = 6)
        val insertedBefore = createVerse(
            book = "EXO",
            chapter = 1,
            verse = 1,
        )
        val insertedAfter = createVerse(
            book = "REV",
            chapter = 1,
            verse = 1,
        )
        prepareScenario(
            rows = verses,
            maxRows = 2,
        )
        server.beforeRequest = { request ->
            if (request == 1) server.rows = listOf(insertedBefore) + verses + insertedAfter
        }

        // When
        val fetched = fetchVerses()

        // Then
        assertSameRows(
            expected = verses,
            actual = fetched - setOf(insertedBefore, insertedAfter),
        )
    }

    @Test
    fun `GIVEN received rows deleted meanwhile WHEN fetching the next page THEN skips no untouched row`() = runTest {
        // Given
        val verses = createVerses(count = 6)
        prepareScenario(
            rows = verses,
            maxRows = 2,
        )
        server.beforeRequest = { request -> if (request == 1) server.rows = verses.drop(2) }

        // When
        val fetched = fetchVerses()

        // Then
        assertSameRows(
            expected = verses.drop(2),
            actual = fetched - verses.take(2).toSet(),
        )
    }

    @Test
    fun `GIVEN a row still due deleted meanwhile WHEN fetching the next page THEN returns the untouched rows`() =
        runTest {
            // Given
            val verses = createVerses(count = 6)
            val deleted = verses[2]
            prepareScenario(
                rows = verses,
                maxRows = 2,
            )
            server.beforeRequest = { request -> if (request == 1) server.rows = verses - deleted }

            // When
            val fetched = fetchVerses()

            // Then
            assertSameRows(
                expected = verses - deleted,
                actual = fetched,
            )
        }

    @Test
    fun `GIVEN a received row updated meanwhile WHEN fetching the next page THEN it does not come twice`() = runTest {
        // Given
        val verses = createVerses(count = 6)
        val updated = JsonObject(verses.first() + ("is_read" to JsonPrimitive(false)))
        prepareScenario(
            rows = verses,
            maxRows = 2,
        )
        // Why: Postgres hands an updated row last when nobody asks for an order.
        server.beforeRequest = { request -> if (request == 1) server.rows = verses.drop(1) + updated }

        // When
        val fetched = fetchVerses()

        // Then
        assertSameRows(
            expected = verses,
            actual = fetched,
        )
    }

    @Test
    fun `GIVEN a connection lost after the first page WHEN fetching THEN fails`() = runTest {
        // Given
        prepareScenario(
            rows = createVerses(count = 6),
            maxRows = 2,
        )
        // Why: from then on, since supabase-kt tries a request that got no answer again.
        server.beforeRequest = { request -> if (request > 0) error("offline") }

        // When
        val result = runCatching { fetchVerses() }

        // Then
        assertIs<HttpRequestException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a server error after the first page WHEN fetching THEN fails with it`() = runTest {
        // Given
        prepareScenario(
            rows = createVerses(count = 6),
            maxRows = 2,
        )
        server.beforeRequest = { request ->
            if (request == 1) server.errorStatus = HttpStatusCode.InternalServerError
        }

        // When
        val result = runCatching { fetchVerses() }

        // Then
        assertIs<RestException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a session lost after the first page WHEN fetching THEN fails instead of returning a part`() = runTest {
        // Given
        prepareScenario(
            rows = createVerses(count = 6),
            maxRows = 2,
        )
        server.beforeRequest = { request -> if (request == 1) server.rows = emptyList() }

        // When
        val result = runCatching { fetchVerses() }

        // Then
        assertTrue(result.isFailure)
    }

    @Test
    fun `GIVEN a count and then a session lost between pages WHEN fetching THEN fails instead of returning a part`() =
        runTest {
            // Given
            prepareScenario(
                rows = createVerses(count = 9),
                maxRows = 3,
            )
            server.beforeRequest = { request ->
                server.isCountSent = request == 0
                if (request == 2) server.rows = emptyList()
            }

            // When
            val result = runCatching { fetchVerses() }

            // Then
            assertIs<IllegalStateException>(result.exceptionOrNull())
        }

    @Test
    fun `GIVEN every row still due deleted meanwhile WHEN fetching the next page THEN returns the others`() = runTest {
        // Given
        val verses = createVerses(count = 5)
        prepareScenario(
            rows = verses,
            maxRows = 3,
        )
        server.beforeRequest = { request -> if (request == 1) server.rows = verses.take(3) }

        // When
        val fetched = fetchVerses()

        // Then
        assertSameRows(
            expected = verses.take(3),
            actual = fetched,
        )
    }

    @Test
    fun `GIVEN no counts and a session lost between pages WHEN fetching THEN fails instead of returning a part`() =
        runTest {
            // Given
            prepareScenario(
                rows = createVerses(count = 5),
                maxRows = 3,
            )
            server.isCountSent = false
            server.beforeRequest = { request -> if (request == 1) server.rows = emptyList() }

            // When
            val result = runCatching { fetchVerses() }

            // Then
            assertIs<IllegalStateException>(result.exceptionOrNull())
        }

    @Test
    fun `GIVEN a first page with a count but no rows WHEN fetching THEN fails instead of returning none`() = runTest {
        // Given
        prepareScenario(
            rows = createVerses(count = 6),
            maxRows = 0,
        )

        // When
        val result = runCatching { fetchVerses() }

        // Then
        assertTrue(result.isFailure)
    }

    @Test
    fun `GIVEN answers without a count WHEN fetching THEN returns every row once`() = runTest {
        // Given
        val verses = createVerses(count = 7)
        prepareScenario(
            rows = verses,
            maxRows = 3,
        )
        server.isCountSent = false

        // When
        val fetched = fetchVerses()

        // Then
        assertSameRows(
            expected = verses,
            actual = fetched,
        )
    }

    @Test
    fun `GIVEN a count missing only after the first page WHEN fetching THEN returns every row once`() = runTest {
        // Given
        val verses = createVerses(count = 7)
        prepareScenario(
            rows = verses,
            maxRows = 3,
        )
        server.beforeRequest = { request -> server.isCountSent = request == 0 }

        // When
        val fetched = fetchVerses()

        // Then
        assertSameRows(
            expected = verses,
            actual = fetched,
        )
    }

    @Test
    fun `GIVEN a server that repeats the same rows without a count WHEN fetching THEN fails instead of looping`() =
        runTest {
            // Given
            prepareRepeatingServer()
            server.isCountSent = false

            // When
            val result = runCatching { fetchVerses() }

            // Then
            assertTrue(result.isFailure)
            assertTrue(server.requests.size < ENDLESS_REQUESTS)
        }

    @Test
    fun `GIVEN a server that repeats the same rows with a count WHEN fetching THEN fails instead of looping`() =
        runTest {
            // Given
            prepareRepeatingServer()

            // When
            val result = runCatching { fetchVerses() }

            // Then
            assertTrue(result.isFailure)
            assertTrue(server.requests.size < ENDLESS_REQUESTS)
        }

    private val separatorTexts = listOf(
        "a,b",
        "a.b",
        "(a)",
        "a)b",
        "and(a.eq.1,b.gt.2)",
        "a, \"b\" and \\c",
    )
    private val quoteTexts = listOf("say \"hi\" now", "\"quoted\"", "back\\slash", "ends with\\")

    private suspend fun fetchVerses(): List<JsonObject> = server.client.fetchAllUserRows(
        table = "verse_reads",
        userId = USER_ID,
        primaryKey = "user_id,book_id,chapter_number,verse_number",
    )

    private suspend fun fetchDevices(): List<JsonObject> = server.client.fetchAllUserRows(
        table = "user_devices",
        userId = USER_ID,
        primaryKey = "id",
    )

    private fun createVerses(count: Int): List<JsonObject> = List(count) { index ->
        createVerse(
            book = "GEN",
            chapter = index / 3 + 1,
            verse = index % 3 + 1,
        )
    }

    private fun createVersesOfBooks(books: List<String>): List<JsonObject> = books.flatMap { book ->
        listOf(1, 2).map { verse ->
            createVerse(
                book = book,
                chapter = 1,
                verse = verse,
            )
        }
    }

    private fun createVerse(
        book: String,
        chapter: Int,
        verse: Int,
    ): JsonObject = buildJsonObject {
        put("user_id", USER_ID)
        put("book_id", book)
        put("chapter_number", chapter)
        put("verse_number", verse)
        put("is_read", true)
    }

    private fun createDevice(id: String): JsonObject = buildJsonObject {
        put("id", id)
        put("user_id", USER_ID)
    }

    // Counts repeated rows, and leaves out the order, which the fetch doesn't promise.
    private fun assertSameRows(
        expected: List<JsonObject>,
        actual: List<JsonObject>,
    ) {
        assertEquals(
            expected = expected.sortedBy(JsonObject::toString),
            actual = actual.sortedBy(JsonObject::toString),
        )
    }

    // Stops an endless fetch, so the test fails instead of hanging.
    private fun prepareRepeatingServer() {
        prepareScenario(
            rows = createVerses(count = 6),
            maxRows = 2,
        )
        server.areFiltersIgnored = true
        server.beforeRequest = { request -> check(request < ENDLESS_REQUESTS - 1) { "The fetch doesn't end" } }
    }

    private fun prepareScenario(
        rows: List<JsonObject>,
        maxRows: Int,
    ) {
        server = FakePostgrestServer(
            rows = rows,
            maxRows = maxRows,
        )
    }

    private companion object {
        const val USER_ID = "user-1"
        const val ENDLESS_REQUESTS = 10
    }
}

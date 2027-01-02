package com.quare.bibleplanner.core.books.data.sync

import com.quare.bibleplanner.core.books.data.dto.ChapterReadDto
import com.quare.bibleplanner.core.provider.supabase.testing.FakePostgrestServer
import com.quare.bibleplanner.core.provider.supabase.testing.FakeRealtime
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ChapterReadRemoteStoreTest {
    private lateinit var server: FakePostgrestServer
    private lateinit var remoteStore: ChapterReadRemoteStore

    @Test
    fun `GIVEN more read chapters than the server sends at once WHEN fetching THEN returns all of them`() = runTest {
        // Given
        val chapters = createChapters(count = 1_189)
        prepareScenario(chapters)

        // When
        val fetched = remoteStore.fetch(USER_ID)

        // Then
        assertEquals(
            expected = chapters.size,
            actual = fetched.size,
        )
        assertEquals(
            expected = chapters.toSet(),
            actual = fetched.toSet(),
        )
    }

    @Test
    fun `GIVEN read chapters that fit one answer WHEN fetching THEN asks the server once`() = runTest {
        // Given
        val chapters = createChapters(count = 1_000)
        prepareScenario(chapters)

        // When
        val fetched = remoteStore.fetch(USER_ID)

        // Then
        assertEquals(
            expected = chapters.toSet(),
            actual = fetched.toSet(),
        )
        assertEquals(
            expected = 1,
            actual = server.requests.size,
        )
    }

    // Why: out of order, as a table hands its rows when nobody asks for an order.
    private fun createChapters(count: Int): List<ChapterReadDto> = List(count) { index ->
        ChapterReadDto(
            userId = USER_ID,
            bookId = "BOOK_${index % BOOKS}",
            chapterNumber = index / BOOKS + 1,
            isRead = true,
            updatedAt = "2027-01-01T10:00:00Z",
        )
    }

    private fun prepareScenario(chapters: List<ChapterReadDto>) {
        val otherAccountChapter = createChapters(count = 1).single().copy(userId = "user-2")
        server = FakePostgrestServer(
            rows = (chapters + otherAccountChapter).map { Json.encodeToJsonElement(it).jsonObject },
            maxRows = 1_000,
        )
        remoteStore = ChapterReadRemoteStore(
            supabaseClient = server.client,
            realtime = FakeRealtime(actions = emptyFlow()),
        )
    }

    private companion object {
        const val USER_ID = "user-1"
        const val BOOKS = 66
    }
}

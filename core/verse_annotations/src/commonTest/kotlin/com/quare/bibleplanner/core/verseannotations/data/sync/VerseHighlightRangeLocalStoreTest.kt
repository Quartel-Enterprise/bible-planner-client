package com.quare.bibleplanner.core.verseannotations.data.sync

import com.quare.bibleplanner.core.provider.room.relation.VerseHighlightRangeRow
import com.quare.bibleplanner.core.verseannotations.data.dto.VerseHighlightRangeDto
import com.quare.bibleplanner.core.verseannotations.data.mapper.SyncTimestampMapper
import com.quare.bibleplanner.core.verseannotations.data.mapper.VerseHighlightRangeMapper
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseHighlightRangeDao
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.OLD_TIMESTAMP
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.row
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

internal class VerseHighlightRangeLocalStoreTest {
    private val pendingRow = row(
        quote = "Deus",
        isPendingSync = true,
    )
    private val syncedRow = row("Deus")
    private val remoteRow = row(
        quote = "Deus criou",
        color = "green",
        updatedAt = Instant.parse(REMOTE_UPDATED_AT).toEpochMilliseconds(),
    )
    private lateinit var localStore: VerseHighlightRangeLocalStore
    private lateinit var dao: FakeVerseHighlightRangeDao

    @Test
    fun `GIVEN pending and synced ranges WHEN reading the pending ones THEN returns only those`() = runTest {
        // Given
        prepareScenario(initialRows = listOf(pendingRow, row("terra")))

        // When
        val observed = localStore.observePending().first()
        val read = localStore.getPending()

        // Then
        assertEquals(
            expected = listOf(pendingRow),
            actual = observed,
        )
        assertEquals(
            expected = listOf(pendingRow),
            actual = read,
        )
    }

    @Test
    fun `GIVEN a pending row WHEN the table changes without touching it THEN does not emit it again`() = runTest {
        // Given
        prepareScenario(initialRows = listOf(pendingRow))
        val emissions = mutableListOf<List<VerseHighlightRangeRow>>()
        backgroundScope.launch { localStore.observePending().toList(emissions) }
        runCurrent()

        // When
        dao.upsertRanges(listOf(row("terra")))
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(listOf(pendingRow)),
            actual = emissions,
        )
    }

    @Test
    fun `GIVEN two pending ranges of a verse WHEN marking one synced THEN keeps the other pending`() = runTest {
        // Given
        val other = row(
            quote = "terra",
            isPendingSync = true,
        )
        prepareScenario(initialRows = listOf(pendingRow, other))

        // When
        localStore.markSynced(pendingRow)

        // Then
        assertEquals(
            expected = listOf(syncedRow, other),
            actual = dao.rows.value,
        )
    }

    @Test
    fun `GIVEN a range edited again during the push WHEN marking it synced THEN keeps it pending`() = runTest {
        // Given
        val reEdited = pendingRow.copy(updatedAtEpochMillis = OLD_TIMESTAMP + 1)
        prepareScenario(initialRows = listOf(reEdited))

        // When
        localStore.markSynced(pendingRow)

        // Then
        assertEquals(
            expected = listOf(reEdited),
            actual = dao.rows.value,
        )
    }

    @Test
    fun `GIVEN another range of the verse WHEN applying a remote one THEN inserts it beside the other`() = runTest {
        // Given
        val other = row("terra")
        prepareScenario(initialRows = listOf(other))

        // When
        localStore.applyRemote(remoteDto())

        // Then
        assertEquals(
            expected = listOf(other, remoteRow),
            actual = dao.rows.value,
        )
    }

    @Test
    fun `GIVEN an older synced range WHEN applying a newer remote one THEN takes its color end and quote`() = runTest {
        // Given
        prepareScenario(initialRows = listOf(syncedRow))

        // When
        localStore.applyRemote(remoteDto())

        // Then
        assertEquals(
            expected = listOf(remoteRow),
            actual = dao.rows.value,
        )
    }

    @Test
    fun `GIVEN a remote range with a negative start WHEN applying it THEN ignores it`() = runTest {
        // Given
        prepareScenario(initialRows = listOf(syncedRow))

        // When
        localStore.applyRemote(remoteDto().copy(startOffset = -1))

        // Then
        assertEquals(
            expected = listOf(syncedRow),
            actual = dao.rows.value,
        )
    }

    @Test
    fun `GIVEN a pending local range WHEN applying a remote one THEN keeps the local range`() = runTest {
        // Given
        prepareScenario(initialRows = listOf(pendingRow))

        // When
        localStore.applyRemote(remoteDto())

        // Then
        assertEquals(
            expected = listOf(pendingRow),
            actual = dao.rows.value,
        )
    }

    @Test
    fun `GIVEN a local range WHEN building the remote payload THEN carries the user and an ISO timestamp`() {
        // Given
        prepareScenario()

        // When
        val dto = localStore.toDto(
            userId = USER_ID,
            entity = remoteRow,
        )

        // Then
        assertEquals(
            expected = remoteDto(),
            actual = dto,
        )
    }

    @Test
    fun `GIVEN local ranges WHEN clearing the local store THEN removes every one`() = runTest {
        // Given
        prepareScenario(initialRows = listOf(pendingRow))

        // When
        localStore.clearLocal()

        // Then
        assertTrue(dao.rows.value.isEmpty())
    }

    private fun remoteDto(): VerseHighlightRangeDto = VerseHighlightRangeDto(
        userId = USER_ID,
        bibleVersionId = remoteRow.bibleVersionId,
        bookId = remoteRow.bookId,
        chapterNumber = remoteRow.chapterNumber,
        verseNumber = remoteRow.verseNumber,
        startOffset = remoteRow.startOffset,
        endOffset = remoteRow.endOffset,
        color = remoteRow.color,
        quote = remoteRow.quote,
        updatedAt = REMOTE_UPDATED_AT,
    )

    private fun prepareScenario(initialRows: List<VerseHighlightRangeRow> = emptyList()) {
        dao = FakeVerseHighlightRangeDao(initialRows = initialRows)
        localStore = VerseHighlightRangeLocalStore(
            verseHighlightRangeDao = dao,
            verseHighlightRangeMapper = VerseHighlightRangeMapper(SyncTimestampMapper()),
        )
    }

    private companion object {
        const val USER_ID = "user-1"
        const val REMOTE_UPDATED_AT = "2026-07-11T10:00:00Z"
    }
}

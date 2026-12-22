package com.quare.bibleplanner.core.verseannotations.data.mapper

import com.quare.bibleplanner.core.verseannotations.data.dto.VerseHighlightRangeDto
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.green
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.range
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.row
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class VerseHighlightRangeMapperTest {
    private val mapper = VerseHighlightRangeMapper(SyncTimestampMapper())
    private val dto = VerseHighlightRangeDto(
        userId = USER_ID,
        bibleVersionId = "ACF",
        bookId = "GEN",
        chapterNumber = 1,
        verseNumber = 1,
        startOffset = 14,
        endOffset = 18,
        color = "yellow",
        quote = "Deus",
        updatedAt = "1970-01-01T00:00:00Z",
    )

    @Test
    fun `GIVEN a row WHEN mapping it to the remote THEN keeps every field with an ISO timestamp`() {
        // Given
        val entity = row(
            quote = "Deus",
            updatedAt = 0L,
            isPendingSync = true,
        )

        // When
        val result = mapper.toDto(
            userId = USER_ID,
            entity = entity,
        )

        // Then
        assertEquals(
            expected = dto,
            actual = result,
        )
    }

    @Test
    fun `GIVEN a removed remote range WHEN mapping it to a row THEN gives a synced tombstone with its quote`() {
        // Given
        val removed = dto.copy(color = null)

        // When
        val result = mapper.toEntity(removed)

        // Then
        assertEquals(
            expected = row(
                quote = "Deus",
                color = null,
                updatedAt = 0L,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a range WHEN mapping it to a pending row THEN stamps it with the given time`() {
        // Given
        val range = range(
            quote = "Deus",
            color = green,
        )

        // When
        val result = mapper.toPendingEntity(
            range = range,
            updatedAtEpochMillis = 900L,
        )

        // Then
        assertEquals(
            expected = row(
                quote = "Deus",
                color = green.key,
                updatedAt = 900L,
                isPendingSync = true,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a colored row WHEN mapping it to the domain THEN gives its range`() {
        // Given
        val entity = row("Deus")

        // When
        val result = mapper.toDomainOrNull(entity)

        // Then
        assertEquals(
            expected = range("Deus"),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a removed row WHEN mapping it to the domain THEN gives none`() {
        // Given
        val entity = row(
            quote = "Deus",
            color = null,
        )

        // When
        val result = mapper.toDomainOrNull(entity)

        // Then
        assertNull(result)
    }

    @Test
    fun `GIVEN a row in a color only a newer version knows WHEN mapping it to the domain THEN gives none`() {
        // Given
        val entity = row(
            quote = "Deus",
            color = "gradient-1",
        )

        // When
        val result = mapper.toDomainOrNull(entity)

        // Then
        assertNull(result)
    }

    private companion object {
        const val USER_ID = "user-1"
    }
}

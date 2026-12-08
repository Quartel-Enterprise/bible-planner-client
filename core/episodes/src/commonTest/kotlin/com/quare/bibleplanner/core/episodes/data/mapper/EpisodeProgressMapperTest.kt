package com.quare.bibleplanner.core.episodes.data.mapper

import com.quare.bibleplanner.core.episodes.data.dto.EpisodeProgressDto
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.provider.room.entity.EpisodeProgressEntity
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class EpisodeProgressMapperTest {
    private val mapper = EpisodeProgressMapper(EpisodeLanguageMapper())

    @Test
    fun `GIVEN a saved progress WHEN mapping to the remote row THEN carries the user and an ISO update time`() {
        // Given
        val entity = entity(language = "pt-BR")

        // When
        val dto = mapper.toDto(
            userId = "user-1",
            entity = entity,
        )

        // Then
        assertEquals(
            EpisodeProgressDto(
                userId = "user-1",
                book = "genesis",
                episode = 1,
                language = "pt-BR",
                positionSeconds = 42.5,
                isFinished = true,
                updatedAt = "2026-12-07T10:00:00Z",
            ),
            dto,
        )
    }

    @Test
    fun `GIVEN an ISO update time WHEN reading it THEN returns its epoch millis`() {
        // Given
        val updatedAt = "2026-12-07T10:00:00.250Z"

        // When
        val millis = mapper.toEpochMillis(updatedAt)

        // Then
        assertEquals(UPDATED_AT_MILLIS + 250, millis)
    }

    @Test
    fun `GIVEN a progress in a known language WHEN mapping to the model THEN keeps it`() {
        // Given
        val entity = entity(language = "es")

        // When
        val model = mapper.toModel(entity)

        // Then
        assertEquals(
            EpisodeProgressModel(
                episode = 1,
                language = Language.SPANISH,
                positionSeconds = 42.5,
                isFinished = true,
                updatedAtEpochMillis = UPDATED_AT_MILLIS,
            ),
            model,
        )
    }

    @Test
    fun `GIVEN a progress in a language the app does not offer WHEN mapping to the model THEN leaves it out`() {
        // Given
        val entity = entity(language = "fr")

        // When
        val model = mapper.toModel(entity)

        // Then
        assertNull(model)
    }

    private fun entity(language: String): EpisodeProgressEntity = EpisodeProgressEntity(
        book = "genesis",
        episode = 1,
        language = language,
        positionSeconds = 42.5,
        isFinished = true,
        updatedAtEpochMillis = UPDATED_AT_MILLIS,
        isPendingSync = true,
    )

    private companion object {
        // Why: 2026-12-07T10:00:00Z.
        const val UPDATED_AT_MILLIS = 1_796_637_600_000L
    }
}

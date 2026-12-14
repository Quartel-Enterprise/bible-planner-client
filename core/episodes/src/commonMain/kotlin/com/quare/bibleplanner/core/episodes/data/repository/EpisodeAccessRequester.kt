package com.quare.bibleplanner.core.episodes.data.repository

import com.quare.bibleplanner.core.episodes.data.datasource.EpisodesRemoteDataSource
import com.quare.bibleplanner.core.episodes.data.dto.EpisodeAccessRequestDto
import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeLanguageMapper
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.time.Instant

// Why: playing and downloading ask the function for the same grant; only playing keeps it for the session.
internal class EpisodeAccessRequester(
    private val remoteDataSource: EpisodesRemoteDataSource,
    private val bookSlugMapper: BookSlugMapper,
    private val languageMapper: EpisodeLanguageMapper,
) {
    suspend fun requestGrant(
        bookId: BookId,
        episode: Int,
        language: Language,
    ): EpisodeGrant {
        val response = remoteDataSource.fetchAccess(
            EpisodeAccessRequestDto(
                action = EPISODE_ACTION,
                book = bookSlugMapper.toSlug(bookId),
                episode = episode,
                language = languageMapper.toTag(language),
            ),
        )
        return EpisodeGrant(
            baseUrl = response.baseUrl,
            grant = response.grant,
            expiresAtEpochMillis = Instant.parse(response.expiresAt).toEpochMilliseconds(),
        )
    }

    private companion object {
        const val EPISODE_ACTION = "episode"
    }
}

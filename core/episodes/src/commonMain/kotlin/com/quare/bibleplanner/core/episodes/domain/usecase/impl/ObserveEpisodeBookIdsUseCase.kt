package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeBookIds
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.remoteconfig.domain.usecase.base.ObserveStringRemoteConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

// Why: a new series ships through Remote Config, with no release; a slug this app does not know is skipped.
internal class ObserveEpisodeBookIdsUseCase(
    private val observeStringRemoteConfig: ObserveStringRemoteConfig,
    private val bookSlugMapper: BookSlugMapper,
) : ObserveEpisodeBookIds {
    override fun invoke(): Flow<List<BookId>> = observeStringRemoteConfig(
        key = EPISODES_BOOKS_KEY,
        default = DEFAULT_EPISODES_BOOKS,
    ).map(::toBookIds).distinctUntilChanged()

    private fun toBookIds(slugs: String): List<BookId> = slugs
        .split(SLUG_SEPARATOR)
        .mapNotNull(bookSlugMapper::fromSlug)
        .distinct()
        .sortedBy(BookId::ordinal)

    private companion object {
        const val EPISODES_BOOKS_KEY = "episodes_books"
        const val DEFAULT_EPISODES_BOOKS = "genesis"
        const val SLUG_SEPARATOR = ","
    }
}

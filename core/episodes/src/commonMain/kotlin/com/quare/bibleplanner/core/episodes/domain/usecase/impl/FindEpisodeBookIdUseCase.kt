package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.episodes.domain.usecase.FindEpisodeBookId
import com.quare.bibleplanner.core.model.book.BookId

internal class FindEpisodeBookIdUseCase(
    private val bookSlugMapper: BookSlugMapper,
) : FindEpisodeBookId {
    override fun invoke(slug: String): BookId? = bookSlugMapper.fromSlug(slug)
}

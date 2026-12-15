package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.episodes.domain.usecase.GetEpisodeBookSlug
import com.quare.bibleplanner.core.model.book.BookId

internal class GetEpisodeBookSlugUseCase(
    private val bookSlugMapper: BookSlugMapper,
) : GetEpisodeBookSlug {
    override fun invoke(bookId: BookId): String = bookSlugMapper.toSlug(bookId)
}

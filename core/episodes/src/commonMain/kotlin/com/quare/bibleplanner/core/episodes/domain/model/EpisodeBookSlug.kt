package com.quare.bibleplanner.core.episodes.domain.model

import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.model.book.BookId

// Why: an episode's share link names its book by the media pipeline's slug ("genesis", "1-samuel"), as the server does.
fun findEpisodeBookIdOrNull(slug: String): BookId? = BookSlugMapper().fromSlug(slug)

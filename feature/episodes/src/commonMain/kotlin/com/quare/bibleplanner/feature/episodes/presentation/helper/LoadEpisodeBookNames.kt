package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.model.book.BookId

// Why: reads the 66 book names from the shared resources; a seam so the tests don't read Compose resources.
internal fun interface LoadEpisodeBookNames {
    suspend operator fun invoke(): Map<BookId, String>
}

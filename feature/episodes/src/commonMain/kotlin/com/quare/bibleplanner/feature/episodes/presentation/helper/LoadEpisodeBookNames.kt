package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

// Why: reads the 66 book names from the shared resources; a seam so the tests don't read Compose resources.
internal fun interface LoadEpisodeBookNames {
    suspend operator fun invoke(language: Language): Map<BookId, String>
}

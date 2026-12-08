package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.books.presentation.model.BookGroup

data class EpisodeBookGroupUiModel(
    val group: BookGroup,
    val books: List<EpisodeBookUiModel>,
)

package com.quare.bibleplanner.core.books.domain.model

// Why: the verse texts shown come from versionId, and only once isDownloaded do all of its chapters have text.
data class SelectedBibleTextSourceModel(
    val versionId: String,
    val isDownloaded: Boolean,
)

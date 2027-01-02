package com.quare.bibleplanner.feature.read.domain.model

import com.quare.bibleplanner.core.books.domain.model.BibleModel

/*
 * Why: the two come together, so nobody sees a version that was never downloaded without knowing that it is about to
 * download by itself. bible is null while the versions are unknown.
 */
data class ReadingBibleModel(
    val bible: BibleModel?,
    val isFirstReadingDownload: Boolean,
    // Why: another version whose text is all here, to read a chapter the selected one is still missing.
    val readableVersionId: String?,
)

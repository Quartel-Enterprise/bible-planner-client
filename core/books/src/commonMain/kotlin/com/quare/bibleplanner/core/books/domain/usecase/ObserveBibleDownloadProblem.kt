package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.BibleDownloadProblemModel
import kotlinx.coroutines.flow.Flow

// Why: null while the version's last download didn't fail, or failed for a reason of its own.
fun interface ObserveBibleDownloadProblem {
    operator fun invoke(versionId: String): Flow<BibleDownloadProblemModel?>
}

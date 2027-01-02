package com.quare.bibleplanner.core.books.domain.model

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

sealed interface BibleDownloadProblemModel {
    data class Connection(
        val cause: ConnectionFailureCause,
    ) : BibleDownloadProblemModel

    data object NoStorage : BibleDownloadProblemModel
}

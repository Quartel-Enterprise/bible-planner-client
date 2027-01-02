package com.quare.bibleplanner.feature.read.presentation.model

import com.quare.bibleplanner.core.books.domain.model.BibleDownloadProblemModel
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel

sealed interface ReadContentUiState {
    data object Loading : ReadContentUiState

    data class Success(
        val chapters: List<ReadChapterUiModel>,
    ) : ReadContentUiState

    sealed interface Error : ReadContentUiState {
        val errorUiEvent: ReadUiEvent

        data class Unknown(
            override val errorUiEvent: ReadUiEvent,
        ) : Error

        data class ChapterNotFound(
            override val errorUiEvent: ReadUiEvent,
            val selectedBibleVersionName: String,
            val downloadStatus: DownloadStatusModel,
            val versionSizeInBytes: Long?,
            // Why: a download without a connection keeps trying for minutes before it stops, with nothing to show for it.
            val isDownloadStalled: Boolean,
            // Why: null while nothing keeps the version from downloading, or while it does download.
            val problem: BibleDownloadProblemModel?,
            val readableVersionId: String?,
            /*
             * Why: a download that failed goes on by itself and a missing list of versions loads; a download the person
             * paused or never asked for waits.
             */
            val isResumedWhenFixed: Boolean,
        ) : Error
    }
}

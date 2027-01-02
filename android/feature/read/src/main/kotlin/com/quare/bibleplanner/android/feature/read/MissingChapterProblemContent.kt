package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.designsystem.connection.ConnectionFailureContent
import com.quare.bibleplanner.android.designsystem.connection.StorageFailureContent
import com.quare.bibleplanner.android.designsystem.connection.messageRes
import com.quare.bibleplanner.core.books.domain.model.BibleDownloadProblemModel
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import com.quare.bibleplanner.android.designsystem.R as DesignSystemR

// Why: offering a download that can't work would only fail again, so the screen tells what keeps it from working.
@Composable
internal fun MissingChapterProblemContent(
    content: ReadContentUiState.Error.ChapterNotFound,
    problem: BibleDownloadProblemModel,
    onEvent: (ReadUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onDownload = { onEvent(ReadUiEvent.OnDownloadSelectedVersionClick) }
    val onReadDownloaded = content.readableVersionId?.let {
        { onEvent(ReadUiEvent.OnReadInDownloadedVersionClick) }
    }
    when (problem) {
        is BibleDownloadProblemModel.Connection -> ConnectionFailureContent(
            cause = problem.cause,
            subject = stringResource(R.string.read_chapter_subject),
            onRetryClick = onDownload,
            modifier = modifier,
            message = stringResource(
                if (problem.cause == ConnectionFailureCause.SERVER) {
                    DesignSystemR.string.connection_server_chapter_message
                } else {
                    problem.cause.messageRes
                },
            ),
            // Why: only a download the person already asked for goes on by itself.
            onFixed = onDownload.takeIf { content.downloadStatus is DownloadStatusModel.InProgress },
            onReadDownloadedClick = onReadDownloaded,
        )

        BibleDownloadProblemModel.NoStorage -> StorageFailureContent(
            onRetryClick = onDownload,
            onReadDownloadedClick = onReadDownloaded,
            modifier = modifier,
        )
    }
}

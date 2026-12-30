package com.quare.bibleplanner.wear.reader

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderContent
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.ProgressScreen
import com.quare.bibleplanner.wear.component.TryAgainScreen

@Composable
internal fun MissingChapterTextScreen(
    content: WatchReaderContent.Missing,
    title: String,
    onRetryClick: () -> Unit,
    actions: TransformingLazyColumnScope.() -> Unit = {},
) {
    when (content) {
        WatchReaderContent.Downloading -> ProgressScreen(
            title = stringResource(R.string.wear_downloading_chapter, title),
            message = null,
        )

        WatchReaderContent.NoConnection -> TryAgainScreen(
            icon = Icons.Default.CloudOff,
            title = stringResource(R.string.wear_no_connection_title),
            message = stringResource(R.string.wear_reader_no_connection_message),
            onRetryClick = onRetryClick,
            actions = actions,
        )

        WatchReaderContent.Failed -> TryAgainScreen(
            icon = Icons.Default.ErrorOutline,
            title = title,
            message = stringResource(R.string.wear_reader_failed_message),
            onRetryClick = onRetryClick,
            actions = actions,
        )
    }
}

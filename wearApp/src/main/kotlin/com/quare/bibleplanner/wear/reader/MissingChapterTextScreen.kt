package com.quare.bibleplanner.wear.reader

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.ButtonDefaults
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderContent
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.EdgeButtonScreen
import com.quare.bibleplanner.wear.component.IconMessageItem
import com.quare.bibleplanner.wear.component.ProgressScreen

@Composable
internal fun MissingChapterTextScreen(
    content: WatchReaderContent.Missing,
    title: String,
    onRetryClick: () -> Unit,
) {
    when (content) {
        WatchReaderContent.Downloading -> ProgressScreen(
            title = stringResource(R.string.wear_downloading_chapter, title),
            message = null,
        )

        WatchReaderContent.NoConnection -> MissingTextScreen(
            icon = Icons.Default.CloudOff,
            title = stringResource(R.string.wear_no_connection_title),
            message = stringResource(R.string.wear_reader_no_connection_message),
            onRetryClick = onRetryClick,
        )

        WatchReaderContent.Failed -> MissingTextScreen(
            icon = Icons.Default.ErrorOutline,
            title = title,
            message = stringResource(R.string.wear_reader_failed_message),
            onRetryClick = onRetryClick,
        )
    }
}

@Composable
private fun MissingTextScreen(
    icon: ImageVector,
    title: String,
    message: String,
    onRetryClick: () -> Unit,
) {
    EdgeButtonScreen(
        buttonText = stringResource(R.string.wear_try_again),
        buttonColors = ButtonDefaults.buttonColors(),
        isCrownScrollEnabled = true,
        onButtonClick = onRetryClick,
    ) {
        item {
            IconMessageItem(
                icon = icon,
                title = title,
                message = message,
            )
        }
    }
}

package com.quare.bibleplanner.wear.episodes

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.ButtonDefaults
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUnavailableReason
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.EdgeButtonScreen
import com.quare.bibleplanner.wear.component.IconMessageItem

@Composable
internal fun EpisodesUnavailableScreen(
    reason: WatchEpisodesUnavailableReason,
    noConnectionMessage: String,
    unavailableTitle: String,
    isCrownScrollEnabled: Boolean,
    onRetryClick: () -> Unit,
) {
    EdgeButtonScreen(
        buttonText = stringResource(R.string.wear_try_again),
        buttonColors = ButtonDefaults.buttonColors(),
        isCrownScrollEnabled = isCrownScrollEnabled,
        onButtonClick = onRetryClick,
    ) {
        item {
            when (reason) {
                WatchEpisodesUnavailableReason.NO_CONNECTION -> IconMessageItem(
                    icon = Icons.Default.CloudOff,
                    title = stringResource(R.string.wear_no_connection_title),
                    message = noConnectionMessage,
                )

                WatchEpisodesUnavailableReason.UNAVAILABLE -> IconMessageItem(
                    icon = Icons.Default.ErrorOutline,
                    title = unavailableTitle,
                    message = stringResource(R.string.wear_connect_failed_message),
                )
            }
        }
    }
}

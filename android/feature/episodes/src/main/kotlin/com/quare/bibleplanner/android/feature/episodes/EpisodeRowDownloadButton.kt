package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.foldHalfDialog
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload

private const val FULL_PERCENT = 100f
private val progressSize = 28.dp
private val stopIconSize = 14.dp

@Composable
internal fun EpisodeRowDownloadButton(
    episodeNumber: Int,
    download: EpisodeRowDownload,
    onDownloadClick: () -> Unit,
    onCancelClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    var isConfirmingDelete by rememberSaveable(episodeNumber) { mutableStateOf(false) }
    // Why: a download removed elsewhere drops the question, so it doesn't come back once the episode downloads again.
    val isDownloaded = download == EpisodeRowDownload.Downloaded
    LaunchedEffect(isDownloaded) {
        if (!isDownloaded) isConfirmingDelete = false
    }
    when (download) {
        EpisodeRowDownload.Hidden -> Unit

        EpisodeRowDownload.NotDownloaded -> IconButton(onClick = onDownloadClick) {
            Icon(
                imageVector = Icons.Outlined.Download,
                contentDescription = stringResource(R.string.episodes_download),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        is EpisodeRowDownload.Downloading -> IconButton(onClick = onCancelClick) {
            Box(contentAlignment = Alignment.Center) {
                // Why: the first moments (asking for access, the pictures) have no size to follow yet.
                if (download.percent == 0) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(progressSize),
                        strokeWidth = 2.dp,
                    )
                } else {
                    CircularProgressIndicator(
                        progress = { download.percent / FULL_PERCENT },
                        modifier = Modifier.size(progressSize),
                        strokeWidth = 2.dp,
                    )
                }
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(
                        R.string.episodes_download_cancel,
                        download.percent,
                    ),
                    modifier = Modifier.size(stopIconSize),
                )
            }
        }

        EpisodeRowDownload.Downloaded -> {
            val removeLabel = stringResource(R.string.episodes_download_remove)
            IconButton(
                onClick = { isConfirmingDelete = true },
                // Why: the mark says "Downloaded", so TalkBack also says that activating it removes the download.
                modifier = Modifier.semantics {
                    onClick(
                        label = removeLabel,
                        action = null,
                    )
                },
            ) {
                Icon(
                    imageVector = Icons.Default.DownloadDone,
                    contentDescription = stringResource(R.string.episodes_download_downloaded),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
    if (isConfirmingDelete && isDownloaded) {
        AlertDialog(
            modifier = Modifier.foldHalfDialog(),
            onDismissRequest = { isConfirmingDelete = false },
            title = { Text(text = stringResource(R.string.episodes_download_remove_title)) },
            text = {
                Text(
                    text = stringResource(
                        R.string.episodes_download_remove_message,
                        episodeNumber,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        isConfirmingDelete = false
                        onDeleteClick()
                    },
                ) {
                    Text(text = stringResource(R.string.episodes_download_remove))
                }
            },
            dismissButton = {
                TextButton(onClick = { isConfirmingDelete = false }) {
                    Text(text = stringResource(R.string.episodes_download_keep))
                }
            },
        )
    }
}

package com.quare.bibleplanner.android.feature.episodes

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.foldHalfDialog
import com.quare.bibleplanner.android.designsystem.language.toNameRes
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeDownloadItemUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeDownloadsUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiEvent

private val sheetHorizontalPadding = 24.dp

// Why: every download of the device, of any series, with what each takes, so space can be freed from any series.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EpisodeDownloadsSheet(
    downloads: EpisodeDownloadsUiModel,
    onEvent: (EpisodeSeriesUiEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    var isConfirmingDeleteAll by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = sheetHorizontalPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.episodes_downloads),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (downloads.items.isNotEmpty()) {
                        Text(
                            text = stringResource(
                                R.string.episodes_downloads_total,
                                Formatter.formatShortFileSize(context, downloads.totalBytes),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (downloads.items.isNotEmpty()) {
                    TextButton(onClick = { isConfirmingDeleteAll = true }) {
                        Text(text = stringResource(R.string.episodes_downloads_remove_all))
                    }
                }
            }
            if (downloads.items.isEmpty()) {
                Text(
                    text = stringResource(R.string.episodes_downloads_empty),
                    modifier = Modifier.padding(
                        horizontal = sheetHorizontalPadding,
                        vertical = 16.dp,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn {
                    items(
                        items = downloads.items,
                        key = { item -> "${item.bookId}-${item.episodeNumber}-${item.language}" },
                    ) { item ->
                        EpisodeDownloadItemRow(
                            item = item,
                            onDeleteClick = {
                                onEvent(
                                    EpisodeSeriesUiEvent.OnDeleteListedDownloadClick(
                                        bookId = item.bookId,
                                        episodeNumber = item.episodeNumber,
                                        language = item.language,
                                    ),
                                )
                            },
                        )
                    }
                }
            }
        }
    }
    if (isConfirmingDeleteAll) {
        AlertDialog(
            modifier = Modifier.foldHalfDialog(),
            onDismissRequest = { isConfirmingDeleteAll = false },
            title = { Text(text = stringResource(R.string.episodes_downloads_remove_all_title)) },
            text = { Text(text = stringResource(R.string.episodes_downloads_remove_all_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        isConfirmingDeleteAll = false
                        onEvent(EpisodeSeriesUiEvent.OnDeleteAllDownloadsClick)
                    },
                ) {
                    Text(text = stringResource(R.string.episodes_download_remove))
                }
            },
            dismissButton = {
                TextButton(onClick = { isConfirmingDeleteAll = false }) {
                    Text(text = stringResource(R.string.episodes_download_keep))
                }
            },
        )
    }
}

@Composable
private fun EpisodeDownloadItemRow(
    item: EpisodeDownloadItemUiModel,
    onDeleteClick: () -> Unit,
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = sheetHorizontalPadding,
                end = 12.dp,
                top = 4.dp,
                bottom = 4.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(
                    R.string.episodes_downloads_item,
                    item.bookName,
                    item.episodeNumber,
                ),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(
                    R.string.episodes_downloads_item_details,
                    stringResource(item.language.toNameRes()),
                    Formatter.formatShortFileSize(context, item.sizeBytes),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onDeleteClick) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = stringResource(
                    R.string.episodes_downloads_remove_item,
                    item.bookName,
                    item.episodeNumber,
                ),
            )
        }
    }
}

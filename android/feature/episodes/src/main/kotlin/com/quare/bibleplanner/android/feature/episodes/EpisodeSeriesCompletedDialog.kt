package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.designsystem.fold.foldHalfDialog

// Why: the series' achievement, shown once when every published episode was heard to the end.
@Composable
internal fun EpisodeSeriesCompletedDialog(
    bookName: String,
    episodeCount: Int,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        modifier = Modifier.foldHalfDialog(),
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
            )
        },
        title = {
            Text(
                text = stringResource(
                    R.string.episodes_series_completed_title,
                    bookName,
                ),
            )
        },
        text = {
            Text(
                text = pluralStringResource(
                    R.plurals.episodes_series_completed_message,
                    episodeCount,
                    episodeCount,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.episodes_series_completed_ok))
            }
        },
    )
}

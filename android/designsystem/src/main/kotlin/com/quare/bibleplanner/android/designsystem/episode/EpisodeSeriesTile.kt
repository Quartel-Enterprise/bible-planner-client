package com.quare.bibleplanner.android.designsystem.episode

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val seriesIconSize = 24.dp

// Why: decorative, so it says nothing to a screen reader; the row beside it names the series.
@Composable
fun EpisodeSeriesTile(
    imageUrl: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.episodeArtBackground(),
        contentAlignment = Alignment.Center,
    ) {
        EpisodeArtImage(
            imageUrl = imageUrl,
            fallback = {
                Icon(
                    imageVector = Icons.Default.SmartDisplay,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(seriesIconSize),
                )
            },
        )
    }
}

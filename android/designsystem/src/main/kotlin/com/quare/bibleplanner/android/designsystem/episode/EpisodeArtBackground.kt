package com.quare.bibleplanner.android.designsystem.episode

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp

private const val EPISODE_ART_ASPECT_RATIO = 16f / 9f
private val episodeArtShape = RoundedCornerShape(12.dp)

/*
 * Why: episodes have no pictures of their own in the lists (fetching each one's grant would cost a request per row),
 * so every tile is drawn in the app's own colors instead.
 */
@Composable
internal fun Modifier.episodeArtBackground(): Modifier {
    val colorScheme = MaterialTheme.colorScheme
    return aspectRatio(EPISODE_ART_ASPECT_RATIO)
        .clip(episodeArtShape)
        .background(
            Brush.linearGradient(
                listOf(
                    colorScheme.primaryContainer,
                    colorScheme.tertiaryContainer,
                ),
            ),
        )
}

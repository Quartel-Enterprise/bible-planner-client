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

// Why: every episode tile's 16:9 rounded frame, whatever fills it.
internal fun Modifier.episodeArtFrame(): Modifier = aspectRatio(EPISODE_ART_ASPECT_RATIO).clip(episodeArtShape)

// Why: the tile's own colors, in an episode's thumbnail's place when there is none or it couldn't load.
@Composable
internal fun Modifier.episodeArtBackground(): Modifier {
    val colorScheme = MaterialTheme.colorScheme
    return background(
        Brush.linearGradient(
            listOf(
                colorScheme.primaryContainer,
                colorScheme.tertiaryContainer,
            ),
        ),
    )
}

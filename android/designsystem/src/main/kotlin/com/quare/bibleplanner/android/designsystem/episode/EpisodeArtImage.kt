package com.quare.bibleplanner.android.designsystem.episode

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter

/*
 * Why: the episode's thumbnail over the tile's own colors, which stay while it loads or when it can't; returns whether
 * it is shown, so the tile only draws what the picture doesn't already carry.
 */
@Composable
internal fun BoxScope.EpisodeArtImage(imageUrl: String?): Boolean {
    var isShown by remember(imageUrl) { mutableStateOf(false) }
    if (imageUrl != null) {
        AsyncImage(
            model = imageUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onState = { state -> isShown = state is AsyncImagePainter.State.Success },
            modifier = Modifier.matchParentSize(),
        )
    }
    return isShown
}

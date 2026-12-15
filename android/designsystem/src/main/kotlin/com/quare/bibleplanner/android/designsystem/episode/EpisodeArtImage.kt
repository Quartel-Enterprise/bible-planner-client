package com.quare.bibleplanner.android.designsystem.episode

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RectangleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.quare.bibleplanner.android.designsystem.skeleton.SkeletonBox
import com.valentinilk.shimmer.shimmer

/*
 * Why: the episode's thumbnail, with a shimmer while it loads; the tile's own art shows only when there is none or it
 * failed. Returns the state, so the tile draws only what the picture doesn't already carry.
 */
@Composable
internal fun BoxScope.EpisodeArtImage(imageUrl: String?): EpisodeArtImageState {
    var state by remember(imageUrl) {
        mutableStateOf(if (imageUrl == null) EpisodeArtImageState.ABSENT else EpisodeArtImageState.LOADING)
    }
    if (imageUrl != null) {
        AsyncImage(
            model = imageUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onState = { painterState ->
                state = when (painterState) {
                    is AsyncImagePainter.State.Success -> EpisodeArtImageState.SHOWN
                    is AsyncImagePainter.State.Error -> EpisodeArtImageState.ABSENT
                    is AsyncImagePainter.State.Loading, AsyncImagePainter.State.Empty -> EpisodeArtImageState.LOADING
                }
            },
            modifier = Modifier.matchParentSize(),
        )
    }
    if (state == EpisodeArtImageState.LOADING) {
        SkeletonBox(
            shape = RectangleShape,
            modifier = Modifier
                .matchParentSize()
                .shimmer(),
        )
    }
    return state
}

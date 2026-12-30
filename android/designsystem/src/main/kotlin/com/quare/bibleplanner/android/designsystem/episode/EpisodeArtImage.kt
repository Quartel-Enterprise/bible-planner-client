package com.quare.bibleplanner.android.designsystem.episode

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import com.quare.bibleplanner.android.designsystem.skeleton.SkeletonBox
import com.valentinilk.shimmer.shimmer

/*
 * Why: the episode's thumbnail, with a shimmer while it loads; the fallback (the tile's own art) draws only when there
 * is no picture or it couldn't load, since the row beside the tile says what it shows. The painter's state is read as
 * it is, so a picture already in memory draws on the first frame.
 */
@Composable
internal fun BoxScope.EpisodeArtImage(
    imageUrl: String?,
    fallback: @Composable () -> Unit,
) {
    if (imageUrl == null) {
        ArtFallbackContent(fallback)
        return
    }
    val painter = rememberAsyncImagePainter(imageUrl)
    val state by painter.state.collectAsState()
    when (state) {
        is AsyncImagePainter.State.Success -> Image(
            painter = painter,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )

        is AsyncImagePainter.State.Error -> ArtFallbackContent(fallback)

        is AsyncImagePainter.State.Loading, AsyncImagePainter.State.Empty -> {
            // Why: the painter only loads while it is drawn, so it stays in the tree under the shimmer.
            Image(
                painter = painter,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
            )
            SkeletonBox(
                shape = RectangleShape,
                modifier = Modifier
                    .matchParentSize()
                    .shimmer(),
            )
        }
    }
}

// Why: the tile's own colors behind its own art, only where there is no picture, so the shimmer never shows them.
@Composable
private fun BoxScope.ArtFallbackContent(fallback: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .matchParentSize()
            .episodeArtBackground(),
    )
    fallback()
}

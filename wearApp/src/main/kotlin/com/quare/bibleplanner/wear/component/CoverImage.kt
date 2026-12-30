package com.quare.bibleplanner.wear.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.size.Dimension

internal const val COVER_CLOCK_SHADE_ALPHA = 0.5f
internal const val COVER_TEXT_PADDING_FRACTION = 0.1f
private const val ASPECT_RATIO = 16f / 9f
private const val TOP_SHADE_END = 0.3f
private const val BOTTOM_FADE_START = 0.5f

/*
 * Why: null with no picture or once it couldn't load, when the screens keep their text alone. While it loads, its place is
 * kept, so the controls don't move when it arrives. It is decoded at the screen's width: whole, it would take several times
 * the memory.
 */
@Composable
internal fun rememberCoverPainterOrNull(coverUrl: String?): AsyncImagePainter? {
    if (coverUrl == null) return null
    val context = LocalPlatformContext.current
    val width = with(LocalDensity.current) {
        LocalConfiguration.current.screenWidthDp.dp
            .roundToPx()
    }
    val request = remember(coverUrl, width) {
        ImageRequest
            .Builder(context)
            .data(coverUrl)
            .size(
                width = Dimension(width),
                height = Dimension.Undefined,
            ).build()
    }
    val painter = rememberAsyncImagePainter(request)
    val state by painter.state.collectAsState()
    return painter.takeUnless { state is AsyncImagePainter.State.Error }
}

// Why: the shades keep the clock over it and the text below it readable, whatever the picture.
@Composable
internal fun CoverImage(
    painter: AsyncImagePainter,
    alpha: Float,
    topShadeAlpha: Float,
    modifier: Modifier = Modifier,
) {
    val background = MaterialTheme.colorScheme.background
    val shade = arrayOf(
        0f to background.copy(alpha = topShadeAlpha),
        TOP_SHADE_END to Color.Transparent,
        BOTTOM_FADE_START to Color.Transparent,
        1f to background,
    )
    Image(
        painter = painter,
        contentDescription = null,
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(ASPECT_RATIO)
            .drawWithContent {
                drawContent()
                drawRect(
                    Brush.verticalGradient(colorStops = shade),
                )
            },
        contentScale = ContentScale.Crop,
        alpha = alpha,
    )
}

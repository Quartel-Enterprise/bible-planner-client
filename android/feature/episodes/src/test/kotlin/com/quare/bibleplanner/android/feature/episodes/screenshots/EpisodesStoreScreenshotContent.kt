package com.quare.bibleplanner.android.feature.episodes.screenshots

import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.request.SuccessResult
import com.quare.bibleplanner.android.designsystem.theme.AppTheme
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.feature.episodes.EpisodePlayerContent
import com.quare.bibleplanner.android.feature.episodes.EpisodesContent
import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import kotlinx.coroutines.Dispatchers
import org.robolectric.RuntimeEnvironment

internal const val EPISODES_SCREENSHOT = "episodes"
internal const val EPISODE_PLAYER_SCREENSHOT = "episode_player"

@Composable
internal fun EpisodesStoreScreenshotContent(locale: String) {
    StoreScreenshotSurface {
        EpisodesContent(
            state = sampleEpisodesUiState(locale),
            listState = rememberLazyListState(),
            openBookId = null,
            hostedTabBarHeight = 0.dp,
            isVoiceSearchAvailable = true,
            onEvent = {},
        )
    }
}

@Composable
internal fun EpisodePlayerStoreScreenshotContent(locale: String) {
    StoreScreenshotSurface {
        EpisodePlayerContent(
            state = sampleEpisodePlayerUiState(locale),
            onEvent = {},
        )
    }
}

@Composable
private fun StoreScreenshotSurface(content: @Composable () -> Unit) {
    // Why: the loader is built and installed once for the shot, not again on every recomposition.
    remember { installSampleImageLoader() }
    AppTheme(
        theme = Theme.DARK,
        contrastType = ContrastType.Standard,
    ) {
        ExpressiveTheme {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
                content = content,
            )
        }
    }
}

// Why: the capture doesn't wait for a picture that loads on another thread, so each is read where it is asked for.
@OptIn(DelicateCoilApi::class)
private fun installSampleImageLoader(): ImageLoader {
    val imageLoader = ImageLoader
        .Builder(RuntimeEnvironment.getApplication())
        .coroutineContext(Dispatchers.Unconfined)
        .components {
            add { chain ->
                val path = chain.request.data as String
                SuccessResult(
                    image = checkNotNull(BitmapFactory.decodeFile(path)) { "No sample picture at $path" }.asImage(),
                    request = chain.request,
                    dataSource = DataSource.MEMORY,
                )
            }
        }.build()
    SingletonImageLoader.setUnsafe(imageLoader)
    return imageLoader
}

package com.quare.bibleplanner.android.feature.episodes.screenshots

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.theme.AppTheme
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.feature.episodes.EpisodePlayerContent
import com.quare.bibleplanner.android.feature.episodes.EpisodesContent
import com.quare.bibleplanner.android.screenshots.testing.installSamplePictures
import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme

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
    remember { installSamplePictures() }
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

package com.quare.bibleplanner.wear.screenshots

import androidx.compose.runtime.Composable
import androidx.wear.compose.foundation.pager.rememberPagerState
import com.quare.bibleplanner.wear.daycomplete.WearDayCompleteScreen
import com.quare.bibleplanner.wear.episodes.WearEpisodePlayerScreen
import com.quare.bibleplanner.wear.episodes.WearEpisodesScreen
import com.quare.bibleplanner.wear.home.WearHomePage
import com.quare.bibleplanner.wear.home.WearHomeScreen
import com.quare.bibleplanner.wear.listening.WearListeningScreen
import com.quare.bibleplanner.wear.reader.WearReaderScreen
import com.quare.bibleplanner.wear.today.WearTodayScreen

// Why: every screen is drawn in every language; wearShelfOf in stage-play.mjs picks and orders a listing's by file name.
internal enum class WearPlayArtScreen(
    val fileName: String,
    val content: @Composable (tag: String) -> Unit,
) {
    TODAY(
        fileName = "today",
        content = {
            SampleHomeScreen(
                page = WearHomePage.TODAY,
                tag = it,
            )
        },
    ),
    READER(
        fileName = "reader",
        content = { tag ->
            WearReaderScreen(
                uiState = createSampleReader(tag),
                onEvent = {},
            )
        },
    ),
    LISTENING(
        fileName = "listening",
        content = { tag ->
            WearListeningScreen(
                uiState = createSampleListening(tag),
                onEvent = {},
            )
        },
    ),
    DAY_COMPLETE(
        fileName = "day_complete",
        content = { WearDayCompleteScreen(uiState = createSampleDayComplete()) },
    ),
    EPISODES(
        fileName = "episodes",
        content = {
            SampleHomeScreen(
                page = WearHomePage.EPISODES,
                tag = it,
            )
        },
    ),
    EPISODE_PLAYER(
        fileName = "episode_player",
        content = { tag ->
            WearEpisodePlayerScreen(
                uiState = createSampleEpisodePlayer(tag),
                onEvent = {},
            )
        },
    ),
    TILE(
        fileName = "tile",
        content = { SampleTile() },
    ),
    ;

    // Why: the system draws the Tile, with no time over it.
    val isTimeShown: Boolean get() = this != TILE

    override fun toString(): String = fileName
}

@Composable
private fun SampleHomeScreen(
    page: WearHomePage,
    tag: String,
) {
    val pagerState = rememberPagerState(
        initialPage = page.ordinal,
        pageCount = WearHomePage.entries::size,
    )
    WearHomeScreen(pagerState = pagerState) { drawnPage ->
        when (drawnPage) {
            WearHomePage.TODAY -> WearTodayScreen(
                uiState = createSampleToday(),
                onEvent = {},
            )

            WearHomePage.EPISODES -> WearEpisodesScreen(
                uiState = createSampleEpisodes(tag),
                onEvent = {},
            )
        }
    }
}

package com.quare.bibleplanner.wear.screenshots

import androidx.compose.runtime.Composable
import com.quare.bibleplanner.android.screenshots.testing.getSamplePicturePath
import com.quare.bibleplanner.core.watch.storescreenshots.createSampleDayComplete
import com.quare.bibleplanner.core.watch.storescreenshots.createSampleEpisodeList
import com.quare.bibleplanner.core.watch.storescreenshots.createSampleEpisodePlayer
import com.quare.bibleplanner.core.watch.storescreenshots.createSampleListening
import com.quare.bibleplanner.core.watch.storescreenshots.createSampleReader
import com.quare.bibleplanner.wear.daycomplete.WearDayCompleteScreen
import com.quare.bibleplanner.wear.episodes.WearEpisodeListScreen
import com.quare.bibleplanner.wear.episodes.WearEpisodePlayerScreen
import com.quare.bibleplanner.wear.home.WearHomePage
import com.quare.bibleplanner.wear.listening.WearListeningScreen
import com.quare.bibleplanner.wear.reader.WearReaderScreen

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
    EPISODE_LIST(
        fileName = "episode_list",
        content = { tag ->
            WearEpisodeListScreen(
                uiState = createSampleEpisodeList(
                    tag = tag,
                    coverUrl = getSamplePicturePath("genesis"),
                ),
                onEvent = {},
            )
        },
    ),
    EPISODE_PLAYER(
        fileName = "episode_player",
        content = { tag ->
            WearEpisodePlayerScreen(
                uiState = createSampleEpisodePlayer(
                    tag = tag,
                    coverUrl = getSamplePicturePath("episode_0"),
                ),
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

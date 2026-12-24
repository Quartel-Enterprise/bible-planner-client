package com.quare.bibleplanner.wear.screenshots

import androidx.compose.runtime.Composable
import androidx.wear.compose.foundation.pager.rememberPagerState
import com.quare.bibleplanner.core.watch.storescreenshots.createSampleEpisodes
import com.quare.bibleplanner.core.watch.storescreenshots.sampleToday
import com.quare.bibleplanner.wear.episodes.WearEpisodesScreen
import com.quare.bibleplanner.wear.home.WearHomePage
import com.quare.bibleplanner.wear.home.WearHomeScreen
import com.quare.bibleplanner.wear.today.WearTodayScreen

@Composable
internal fun SampleHomeScreen(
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
                uiState = sampleToday,
                onEvent = {},
            )

            WearHomePage.EPISODES -> WearEpisodesScreen(
                uiState = createSampleEpisodes(tag),
                onEvent = {},
            )
        }
    }
}

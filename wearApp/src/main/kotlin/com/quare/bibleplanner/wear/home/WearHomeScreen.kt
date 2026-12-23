package com.quare.bibleplanner.wear.home

import androidx.compose.runtime.Composable
import androidx.wear.compose.foundation.pager.PagerDefaults
import androidx.wear.compose.foundation.pager.PagerState
import androidx.wear.compose.foundation.pager.VerticalPager
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.material3.AnimatedPage
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.PagerScaffoldDefaults
import androidx.wear.compose.material3.VerticalPagerScaffold

@Composable
internal fun WearHomeScreen(
    pagerState: PagerState,
    pageContent: @Composable (WearHomePage) -> Unit,
) {
    VerticalPagerScaffold(pagerState = pagerState) {
        VerticalPager(
            state = pagerState,
            flingBehavior = PagerDefaults.snapFlingBehavior(
                state = pagerState,
                maxFlingPages = 1,
                snapPositionalThreshold = PagerScaffoldDefaults.HighSnapPositionalThreshold,
                snapAnimationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            ),
            rotaryScrollableBehavior = RotaryScrollableDefaults.snapBehavior(pagerState),
        ) { pageIndex ->
            AnimatedPage(
                pageIndex = pageIndex,
                pagerState = pagerState,
            ) {
                pageContent(WearHomePage.entries[pageIndex])
            }
        }
    }
}

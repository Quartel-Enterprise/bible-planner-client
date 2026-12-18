package com.quare.bibleplanner.android.feature.episodes.screenshots

import com.quare.bibleplanner.android.screenshots.testing.PlayArtCaptures
import com.quare.bibleplanner.android.screenshots.testing.PlayArtCase
import com.quare.bibleplanner.android.screenshots.testing.PlayArtScreen
import com.quare.bibleplanner.android.screenshots.testing.playArtCases
import org.robolectric.ParameterizedRobolectricTestRunner

/**
 * The bare Episodes tab and episode player of Google Play's listing art, on each Play device and in each listing
 * language, which scripts/store-screenshots/listing-art/compose.mjs lays out. See docs/store-listing-screenshots.md.
 */
internal class EpisodesPlayArtCaptures(
    case: PlayArtCase,
) : PlayArtCaptures(case) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun cases(): List<Array<Any>> = playArtCases(
            PlayArtScreen(fileName = EPISODES_SCREENSHOT) { case -> EpisodesStoreScreenshotContent(locale = case.tag) },
            PlayArtScreen(fileName = EPISODE_PLAYER_SCREENSHOT) { case ->
                EpisodePlayerStoreScreenshotContent(locale = case.tag)
            },
        )
    }
}

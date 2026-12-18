package com.quare.bibleplanner.android.feature.daystudy.screenshots

import com.quare.bibleplanner.android.screenshots.testing.PlayArtCaptures
import com.quare.bibleplanner.android.screenshots.testing.PlayArtCase
import com.quare.bibleplanner.android.screenshots.testing.PlayArtScreen
import com.quare.bibleplanner.android.screenshots.testing.playArtCases
import org.robolectric.ParameterizedRobolectricTestRunner

/**
 * The bare study of Google Play's listing art, on its summary, on each Play device and in each listing language, which
 * scripts/store-screenshots/listing-art/compose.mjs lays out. See docs/store-listing-screenshots.md.
 */
internal class DayStudyPlayArtCaptures(
    case: PlayArtCase,
) : PlayArtCaptures(case) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun cases(): List<Array<Any>> = playArtCases(
            PlayArtScreen(
                fileName = DAY_STUDY_SCREENSHOT,
            ) { case -> DayStudyStoreScreenshotContent(locale = case.tag) },
        )
    }
}

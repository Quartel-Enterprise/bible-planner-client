package com.quare.bibleplanner.android.feature.read.screenshots

import com.quare.bibleplanner.android.screenshots.testing.PlayArtCaptures
import com.quare.bibleplanner.android.screenshots.testing.PlayArtCase
import com.quare.bibleplanner.android.screenshots.testing.PlayArtScreen
import com.quare.bibleplanner.android.screenshots.testing.playArtCases
import org.robolectric.ParameterizedRobolectricTestRunner

/**
 * The bare reader of Google Play's listing art, as it opens, while the chapter is narrated
 * and with highlights and a note, on each Play device and in each listing language, which
 * scripts/store-screenshots/listing-art/compose.mjs lays out. See docs/store-listing-screenshots.md.
 */
internal class ReadPlayArtCaptures(
    case: PlayArtCase,
) : PlayArtCaptures(case) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun cases(): List<Array<Any>> = playArtCases(
            screens = arrayOf(
                PlayArtScreen(fileName = READ_SCREENSHOT) { case ->
                    ReadStoreScreenshotContent(
                        state = sampleReadUiState(case.tag),
                        listening = sampleListeningUiState(case.tag),
                    )
                },
                PlayArtScreen(fileName = LISTENING_SCREENSHOT) { case ->
                    ReadStoreScreenshotContent(
                        state = sampleReadUiState(case.tag),
                        listening = samplePlayingUiState(case.tag),
                    )
                },
                PlayArtScreen(fileName = ANNOTATIONS_SCREENSHOT) { case ->
                    ReadStoreScreenshotContent(
                        state = sampleAnnotatedReadUiState(case.tag),
                        listening = sampleListeningUiState(case.tag),
                    )
                },
            ),
        )
    }
}

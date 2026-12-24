package com.quare.bibleplanner.wear.screenshots

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.wear.compose.material3.TimeSource
import androidx.wear.compose.material3.TimeText
import com.quare.bibleplanner.wear.WearScreenTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.util.Locale
import kotlin.test.BeforeTest
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import android.graphics.Color as AndroidColor

/**
 * The Wear OS screenshots of Google Play's listing (docs/store-listing-screenshots.md): the watch's screens with the
 * sample reading, bare, one square PNG per screen and listing language. Google Play takes a watch's screenshots as they
 * are, with no frame or words around them, so stage-play.mjs only checks and stages these. The README's opening image
 * (scripts/readme-hero) takes the English Today. configurePlayArtTests in build-logic hands it the output folder and the
 * languages of scripts/store-screenshots/locales.tsv.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
internal class WearPlayArtCaptures(
    private val screen: WearPlayArtScreen,
    private val tag: String,
) : WearScreenTest() {
    private val indicatorsShown = 5.seconds

    // Why: the time on the other devices of the README's image.
    private val timeOfTheImages = object : TimeSource {
        @Composable
        override fun currentTime(): String = "9:41"
    }

    // Why: before the compose rule, which starts its activity with the qualifiers it finds.
    @get:Rule(order = Rule.DEFAULT_ORDER - 1)
    val language = object : TestWatcher() {
        private val defaultLocale = Locale.getDefault()

        override fun starting(description: Description) {
            RuntimeEnvironment.setQualifiers("b+${tag.replace('-', '+')}-$PIXEL_WATCH_3_45MM")
            // Why: the books' names follow the JVM's language, which the qualifiers don't change.
            Locale.setDefault(Locale.forLanguageTag(tag))
        }

        override fun finished(description: Description) {
            Locale.setDefault(defaultLocale)
        }
    }

    @BeforeTest
    fun setUp() {
        setScreen(timeText = { if (screen.isTimeShown) TimeText(timeSource = timeOfTheImages) }) {
            // Why: a real watch's window is black; Robolectric's is white, which shows through the list's edges.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                screen.content(tag)
            }
        }
        // Why: the page and scroll indicators show for a moment when a screen opens, one over the other.
        compose.mainClock.advanceTimeBy(indicatorsShown.inWholeMilliseconds)
        compose.waitForIdle()
    }

    @Test
    fun `GIVEN the sample reading WHEN the screen is drawn THEN it is written as a screenshot of the listing`() {
        // Given
        val output = checkNotNull(System.getProperty(OUTPUT_DIRECTORY_PROPERTY)) {
            "$OUTPUT_DIRECTORY_PROPERTY is not set: configurePlayArtTests sets it"
        }

        // When
        val image = compose.onRoot().captureToImage().asAndroidBitmap()

        // Then
        // Why: the renderer only logs a Tile it can't draw, which would leave a black image.
        assertTrue(
            actual = image.isDrawn(),
            message = "$screen came out blank in $tag",
        )
        // Why: Google Play refuses an alpha channel, and the black background already leaves every pixel opaque.
        image.setHasAlpha(false)
        val file = File(output, "$DIRECTORY/$tag/${screen.fileName}.png")
        file.parentFile?.mkdirs()
        file.outputStream().use { stream ->
            image.compress(Bitmap.CompressFormat.PNG, FULL_QUALITY, stream)
        }
    }

    // Why: only the middle of the screen, where every one of these has something, since the clock is drawn by the scaffold.
    private fun Bitmap.isDrawn(): Boolean {
        val side = width / 3
        val pixels = IntArray(side * side)
        getPixels(pixels, 0, side, side, side, side, side)
        return pixels.any { pixel -> pixel != AndroidColor.BLACK }
    }

    companion object {
        private const val OUTPUT_DIRECTORY_PROPERTY = "playArt.outputDir"
        private const val LOCALES_PROPERTY = "playArt.locales"
        private const val DIRECTORY = "wear"
        private const val FULL_QUALITY = 100

        // Why: 456 px a side, over the 384 Google Play asks for.
        private const val PIXEL_WATCH_3_45MM = "w228dp-h228dp-round-watch-320dpi"

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{1} {0}")
        fun cases(): List<Array<Any>> = checkNotNull(System.getProperty(LOCALES_PROPERTY)) {
            "$LOCALES_PROPERTY is not set: configurePlayArtTests sets it"
        }.split(',')
            .flatMap { tag ->
                WearPlayArtScreen.entries.map { screen -> arrayOf(screen, tag) }
            }
    }
}

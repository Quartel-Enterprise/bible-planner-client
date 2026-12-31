package com.quare.bibleplanner.android.designsystem.cover

import android.app.Application
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [35],
    application = Application::class,
    qualifiers = "w200dp-h300dp-mdpi",
)
internal class CoverImageTest {
    @get:Rule
    val compose = createComposeRule()

    private val red = Color(0xFFFF0000)
    private val green = Color(0xFF00FF00)
    private val blue = Color(0xFF0000FF)
    private val grey = Color(0xFF808080)
    private val restoration = StateRestorationTester(compose)
    private var readShare by mutableStateOf(0f)
    private var segment by mutableStateOf(CoverSegment.LOOP)
    private var isPaused by mutableStateOf(false)
    private var finaleEnds = 0

    @Test
    fun `GIVEN a book not started WHEN showing its cover THEN it is grey`() {
        // Given
        val share = 0f

        // When
        showCover(share = share)

        // Then
        assertColors(
            top = grey,
            bottom = grey,
        )
    }

    @Test
    fun `GIVEN half a book read WHEN showing its cover THEN only its lower half has its colors`() {
        // Given
        val share = 0.5f

        // When
        showCover(share = share)

        // Then
        assertColors(
            top = grey,
            bottom = red,
        )
    }

    @Test
    fun `GIVEN a finished book with its finale unseen WHEN showing its cover THEN it is in full color without it`() {
        // Given
        val share = 1f

        // When
        showCover(share = share)

        // Then
        assertColors(
            top = red,
            bottom = red,
        )
    }

    @Test
    fun `GIVEN a finale already seen WHEN showing the cover THEN its first frame has the finale`() {
        // Given
        compose.mainClock.autoAdvance = false

        // When
        showCover(
            share = 1f,
            segment = CoverSegment.FINISHED,
        )

        // Then
        assertColors(
            top = blue,
            bottom = blue,
        )
    }

    @Test
    fun `GIVEN a cover without its grey copy WHEN showing it THEN it is in full color`() {
        // Given
        val seriesCompositions = CoverCompositions(
            colored = createSampleCompositions().colored,
            grey = null,
        )

        // When
        showCover(
            share = 0f,
            compositions = seriesCompositions,
        )

        // Then
        assertColors(
            top = red,
            bottom = red,
        )
    }

    @Test
    fun `GIVEN a moving cover WHEN the last chapters are read THEN the color rises in about two seconds`() {
        // Given
        compose.mainClock.autoAdvance = false
        showCover(
            share = 0f,
            isMoving = true,
        )

        // When
        readShare = 1f
        compose.mainClock.advanceTimeBy(1_100)

        // Then
        assertColors(
            top = grey,
            bottom = red,
        )
    }

    @Test
    fun `GIVEN a chapter read while the cover was away WHEN it comes back THEN the color starts from where it was`() {
        // Given
        compose.mainClock.autoAdvance = false
        showCover(
            share = 0f,
            isMoving = true,
        )
        compose.mainClock.advanceTimeBy(100)

        // When
        restoration.emulateSavedInstanceStateRestore()
        readShare = 1f
        compose.mainClock.advanceTimeBy(100)

        // Then
        assertColors(
            top = grey,
            bottom = grey,
        )
    }

    @Test
    fun `GIVEN a cover that opens with its last chapter read WHEN showing it THEN the color rises from before it`() {
        // Given
        compose.mainClock.autoAdvance = false
        showCover(
            share = 1f,
            isMoving = true,
            initialShare = 0f,
        )

        // When
        compose.mainClock.advanceTimeBy(1_100)

        // Then
        assertColors(
            top = grey,
            bottom = red,
        )
    }

    @Test
    fun `GIVEN the last chapter read WHEN the finale plays THEN the loop runs to its end first`() {
        // Given
        compose.mainClock.autoAdvance = false
        showCover(
            share = 1f,
            isMoving = true,
        )

        // When
        segment = CoverSegment.FINALE
        compose.mainClock.advanceTimeBy(1_900)

        // Then
        assertColors(
            top = red,
            bottom = red,
        )
    }

    @Test
    fun `GIVEN a loop run to its end WHEN time passes THEN the finale plays without having ended`() {
        // Given
        compose.mainClock.autoAdvance = false
        showCover(
            share = 1f,
            isMoving = true,
            segment = CoverSegment.FINALE,
        )

        // When
        compose.mainClock.advanceTimeBy(4_000)

        // Then
        assertColors(
            top = green,
            bottom = green,
        )
        assertEquals(0, finaleEnds)
    }

    @Test
    fun `GIVEN a finale playing WHEN it ends THEN it tells so once and the finished cover follows`() {
        // Given
        compose.mainClock.autoAdvance = false
        showCover(
            share = 1f,
            isMoving = true,
            segment = CoverSegment.FINALE,
        )

        // When
        compose.mainClock.advanceTimeBy(6_500)

        // Then
        assertColors(
            top = blue,
            bottom = blue,
        )
        assertEquals(1, finaleEnds)
    }

    @Test
    fun `GIVEN a cover at the frame rate of its file WHEN a frame of the screen falls between two THEN it stays`() {
        // Given
        val composition = createSampleCompositions().colored

        // When
        val progresses = listOf(10f, 10.5f, 10.9f, 11f).map { frame ->
            composition.toFileFrameProgress(frame / composition.durationFrames)
        }

        // Then
        assertEquals(listOf(10, 10, 10, 11), progresses.map { (it * composition.durationFrames).roundToInt() })
    }

    @Test
    fun `GIVEN a finale already seen WHEN the whole book is unmarked THEN the grey cover goes back to before it`() {
        // Given
        val colored = createSampleCompositions().colored
        compose.mainClock.autoAdvance = false
        showCover(
            share = 1f,
            isMoving = true,
            segment = CoverSegment.FINISHED,
            compositions = CoverCompositions(
                colored = colored,
                // The grey copy's own frames are told apart only when they have colors.
                grey = colored,
            ),
        )
        compose.mainClock.advanceTimeBy(500)

        // When
        readShare = 0f
        segment = CoverSegment.LOOP
        compose.mainClock.advanceTimeBy(3_000)

        // Then
        assertColors(
            top = red,
            bottom = red,
        )
    }

    @Test
    fun `GIVEN a paused cover WHEN the finale comes THEN it plays all the same`() {
        // Given
        compose.mainClock.autoAdvance = false
        isPaused = true
        showCover(
            share = 1f,
            isMoving = true,
        )

        // When
        segment = CoverSegment.FINALE
        compose.mainClock.advanceTimeBy(6_500)

        // Then
        assertColors(
            top = blue,
            bottom = blue,
        )
        assertEquals(1, finaleEnds)
    }

    @Test
    fun `GIVEN a paused cover WHEN its finale turns out to be seen THEN it rests with it`() {
        // Given
        compose.mainClock.autoAdvance = false
        isPaused = true
        showCover(
            share = 1f,
            isMoving = true,
        )

        // When
        segment = CoverSegment.FINISHED
        compose.mainClock.advanceTimeBy(100)

        // Then
        assertColors(
            top = blue,
            bottom = blue,
        )
    }

    @Test
    fun `GIVEN the animations off WHEN the finale comes THEN its still shows and it counts as ended`() {
        // Given
        showCover(share = 1f)

        // When
        segment = CoverSegment.FINALE
        compose.waitForIdle()

        // Then
        assertColors(
            top = blue,
            bottom = blue,
        )
        assertEquals(1, finaleEnds)
    }

    private fun showCover(
        share: Float,
        isMoving: Boolean = false,
        segment: CoverSegment = CoverSegment.LOOP,
        compositions: CoverCompositions = createSampleCompositions(),
        initialShare: Float = share,
    ) {
        readShare = share
        this.segment = segment
        restoration.setContent {
            CoverImage(
                compositions = compositions,
                readShare = readShare,
                segment = this.segment,
                isMoving = isMoving,
                isPaused = isPaused,
                initialReadShare = initialShare,
                modifier = Modifier.size(
                    width = 200.dp,
                    height = 300.dp,
                ),
                onFinaleEnd = { finaleEnds++ },
            )
        }
    }

    private fun assertColors(
        top: Color,
        bottom: Color,
    ) {
        val pixels = compose.onRoot().captureToImage().toPixelMap()
        assertColor(
            expected = top,
            actual = pixels[100, 30],
        )
        assertColor(
            expected = bottom,
            actual = pixels[100, 270],
        )
    }

    private fun assertColor(
        expected: Color,
        actual: Color,
    ) {
        assertTrue(
            abs(expected.red - actual.red) < COLOR_TOLERANCE &&
                abs(expected.green - actual.green) < COLOR_TOLERANCE &&
                abs(expected.blue - actual.blue) < COLOR_TOLERANCE,
            "expected $expected, drew $actual",
        )
    }

    private companion object {
        const val COLOR_TOLERANCE = 0.02f
    }
}

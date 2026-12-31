package com.quare.bibleplanner.android.designsystem.episode

import android.app.Application
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import coil3.ColorImage
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.quare.bibleplanner.android.designsystem.cover.CoverCompositionStore
import com.quare.bibleplanner.android.designsystem.cover.LocalCoverCompositionStore
import com.quare.bibleplanner.android.designsystem.cover.sampleCoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(DelicateCoilApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [35],
    application = Application::class,
    qualifiers = "w200dp-h300dp-mdpi",
)
internal class EpisodeSeriesTileTest {
    // The system's "Remove animations" as Compose has it, which may change with the screen open.
    private val motion = object : MotionDurationScale {
        override var scaleFactor by mutableFloatStateOf(1f)
    }

    @get:Rule
    val compose = createComposeRule(ComposeUiTestConfig(effectContext = motion))

    private val pictureColor = Color(0xFF00FF00)
    private val animationColor = Color(0xFFFF0000)
    private val animation = MutableStateFlow<CoverAnimation?>(null)
    private val seriesAnimation = sampleCoverAnimation.copy(greyJson = null)
    private val askedCovers = mutableListOf<Pair<BookId, CoverKind>>()
    private var movingBookId by mutableStateOf<BookId?>(BookId.RUT)

    @Before
    fun setUp() {
        // Every picture is a plain green one, already there, so nothing is fetched.
        val greenPicture = Interceptor { chain ->
            SuccessResult(
                image = ColorImage(pictureColor.toArgb()),
                request = chain.request,
                dataSource = DataSource.MEMORY,
            )
        }
        SingletonImageLoader.setUnsafe(
            ImageLoader
                .Builder(RuntimeEnvironment.getApplication())
                .components { add(greenPicture) }
                .build(),
        )
    }

    @After
    fun tearDown() {
        SingletonImageLoader.reset()
    }

    @Test
    fun `GIVEN an animation on the device WHEN showing a series that moves THEN the animation takes the picture's place`() {
        // Given
        animation.value = seriesAnimation

        // When
        showTile()

        // Then
        assertColor(animationColor)
        assertEquals(listOf(BookId.RUT to CoverKind.SERIES), askedCovers)
    }

    @Test
    fun `GIVEN an animation still to come WHEN it arrives THEN the picture shows until then`() {
        // Given
        showTile()
        assertColor(pictureColor)

        // When
        animation.value = seriesAnimation
        letFramesPass()

        // Then
        assertColor(animationColor)
    }

    @Test
    fun `GIVEN the animations off WHEN showing a series THEN its picture shows and no animation is asked for`() {
        // Given
        animation.value = seriesAnimation
        movingBookId = null

        // When
        showTile()

        // Then
        assertColor(pictureColor)
        assertEquals(emptyList(), askedCovers)
    }

    @Test
    fun `GIVEN a system that asks for less motion WHEN showing a series THEN no animation is asked for`() {
        // Given
        animation.value = seriesAnimation
        motion.scaleFactor = 0f

        // When
        showTile()

        // Then
        assertColor(pictureColor)
        assertEquals(emptyList(), askedCovers)
    }

    @Test
    fun `GIVEN a series that moves WHEN the animations are turned off THEN its picture comes back`() {
        // Given
        animation.value = seriesAnimation
        showTile()
        assertColor(animationColor)

        // When
        movingBookId = null
        letFramesPass()

        // Then
        assertColor(pictureColor)
    }

    @Test
    fun `GIVEN a series without a picture WHEN showing it THEN no animation is asked for`() {
        // Given
        animation.value = seriesAnimation

        // When
        showTile(imageUrl = null)

        // Then
        assertEquals(emptyList(), askedCovers)
    }

    private fun showTile(imageUrl: String? = "https://example.com/cover.webp") {
        compose.mainClock.autoAdvance = false
        val store = CoverCompositionStore(
            observeCover = { bookId, kind ->
                askedCovers += bookId to kind
                animation
            },
            dispatcher = Dispatchers.Unconfined,
        )
        compose.setContent {
            CompositionLocalProvider(LocalCoverCompositionStore provides store) {
                EpisodeSeriesTile(
                    imageUrl = imageUrl,
                    movingBookId = movingBookId,
                    modifier = Modifier.width(160.dp),
                )
            }
        }
        letFramesPass()
    }

    // Why: a cover repeats forever, so the clock is moved by hand: waiting for the screen to rest would never end.
    private fun letFramesPass() {
        compose.mainClock.advanceTimeBy(200)
    }

    private fun assertColor(expected: Color) {
        val actual = compose.onRoot().captureToImage().toPixelMap()[80, 45]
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

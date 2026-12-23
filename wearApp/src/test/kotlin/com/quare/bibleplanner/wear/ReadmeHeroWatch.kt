package com.quare.bibleplanner.wear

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
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.TimeSource
import androidx.wear.compose.material3.TimeText
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.ChapterModel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import com.quare.bibleplanner.wear.home.WearHomePage
import com.quare.bibleplanner.wear.home.WearHomeScreen
import com.quare.bibleplanner.wear.today.WearTodayScreen
import org.junit.Test
import org.robolectric.annotation.Config
import java.io.File
import kotlin.time.Duration.Companion.seconds

/**
 * The Wear OS watch of the README's opening image (scripts/readme-hero): Today, the watch's home, drawn by the app's own
 * screen from the state its presenter would hold for the sample reading (StoreScreenshotsSeed in :shared, the plan the
 * iPhone, the Mac and the web show beside it). Bare, on the screen of a 45mm Pixel Watch 3 (456 px at 320 dpi); the image
 * draws the case around it. Runs only when `-PreadmeHero` asks for it.
 */
@Config(qualifiers = "en-rUS-w228dp-h228dp-round-watch-320dpi")
class ReadmeHeroWatch : WearScreenTest() {
    private val indicatorsShown = 5.seconds

    // Why: the time on the phones of the same image.
    private val timeOfTheImage = object : TimeSource {
        @Composable
        override fun currentTime(): String = "9:41"
    }

    @Test
    fun `GIVEN the sample reading WHEN Today is drawn THEN it is written as the watch of the README`() {
        // Given
        val directory = File(checkNotNull(System.getProperty(OUTPUT_DIRECTORY_PROPERTY)) { "Run with -PreadmeHero" })
        prepareScenario()

        // When
        val image = compose.onRoot().captureToImage().asAndroidBitmap()

        // Then
        directory.mkdirs()
        File(directory, "wear-dark.png").outputStream().use { output ->
            image.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, output)
        }
    }

    private fun createSampleReading(): WatchTodayUiState = WatchTodayUiState.Reading(
        mode = PlanMode.OnTrack,
        day = PlanDayLocationModel(
            dayNumber = 4,
            weekNumber = 16,
            readingPlanType = ReadingPlanType.BOOKS,
        ),
        dayIndex = 109,
        totalDays = 364,
        passages = listOf(
            PassageModel(
                bookId = BookId.FIRST_KI,
                chapters = (12..14).map { chapterNumber ->
                    ChapterModel(
                        number = chapterNumber,
                        startVerse = null,
                        endVerse = null,
                        bookId = BookId.FIRST_KI,
                    )
                },
                isRead = false,
                chapterRanges = "12-14",
            ),
        ),
        streakDays = 108,
        queuedMarks = null,
    )

    private fun prepareScenario() {
        setScreen(timeText = { TimeText(timeSource = timeOfTheImage) }) {
            // Why: a real watch's window is black; Robolectric's is white, which shows through the list's edges.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                WearHomeScreen(pagerState = rememberPagerState(pageCount = WearHomePage.entries::size)) { page ->
                    if (page == WearHomePage.TODAY) {
                        WearTodayScreen(
                            uiState = createSampleReading(),
                            onEvent = {},
                        )
                    }
                }
            }
        }
        // Why: the page and scroll indicators show for a moment when the screen opens, one over the other.
        compose.mainClock.advanceTimeBy(indicatorsShown.inWholeMilliseconds)
        compose.waitForIdle()
    }

    private companion object {
        const val OUTPUT_DIRECTORY_PROPERTY = "readmeHero.outputDir"
        const val PNG_QUALITY = 100
    }
}

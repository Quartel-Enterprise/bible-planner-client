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
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.TimeSource
import androidx.wear.compose.material3.TimeText
import com.quare.bibleplanner.core.books.data.provider.BookMapsProvider
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.data.datasource.PlanLocalDataSource
import com.quare.bibleplanner.core.plan.data.mapper.ChaptersRangeMapper
import com.quare.bibleplanner.core.plan.data.mapper.WeekPlanDtoToModelMapper
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import com.quare.bibleplanner.wear.home.WearHomePage
import com.quare.bibleplanner.wear.home.WearHomeScreen
import com.quare.bibleplanner.wear.today.WearTodayScreen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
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
    private val emptyDataStore = object : DataStore<Preferences> {
        override val data: Flow<Preferences> = flowOf(emptyPreferences())

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            error("Unexpected call")
    }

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

    // Why: the day comes from the app's own plan, as on the other devices of the image, so it can't drift from theirs.
    private fun createSampleReading(): WatchTodayUiState {
        val mapper = WeekPlanDtoToModelMapper(
            bookMapsProvider = BookMapsProvider(),
            chaptersRangeMapper = ChaptersRangeMapper(),
        )
        val weeks = runBlocking { PlanLocalDataSource(emptyDataStore).getPlans(ReadingPlanType.BOOKS) }.map(mapper::map)
        val days = weeks.flatMap { week -> week.days.map { day -> week.number to day } }
        val (weekNumber, day) = days[READ_DAYS]
        return WatchTodayUiState.Reading(
            mode = PlanMode.OnTrack,
            day = PlanDayLocationModel(
                dayNumber = day.number,
                weekNumber = weekNumber,
                readingPlanType = ReadingPlanType.BOOKS,
            ),
            dayIndex = READ_DAYS + 1,
            totalDays = days.size,
            passages = day.passages,
            streakDays = READ_DAYS,
            queuedMarks = null,
        )
    }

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

        // Why: the days read in the seed of the other captures (StoreScreenshotsReader.WEEKS_IN in :shared), which only
        // a build made for the captures has.
        const val READ_DAYS = 108
    }
}

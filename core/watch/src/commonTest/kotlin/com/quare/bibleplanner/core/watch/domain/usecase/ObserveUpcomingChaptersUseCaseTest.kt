package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.plan.testing.chaptersPassage
import com.quare.bibleplanner.core.plan.testing.planDay
import com.quare.bibleplanner.core.plan.testing.week
import com.quare.bibleplanner.core.watch.fake.dayLocation
import com.quare.bibleplanner.core.watch.fake.watchPlan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Three days: Genesis 1 and 2, Genesis 3 and 4, Genesis 5 and 6, with the first one to be read. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveUpcomingChaptersUseCaseTest {
    private lateinit var accountVersionId: MutableStateFlow<String>
    private lateinit var chapters: List<List<ChapterRef>>

    @Test
    fun `GIVEN a day to read WHEN observing THEN answers its chapters and the next day ones in the version`() =
        runTest {
            // Given
            prepareScenario()

            // When
            runCurrent()

            // Then
            assertEquals(listOf(genesis1To4("ACF")), chapters)
        }

    @Test
    fun `GIVEN the upcoming chapters WHEN the version of the account changes THEN answers them in the new one`() =
        runTest {
            // Given
            prepareScenario()
            runCurrent()

            // When
            accountVersionId.value = "NVI"
            runCurrent()

            // Then
            assertEquals(listOf(genesis1To4("ACF"), genesis1To4("NVI")), chapters)
        }

    private fun genesis1To4(versionId: String): List<ChapterRef> = (1..4).map { number ->
        ChapterRef(
            bibleVersionId = versionId,
            bookId = BookId.GEN,
            chapterNumber = number,
        )
    }

    private fun TestScope.prepareScenario() {
        val plan = watchPlan(
            weeks = listOf(
                week(
                    number = 1,
                    days = listOf(1..2, 3..4, 5..6).mapIndexed { index, chapterNumbers ->
                        planDay(
                            number = index + 1,
                            passages = listOf(
                                chaptersPassage(
                                    bookId = BookId.GEN,
                                    chapterNumbers = chapterNumbers,
                                ),
                            ),
                        )
                    },
                ),
            ),
            nextDay = dayLocation(
                weekNumber = 1,
                dayNumber = 1,
            ),
        )
        accountVersionId = MutableStateFlow("ACF")
        val observeUpcomingChapters = ObserveUpcomingChaptersUseCase(
            observeSelectedPlan = { MutableStateFlow(plan) },
            observeAccountVersionId = { accountVersionId },
        )
        chapters = mutableListOf<List<ChapterRef>>().also { collected ->
            backgroundScope.launch { observeUpcomingChapters().collect(collected::add) }
        }
    }
}

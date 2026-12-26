package com.quare.bibleplanner.windows.bridge.screen.study

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyUiEvent
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ToDayStudyStartsTest {
    private val route = DayNavRoute(
        dayNumber = 1,
        weekNumber = 2,
        readingPlanType = "BOOKS",
    )

    @Test
    fun `GIVEN the same passages again WHEN starting the card THEN only starts over when they change`() = runTest {
        // Given
        val genesis = listOf(passage(BookId.GEN))
        val exodus = listOf(passage(BookId.EXO))
        val passages = flowOf(null, genesis, listOf(passage(BookId.GEN)), exodus)

        // When
        val starts = passages
            .toDayStudyStarts(
                route = route,
                getLabel = { read -> read.single().bookId.name },
            ).toList()

        // Then
        assertEquals(
            listOf(
                DayStudyUiEvent.OnStart(
                    passages = genesis,
                    dayRoute = route,
                    label = "GEN",
                ),
                DayStudyUiEvent.OnStart(
                    passages = exodus,
                    dayRoute = route,
                    label = "EXO",
                ),
            ),
            starts,
        )
    }

    private fun passage(bookId: BookId): PassageModel = PassageModel(
        bookId = bookId,
        chapters = emptyList(),
        isRead = false,
        chapterRanges = null,
    )
}

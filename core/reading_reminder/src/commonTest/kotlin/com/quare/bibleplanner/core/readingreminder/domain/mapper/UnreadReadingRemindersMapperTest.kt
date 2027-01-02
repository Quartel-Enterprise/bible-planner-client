package com.quare.bibleplanner.core.readingreminder.domain.mapper

import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.VerseModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.readingreminder.domain.model.PlannedReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderMessage
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.fake.day
import com.quare.bibleplanner.core.readingreminder.fake.passage
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/*
 * The plan has two weeks of seven days, from December 1 to 14, 2026, so day N is planned for December N and reads
 * chapter N of Genesis. The phone is in Sao Paulo, three hours behind UTC.
 */
internal class UnreadReadingRemindersMapperTest {
    private val saoPaulo = TimeZoneContext.System.get("America/Sao_Paulo")
    private val planDays = 1..14
    private val mapper = UnreadReadingRemindersMapper(
        localDateTimeProvider = { timestamp ->
            Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(saoPaulo)
        },
    )

    @Test
    fun `GIVEN nothing ever read WHEN mapping THEN only the first day is neutral and the others catch up`() {
        // Given
        val weeks = weeksWith(readMoments = emptyMap())

        // When
        val messages = mapMessages(weeks)

        // Then
        val expectedMessages = planDays.associateWith<Int, ReadingReminderMessage> { ReadingReminderMessage.CatchUp } +
            (1 to ReadingReminderMessage.Today)
        assertEquals(expectedMessages, messages)
    }

    @Test
    fun `GIVEN only the first day read WHEN mapping THEN the second day is neutral`() {
        // Given
        val weeks = weeksWith(readMoments = mapOf(1 to noonOf(1)))

        // When
        val messages = mapMessages(weeks)

        // Then
        assertEquals(ReadingReminderMessage.Today, messages[2])
    }

    @Test
    fun `GIVEN the first two days read WHEN mapping THEN the third day keeps a streak of two`() {
        // Given
        val weeks = weeksWith(
            readMoments = mapOf(
                1 to noonOf(1),
                2 to noonOf(2),
            ),
        )

        // When
        val messages = mapMessages(weeks)

        // Then
        assertEquals(ReadingReminderMessage.KeepStreak(days = 2), messages[3])
    }

    @Test
    fun `GIVEN five days read in a row WHEN mapping THEN only the next day keeps the streak`() {
        // Given
        val weeks = weeksWith(readMoments = (1..5).associateWith(::noonOf))

        // When
        val messages = mapMessages(weeks)

        // Then
        val expectedMessages = mapOf(
            6 to ReadingReminderMessage.KeepStreak(days = 5),
            7 to ReadingReminderMessage.CatchUp,
        ) + (8..14).associateWith { ReadingReminderMessage.ComeBack }
        assertEquals(expectedMessages, messages)
    }

    @Test
    fun `GIVEN ten days read ahead on the first date WHEN mapping THEN the next day keeps the streak`() {
        // Given
        val weeks = weeksWith(readMoments = (1..10).associateWith { noonOf(1) })

        // When
        val messages = mapMessages(weeks)

        // Then
        assertEquals(ReadingReminderMessage.KeepStreak(days = 10), messages[11])
    }

    @Test
    fun `GIVEN a streak of days read with no known date WHEN mapping THEN the next day keeps the streak`() {
        // Given
        val weeks = weeksWith(readMoments = (1..4).associateWith { null })

        // When
        val messages = mapMessages(weeks)

        // Then
        assertEquals(ReadingReminderMessage.KeepStreak(days = 4), messages[5])
    }

    @Test
    fun `GIVEN days read after one left behind WHEN mapping THEN the next day promises no streak`() {
        // Given
        val weeks = weeksWith(readMoments = (2..8).associateWith(::noonOf))

        // When
        val messages = mapMessages(weeks)

        // Then
        assertEquals(ReadingReminderMessage.Today, messages[1])
        assertEquals(ReadingReminderMessage.CatchUp, messages[9])
    }

    @Test
    fun `GIVEN a day behind and a last reading two days before WHEN mapping THEN the day catches up`() {
        // Given
        val weeks = weeksWith(readMoments = mapOf(3 to noonOf(8)))

        // When
        val messages = mapMessages(weeks)

        // Then
        assertEquals(ReadingReminderMessage.CatchUp, messages[10])
    }

    @Test
    fun `GIVEN a day behind and a last reading three days before WHEN mapping THEN the day invites back`() {
        // Given
        val weeks = weeksWith(readMoments = mapOf(3 to noonOf(7)))

        // When
        val messages = mapMessages(weeks)

        // Then
        assertEquals(ReadingReminderMessage.ComeBack, messages[10])
    }

    @Test
    fun `GIVEN an early day read after a later one WHEN mapping THEN goes by the newest reading`() {
        // Given
        val weeks = weeksWith(
            readMoments = mapOf(
                1 to noonOf(8),
                4 to noonOf(4),
            ),
        )

        // When
        val messages = mapMessages(weeks)

        // Then
        assertEquals(ReadingReminderMessage.CatchUp, messages[10])
        assertEquals(ReadingReminderMessage.ComeBack, messages[11])
    }

    @Test
    fun `GIVEN a day left behind before the last reading WHEN mapping THEN the day catches up`() {
        // Given
        val weeks = weeksWith(readMoments = mapOf(8 to noonOf(8)))

        // When
        val messages = mapMessages(weeks)

        // Then
        assertEquals(ReadingReminderMessage.CatchUp, messages[2])
    }

    @Test
    fun `GIVEN a day behind and read days with no known date WHEN mapping THEN the others always catch up`() {
        // Given
        val weeks = weeksWith(
            readMoments = mapOf(
                2 to null,
                3 to null,
            ),
        )

        // When
        val messages = mapMessages(weeks)

        // Then
        assertEquals((4..14).associateWith { ReadingReminderMessage.CatchUp }, messages - 1)
    }

    @Test
    fun `GIVEN only some read days with a known date WHEN mapping THEN goes by the known one`() {
        // Given
        val weeks = weeksWith(
            readMoments = mapOf(
                2 to noonOf(2),
                3 to null,
            ),
        )

        // When
        val messages = mapMessages(weeks)

        // Then
        assertEquals(ReadingReminderMessage.CatchUp, messages[4])
        assertEquals(ReadingReminderMessage.ComeBack, messages[5])
    }

    @Test
    fun `GIVEN an unread day that still has a read date WHEN mapping THEN that date is no reading`() {
        // Given
        val weeks = weeksWith(readMoments = mapOf(2 to noonOf(2))).map { week ->
            week.copy(
                days = week.days.map { day ->
                    if (day.plannedReadDate == december(9)) {
                        day.copy(readTimestamp = noonOf(9).toEpochMilliseconds())
                    } else {
                        day
                    }
                },
            )
        }

        // When
        val messages = mapMessages(weeks)

        // Then
        assertEquals(ReadingReminderMessage.ComeBack, messages[10])
    }

    // At 01:30 UTC of the 8th it is still 22:30 of the 7th in Sao Paulo, three days before the 10th.
    @Test
    fun `GIVEN a reading late at night WHEN mapping THEN counts the days from the local date`() {
        // Given
        val weeks = weeksWith(readMoments = mapOf(3 to Instant.parse("2026-12-08T01:30:00Z")))

        // When
        val messages = mapMessages(weeks)

        // Then
        assertEquals(ReadingReminderMessage.ComeBack, messages[10])
    }

    @Test
    fun `GIVEN a chapter read the day before that finishes no day WHEN mapping THEN the day catches up`() {
        // Given
        val weeks = weeksWith(readMoments = mapOf(3 to noonOf(3)))
        val exodus = exodusWith(
            BookChapterModel(
                number = 1,
                verses = emptyList(),
                isRead = true,
                readUpdatedAt = noonOf(9).toEpochMilliseconds(),
            ),
        )

        // When
        val messages = mapMessages(
            weeks = weeks,
            otherBooks = listOf(exodus),
        )

        // Then
        assertEquals(ReadingReminderMessage.CatchUp, messages[10])
    }

    @Test
    fun `GIVEN only some verses read the day before WHEN mapping THEN the day catches up`() {
        // Given
        val weeks = weeksWith(readMoments = mapOf(3 to noonOf(3)))
        val exodus = exodusWith(
            BookChapterModel(
                number = 1,
                verses = listOf(
                    VerseModel(
                        number = 1,
                        isRead = true,
                    ),
                    VerseModel(
                        number = 2,
                        isRead = false,
                    ),
                ),
                isRead = false,
                readUpdatedAt = noonOf(9).toEpochMilliseconds(),
            ),
        )

        // When
        val messages = mapMessages(
            weeks = weeks,
            otherBooks = listOf(exodus),
        )

        // Then
        assertEquals(ReadingReminderMessage.CatchUp, messages[10])
    }

    @Test
    fun `GIVEN some days read WHEN mapping THEN only the unread ones have a reminder`() {
        // Given
        val weeks = weeksWith(readMoments = listOf(1, 2, 9).associateWith(::noonOf))

        // When
        val messages = mapMessages(weeks)

        // Then
        assertEquals((3..8).toSet() + (10..14), messages.keys)
    }

    @Test
    fun `GIVEN the whole plan read WHEN mapping THEN there is no reminder`() {
        // Given
        val weeks = weeksWith(readMoments = planDays.associateWith(::noonOf))

        // When
        val messages = mapMessages(weeks)

        // Then
        assertEquals(emptyMap(), messages)
    }

    @Test
    fun `GIVEN a plan without a start date WHEN mapping THEN there is no reminder`() {
        // Given
        val weeks = weeksWith(
            readMoments = emptyMap(),
            startDate = null,
        )

        // When
        val messages = mapMessages(weeks)

        // Then
        assertEquals(emptyMap(), messages)
    }

    @Test
    fun `GIVEN an unread day of the second week WHEN mapping THEN tells where it is in the plan and what to read`() {
        // Given
        val weeks = weeksWith(readMoments = (planDays - 9).associateWith(::noonOf))

        // When
        val reminders = map(weeks)

        // Then
        assertEquals(
            listOf(
                PlannedReadingReminderModel(
                    date = december(9),
                    reminder = ReadingReminderModel(
                        location = PlanDayLocationModel(
                            weekNumber = 2,
                            dayNumber = 2,
                            readingPlanType = ReadingPlanType.BOOKS,
                        ),
                        passages = listOf(
                            passage(
                                bookId = BookId.GEN,
                                chapterNumbers = listOf(9),
                            ),
                        ),
                        dayIndex = 9,
                        totalDays = 14,
                        message = ReadingReminderMessage.KeepStreak(days = 8),
                    ),
                ),
            ),
            reminders,
        )
    }

    private fun map(
        weeks: List<WeekPlanModel>,
        otherBooks: List<BookDataModel> = emptyList(),
    ): List<PlannedReadingReminderModel> = mapper.map(
        weeks = weeks,
        lastReadDate = mapper.getLastReadDate(otherBooks + genesisOf(weeks)),
        readingPlanType = ReadingPlanType.BOOKS,
    )

    // What each day of the plan says, by its number in the whole plan.
    private fun mapMessages(
        weeks: List<WeekPlanModel>,
        otherBooks: List<BookDataModel> = emptyList(),
    ): Map<Int, ReadingReminderMessage> = map(
        weeks = weeks,
        otherBooks = otherBooks,
    ).associate { planned -> planned.reminder.dayIndex to planned.reminder.message }

    private fun genesisOf(weeks: List<WeekPlanModel>): BookDataModel = BookDataModel(
        id = BookId.GEN,
        chapters = weeks.flatMap { week -> week.days }.mapIndexed { index, day ->
            BookChapterModel(
                number = index + 1,
                verses = emptyList(),
                isRead = day.isRead,
                readUpdatedAt = day.readTimestamp,
            )
        },
        isRead = false,
        isFavorite = false,
    )

    private fun exodusWith(chapter: BookChapterModel): BookDataModel = BookDataModel(
        id = BookId.EXO,
        chapters = listOf(chapter),
        isRead = false,
        isFavorite = false,
    )

    private fun december(day: Int): LocalDate = LocalDate(
        year = 2026,
        month = 12,
        day = day,
    )

    private fun noonOf(day: Int): Instant = Instant.parse("${december(day)}T15:00:00Z")

    // The days of the plan in the map are read, at the moment given or at one nobody knows.
    private fun weeksWith(
        readMoments: Map<Int, Instant?>,
        startDate: LocalDate? = december(1),
    ): List<WeekPlanModel> = planDays
        .map { planDay ->
            day(
                number = (planDay - 1) % WEEK_DAYS + 1,
                passages = listOf(
                    passage(
                        bookId = BookId.GEN,
                        chapterNumbers = listOf(planDay),
                    ),
                ),
            ).copy(
                isRead = planDay in readMoments,
                readTimestamp = readMoments[planDay]?.toEpochMilliseconds(),
                plannedReadDate = startDate?.plus(DatePeriod(days = planDay - 1)),
            )
        }.chunked(WEEK_DAYS)
        .mapIndexed { index, days ->
            WeekPlanModel(
                number = index + 1,
                days = days,
            )
        }

    private companion object {
        const val WEEK_DAYS = 7
    }
}

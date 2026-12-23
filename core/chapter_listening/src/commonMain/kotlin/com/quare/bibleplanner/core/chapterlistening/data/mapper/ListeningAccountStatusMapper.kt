package com.quare.bibleplanner.core.chapterlistening.data.mapper

import com.quare.bibleplanner.core.chapterlistening.data.dto.ListeningAccountStatusDto
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAllowanceModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockSource
import com.quare.bibleplanner.core.daystudy.domain.mapper.BookIdWireNameMapper
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel

internal class ListeningAccountStatusMapper(
    private val bookIdWireNameMapper: BookIdWireNameMapper,
) {
    fun mapStatus(dto: ListeningAccountStatusDto): ListeningDayStatusModel = ListeningDayStatusModel(
        isUnlimited = dto.isUnlimited,
        rewardedRemainingToday = dto.rewardedRemainingToday,
        freeRemainingToday = dto.freeRemainingToday,
        allowance = ListeningAllowanceModel(
            hasRewardedUnlocks = dto.rewardedDailyLimit > 0,
            hasFreeUnlocks = dto.freeDailyLimit > 0,
        ),
        unlockedChapters = mapUnlocks(dto).map { unlock -> unlock.chapter }.toSet(),
    )

    fun mapUnlocks(dto: ListeningAccountStatusDto): List<ListeningUnlockModel> {
        val bookIdByWireName = BookId.entries.associateBy(bookIdWireNameMapper::map)
        return dto.unlockedChapters.mapNotNull { unlock ->
            bookIdByWireName[unlock.book]?.let { bookId ->
                ListeningUnlockModel(
                    chapter = ChapterLocationModel(
                        bookId = bookId,
                        chapterNumber = unlock.chapter,
                    ),
                    source = ListeningUnlockSource.entries.find { source -> source.key == unlock.source }
                        ?: ListeningUnlockSource.FREE,
                    isKnownByAccount = true,
                )
            }
        }
    }
}

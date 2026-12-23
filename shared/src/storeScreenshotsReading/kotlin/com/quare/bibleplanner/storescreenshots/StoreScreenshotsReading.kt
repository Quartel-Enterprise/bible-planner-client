package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.repository.PlanRepository
import com.quare.bibleplanner.core.plan.domain.usecase.SetPlanStartTimeUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayReadStatusUseCase
import org.koin.core.Koin
import kotlin.time.Duration.Companion.days

/*
 * Why: the sample plan and its days read, which the phones, the Mac, the web and the Apple Watch all show, so this
 * folder is compiled into :shared and :watchShared alike. The book rows have to be there already. Each day was read on
 * the date after its own, the last one today, so the dates read run on without a gap and the streak message counts the
 * same days as the streak beside it.
 */
internal class StoreScreenshotsReading(
    private val koin: Koin,
    private val clock: StoreScreenshotsClock,
    private val reader: StoreScreenshotsReader,
) {
    suspend fun seed() {
        koin.get<PlanRepository>().setSelectedReadingPlan(ReadingPlanType.BOOKS)
        val planStart = clock.getDeviceTimestamp() - reader.readDays.days.inWholeMilliseconds
        koin.get<SetPlanStartTimeUseCase>()(SetPlanStartTimeUseCase.Strategy.SpecificTime(planStart))
        markSampleDaysRead(planStart)
    }

    private suspend fun markSampleDaysRead(planStart: Long) {
        val updateDayReadStatus = koin.get<UpdateDayReadStatusUseCase>()
        repeat(reader.readDays) { dayIndex ->
            clock.pinnedTimestamp = planStart + (dayIndex + 1).days.inWholeMilliseconds
            updateDayReadStatus(
                weekNumber = dayIndex / DAYS_PER_WEEK + 1,
                dayNumber = dayIndex % DAYS_PER_WEEK + 1,
                isRead = true,
                readingPlanType = ReadingPlanType.BOOKS,
            )
        }
        clock.pinnedTimestamp = null
    }

    private companion object {
        const val DAYS_PER_WEEK = 7
    }
}

package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningAccessModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAllowanceModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockSource
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningUnlockRepository
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetChapterListeningAccess
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.IsChapterOpenOnDevice
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.remoteconfig.domain.usecase.base.GetIntRemoteConfig
import com.quare.bibleplanner.core.user.domain.usecase.GetAuthenticatedUserId
import com.quare.bibleplanner.core.utils.suspendRunCatching

/*
 * Why: the voices are generated on the server for a signed-in user, so listening needs an account.
 * A free user unlocks chapters with rewarded videos, and the first ones of the day without a video
 * when no video can be shown. The server counts both for the account, whatever the device; while it can't be asked,
 * the unlocks this device knows of and the same Remote Config limits answer, where 0 switches either off.
 */
internal class GetChapterListeningAccessUseCase(
    private val getAuthenticatedUserId: GetAuthenticatedUserId,
    private val isChapterOpenOnDevice: IsChapterOpenOnDevice,
    private val unlockRepository: ChapterListeningUnlockRepository,
    private val getIntRemoteConfig: GetIntRemoteConfig,
) : GetChapterListeningAccess {
    // Why: like the chapter study, a failed access check lets the person listen; the server's budget caps the cost.
    override suspend fun invoke(chapter: ChapterLocationModel): ChapterListeningAccessModel =
        suspendRunCatching { findAccess(chapter) }
            .onFailure { throwable -> Logger.e(throwable) { "Could not check the listening access to $chapter" } }
            .getOrDefault(ChapterListeningAccessModel.Open)

    private suspend fun findAccess(chapter: ChapterLocationModel): ChapterListeningAccessModel {
        if (getAuthenticatedUserId() == null) return ChapterListeningAccessModel.LoginRequired
        if (isChapterOpenOnDevice(chapter)) return ChapterListeningAccessModel.Open
        val accountStatus = unlockRepository.fetchAccountStatus()
        val unlocks = unlockRepository.loadTodayUnlocks()
        val status = accountStatus?.let { answer ->
            createStatusWithUntoldUnlocks(
                status = answer,
                unlocks = unlocks,
            )
        } ?: getDeviceStatus(unlocks)
        val isFreeUnlockAvailable = status.freeRemainingToday > 0
        return when {
            status.isUnlimited || chapter in status.unlockedChapters -> ChapterListeningAccessModel.Open

            status.rewardedRemainingToday > 0 || isFreeUnlockAvailable -> ChapterListeningAccessModel.UnlockAvailable(
                rewardedRemainingToday = status.rewardedRemainingToday,
                isFreeUnlockAvailable = isFreeUnlockAvailable,
                allowance = status.allowance,
            )

            else -> ChapterListeningAccessModel.LimitReached(status.allowance)
        }
    }

    // Why: an unlock the server wasn't told about yet is spent all the same, or the next chapter would take its place.
    private fun createStatusWithUntoldUnlocks(
        status: ListeningDayStatusModel,
        unlocks: List<ListeningUnlockModel>,
    ): ListeningDayStatusModel {
        val untoldBySource = countBySource(
            unlocks.filter { unlock -> !unlock.isKnownByAccount && unlock.chapter !in status.unlockedChapters },
        )
        return status.copy(
            rewardedRemainingToday = (
                status.rewardedRemainingToday -
                    untoldBySource.getValue(ListeningUnlockSource.REWARDED)
            ).coerceAtLeast(0),
            freeRemainingToday = (
                status.freeRemainingToday - untoldBySource.getValue(
                    ListeningUnlockSource.FREE,
                )
            ).coerceAtLeast(0),
        )
    }

    private fun countBySource(unlocks: List<ListeningUnlockModel>): Map<ListeningUnlockSource, Int> =
        ListeningUnlockSource.entries.associateWith { source -> unlocks.count { unlock -> unlock.source == source } }

    private suspend fun getDeviceStatus(unlocks: List<ListeningUnlockModel>): ListeningDayStatusModel {
        val rewardedDailyLimit = getIntRemoteConfig(
            key = REWARDED_DAILY_LIMIT_KEY,
            default = DEFAULT_REWARDED_DAILY_LIMIT,
        )
        val freeDailyLimit = getIntRemoteConfig(
            key = FREE_DAILY_LIMIT_KEY,
            default = DEFAULT_FREE_DAILY_LIMIT,
        )
        val usedBySource = countBySource(unlocks)
        return ListeningDayStatusModel(
            isUnlimited = false,
            rewardedRemainingToday = (
                rewardedDailyLimit - usedBySource.getValue(
                    ListeningUnlockSource.REWARDED,
                )
            ).coerceAtLeast(0),
            freeRemainingToday = (freeDailyLimit - usedBySource.getValue(ListeningUnlockSource.FREE)).coerceAtLeast(0),
            allowance = ListeningAllowanceModel(
                hasRewardedUnlocks = rewardedDailyLimit > 0,
                hasFreeUnlocks = freeDailyLimit > 0,
            ),
            unlockedChapters = unlocks.map { unlock -> unlock.chapter }.toSet(),
        )
    }

    private companion object {
        const val REWARDED_DAILY_LIMIT_KEY = "listening_rewarded_daily_limit"
        const val DEFAULT_REWARDED_DAILY_LIMIT = 1
        const val FREE_DAILY_LIMIT_KEY = "listening_free_daily_limit"
        const val DEFAULT_FREE_DAILY_LIMIT = 1
    }
}

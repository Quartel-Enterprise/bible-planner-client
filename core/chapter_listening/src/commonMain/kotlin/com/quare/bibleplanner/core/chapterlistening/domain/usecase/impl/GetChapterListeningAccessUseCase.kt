package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningAccessModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAllowanceModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockSource
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningUnlockRepository
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetChapterListeningAccess
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.provider.billing.domain.usecase.IsProUserUseCase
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
    private val isProUser: IsProUserUseCase,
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
        if (isProUser()) return ChapterListeningAccessModel.Open
        val unlocks = unlockRepository.getTodayUnlocks()
        if (unlocks.any { unlock -> unlock.chapter == chapter }) return ChapterListeningAccessModel.Open
        val status = unlockRepository.fetchAccountStatus() ?: getDeviceStatus(unlocks)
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

    private suspend fun getDeviceStatus(unlocks: List<ListeningUnlockModel>): ListeningDayStatusModel {
        val rewardedDailyLimit = getIntRemoteConfig(
            key = REWARDED_DAILY_LIMIT_KEY,
            default = DEFAULT_REWARDED_DAILY_LIMIT,
        )
        val freeDailyLimit = getIntRemoteConfig(
            key = FREE_DAILY_LIMIT_KEY,
            default = DEFAULT_FREE_DAILY_LIMIT,
        )
        val usedBySource = unlocks.groupingBy { unlock -> unlock.source }.eachCount()
        return ListeningDayStatusModel(
            isUnlimited = false,
            rewardedRemainingToday = (rewardedDailyLimit - (usedBySource[ListeningUnlockSource.REWARDED] ?: 0))
                .coerceAtLeast(0),
            freeRemainingToday = (freeDailyLimit - (usedBySource[ListeningUnlockSource.FREE] ?: 0)).coerceAtLeast(0),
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

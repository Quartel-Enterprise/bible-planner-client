package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningAccessModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningAvailabilityModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningBlockReason
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningPermissionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAllowanceModel
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetChapterListeningAccess
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveChapterListeningAvailability
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.RequestChapterListening
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.UnlockFreeChapterListening
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.flow.first

internal class RequestChapterListeningUseCase(
    private val observeChapterListeningAvailability: ObserveChapterListeningAvailability,
    private val getChapterListeningAccess: GetChapterListeningAccess,
    private val unlockFreeChapterListening: UnlockFreeChapterListening,
) : RequestChapterListening {
    // Why: checked before the account, so a version nobody can listen to never costs the free chapter of the day.
    override suspend fun invoke(chapter: ChapterLocationModel): ChapterListeningPermissionModel =
        when (getAvailability()) {
            ChapterListeningAvailabilityModel.AVAILABLE -> requestAccess(chapter)

            ChapterListeningAvailabilityModel.VERSION_NOT_ENABLED -> createBlock(
                ChapterListeningBlockReason.VERSION_NOT_ENABLED,
            )

            ChapterListeningAvailabilityModel.SWITCHED_OFF -> createBlock(
                ChapterListeningBlockReason.NARRATION_SWITCHED_OFF,
            )
        }

    // Why: like the access check, one that fails lets the person listen; the server still refuses what isn't available.
    private suspend fun getAvailability(): ChapterListeningAvailabilityModel =
        suspendRunCatching { observeChapterListeningAvailability().first() }
            .onFailure { throwable -> Logger.e(throwable) { "Could not check whether listening is available" } }
            .getOrDefault(ChapterListeningAvailabilityModel.AVAILABLE)

    private suspend fun requestAccess(chapter: ChapterLocationModel): ChapterListeningPermissionModel =
        when (val access = getChapterListeningAccess(chapter)) {
            ChapterListeningAccessModel.Open -> ChapterListeningPermissionModel.Allowed

            ChapterListeningAccessModel.LoginRequired -> createBlock(ChapterListeningBlockReason.NOT_SIGNED_IN)

            is ChapterListeningAccessModel.UnlockAvailable -> if (access.isFreeUnlockAvailable) {
                unlockFreeChapterListening(chapter)
                ChapterListeningPermissionModel.Allowed
            } else {
                createAllowanceBlock(access.allowance)
            }

            is ChapterListeningAccessModel.LimitReached -> createAllowanceBlock(access.allowance)
        }

    // Why: with the free chapters switched off none comes back tomorrow, so only Pro lets the person listen.
    private fun createAllowanceBlock(allowance: ListeningAllowanceModel): ChapterListeningPermissionModel = createBlock(
        if (allowance.hasFreeUnlocks) {
            ChapterListeningBlockReason.DAILY_LIMIT_REACHED
        } else {
            ChapterListeningBlockReason.PRO_ONLY
        },
    )

    private fun createBlock(reason: ChapterListeningBlockReason): ChapterListeningPermissionModel =
        ChapterListeningPermissionModel.Blocked(reason)
}

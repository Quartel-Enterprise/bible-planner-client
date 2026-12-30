package com.quare.bibleplanner.feature.testertools.domain.usecase.impl

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.clear.domain.ClearChapterStudyLocalData
import com.quare.bibleplanner.core.clear.domain.ClearDayStudyLocalData
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.testertools.domain.model.TesterAction
import com.quare.bibleplanner.feature.testertools.domain.model.TesterActionResult
import com.quare.bibleplanner.feature.testertools.domain.model.TesterQuota
import com.quare.bibleplanner.feature.testertools.domain.repository.TesterActionsRepository
import com.quare.bibleplanner.feature.testertools.domain.usecase.RunTesterAction
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

internal class RunTesterActionUseCase(
    private val repository: TesterActionsRepository,
    private val clearDayStudyLocalData: ClearDayStudyLocalData,
    private val clearChapterStudyLocalData: ClearChapterStudyLocalData,
) : RunTesterAction {
    // Why: a rewarded video unlocks either kind of study, so its reset locks both again.
    private val dayStudyQuotas = setOf(TesterQuota.DAY_STUDY, TesterQuota.REWARDED_STUDY)
    private val chapterStudyQuotas = setOf(TesterQuota.CHAPTER_STUDY, TesterQuota.REWARDED_STUDY)
    private val logger = Logger.withTag("TesterTools")

    override suspend fun invoke(action: TesterAction): TesterActionResult {
        val result = repository.run(action)
        if (result is TesterActionResult.Done) clearLockedStudies(action)
        return result
    }

    /*
     * Why: a reset locks again, on the server, the studies the account had opened, and the copies kept on the device
     * would still open without asking it. An allowance spent locks nothing that was open, so its copies stay.
     */
    private suspend fun clearLockedStudies(action: TesterAction) {
        val resetQuotas = when (action) {
            is TesterAction.Reset -> listOf(action.quota)
            TesterAction.ResetAll -> TesterQuota.entries
            TesterAction.ReadStatus, is TesterAction.Exhaust -> emptyList()
        }
        /*
         * Why: the server already applied the reset, so a copy that couldn't be cleared is no failure of the action:
         * the screen still shows what the server answered.
         */
        suspendRunCatching {
            coroutineScope {
                if (resetQuotas.any { quota -> quota in dayStudyQuotas }) launch { clearDayStudyLocalData() }
                if (resetQuotas.any { quota -> quota in chapterStudyQuotas }) launch { clearChapterStudyLocalData() }
            }
        }.onFailure { failure ->
            logger.w(failure) { "The studies kept on the device weren't cleared after the reset" }
        }
    }
}

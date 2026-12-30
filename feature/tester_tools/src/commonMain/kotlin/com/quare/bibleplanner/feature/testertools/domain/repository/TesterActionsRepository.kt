package com.quare.bibleplanner.feature.testertools.domain.repository

import com.quare.bibleplanner.feature.testertools.domain.model.TesterAction
import com.quare.bibleplanner.feature.testertools.domain.model.TesterActionResult

internal fun interface TesterActionsRepository {
    suspend fun run(action: TesterAction): TesterActionResult
}

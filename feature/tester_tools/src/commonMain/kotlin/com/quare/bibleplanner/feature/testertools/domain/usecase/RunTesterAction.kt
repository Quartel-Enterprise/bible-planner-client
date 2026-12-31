package com.quare.bibleplanner.feature.testertools.domain.usecase

import com.quare.bibleplanner.feature.testertools.domain.model.TesterAction
import com.quare.bibleplanner.feature.testertools.domain.model.TesterActionResult

fun interface RunTesterAction {
    suspend operator fun invoke(action: TesterAction): TesterActionResult
}

package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.reference.ResumeReadTarget
import com.quare.bibleplanner.core.model.plan.PassageModel

fun interface ResolveResumeReadTarget {
    suspend operator fun invoke(passages: List<PassageModel>): Result<ResumeReadTarget?>
}

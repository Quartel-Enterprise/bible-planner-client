package com.quare.bibleplanner.core.verseannotations.domain.usecase.impl

import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.repository.LastHighlightColorRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.LoadLastHighlightColor
import kotlinx.coroutines.flow.first

internal class LoadLastHighlightColorUseCase(
    private val lastHighlightColorRepository: LastHighlightColorRepository,
    private val observeIsProUser: ObserveIsProUser,
) : LoadLastHighlightColor {
    private val defaultColor = HighlightColor.Preset(PresetHighlightColor.YELLOW)

    // Why: a Pro color picked before Pro ended must not keep painting for free.
    override suspend fun invoke(): HighlightColor {
        val color = lastHighlightColorRepository.loadColor() ?: return defaultColor
        return if (color.requiresPro && !observeIsProUser().first()) defaultColor else color
    }
}

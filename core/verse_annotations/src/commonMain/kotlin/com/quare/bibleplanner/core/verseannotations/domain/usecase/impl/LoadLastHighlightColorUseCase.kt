package com.quare.bibleplanner.core.verseannotations.domain.usecase.impl

import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.repository.HighlightPaletteRepository
import com.quare.bibleplanner.core.verseannotations.domain.repository.LastHighlightColorRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.LoadLastHighlightColor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

internal class LoadLastHighlightColorUseCase(
    private val lastHighlightColorRepository: LastHighlightColorRepository,
    private val highlightPaletteRepository: HighlightPaletteRepository,
    private val observeIsProUser: ObserveIsProUser,
) : LoadLastHighlightColor {
    private val proStatusTimeout = 1.seconds
    private val defaultColor = HighlightColor.Preset(PresetHighlightColor.YELLOW)

    override suspend fun invoke(): HighlightColor =
        lastHighlightColorRepository.loadColor()?.takeIf { color -> color.isAvailable() } ?: defaultColor

    // Why: neither a Pro color picked before Pro ended nor a mix deleted from the palette may keep painting.
    private suspend fun HighlightColor.isAvailable(): Boolean = when {
        requiresPro && !isProUser() -> false
        this is HighlightColor.Custom -> this in highlightPaletteRepository.observeCustomColors().first()
        else -> true
    }

    // Why: offline with nothing cached the store never answers, and a stroke can't wait for it; the panel shows Free too.
    private suspend fun isProUser(): Boolean =
        withTimeoutOrNull(proStatusTimeout) { observeIsProUser().first() } == true
}

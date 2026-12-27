package com.quare.bibleplanner.windows.bridge.screen.legal

import com.quare.bibleplanner.core.model.legal.LegalPage
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/*
 * Why: title and updated are null until the device has the text, and focus is the block it opens scrolled to. hasFailed
 * is only true without a text.
 */
@Serializable
internal data class LegalState(
    val page: LegalPage,
    val title: String?,
    val updated: LocalDate?,
    val blocks: List<LegalBlockState>,
    val focus: Int?,
    val hasFailed: Boolean,
)

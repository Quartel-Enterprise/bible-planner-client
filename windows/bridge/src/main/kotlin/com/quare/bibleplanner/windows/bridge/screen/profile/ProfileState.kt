package com.quare.bibleplanner.windows.bridge.screen.profile

import com.quare.bibleplanner.core.model.theme.Theme
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/*
 * Why: each value is null while it loads, and downloadProgress, from 0 to 1, while no download runs. The legal texts are
 * the site's pages until this app draws them.
 */
@Serializable
internal data class ProfileState(
    val account: AccountState,
    val annotations: AnnotationsSummaryState?,
    val theme: Theme?,
    val locale: String?,
    val bibleVersion: String?,
    val downloadProgress: Float?,
    val startDate: LocalDate?,
    val today: LocalDate,
    val studySuggestion: StudySuggestionSummary?,
    val hasInstagram: Boolean,
    val appVersion: String,
    val privacyUrl: String,
    val termsUrl: String,
)

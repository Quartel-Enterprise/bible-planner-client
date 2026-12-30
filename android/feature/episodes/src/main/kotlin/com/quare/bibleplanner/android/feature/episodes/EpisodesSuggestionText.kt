package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.designsystem.episode.continueEpisodeLabel
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionReason
import com.quare.bibleplanner.core.episodes.domain.model.isIntroduction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookAccess
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesContinueUiModel

@Composable
internal fun suggestionTitle(
    reason: EpisodeSuggestionReason,
    bookName: String,
): String = when (reason) {
    EpisodeSuggestionReason.CONTINUE -> stringResource(R.string.episodes_continue_listening)

    EpisodeSuggestionReason.START -> stringResource(R.string.episodes_start_here)

    EpisodeSuggestionReason.READING_PLAN -> stringResource(
        R.string.episodes_for_your_reading,
        bookName,
    )

    EpisodeSuggestionReason.UP_NEXT -> stringResource(R.string.episodes_up_next)

    EpisodeSuggestionReason.LISTEN_AGAIN -> stringResource(R.string.episodes_listen_again_title)
}

@Composable
internal fun aboutEpisodes(isIntroductionFree: Boolean): String {
    val about = stringResource(R.string.episodes_about)
    return if (isIntroductionFree) "$about ${stringResource(R.string.episodes_about_free)}" else about
}

// Why: every introduction has the same title, so the book beside it says which one it is.
@Composable
internal fun suggestionBookLabel(continueListening: EpisodesContinueUiModel): String =
    if (isIntroduction(continueListening.episodeNumber)) {
        stringResource(
            R.string.episodes_book_introduction,
            continueListening.bookName,
        )
    } else {
        continueListening.bookName
    }

@Composable
internal fun suggestionActionLabel(continueListening: EpisodesContinueUiModel): String =
    if (continueListening.isFree && continueListening.kind == ContinueEpisodeKind.START) {
        stringResource(
            R.string.episodes_start_free,
            continueListening.durationMinutes,
        )
    } else {
        continueEpisodeLabel(
            kind = continueListening.kind,
            episodeNumber = continueListening.episodeNumber,
        )
    }

@Composable
internal fun unstartedSeriesLabel(
    episodeCount: Int,
    access: EpisodeBookAccess,
): String {
    val count = pluralStringResource(
        R.plurals.episodes_count,
        episodeCount,
        episodeCount,
    )
    return when (access) {
        EpisodeBookAccess.FREE_INTRODUCTION -> "$count · ${stringResource(R.string.episodes_free_introduction)}"
        EpisodeBookAccess.PRO -> "$count · ${stringResource(R.string.episodes_pro)}"
        EpisodeBookAccess.INCLUDED -> count
    }
}

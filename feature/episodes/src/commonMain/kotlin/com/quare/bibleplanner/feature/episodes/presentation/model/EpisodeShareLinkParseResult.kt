package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: an address that isn't an episode link goes on to the app's other links; an /e/ one that can't be read is invalid.
internal sealed interface EpisodeShareLinkParseResult {
    data object NotEpisodeLink : EpisodeShareLinkParseResult

    data object Invalid : EpisodeShareLinkParseResult

    data class Valid(
        val link: EpisodeShareLinkModel,
    ) : EpisodeShareLinkParseResult
}

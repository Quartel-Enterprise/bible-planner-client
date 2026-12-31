package com.quare.bibleplanner.feature.episodes.presentation.model

/*
 * Why: what only this screen holds; episodeNumber moves on from the route's when another episode plays here, and
 * hasCheckedPlayback turns once the screen made sure its episode plays, so an episode missing after it is stopped.
 * celebratedHereEpisodeCount is the series' celebration closed on it. Audio only, the subtitles, the speaker's name,
 * autoplay, the theater mode and the shortcuts are placeholders here: EpisodePlayerSavedSettings puts the kept ones in
 * on every state.
 */
internal data class EpisodePlayerLocalStateModel(
    val episodeNumber: Int,
    val isAudioOnly: Boolean,
    val isTranscriptOpen: Boolean,
    val isSubtitlesEnabled: Boolean,
    val isSpeakerNameShown: Boolean,
    val isAutoPlayNextEnabled: Boolean,
    val isTheaterModeEnabled: Boolean,
    val openSheet: EpisodePlayerSheet?,
    val countdownSeconds: Int?,
    val hasCheckedPlayback: Boolean,
    val celebratedHereEpisodeCount: Int?,
    val shortcuts: List<EpisodePlayerShortcutUiModel>,
    val shortcutEdit: EpisodePlayerShortcutEditUiModel?,
)

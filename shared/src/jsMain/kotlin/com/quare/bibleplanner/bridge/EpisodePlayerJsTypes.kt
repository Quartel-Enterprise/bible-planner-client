@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute

// Why: bookId is the BookId name ("GEN"); the presenter takes this object back, so TypeScript never builds a route.
class JsEpisodePlayerRoute internal constructor(
    internal val route: EpisodePlayerNavRoute,
) {
    val bookId: String get() = route.bookId
    val episodeNumber: Int get() = route.episodeNumber
}

/*
 * Why: TypeScript can't use the sealed EpisodePlayerUiState, so status is "loading", "stopped" or "loaded", with
 * stopped or player holding that state's values, null otherwise.
 */
class JsEpisodePlayerState internal constructor(
    val status: String,
    val stopped: JsEpisodePlayerStopped?,
    val player: JsEpisodePlayer?,
)

// Why: the episode no longer plays; title is null until its series loads.
class JsEpisodePlayerStopped internal constructor(
    val bookName: String,
    val episodeNumber: Int,
    val title: String?,
)

/*
 * Why: the loaded player, in plain values since TypeScript can't read a Duration, a List or the episode enums. The
 * times are seconds. status is the EpisodePlayerStatus in lower case ("playing"), failure the EpisodeFailureModel in
 * lower case ("no_connection") or null, openSheet the EpisodePlayerSheet's key ("settings", "audio_language"),
 * language and languages locale tags ("pt-BR"), and sleepTimerOption the ListeningSleepTimerOption's key, with the
 * options the episode offers in sleepTimerOptions. speedSlower and speedFaster are the speeds − and + send, null at
 * either end of speedMin to speedMax.
 */
class JsEpisodePlayer internal constructor(
    val bookId: String,
    val bookName: String,
    val episodeNumber: Int,
    val episodeCount: Int?,
    val finishedCount: Int?,
    val title: String,
    val firstChapter: Int?,
    val lastChapter: Int?,
    val status: String,
    val failure: String?,
    val positionSeconds: Double,
    val durationSeconds: Double,
    val isAudioOnly: Boolean,
    val isTranscriptOpen: Boolean,
    val frame: JsEpisodeFrame?,
    val subtitle: JsEpisodeSubtitle?,
    val speakerName: String?,
    val transcript: Array<JsEpisodeTranscriptLine>,
    val currentLineNumber: Int?,
    val timelineParts: Array<JsEpisodeTimelinePart>,
    val currentTimelinePartIndex: Int?,
    val isSubtitlesEnabled: Boolean,
    val isSpeakerNameShown: Boolean,
    val isAutoPlayNextEnabled: Boolean,
    val isTheaterModeEnabled: Boolean,
    val language: String,
    val languages: Array<String>,
    val speed: Double,
    val speedPresets: Array<Double>,
    val speedMin: Double,
    val speedMax: Double,
    val speedStep: Double,
    val speedSlower: Double?,
    val speedFaster: Double?,
    val sleepTimerOption: String,
    val sleepTimerOptions: Array<String>,
    val sleepTimerRemainingSeconds: Double?,
    val openSheet: String?,
    val nextEpisode: JsEpisodeNext?,
    val hasPreviousEpisode: Boolean,
    val episodes: Array<JsEpisodeRow>,
    val isFinished: Boolean,
    // Why: "like" or "dislike", null with no vote.
    val vote: String?,
    val countdownSeconds: Int?,
    val shareLink: String,
    val shareLinkAtPosition: String?,
    val pendingCelebrationEpisodeCount: Int?,
    val shortcuts: Array<JsEpisodePlayerShortcut>,
    val shortcutEdit: JsEpisodePlayerShortcutEdit?,
    val isAnyShortcutChanged: Boolean,
)

// Why: shortcut and group are the EpisodePlayerShortcut's and its group's keys, and keys are named as its defaultKeys.
class JsEpisodePlayerShortcut internal constructor(
    val shortcut: String,
    val group: String,
    val keys: Array<String>,
    // Why: how far the key skips, back when negative; null for a key that doesn't skip.
    val skippedSeconds: Int?,
    val isEditable: Boolean,
    // Why: how many of its keys another shortcut took, which the list offers to fill.
    val emptySlotCount: Int,
)

/*
 * Why: the key being changed, null for an empty slot of shortcut. refusal is why the last key pressed wasn't taken:
 * "unsupported", "reserved" or "conflict", the last two with that key and the last with the shortcut that has it.
 */
class JsEpisodePlayerShortcutEdit internal constructor(
    val shortcut: String,
    val key: String?,
    val refusal: String?,
    val refusedKey: String?,
    val conflictingShortcut: String?,
)

// Why: what the stage draws at this instant: the scenes under, the elements over them.
class JsEpisodeFrame internal constructor(
    val scenes: Array<JsEpisodeScene>,
    val elements: Array<JsEpisodeElement>,
)

/*
 * Why: imageCacheKey is the picture's URL without its short-lived grant, which image caches and React keys use. motion is
 * "zoom_in", "zoom_out" or "pan", and progress runs from 0 to 1 across the scene.
 */
class JsEpisodeScene internal constructor(
    val imageUrl: String,
    val imageCacheKey: String,
    val motion: String,
    val fromSeconds: Double,
    val progress: Double,
)

/*
 * Why: TypeScript can't use the sealed TimelineElementModel, so kind is "title" (kicker, title, reference), "quote"
 * (text, reference), "grid" (rows, highlightedColumns), "list" (heading, items) or "end_card" (title, subtitle), and the
 * fields another kind has are null or empty. rows and items hold only those already shown.
 */
class JsEpisodeElement internal constructor(
    val kind: String,
    val fromSeconds: Double,
    val kicker: String?,
    val title: String?,
    val text: String?,
    val reference: String?,
    val subtitle: String?,
    val heading: String?,
    val items: Array<JsEpisodeListItem>,
    val rows: Array<JsEpisodeGridRow>,
    val highlightedColumns: Array<Int>,
)

class JsEpisodeListItem internal constructor(
    val text: String,
    val caption: String?,
)

class JsEpisodeGridRow internal constructor(
    val label: String?,
    val cells: Array<JsEpisodeGridCell>,
)

class JsEpisodeGridCell internal constructor(
    val kicker: String?,
    val text: String,
)

// Why: speakerName is null unless the person asked to see who speaks before each subtitle.
class JsEpisodeSubtitle internal constructor(
    val text: String,
    val speakerName: String?,
)

// Why: a row of "In this episode"; a tap sends lineNumber back, as a transcript line's does.
class JsEpisodeTimelinePart internal constructor(
    val lineNumber: Int,
    val title: String,
    val startSeconds: Double,
)

class JsEpisodeTranscriptLine internal constructor(
    val number: Int,
    val speakerId: String,
    val speakerName: String,
    val startSeconds: Double,
    val text: String,
)

// Why: the chapters are null for an episode that covers none; a locked one offers Pro instead of playing.
class JsEpisodeNext internal constructor(
    val number: Int,
    val title: String,
    val firstChapter: Int?,
    val lastChapter: Int?,
    val durationMinutes: Int,
    val isLocked: Boolean,
)

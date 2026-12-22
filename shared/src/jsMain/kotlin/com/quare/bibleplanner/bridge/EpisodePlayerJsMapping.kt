package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.episodes.domain.model.ActiveElementModel
import com.quare.bibleplanner.core.episodes.domain.model.ActiveSceneModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineElementModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineFrameModel
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkShareMethod
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkShareSource
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeNextUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSheet
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutEditUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutRefusal
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeTimelinePartUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeTranscriptLineUiModel
import kotlin.time.Duration
import kotlin.time.DurationUnit

// Why: the episode player presenter's mapping, in a file that isn't @JsExport so its helpers stay out of the exports.

// Why: the keys React sends back; one this app doesn't know (a newer web build) is null, and ignored.
internal fun String.toEpisodePlayerSheetOrNull(): EpisodePlayerSheet? =
    EpisodePlayerSheet.entries.find { it.key == this }

internal fun String.toEpisodePlayerShortcutOrNull(): EpisodePlayerShortcut? =
    EpisodePlayerShortcut.entries.find { it.key == this }

internal fun String.toLinkShareMethodOrNull(): EpisodeLinkShareMethod? =
    EpisodeLinkShareMethod.entries.find { method -> method.analyticsValue == this }

internal fun String.toLinkShareSourceOrNull(): EpisodeLinkShareSource? =
    EpisodeLinkShareSource.entries.find { source -> source.analyticsValue == this }

/*
 * Why: the state is rebuilt every tenth of a second while the transcript only changes with the timeline, and the
 * ViewModel keeps the same list until then; handing React the same array keeps its transcript from scrolling and
 * recomputing on every tick.
 */
internal class TranscriptJsCache {
    private var cache: Pair<List<EpisodeTranscriptLineUiModel>, Array<JsEpisodeTranscriptLine>>? = null

    fun toJsLines(lines: List<EpisodeTranscriptLineUiModel>): Array<JsEpisodeTranscriptLine> {
        cache?.let { (cachedLines, jsLines) -> if (cachedLines === lines) return jsLines }
        val jsLines = lines.map { it.toJs() }.toTypedArray()
        cache = lines to jsLines
        return jsLines
    }
}

// Why: the parts, like the transcript, only change with the timeline, and the ViewModel keeps the same list until then.
internal class TimelinePartsJsCache {
    private var cache: Pair<List<EpisodeTimelinePartUiModel>, Array<JsEpisodeTimelinePart>>? = null

    fun toJsParts(parts: List<EpisodeTimelinePartUiModel>): Array<JsEpisodeTimelinePart> {
        cache?.let { (cachedParts, jsParts) -> if (cachedParts === parts) return jsParts }
        val jsParts = parts.map { it.toJs() }.toTypedArray()
        cache = parts to jsParts
        return jsParts
    }
}

// Why: the series' rows change only with the progress, the session or the downloads; the ViewModel keeps the list.
internal class EpisodeRowsJsCache {
    private var cache: Pair<List<EpisodeRowUiModel>, Array<JsEpisodeRow>>? = null

    fun toJsRows(rows: List<EpisodeRowUiModel>): Array<JsEpisodeRow> {
        cache?.let { (cachedRows, jsRows) -> if (cachedRows === rows) return jsRows }
        val jsRows = rows.map { it.toJs() }.toTypedArray()
        cache = rows to jsRows
        return jsRows
    }
}

// Why: the ViewModel keeps one list of shortcuts, so React gets one array and its key listener isn't set up each tick.
internal class ShortcutsJsCache {
    private var cache: Pair<List<EpisodePlayerShortcutUiModel>, Array<JsEpisodePlayerShortcut>>? = null

    fun toJsShortcuts(shortcuts: List<EpisodePlayerShortcutUiModel>): Array<JsEpisodePlayerShortcut> {
        cache?.let { (cachedShortcuts, jsShortcuts) -> if (cachedShortcuts === shortcuts) return jsShortcuts }
        val jsShortcuts = shortcuts.map { it.toJs() }.toTypedArray()
        cache = shortcuts to jsShortcuts
        return jsShortcuts
    }
}

internal fun EpisodePlayerUiState.toJs(
    transcriptCache: TranscriptJsCache,
    partsCache: TimelinePartsJsCache,
    rowsCache: EpisodeRowsJsCache,
    shortcutsCache: ShortcutsJsCache,
): JsEpisodePlayerState = when (this) {
    is EpisodePlayerUiState.Loading -> JsEpisodePlayerState(
        status = "loading",
        stopped = null,
        player = null,
    )

    is EpisodePlayerUiState.Stopped -> JsEpisodePlayerState(
        status = "stopped",
        stopped = JsEpisodePlayerStopped(
            bookName = bookName,
            episodeNumber = episodeNumber,
            title = title,
        ),
        player = null,
    )

    is EpisodePlayerUiState.Loaded -> JsEpisodePlayerState(
        status = "loaded",
        stopped = null,
        player = toJsPlayer(
            transcriptCache = transcriptCache,
            partsCache = partsCache,
            rowsCache = rowsCache,
            shortcutsCache = shortcutsCache,
        ),
    )
}

private fun EpisodePlayerUiState.Loaded.toJsPlayer(
    transcriptCache: TranscriptJsCache,
    partsCache: TimelinePartsJsCache,
    rowsCache: EpisodeRowsJsCache,
    shortcutsCache: ShortcutsJsCache,
): JsEpisodePlayer = JsEpisodePlayer(
    bookId = bookId.name,
    bookName = bookName,
    episodeNumber = episodeNumber,
    episodeCount = episodeCount,
    finishedCount = finishedCount,
    title = title,
    firstChapter = firstChapter,
    lastChapter = lastChapter,
    status = status.name.lowercase(),
    failure = failure?.name?.lowercase(),
    positionSeconds = position.toSeconds(),
    durationSeconds = duration.toSeconds(),
    isAudioOnly = isAudioOnly,
    isTranscriptOpen = isTranscriptOpen,
    frame = frame?.toJs(),
    subtitle = subtitle?.let {
        JsEpisodeSubtitle(
            text = it.text,
            speakerName = it.speakerName,
        )
    },
    speakerName = speakerName,
    transcript = transcriptCache.toJsLines(transcript),
    currentLineNumber = currentLineNumber,
    timelineParts = partsCache.toJsParts(timelineParts),
    currentTimelinePartIndex = currentTimelinePartIndex,
    isSubtitlesEnabled = isSubtitlesEnabled,
    isSpeakerNameShown = isSpeakerNameShown,
    isAutoPlayNextEnabled = isAutoPlayNextEnabled,
    isTheaterModeEnabled = isTheaterModeEnabled,
    language = language.toLocaleTag(),
    languages = languages.map { it.toLocaleTag() }.toTypedArray(),
    speed = speed.toDouble(),
    speedPresets = speedControl.presets.map(Float::toDouble).toTypedArray(),
    speedMin = speedControl.min.toDouble(),
    speedMax = speedControl.max.toDouble(),
    speedStep = speedControl.step.toDouble(),
    speedSlower = speedControl.slower?.toDouble(),
    speedFaster = speedControl.faster?.toDouble(),
    sleepTimerOption = sleepTimer.selectedOption.key,
    sleepTimerOptions = sleepTimer.options.map(ListeningSleepTimerOption::key).toTypedArray(),
    sleepTimerRemainingSeconds = sleepTimer.remaining?.toSeconds(),
    openSheet = openSheet?.key,
    nextEpisode = nextEpisode?.toJs(),
    hasPreviousEpisode = hasPreviousEpisode,
    episodes = rowsCache.toJsRows(episodes),
    isFinished = isFinished,
    vote = vote?.name?.lowercase(),
    countdownSeconds = countdownSeconds,
    shareLink = shareLink,
    shareLinkAtPosition = shareLinkAtPosition,
    pendingCelebrationEpisodeCount = pendingCelebrationEpisodeCount,
    shortcuts = shortcutsCache.toJsShortcuts(shortcuts),
    shortcutEdit = shortcutEdit?.toJs(),
    isAnyShortcutChanged = isAnyShortcutChanged,
)

private fun EpisodePlayerShortcutEditUiModel.toJs(): JsEpisodePlayerShortcutEdit {
    val conflict = refusal as? EpisodePlayerShortcutRefusal.Conflict
    val reserved = refusal as? EpisodePlayerShortcutRefusal.Reserved
    return JsEpisodePlayerShortcutEdit(
        shortcut = shortcut.key,
        key = key,
        refusal = when (refusal) {
            null -> null
            EpisodePlayerShortcutRefusal.Unsupported -> "unsupported"
            is EpisodePlayerShortcutRefusal.Reserved -> "reserved"
            is EpisodePlayerShortcutRefusal.Conflict -> "conflict"
        },
        refusedKey = conflict?.key ?: reserved?.key,
        conflictingShortcut = conflict?.shortcut?.key,
    )
}

private fun EpisodePlayerShortcutUiModel.toJs(): JsEpisodePlayerShortcut = JsEpisodePlayerShortcut(
    shortcut = shortcut.key,
    group = shortcut.group.key,
    keys = keys.toTypedArray(),
    skippedSeconds = shortcut.skippedSeconds,
    isEditable = shortcut.isEditable,
    emptySlotCount = emptySlotCount,
)

private fun Duration.toSeconds(): Double = toDouble(DurationUnit.SECONDS)

private fun EpisodeTimelinePartUiModel.toJs(): JsEpisodeTimelinePart = JsEpisodeTimelinePart(
    lineNumber = lineNumber,
    title = title,
    startSeconds = start.toSeconds(),
)

private fun EpisodeTranscriptLineUiModel.toJs(): JsEpisodeTranscriptLine = JsEpisodeTranscriptLine(
    number = number,
    speakerId = speakerId,
    speakerName = speakerName,
    startSeconds = start.toSeconds(),
    text = text,
)

private fun EpisodeNextUiModel.toJs(): JsEpisodeNext = JsEpisodeNext(
    number = number,
    title = title,
    firstChapter = firstChapter,
    lastChapter = lastChapter,
    durationMinutes = durationMinutes,
    isLocked = isLocked,
)

private fun TimelineFrameModel.toJs(): JsEpisodeFrame = JsEpisodeFrame(
    scenes = scenes.map { it.toJs() }.toTypedArray(),
    elements = elements.map { it.toJs() }.toTypedArray(),
)

internal fun ActiveSceneModel.toJs(): JsEpisodeScene = JsEpisodeScene(
    imageUrl = scene.imageUrl,
    imageCacheKey = scene.imageCacheKey,
    motion = scene.motion.name.lowercase(),
    fromSeconds = scene.fromSeconds,
    progress = progress,
)

private fun ActiveElementModel.toJs(): JsEpisodeElement {
    val shown = element
    return JsEpisodeElement(
        kind = when (shown) {
            is TimelineElementModel.Title -> "title"
            is TimelineElementModel.Quote -> "quote"
            is TimelineElementModel.Grid -> "grid"
            is TimelineElementModel.ItemList -> "list"
            is TimelineElementModel.EndCard -> "end_card"
        },
        fromSeconds = shown.fromSeconds,
        kicker = (shown as? TimelineElementModel.Title)?.kicker,
        title = when (shown) {
            is TimelineElementModel.Title -> shown.title
            is TimelineElementModel.EndCard -> shown.title
            else -> null
        },
        text = (shown as? TimelineElementModel.Quote)?.text,
        reference = when (shown) {
            is TimelineElementModel.Title -> shown.reference
            is TimelineElementModel.Quote -> shown.reference
            else -> null
        },
        subtitle = (shown as? TimelineElementModel.EndCard)?.subtitle,
        heading = (shown as? TimelineElementModel.ItemList)?.heading,
        items = (shown as? TimelineElementModel.ItemList)
            ?.items
            ?.take(visibleParts)
            ?.map {
                JsEpisodeListItem(
                    text = it.text,
                    caption = it.caption,
                )
            }.orEmpty()
            .toTypedArray(),
        rows = (shown as? TimelineElementModel.Grid)
            ?.rows
            ?.take(visibleParts)
            ?.map { row ->
                JsEpisodeGridRow(
                    label = row.label,
                    cells = row.cells
                        .map {
                            JsEpisodeGridCell(
                                kicker = it.kicker,
                                text = it.text,
                            )
                        }.toTypedArray(),
                )
            }.orEmpty()
            .toTypedArray(),
        highlightedColumns = highlightedColumns.toTypedArray(),
    )
}

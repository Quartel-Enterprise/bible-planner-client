package com.quare.bibleplanner.core.episodes.domain.resolver

import com.quare.bibleplanner.core.episodes.domain.model.ActiveElementModel
import com.quare.bibleplanner.core.episodes.domain.model.ActiveSceneModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeTimelineModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineCueModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineElementModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineFrameModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineLineModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelinePartModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineSceneModel

/*
 * Why: the one place that decides what the stage shows at a given second, ported from the media
 * repo's player preview, so Compose, SwiftUI and React only draw the state it returns.
 */
class TimelineResolver {
    // Why: the scenes alone, for what draws only the picture (the episode's mini player) ten times a second.
    fun getScenesAt(
        timeline: EpisodeTimelineModel,
        seconds: Double,
    ): List<ActiveSceneModel> = timeline.scenes
        .filter { scene -> scene.isOnAt(seconds) }
        .map { scene ->
            ActiveSceneModel(
                scene = scene,
                progress = scene.getProgressAt(seconds),
            )
        }

    fun getFrameAt(
        timeline: EpisodeTimelineModel,
        seconds: Double,
    ): TimelineFrameModel = TimelineFrameModel(
        scenes = getScenesAt(
            timeline = timeline,
            seconds = seconds,
        ),
        elements = timeline.elements
            .filter { element -> seconds >= element.fromSeconds && seconds < element.toSeconds }
            .map { element -> element.toActiveElement(seconds) },
        cue = findCueAt(
            timeline = timeline,
            seconds = seconds,
        ),
        speakerId = timeline.lines
            .findLastOnAt(
                seconds = seconds,
                lead = SPEAKER_LEAD_SECONDS,
                startOf = TimelineLineModel::startSeconds,
                isOn = { line -> line.isSpeakingAt(seconds) },
            )?.speakerId,
        lineNumber = findLineAt(
            timeline = timeline,
            seconds = seconds,
        )?.number,
    )

    // Why: the caption alone, for the watch, which plays the episode with no picture.
    fun findCueAt(
        timeline: EpisodeTimelineModel,
        seconds: Double,
    ): TimelineCueModel? = timeline.cues.findLastOnAt(
        seconds = seconds,
        lead = 0.0,
        startOf = TimelineCueModel::startSeconds,
        isOn = { cue -> cue.isOnAt(seconds) },
    )

    // Why: the line being spoken, or the last one before a pause, so switching language returns to the same line.
    fun findLineAt(
        timeline: EpisodeTimelineModel,
        seconds: Double,
    ): TimelineLineModel? = timeline.lines
        .findLastStartedIndex(
            seconds = seconds,
            startOf = TimelineLineModel::startSeconds,
        ).let(timeline.lines::getOrNull)

    fun startOfLine(
        timeline: EpisodeTimelineModel,
        lineNumber: Int,
    ): Double? = timeline.lines.firstOrNull { line -> line.number == lineNumber }?.startSeconds

    /*
     * Why: the part playing, or null before the first one starts; parts are in script order, as lines are. A seek to a
     * part's start can land a millisecond short of it, which still counts as that part.
     */
    fun findPartIndexAt(
        timeline: EpisodeTimelineModel,
        seconds: Double,
    ): Int? = timeline.parts
        .findLastStartedIndex(
            seconds = seconds + SEEK_TOLERANCE_SECONDS,
            startOf = TimelinePartModel::startSeconds,
        ).takeIf { index -> index >= 0 }

    /*
     * Why: lines and cues are in script order, so the one on screen is the last started or the one
     * before it (still in its tail); a binary search keeps each playback tick from scanning them all.
     */
    private fun <T> List<T>.findLastOnAt(
        seconds: Double,
        lead: Double,
        startOf: (T) -> Double,
        isOn: (T) -> Boolean,
    ): T? {
        val index = findLastStartedIndex(
            seconds = seconds + lead,
            startOf = startOf,
        )
        return listOfNotNull(getOrNull(index), getOrNull(index - 1)).firstOrNull(isOn)
    }

    private fun <T> List<T>.findLastStartedIndex(
        seconds: Double,
        startOf: (T) -> Double,
    ): Int {
        var low = 0
        var high = size - 1
        var found = -1
        while (low <= high) {
            val middle = (low + high) / 2
            if (startOf(this[middle]) <= seconds) {
                found = middle
                low = middle + 1
            } else {
                high = middle - 1
            }
        }
        return found
    }

    // Why: a scene shows a little before its start and stays a little after its end, so two scenes cross-fade.
    private fun TimelineSceneModel.isOnAt(seconds: Double): Boolean =
        seconds >= fromSeconds - SCENE_LEAD_SECONDS && seconds < toSeconds + SCENE_TAIL_SECONDS

    private fun TimelineSceneModel.getProgressAt(seconds: Double): Double {
        val length = toSeconds - fromSeconds
        if (!length.isFinite() || length <= 0.0) return 0.0
        return ((seconds - fromSeconds) / length).coerceIn(0.0, 1.0)
    }

    // Why: a cue stays a moment after its end, so a short pause doesn't blink the subtitle off.
    private fun TimelineCueModel.isOnAt(seconds: Double): Boolean =
        seconds >= startSeconds && seconds < endSeconds + CUE_TAIL_SECONDS

    private fun TimelineLineModel.isSpeakingAt(seconds: Double): Boolean =
        seconds >= startSeconds - SPEAKER_LEAD_SECONDS && seconds <= endSeconds + SPEAKER_TAIL_SECONDS

    private fun TimelineElementModel.toActiveElement(seconds: Double): ActiveElementModel = when (this) {
        is TimelineElementModel.Grid -> ActiveElementModel(
            element = this,
            visibleParts = rows.count { row -> row.appearsAtSeconds <= seconds },
            highlightedColumns = highlights
                .filter { highlight -> seconds >= highlight.fromSeconds && seconds < highlight.toSeconds }
                .map { highlight -> highlight.column }
                .toSet(),
        )

        is TimelineElementModel.ItemList -> ActiveElementModel(
            element = this,
            visibleParts = items.count { item -> item.appearsAtSeconds <= seconds },
            highlightedColumns = emptySet(),
        )

        is TimelineElementModel.Title,
        is TimelineElementModel.Quote,
        is TimelineElementModel.EndCard,
        -> ActiveElementModel(
            element = this,
            visibleParts = 0,
            highlightedColumns = emptySet(),
        )
    }

    private companion object {
        const val SCENE_LEAD_SECONDS = 0.3
        const val SCENE_TAIL_SECONDS = 0.6
        const val CUE_TAIL_SECONDS = 0.25
        const val SPEAKER_LEAD_SECONDS = 0.15
        const val SEEK_TOLERANCE_SECONDS = 0.005
        const val SPEAKER_TAIL_SECONDS = 0.3
    }
}
